package com.example.myapplication.presentation.ui

import com.example.myapplication.presentation.ui.settings.SettingsType
import com.example.myapplication.presentation.ui.theme.Wear
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.hypot

/**
 * 抽屉标题的排版判据（纯运算）。
 *
 * 旧实现把字号钉成 14/16sp 两档，同时用"剩余宽度的左对齐"当居中 —— 192dp 真表上标题中心
 * 偏离屏心 31dp。新规格把三件事一次说清：字号只认设置页档位、可用宽度 = 整屏减去左右两颗
 * 44dp 触控键、44dp 键在圆屏上仍落在圆内。
 *
 * 三角验证：真表（192）、模拟器（240）、边界与非正宽度回退。
 */
class SessionDrawerHeaderTest {

    @Test
    fun titleTierIsTheSettingsTypeTier() {
        assertEquals(
            "标题字号必须取设置页档位（唯一真源），不许再钉死一个数字",
            SettingsType.forWidth(192f).titleSp,
            SessionDrawerHeader.titleFontSizeSp(192f),
            0.001f,
        )
        assertEquals("192dp 真表：设置页窄屏档", 13.5f, SessionDrawerHeader.titleFontSizeSp(192f), 0.001f)
        assertEquals("240dp：设置页宽屏档", 15.5f, SessionDrawerHeader.titleFontSizeSp(240f), 0.001f)
        assertEquals(
            "行高也必须同源",
            SettingsType.forWidth(240f).titleLineHeightSp,
            SessionDrawerHeader.titleLineHeightSp(240f),
            0.001f,
        )
        assertEquals(17f, SessionDrawerHeader.titleLineHeightSp(192f), 0.001f)
    }

    @Test
    fun nonsenseWidthFallsBackToTheNarrowTier() {
        // SettingsType.forWidth 会把 0/NaN 夹到最窄档 —— 抽屉不许另立一套回退
        assertEquals(SettingsType.forWidth(0f).titleSp, SessionDrawerHeader.titleFontSizeSp(0f), 0.001f)
        assertEquals(SettingsType.forWidth(Float.NaN).titleSp, SessionDrawerHeader.titleFontSizeSp(Float.NaN), 0.001f)
        assertEquals(13.5f, SessionDrawerHeader.titleFontSizeSp(-1f), 0.001f)
    }

    @Test
    fun theTitleBandIsTheScreenMinusTwoTouchKeys() {
        assertEquals("192dp：192 − 2×44", 104f, SessionDrawerHeader.titleAvailableWidthDp(192f), 0.01f)
        assertEquals("240dp：240 − 2×44", 152f, SessionDrawerHeader.titleAvailableWidthDp(240f), 0.01f)
        assertEquals("两侧留白各等于一颗 44dp 触控键", Wear.Size.Touch, SessionDrawerHeader.TitleSideInsetDp)
        assertEquals("标题行与触控键同高", Wear.Size.Touch, SessionDrawerHeader.HeaderHeightDp)
    }

    @Test
    fun sevenCjkCharactersFitTheBandOnBothRealScreens() {
        for (width in listOf(192f, 240f)) {
            val band = SessionDrawerHeader.titleAvailableWidthDp(width)
            val text = 7f * SessionDrawerHeader.titleFontSizeSp(width)
            assertTrue(
                "${width}dp：「模型与会话管理」7 个汉字必须整条放得下（band=$band, text=$text）",
                band >= text + 8f,
            )
        }
    }

    @Test
    fun theCloseKeyStillSitsInsideTheRoundScreen() {
        for (width in listOf(192f, 240f)) {
            val radius = width / 2f
            val headerCenterY = SessionDrawerHeader.topPaddingDp(width).value +
                SessionDrawerHeader.HeaderHeightDp.value / 2f
            val keyCenterX = width - SessionDrawerHeader.keyInsetDp(width).value -
                Wear.Size.Touch.value / 2f
            val distance = hypot(keyCenterX - radius, headerCenterY - radius)
            assertTrue(
                "${width}dp 圆屏上关闭键中心离圆心 $distance > 半径 $radius，图标会画到圆外",
                distance <= radius - 3.9f,
            )
        }
        assertEquals("192dp：圆边几何反解出 13dp", 13f, SessionDrawerHeader.keyInsetDp(192f).value, 0.001f)
        assertEquals("240dp：宽屏必须缩得更多", 21f, SessionDrawerHeader.keyInsetDp(240f).value, 0.001f)
        assertEquals("192dp 顶距沿用旧紧凑档", 6f, SessionDrawerHeader.topPaddingDp(192f).value, 0.001f)
        assertEquals("240dp 顶距沿用舒适档", 12f, SessionDrawerHeader.topPaddingDp(240f).value, 0.001f)
    }
}
