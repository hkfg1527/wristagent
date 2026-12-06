package com.example.myapplication.presentation.ui.settings

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * R1-1 滑杆写盘节流器的行为规格。
 *
 * 只测纯逻辑：写盘动作与时间源都由构造注入，不依赖 Android / Compose / Robolectric。
 * 钉的是 R1-1 的判据：拖动中不写盘；值稳定满窗写一次且值为最后一次；页面离开 flush
 * 补写未落盘值且幂等；越界值不落盘；cancel 不落盘。
 *
 * 官方 Wear `Slider`（compose-material3 1.7.1）没有 `onValueChangeFinished`，
 * 它是逐段步进器、只发 `onValueChange`，所以"拖动结束"由"值稳定 ≥[SliderSettleMillis]"与
 * "页面离开 flush"两个时机共同承担，两者都落到同一个 `pending`，先到先写、写了即清。
 */
class SliderCommitThrottlerTest {

    /** 时间源与写盘动作都可注入的最小挂具；取值区间固定 0..10。 */
    private class Harness {
        var now = 0L
        val writes = mutableListOf<Float>()
        val throttler = SliderCommitThrottler(
            min = 0f,
            max = 10f,
            commit = { writes += it },
            nowMillis = { now },
        )
    }

    @Test
    fun dragChangesDoNotWriteUntilSettled() {
        val h = Harness()
        repeat(20) { i ->
            h.now += 10L // 每次改值间隔 10ms，都短于 150ms 稳定窗
            assertTrue("区间内取值应被接受", h.throttler.onValueChange(0.5f * (i + 1)))
        }
        assertEquals("拖动中不得写盘", 0, h.writes.size)
    }

    @Test
    fun settledValueCommitsExactlyOnceWithTheLastValue() {
        val h = Harness()
        repeat(20) { i ->
            h.now += 10L
            h.throttler.onValueChange(0.5f * (i + 1)) // 末次正好是上界 10（边界值有效）
        }
        h.now += 150L // 稳定满 150ms
        assertTrue("稳定满窗后应写盘一次", h.throttler.commitIfSettled())
        assertEquals("写盘值必须是最后一次拖动值", listOf(10f), h.writes)
        assertFalse("已写盘后再调用不得重复写", h.throttler.commitIfSettled())
        assertEquals(1, h.writes.size)
    }

    @Test
    fun commitIfSettledWaitsForTheFullSettleWindow() {
        val h = Harness()
        h.throttler.onValueChange(5f)
        h.now += SliderSettleMillis - 1L
        assertFalse("稳定窗未满时不得写盘", h.throttler.commitIfSettled())
        assertEquals(0, h.writes.size)
        h.now += 1L
        assertTrue(h.throttler.commitIfSettled())
        assertEquals(listOf(5f), h.writes)
    }

    @Test
    fun flushWritesTheLastPendingValueExactlyOnce() {
        val h = Harness()
        repeat(5) { h.now += 10L; h.throttler.onValueChange(2f + it) } // 末次 6f
        assertEquals("flush 前不得已写盘", 0, h.writes.size)
        assertTrue("页面离开 flush 必须补写未落盘值", h.throttler.flush())
        assertEquals("补写的是最后一次拖动值", listOf(6f), h.writes)
        assertFalse("flush 幂等：再 flush 不得重复写", h.throttler.flush())
        assertEquals(1, h.writes.size)
    }

    @Test
    fun outOfRangeValuesAreRejectedAndNeverWritten() {
        val h = Harness()
        assertTrue("下界值有效", h.throttler.onValueChange(0f))
        assertFalse("低于下界必须拒收", h.throttler.onValueChange(-0.1f))
        assertFalse("高于上界必须拒收", h.throttler.onValueChange(10.1f))
        assertTrue("上界值有效", h.throttler.onValueChange(10f))
        assertTrue(h.throttler.flush())
        assertEquals("越界值不得落盘，落盘的是最后一次有效值", listOf(10f), h.writes)
    }

    @Test
    fun cancelDiscardsPendingWithoutWriting() {
        val h = Harness()
        h.throttler.onValueChange(7f)
        h.throttler.cancel()
        assertFalse("cancel 后 flush 不得写盘", h.throttler.flush())
        assertEquals(0, h.writes.size)
        // cancel 只作废当前待写值，不影响后续拖动
        h.now += 10L
        assertTrue(h.throttler.onValueChange(8f))
        assertTrue(h.throttler.flush())
        assertEquals(listOf(8f), h.writes)
    }
}
