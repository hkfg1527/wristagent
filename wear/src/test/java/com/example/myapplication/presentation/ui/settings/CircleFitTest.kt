package com.example.myapplication.presentation.ui.settings

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 圆屏收边的可执行规格（纯函数，不需要设备）。
 *
 * 钉三件事：
 * 1. 屏幕正中不缩、不淡（系数必须是 1，否则页面整体变小变灰）；
 * 2. 越靠边缩得越小，且**不低于下限**（下限是"还读得清"的边界）；
 * 3. 贴到圆弧时淡到 0（几何上不可能缩进去，只能靠淡出，见 `CircleFit.kt` 的注释）。
 */
class CircleFitTest {

    private val w = 384f
    private val h = 384f

    @Test
    fun theMiddleOfTheScreenIsNeitherScaledNorFaded() {
        assertEquals("正中一行必须原样显示", 1f, circleFitScale(170f, 214f, 344f, h), 1e-4f)
        assertEquals("正中一行必须完全不透明", 1f, circleFadeAlpha(192f, h), 1e-4f)
    }

    @Test
    fun scaleShrinksTowardsTheEdgesAndNeverGoesBelowTheFloor() {
        val center = circleFitScale(170f, 214f, 344f, h)
        val lower = circleFitScale(250f, 300f, 344f, h)
        val bottom = circleFitScale(340f, 383f, 344f, h)
        assertTrue("越往边应越小：$center / $lower / $bottom", center >= lower && lower >= bottom)
        assertTrue("不得低于下限", bottom >= 0.72f)
    }

    @Test
    fun scaleUsesTheNarrowestOfTopMiddleBottom() {
        // 上边已经在圆外（y=0 处弦宽 0），只有中线还在圆内 —— 必须按上边算，而不是按中线
        val straddling = circleFitScale(-8f, 40f, 344f, h)
        assertEquals("跨出圆弧的行取最窄处，直接压到下限", 0.72f, straddling, 1e-4f)
    }

    @Test
    fun aRowWiderThanTheChordGetsShrunkToFit() {
        // y≈100 处弦宽约 337px；一条满宽 384 的行必须缩到 ≤ 337/384
        val scale = circleFitScale(90f, 150f, 384f, h)
        assertTrue("该处必须缩（实际 $scale）", scale < 1f)
        assertTrue(
            "缩放后宽度不得超过弦宽：${384f * scale} vs 337",
            384f * scale <= chordWidthAt(120f, 192f) + 1f,
        )
    }

    @Test
    fun degenerateScreensDoNotCrashOrDistort() {
        assertEquals(1f, circleFitScale(0f, 10f, 0f, 0f), 1e-4f)
        assertEquals(0f, chordWidthAt(0f, 0f), 1e-4f)
    }

    @Test
    fun fadeReachesZeroOnlyAtTheVeryEdge() {
        assertEquals("圆心附近不淡", 1f, circleFadeAlpha(192f, h), 1e-4f)
        assertEquals("d=0.6 仍全不透明", 1f, circleFadeAlpha(192f - 0.6f * 192f, h), 1e-4f)
        assertEquals("贴边必须淡到 0（否则圆边会出现一刀切）", 0f, circleFadeAlpha(1f, h), 1e-4f)
        // 单调：越靠边越淡
        val near = circleFadeAlpha(192f - 0.75f * 192f, h)
        val nearer = circleFadeAlpha(192f - 0.88f * 192f, h)
        assertTrue("越靠边越淡：$near / $nearer", near > nearer)
    }

    @Test
    fun fadeIsSymmetricTopAndBottom() {
        assertEquals(circleFadeAlpha(60f, h), circleFadeAlpha(324f, h), 1e-4f)
        assertEquals(circleFitScale(60f, 100f, 344f, h), circleFitScale(284f, 324f, 344f, h), 1e-4f)
    }
}
