package com.example.myapplication.agent

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 对话窗口整形的纯逻辑测试。
 *
 * 这两条规则（补缺失回执 / 丢孤儿回执）以前一处只补不删、另一处完全不处理，
 * 于是"按条数裁剪正好切在工具调用中间"时，第一条就是没人认领的 `tool` 消息 ——
 * 上游整单 400，用户看到的是整段对话卡在"网络通信异常"。
 */
class ConversationWindowTest {

    private fun user(text: String) = ChatMessage(role = AgentRole.USER, content = text)

    private fun assistantCalls(vararg ids: String) = ChatMessage(
        role = AgentRole.ASSISTANT,
        content = null,
        toolCalls = ids.map { ToolCall(id = it, name = "run_shell", arguments = "{}") }
    )

    private fun toolReceipt(id: String) = ChatMessage(
        role = AgentRole.TOOL,
        content = "{\"status\":\"success\"}",
        toolCallId = id,
        name = "run_shell"
    )

    @Test
    fun orphanToolReceiptsAreDropped() {
        val history = listOf(
            user("帮我查一下"),
            toolReceipt("call_orphan"),          // 发起方在上一轮被裁掉了
            assistantCalls("call_a"),
            toolReceipt("call_a")
        )
        val sanitized = ConversationWindow.sanitizeForRequest(history)
        assertEquals("孤儿回执必须被丢掉", 3, sanitized.size)
        assertTrue("留下的必须是 user / assistant / tool 各一条", sanitized.none { it.toolCallId == "call_orphan" })
        assertEquals(AgentRole.USER, sanitized[0].role)
        assertEquals(AgentRole.ASSISTANT, sanitized[1].role)
        assertEquals("call_a", sanitized[2].toolCallId)
    }

    @Test
    fun missingReceiptsAreStillFilledIn() {
        // 反向：发起方在、回执缺 —— 这条老规则不能因为"丢孤儿"被弄坏
        val history = listOf(user("跑两个命令"), assistantCalls("call_x", "call_y"), toolReceipt("call_x"))
        val sanitized = ConversationWindow.sanitizeForRequest(history)
        assertEquals("缺的那条回执必须补齐", 4, sanitized.size)
        val ids = sanitized.filter { it.role == AgentRole.TOOL }.map { it.toolCallId }
        assertEquals(listOf("call_x", "call_y"), ids)
        assertTrue(
            "补齐的回执要写清是中断自愈",
            sanitized.last { it.role == AgentRole.TOOL }.content!!.contains("回执自愈补齐")
        )
    }

    @Test
    fun trimmingNeverStartsWithAToolReceipt() {
        val history = listOf(
            user("u1"),
            assistantCalls("call_a"),
            toolReceipt("call_a"),
            user("u2"),
            assistantCalls("call_b"),
            toolReceipt("call_b")
        )
        // limit = 4 会切在 "tool_a / u2 / assistant_b / tool_b" —— 首条是孤儿，
        // 必须一路往前挪到 non-TOOL 为止（挪到 u2），于是只剩 3 条
        val trimmed = ConversationWindow.trimRecentTurns(history, 4)
        assertEquals("必须一直往前挪到非 TOOL 为止", 3, trimmed.size)
        assertEquals(AgentRole.USER, trimmed.first().role)
        assertEquals("u2", trimmed.first().content)
    }

    @Test
    fun trimmingKeepsEverythingWhenItAlreadyFits() {
        val history = listOf(user("u1"), assistantCalls("call_a"), toolReceipt("call_a"))
        assertEquals("放得下就原样返回", 3, ConversationWindow.trimRecentTurns(history, 10).size)
        assertEquals("limit=0 时不能返回负区间崩溃", 0, ConversationWindow.trimRecentTurns(history, 0).size)
        val orphanLed = listOf(toolReceipt("call_gone"), user("u1"))
        assertEquals(
            "整体放得下时也要丢掉开头的孤儿",
            listOf(AgentRole.USER),
            ConversationWindow.trimRecentTurns(orphanLed, 10).map { it.role }
        )
    }

