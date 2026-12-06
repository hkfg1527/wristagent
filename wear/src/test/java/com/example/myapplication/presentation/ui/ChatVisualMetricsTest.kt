package com.example.myapplication.presentation.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** 聊天页几何：气泡不许贴圆周、主键图形必须够大。 */
class ChatVisualMetricsTest {

    @Test
    fun bubbleKeepsMoreThanTwentyFourDpOffEachEdgeOnTheRealWatch() {
        // 233dp 屏、184dp 气泡：左右各 24.5dp（旧值 200dp 只剩 3.4dp 到圆周）
        assertEquals(24.5f, ChatVisualMetrics.sideGutterDp(233f), 0.05f)
        assertTrue(ChatVisualMetrics.sideGutterDp(233f) >= 24f)
    }

    @Test
    fun narrowScreensNeverProduceNegativeGutters() {
        assertEquals(0f, ChatVisualMetrics.sideGutterDp(120f), 0.001f)
    }

    @Test
    fun bubbleTextWidthIsTheBubbleMinusBothPaddings() {
        assertEquals(156f, ChatVisualMetrics.bubbleTextWidthDp(), 0.001f)
        assertEquals(184f - 14f * 2f, ChatVisualMetrics.bubbleTextWidthDp(), 0.001f)
    }

    @Test
    fun orbGlyphTakesAtLeastFortyPercentOfTheKeyDiameter() {
        assertTrue("比例 " + ChatVisualMetrics.orbGlyphRatio(), ChatVisualMetrics.orbGlyphRatio() >= 0.4f)
        assertTrue(ChatVisualMetrics.orbGlyphRatio() < 0.5f)
        assertEquals(22f, ChatVisualMetrics.OrbGlyphDp, 0.001f)
    }

    @Test
    fun orbGlyphRatioIsSafeForDegenerateSizes() {
        assertEquals(0f, ChatVisualMetrics.orbGlyphRatio(0f), 0.001f)
        assertEquals(1f, ChatVisualMetrics.orbGlyphRatio(10f, 20f), 0.001f)
    }

    @Test
    fun officialFivePointTwoPercentPaddingExpands192DpListTo172DpAndAgentTextTo148Dp() {
        val pad192 = ChatVisualMetrics.listHorizontalPaddingDp(192f)
        val content192 = ChatVisualMetrics.listContentWidthDp(192f)
        val agentText192 = ChatVisualMetrics.agentTextWidthDp(content192)
        assertEquals(192f * 0.052f, pad192, 0.05f)
        assertTrue("192dp 屏内容宽应 >= 172dp，实际 $content192", content192 >= 172f)
        assertTrue("192dp 屏助手正文宽应 >= 148dp，实际 $agentText192", agentText192 >= 148f)

        val content240 = ChatVisualMetrics.listContentWidthDp(240f)
        val agentText240 = ChatVisualMetrics.agentTextWidthDp(content240)
        assertTrue("240dp 屏内容宽应 >= 215dp，实际 $content240", content240 >= 215f)
        assertTrue("240dp 屏助手正文宽应 >= 191dp，实际 $agentText240", agentText240 >= 191f)

        assertEquals(0f, ChatVisualMetrics.listContentWidthDp(0f), 0.001f)
        assertEquals(0f, ChatVisualMetrics.agentTextWidthDp(10f), 0.001f)
    }
}
