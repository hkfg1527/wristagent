package com.example.myapplication.presentation.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * 抽屉模型按钮与飞出列表的纯函数测试（先红后绿 + 常规/边界两组数据）。
 */
class DrawerModelMenuMathTest {

    @Test
    fun activeModelDisplayLabelUsesCurrentOrFallsBackToFirstAvailable() {
        assertEquals(
            "Chat",
            DrawerModelMenuMath.activeModelDisplayLabel("deepseek-chat", listOf("deepseek-chat", "deepseek-reasoner")),
        )
        assertEquals(
            "4o",
            DrawerModelMenuMath.activeModelDisplayLabel("openai/gpt-4o", listOf("deepseek-chat")),
        )
        assertEquals(
            "Reasoner",
            DrawerModelMenuMath.activeModelDisplayLabel("   ", listOf("deepseek-reasoner", "deepseek-chat")),
        )
        assertNull(DrawerModelMenuMath.activeModelDisplayLabel("", emptyList()))
    }

    @Test
    fun drawerRowIndicesTrackCollapsedAndExpandedCounts() {
        val collapsed = DrawerModelMenuMath.drawerRowIndices(modelCount = 5, modelsExpanded = false)
        assertEquals(1, collapsed.modelTriggerIndex)
        assertEquals(0, collapsed.visibleModelCount)
        assertEquals(2, collapsed.newSessionIndex)
        assertEquals(3, collapsed.sessionRowBase)

        val expandedTwo = DrawerModelMenuMath.drawerRowIndices(modelCount = 2, modelsExpanded = true)
        assertEquals(2, expandedTwo.modelRowsStartIndex)
        assertEquals(2, expandedTwo.visibleModelCount)
        assertEquals(4, expandedTwo.newSessionIndex)
        assertEquals(5, expandedTwo.sessionRowBase)

        val expandedEmpty = DrawerModelMenuMath.drawerRowIndices(modelCount = 0, modelsExpanded = true)
        assertEquals(0, expandedEmpty.visibleModelCount)
        assertEquals(2, expandedEmpty.newSessionIndex)
        assertEquals(3, expandedEmpty.sessionRowBase)
    }

    @Test
    fun flyOutDelayStaggersPerItemAndCapsForLongLists() {
        assertEquals(0L, DrawerModelMenuMath.flyOutDelayMs(0))
        assertEquals(35L, DrawerModelMenuMath.flyOutDelayMs(1))
        assertEquals(105L, DrawerModelMenuMath.flyOutDelayMs(3))
        assertEquals(210L, DrawerModelMenuMath.flyOutDelayMs(12))
        assertEquals(0L, DrawerModelMenuMath.flyOutDelayMs(-2))
    }

    @Test
    fun flyOutTranslationStartsBelowSettlesAtZeroAndAllowsDisplacementOvershoot() {
        val start0 = DrawerModelMenuMath.flyOutTranslationYPx(
            progress = 0f,
            index = 0,
            baseDistancePx = 40f,
            stepDistancePx = 12f,
        )
        val start2 = DrawerModelMenuMath.flyOutTranslationYPx(
            progress = 0f,
            index = 2,
            baseDistancePx = 40f,
            stepDistancePx = 12f,
        )
        val startCapped = DrawerModelMenuMath.flyOutTranslationYPx(
            progress = 0f,
            index = 9,
            baseDistancePx = 40f,
            stepDistancePx = 12f,
        )
        assertEquals(40f, start0, 0.001f)
        assertEquals(64f, start2, 0.001f)
        assertEquals(100f, startCapped, 0.001f)
        assertEquals(0f, DrawerModelMenuMath.flyOutTranslationYPx(1f, 2, 40f, 12f), 0.001f)
        assertEquals(-5.12f, DrawerModelMenuMath.flyOutTranslationYPx(1.08f, 2, 40f, 12f), 0.01f)
    }

    @Test
    fun flyOutAlphaIsClampedToZeroOne() {
        assertEquals(0f, DrawerModelMenuMath.flyOutAlpha(-0.2f), 0.001f)
        assertEquals(0f, DrawerModelMenuMath.flyOutAlpha(0f), 0.001f)
        assertEquals(0.45f, DrawerModelMenuMath.flyOutAlpha(0.45f), 0.001f)
        assertEquals(1f, DrawerModelMenuMath.flyOutAlpha(1f), 0.001f)
        assertEquals(1f, DrawerModelMenuMath.flyOutAlpha(1.12f), 0.001f)
    }
}
