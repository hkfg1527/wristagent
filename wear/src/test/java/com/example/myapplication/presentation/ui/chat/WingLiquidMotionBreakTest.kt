package com.example.myapplication.presentation.ui.chat

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * 融球"断开 / 融合"过程的单调性契约（先红后绿）。
 *
 * 真机症状（2026-12-12）：液桥在快断开的边缘弹三下才断开。
 * 官方规则（m3.material.io + wear material3 1.7.1 字节码）：
 *  - spatial 弹簧（0.70~0.80）会过冲；effects / standard 弹簧阻尼 = 1.0，完全无回弹；
 *  - 驱动"断开"的量就是两球距离（= 两翼进度 × 翼心偏移），一旦过冲，颈部就会反复形成 / 断开。
 * 所以这里用**生产规格本身**做 60fps 解析仿真（与 Compose SpringSpec 同解），钉死：
 * 距离序列单调不回升、不过冲；中途反向改道也不许越过落点；受击只许单峰。
 */
class WingLiquidMotionBreakTest {

    @Test
    fun theBreakDriverIsCriticallyDamped() {
        val spring = WingLiquidMotion.progressSpring()
        assertEquals(
            "驱动断开的两翼进度必须 dampingRatio = 1.0（单调、无回弹）；0.7~0.8 的空间阻尼会让颈部反复粘连",
            1f,
            spring.dampingRatio,
            0f,
        )
        assertEquals(
            "刚度取官方 standard defaultSpatial / expressive defaultEffects 首档 500",
            500f,
            spring.stiffness,
            0f,
        )
    }

    @Test
    fun expandingDistanceNeverRebounds() {
        val spring = WingLiquidMotion.progressSpring()
        val progress = frames(0f, 1f, spring.dampingRatio, spring.stiffness)
        val distance = progress.map { it * WingContainerTransformMath.WingCenterOffsetXDp.value }
        assertMonotonic(distance, rising = true, label = "展开时的两球距离")
        assertTrue(
            "展开距离不许越过落点（过冲 = 颈部断开后又粘回去）：峰值 " + progress.maxOrNull(),
            progress.all { it <= 1f + 1e-4f },
        )
    }

    @Test
    fun retractingDistanceNeverRebounds() {
        val spring = WingLiquidMotion.progressSpring()
        val progress = frames(1f, 0f, spring.dampingRatio, spring.stiffness)
        val distance = progress.map { it * WingContainerTransformMath.WingCenterOffsetXDp.value }
        assertMonotonic(distance, rising = false, label = "收回时的两球距离")
        assertTrue(
            "收回距离不许越过主球心（过冲 = 两翼穿到对侧再弹回来）：谷值 " + progress.minOrNull(),
            progress.all { it >= -1e-4f },
        )
    }

    @Test
    fun aFastReversalStillLandsWithoutOvershoot() {
        val spring = WingLiquidMotion.progressSpring()
        val v0 = WingLiquidMotion.clampedInitialVelocity(
            current = 0.9f,
            target = 1f,
            velocity = 8.6f,
            stiffness = spring.stiffness,
        )
        val progress = frames(0.9f, 1f, spring.dampingRatio, spring.stiffness, initialVelocity = v0)
        assertTrue(
            "带着朝目标的初速改道时也不许越过落点：峰值 " + progress.maxOrNull(),
            progress.all { it <= 1f + 1e-4f },
        )
        assertMonotonic(progress, rising = true, label = "高速改道后的进度")
    }

    @Test
    fun theClampOnlyLimitsVelocityThatWouldOvershoot() {
        val stiffness = WingLiquidMotion.progressSpring().stiffness
        val critical = sqrt(stiffness) * 0.5f
        assertEquals(
            "背离目标的速度不动（保留动量，弹道先减速再折返）",
            -3f,
            WingLiquidMotion.clampedInitialVelocity(0.4f, 1f, -3f, stiffness),
            0f,
        )
        assertEquals(
            "低于临界速度的速度不动",
            critical * 0.9f,
            WingLiquidMotion.clampedInitialVelocity(0.5f, 1f, critical * 0.9f, stiffness),
            1e-4f,
        )
        assertEquals(
            "超过临界速度（ω0 × 剩余距离）的初速夹到临界",
            critical,
            WingLiquidMotion.clampedInitialVelocity(0.5f, 1f, critical * 3f, stiffness),
            1e-4f,
        )
        assertEquals(
            "已经到位时初速归零",
            0f,
            WingLiquidMotion.clampedInitialVelocity(1f, 1f, 5f, stiffness),
            0f,
        )
    }

    @Test
    fun theImpactSwellIsOneBumpWithoutRebound() {
        var peak = 1f
        var peakT = 0f
        var t = 0f
        while (t <= 1f) {
            val scale = WingLiquidMotion.impactScale(t)
            assertTrue("受击不许压到静息以下（那是回弹）：t=" + t + " scale=" + scale, scale >= 1f - 1e-4f)
            if (scale > peak) {
                peak = scale
                peakT = t
            }
            t += 0.005f
        }
        assertTrue("受击仍要有一次可见的外扩（3%~8%）：峰值 " + peak, peak in 1.03f..1.08f)
        var previous = peak
        t = peakT
        while (t <= 1f) {
            val scale = WingLiquidMotion.impactScale(t)
            assertTrue("峰值之后必须单调收稳，不许第二拍：t=" + t + " scale=" + scale, scale <= previous + 1e-4f)
            previous = scale
            t += 0.005f
        }
        assertEquals("受击结束必须回到静息", 1f, WingLiquidMotion.impactScale(1f), 0.01f)
    }

    private fun assertMonotonic(values: List<Float>, rising: Boolean, label: String) {
        for (i in 1 until values.size) {
            val delta = values[i] - values[i - 1]
            if (rising) {
                assertTrue(label + " 在第 " + i + " 帧回落：" + values[i - 1] + " → " + values[i], delta >= -1e-4f)
            } else {
                assertTrue(label + " 在第 " + i + " 帧反弹：" + values[i - 1] + " → " + values[i], delta <= 1e-4f)
            }
        }
    }

    /** 60fps 解析仿真（欠阻尼 / 临界阻尼通解，初速可给）。 */
    private fun frames(
        start: Float,
        target: Float,
        dampingRatio: Float,
        stiffness: Float,
        initialVelocity: Float = 0f,
        frameCount: Int = 90,
    ): List<Float> {
        val omega = sqrt(stiffness)
        val x0 = start - target
        return (0..frameCount).map { i ->
            val t = i * FrameMs / 1000f
            if (dampingRatio < 1f) {
                val omegaD = omega * sqrt(1f - dampingRatio * dampingRatio)
                val decay = exp(-dampingRatio * omega * t)
                val c = (initialVelocity + dampingRatio * omega * x0) / omegaD
                target + decay * (x0 * cos(omegaD * t) + c * sin(omegaD * t))
            } else {
                target + exp(-omega * t) * (x0 + (initialVelocity + omega * x0) * t)
            }
        }
    }

    private companion object {
        const val FrameMs = 1000f / 60f
    }
}
