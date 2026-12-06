package com.example.myapplication.presentation.ui.settings

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * C（R1-3 容器变形转正）方向判定的可执行规格。
 *
 * 规则只有一条：**任一侧是详情页**才给方向感（那一段没有共享元素对，
 * 方向感就是返回连续性的全部来源）；有共享元素对的层间（分区列表 ↔ 分区）
 * 保持淡入淡出，避免整页位移与 `sharedBounds` 的 morph 叠加。
 */
class SettingsRouteMotionTest {

    @Test
    fun sectionToDetailIsForward() {
        assertEquals(
            SettingsRouteMotion.Forward,
            routeMotion(SettingsRouteDepth.Section, SettingsRouteDepth.Detail),
        )
    }

    @Test
    fun detailToSectionIsBackward() {
        assertEquals(
            SettingsRouteMotion.Backward,
            routeMotion(SettingsRouteDepth.Detail, SettingsRouteDepth.Section),
        )
    }

    @Test
    fun detailToSectionsFallbackIsBackward() {
        // 详情页目标项被删除时的兜底返回（Detail → Sections）同样是返回方向。
        assertEquals(
            SettingsRouteMotion.Backward,
            routeMotion(SettingsRouteDepth.Detail, SettingsRouteDepth.Sections),
        )
    }

    @Test
    fun sharedElementPairsStayPureFade() {
        assertEquals(
            SettingsRouteMotion.Shared,
            routeMotion(SettingsRouteDepth.Sections, SettingsRouteDepth.Section),
        )
        assertEquals(
            SettingsRouteMotion.Shared,
            routeMotion(SettingsRouteDepth.Section, SettingsRouteDepth.Sections),
        )
    }

    @Test
    fun sameLevelIsSharedNoDirection() {
        assertEquals(
            SettingsRouteMotion.Shared,
            routeMotion(SettingsRouteDepth.Sections, SettingsRouteDepth.Sections),
        )
    }
}
