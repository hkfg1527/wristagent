package com.example.myapplication.presentation.ui.metrics

import androidx.compose.ui.unit.dp
import com.example.myapplication.presentation.ui.BottomBarBaseline
import com.example.myapplication.presentation.ui.ChatVisualMetrics
import com.example.myapplication.presentation.ui.OnboardingGeometry
import com.example.myapplication.presentation.ui.chat.ApprovalBandMetrics
import com.example.myapplication.presentation.ui.chat.EmptyStateLayout
import com.example.myapplication.presentation.ui.chat.WingContainerTransformMath
import com.example.myapplication.presentation.ui.chat.WingDialogCardMetrics
import com.example.myapplication.presentation.ui.chat.WingMenuTransformMath
import com.example.myapplication.presentation.ui.settings.SettingsType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 192dp 逐位不变的**表征测试**（characterization / golden test）。
 *
 * 这里的每个数字都不是推出来的：改造**之前**先跑一遍真实实现，把打印出来的值抄进来。
 * 断言一律用 delta = 0f（严格相等，就是逐位相同；近似相等不算数）。
 * 读法：
 * 1. 改造前先跑 —— 必须**全绿**（证明它钉住的是旧值，不是先红后绿的业务用例）；
 * 2. 改完再跑 —— 仍必须全绿，即所有对外数值逐位没变；
 * 3. 以后谁动了任何一个数，这里第一行就红，红里的 expected 就是旧值。
 *
 * 值之所以能安全地用十进制字面量写死：Java/Kotlin 的 Float.toString 输出保证能被解析回同一个
 * float 位模式（9 位有效数字唯一确定 float32），所以 "27.038458f" 解析回来就是旧实现算出的那一串位。
 */
class ScreenMetricsParityTest {

    private fun same(label: String, expected: Float, actual: Float) {
        assertEquals(label + " 的值变了", expected, actual, 0f)
    }

    // ---------------- 空态（192dp 真机）----------------

    @Test
    fun emptyStateAt192IsUnchanged() {
        assertTrue(EmptyStateLayout.isCompact(192f))
        assertFalse("210dp 是阈值本身，旧口径不算紧凑", EmptyStateLayout.isCompact(210f))
        assertFalse("0dp 旧口径不算紧凑（有大于 0 判据）", EmptyStateLayout.isCompact(0f))
        same("greetingFont192", 13f, EmptyStateLayout.greetingFontSizeSp(192f))
        same("greetingLine192", 17f, EmptyStateLayout.greetingLineHeightSp(192f))
        same("listLift192", 12f, EmptyStateLayout.listLiftDp(192f))
        same("greetPad192", 6f, EmptyStateLayout.greetingCardVerticalPaddingDp(192f, 10f))
        same("compactWidth", 210f, EmptyStateLayout.CompactWidthDp)
        same("minOrbGap", 10f, EmptyStateLayout.MinOrbGapDp)
        same("compactCardPad", 6f, EmptyStateLayout.CompactGreetingCardPaddingDp)
        same("greetingFont240", 16f, EmptyStateLayout.greetingFontSizeSp(240f))
        same("greetingLine240", 22f, EmptyStateLayout.greetingLineHeightSp(240f))
        same("listLift240", 0f, EmptyStateLayout.listLiftDp(240f))
        same("greetPad240", 10f, EmptyStateLayout.greetingCardVerticalPaddingDp(240f, 10f))
    }

    // ---------------- 翼菜单 hero 档 ----------------

    @Test
    fun wingMenuHeroTierAt192IsUnchanged() {
        same("compactPageThreshold", 210f, WingMenuTransformMath.CompactPageWidthThreshold)
        assertTrue(WingMenuTransformMath.heroIsCompact(192f))
        assertFalse(WingMenuTransformMath.heroIsCompact(210f))
        assertFalse(WingMenuTransformMath.heroIsCompact(240f))
        same("heroMaxHeight192", 84f, WingMenuTransformMath.heroMaxHeightDp(192f).value)
        same("heroMaxHeight240", 104f, WingMenuTransformMath.heroMaxHeightDp(240f).value)
        assertEquals(1, WingMenuTransformMath.heroPrimaryMaxLines(192f))
        assertEquals(2, WingMenuTransformMath.heroPrimaryMaxLines(240f))
        assertFalse(WingMenuTransformMath.rootEntryShowsSubtitle(192f))
        assertTrue(WingMenuTransformMath.rootEntryShowsSubtitle(240f))
    }

