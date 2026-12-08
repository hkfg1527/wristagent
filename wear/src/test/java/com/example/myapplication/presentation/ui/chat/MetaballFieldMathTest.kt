package com.example.myapplication.presentation.ui.chat

import com.example.myapplication.presentation.ui.BottomBarVisualMetrics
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
        assertTrue(
            "平滑系数需 >= 0.65 * orbBaseRadiusPx 以拉出明显弯月面（当前=${neck.smoothK}）",
            neck.smoothK >= 52f * 0.65f
        )
    }

    @Test
    fun postBreakPhaseSpawnsSatelliteBeadsOutsideOrbAndPulsesOrb() {
        assertTrue(
            "BREAK_THRESHOLD 须 >= 0.65f，确保断点落在主球外圈以外的净空隙（当前=${MetaballFieldMath.BREAK_THRESHOLD}）",
            MetaballFieldMath.BREAK_THRESHOLD >= 0.65f
        )
        assertFalse("0.60f 尚未越过断桥阈值", MetaballFieldMath.isBrokenOff(0.60f))
        assertTrue(MetaballFieldMath.isBrokenOff(MetaballFieldMath.BREAK_THRESHOLD))

        val orbRadiusPx = 42f
        val wingRadiusPx = 36f
        val wingOffsetPx = 98f
        assertTrue(
            "断桥比例 * 偏移须大于主球半径（breakX=${MetaballFieldMath.BREAK_THRESHOLD * wingOffsetPx}, orbR=$orbRadiusPx）",
            MetaballFieldMath.BREAK_THRESHOLD * wingOffsetPx > orbRadiusPx
        )

        val atBreak = MetaballFieldMath.evaluate(
            centerX = 240f,
            centerY = 360f,
            orbBaseRadiusPx = orbRadiusPx,
            wingBaseRadiusPx = wingRadiusPx,
            wingMaxOffsetPx = wingOffsetPx,
            leftProgress = 0.70f,
            rightProgress = 0.70f,
            leftBeadProgress = 0f,
            rightBeadProgress = 0f,
            animationsEnabled = true,
        )
        assertTrue(
            "断桥瞬间左卫星珠 X 须位于主球半径外侧的可见空隙内",
            240f - atBreak.leftBead.x > orbRadiusPx
        )
        assertTrue(
            "断桥瞬间右卫星珠 X 须位于主球半径外侧的可见空隙内",
            atBreak.rightBead.x - 240f > orbRadiusPx
        )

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
        assertTrue(
            "左卫星珠在主球与断点之间",
            midFlight.leftBead.x < 240f && midFlight.leftBead.x > 240f - 100f * MetaballFieldMath.BREAK_THRESHOLD
        )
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

    @Test
    fun reverseCollapseReactivatesLiquidMergeAndTurnsOffWhenSettled() {
        val collapseStart = MetaballFieldMath.evaluate(
            centerX = 240f,
            centerY = 360f,
            orbBaseRadiusPx = 42f,
            wingBaseRadiusPx = 36f,
            wingMaxOffsetPx = 98f,
            leftProgress = 0.92f,
            rightProgress = 1.0f,
            leftBeadProgress = 1.0f,
            rightBeadProgress = 1.0f,
            animationsEnabled = true,
            collapsing = true,
        )
        assertTrue("启动反向合拢时 shader 应保持激活", collapseStart.active)

        val remerging = MetaballFieldMath.evaluate(
            centerX = 240f,
            centerY = 360f,
            orbBaseRadiusPx = 42f,
            wingBaseRadiusPx = 36f,
            wingMaxOffsetPx = 98f,
            leftProgress = 0.60f,
            rightProgress = 0.65f,
            leftBeadProgress = 0.45f,
            rightBeadProgress = 0.45f,
            animationsEnabled = true,
            collapsing = true,
        )
        assertTrue("反向合拢经过连接区时应保持激活", remerging.active)
        assertTrue("反向合拢经过连接区时应激活液态再融合标记", remerging.reverseMergeActive)
        assertTrue("反向合拢经过连接区时应保持高弯月面平滑系数", remerging.smoothK >= 42f * 0.65f)
        assertTrue("反向合拢经过连接区时应产生可见液滴桥接", remerging.leftBead.radius > 0f)

        val collapsed = MetaballFieldMath.evaluate(
            centerX = 240f,
            centerY = 360f,
            orbBaseRadiusPx = 42f,
            wingBaseRadiusPx = 36f,
            wingMaxOffsetPx = 98f,
            leftProgress = 0.01f,
            rightProgress = 0.01f,
            leftBeadProgress = 0f,
            rightBeadProgress = 0f,
            animationsEnabled = true,
            collapsing = true,
        )
        assertFalse("完全合拢收尾后应熄灭 shader", collapsed.active)
        assertFalse("完全合拢收尾后应关闭再融合标记", collapsed.reverseMergeActive)
    }

    @Test
    fun expandedVisualGapLeavesClearanceAroundOrbAndWings() {
        val sumRadiusDp =
            BottomBarVisualMetrics.orbVisualRadiusDp + BottomBarVisualMetrics.wingVisualRadiusDp
        assertTrue(
            "49dp 偏移下视觉主球半径 + 视觉翼半径须 <= 41dp（当前=${sumRadiusDp}dp）",
            sumRadiusDp <= 41f
        )
        val gapDp = BottomBarVisualMetrics.visualGapDp(WingContainerTransformMath.WingCenterOffsetXDp)
        assertTrue(
            "展开落定后主球与翼之间须保留 >= 8dp 净空隙（当前=${gapDp}dp）",
            gapDp >= 8f
        )
    }
}
