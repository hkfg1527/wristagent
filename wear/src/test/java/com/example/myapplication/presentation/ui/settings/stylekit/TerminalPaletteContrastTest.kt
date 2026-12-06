package com.example.myapplication.presentation.ui.settings.stylekit

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.pow

/**
 * 终端档的配色必须过 WCAG AA（正文 4.5:1）。
 *
 * 为什么要这条：`ForegroundDim` 不只是规则线和滚动条 —— 未选中行的正文、输入框占位、
 * 分区标题都吃这个颜色（见 TerminalSettingsScreen 的 dimStyle）。它当初是照 0.0.0.288
 * 的实测值抄过来的，没人算过对比度，落在 3.63:1，属于"看着是绿的、其实读不清"。
 */
class TerminalPaletteContrastTest {

    private fun channel(value: Float): Double =
        if (value <= 0.03928f) value / 12.92 else ((value + 0.055) / 1.055).toDouble().pow(2.4)

    private fun luminance(color: Color): Double =
        0.2126 * channel(color.red) + 0.7152 * channel(color.green) + 0.0722 * channel(color.blue)

    private fun contrast(a: Color, b: Color): Double {
        val first = luminance(a)
        val second = luminance(b)
        return (maxOf(first, second) + 0.05) / (minOf(first, second) + 0.05)
    }

    @Test
    fun dimTextMustMeetWcagAAOnTheTerminalBackground() {
        val ratio = contrast(TerminalPalette.ForegroundDim, TerminalPalette.Background)
        assertTrue("次要前景在终端底色上只有 $ratio:1，正文需要 ≥ 4.5:1", ratio >= 4.5)
    }

    @Test
    fun primaryTextAndSelectedRowMustMeetWcagAA() {
        val primary = contrast(TerminalPalette.Foreground, TerminalPalette.Background)
        assertTrue("前景在终端底色上只有 $primary:1，需要 ≥ 4.5:1", primary >= 4.5)

        val selected = contrast(TerminalPalette.OnSelected, TerminalPalette.Selected)
        assertTrue("选中行反白只有 $selected:1，需要 ≥ 4.5:1", selected >= 4.5)
    }
}