    // ---------------- 翼几何（容器变形起点）----------------

    @Test
    fun wingGeometryAt192IsUnchanged() {
        val start = WingContainerTransformMath.wingStartRectDp(192.dp, 192.dp)
        same("start.left", 30f, start.left)
        same("start.top", 128f, start.top)
        same("start.right", 64f, start.right)
        same("start.bottom", 162f, start.bottom)

        val right = WingContainerTransformMath.rightWingStartRectDp(192.dp, 192.dp)
        same("right.left", 128f, right.left)
        same("right.top", 128f, right.top)
        same("right.right", 162f, right.right)
        same("right.bottom", 162f, right.bottom)

        val start240 = WingContainerTransformMath.wingStartRectDp(240.dp, 240.dp)
        same("start240.left", 54f, start240.left)
        same("start240.top", 176f, start240.top)
        same("start240.right", 88f, start240.right)
        same("start240.bottom", 210f, start240.bottom)

        assertTrue(WingContainerTransformMath.wingFitsInsideRoundScreen(192.dp, 192.dp))
        assertTrue(WingContainerTransformMath.wingFitsInsideRoundScreen(240.dp, 240.dp))

        // 形变终点圆角 = Wear.Radius.Card；0.0.0.331 起归位官方梯队 26dp（原 24dp），
        // 17 + (26−17)×0.37 = 20.33，终点 26。
        same("arcRadius.37", 20.33f, WingContainerTransformMath.arcRadiusDp(0.37f).value)
        same("arcRadius.1", 26f, WingContainerTransformMath.arcRadiusDp(1f).value)
        same("iconCounter.4", 2.5f, WingContainerTransformMath.iconCounterScale(0.4f))
        same("wingSize", 34f, WingContainerTransformMath.WingSizeDp.value)
        same("barHeight", 58f, WingContainerTransformMath.BarHeightDp.value)
        same("bottomInset", 18f, WingContainerTransformMath.BottomInsetDp.value)
        same("centerOffset", 49f, WingContainerTransformMath.WingCenterOffsetXDp.value)
        same("touch", 44f, WingContainerTransformMath.WingTouchSizeDp.value)
        same("startArc", 17f, WingContainerTransformMath.StartArcRadiusDp.value)
        same("scrim", 0.9f, WingContainerTransformMath.ScrimAlphaFraction)
    }

    // ---------------- 底栏基线 / 贴边弧条 ----------------

    @Test
    fun bottomBarBaselineAt192IsUnchanged() {
        same("centerY192", 145f, BottomBarBaseline.blockCenterYDp(192f, 18f, 58f))
        same("centerY240", 193f, BottomBarBaseline.blockCenterYDp(240f, 18f, 58f))
        same("offset0", 24f, BottomBarBaseline.offsetDp(0f))
        same("offsetHalf", 12f, BottomBarBaseline.offsetDp(0.5f))
        same("offset1", 0f, BottomBarBaseline.offsetDp(1f))
        same("collapse.7", 0.48999998f, BottomBarBaseline.collapseFractionOf(0.7f))
        assertTrue(BottomBarBaseline.isCollapsed(0.7f))
        same("drop", 24f, BottomBarBaseline.CollapsedDropDp)
        same("rest", 0f, BottomBarBaseline.RestOffsetDp)
        same("stripGap", 4f, BottomBarBaseline.StripEdgeGapDp)
    }

