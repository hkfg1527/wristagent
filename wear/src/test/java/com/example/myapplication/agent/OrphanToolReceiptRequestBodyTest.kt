package com.example.myapplication.agent

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.runBlocking
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.ByteArrayOutputStream
import java.net.ServerSocket
import java.net.Socket
import java.util.concurrent.ArrayBlockingQueue
import java.util.concurrent.TimeUnit
import kotlin.concurrent.thread

/**
 * 请求体级的孤儿工具回执回归。
 *
 * [ConversationWindowTest] 验证的是"清洗函数本身对不对"；这条用例验证的是**真正发出去的那份请求体**
 * —— 从公开入口 [AgentDispatcher.executeUserPrompt] 走完整个主链路，用本机 ServerSocket 抓住线上
 * 字节，再断言里面没有任何没人认领的 `tool` 回执。
 *
 * 为什么需要这一层：上游只要看到一条找不到发起方的 `tool` 消息就整单 400，而"清洗函数写对了"和
 * "清洗真的接在发请求之前"是两件事 —— 后者只能靠请求体本身证明。
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class OrphanToolReceiptRequestBodyTest {

    private val context = ApplicationProvider.getApplicationContext<Application>()

    /** 只应答一次的本机服务端：把真正发过来的请求体原文抓出来（按 Content-Length 精确读）。 */
    private class CaptureServer {
        private val server = ServerSocket(0)
        private val bodies = ArrayBlockingQueue<String>(1)
        private val thread = thread {
            runCatching {
                server.accept().use { socket ->
                    bodies.put(readRequestBody(socket))
                    reply(socket)
                }
            }
        }

        val baseUrl: String = "http://127.0.0.1:" + server.localPort + "/v1"

        fun awaitBody(): String? = bodies.poll(5, TimeUnit.SECONDS)

        fun close() {
            runCatching { server.close() }
            thread.join(2_000)
        }

        /** 按 Content-Length 精确读（不能按字符数读：UTF-8 多字节时会少读或阻塞）。 */
        private fun readRequestBody(socket: Socket): String {
            val input = socket.getInputStream()

            fun readHeaderLine(): String? {
                val bytes = ByteArrayOutputStream()
                while (true) {
                    val b = input.read()
                    if (b == -1) return if (bytes.size() == 0) null else bytes.toString("UTF-8")
                    if (b == '\n'.code) break
                    if (b != '\r'.code) bytes.write(b)
                }
                return bytes.toString("UTF-8")
            }

            var contentLength = 0
            while (true) {
                val line = readHeaderLine() ?: break
                if (line.isEmpty()) break
                if (line.startsWith("Content-Length:", ignoreCase = true)) {
                    contentLength = line.substringAfter(':').trim().toIntOrNull() ?: 0
                }
            }
            val body = ByteArray(contentLength)
            var read = 0
            while (read < contentLength) {
                val n = input.read(body, read, contentLength - read)
                if (n <= 0) break
                read += n
            }
            return body.toString(Charsets.UTF_8)
        }

        /** 非流式回包：一句话就收口，避免主循环继续跑第二轮。 */
        private fun reply(socket: Socket) {
            val payload = JSONObject().apply {
                put(
                    "choices",
                    JSONArray().put(
                        JSONObject().apply {
                            put(
                                "message",
                                JSONObject().apply {
                                    put("role", "assistant")
                                    put("content", "收到")
                                }
                            )
                        }
                    )
                )
            }.toString().toByteArray(Charsets.UTF_8)
            val out = socket.getOutputStream()
            out.write(
                ("HTTP/1.1 200 OK\r\nContent-Type: application/json\r\nContent-Length: " +
                    payload.size + "\r\n\r\n").toByteArray()
            )
            out.write(payload)
            out.flush()
        }
    }

    private fun preferences(): AgentPreferences = AgentPreferences(FakeSharedPreferences()).apply {
        apiKey = "sk-test"
        requestRetries = 0
        requestTimeoutSeconds = 15
        streamMode = false
    }

    private fun newDispatcher(prefs: AgentPreferences): AgentDispatcher =
        AgentDispatcher(context, AgentToolRegistry(context, prefs), prefs)

    /** 请求体里所有 tool 消息的 tool_call_id（按出现顺序）。 */
    private fun toolCallIdsIn(body: String?): List<String> {
        assertNotNull("必须真的抓到一个请求体（否则这条用例什么也没验）", body)
        val messages = JSONObject(body!!).getJSONArray("messages")
        return (0 until messages.length())
            .map { messages.getJSONObject(it) }
            .filter { it.optString("role") == AgentRole.TOOL }
            .map { it.optString("tool_call_id") }
    }

    @Test
    fun theWireRequestBodyCarriesNoOrphanToolReceipt() = runBlocking {
        val capture = CaptureServer()
        try {
            val prefs = preferences()
            val dispatcher = newDispatcher(prefs)
            prefs.baseUrl = capture.baseUrl

            // 真实会发生的形状：上一次请求被取消，回执写了一半 —— 发起方没了，回执还在。
            // 孤儿摆在对话中段（不是窗口第一条），所以"只丢开头 TOOL"的裁剪兜不住它。
            dispatcher.loadConversationHistory(
                listOf(
                    ChatMessage(role = AgentRole.SYSTEM, content = "SYS"),
                    ChatMessage(role = AgentRole.USER, content = "第一轮"),
                    ChatMessage(role = AgentRole.ASSISTANT, content = "好的"),
                    ChatMessage(
                        role = AgentRole.TOOL,
                        content = "{\"status\":\"cancelled\"}",
                        toolCallId = ORPHAN_MID,
                        name = "run_shell"
                    ),
                    ChatMessage(
                        role = AgentRole.ASSISTANT,
                        content = null,
                        toolCalls = listOf(ToolCall(id = KEPT_ID, name = "run_shell", arguments = "{}"))
                    ),
                    ChatMessage(
                        role = AgentRole.TOOL,
                        content = "{\"status\":\"success\"}",
                        toolCallId = KEPT_ID,
                        name = "run_shell"
                    )
                )
            )

            dispatcher.executeUserPrompt("第三轮") { }

            val toolCallIds = toolCallIdsIn(capture.awaitBody())
            assertEquals(
                "孤儿回执不得进入发出去的请求体：实际 tool_call_ids=" + toolCallIds,
                emptyList<String>(),
                toolCallIds.filter { it == ORPHAN_MID }
            )
            assertEquals(
                "正常回执必须原样保留（不是一刀切把所有 tool 消息都删掉）：实际=" + toolCallIds,
                listOf(KEPT_ID),
                toolCallIds
            )
        } finally {
            capture.close()
        }
    }

    @Test
    fun whenEveryReceiptIsAnOrphanNoneOfThemReachTheWire() = runBlocking {
        val capture = CaptureServer()
        try {
            val prefs = preferences()
            val dispatcher = newDispatcher(prefs)
            prefs.baseUrl = capture.baseUrl

            // 第二组数据：整段历史里的回执全是孤儿（开头一条、句中一条），没有任何一条有发起方
            dispatcher.loadConversationHistory(
                listOf(
                    ChatMessage(role = AgentRole.SYSTEM, content = "SYS"),
                    ChatMessage(
                        role = AgentRole.TOOL,
                        content = "{\"status\":\"cancelled\"}",
                        toolCallId = ORPHAN_HEAD,
                        name = "run_shell"
                    ),
                    ChatMessage(role = AgentRole.USER, content = "第一轮"),
                    ChatMessage(role = AgentRole.ASSISTANT, content = "好的"),
                    ChatMessage(
                        role = AgentRole.TOOL,
                        content = "{\"status\":\"cancelled\"}",
                        toolCallId = ORPHAN_TAIL,
                        name = "run_shell"
                    )
                )
            )

            dispatcher.executeUserPrompt("第二轮") { }

            val toolCallIds = toolCallIdsIn(capture.awaitBody())
            assertEquals(
                "回执全是孤儿时请求体里一条 tool 都不许有：实际 tool_call_ids=" + toolCallIds,
                emptyList<String>(),
                toolCallIds
            )
        } finally {
            capture.close()
        }
    }

    private companion object {
        const val ORPHAN_MID = "call_orphan_mid"
        const val ORPHAN_HEAD = "call_orphan_head"
        const val ORPHAN_TAIL = "call_orphan_tail"
        const val KEPT_ID = "call_kept"
    }
}
