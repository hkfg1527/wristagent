package com.example.myapplication.presentation.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 顶部时钟渐变遮罩的契约（0.0.0.326 补测，此前只有实现没有测试）。
 *
 * 真机症状（0.0.0.315 之前）：正文从时钟底下滚过时与时刻叠字。
 * 旧实现 28dp 的遮罩在 0.55 处就已衰减到 0.42，等于没盖住；现在 36dp、
 * 停靠点 0.94 / 0.72 / 0.25 / 0，顶端够实、边缘全透明渐出（不是硬切黑带）。
 */
class TopClockMaskTest {

    @Test
    fun theMaskIs36DpTall() {
        assertEquals("遮罩高度变了就是在改设计稿", 36f, TopClockMask.HeightDp, 0f)
    }

    @Test
    fun theStopsCoverTopToBottomWithMonotonicFade() {
        val stops = TopClockMask.Stops
        assertEquals("第一个停靠点必须在顶端", 0f, stops.first().fraction, 0f)
        assertEquals("最后一个停靠点必须在底端", 1f, stops.last().fraction, 0f)
        for (index in 1 until stops.size) {
            assertTrue(
                "停靠点位置必须严格递增（第 $index 个）：${stops[index - 1]} -> ${stops[index]}",
                stops[index].fraction > stops[index - 1].fraction,
            )
            assertTrue(
                "不透明度必须单调不增（第 $index 个）：${stops[index - 1]} -> ${stops[index]}",
                stops[index].alpha <= stops[index - 1].alpha,
            )
        }
        assertEquals("顶端必须够实（0.94）", 0.94f, stops.first().alpha, 0f)
        assertEquals("底端必须全透明（否则是一条黑带）", 0f, stops.last().alpha, 0f)
    }

    @Test
    fun alphaAtHitsEveryStopAndInterpolatesBetweenThem() {
        for (stop in TopClockMask.Stops) {
            assertEquals(
                "停靠点 ${stop.fraction} 处必须就是它的不透明度",
                stop.alpha,
                TopClockMask.alphaAt(stop.fraction),
                1e-5f,
            )
        }
        // 0 与 0.52 的中点：0.94 与 0.72 的线性中点 = 0.83
        assertEquals("停靠点之间必须线性插值", 0.83f, TopClockMask.alphaAt(0.26f), 1e-4f)
        // 0.78 与 1 的中点：0.25 与 0 的中点 = 0.125
        assertEquals(0.125f, TopClockMask.alphaAt(0.89f), 1e-4f)
    }

    @Test
    fun alphaAtClampsOutsideTheRange() {
        assertEquals(0.94f, TopClockMask.alphaAt(-3f), 0f)
        assertEquals(0f, TopClockMask.alphaAt(7f), 0f)
    }

    @Test
    fun theMaskIsAlmostGoneBeforeTheFirstTextLine() {
        // 设计口径：时钟字形占 y 12..46px，遮罩必须在 0.78 处已经衰减到 0.25 以下，
        // 否则正文第一行会被压暗成"标题"
        assertTrue(
            "0.78 处必须已衰减到 ≤0.25（实得 ${TopClockMask.alphaAt(0.78f)}）",
            TopClockMask.alphaAt(0.78f) <= 0.25f,
        )
        var previous = TopClockMask.alphaAt(0f)
        var step = 0f
        while (step <= 1f) {
            val current = TopClockMask.alphaAt(step)
            assertTrue("遮罩沿纵向必须单调不增：$step 处回升了", current <= previous + 1e-6f)
            previous = current
            step += 0.01f
        }
    }
}
