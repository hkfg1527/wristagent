package com.example.myapplication.presentation.ui.settings

import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.TextUnitType
import androidx.compose.ui.unit.sp
import org.junit.Assert.assertEquals
import org.junit.Test
import kotlin.math.sqrt

/**
 * B1 的可执行规格：行内标题字号/行高随「展开比例」联动。
 *
 * 展开比例只看一个输入：行中心在屏幕竖直方向上的位置。屏心 = 1（完全展开），
 * 上下缘 = 0（收到下限），之间线性。字号与行高用同一条线性映射缩放，
 * 下限取行收边的 [SilkyMotions.edgeScaleMin]（M3e 0.76 / Terminal 0.73），
 * 于是标题相对卡片最多收小到与卡片同比例，不会反向溢出。
 *
 * 不用弦长（circleFitScale）算比例的原因：48dp 行居中时的弦长比例是
 * `2*sqrt(96²-48²)/192 ≈ 0.968` 而不是 1 —— 按弦长算屏心标题会比基准字号小 3%，
 * 「展开到屏心」就不是回到原字号了。
 *
 * 断言全部给到小数（期望 vs 实际），字体是纯 UI 的豁免例外：这里测的是映射本身。
 */
class SettingsMorphTextTest {

    private val base = TextStyle(fontSize = 16.sp, lineHeight = 24.sp)

    private fun centeredScale(centerY: Float, screenH: Float = 384f): TextStyle =
        SettingsMorphText.morphedTextStyle(base, centerY, screenH, minScale = 0.76f)

    @Test
    fun rowAtScreenCenterKeepsItsBaseType() {
        // 384px 屏（192dp 表），行中心正好在屏心 192px。
        val result = centeredScale(centerY = 192f)
        assertEquals("屏心行必须回到基准字号 16sp", 16f, result.fontSize.value, 1e-4f)
        assertEquals("屏心行必须回到基准行高 24sp", 24f, result.lineHeight.value, 1e-4f)
    }

    @Test
    fun halfwayRowScalesLinearly() {
        // 行中心在 96px：比例 = 1 - 96/192 = 0.5 → 系数 = 0.76 + 0.24*0.5 = 0.88。
        val result = centeredScale(centerY = 96f)
        assertEquals("半程行字号应为 16*0.88=14.08sp", 14.08f, result.fontSize.value, 1e-4f)
        assertEquals("半程行行高应为 24*0.88=21.12sp", 21.12f, result.lineHeight.value, 1e-4f)
    }

    @Test
    fun edgeRowClampsToTheEdgeScaleFloor() {
        // 行中心在 0px（上下缘）：比例 0 → 系数 = 0.76。
        val result = centeredScale(centerY = 0f)
        assertEquals("缘行字号应为 16*0.76=12.16sp", 12.16f, result.fontSize.value, 1e-4f)
        assertEquals("缘行行高应为 24*0.76=18.24sp", 18.24f, result.lineHeight.value, 1e-4f)
    }

    @Test
    fun outOfRangeCentersClampInsteadOfOvershooting() {
        // 行中心在屏幕外（-50px / 500px）：比例夹到 0，不出现 >1 或 <0 的系数。
        val above = centeredScale(centerY = -50f)
        val below = centeredScale(centerY = 500f)
        assertEquals("上出界行字号应夹在 12.16sp", 12.16f, above.fontSize.value, 1e-4f)
        assertEquals("下出界行字号应夹在 12.16sp", 12.16f, below.fontSize.value, 1e-4f)
    }

    @Test
    fun terminalEdgeFloorUsesItsOwnMinScale() {
        // 终端风格的收边下限是 0.73：缘行字号 = 16*0.73 = 11.68sp。
        val result = SettingsMorphText.morphedTextStyle(base, rowCenterYPx = 0f, screenHeightPx = 384f, minScale = 0.73f)
        assertEquals("终端缘行字号应为 11.68sp", 11.68f, result.fontSize.value, 1e-4f)
        assertEquals("终端缘行行高应为 17.52sp", 17.52f, result.lineHeight.value, 1e-4f)
    }

    @Test
    fun unmeasuredRowFallsBackToItsBaseType() {
        // 首帧还没量到位置（NaN）：当作屏心处理，返回原样式实例，不做任何缩放。
        val result = SettingsMorphText.morphedTextStyle(base, Float.NaN, 384f, 0.76f)
        assertEquals("未测量行字号应保持 16sp", 16f, result.fontSize.value, 1e-4f)
        assertEquals("未测量行行高应保持 24sp", 24f, result.lineHeight.value, 1e-4f)
    }

    @Test
    fun unspecifiedLineHeightStaysUnspecified() {
        val noLineHeight = TextStyle(fontSize = 16.sp)
        val result = centeredScale(centerY = 0f, screenH = 384f)
        assertEquals(16f * 0.76f, result.fontSize.value, 1e-4f)
        val fromNoLineHeight = SettingsMorphText.morphedTextStyle(noLineHeight, 0f, 384f, 0.76f)
        assertEquals(
            "未指定行高必须保持未指定，不得凭空造出值",
            TextUnitType.Unspecified,
            fromNoLineHeight.lineHeight.type,
        )
    }

    @Test
    fun degenerateScreenTreatedAsFullyExpanded() {
        // 屏高 0（预览/测试环境的退化输入）：按完全展开处理，不缩放。
        val result = SettingsMorphText.morphedTextStyle(base, 0f, 0f, 0.76f)
        assertEquals("退化屏高字号应保持 16sp", 16f, result.fontSize.value, 1e-4f)
    }

    @Test
    fun expansionRatioIsLinearInVerticalDistance() {
        assertEquals(1f, SettingsMorphText.expansionRatio(192f, 384f), 1e-4f)
        assertEquals(0.5f, SettingsMorphText.expansionRatio(96f, 384f), 1e-4f)
        assertEquals(0f, SettingsMorphText.expansionRatio(0f, 384f), 1e-4f)
    }

    @Test
    fun scaleFactorReachesTheFloorOnlyAtTheEdge() {
        assertEquals(1f, SettingsMorphText.textScaleFactor(1f, 0.76f), 1e-4f)
        assertEquals(0.88f, SettingsMorphText.textScaleFactor(0.5f, 0.76f), 1e-4f)
        assertEquals(0.76f, SettingsMorphText.textScaleFactor(0f, 0.76f), 1e-4f)
    }

    /** 对照组：与 SettingsLayoutTest 的圆几何口径一致，确认 48dp 居中行弦长比例 ≠ 1（为什么不用弦长）。 */
    @Test
    fun chordScaleAtCenterIsNotOneWhichIsWhyPositionIsUsed() {
        val screenDp = 192f
        val radius = screenDp / 2f
        val dy = 48f / 2f
        val chord = 2f * sqrt(radius * radius - dy * dy)
        val chordScale = chord / screenDp
        org.junit.Assert.assertTrue(
            "居中 48dp 行的弦长比例 $chordScale 必须 < 1（否则用弦长即可，无需按位置算比例）",
            chordScale < 1f,
        )
    }
}