    @Test
    fun stripArcAt192IsUnchanged() {
        val rest = BottomBarBaseline.stripArc(192f, 145f, 0f, 48f, 48f, 6f)
        same("rest.centerY", 185f, rest.centerYDp)
        same("rest.radius", 89f, rest.radiusDp)
        same("rest.sweep", 27.038458f, rest.sweepDegrees)
        same("rest.thickness", 6f, rest.thicknessDp)
        val restShape = BottomBarBaseline.stripArcShape(rest)
        same("restShape.outer", 92f, restShape.outerRadiusDp)
        same("restShape.inner", 86f, restShape.innerRadiusDp)
        same("restShape.start", 76.480774f, restShape.startDegrees)
        same("restShape.cap", 3f, restShape.capRadiusDp)
        assertFalse(restShape.isPie)

        val mid = BottomBarBaseline.stripArc(192f, 145f, 0.42f, 48f, 48f, 6f)
        same("mid.centerY", 168.2f, mid.centerYDp)
        same("mid.radius", 51.641003f, mid.radiusDp)
        same("mid.sweep", 27.027462f, mid.sweepDegrees)
        same("mid.thickness", 23.64f, mid.thicknessDp)
        val midShape = BottomBarBaseline.stripArcShape(mid)
        same("midShape.outer", 63.461002f, midShape.outerRadiusDp)
        same("midShape.inner", 39.821003f, midShape.innerRadiusDp)
        same("midShape.cap", 11.82f, midShape.capRadiusDp)

        val orb = BottomBarBaseline.stripArc(192f, 145f, 1f, 48f, 48f, 6f)
        same("orb.centerY", 145f, orb.centerYDp)
        same("orb.radius", 0.05f, orb.radiusDp)
        same("orb.sweep", 1f, orb.sweepDegrees)
        same("orb.thickness", 48f, orb.thicknessDp)
        val orbShape = BottomBarBaseline.stripArcShape(orb)
        same("orbShape.outer", 24.05f, orbShape.outerRadiusDp)
        same("orbShape.inner", 0f, orbShape.innerRadiusDp)
        same("orbShape.start", 89.5f, orbShape.startDegrees)
        same("orbShape.cap", 24f, orbShape.capRadiusDp)
        assertTrue(orbShape.isPie)
    }

    // ---------------- 设置页字号档 ----------------

    @Test
    fun settingsTypeTiersAreUnchanged() {
        fun check(
            width: Float,
            title: Float,
            titleLh: Float,
            secondary: Float,
            secondaryLh: Float,
            rowMin: Float,
            lines: Int,
            stacked: Boolean,
        ) {
            val type = SettingsType.forWidth(width)
            same("settings($width).title", title, type.titleSp)
            same("settings($width).titleLineHeight", titleLh, type.titleLineHeightSp)
            same("settings($width).secondary", secondary, type.secondarySp)
            same("settings($width).secondaryLineHeight", secondaryLh, type.secondaryLineHeightSp)
            same("settings($width).rowMinHeight", rowMin, type.rowMinHeightDp)
            assertEquals("settings($width).titleMaxLines", lines, type.titleMaxLines)
            assertEquals("settings($width).stackedValue", stacked, type.stackedValue)
        }
        check(0f, 13.5f, 17f, 11.5f, 15f, 56f, 2, true)
        check(192f, 13.5f, 17f, 11.5f, 15f, 56f, 2, true)
        check(210f, 14.25f, 18.125f, 11.875f, 15.375f, 57.5f, 2, true)
        check(216f, 14.5f, 18.5f, 12f, 15.5f, 58f, 1, false)
        check(240f, 15.5f, 20f, 12.5f, 16f, 60f, 1, false)
        check(320f, 15.5f, 20f, 12.5f, 16f, 60f, 1, false)
        check(Float.NaN, 13.5f, 17f, 11.5f, 15f, 56f, 2, true)
        same("settings.min", 192f, SettingsType.MinWidthDp)
        same("settings.max", 240f, SettingsType.MaxWidthDp)
    }

    // ---------------- 引导页几何 ----------------

