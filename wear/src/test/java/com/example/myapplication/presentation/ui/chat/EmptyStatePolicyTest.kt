package com.example.myapplication.presentation.ui.chat

import com.example.myapplication.agent.contract.ConversationBlock
import com.example.myapplication.presentation.DEFAULT_SESSION_PROMPT
import com.example.myapplication.presentation.ui.RenderableConversationItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 空态引导判定的契约测试（R2-1）。
 *
 * 判定是纯函数（[EmptyStatePolicy]），不碰 Compose、不碰偏好存储：
 * - 空态 = 整屏唯一条目是助手问候回合（单条非流式纯文本、无用户气泡、无工具/思考胶囊）；
 * - 入口按钮（配置连接 / 打开设置）在主屏永不渲染（entriesVisible 恒为 false，主屏仅保留纯文本交互与底栏球体/两翼）；
 * - 连接警示微行只在空态且 apiKey 未配置时渲染；
 * - 非空会话两者都不出现，且问候判定不得把入口/消息误判（入口根本不进条目列表）。
 */
class EmptyStatePolicyTest {

    // ==================== 固定构件 ====================

    /** 与 ChatUiState.initial / ChatViewModel.createNewSession 同构的问候回合。 */
    private fun greetingTurn(
        key: String = "init_0",
        blockId: String = "init_0",
        content: String = DEFAULT_SESSION_PROMPT,
        isStreaming: Boolean = false,
    ): RenderableConversationItem.AssistantTurn = RenderableConversationItem.AssistantTurn(
        key = key,
        blocks = listOf(
            ConversationBlock.Text(id = blockId, content = content, isStreaming = isStreaming)
        )
    )

    private fun userPrompt(text: String = "帮我看看电量", id: String = "u_1"): RenderableConversationItem =
        RenderableConversationItem.UserPrompt(
            ConversationBlock.Text(id = id, content = text, isUser = true)
        )

    private fun assistantReply(text: String = "电量充足", id: String = "a_1"): RenderableConversationItem =
        RenderableConversationItem.AssistantTurn(
            key = id,
            blocks = listOf(ConversationBlock.Text(id = id, content = text))
        )

    private fun toolCall(): ConversationBlock =
        ConversationBlock.ToolCall(id = "t_1", toolName = "query_time_weather", argsJson = "{}")

    // ==================== isGreetingTurn：单回合判定 ====================

    @Test
    fun greetingTurn_isRecognizedOnFreshSession() {
        assertTrue(EmptyStatePolicy.isGreetingTurn(greetingTurn()))
    }

    @Test
    fun greetingTurn_rejectsUserPrompt() {
        assertFalse(EmptyStatePolicy.isGreetingTurn(userPrompt() as RenderableConversationItem))
    }

    @Test
    fun greetingTurn_rejectsMultiBlockTurn() {
        val turn = RenderableConversationItem.AssistantTurn(
            key = "a_1",
            blocks = listOf(
                ConversationBlock.Text(id = "a_1", content = "回答正文"),
                toolCall()
            )
        )
        assertFalse("带工具胶囊的回合不是问候卡", EmptyStatePolicy.isGreetingTurn(turn))
    }

    @Test
    fun greetingTurn_rejectsStreamingBlock() {
        assertFalse("流式中的文本不算已落定的问候", EmptyStatePolicy.isGreetingTurn(greetingTurn(isStreaming = true)))
    }

    @Test
    fun greetingTurn_acceptsAnyContentText() {
        // 判定不比较问候语原文：恢复的历史会话 / 新会话共用同构的"单条非流式纯文本"开场。
        assertTrue(EmptyStatePolicy.isGreetingTurn(greetingTurn(content = "自定义开场白")))
    }

    @Test
    fun greetingTurn_acceptsNewSessionPromptEvenWithRandomUuidBlockId() {
        val newSessionPrompt = greetingTurn(
            key = "uuid-session-1",
            blockId = "uuid-session-1",
            content = DEFAULT_SESSION_PROMPT,
        )
        assertTrue(EmptyStatePolicy.isGreetingTurn(newSessionPrompt))
    }

