package com.example.myapplication.presentation.ui.chat

import com.example.myapplication.presentation.ui.BottomBarVisualMetrics
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * 翼面色调的连续性契约（先红后绿）。
 *
 * 真机症状（2026-12-12）：白色按钮收回时直接变成黑色按钮，没有颜色渐变。
 * 官方规则：颜色 / 不透明度只许走 effects 弹簧（阻尼 1.0，绝不过冲）；
 * 落定深色必须在翼盘离开主球之后才允许开始，飞行与融合全程保持液态白。
 */
class WingLiquidToneTest {

    @Test
    fun theToneRidesAnEffectsSpring() {
        val spec = WingLiquidMotion.toneSpec()
        assertEquals("颜色只许走 effects 弹簧：阻尼 1.0，绝不过冲", 1f, spec.dampingRatio, 0f)
        assertEquals("刚度取官方 expressive defaultEffects 首档 500", 500f, spec.stiffness, 0f)
    }

    @Test
    fun theToneChangesEveryFrameWithoutJumpingOrRebounding() {
        val spec = WingLiquidMotion.toneSpec()
        val tone = frames(1f, 0f, spec.dampingRatio, spec.stiffness)
        var maxStep = 0f
        for (i in 1 until tone.size) {
            val step = abs(tone[i] - tone[i - 1])
            if (step > maxStep) maxStep = step
            assertTrue("色调不许回弹：第 " + i + " 帧 " + tone[i - 1] + " → " + tone[i], tone[i] <= tone[i - 1] + 1e-5f)
        }
        assertTrue("逐帧变化量 " + maxStep + " 过大：看起来就是一帧切色", maxStep <= 0.2f)
        assertTrue("色调不许越过纯白（过冲）：谷值 " + tone.minOrNull(), tone.all { it >= -1e-4f })
        val midFrames = tone.count { it < 0.999f && it > 0.001f }
        assertTrue("过渡必须铺满至少 8 帧才算渐变：只有 " + midFrames + " 帧在中间", midFrames >= 8)
    }

    @Test
    fun retractAlwaysAimsAtLiquidWhite() {
        for (progress in listOf(0f, 0.3f, 0.7f, 0.9f, 1f)) {
            assertEquals(
                "收回方向的目标色调必须恒为液态白（先变白、再融合）：p=" + progress,
                0f,
                WingLiquidMotion.toneGoal(progress, expanding = false),
                1e-4f,
            )
        }
    }

    @Test
    fun expandingStaysWhiteUntilTheWingDiscLeavesTheOrb() {
        val orbR = BottomBarVisualMetrics.orbVisualRadiusDp
        val wingR = BottomBarVisualMetrics.wingVisualRadiusDp
        val offset = WingContainerTransformMath.WingCenterOffsetXDp.value
        val scaleStart = MetaballFieldMath.WING_SCALE_START
        // 翼盘与主球刚好不再重叠的进度：offset·p = orbR + wingR·(scaleStart + (1 − scaleStart)·p)
        val overlapEnd = (orbR + wingR * scaleStart) / (offset - wingR * (1f - scaleStart))
        assertTrue("几何自检：重叠区间应落在 0.8~0.86（实得 " + overlapEnd + "）", overlapEnd in 0.8f..0.86f)
        assertEquals("色调起变点必须就是翼盘离开主球的那一帧", overlapEnd, WingLiquidMotion.discOverlapProgress(), 1e-3f)
        for (progress in listOf(0f, 0.3f, 0.6f, 0.8f)) {
            assertEquals(
                "翼盘还压着主球时必须保持液态白：p=" + progress,
                0f,
                WingLiquidMotion.toneGoal(progress, expanding = true),
                1e-4f,
            )
        }
        assertEquals(
            "落定后交给深色翼面",
            1f,
            WingLiquidMotion.toneGoal(1f, expanding = true),
            1e-4f,
        )
    }

    /** 60fps 解析仿真（欠阻尼 / 临界阻尼通解，初速为 0）。 */
    private fun frames(
        start: Float,
        target: Float,
        dampingRatio: Float,
        stiffness: Float,
        frameCount: Int = 90,
    ): List<Float> {
        val omega = sqrt(stiffness)
        val x0 = start - target
        return (0..frameCount).map { i ->
            val t = i * FrameMs / 1000f
            if (dampingRatio < 1f) {
                val omegaD = omega * sqrt(1f - dampingRatio * dampingRatio)
                val decay = exp(-dampingRatio * omega * t)
                val c = dampingRatio * omega * x0 / omegaD
                target + decay * (x0 * cos(omegaD * t) + c * sin(omegaD * t))
            } else {
                target + exp(-omega * t) * (x0 + omega * x0 * t)
            }
        }
    }

    private companion object {
        const val FrameMs = 1000f / 60f
    }
}