    @Test
    fun onboardingGeometryAt192IsUnchanged() {
        val spec = OnboardingGeometry.layoutFor(192f)
        same("circle", 192f, spec.circleDiameterDp)
        same("contentWidth", 160f, spec.contentWidthDp)
        same("titleWidth", 152f, spec.titleWidthDp)
        same("illustration", 56f, spec.illustrationDp)
        same("frameRadius", 24f, spec.frameRadiusDp)
        same("titleLine", 22f, spec.titleLineDp)
        same("descriptionLine", 18f, spec.descriptionLineDp)
        same("descriptionFont", 14f, spec.descriptionFontSp)
        same("textGroupGap", 2f, spec.textGroupGapDp)
        same("footerGap", 4f, spec.footerGapDp)
        same("footerHeight", 44f, spec.footerHeightDp)
        same("skipWidth", 44f, spec.skipWidthDp)
        same("actionWidth", 48f, spec.actionWidthDp)
        same("dotsWidth", 36f, spec.dotsWidthDp)
        same("dotsRowHeight", 4f, spec.dotsRowHeightDp)
        same("footerMiddleGap", 12f, spec.footerMiddleGapDp)
        same("footerWidth", 104f, spec.footerWidthDp)
        same("bodyHeight", 96f, spec.bodyHeightDp)
        same("contentHeight", 150f, spec.contentHeightDp)
        same("contentTop", -75f, spec.contentTopDp)
        same("contentCenterOffset", 0f, spec.contentCenterOffsetDp)
        same("illustrationTop", -75f, spec.illustrationTopDp)
        same("titleTop", -19f, spec.titleTopDp)
        same("descriptionTop", 3f, spec.descriptionTopDp)
        same("dotsTop", 23f, spec.dotsTopDp)
        same("footerTop", 31f, spec.footerTopDp)

        val wide = OnboardingGeometry.layoutFor(240f)
        same("wide.circle", 240f, wide.circleDiameterDp)
        same("wide.contentWidth", 176f, wide.contentWidthDp)
        same("wide.illustration", 96f, wide.illustrationDp)
        same("wide.frameRadius", 40f, wide.frameRadiusDp)
        same("wide.contentTop", -106f, wide.contentTopDp)
        same("wide.footerTop", 50f, wide.footerTopDp)

        same("compactDiameter", 192f, OnboardingGeometry.CompactCircleDiameterDp)
        same("referenceDiameter", 233f, OnboardingGeometry.CircleDiameterDp)
        same("emulatedDiameter", 240f, OnboardingGeometry.EmulatedCircleDiameterDp)
        same("entryShift", 4f, OnboardingGeometry.EntryShiftDp)
        same("gap", 4f, OnboardingGeometry.GapDp)
    }

    // ---------------- 审批分带 ----------------

    @Test
    fun approvalBandMetricsAt192AreUnchanged() {
        same("header", 58f, ApprovalBandMetrics.HEADER_HEIGHT_DP)
        same("reserve64", 88f, ApprovalBandMetrics.contentBandReserveDp(64f))
        same("band192", 46f, ApprovalBandMetrics.contentBandHeightDp(192f, 64f))
        same("band240", 94f, ApprovalBandMetrics.contentBandHeightDp(240f, 64f))
        same("stack192", 192f, ApprovalBandMetrics.stackHeightDp(192f, 64f))
        same("stack240", 240f, ApprovalBandMetrics.stackHeightDp(240f, 64f))
        same("corner", 85.77739f, ApprovalBandMetrics.farthestCornerRadiusDp(72.4f, 46f))
        same("barBottomInset", 12f, ApprovalBandMetrics.BAR_BOTTOM_INSET_DP)
        same("contentToTrackGap", 12f, ApprovalBandMetrics.CONTENT_TO_TRACK_GAP_DP)
        same("headerTopPad", 8f, ApprovalBandMetrics.HEADER_TOP_PAD_DP)
        same("headerTitleLine", 24f, ApprovalBandMetrics.HEADER_TITLE_LINE_DP)
        same("headerTitleToBars", 8f, ApprovalBandMetrics.HEADER_TITLE_TO_BARS_DP)
        same("headerBars", 8f, ApprovalBandMetrics.HEADER_BARS_DP)
        same("blockGap", 10f, ApprovalBandMetrics.BLOCK_GAP_DP)
    }

