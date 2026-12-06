package com.example.myapplication.presentation.ui.settings

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * 设置页深跳路由初始化的契约测试（R2-1）。
 *
 * 深跳参数只决定初始路由：null = 根页（现有手势/抽屉入口路径，行为不变）；
 * 传入分区 id = 直接落到该分区（空态「配置连接」入口）。
 * 深跳从 Section 层开始意味着 sections 卡的 sharedBounds 起点不存在 —— 官方行为是
 * 无配对不动画、直接出现，路由初始化不做任何会因此抛错的假设（不做 assert、不查表）。
 */
class SettingsDeepJumpTest {

    @Test
    fun nullSection_opensRootPage() {
        assertEquals(M3ERoute.Sections, initialRouteFor(null))
    }

    @Test
    fun connectionSection_deepJumpsToConnectionSectionPage() {
        assertEquals(M3ERoute.Section(SettingsSectionId.CONNECTION), initialRouteFor(SettingsSectionId.CONNECTION))
    }

    @Test
    fun arbitrarySection_deepJumpsToThatSectionPage() {
        // 第二组差异化数据：深跳目标不特判连接分区，任何分区 id 都走同一条初始化。
        assertEquals(M3ERoute.Section(SettingsSectionId.APPEARANCE), initialRouteFor(SettingsSectionId.APPEARANCE))
    }
}
