package com.example.myapplication.presentation.ui.chat

import androidx.compose.ui.unit.dp
import com.example.myapplication.presentation.ui.SessionDrawerHeader
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 子页标题在窄屏（192dp 真表）不被截断的排版判据（T4 真机验收回归）。
 *
 * 缺陷现场：子页头部排完「返回 44 + 间距 + 标题 + 间距 + 关闭 44 + 左右各 12」后，
 * 192dp 只剩 64dp 给标题，14sp 的「会话管理」被截成「会话…」。
 * 修复口径：窄屏内边距 4dp / 间距 6dp / 字号 12sp → 标题拿到 84dp 且左对齐紧跟返回键。
 */
class WingMenuHeaderFitTest {

    /** 4 个汉字的纯字宽（1 个汉字 ≈ 1em，不叠加任何字距保险）。 */
    private fun fourCjkWidthDp(screenWidthDp: Float): Float =
        4f * SessionDrawerHeader.subPageTitleFontSizeSp(screenWidthDp)

    @Test
    fun subPageTitleDropsTo12spOnNarrowScreens() {
        assertEquals("192dp 真表：12sp", 12f, SessionDrawerHeader.subPageTitleFontSizeSp(192f), 0f)
        assertEquals("209dp 仍降档", 12f, SessionDrawerHeader.subPageTitleFontSizeSp(209.9f), 0f)
        assertEquals("240dp 模拟器：沿用根级 14sp", 14f, SessionDrawerHeader.subPageTitleFontSizeSp(240f), 0f)
    }

    @Test
    fun narrowHeaderGivesTheTitleEnoughRoomForTwoWordLabels() {
        val width = SessionDrawerHeader.subPageTitleMaxWidthDp(192f)
        assertEquals("192dp：左右各 4 + 两颗 44 + 两段 6 → 84dp", 84f, width, 0.01f)
        assertTrue(
            "「会话管理」4 个汉字必须整行放得下（$width dp vs ${fourCjkWidthDp(192f)} dp）",
            width >= fourCjkWidthDp(192f) + 8f
        )
        assertTrue(
            "英文「Sessions」也要放得下",
            width >= 8f * SessionDrawerHeader.subPageTitleFontSizeSp(192f) * 0.62f
        )
    }

    @Test
    fun wideHeaderKeepsTheGenerousPadding() {
        assertEquals("240dp：内边距沿用 12dp", 12f, SessionDrawerHeader.headerHorizontalPaddingDp(240f).value, 0f)
        assertEquals("192dp：内边距收到 4dp", 4f, SessionDrawerHeader.headerHorizontalPaddingDp(192f).value, 0f)
        assertEquals("240dp：间距沿用 8dp", 8f, SessionDrawerHeader.headerItemSpacingDp(240f).value, 0f)
        assertEquals("192dp：间距收到 6dp", 6f, SessionDrawerHeader.headerItemSpacingDp(192f).value, 0f)
        // 修复前那 64dp 的算法必须已经回不去
        assertFalse(
            "64dp（12dp 内边距 + 8dp 间距）正是截断缺陷的排版",
            SessionDrawerHeader.subPageTitleMaxWidthDp(192f) <= 64f
        )
    }

    @Test
    fun narrowTitleBeatsTheOldLayoutByAtLeastOneLineOfRoom() {
        // 旧排版：192 − 24 − 88 − 16 = 64dp。新排版必须显著更宽，否则只是"换个字号硬挤"。
        assertTrue(
            "新排版必须比旧排版多出至少 16dp",
            SessionDrawerHeader.subPageTitleMaxWidthDp(192f) >= 64f + 16f
        )
        assertTrue(
            "字号与可排版宽度协同后，标题余量必须为正",
            SessionDrawerHeader.subPageTitleMaxWidthDp(192f) - fourCjkWidthDp(192f) > 0f
        )
        assertEquals(
            "240dp 的标签页宽度也必须合理（不因窄屏分支回退）",
            240f - 24f - 88f - 16f,
            SessionDrawerHeader.subPageTitleMaxWidthDp(240f),
            0.01f
        )
        assertEquals("dp 单位不得丢", 84f, SessionDrawerHeader.subPageTitleMaxWidthDp(192f).dp.value, 0.01f)
    }
}
