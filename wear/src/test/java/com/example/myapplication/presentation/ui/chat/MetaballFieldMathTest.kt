package com.example.myapplication.presentation.ui.chat

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 绒球/融球（MetaballFieldMath）纯函数测试：两组以上差异化数据（常规 + 边界），先红后绿。
 */
class MetaballFieldMathTest {

    @Test
    fun smoothMinBlendsCloseDistancesAndPreservesFarMinimum() {
        val blended = MetaballFieldMath.smoothMin(d1 = 10f, d2 = 10f, k = 16f)
        assertTrue("同距交界处应平滑凹陷小于单球距离", blended < 10f)
        assertEquals(6f, blended, 0.01f)

        // 零平滑或距离差大于 k 时退化为普通 min
        assertEquals(4f, MetaballFieldMath.smoothMin(4f, 12f, k = 0f), 0.001f)
        assertEquals(4f, MetaballFieldMath.smoothMin(4f, 30f, k = 10f), 0.001f)
    }

    @Test
    fun animationsDisabledOrRestingStatesDisableShader() {
        val disabled = MetaballFieldMath.evaluate(
            centerX = 192f,
            centerY = 300f,
            orbBaseRadiusPx = 52f,
            wingBaseRadiusPx = 44f,
            wingMaxOffsetPx = 100f,
            leftProgress = 0.35f,
            rightProgress = 0.35f,
            leftBeadProgress = 0.2f,
            rightBeadProgress = 0.2f,
            animationsEnabled = false,
        )
        assertFalse("关动效时直接落位，不激活融球 shader", disabled.active)

        val collapsedRest = MetaballFieldMath.evaluate(
            centerX = 192f,
            centerY = 300f,
            orbBaseRadiusPx = 52f,
            wingBaseRadiusPx = 44f,
            wingMaxOffsetPx = 100f,
            leftProgress = 0f,
            rightProgress = 0f,
            leftBeadProgress = 0f,
            rightBeadProgress = 0f,
            animationsEnabled = true,
        )
        assertFalse("收拢静止态不激活 shader", collapsedRest.active)

        val expandedSettled = MetaballFieldMath.evaluate(
            centerX = 240f,
            centerY = 360f,
            orbBaseRadiusPx = 52f,
            wingBaseRadiusPx = 44f,
            wingMaxOffsetPx = 100f,
            leftProgress = 1f,
            rightProgress = 1f,
            leftBeadProgress = 1f,
            rightBeadProgress = 1f,
            animationsEnabled = true,
        )
        assertFalse("完全展开落定且卫星珠已回吸后关闭 shader", expandedSettled.active)
    }

    @Test
    fun preBreakPhaseDrawsLiquidNeckAndShrinksOrbSlightly() {
        val neck = MetaballFieldMath.evaluate(
            centerX = 192f,
            centerY = 300f,
            orbBaseRadiusPx = 52f,
            wingBaseRadiusPx = 44f,
            wingMaxOffsetPx = 100f,
            leftProgress = 0.30f,
            rightProgress = 0.20f,
            leftBeadProgress = 0f,
            rightBeadProgress = 0f,
            animationsEnabled = true,
        )
        assertTrue("未断桥拉丝阶段必须激活 shader", neck.active)
        assertTrue("主球被拉出颈部时半径略微内收", neck.orb.radius < 52f && neck.orb.radius > 45f)
        assertEquals(192f - 30f, neck.leftWing.x, 0.01f)
        assertEquals(192f + 20f, neck.rightWing.x, 0.01f)
        assertEquals("未断桥前不生成卫星珠", 0f, neck.leftBead.radius, 0.001f)
        assertEquals("未断桥前不生成卫星珠", 0f, neck.rightBead.radius, 0.001f)
        assertTrue("平滑系数为正", neck.smoothK > 0f)
    }

    @Test
    fun postBreakPhaseSpawnsSatelliteBeadsThatFlyBackAndPulseOrb() {
        assertFalse(MetaballFieldMath.isBrokenOff(0.41f))
        assertTrue(MetaballFieldMath.isBrokenOff(0.42f))

        val midFlight = MetaballFieldMath.evaluate(
            centerX = 240f,
            centerY = 360f,
            orbBaseRadiusPx = 52f,
            wingBaseRadiusPx = 44f,
            wingMaxOffsetPx = 100f,
            leftProgress = 0.85f,
            rightProgress = 0.80f,
            leftBeadProgress = 0.25f,
            rightBeadProgress = 0.50f,
            animationsEnabled = true,
        )
        assertTrue("断桥后卫星珠飞行中 shader 激活", midFlight.active)
        assertTrue("左卫星珠在主球与断点之间", midFlight.leftBead.x < 240f && midFlight.leftBead.x > 240f - 42f)
        assertTrue("左卫星珠有正半径", midFlight.leftBead.radius > 0f)
        assertTrue("飞行更靠后的右珠半径应小于更早的左珠", midFlight.rightBead.radius < midFlight.leftBead.radius)

        // 撞入主球瞬间（beadImpactProgress ~ 0.9）主球应短暂外鼓 > 1.0
        val swell = MetaballFieldMath.orbRadiusMultiplier(
            wingStretchProgress = 0f,
            beadImpactProgress = 0.88f,
        )
        assertTrue("卫星珠撞入主球时主球应短暂涨大再回圆", swell > 1.0f)
        assertEquals(1.0f, MetaballFieldMath.orbRadiusMultiplier(0f, 1.0f), 0.001f)
    }
}
