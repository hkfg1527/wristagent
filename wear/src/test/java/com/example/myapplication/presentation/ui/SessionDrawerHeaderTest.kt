package com.example.myapplication.presentation.ui

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * 抽屉标题字号的判据：192dp 真表与 240dp 模拟器都必须降到 14sp。
 *
 * 三角验证：真表宽度（192）、模拟器宽度（240）、边界两侧（249 / 250）与非正宽度回退。
 */
class SessionDrawerHeaderTest {

    @Test
    fun theWatchWidthDropsOneTypeStep() {
        assertEquals(14f, SessionDrawerHeader.titleFontSizeSp(192f), 0.001f)
    }

    @Test
    fun theEmulatorWidthAlsoDropsOneTypeStep() {
        // 240dp 上 16sp 的「Models & Sessions」实测仍会被截断（r3-emu-drawer3.png）
        assertEquals(14f, SessionDrawerHeader.titleFontSizeSp(240f), 0.001f)
    }

    @Test
    fun theBoundaryKeepsTheWideValue() {
        assertEquals(14f, SessionDrawerHeader.titleFontSizeSp(249f), 0.001f)
        assertEquals(16f, SessionDrawerHeader.titleFontSizeSp(250f), 0.001f)
    }

    @Test
    fun aNonsenseWidthFallsBackToTheDefaultStep() {
        assertEquals(16f, SessionDrawerHeader.titleFontSizeSp(0f), 0.001f)
        assertEquals(16f, SessionDrawerHeader.titleFontSizeSp(-1f), 0.001f)
    }
}
