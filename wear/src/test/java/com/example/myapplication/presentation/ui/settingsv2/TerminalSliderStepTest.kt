package com.example.myapplication.presentation.ui.settingsv2

import com.example.myapplication.presentation.ui.settingsv2.style.nextSliderValue
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * 终端风格里"点一下滑杆行走一档"的档位换算（0.0.0.286）。
 *
 * 背景：TERMINAL 的行里没有 ± 按钮（那是 Material 风格的），字符条只显示不调 ——
 * 0.0.0.285 之前终端风格下的「温度 / 点阵密度」**根本调不了**。
 * 现在点一下行走一档；换算按 Compose `Slider` 的定义：可停靠点数 = `steps + 2`，
 * 所以一档 = `span / (steps + 1)`。
 */
class TerminalSliderStepTest {

    private fun slider(value: Float, range: ClosedFloatingPointRange<Float>, steps: Int) =
        RowTrailing.Slider(value, range, steps) {}

    @Test
    fun temperatureWalksPointOne() {
        // 0..1.5，14 档 → 15 个间隔 → 一档 0.1
        assertEquals(0.8f, nextSliderValue(slider(0.7f, 0f..1.5f, 14)), 1e-4f)
        assertEquals(0.9f, nextSliderValue(slider(0.8f, 0f..1.5f, 14)), 1e-4f)
        assertEquals(0.1f, nextSliderValue(slider(0.0f, 0f..1.5f, 14)), 1e-4f)
    }

    @Test
    fun matrixDensityWalksFourDp() {
        // 0..32，7 档 → 8 个间隔 → 一档 4dp（与真机 16→20→24 一致）
        assertEquals(20f, nextSliderValue(slider(16f, 0f..32f, 7)), 1e-4f)
        assertEquals(24f, nextSliderValue(slider(20f, 0f..32f, 7)), 1e-4f)
        assertEquals(4f, nextSliderValue(slider(0f, 0f..32f, 7)), 1e-4f)
    }

    @Test
    fun topWrapsBackToTheStart() {
        // 到顶后再点一下从下界重新开始（真终端的循环取值习惯）
        assertEquals(0f, nextSliderValue(slider(1.5f, 0f..1.5f, 14)), 1e-4f)
        assertEquals(0f, nextSliderValue(slider(32f, 0f..32f, 7)), 1e-4f)
    }

    @Test
    fun offGridValuesSnapToTheNextStop() {
        // 偏好里可能是非整档值（历史数据/控制台写入）：先吸附到最近档，再走一档
        assertEquals(0.7f, nextSliderValue(slider(0.63f, 0f..1.5f, 14)), 1f) // 0.63→0.6 → 0.7
        assertEquals(20f, nextSliderValue(slider(17f, 0f..32f, 7)), 1e-4f) // 17→16 → 20
    }

    @Test
    fun degenerateRangeIsSafe() {
        val v = 3f
        assertEquals(v, nextSliderValue(slider(v, v..v, 0)), 1e-4f)
    }
}
