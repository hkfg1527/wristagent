package com.example.myapplication.presentation.ui.chat

import com.example.myapplication.agent.contract.ConversationBlock
import com.example.myapplication.presentation.ui.RenderableConversationItem

/**
 * 空态引导的渲染指令（纯数据）：入口（问候卡下方两枚）与连接警示微行各自是否在场。
 *
 * 两条硬约束由判定保证：
 * - 入口**不进** conversationItems —— MessageEntranceState 的入场判定只认消息条目 key，
 *   入口卡天然无关（R2-1 任务规格的"不得误判成消息"由此成立）；
 * - 警示只在空态且 apiKey 未配置时渲染，已配置则整行不出现（判据 §4 G1）。
 */
data class EmptyStateGuidance(
    val entriesVisible: Boolean,
    val connectionWarningVisible: Boolean,
) {
    companion object {
        /** 全部不渲染：非空会话或调用方尚未接入判定时的中性值。 */
        val Hidden = EmptyStateGuidance(entriesVisible = false, connectionWarningVisible = false)
    }
}

/**
 * 空态引导的唯一判定来源（纯函数，不碰 Compose、不碰偏好存储）。
 *
 * 空态口径 = 整屏唯一条目是助手问候回合：单条**非流式、非用户**的纯文本块，
 * 不带思考/工具胶囊。刻意**不比较问候语原文**：恢复的历史会话与新建会话的开场
 * 都是同构的一条文本，比对原文只会让文案改动悄悄弄坏判定。
 */
object EmptyStatePolicy {

    /** 单个条目是否是问候回合。 */
    fun isGreetingTurn(item: RenderableConversationItem): Boolean {
        val turn = item as? RenderableConversationItem.AssistantTurn ?: return false
        if (turn.blocks.size != 1) return false
        val block = turn.blocks[0]
        return block is ConversationBlock.Text && !block.isUser && !block.isStreaming
    }

    /** 整屏是否处于空态：恰好只有问候回合一条。 */
    fun isGreetingOnly(items: List<RenderableConversationItem>): Boolean =
        items.size == 1 && isGreetingTurn(items[0])

    /**
     * 空态 + 密钥配置 → 该渲染什么。
     * [apiKeySet] 由调用方从 AgentPreferences.apiKey 读取（isNotBlank）。
     */
    fun resolve(items: List<RenderableConversationItem>, apiKeySet: Boolean): EmptyStateGuidance {
        if (!isGreetingOnly(items)) return EmptyStateGuidance.Hidden
        return EmptyStateGuidance(
            entriesVisible = true,
            connectionWarningVisible = !apiKeySet,
        )
    }
}
