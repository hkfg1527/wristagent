package com.example.myapplication.presentation.ui.scroll

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 皇冠横向光晕（[CrownFlare]）的可执行规格。
 *
 * 用户要的是「转表冠时中间那一行鼓一下」：屏心行水平轻展 1.04–1.06，越靠边越回落到 1.0，
 * 于是整列像一圈旋转的表盘。两条硬约束：
 *
 * 1. **触摸时必须精确等于 1.0** —— 触摸滚动时行宽不得呼吸，否则配合字号变化就是"文字抖动"。
 * 2. 光晕是乘在既有收边系数上的：边缘行本来只有 0.76，光晕不能把它拉回 1.0（两次补偿会打架）。
 */
class CrownFlareTest {

    @Test
    fun touchNeverFlaresSoScrollTextCannotWobble() {
        var step = 0
        while (step <= 10) {
            val normDist = step / 10f
            assertEquals(
                "触摸态（crownWeight=0）在 normDist=$normDist 处必须精确为 1.0",
                1f,
                CrownFlare.rowScaleX(baseScale = 1f, normDist = normDist, crownWeight = 0f),
                1e-6f,
            )
            step++
        }
        assertEquals(
            "触摸态即使行在屏心也不得展宽",
            0.88f,
            CrownFlare.rowScaleX(baseScale = 0.88f, normDist = 0f, crownWeight = 0f),
            1e-6f,
        )
    }

    @Test
    fun crownFlaresTheCentreRowByFourToSixPercent() {
        val centre = CrownFlare.rowScaleX(baseScale = 1f, normDist = 0f, crownWeight = 1f)
        assertTrue("屏心峰值必须在 1.04–1.06，实得 $centre", centre in 1.04f..1.06f)
        assertEquals("峰值常量必须是 1.05", 1.05f, CrownFlare.PeakScaleX, 1e-6f)
        assertEquals("屏心光晕值必须等于峰值常量", CrownFlare.PeakScaleX, centre, 1e-6f)
    }

    @Test
    fun edgesReturnToExactlyOneSoTheColumnLooksLikeARotatingDial() {
        assertEquals(
            "屏缘行必须精确回到 1.0（不展宽）",
            1f,
            CrownFlare.rowScaleX(baseScale = 1f, normDist = 1f, crownWeight = 1f),
            1e-6f,
        )
        val halfway = CrownFlare.rowScaleX(baseScale = 1f, normDist = 0.5f, crownWeight = 1f)
        assertTrue("半程必须介于 1.0 与峰值之间（实得 $halfway）", halfway in 1f..CrownFlare.PeakScaleX)
    }

    @Test
    fun flareIsMonotonicDecreasingAwayFromTheCentre() {
        var previous = Float.MAX_VALUE
        var step = 0
        while (step <= 20) {
            val normDist = step / 20f
            val value = CrownFlare.rowScaleX(baseScale = 1f, normDist = normDist, crownWeight = 1f)
            assertTrue("normDist=$normDist 的光晕必须单调不增（$previous -> $value）", value <= previous + 1e-6f)
            assertTrue("normDist=$normDist 的光晕必须落在 [1.0, 峰值]", value in 1f..CrownFlare.PeakScaleX + 1e-6f)
            previous = value
            step++
        }
    }

    @Test
    fun flareMultipliesTheBaseEdgeScaleInsteadOfReplacingIt() {
        assertEquals(
            "光晕必须乘在收边系数上：0.8 * 1.05 = 0.84",
            0.84f,
            CrownFlare.rowScaleX(baseScale = 0.8f, normDist = 0f, crownWeight = 1f),
            1e-5f,
        )
        val edge = CrownFlare.rowScaleX(baseScale = 0.76f, normDist = 1f, crownWeight = 1f)
        assertEquals("屏缘不得把收边系数补回 1.0", 0.76f, edge, 1e-5f)
    }

    @Test
    fun outOfRangeAndDegenerateInputsClampInsteadOfExploding() {
        assertEquals(
            "normDist 超出 [-1,1] 必须夹取到中心",
            CrownFlare.rowScaleX(1f, 0f, 1f),
            CrownFlare.rowScaleX(1f, -0.4f, 1f),
            1e-6f,
        )
        assertEquals(
            "normDist 超过 1 必须夹取到边缘",
            CrownFlare.rowScaleX(1f, 1f, 1f),
            CrownFlare.rowScaleX(1f, 2.5f, 1f),
            1e-6f,
        )
        assertEquals(
            "crownWeight 过冲必须夹到 1",
            CrownFlare.PeakScaleX,
            CrownFlare.rowScaleX(1f, 0f, 1.7f),
            1e-6f,
        )
        assertEquals(
            "NaN 距离必须退回基准缩放，不能把行画成 NaN",
            0.9f,
            CrownFlare.rowScaleX(0.9f, Float.NaN, 1f),
            1e-6f,
        )
        assertEquals(
            "NaN 权重必须退回基准缩放",
            0.9f,
            CrownFlare.rowScaleX(0.9f, 0f, Float.NaN),
            1e-6f,
        )
    }
}
