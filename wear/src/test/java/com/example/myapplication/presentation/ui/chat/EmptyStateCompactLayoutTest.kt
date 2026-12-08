package com.example.myapplication.presentation.ui.chat

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 192dp 空态排版契约（先红后绿）：问候卡必须让开主球顶部，且文字不能被挤到时钟带里。
 */
class EmptyStateCompactLayoutTest {

    @Test
    fun compactScreenUsesSmallerTextAndLiftsTheList() {
        assertTrue("192dp 属于紧凑屏", EmptyStateLayout.isCompact(192f))
        assertTrue("240dp 不是紧凑屏", !EmptyStateLayout.isCompact(240f))
        assertFalse("非法宽度不按紧凑处理（避免 0dp 误判）", EmptyStateLayout.isCompact(0f))

        assertEquals("192dp 问候卡字号 13sp", 13f, EmptyStateLayout.greetingFontSizeSp(192f), 0.001f)
        assertEquals("240dp 问候卡字号 16sp", 16f, EmptyStateLayout.greetingFontSizeSp(240f), 0.001f)
        assertEquals("192dp 行高 17sp", 17f, EmptyStateLayout.greetingLineHeightSp(192f), 0.001f)
        assertEquals("240dp 行高 22sp", 22f, EmptyStateLayout.greetingLineHeightSp(240f), 0.001f)

        assertEquals("192dp 需要上提 12dp", 12f, EmptyStateLayout.listLiftDp(192f), 0.001f)
        assertEquals("240dp 不上提", 0f, EmptyStateLayout.listLiftDp(240f), 0.001f)
    }

    @Test
    fun compactGreetingCardPadsTighterSoTheCardClearsTheOrb() {
        // 0.0.0.316 真机实测：上提 10dp 后卡片底边 124.5dp、主球顶边 124dp → 间距 -0.5dp（仍贴着）。
        // 卡片正文已到 13sp，剩下的余量只能从垂直内边距里省。
        val defaultPaddingDp = 10f
        val compactPadding = EmptyStateLayout.greetingCardVerticalPaddingDp(192f, defaultPaddingDp)
        val regularPadding = EmptyStateLayout.greetingCardVerticalPaddingDp(240f, defaultPaddingDp)

        assertEquals("240dp 沿用卡片默认内边距", defaultPaddingDp, regularPadding, 0.001f)
        assertTrue(
            "紧凑屏问候卡垂直内边距必须 <= 6.5dp（当前=$compactPadding）",
            compactPadding <= 6.5f,
        )

        val savedDp = (defaultPaddingDp - compactPadding) * 2f
        val extraLiftDp = EmptyStateLayout.listLiftDp(192f) - 10f
        assertTrue("卡片至少要让出 8dp 高度（当前=$savedDp）", savedDp >= 8f)
        assertTrue(
            "内边距让出 + 额外上提必须补足 10dp 间隔（当前=${savedDp + extraLiftDp}）",
            savedDp + extraLiftDp >= EmptyStateLayout.MinOrbGapDp,
        )
    }

    @Test
    fun compactLiftClearsTheOrbTopByTheRequiredGap() {
        // 以 0.0.0.316 的真机实测为基线（home-fresh.png，384px @2.0）：
        // 13sp + 上提 10dp 之后，问候卡底边 y=124.5dp、主球顶边 y=124dp → 间距 -0.5dp（仍然贴着）。
        // 0.0.0.314 台账里"按 19% 等比缩高"的推算已被这次实测否掉，不再用合成系数。
        val measuredGapAt316Dp = -0.5f
        val cardTopAt316Dp = 36f

        val paddingSavedDp = (10f - EmptyStateLayout.greetingCardVerticalPaddingDp(192f, 10f)) * 2f
        val extraLiftDp = EmptyStateLayout.listLiftDp(192f) - 10f
        val gap = measuredGapAt316Dp + paddingSavedDp + extraLiftDp

        assertTrue(
            "紧凑屏问候卡底边与主球顶部的间隔必须在 8~12dp（当前=$gap）",
            gap >= EmptyStateLayout.MinOrbGapDp - 2f && gap <= EmptyStateLayout.MinOrbGapDp + 2f
        )
        val cardTop = cardTopAt316Dp - extraLiftDp
        assertTrue("卡片顶边不能钻进曲面时钟带（当前=$cardTop）", cardTop >= 30f)
    }
}
