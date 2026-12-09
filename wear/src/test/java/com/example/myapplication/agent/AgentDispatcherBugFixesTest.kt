package com.example.myapplication.agent

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import com.example.myapplication.agent.contract.ConversationBlock
import com.example.myapplication.readProjectFile
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.ServerSocket
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import kotlin.concurrent.thread

/**
 * M3.8 调度器/工具层/系统提示词 TDD 红绿验证（本地 ServerSocket 真走 HttpURLConnection）。
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class AgentDispatcherBugFixesTest {

    private val context = ApplicationProvider.getApplicationContext<Application>()

    private fun newDispatcher(
        prefs: AgentPreferences = AgentPreferences(FakeSharedPreferences()).apply {
            apiKey = "sk-test"
            requestRetries = 0
            requestTimeoutSeconds = 15
            subagentReadTimeoutMs = 15_000L
        }
    ): Pair<AgentDispatcher, AgentPreferences> {
        val registry = AgentToolRegistry(context, prefs)
        return AgentDispatcher(context, registry, prefs) to prefs
    }

    @Test
    fun sseCancelDoesNotEmitErrorOrCommitPartialAssistantTurn() = runBlocking {
        val server = ServerSocket(0)
        val firstChunkSent = CountDownLatch(1)
        val serverThread = thread {
            server.use { srv ->
                val sock = srv.accept()
                sock.use { s ->
                    val reader = BufferedReader(InputStreamReader(s.getInputStream()))
                    while (reader.readLine().orEmpty().isNotEmpty()) Unit
                    val out = s.getOutputStream()
                    val header = "HTTP/1.1 200 OK\r\nContent-Type: text/event-stream\r\n\r\n"
                    val sse = "data: {\"choices\":[{\"delta\":{\"content\":\"半截\"}}]}\n\n"
                    out.write((header + sse).toByteArray(Charsets.UTF_8))
                    out.flush()
                    firstChunkSent.countDown()
                    Thread.sleep(4_000)
                }
            }
        }
        try {
            val (dispatcher, _) = newDispatcher().also { (_, p) ->
                p.baseUrl = "http://127.0.0.1:${server.localPort}/v1"
                p.streamMode = true
            }
            var finalState: AgentExecutionState? = null
            val job = async(Dispatchers.IO) {
                dispatcher.executeUserPrompt("测试取消") { finalState = it }
            }
            assertTrue("等首块 SSE 到达", firstChunkSent.await(3, TimeUnit.SECONDS))
            delay(80)
            dispatcher.cancelCurrentExecution()
            job.await()

            assertNull("取消不得报出网络错误红条", finalState?.errorMessage)
            assertFalse(
                "取消不得把半截/空 ASSISTANT 写进对话历史",
                dispatcher.getConversationHistory().lastOrNull()?.role == AgentRole.ASSISTANT
            )
        } finally {
            runCatching { server.close() }
            serverThread.join(1_000)
        }
    }

    @Test
    fun cancelFinalizesStreamingVisualsInsteadOfLeavingThemTicking() = runBlocking {
        // 缺陷：取消分支在收尾代码之前就 return 了，于是思考胶囊永远停在"思考中 · Ns"、
        // 正文永远带着流式光标。用户看到的是"点了停止还在动"。
        val server = ServerSocket(0)
        val firstChunkSent = CountDownLatch(1)
        val serverThread = thread {
            server.use { srv ->
                val sock = srv.accept()
                sock.use { s ->
                    val reader = BufferedReader(InputStreamReader(s.getInputStream()))
                    while (reader.readLine().orEmpty().isNotEmpty()) Unit
                    val out = s.getOutputStream()
                    val header = "HTTP/1.1 200 OK\r\nContent-Type: text/event-stream\r\n\r\n"
                    val sse = "data: {\"choices\":[{\"delta\":{\"reasoning_content\":\"先想一想\"}}]}\n\n" +
                        "data: {\"choices\":[{\"delta\":{\"content\":\"半截回答\"}}]}\n\n"
                    out.write((header + sse).toByteArray(Charsets.UTF_8))
                    out.flush()
                    firstChunkSent.countDown()
                    Thread.sleep(4_000)
                }
            }
        }
        try {
            val (dispatcher, _) = newDispatcher().also { (_, p) ->
                p.baseUrl = "http://127.0.0.1:${server.localPort}/v1"
                p.streamMode = true
            }
            var finalState: AgentExecutionState? = null
            val job = async(Dispatchers.IO) {
                dispatcher.executeUserPrompt("测试取消收尾") { finalState = it }
            }
            assertTrue("等首块 SSE 到达", firstChunkSent.await(3, TimeUnit.SECONDS))
            delay(150)
            dispatcher.cancelCurrentExecution()
            job.await()

            val blocks = finalState?.conversationBlocks.orEmpty()
            assertTrue("已经上屏的半截正文不得被抹掉", blocks.any { it is ConversationBlock.Text && it.content.isNotEmpty() })
            assertTrue("必须出现过思考胶囊（否则这条用例没测到东西）", blocks.any { it is ConversationBlock.Thought })
            val stillStreaming = blocks.filter { block ->
                when (block) {
                    is ConversationBlock.Text -> block.isStreaming
                    is ConversationBlock.Thought -> block.isStreaming
                    is ConversationBlock.ToolCall -> false
                }
            }
            assertEquals("取消后所有胶囊都必须脱离流式态：$stillStreaming", emptyList<ConversationBlock>(), stillStreaming)
        } finally {
            runCatching { server.close() }
            serverThread.join(1_000)
        }
    }

    @Test
    fun nonStreamingCancelDuringBodyReadDoesNotEmitFakeNetworkError() = runBlocking {
        val server = ServerSocket(0)
        val bodyStarted = CountDownLatch(1)
        val serverThread = thread {
            server.use { srv ->
                val sock = srv.accept()
                sock.use { s ->
                    val reader = BufferedReader(InputStreamReader(s.getInputStream()))
                    while (reader.readLine().orEmpty().isNotEmpty()) Unit
                    val out = s.getOutputStream()
                    out.write("HTTP/1.1 200 OK\r\nContent-Type: application/json\r\n\r\n{\"choices\":".toByteArray())
                    out.flush()
                    bodyStarted.countDown()
                    Thread.sleep(4_000)
                }
            }
        }
        try {
            val (dispatcher, _) = newDispatcher().also { (_, p) ->
                p.baseUrl = "http://127.0.0.1:${server.localPort}/v1"
                p.streamMode = false
            }
            var finalState: AgentExecutionState? = null
            val job = async(Dispatchers.IO) {
                dispatcher.executeUserPrompt("测试非流式取消") { finalState = it }
            }
            assertTrue(bodyStarted.await(3, TimeUnit.SECONDS))
            delay(80)
            dispatcher.cancelCurrentExecution()
            job.await()

            assertNull("非流式取消断 socket 不得报假网络异常", finalState?.errorMessage)
        } finally {
            runCatching { server.close() }
            serverThread.join(1_000)
        }
    }

    @Test
    fun cancelDuringApprovalDoesNotRecordRejectedReceiptOrDelay() = runBlocking {
        val server = ServerSocket(0)
        val serverThread = thread {
            server.use { srv ->
                val sock = srv.accept()
                sock.use { s ->
                    val reader = BufferedReader(InputStreamReader(s.getInputStream()))
                    while (reader.readLine().orEmpty().isNotEmpty()) Unit
                    val payload = JSONObject().apply {
                        put("choices", JSONArray().put(JSONObject().apply {
                            put("message", JSONObject().apply {
                                put("role", "assistant")
                                put("tool_calls", JSONArray().put(JSONObject().apply {
                                    put("id", "call_shell_1")
                                    put("type", "function")
                                    put("function", JSONObject().apply {
                                        put("name", ShellPolicy.TOOL_RUN_SHELL)
                                        put("arguments", "{\"command\":\"id\"}")
                                    })
                                }))
                            })
                        }))
                    }.toString().toByteArray(Charsets.UTF_8)
                    val out = s.getOutputStream()
                    out.write(("HTTP/1.1 200 OK\r\nContent-Type: application/json\r\nContent-Length: ${payload.size}\r\n\r\n").toByteArray())
                    out.write(payload)
                    out.flush()
                }
            }
        }
        try {
            val (dispatcher, p) = newDispatcher().also { (_, prefs) ->
                prefs.baseUrl = "http://127.0.0.1:${server.localPort}/v1"
                prefs.streamMode = false
                prefs.sandboxLevel = SandboxLevel.FULL
            }
            val approvalEntered = CountDownLatch(1)
            dispatcher.onRequireConfirmation = { _, _, _ ->
                approvalEntered.countDown()
                delay(150)
                false
            }
            val job = async(Dispatchers.IO) {
                dispatcher.executeUserPrompt("跑 id") { }
            }
            assertTrue(approvalEntered.await(3, TimeUnit.SECONDS))
            dispatcher.cancelCurrentExecution()
            job.await()

            val toolMsg = dispatcher.getConversationHistory().lastOrNull { it.role == AgentRole.TOOL }
            assertTrue(
                "审批挂起期间点停止应记为 cancelled 而不是用户拒绝，实际=${toolMsg?.content}",
                toolMsg?.content?.contains("rejected") != true
            )
        } finally {
            runCatching { server.close() }
            serverThread.join(1_000)
        }
    }

    @Test
    fun cancelDisconnectsInFlightSubAgentHttpRequestImmediately() = runBlocking {
        val server = ServerSocket(0)
        val accepted = CountDownLatch(2)
        val serverThread = thread {
            server.use { srv ->
                // 1st req: main loop asks run_subagent
                val s1 = srv.accept()
                accepted.countDown()
                s1.use { sock ->
                    val r1 = BufferedReader(InputStreamReader(sock.getInputStream()))
                    while (r1.readLine().orEmpty().isNotEmpty()) Unit
                    val p1 = JSONObject().apply {
                        put("choices", JSONArray().put(JSONObject().apply {
                            put("message", JSONObject().apply {
                                put("role", "assistant")
                                put("tool_calls", JSONArray().put(JSONObject().apply {
                                    put("id", "call_sub_1")
                                    put("type", "function")
                                    put("function", JSONObject().apply {
                                        put("name", SubAgentPolicy.TOOL_NAME)
                                        put("arguments", "{\"task\":\"慢任务\"}")
                                    })
                                }))
                            })
                        }))
                    }.toString().toByteArray(Charsets.UTF_8)
                    sock.getOutputStream().write(("HTTP/1.1 200 OK\r\nContent-Type: application/json\r\nContent-Length: ${p1.size}\r\n\r\n").toByteArray())
                    sock.getOutputStream().write(p1)
                    sock.getOutputStream().flush()
                }
                // 2nd req: subagent hangs reading response headers
                val s2 = srv.accept()
                accepted.countDown()
                s2.use { sock ->
                    val r2 = BufferedReader(InputStreamReader(sock.getInputStream()))
                    while (r2.readLine().orEmpty().isNotEmpty()) Unit
                    Thread.sleep(10_000)
                }
            }
        }
        try {
            val (dispatcher, p) = newDispatcher().also { (_, prefs) ->
                prefs.baseUrl = "http://127.0.0.1:${server.localPort}/v1"
                prefs.streamMode = false
                prefs.subagentReadTimeoutMs = 15_000L
            }
            val start = System.currentTimeMillis()
            val job = async(Dispatchers.IO) {
                dispatcher.executeUserPrompt("跑子代理") { }
            }
            assertTrue("应进入子代理网络阻塞请求", accepted.await(3, TimeUnit.SECONDS))
            delay(80)
            dispatcher.cancelCurrentExecution()
            job.await()
            val elapsed = System.currentTimeMillis() - start
            assertTrue("cancelCurrentExecution 必须立刻打断子代理阻塞连接(<1500ms)，实际 ${elapsed}ms", elapsed < 1_500)
        } finally {
            runCatching { server.close() }
            serverThread.join(1_000)
        }
    }

    @Test
    fun restoredSessionAndStyleChangesRefreshSystemPrompt() {
        val (dispatcher, prefs) = newDispatcher()
        dispatcher.loadConversationHistory(
            listOf(
                ChatMessage(role = AgentRole.SYSTEM, content = "STALE_SYSTEM_OLD"),
                ChatMessage(role = AgentRole.USER, content = "hi"),
                ChatMessage(role = AgentRole.ASSISTANT, content = "hello")
            )
        )
        prefs.customSystemPrompt = "FRESH_CUSTOM_RULE_99"
        prefs.replyStyle = ReplyStyle.CONCISE.storageKey
        dispatcher.syncSystemPromptNowForTest()

        val sys = dispatcher.getConversationHistory().firstOrNull { it.role == AgentRole.SYSTEM }?.content.orEmpty()
        assertTrue("恢复会话后修改 customSystemPrompt/replyStyle 必须同步刷新 SYSTEM 头，实际=$sys", sys.contains("FRESH_CUSTOM_RULE_99"))
    }

    @Test
    fun mainLoopStopsBeforeReExecutingStopTurnToolAndExplainsStop() = runBlocking {
        val server = ServerSocket(0)
        var reqCount = 0
        val serverThread = thread {
            server.use { srv ->
                while (!srv.isClosed && reqCount < 6) {
                    val sock = runCatching { srv.accept() }.getOrNull() ?: break
                    reqCount++
                    val idx = reqCount
                    runCatching {
                        sock.use { s ->
                            val input = s.getInputStream()
                            var contentLength = 0
                            // 按字节逐行读 HTTP 头直到 \r\n 空行，再按 Content-Length 读取精确字节数（避免 UTF-8 多字节字符数 < Content-Length 阻塞）
                            fun readHeaderLine(): String? {
                                val bytes = java.io.ByteArrayOutputStream()
                                while (true) {
                                    val b = input.read()
                                    if (b == -1) return if (bytes.size() == 0) null else bytes.toString(Charsets.UTF_8.name())
                                    if (b == '\n'.code) break
                                    if (b != '\r'.code) bytes.write(b)
                                }
                                return bytes.toString(Charsets.UTF_8.name())
                            }
                            while (true) {
                                val line = readHeaderLine() ?: break
                                if (line.isEmpty()) break
                                if (line.startsWith("Content-Length:", ignoreCase = true)) {
                                    contentLength = line.substringAfter(':').trim().toIntOrNull() ?: 0
                                }
                            }
                            if (contentLength > 0) {
                                val buf = ByteArray(contentLength)
                                var read = 0
                                while (read < contentLength) {
                                    val n = input.read(buf, read, contentLength - read)
                                    if (n <= 0) break
                                    read += n
                                }
                            }
                            val p = JSONObject().apply {
                                put("choices", JSONArray().put(JSONObject().apply {
                                    put("message", JSONObject().apply {
                                        put("role", "assistant")
                                        put("tool_calls", JSONArray().put(JSONObject().apply {
                                            put("id", "spin_$idx")
                                            put("type", "function")
                                            put("function", JSONObject().apply {
                                                put("name", "get_device_status")
                                                put("arguments", "{}")
                                            })
                                        }))
                                    })
                                }))
                            }.toString().toByteArray(Charsets.UTF_8)
                            s.getOutputStream().write(
                                ("HTTP/1.1 200 OK\r\nConnection: close\r\nContent-Type: application/json\r\nContent-Length: ${p.size}\r\n\r\n").toByteArray()
                            )
                            s.getOutputStream().write(p)
                            s.getOutputStream().flush()
                        }
                    }
                }
            }
        }
        try {
            val (dispatcher, p) = newDispatcher().also { (_, prefs) ->
                prefs.baseUrl = "http://127.0.0.1:${server.localPort}/v1"
                prefs.streamMode = false
                prefs.idleSpinStopAfter = 3
            }
            var lastState: AgentExecutionState? = null
            dispatcher.executeUserPrompt("查电量") { lastState = it }

            val toolCallsShown = lastState?.conversationBlocks?.filterIsInstance<ConversationBlock.ToolCall>()?.size ?: 0
            assertEquals("第 3 次命中 IdleSpinDecision.STOP 应在执行前直接停手，只跑 2 次工具", 2, toolCallsShown)
            val explanation = lastState?.conversationBlocks?.filterIsInstance<ConversationBlock.Text>()
                ?.lastOrNull { !it.isUser }?.content.orEmpty()
            assertTrue("空转收口必须给用户一句明确解释，实际=$explanation", explanation.contains("重复"))
        } finally {
            runCatching { server.close() }
            serverThread.join(1_000)
        }
    }

    @Test
    fun registryAndWebSearchCloseHttpConnectionsAndReadDynamicMcpPages() {
        val registrySrc = readProjectFile("src/main/java/com/example/myapplication/agent/AgentToolRegistry.kt")
        val webSearchBody = registrySrc.substringAfter("private fun executeWebSearch(").substringBefore("private fun executeProviderWebSearch(")
        assertTrue("executeWebSearch 必须用 finally 断开 HttpURLConnection", webSearchBody.contains("finally") && webSearchBody.contains("disconnect()"))
        assertTrue("mcpTools 必须接入动态 maxToolPagesSource 实时读取偏好", registrySrc.contains("maxToolPagesSource = { preferences?.mcpMaxToolPages"))
    }
}