    @Test
    fun trimRecentTurns_preservesTrailingToolGroupInsteadOfReturningEmpty() {
        val history = listOf(
            user("u1"),
            assistantCalls("c1", "c2", "c3", "c4"),
            toolReceipt("c1"),
            toolReceipt("c2"),
            toolReceipt("c3"),
            toolReceipt("c4")
        )
        val trimmed = ConversationWindow.trimRecentTurns(history, limit = 3)
        assertTrue("末尾整组工具数>=limit 时不得返回空列表", trimmed.isNotEmpty())
        assertEquals("首条必须是发起工具调用的 ASSISTANT，不能是 TOOL", AgentRole.ASSISTANT, trimmed.first().role)
        assertEquals(5, trimmed.size)
    }

    @Test
    fun compactorRefill_neverLeavesOrphanAssistantToolCallsWithoutReceipts() {
        // 构造：前部含完整的 old tool_calls + tool，后部截断窗口丢掉了一个孤儿 tool 后触发 refill
        val history = listOf(
            ChatMessage(role = AgentRole.SYSTEM, content = "sys"),
            user("u0"),
            assistantCalls("old_1"),
            toolReceipt("old_1"),
            assistantCalls("c2"),
            toolReceipt("c2"),
            toolReceipt("orphan_tail"),
            user("u_end"),
            ChatMessage(role = AgentRole.ASSISTANT, content = "done")
        )
        val compacted = ContextCompactor.trimToMessages(history, keepMessages = 3)
        // 检查结果中每一条带 toolCalls 的 ASSISTANT 后面都有匹配的 TOOL
        compacted.forEachIndexed { idx, msg ->
            if (msg.role == AgentRole.ASSISTANT && !msg.toolCalls.isNullOrEmpty()) {
                val ids = msg.toolCalls.map { it.id }.toSet()
                val trailingTools = compacted.drop(idx + 1).takeWhile { it.role == AgentRole.TOOL }
                    .mapNotNull { it.toolCallId }.toSet()
                assertTrue("不得出现缺少 TOOL 回执的孤立 ASSISTANT(toolCalls): $ids in $compacted", ids.all { it in trailingTools })
            }
        }
    }

    @Test
    fun receiptsWithoutACallIdAreDroppedInsteadOfSentHeaderless() {
        // 真实会出现的形状：回执写了一半，tool_call_id 丢了。
        // 上游认不出它属于谁 → 整单 400，所以它和"发起方根本不在"的孤儿一样必须丢。
        val history = listOf(
            user("跑一个命令"),
            assistantCalls("call_a"),
            toolReceipt("call_a"),
            ChatMessage(
                role = AgentRole.TOOL,
                content = "{\"status\":\"cancelled\"}",
                toolCallId = null,
                name = "run_shell"
            )
        )
        val receiptIds = ConversationWindow.sanitizeForRequest(history)
            .filter { it.role == AgentRole.TOOL }
            .map { it.toolCallId }
        assertEquals("没有 tool_call_id 的回执必须丢掉：实际=" + receiptIds, listOf("call_a"), receiptIds)
    }

    @Test
    fun receiptsWithAnUnclaimedCallIdAreDroppedEvenWhenTheyFollowAToolGroup() {
        // id 对不上任何发起方：虽然紧跟在 assistant(tool_calls) 后面，依然是没人认领的孤儿
        val history = listOf(
            user("跑两个命令"),
            assistantCalls("call_a"),
            toolReceipt("call_a"),
            toolReceipt("call_ghost")
        )
        val receiptIds = ConversationWindow.sanitizeForRequest(history)
            .filter { it.role == AgentRole.TOOL }
            .map { it.toolCallId }
        assertEquals("认领不上的回执必须丢掉：实际=" + receiptIds, listOf("call_a"), receiptIds)
    }
}
