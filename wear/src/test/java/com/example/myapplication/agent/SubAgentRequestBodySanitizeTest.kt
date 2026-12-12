package com.example.myapplication.agent

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * 子代理出口（[buildSubAgentRequestBody]）的孤儿回执闸门。
 *
 * 主链路在 streamChatCompletions 里清洗；子代理是**另一份**请求体装配
 * （requestSubAgentTurn → buildSubAgentRequestBody），以前一条闸门都没有。
 * 今天 SubAgentRunner 只追加 history、结构上产不出孤儿，但"发出去的请求体里不许有孤儿回执"
 * 是硬安全线：两个出口都得有。
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class SubAgentRequestBodySanitizeTest {

    private fun preferences(): AgentPreferences = AgentPreferences(FakeSharedPreferences()).apply {
        apiKey = "sk-test"
    }

    private fun toolCallIdsIn(body: JSONObject): List<String> {
        val messages = body.getJSONArray("messages")
        return (0 until messages.length())
            .map { messages.getJSONObject(it) }
            .filter { it.optString("role") == AgentRole.TOOL }
            .map { it.optString("tool_call_id") }
    }

    @Test
    fun subAgentRequestBodyCarriesNoOrphanToolReceipt() {
        val history = listOf(
            ChatMessage(role = AgentRole.SYSTEM, content = "子代理提示"),
            ChatMessage(role = AgentRole.USER, content = "子任务"),
            ChatMessage(role = AgentRole.ASSISTANT, content = "好的"),
            ChatMessage(
                role = AgentRole.TOOL,
                content = "{\"status\":\"cancelled\"}",
                toolCallId = ORPHAN_ID,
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

        val toolCallIds = toolCallIdsIn(buildSubAgentRequestBody(preferences(), history, emptyList()))

        assertEquals(
            "子代理请求体同样不许带孤儿回执：实际 tool_call_ids=" + toolCallIds,
            emptyList<String>(),
            toolCallIds.filter { it == ORPHAN_ID }
        )
        assertEquals(
            "正常回执必须原样保留（不是一刀切清空）：实际=" + toolCallIds,
            listOf(KEPT_ID),
            toolCallIds
        )
    }

    private companion object {
        const val ORPHAN_ID = "call_orphan"
        const val KEPT_ID = "call_kept"
    }
}
