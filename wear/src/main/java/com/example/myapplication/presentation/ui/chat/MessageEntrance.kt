package com.example.myapplication.presentation.ui.chat

import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver

/**
 * 消息入场动效的判定状态（纯数据 + 纯函数，唯一来源）。
 *
 * 三条判定规则（测试契约见 MessageEntranceTest）：
 * 1. **基线**：第一次观察（冷启动、切会话恢复出的整份历史）把在场 key 全部记为"已见"，
 *    一条都不入场 —— 历史消息不许在冷启动/翻会话时集体弹出；
 * 2. **新入场**：基线之后才出现的 key 进入 [entrancePendingKeys]；
 * 3. **只播一次由条目层保证**：本状态里的入场队列永久保留（不会因为观察或重排被清掉），
 *    真正的"只播一次"靠 AnimatedMessageCard 里 rememberSaveable 的一次性标记 ——
 *    ScalingLazyColumn 视口回收后重组、屏幕旋转重建，都会恢复标记而不是重播。
 *
 * 观察必须是幂等纯推进：同一份 key 列表反复 observe，状态不再变化。
 */
data class MessageEntranceState(
    /** 见过的全部条目 key（用户气泡 = block id，助手回合 = 首块 id，见 itemKeyOf）。 */
    val seenKeys: Set<String> = emptySet(),
    /** 等待/正在进行入场动效的 key：条目层用它决定要不要播入场，播不播再由一次性标记收敛成一次。 */
    val entrancePendingKeys: Set<String> = emptySet(),
    /** 是否已取基线。false = 还没观察过任何列表。 */
    val hasBaseline: Boolean = false
) {
    /**
     * 用当前条目 key 列表推进状态（纯函数）。
     *
     * - 未取基线：全部记为已见，无人入场；
     * - 已取基线：只有没见过的 key 进入入场队列。
     */
    fun observe(currentKeys: List<String>): MessageEntranceState {
        if (!hasBaseline) {
            return copy(seenKeys = seenKeys + currentKeys, hasBaseline = true)
        }
        val newlyArrived = currentKeys.filterNot { it in seenKeys }
        if (newlyArrived.isEmpty()) return this
        return copy(
            seenKeys = seenKeys + newlyArrived,
            entrancePendingKeys = entrancePendingKeys + newlyArrived
        )
    }

    fun saved(): List<Any?> = listOf(seenKeys.toList(), entrancePendingKeys.toList(), hasBaseline)

    companion object {
        fun initial(): MessageEntranceState = MessageEntranceState()

        /** 从 [saved] 的产物恢复；列表元素与 [saved] 一一对应。 */
        fun restored(saved: List<Any?>): MessageEntranceState {
            val seen = (saved[0] as? List<*>)?.filterIsInstance<String>().orEmpty()
            val pending = (saved[1] as? List<*>)?.filterIsInstance<String>().orEmpty()
            val baseline = saved[2] as? Boolean ?: false
            return MessageEntranceState(
                seenKeys = seen.toSet(),
                entrancePendingKeys = pending.toSet(),
                hasBaseline = baseline
            )
        }

        /**
         * rememberSaveable 的 Saver：旋转/进程重建后判定语义与内存态完全一致
         * （旋转不重播的判定层根基）。
         */
        val Saver: Saver<MessageEntranceState, Any> = listSaver(
            save = { it.saved() },
            restore = { restored(it) }
        )
    }
}
