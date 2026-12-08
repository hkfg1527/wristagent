package com.example.myapplication.presentation.ui

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * 抽屉标题字号的判据：192dp 真表必须降到 14sp，240dp 保持 16sp。
 *
 * 三角验证：真表宽度（192）、边界两侧（209 / 210）、模拟器宽度（240）四组数据。
 */
class SessionDrawerHeaderTest {

    @Test
    fun theWatchWidthDropsOneTypeStep() {
        assertEquals(14f, SessionDrawerHeader.titleFontSizeSp(192f), 0.001f)
    }

    @Test
    fun theBoundaryKeepsTheWideValue() {
        assertEquals(14f, SessionDrawerHeader.titleFontSizeSp(209f), 0.001f)
        assertEquals(16f, SessionDrawerHeader.titleFontSizeSp(210f), 0.001f)
    }

    @Test
    fun theEmulatorWidthKeepsTheDefaultStep() {
        assertEquals(16f, SessionDrawerHeader.titleFontSizeSp(240f), 0.001f)
    }

    @Test
    fun aNonsenseWidthFallsBackToTheDefaultStep() {
        assertEquals(16f, SessionDrawerHeader.titleFontSizeSp(0f), 0.001f)
        assertEquals(16f, SessionDrawerHeader.titleFontSizeSp(-1f), 0.001f)
    }
}
