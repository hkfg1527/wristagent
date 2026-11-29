package com.example.myapplication.presentation.ui.settingsv2

import com.example.myapplication.presentation.ui.settingsv2.style.TerminalBarCells
import com.example.myapplication.presentation.ui.settingsv2.style.terminalSliderBar
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 滑杆在**五套风格**里必须是同一个语义（0.0.0.284）。
 *
 * 背景：四套 Material 用官方 `Slider`（两侧 ± + 表冠），TERMINAL 用字符进度条 `[■■■■■□□□□□] 0.7` ——
 * 两套渲染实现，最容易漂的就是"同一个偏好值在两套里显示出不同的数"。
 * 这条测试钉三件事：
 * ①两套都从同一个 `RowTrailing.Slider` + `row.sliderText` 取值（数值文本逐字符相同）；
 * ②字符条的格子数只按 `round(frac * 10)` 算；
 * ③端点是满/空，不会出现"1.5 却只画 9 格"这种边界错。
 */
class SettingsSliderConsistencyTest {

    private fun slider(value: Float, range: ClosedFloatingPointRange<Float>, steps: Int = 0) =
        RowTrailing.Slider(value, range, steps) {}

    @Test
    fun numberTextIsTheOneInTheDataRow() {
        // 数值文本由数据层给（sliderText），TERMINAL 必须原样用它，不许自己再格式化一次
        val bar = terminalSliderBar(slider(0.75f, 0f..1.5f, 14), "0.8")
        assertTrue("终端字符条必须带上数据层给的数值文本，实际：$bar", bar.endsWith(" 0.8"))
        val barNoText = terminalSliderBar(slider(0.75f, 0f..1.5f, 14), null)
        assertTrue("没有 sliderText 时才退回整数 toString，实际：$barNoText", barNoText.endsWith(" 0"))
    }

    @Test
    fun cellsFollowTheRoundingRule() {
        // 温度：0..1.5，14 档；格子 = round(v/1.5*10)
        val cases = listOf(
            0.0f to 0, 0.3f to 2, 0.6f to 4, 0.7f to 5, 0.8f to 5, 0.9f to 6,
            1.0f to 7, 1.2f to 8, 1.5f to 10,
        )
        cases.forEach { (v, expected) ->
            val bar = terminalSliderBar(slider(v, 0f..1.5f, 14), "x")
            val filled = bar.count { it == '■' }
            assertEquals("值 $v 的格子数应为 $expected，实际 $filled（$bar）", expected, filled)
            assertEquals("总格数必须是 $TerminalBarCells", TerminalBarCells, bar.count { it == '■' || it == '□' })
        }
    }

    @Test
    fun matrixDensityUsesItsOwnRange() {
        // 点阵密度：0..32，7 档（4dp 一档）—— 同一个函数换区间也要对
        val zero = terminalSliderBar(slider(0f, 0f..32f, 7), "0dp")
        val mid = terminalSliderBar(slider(16f, 0f..32f, 7), "16dp")
        val max = terminalSliderBar(slider(32f, 0f..32f, 7), "32dp")
        assertEquals("0dp 必须全空", 0, zero.count { it == '■' })
        assertEquals("16dp 在半程 → 5 格", 5, mid.count { it == '■' })
        assertEquals("32dp 必须画满", TerminalBarCells, max.count { it == '■' })
    }

    @Test
    fun outOfRangeValuesAreClamped() {
        // 偏好里可能存着越界值（历史数据/手工写入）：进度条不许画出负数格或超过 10 格
        val below = terminalSliderBar(slider(-1f, 0f..1.5f, 14), "-1")
        val above = terminalSliderBar(slider(9f, 0f..1.5f, 14), "9")
        assertEquals("低于下界 → 0 格", 0, below.count { it == '■' })
        assertEquals("高于上界 → 满格", TerminalBarCells, above.count { it == '■' })
    }

    @Test
    fun emptyRangeDoesNotCrash() {
        // 退化区间（span=0）不许除零，也不许抛
        val bar = terminalSliderBar(slider(1f, 1f..1f, 0), "1")
        assertEquals("区间为 0 时按 0 格处理", 0, bar.count { it == '■' })
    }
}