    @Test
    fun approvalTextWidthMatchesTheOldInlineFormula() {
        // 旧实现是就地算的：(screenWidthDp * 0.80f).coerceIn(148f, 190f)
        same("w192", 153.6f, ScreenMetrics.ofWidth(192f).approvalTextWidthDp)
        same("w210", 168f, ScreenMetrics.ofWidth(210f).approvalTextWidthDp)
        same("w240", 190f, ScreenMetrics.ofWidth(240f).approvalTextWidthDp)
        same("w320", 190f, ScreenMetrics.ofWidth(320f).approvalTextWidthDp)
        same("w160", 148f, ScreenMetrics.ofWidth(160f).approvalTextWidthDp)
    }

    // ---------------- 聊天列表几何（本次未改写，钉住作为参照）----------------

    @Test
    fun chatVisualMetricsAt192AreUnchanged() {
        same("listPad192", 9.984f, ChatVisualMetrics.listHorizontalPaddingDp(192f))
        same("content192", 172.032f, ChatVisualMetrics.listContentWidthDp(192f))
        same("card192", 172.032f, ChatVisualMetrics.agentCardMaxWidthDp(192f))
        same("userBubble192", 134.18495f, ChatVisualMetrics.userBubbleWidthDp(ChatVisualMetrics.listContentWidthDp(192f)))
        same("listPad240", 12.4800005f, ChatVisualMetrics.listHorizontalPaddingDp(240f))
        same("content240", 215.04f, ChatVisualMetrics.listContentWidthDp(240f))
        same("card240", 204f, ChatVisualMetrics.agentCardMaxWidthDp(240f))
        same("userBubble240", 167.73119f, ChatVisualMetrics.userBubbleWidthDp(ChatVisualMetrics.listContentWidthDp(240f)))
        same("bubbleMax", 184f, ChatVisualMetrics.BubbleMaxWidthDp)
        same("bubblePad", 14f, ChatVisualMetrics.BubblePaddingDp)
        same("orb", 52f, ChatVisualMetrics.OrbDiameterDp)
        same("glyph", 22f, ChatVisualMetrics.OrbGlyphDp)
        same("paddingRatio", 0.052f, ChatVisualMetrics.ListHorizontalPaddingRatio)
    }

    // ---------------- 翼 → 输入卡比例几何 ----------------

    @Test
    fun wingDialogCardMetricsAt192AreUnchanged() {
        same("marginX192", 9.983999f, WingDialogCardMetrics.horizontalMarginDp(192.dp).value)
        same("marginY192", 19.2f, WingDialogCardMetrics.verticalMarginDp(192.dp).value)
        same("width192", 172.032f, WingDialogCardMetrics.cardWidthDp(192.dp).value)
        same("height192", 153.6f, WingDialogCardMetrics.cardHeightDp(192.dp).value)
        same("width240", 215.04001f, WingDialogCardMetrics.cardWidthDp(240.dp).value)
        same("height240", 192f, WingDialogCardMetrics.cardHeightDp(240.dp).value)
        // Rect.toString 会把 9.983999 打成 10.0，别拿它当期望值 —— 这里取的是逐位真值。
        val rect192 = WingDialogCardMetrics.cardRectDp(192.dp, 192.dp)
        same("rect192.left", 9.983999f, rect192.left)
        same("rect192.top", 19.2f, rect192.top)
        same("rect192.right", 182.016f, rect192.right)
        same("rect192.bottom", 172.8f, rect192.bottom)
        same("horizontalPercent", 5.2f, WingDialogCardMetrics.HorizontalMarginPercent)
        same("verticalPercent", 10f, WingDialogCardMetrics.VerticalMarginPercent)
    }