    @Test
    fun greetingTurn_rejectsSingleErrorOrAssistantReplyWithNonInitId() {
        assertFalse(
            "单条错误提示不得误判为问候卡",
            EmptyStatePolicy.isGreetingTurn(
                assistantReply(text = "未配置 API Key，请按住底栏上滑或点击右副键进入设置填入密钥。", id = "err_no_key")
            )
        )
        assertFalse(
            "单条普通助手回复不得误判为问候卡",
            EmptyStatePolicy.isGreetingTurn(assistantReply(text = "电量充足", id = "a_1"))
        )
    }

    @Test
    fun notGreetingOnly_whenScreenHasOnlySingleErrorOrReply() {
        val errorOnly = listOf(assistantReply(text = "请求超时，请检查网络后重试", id = "err_timeout"))
        assertFalse(EmptyStatePolicy.isGreetingOnly(errorOnly))
        assertEquals(EmptyStateGuidance.Hidden, EmptyStatePolicy.resolve(errorOnly, apiKeySet = false))
    }

    // ==================== isGreetingOnly：整屏空态判定 ====================

    @Test
    fun greetingOnly_whenScreenHasExactlyTheGreeting() {
        assertTrue(EmptyStatePolicy.isGreetingOnly(listOf(greetingTurn())))
    }

    @Test
    fun notGreetingOnly_whenEmptyList() {
        assertFalse(EmptyStatePolicy.isGreetingOnly(emptyList()))
    }

    @Test
    fun notGreetingOnly_whenUserPromptPresent() {
        assertFalse(
            "有用户消息就不是空态（判据 §4 G3：非空会话不显示入口与警示）",
            EmptyStatePolicy.isGreetingOnly(listOf(greetingTurn(), userPrompt()))
        )
    }

    @Test
    fun notGreetingOnly_whenAssistantReplyFollows() {
        assertFalse(
            EmptyStatePolicy.isGreetingOnly(listOf(greetingTurn(), assistantReply()))
        )
    }

    // ==================== resolve：入口 + 警示的渲染指令 ====================

    @Test
    fun resolve_emptyAndKeyUnset_hidesEntriesAndShowsWarning() {
        val guidance = EmptyStatePolicy.resolve(listOf(greetingTurn()), apiKeySet = false)
        assertFalse("主屏纯文本交互，空态不得渲染底部入口按钮", guidance.entriesVisible)
        assertTrue("空态且密钥未配置必须给警示微行", guidance.connectionWarningVisible)
    }

    @Test
    fun resolve_emptyAndKeySet_hidesEntriesWithoutWarning() {
        val guidance = EmptyStatePolicy.resolve(listOf(greetingTurn()), apiKeySet = true)
        assertFalse("主屏纯文本交互，空态不得渲染底部入口按钮", guidance.entriesVisible)
        assertFalse("密钥已配置时整行警示不渲染", guidance.connectionWarningVisible)
    }

    @Test
    fun resolve_nonEmptyConversation_hidesEverything() {
        val withUser = EmptyStatePolicy.resolve(listOf(greetingTurn(), userPrompt()), apiKeySet = false)
        assertEquals(false, withUser.entriesVisible)
        assertEquals(false, withUser.connectionWarningVisible)

        val assistantOnly = EmptyStatePolicy.resolve(listOf(greetingTurn(), assistantReply()), apiKeySet = true)
        assertEquals(false, assistantOnly.entriesVisible)
        assertEquals(false, assistantOnly.connectionWarningVisible)
    }

    @Test
    fun resolve_hiddenConstantMatchesNoRender() {
        assertEquals(false, EmptyStateGuidance.Hidden.entriesVisible)
        assertEquals(false, EmptyStateGuidance.Hidden.connectionWarningVisible)
    }

    @Test
    fun initialCenterItemIndex_startsAtZeroForFreshEmptyStateAndKeepsLastForConversation() {
        val freshEmpty = EmptyStatePolicy.resolve(listOf(greetingTurn()), apiKeySet = false)
        assertEquals(0, EmptyStatePolicy.initialCenterItemIndex(Int.MAX_VALUE, freshEmpty))
        assertEquals(Int.MAX_VALUE, EmptyStatePolicy.initialCenterItemIndex(Int.MAX_VALUE, EmptyStateGuidance.Hidden))
        assertEquals(3, EmptyStatePolicy.initialCenterItemIndex(3, freshEmpty))
    }
}
