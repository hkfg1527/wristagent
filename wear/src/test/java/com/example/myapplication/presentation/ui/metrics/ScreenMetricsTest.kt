package com.example.myapplication.presentation.ui.metrics

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 屏幕度量的可执行规格（纯 JVM，无 Compose 运行时）。
 *
 * 断点只取**代码里真实存在的**四个数（取证方式：grep 主源码，见各常量注释）：
 * - 192dp：Pixel Watch 2（384px @2x）= [ScreenMetrics.CompactDiameterDp]，也是设置页字号插值下界；
 * - 210dp：[ScreenMetrics.CompactWidthThresholdDp]，空态排版与翼菜单 hero 档两条独立判据都取这个值；
 * - 233dp：TicWatch Pro 5（466px @2x）= 引导页设计参考直径 [ScreenMetrics.ReferenceDiameterDp]；
 * - 240dp：480px @2x 模拟器 / 最宽真实圆屏 = [ScreenMetrics.WideDiameterDp]，设置页字号插值上界。
 *
 * 320dp 在**主源码里没有任何依据**（项目里出现的 320 全是 density=320dpi）：按「超出 240 一律夹到最宽档」
 * 的既有口径处理，所以本测试对 320 的断言就是"等于 240 档"。这一条是刻意钉住的：
 * 哪天有人再想加一档大屏，必须先改这里并给出真机证据。
 */
class ScreenMetricsTest {

    private fun at192() = ScreenMetrics.of(192f, 192f)
    private fun at210() = ScreenMetrics.of(210f, 210f)
    private fun at240() = ScreenMetrics.of(240f, 240f)
    private fun at320() = ScreenMetrics.of(320f, 320f)

    // ---------------- 断点与档位 ----------------

    @Test
    fun breakpointsAreTheFourNumbersFoundInTheCodebase() {
        assertEquals(192f, ScreenMetrics.CompactDiameterDp, 0f)
        assertEquals(210f, ScreenMetrics.CompactWidthThresholdDp, 0f)
        assertEquals(233f, ScreenMetrics.ReferenceDiameterDp, 0f)
        assertEquals(240f, ScreenMetrics.WideDiameterDp, 0f)
    }

    @Test
    fun eachBreakpointLandsInTheExpectedTier() {
        assertEquals(ScreenTier.Compact, at192().tier)
        assertTrue("192dp 必须判为紧凑档", at192().isCompact)
        assertFalse("192dp 不是宽档", at192().isWide)

        assertEquals(ScreenTier.Standard, at210().tier)
        assertFalse("210dp 是阈值本身，不算紧凑（旧口径 < 210）", at210().isCompact)

        assertEquals(ScreenTier.Wide, at240().tier)
        assertTrue("240dp 是最宽真实圆屏", at240().isWide)

        assertEquals("320dp 没有代码依据，必须夹成最宽档", ScreenTier.Wide, at320().tier)
        assertEquals("320dp 的派生值必须与 240dp 完全一致", at240().settingsTitleSp, at320().settingsTitleSp, 0f)
        assertEquals(at240().settingsRowMinHeightDp, at320().settingsRowMinHeightDp, 0f)
        assertEquals(at240().heroMaxHeightDp, at320().heroMaxHeightDp, 0f)
        assertEquals(at240().approvalTextWidthDp, at320().approvalTextWidthDp, 0f)
    }

    @Test
    fun circleDiameterFollowsTheSmallerSideAndIsClampedToTheNarrowestRealWatch() {
        assertEquals(192f, ScreenMetrics.of(192f, 233f).circleDiameterDp, 0f)
        assertEquals(192f, ScreenMetrics.of(233f, 192f).circleDiameterDp, 0f)
        assertEquals("比 192 还窄的屏按 192 处理（不会继续压缩字号）", 192f, ScreenMetrics.of(120f, 120f).circleDiameterDp, 0f)
    }

    // ---------------- 192dp（真机） ----------------

    @Test
    fun at192EverythingMatchesThePixelWatchTwoValues() {
        val m = at192()
        assertEquals(13.5f, m.settingsTitleSp, 0f)
        assertEquals(17f, m.settingsTitleLineHeightSp, 0f)
        assertEquals(11.5f, m.settingsSecondarySp, 0f)
        assertEquals(15f, m.settingsSecondaryLineHeightSp, 0f)
        assertEquals(56f, m.settingsRowMinHeightDp, 0f)
        assertEquals(2, m.settingsTitleMaxLines)
        assertTrue("192dp 的取值必须落到第二行", m.settingsStackedValue)

        assertEquals(13f, m.greetingFontSizeSp, 0f)
        assertEquals(17f, m.greetingLineHeightSp, 0f)
        assertEquals(12f, m.emptyStateLiftDp, 0f)
        assertEquals(6f, m.greetingCardCompactPaddingDp, 0f)
        assertEquals(10f, m.emptyStateMinOrbGapDp, 0f)

        assertEquals(84f, m.heroMaxHeightDp, 0f)
        assertEquals(1, m.heroPrimaryMaxLines)
        assertFalse("192dp 根级大条目只留标题", m.rootEntryShowsSubtitle)
        assertEquals(0f, m.onboardingProgress, 0f)
    }