    // ---------------- 新真源与旧口径对账 ----------------

    @Test
    fun screenMetricsReproducesTheLegacyNumbersExactly() {
        val narrow = ScreenMetrics.of(192f, 192f)
        same("metrics.centerY", 145f, narrow.bottomBarCenterYDp)
        same("metrics.header", 58f, narrow.approvalHeaderHeightDp)
        same("metrics.reserve", 88f, narrow.approvalContentBandReserveDp)
        same("metrics.band", 46f, narrow.approvalContentBandHeightDp)
        same("metrics.stack", 192f, narrow.approvalStackHeightDp)
        same("metrics.textWidth", 153.6f, narrow.approvalTextWidthDp)
        same("metrics.metaballCanvas", 78f, narrow.metaballCanvasHeightDp)
        same("metrics.blockHeight", 64f, narrow.approvalBlockHeightDp)
        same("metrics.capsuleHeight", 32f, narrow.approvalCapsuleHeightDp)
        same("metrics.rememberBand", 20f, narrow.approvalRememberBandHeightDp)

        same("metrics.settingsTitle192", 13.5f, narrow.settingsTitleSp)
        same("metrics.settingsTitle210", 14.25f, ScreenMetrics.ofWidth(210f).settingsTitleSp)
        same("metrics.settingsTitle216", 14.5f, ScreenMetrics.ofWidth(216f).settingsTitleSp)
        same("metrics.settingsTitle240", 15.5f, ScreenMetrics.ofWidth(240f).settingsTitleSp)
        same("metrics.settingsRow192", 56f, narrow.settingsRowMinHeightDp)
        same("metrics.settingsRow240", 60f, ScreenMetrics.ofWidth(240f).settingsRowMinHeightDp)
        same("metrics.settingsSecondary192", 11.5f, narrow.settingsSecondarySp)
        same("metrics.settingsSecondaryLine192", 15f, narrow.settingsSecondaryLineHeightSp)
        same("metrics.settingsTitleLine192", 17f, narrow.settingsTitleLineHeightSp)

        same("metrics.hero192", 84f, narrow.heroMaxHeightDp)
        same("metrics.hero240", 104f, ScreenMetrics.ofWidth(240f).heroMaxHeightDp)
        same("metrics.greetingFont192", 13f, narrow.greetingFontSizeSp)
        same("metrics.greetingLine192", 17f, narrow.greetingLineHeightSp)
        same("metrics.lift192", 12f, narrow.emptyStateLiftDp)
        same("metrics.cardPad", 6f, narrow.greetingCardCompactPaddingDp)
        same("metrics.minOrbGap", 10f, narrow.emptyStateMinOrbGapDp)
        same("metrics.onboarding192", 0f, narrow.onboardingProgress)
        same("metrics.onboarding233", 1f, ScreenMetrics.ofWidth(233f).onboardingProgress)
    }

    /**
     * 常数本体必须被钉住，不能只钉"调用方传进去的字面量"。
     *
     * 没有这一段的话：ParityTest 里写的是 blockCenterYDp(192f, 18f, 58f)，只要有人把
     * ScreenMetrics.BottomBarBottomInsetDp 从 18 改成 20，测试仍然全绿（它传的仍是旧数），
     * 真机上底栏却已经下移 2dp。所以这里直接断言常数本身的值。
     */
    @Test
    fun screenMetricsConstantsThemselvesArePinned() {
        same("BottomBarBottomInsetDp", 18f, ScreenMetrics.BottomBarBottomInsetDp)
        same("BottomBarBlockHeightDp", 58f, ScreenMetrics.BottomBarBlockHeightDp)
        same("OrbDiameterDp", 52f, ScreenMetrics.OrbDiameterDp)
        same("TouchTargetDp", 44f, ScreenMetrics.TouchTargetDp)
        same("WingTouchDiameterDp", 44f, ScreenMetrics.WingTouchDiameterDp)
        same("OrbVisualDiameterDp", 48f, ScreenMetrics.OrbVisualDiameterDp)
        same("WingVisualDiameterDp", 34f, ScreenMetrics.WingVisualDiameterDp)
        // 单向依赖的落点：令牌对象读过来必须是同一串数
        same("Wear.Size.Touch", 44f, com.example.myapplication.presentation.ui.theme.Wear.Size.Touch.value)
        same("Wear.Size.Orb", 52f, com.example.myapplication.presentation.ui.theme.Wear.Size.Orb.value)
    }

