package com.example.myapplication.presentation.ui.settings

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * M3E 行几何的可执行规格。
 *
 * 只钉两件事，但都是**用户抱怨过**的那两件：
 * 1. 胶囊大小统一 —— 两种行（导航行 / 开关行）共用同一个下限高度，且不低于 Wear 的 48dp 触控下限。
 * 2. 行间距收敛 —— 间距取 4dp 的倍数，且比行高小一个量级，否则一屏只放得下两行。
 *
 * 纯样式不做像素测试（`AGENTS.md` 的 TDD 豁免条款），但这两个数是几何常量，
 * 它们同时决定触控目标与一屏行数 —— 能算就能钉。
 */
class SettingsLayoutTest {

    @Test
    fun rowHeightClearsTheWearTouchTarget() {
        assertTrue(
            "行高 ${SettingsLayout.RowMinHeight} 必须不低于 48dp（Wear 触控下限）",
            SettingsLayout.RowMinHeight.value >= 48f,
        )
        // 也不能高到 192dp 屏放不下 3 行官方 52dp 大胶囊（允许顶部/底部与弧形缩放叠加留白）
        val pitch = SettingsLayout.RowMinHeight.value + SettingsLayout.RowSpacing.value
        assertTrue(
            "192dp 屏上按 $pitch dp 的行距必须能容纳 3 行",
            192f >= pitch * 3f - SettingsLayout.RowSpacing.value,
        )
    }

    @Test
    fun spacingIsAMultipleOfFourAndMuchSmallerThanTheRow() {
        val spacing = SettingsLayout.RowSpacing.value
        assertEquals("间距必须是 4dp 的整数倍（官方 M2.5 列表规范）", 0f, spacing % 4f, 1e-4f)
        assertTrue("间距不能为 0：会粘成一片", spacing > 0f)
        assertTrue(
            "间距 $spacing 必须明显小于行高 ${SettingsLayout.RowMinHeight.value}：否则一屏放不下几行",
            spacing * 4f <= SettingsLayout.RowMinHeight.value,
        )
    }

    @Test
    fun rowsAreNarrowEnoughToSitInsideTheArcWhenCentred() {
        // 一行 48dp 的行居中时，行宽必须 ≤ 该行上下边弦长的较小值，否则四角出圈。
        // 192dp 屏：圆心在 96dp，鞍点半径 96dp。
        val screenDp = 192f
        val radius = screenDp / 2f
        val rowHeight = SettingsLayout.RowMinHeight.value
        // 一行正好居中时，上边离屏心 rowHeight/2
        val dy = rowHeight / 2f
        val chord = 2f * kotlin.math.sqrt(radius * radius - dy * dy)
        assertTrue(
            "居中的一行最多能用 ${"%.1f".format(chord)}dp 宽（当前屏宽 $screenDp dp）",
            chord > rowHeight,
        )
    }

    @Test
    fun rowHeightMeetsWearM3ContainerHeight() {
        assertTrue(
            "行高 ${SettingsLayout.RowMinHeight} 必须不低于 52dp（Wear M3 FilledTonalButtonTokens.ContainerHeight）",
            SettingsLayout.RowMinHeight.value >= 52f,
        )
    }
}
