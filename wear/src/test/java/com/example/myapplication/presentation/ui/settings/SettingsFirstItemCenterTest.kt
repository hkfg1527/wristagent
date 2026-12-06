package com.example.myapplication.presentation.ui.settings

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * B2 的可执行规格：列表静止在起点时，首项中心要落在屏心。
 *
 * 实现走官方锚点：负的锚点偏移把首项压到脚手架顶距之下。这里只钉纯计算；
 * 观察时机（静止且在起点才锚定、离开起点绝不干预）与呈现（开动效滑入、
 * 关动效直接落位）是接线和动效，豁免测试。
 *
 * 两个判据屏幕：真机 384px（屏心 192）、模拟器 480px（屏心 240）。
 * 落地复核式：首项 top = 顶距 + |偏移|，首项中心 = top + 首项高/2 = 屏高/2。
 */
class SettingsFirstItemCenterTest {

    @Test
    fun watchScreenCentersA40pxLabel() {
        // 真机：384px 屏，首项（分组小标题）量到 40px 高，脚手架顶距 28px。
        val offset = SettingsFirstItemCenter.anchorScrollOffsetPx(384f, 40f, 28f)
        assertEquals("锚点偏移应为 -((384-40)/2-28) = -144px", -144, offset)
        // 落地复核：首项 top = 28+144 = 172，中心 = 172+20 = 192 = 屏心。
        assertEquals(192f, 28f + 144f + 40f / 2f, 1e-4f)
    }

    @Test
    fun emulatorScreenCentersA96pxCard() {
        // 模拟器（Android 17/13）：480px 屏，首项（分区页标题卡 48dp）= 96px，顶距 28px。
        val offset = SettingsFirstItemCenter.anchorScrollOffsetPx(480f, 96f, 28f)
        assertEquals("锚点偏移应为 -164px", -164, offset)
        assertEquals(240f, 28f + 164f + 96f / 2f, 1e-4f)
    }

    @Test
    fun watchScreenCentersA96pxCard() {
        // 真机第二层：384px 屏，标题卡 96px，顶距 28px → 距离 (384-96)/2-28 = 116px。
        val offset = SettingsFirstItemCenter.anchorScrollOffsetPx(384f, 96f, 28f)
        assertEquals(-116, offset)
        assertEquals(192f, 28f + 116f + 96f / 2f, 1e-4f)
    }

    @Test
    fun fractionalDistanceRoundsToNearestPixel() {
        // 首项 39.4px：距离 (384-39.4)/2-28 = 144.3 → 四舍五入 144px（误差 ≤0.5px，判据 ±8px）。
        assertEquals(-144, SettingsFirstItemCenter.anchorScrollOffsetPx(384f, 39.4f, 28f))
    }

    @Test
    fun tallerThanScreenItemCollapsesToZero() {
        // 首项比屏幕高：距离为负，夹到 0 —— 首项贴顶距，不把后续行顶进底部触摸死角。
        assertEquals(0, SettingsFirstItemCenter.anchorScrollOffsetPx(384f, 500f, 28f))
    }

    @Test
    fun alreadyCenteredItemNeedsNoAnchorOffset() {
        // 顶距已经把首项放到屏心（384 屏、40px 项、顶距 172px）：应为 0。
        assertEquals(0, SettingsFirstItemCenter.anchorScrollOffsetPx(384f, 40f, 172f))
    }

    @Test
    fun degenerateInputsReturnZero() {
        assertEquals(0, SettingsFirstItemCenter.anchorScrollOffsetPx(0f, 40f, 28f))
        assertEquals(0, SettingsFirstItemCenter.anchorScrollOffsetPx(384f, 0f, 28f))
        assertEquals(0, SettingsFirstItemCenter.anchorScrollOffsetPx(384f, -1f, 28f))
    }

    @Test
    fun sectionsTopPaddingCentersFirstSectionOnWatchAndEmulator() {
        val watchTop = SettingsFirstItemCenter.sectionsTopPaddingDp(screenHeightDp = 192f)
        assertEquals(48f, watchTop, 0.01f)
        // 复核：48 + header(20) + gap(4) + halfRow(24) = 96dp（192dp 屏心）
        assertEquals(96f, watchTop + 20f + 4f + 24f, 0.01f)

        val emuTop = SettingsFirstItemCenter.sectionsTopPaddingDp(screenHeightDp = 240f)
        assertEquals(72f, emuTop, 0.01f)
        assertEquals(120f, emuTop + 20f + 4f + 24f, 0.01f)
    }
}