    @Test
    fun screenMetricsConstantsEqualTheirLegacyOwners() {
        same("settingsMin", ScreenMetrics.CompactDiameterDp, SettingsType.MinWidthDp)
        same("settingsMax", ScreenMetrics.WideDiameterDp, SettingsType.MaxWidthDp)
        same("onboardingCompact", ScreenMetrics.CompactDiameterDp, OnboardingGeometry.CompactCircleDiameterDp)
        same("onboardingReference", ScreenMetrics.ReferenceDiameterDp, OnboardingGeometry.CircleDiameterDp)
        same("onboardingEmulated", ScreenMetrics.WideDiameterDp, OnboardingGeometry.EmulatedCircleDiameterDp)
        same("emptyCompactWidth", ScreenMetrics.CompactWidthThresholdDp, EmptyStateLayout.CompactWidthDp)
        same("wingMenuCompactWidth", ScreenMetrics.CompactWidthThresholdDp, WingMenuTransformMath.CompactPageWidthThreshold)
        same("emptyMinOrbGap", ScreenMetrics.EmptyStateMinOrbGapDp, EmptyStateLayout.MinOrbGapDp)
        same("emptyCardPad", ScreenMetrics.GreetingCardCompactPaddingDp, EmptyStateLayout.CompactGreetingCardPaddingDp)
        same("wingBarHeight", ScreenMetrics.BottomBarBlockHeightDp, WingContainerTransformMath.BarHeightDp.value)
        same("wingBottomInset", ScreenMetrics.BottomBarBottomInsetDp, WingContainerTransformMath.BottomInsetDp.value)
        same("wingCenterOffset", ScreenMetrics.WingCenterOffsetDp, WingContainerTransformMath.WingCenterOffsetXDp.value)
        same("wingTouch", ScreenMetrics.WingTouchDiameterDp, WingContainerTransformMath.WingTouchSizeDp.value)
        same("wingSize", ScreenMetrics.WingVisualDiameterDp, WingContainerTransformMath.WingSizeDp.value)
        same("approvalTopPad", ScreenMetrics.ApprovalHeaderTopPadDp, ApprovalBandMetrics.HEADER_TOP_PAD_DP)
        same("approvalTitleLine", ScreenMetrics.ApprovalHeaderTitleLineDp, ApprovalBandMetrics.HEADER_TITLE_LINE_DP)
        same("approvalTitleToBars", ScreenMetrics.ApprovalHeaderTitleToBarsDp, ApprovalBandMetrics.HEADER_TITLE_TO_BARS_DP)
        same("approvalBars", ScreenMetrics.ApprovalBarsDp, ApprovalBandMetrics.HEADER_BARS_DP)
        same("approvalBlockGap", ScreenMetrics.ApprovalBlockGapDp, ApprovalBandMetrics.BLOCK_GAP_DP)
        same("approvalBottomInset", ScreenMetrics.ApprovalBarBottomInsetDp, ApprovalBandMetrics.BAR_BOTTOM_INSET_DP)
        same("approvalTrackGap", ScreenMetrics.ApprovalContentToTrackGapDp, ApprovalBandMetrics.CONTENT_TO_TRACK_GAP_DP)
        same("dialogHorizontal", ScreenMetrics.DialogHorizontalMarginPercent, WingDialogCardMetrics.HorizontalMarginPercent)
        same("dialogVertical", ScreenMetrics.DialogVerticalMarginPercent, WingDialogCardMetrics.VerticalMarginPercent)
    }
}
