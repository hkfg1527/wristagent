package com.example.myapplication.presentation.ui.chat

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 消息入场动效的入场判定契约（纯逻辑，动画本身豁免）。
 *
 * 判定规则只有三条：
 * 1. 第一次观察（冷启动/切会话恢复出的整份历史）是基线：在场消息全部视为旧消息，不入场；
 * 2. 基线之后新出现的 key 进入入场队列（entrancePendingKeys）；
 * 3. 入场队列里的 key 永久保留，靠条目自身的一次性标记保证只播一次
 *    （滚动回收再重组、旋转重建都靠 rememberSaveable 恢复，不再重播）。
 */
class MessageEntranceTest {

    // ---------------------------------------------------------------
    // 1. 基线：冷启动/恢复会话的历史消息不算新入场
    // ---------------------------------------------------------------

    @Test
    fun `首次观察是基线 历史消息不进入入场队列`() {
        val state = MessageEntranceState.initial().observe(listOf("m1", "m2", "m3"))

        assertTrue("首次观察必须立刻取基线", state.hasBaseline)
        assertTrue("历史消息一个都不许入场", state.entrancePendingKeys.isEmpty())
        assertEquals(setOf("m1", "m2", "m3"), state.seenKeys)
    }

    @Test
    fun `空列表首观察也取基线 随后第一条消息算新入场`() {
        val empty = MessageEntranceState.initial().observe(emptyList())
        assertTrue("空列表也要取基线", empty.hasBaseline)
        assertTrue(empty.entrancePendingKeys.isEmpty())

        val withFirstMessage = empty.observe(listOf("m1"))
        assertEquals(setOf("m1"), withFirstMessage.entrancePendingKeys)
    }

    // ---------------------------------------------------------------
    // 2. 基线后：只有新出现的 key 入场，旧 key 永不重播
    // ---------------------------------------------------------------

    @Test
    fun `基线后同键再观察不重复入场`() {
        val baseline = MessageEntranceState.initial().observe(listOf("a", "b"))

        val again = baseline.observe(listOf("a", "b"))
        assertTrue("同样的 key 第二次观察是流式重组，不是新消息", again.entrancePendingKeys.isEmpty())
    }

    @Test
    fun `追加新键只有新键进入入场队列`() {
        val state = MessageEntranceState.initial().observe(listOf("a", "b"))
            .observe(listOf("a", "b", "c"))

        assertEquals(setOf("c"), state.entrancePendingKeys)
        assertEquals(setOf("a", "b", "c"), state.seenKeys)
    }

    @Test
    fun `键乱序重排不产生新入场`() {
        val state = MessageEntranceState.initial().observe(listOf("a", "b"))
            .observe(listOf("b", "a"))

        assertTrue(state.entrancePendingKeys.isEmpty())
    }

    @Test
    fun `旧键从列表消失后重现不重播`() {
        val state = MessageEntranceState.initial().observe(listOf("a", "b"))
            .observe(listOf("a"))
            .observe(listOf("a", "b"))

        assertTrue("见过的 key 重现仍不许入场", state.entrancePendingKeys.isEmpty())
    }

    @Test
    fun `重复键入场队列不产生重复条目`() {
        val state = MessageEntranceState.initial().observe(listOf("a", "b"))
            .observe(listOf("x", "x"))

        assertEquals(setOf("x"), state.entrancePendingKeys)
    }

    @Test
    fun `空观察不改变入场队列`() {
        val state = MessageEntranceState.initial().observe(listOf("a"))
            .observe(emptyList())

        assertTrue(state.entrancePendingKeys.isEmpty())
        assertTrue(state.hasBaseline)
    }

    // ---------------------------------------------------------------
    // 3. 流式回复：回合 key 全程不变，逐 token 追加不算新入场
    // ---------------------------------------------------------------

    @Test
    fun `回合内多次观察同键只入场一次`() {
        var state = MessageEntranceState.initial().observe(listOf("user1"))
        repeat(20) { state = state.observe(listOf("user1", "turn1")) }

        assertEquals(
            "流式期间回合 key 稳定，入场队列只能有一条",
            setOf("turn1"),
            state.entrancePendingKeys
        )
    }

    // ---------------------------------------------------------------
    // 4. 落盘往返：状态保存/恢复后判定语义不变（旋转重建走同一条路）
    // ---------------------------------------------------------------

    @Test
    fun `保存恢复往返后基线与新入场判定不变`() {
        val before = MessageEntranceState.initial()
            .observe(listOf("a", "b"))
            .observe(listOf("a", "b", "c"))

        val restored = MessageEntranceState.restored(before.saved())

        assertTrue(restored.hasBaseline)
        assertEquals(before.seenKeys, restored.seenKeys)
        assertEquals(before.entrancePendingKeys, restored.entrancePendingKeys)

        val afterRestore = restored.observe(listOf("a", "b", "c", "d"))
        // 入场队列按设计永久累积（一次性播放由条目层 hasPlayed 收敛）：
        // c 在往返前就已进入队列、尚未被条目层消费，恢复后必须仍在队列里，
        // 这样"新消息到达时还没滚到视口"的场景，滚到它首次组树时仍能播入场。
        // 往返真正要验证的是恢复后判定语义不丢：d 是恢复后新出现、c 是恢复前就在队列 —— 两者都在。
        assertEquals(setOf("c", "d"), afterRestore.entrancePendingKeys)
    }

    @Test
    fun `保存空基线状态恢复后仍是未取基线`() {
        val restored = MessageEntranceState.restored(MessageEntranceState.initial().saved())

        assertFalse("未观察前必须还没取基线", restored.hasBaseline)
        assertTrue(restored.entrancePendingKeys.isEmpty())
    }
}
