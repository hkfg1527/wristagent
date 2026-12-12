package com.example.myapplication.presentation.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/**
 * 收起态"贴边弧条"的纯几何契约（先红后绿）。
 *
 * 真机症状（2026-12-12）：收起后是一条居中悬浮的小白条，没贴屏幕边缘。
 * 新契约：小条是一条**与屏幕同心的弧**（中线半径 = 屏半径 − 令牌间隙 − 半厚），
 * 贴在圆屏底边；展开态恰好退化回主球那个圆；整条形变单调、总长锁死。
 */
class BottomBarStripArcTest {

    private val screenHeightDp = 192f
    private val blockCenterYDp = BottomBarBaseline.blockCenterYDp(192f, 18f, 58f)
    private val orbDiameterDp = BottomBarVisualMetrics.OrbVisualDiameter.value
    private val stripLengthDp = 48f
    private val stripThicknessDp = 6f

    private fun arc(morph: Float) = BottomBarBaseline.stripArc(
        screenHeightDp = screenHeightDp,
        blockCenterYDp = blockCenterYDp,
        morph = morph,
        orbDiameterDp = orbDiameterDp,
        stripLengthDp = stripLengthDp,
        stripThicknessDp = stripThicknessDp,
    )

    @Test
    fun collapsedStripHugsTheBottomEdge() {
        val a = arc(0f)
        val edgeDistance = screenHeightDp - a.centerYDp
        assertTrue(
            "收起态弧条中线必须贴到屏幕底边 10dp 以内（实得 " + edgeDistance + "dp）",
            edgeDistance <= 10f,
        )
        assertEquals("弧条厚度不变", stripThicknessDp, a.thicknessDp, 1e-3f)
    }

    @Test
    fun collapsedStripIsConcentricWithTheRoundScreen() {
        val a = arc(0f)
        val screenRadius = screenHeightDp / 2f
        assertEquals(
            "弧条圆心必须就是屏幕圆心（跟屏幕弧度一致）",
            screenRadius,
            a.centerYDp - a.radiusDp,
            0.01f,
        )
        assertEquals(
            "中线半径 = 屏半径 − 令牌间隙 − 半厚",
            screenRadius - BottomBarBaseline.StripEdgeGapDp - stripThicknessDp / 2f,
            a.radiusDp,
            1e-3f,
        )
        val outerEdgeRadius = a.radiusDp + a.thicknessDp / 2f
        assertTrue(
            "弧条外缘离屏幕边缘只留令牌间隙（实得 " + (screenRadius - outerEdgeRadius) + "dp）",
            screenRadius - outerEdgeRadius in 0f..8f,
        )
    }

    @Test
    fun stripLengthIsLockedThroughTheWholeMorph() {
        var m = 0f
        while (m <= 1f + 1e-4f) {
            val a = arc(m)
            val centerline = a.radiusDp * (a.sweepDegrees * PI.toFloat() / 180f)
            assertEquals(
                "弧条总长（含两端圆头）必须锁死：m=" + m,
                stripLengthDp,
                centerline + a.thicknessDp,
                0.05f,
            )
            m += 0.05f
        }
    }

    @Test
    fun expandedStateIsExactlyTheOrbCircle() {
        val a = arc(1f)
        assertEquals(orbDiameterDp, a.thicknessDp, 1e-3f)
        assertEquals("展开态中线点必须就是主球心", blockCenterYDp, a.centerYDp, 1e-3f)
        assertTrue("展开态不许拉出弧长", a.sweepDegrees <= 1.5f)
    }

    @Test
    fun theMorphIsMonotonic() {
        var previous = arc(0f)
        var m = 0.02f
        while (m <= 1f + 1e-4f) {
            val current = arc(m)
            assertTrue("中线 y 必须单调回到主球心：m=" + m, current.centerYDp <= previous.centerYDp + 1e-4f)
            assertTrue("曲率半径必须单调减小（越展开越直）：m=" + m, current.radiusDp <= previous.radiusDp + 1e-4f)
            assertTrue("厚度必须单调变粗：m=" + m, current.thicknessDp >= previous.thicknessDp - 1e-4f)
            previous = current
            m += 0.02f
        }
    }

    @Test
    fun stripEndsStayInsideTheRoundScreen() {
        val a = arc(0f)
        val half = Math.toRadians((a.sweepDegrees / 2f).toDouble())
        val screenRadius = screenHeightDp / 2f
        val centerY = a.centerYDp - a.radiusDp
        for (sign in listOf(-1f, 1f)) {
            val x = sign * a.radiusDp * sin(half).toFloat()
            val y = centerY + a.radiusDp * cos(half).toFloat()
            val reach = hypot(x, y - screenRadius) + a.thicknessDp / 2f
            assertTrue("弧条端头必须完整留在圆屏内（实得 " + reach + "dp > " + screenRadius + "）", reach <= screenRadius)
        }
    }

    @Test
    fun outOfRangeMorphIsClamped() {
        assertEquals(arc(0f).centerYDp, arc(-3f).centerYDp, 1e-4f)
        assertEquals(arc(1f).centerYDp, arc(7f).centerYDp, 1e-4f)
    }

    @Test
    fun collapseFractionAndCollapsedFlagShareOneFormula() {
        assertEquals(0.25f, BottomBarBaseline.collapseFractionOf(0.5f), 1e-4f)
        assertEquals(1f, BottomBarBaseline.collapseFractionOf(9f), 1e-4f)
        assertEquals(0f, BottomBarBaseline.collapseFractionOf(-9f), 1e-4f)
        assertTrue("0.70 进度已过半：算收起态", BottomBarBaseline.isCollapsed(0.70f))
        assertTrue("0.71 进度还没过半：不算收起态", !BottomBarBaseline.isCollapsed(0.71f))
    }
}
