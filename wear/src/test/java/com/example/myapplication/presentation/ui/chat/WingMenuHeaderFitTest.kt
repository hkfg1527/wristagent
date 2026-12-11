package com.example.myapplication.presentation.ui.chat

import com.example.myapplication.presentation.ui.SessionDrawerHeader
import com.example.myapplication.presentation.ui.theme.Wear
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 子页标题在窄屏（192dp 真表）不被截断的排版判据（T4 真机验收回归）。
 *
 * 旧实现给子页单开了第三套排版：4dp 内边距 + 6dp 间距 + 12sp 字号，只在"返回键 + 标题 + 关闭键"
 * 三者互相抢宽度时才够用。新规格把三者拆成两层：两颗 44dp 键各占一边，标题在整屏宽度内居中，
 * 可用宽度恒等于"屏宽 − 2×44dp"，字号与根页共用设置页档位。截断缺陷从结构上不再成立。
 */
class WingMenuHeaderFitTest {

    @Test
    fun subPageLabelsFitTheCenteredBand() {
        val band = SessionDrawerHeader.titleAvailableWidthDp(192f)
        val fourCjk = 4f * SessionDrawerHeader.titleFontSizeSp(192f)
        assertTrue(
            "「会话管理」4 个汉字必须整行放得下（band=$band, text=$fourCjk）",
            band >= fourCjk + 8f,
        )
        assertTrue(
            "英文「Sessions」也要放得下",
            band >= 8f * SessionDrawerHeader.titleFontSizeSp(192f) * 0.62f,
        )
        assertEquals("240dp 的标题带同样由同一个函数给出", 152f, SessionDrawerHeader.titleAvailableWidthDp(240f), 0.01f)
    }

    @Test
    fun theBandIsSymmetricSoTheTitleIsTrulyCentered() {
        for (width in listOf(192f, 240f)) {
            assertEquals(
                "${width}dp：可用宽度 = 屏宽 − 左右各一颗 44dp 键（对称才叫居中）",
                width - 2f * Wear.Size.Touch.value,
                SessionDrawerHeader.titleAvailableWidthDp(width),
                0.01f,
            )
        }
    }

    @Test
    fun theOldTruncatingSchemeCannotComeBack() {
        // 旧排版：192 − 24(内边距) − 88(两颗键) − 16(两段间距) = 64dp。新方案必须显著更宽。
        assertTrue(
            "新排版必须比旧的 64dp 截断排版宽出至少 16dp",
            SessionDrawerHeader.titleAvailableWidthDp(192f) >= 64f + 16f,
        )
        assertFalse(
            "子页不许再单开 12sp 字号档（字号只认设置页档位）",
            SessionDrawerHeader.titleFontSizeSp(192f) <= 12f,
        )
    }
}
