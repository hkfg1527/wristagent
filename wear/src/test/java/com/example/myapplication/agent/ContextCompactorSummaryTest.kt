package com.example.myapplication.agent

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ContextCompactorSummaryTest {

    private fun user(text: String) = ChatMessage(role = AgentRole.USER, content = text)

    private fun assistant(text: String) = ChatMessage(role = AgentRole.ASSISTANT, content = text)

    private fun assistantCalls(vararg ids: String) = ChatMessage(
        role = AgentRole.ASSISTANT,
        content = null,
        toolCalls = ids.map { ToolCall(id = it, name = "get_device_status", arguments = "{}") }
    )

    private fun toolReceipt(id: String, content: String = "{\"ok\":true}") = ChatMessage(
        role = AgentRole.TOOL,
        content = content,
        toolCallId = id,
        name = "get_device_status"
    )

    @Test
    fun tokenBudgetTrigger_firesWhenLastPromptTokensExceedThresholdEvenBelowMaxTurns() {
        val history = listOf(
            ChatMessage(role = AgentRole.SYSTEM, content = "SYS"),
            user("u1"),
            assistant("a1"),
            user("u2"),
            assistant("a2")
        )
        // 64000 * 0.8 = 51200；仅 2 轮远低于 maxTurns=30，但达到 token 阈值必须触发
        assertFalse(
            "刚好低于 token 阈值时不应自动触发",
            ContextCompactor.shouldCompact(
                history = history,
                maxTurns = 30,
                threshold = 0.8f,
                lastPromptTokens = 51199,
                contextWindowTokens = 64000
            )
        )
        assertTrue(
            "达到 token 阈值时即使轮数很少也必须触发压缩",
            ContextCompactor.shouldCompact(
                history = history,
                maxTurns = 30,
                threshold = 0.8f,
                lastPromptTokens = 51200,
                contextWindowTokens = 64000
            )
        )
    }

    @Test
    fun tokenBudgetTrigger_firesWhenEstimatedTokensExceedBudget() {
        val longContent = "x".repeat(1200)
        val heavyHistory = listOf(
            ChatMessage(role = AgentRole.SYSTEM, content = "SYS"),
            user(longContent),
            assistant(longContent)
        )
        assertTrue(
            "无 lastPromptTokens 时估算 token 超预算也应触发压缩",
            ContextCompactor.shouldCompact(
                history = heavyHistory,
                maxTurns = 30,
                threshold = 0.8f,
                lastPromptTokens = 0,
                contextWindowTokens = 200
            )
        )

        val lightHistory = listOf(
            ChatMessage(role = AgentRole.SYSTEM, content = "SYS"),
            user("hi"),
            assistant("hello")
        )
        assertFalse(
            "估算 token 和轮数都在预算内时不应触发",
            ContextCompactor.shouldCompact(
                history = lightHistory,
                maxTurns = 30,
                threshold = 0.8f,
                lastPromptTokens = 0,
                contextWindowTokens = 64000
            )
        )
    }

    @Test
    fun selectTailPreservingToolPairs_shiftsCutEarlierSoPairsStayIntact() {
        val dialog = listOf(
            user("u0"),
            assistant("a0"),
            assistantCalls("c1", "c2"),
            toolReceipt("c1"),
            toolReceipt("c2"),
            user("u1"),
            assistant("a1")
        )

        val tailOneTurn = ContextCompactor.selectTailPreservingToolPairs(dialog, keepLastTurns = 1)
        assertEquals(listOf("u1", "a1"), tailOneTurn.map { it.content })

        // 当尾部自身包含未跟新 USER 的工具调用组时，切口必须前移到 ASSISTANT(toolCalls)
        val dialogEndingWithToolGroup = listOf(
            user("u0"),
            assistant("a0"),
            user("u1"),
            assistantCalls("c1", "c2"),
            toolReceipt("c1"),
            toolReceipt("c2"),
            assistant("a1")
        )
        val tailPreservingGroup = ContextCompactor.selectTailPreservingToolPairs(
            dialogEndingWithToolGroup,
            keepLastTurns = 1
        )
        assertTrue("保留尾部不得为空", tailPreservingGroup.isNotEmpty())
        assertEquals(AgentRole.USER, tailPreservingGroup.first().role)
        assertEquals("u1", tailPreservingGroup.first().content)
        // 验证不存在任何孤立 TOOL 或缺回执 ASSISTANT(toolCalls)
        val initiatorIds = tailPreservingGroup
            .filter { it.role == AgentRole.ASSISTANT }
            .flatMap { it.toolCalls.orEmpty().map { call -> call.id } }
            .toSet()
        val toolIds = tailPreservingGroup
            .filter { it.role == AgentRole.TOOL }
            .mapNotNull { it.toolCallId }
            .toSet()
        assertEquals("tool_calls 与 TOOL 回执必须成对完整保留", setOf("c1", "c2"), initiatorIds)
        assertEquals(initiatorIds, toolIds)
    }

    @Test
    fun applyCompactedSummary_prependsDigestAndRetainsExactKeepLastTurns() {
        val history = listOf(
            ChatMessage(role = AgentRole.SYSTEM, content = "SYS_HEAD"),
            user("u1"),
            assistant("a1"),
            user("u2"),
            assistant("a2"),
            user("u3"),
            assistant("a3")
        )

        val compacted = ContextCompactor.applyCompactedSummary(
            history = history,
            summaryText = "用户要求精简回复，已排查电量状态",
            keepLastTurns = 1
        )

        assertEquals(AgentRole.SYSTEM, compacted.first().role)
        assertEquals("SYS_HEAD", compacted.first().content)
        assertTrue(
            "压缩后必须注入摘要块",
            compacted.any {
                (it.role == AgentRole.SYSTEM || it.role == AgentRole.ASSISTANT) &&
                    it.content?.contains("用户要求精简回复，已排查电量状态") == true
            }
        )
        assertEquals(
            "摘要后必须精确保留最后 1 轮对话，丢弃更早轮次",
            listOf("u3", "a3"),
            compacted.takeLast(2).map { it.content }
        )
        assertFalse("旧轮次 u1 不应再保留", compacted.any { it.content == "u1" })
        assertFalse("旧轮次 u2 不应再保留", compacted.any { it.content == "u2" })
    }

    @Test
    fun manualCompaction_worksEvenBelowAutoThreshold() {
        val shortHistory = listOf(
            ChatMessage(role = AgentRole.SYSTEM, content = "SYS"),
            user("u1"),
            assistant("a1"),
            user("u2"),
            assistant("a2")
        )
        assertFalse(
            ContextCompactor.shouldCompact(
                history = shortHistory,
                maxTurns = 30,
                threshold = 0.8f,
                lastPromptTokens = 500,
                contextWindowTokens = 64000,
                manual = false
            )
        )
        assertTrue(
            "手动压缩在低于自动阈值时也必须允许触发",
            ContextCompactor.shouldCompact(
                history = shortHistory,
                maxTurns = 30,
                threshold = 0.8f,
                lastPromptTokens = 500,
                contextWindowTokens = 64000,
                manual = true
            )
        )
    }
}