    @Test
    fun at192TheApprovalBandAndCapsuleNumbersAreExact() {
        val m = at192()
        assertEquals(58f, m.approvalHeaderHeightDp, 0f)
        assertEquals(88f, m.approvalContentBandReserveDp, 0f)
        assertEquals(46f, m.approvalContentBandHeightDp, 0f)
        assertEquals(192f, m.approvalStackHeightDp, 0f)
        assertEquals("文案宽 = 屏宽 × 0.80", 153.6f, m.approvalTextWidthDp, 0f)
        assertEquals(64f, m.approvalBlockHeightDp, 0f)
        assertEquals(32f, m.approvalCapsuleHeightDp, 0f)
        assertEquals(20f, m.approvalRememberBandHeightDp, 0f)
    }

    // ---------------- 210dp（紧凑阈值） ----------------

    @Test
    fun at210TheInterpolatedTypeAndTheCompactFlagBothFlipExactlyAtTheThreshold() {
        val m = at210()
        assertEquals(14.25f, m.settingsTitleSp, 0f)
        assertEquals(18.125f, m.settingsTitleLineHeightSp, 0f)
        assertEquals(11.875f, m.settingsSecondarySp, 0f)
        assertEquals(15.375f, m.settingsSecondaryLineHeightSp, 0f)
        assertEquals(57.5f, m.settingsRowMinHeightDp, 0f)
        assertEquals("216dp 之前允许两行", 2, m.settingsTitleMaxLines)
        assertTrue(m.settingsStackedValue)

        assertEquals("210dp 已经不是紧凑档", 16f, m.greetingFontSizeSp, 0f)
        assertEquals(22f, m.greetingLineHeightSp, 0f)
        assertEquals(0f, m.emptyStateLiftDp, 0f)
        assertEquals(104f, m.heroMaxHeightDp, 0f)
        assertEquals(2, m.heroPrimaryMaxLines)
        assertTrue(m.rootEntryShowsSubtitle)
        assertEquals(168f, m.approvalTextWidthDp, 0f)
    }

    @Test
    fun theTwoLineRuleFlipsAt216NotAt210() {
        assertEquals(2, ScreenMetrics.of(215.9f).settingsTitleMaxLines)
        assertEquals(1, ScreenMetrics.of(216f).settingsTitleMaxLines)
        assertTrue(ScreenMetrics.of(215.9f).settingsStackedValue)
        assertFalse(ScreenMetrics.of(216f).settingsStackedValue)
    }

    // ---------------- 240dp（模拟器 / 最宽真表） ----------------

    @Test
    fun at240TheTypeStackIsAtItsWidestTier() {
        val m = at240()
        assertEquals(15.5f, m.settingsTitleSp, 0f)
        assertEquals(20f, m.settingsTitleLineHeightSp, 0f)
        assertEquals(12.5f, m.settingsSecondarySp, 0f)
        assertEquals(16f, m.settingsSecondaryLineHeightSp, 0f)
        assertEquals(60f, m.settingsRowMinHeightDp, 0f)
        assertEquals(1, m.settingsTitleMaxLines)
        assertFalse(m.settingsStackedValue)
        assertEquals(190f, m.approvalTextWidthDp, 0f)
        assertEquals(94f, m.approvalContentBandHeightDp, 0f)
        assertEquals(240f, m.approvalStackHeightDp, 0f)
        assertEquals("1.0 = 已顶到参考直径", 1f, m.onboardingProgress, 0f)
    }

    // ---------------- 字体缩放 ----------------

    @Test
    fun fontScaleOnlyScalesTextAndNeverMovesBreakpoints() {
        val scaled = ScreenMetrics.of(192f, 192f, fontScale = 1.3f)
        assertEquals("字号档是屏宽的派生值，不随字体缩放变", 13.5f, scaled.settingsTitleSp, 0f)
        assertEquals("断点同理不变", ScreenTier.Compact, scaled.tier)
        assertEquals(17.55f, scaled.scaledSp(13.5f), 1e-4f)
        assertEquals("默认 fontScale=1 时是恒等变换", 13.5f, at192().scaledSp(13.5f), 0f)
    }

    @Test
    fun fontScaleIsClampedIntoTheRangeTheSettingsScreenCanWrite() {
        assertEquals(1.45f, ScreenMetrics.of(192f, 192f, 5f).effectiveFontScale, 0f)
        assertEquals(0.85f, ScreenMetrics.of(192f, 192f, 0.1f).effectiveFontScale, 0f)
        assertEquals(1f, ScreenMetrics.of(192f, 192f, Float.NaN).effectiveFontScale, 0f)
    }

    // ---------------- 退化输入 ----------------

    @Test
    fun degenerateSizesNeverProduceNaNOrNegativeGeometry() {
        listOf(0f, -12f, Float.NaN, Float.POSITIVE_INFINITY).forEach { raw ->
            val m = ScreenMetrics.of(raw, raw)
            assertTrue("widthDp=$raw 的标题字号必须有限，实得 ${m.settingsTitleSp}", m.settingsTitleSp.isFinite())
            assertTrue("widthDp=$raw 的圆直径必须有限，实得 ${m.circleDiameterDp}", m.circleDiameterDp.isFinite())
            assertTrue("widthDp=$raw 的审批带高必须非负，实得 ${m.approvalContentBandHeightDp}", m.approvalContentBandHeightDp >= 0f)
            assertTrue("widthDp=$raw 的文案宽必须非负，实得 ${m.approvalTextWidthDp}", m.approvalTextWidthDp >= 0f)
            assertTrue("widthDp=$raw 的底栏栏心必须有限", m.bottomBarCenterYDp.isFinite())
        }
        assertFalse("0dp 不算紧凑屏（旧口径有 > 0 判据）", ScreenMetrics.of(0f).isCompact)
        assertEquals("退化宽度回落到最窄档", 13.5f, ScreenMetrics.of(Float.NaN).settingsTitleSp, 0f)
    }
}
