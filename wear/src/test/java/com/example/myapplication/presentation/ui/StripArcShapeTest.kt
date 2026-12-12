package com.example.myapplication.presentation.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.math.sin

/**
 * 扫掠形状契约（真机 0.0.0.326：主键静止态只剩"下半圆"）。
 *
 * 根因：绘制侧直接把"描边弧"交给 GPU，而圆 → 弧的末段里内半径 = 中线半径 − 半线宽会变成负数
 * （m=1 时 0.5 − 24 = −23.5dp）。GPU 对这种退化描边会丢半边，主键就只剩下半圆。
 * 修法：绘制侧显式拆成"外弧 + 内弧 + 两端圆头"，退化段用扇形 + 圆头。
 * 这里钉住这套形状的几何：
 *  - m=1：两端圆头几乎同心，并集直径 = 锁定的 48dp 主球；
 *  - m=0：环形扇区，内半径 = 屏半径 − 间隙 − 线宽（贴边弧条）；
 *  - 全程：内半径永远 ≥ 0（绝不再把负内半径交给描边器），扇形标记与内半径一致。
 */
class StripArcShapeTest {

    private fun arc(morph: Float) = BottomBarBaseline.stripArc(
        screenHeightDp = 192f,
        blockCenterYDp = BottomBarBaseline.blockCenterYDp(192f, 18f, 58f),
        morph = morph,
        orbDiameterDp = 48f,
        stripLengthDp = 48f,
        stripThicknessDp = 6f,
    )

    private fun shape(morph: Float) = BottomBarBaseline.stripArcShape(arc(morph))

    @Test
    fun atTheOrbEndTheTwoRoundCapsAlmostCoincideSoTheUnionIsACircle() {
        val shape = shape(1f)
        val arc = arc(1f)
        assertTrue("m=1 必须走扇形 + 圆头（不许再画退化的描边弧）", shape.isPie)
        val halfSweepRad = Math.toRadians(shape.sweepDegrees.toDouble() / 2.0)
        val capDistance = 2f * arc.radiusDp * sin(halfSweepRad).toFloat()
        assertTrue("两个圆头必须几乎同心（实得 ${capDistance}dp），并集才是正圆", capDistance <= 0.02f)
        assertEquals("并集直径必须等于主球视觉直径 48dp", 48f, shape.capRadiusDp * 2f + capDistance, 0.2f)
    }

    @Test
    fun atTheStripEndTheBandStillHasAnInnerHole() {
        val shape = shape(0f)
        assertFalse("m=0 是环形扇区，不能退化成扇形", shape.isPie)
        assertEquals("内半径 = 屏半径 − 间隙 − 线宽", 96f - 4f - 6f, shape.innerRadiusDp, 1e-3f)
        assertEquals("外半径 = 屏半径 − 间隙", 96f - 4f, shape.outerRadiusDp, 1e-3f)
    }

    @Test
    fun everyMorphIsEitherARingOrAPieNeverADegenerateStroke() {
        var m = 0f
        while (m <= 1f + 1e-4f) {
            val arc = arc(m)
            val shape = BottomBarBaseline.stripArcShape(arc)
            assertTrue("m=$m 内半径必须 ≥ 0（负内半径 = GPU 丢半边）", shape.innerRadiusDp >= 0f)
            assertEquals("扇形标记必须与内半径一致：m=$m", shape.innerRadiusDp <= 0f, shape.isPie)
            assertTrue(
                "圆头半径必须 = 半线宽：m=$m（实得 ${shape.capRadiusDp}）",
                abs(shape.capRadiusDp - arc.thicknessDp / 2f) < 1e-4f,
            )
            assertEquals(
                "外半径 = 中线半径 + 半线宽：m=$m",
                arc.radiusDp + arc.thicknessDp / 2f,
                shape.outerRadiusDp,
                1e-4f,
            )
            assertEquals(
                "张角必须居中在 6 点钟方向：m=$m",
                90f,
                shape.startDegrees + shape.sweepDegrees / 2f,
                1e-3f,
            )
            m += 0.01f
        }
    }
}
