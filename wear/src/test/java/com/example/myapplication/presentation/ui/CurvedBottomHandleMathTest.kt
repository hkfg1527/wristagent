package com.example.myapplication.presentation.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 收起进度 → 贴底弧条绘制参数的插值 TDD（P-M3E M1 交付②）。
 *
 * 旧契约：alpha = ((p - 0.55f) / 0.30f).coerceIn(0f, 1f) * 0.62f —— 弧条要等坍缩进度
 * 越过 0.55 的硬门才开始淡入，主键收起与弧条成形是两段割裂的动效。
 * 新契约：弧条与坍缩进度**连续插值**（alpha 从 p=0.10 起经 smoothstep 软坡升到满幅），
 * sweep 仍为 18°→48° 的线性插值（几何不变量保留）。
 *
 * 红光口径（本轮禁跑 Gradle，lead 统一验证真红/真绿）：theArcIsContinuousThroughMidCollapse
 * 与 theOldFadeGateIsGone 两条在旧码下的必然结果是 alpha 恒为 0（见各断言注释）。
 */
class CurvedBottomHandleMathTest {

    @Test
    fun fullyExpandedHasNoArc() {
        val spec = CurvedBottomHandleMath.drawSpec(0f)
        assertEquals(0f, spec.alpha, 0f)
        assertEquals(CurvedBottomHandleMath.MinSweepDegrees, spec.sweepDegrees, 0f)
        assertEquals(0f, spec.radiusMix, 0f)
    }

    @Test
    fun fullyCollapsedShowsTheFullArc() {
        val spec = CurvedBottomHandleMath.drawSpec(1f)
        assertEquals(CurvedBottomHandleMath.MaxSweepDegrees, spec.sweepDegrees, 0f)
        assertEquals(CurvedBottomHandleMath.MaxAlpha, spec.alpha, 0f)
        assertEquals(1f, spec.radiusMix, 0f)
    }

    @Test
    fun theArcIsContinuousThroughMidCollapseWhereTheOldCodeStayedInvisible() {
        // 旧码 p=0.5：((0.5-0.55)/0.30).coerceIn(0,1)=0 → alpha 恒 0，此断言在旧实现下必红。
        // 新契约：p=0.5 落在 smoothstep 软坡中段，alpha ≈ 0.376。
        val spec = CurvedBottomHandleMath.drawSpec(0.5f)
        assertTrue("旧实现此处 alpha 恒为 0（>0.55 才淡入），连续插值契约必红", spec.alpha > 0.35f)
        assertEquals(0.376f, spec.alpha, 0.003f)
    }

    @Test
    fun theOldFadeGateAtFiftyFivePercentIsGone() {
        // 旧码 p=0.55 恰是 alpha 从 0 起跳的硬门（分母分子同时为 0）；新契约此处已有约 0.44 的分量。
        assertTrue(CurvedBottomHandleMath.drawSpec(0.55f).alpha > 0.4f)
    }

    @Test
    fun alphaStaysZeroBeforeTheRampStart() {
        assertEquals(0f, CurvedBottomHandleMath.drawSpec(0.05f).alpha, 0f)
    }

    @Test
    fun alphaGrowsMonotonicallyThroughTheRamp() {
        var previous = 0f
        for (step in 1..9) {
            val alpha = CurvedBottomHandleMath.drawSpec(step / 10f).alpha
            assertTrue("alpha 必须随坍缩进度单调上升（p=${step / 10f} 出现回落）", alpha >= previous)
            previous = alpha
        }
    }

    @Test
    fun sweepInterpolatesEighteenToFortyEightDegrees() {
        assertEquals(25.5f, CurvedBottomHandleMath.drawSpec(0.25f).sweepDegrees, 0.001f)
        assertEquals(40.5f, CurvedBottomHandleMath.drawSpec(0.75f).sweepDegrees, 0.001f)
    }

    @Test
    fun radiusMixFollowsTheCollapseProgress() {
        assertEquals(0.25f, CurvedBottomHandleMath.drawSpec(0.25f).radiusMix, 0.001f)
        assertEquals(0.75f, CurvedBottomHandleMath.drawSpec(0.75f).radiusMix, 0.001f)
    }

    @Test
    fun outOfRangeProgressIsClamped() {
        val below = CurvedBottomHandleMath.drawSpec(-0.5f)
        val above = CurvedBottomHandleMath.drawSpec(1.7f)
        assertEquals(0f, below.alpha, 0f)
        assertEquals(CurvedBottomHandleMath.MaxSweepDegrees, above.sweepDegrees, 0f)
        assertEquals(CurvedBottomHandleMath.MaxAlpha, above.alpha, 0f)
    }
}
