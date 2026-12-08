package com.example.myapplication.presentation.ui.settings

import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.sp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 标题转场手感重做的可执行规格（修复①② + R1-3 降级）：
 *
 * ① 滑行：标题文本从 Start 对齐位置滑到 Center 的水平偏移，必须是转场进度的连续函数
 *    —— p=0 精确 Start、p=1 精确 Center（与 textAlign=Center 逐像素一致），中间
 *    允许弹簧过冲（p>1）略过中心再落回；文本占满整行（省略号）时偏移恒为 0。
 * ② 收缩：飞行中的标题样式在「起点样式 ↔ 终点样式」之间连续插值 —— p=0 精确等于
 *    起点样式、p=1 精确等于终点样式（端点与现状完全一致），全程有限、无 NaN；
 *    不可插值的单位（未指定）落到终点值；过冲帧夹在终点样式（字号不做呼吸）。
 * ③ 降级：R1-3 —— 无共享 scope 或关动效时，变形判定必须为不参与（静态路径不变）。
 */
class SettingsTitleSlideTest {

    private val start = TextStyle(fontSize = 14.sp, lineHeight = 20.sp)
    private val end = TextStyle(fontSize = 16.sp, lineHeight = 24.sp)

    // ---- ① 滑行：SettingsTitleSlide.startToCenterOffsetPx ----

    @Test
    fun slideOffsetAtZeroIsExactlyStartAligned() {
        assertEquals(0f, SettingsTitleSlide.startToCenterOffsetPx(200f, 80f, 0f), 0f)
    }

    @Test
    fun slideOffsetAtOneIsExactlyCentered() {
        assertEquals("p=1 的位移必须恰好等于居中偏移，落位后与 textAlign=Center 一致", 60f,
            SettingsTitleSlide.startToCenterOffsetPx(200f, 80f, 1f), 1e-4f)
    }

    @Test
    fun slideOffsetIsLinearMidway() {
        assertEquals(30f, SettingsTitleSlide.startToCenterOffsetPx(200f, 80f, 0.5f), 1e-4f)
    }

    @Test
    fun slideOffsetIsContinuousAndFiniteAcrossProgress() {
        var previous = 0f
        var p = 0f
        while (p <= 1f) {
            val x = SettingsTitleSlide.startToCenterOffsetPx(200f, 80f, p)
            assertTrue("进度 $p 处偏移 $x 必须有限", x.isFinite())
            assertTrue("进度 $p 处偏移必须单调不减（$previous -> $x）", x >= previous - 1e-4f)
            previous = x
            p += 0.01f
        }
    }

    @Test
    fun slideOffsetMayOvershootPastCenter() {
        val center = SettingsTitleSlide.startToCenterOffsetPx(200f, 80f, 1f)
        val over = SettingsTitleSlide.startToCenterOffsetPx(200f, 80f, 1.1f)
        assertTrue("弹簧过冲帧（p=1.1）应超出中心 $center，实得 $over", over > center)
        assertTrue("过冲偏移仍必须有限", over.isFinite())
    }

    @Test
    fun slideOffsetWithEllipsizedTextIsZeroAtEveryProgress() {
        // 文本占满整行（省略号截断）：Start 与 Center 渲染本就一致，任何进度都不得产生位移
        for (p in listOf(0f, 0.5f, 1f, 1.1f)) {
            assertEquals("p=$p 时省略行偏移应为 0", 0f,
                SettingsTitleSlide.startToCenterOffsetPx(200f, 200f, p), 1e-4f)
        }
    }

    @Test
    fun slideOffsetGuardsDegenerateContainers() {
        assertEquals(0f, SettingsTitleSlide.startToCenterOffsetPx(0f, 80f, 1f), 0f)
        assertEquals(0f, SettingsTitleSlide.startToCenterOffsetPx(-10f, 80f, 1f), 0f)
        assertEquals("无界宽度（Infinity）退回 Start", 0f,
            SettingsTitleSlide.startToCenterOffsetPx(Float.POSITIVE_INFINITY, 80f, 1f), 0f)
        assertEquals("非有限文本宽度退回 0", 0f,
            SettingsTitleSlide.startToCenterOffsetPx(200f, Float.NaN, 1f), 0f)
    }

    // ---- ② 收缩：SettingsMorphText.transitionTextStyle ----

    @Test
    fun transitionTextAtStartEqualsTheSourceStyleExactly() {
        val result = SettingsMorphText.transitionTextStyle(start, end, 0f)
        assertEquals("p=0 必须精确等于起点样式（源分区卡标题）", 14f, result.fontSize.value, 0f)
        assertEquals(20f, result.lineHeight.value, 0f)
    }

    @Test
    fun transitionTextAtEndEqualsTheCurrentHeaderStyleExactly() {
        val result = SettingsMorphText.transitionTextStyle(start, end, 1f)
        assertEquals("p=1 必须精确等于终点样式（标题条现状）", 16f, result.fontSize.value, 0f)
        assertEquals(24f, result.lineHeight.value, 0f)
    }

    @Test
    fun transitionTextMidwayInterpolatesContinuously() {
        val result = SettingsMorphText.transitionTextStyle(start, end, 0.5f)
        assertEquals(15f, result.fontSize.value, 1e-4f)
        assertEquals(22f, result.lineHeight.value, 1e-4f)
    }

    @Test
    fun transitionTextStaysFiniteAcrossProgress() {
        var p = 0f
        while (p <= 1f) {
            val s = SettingsMorphText.transitionTextStyle(start, end, p)
            assertTrue("进度 $p 处字号必须有限", s.fontSize.value.isFinite())
            assertTrue("进度 $p 处行高必须有限", s.lineHeight.value.isFinite())
            p += 0.05f
        }
    }

    @Test
    fun transitionTextWithUnspecifiedLineHeightFallsThroughToEnd() {
        val noLineHeight = TextStyle(fontSize = 14.sp)
        val result = SettingsMorphText.transitionTextStyle(noLineHeight, end, 0.5f)
        assertEquals("不可插值的单位落到终点值，不得凭空造值", 24f, result.lineHeight.value, 1e-4f)
        assertEquals("可插值的字号照常插值", 15f, result.fontSize.value, 1e-4f)
    }

    @Test
    fun transitionTextWithEqualEndpointsIsAStaticallyIdenticalNoOp() {
        val result = SettingsMorphText.transitionTextStyle(end, end, 0.5f)
        assertEquals(16f, result.fontSize.value, 0f)
        assertEquals(24f, result.lineHeight.value, 0f)
    }

    @Test
    fun overshootingProgressClampsTextStyleAtTheEndpoint() {
        // 字号不做呼吸：弹簧过冲帧直接落在端点样式，落位回弹只留给水平位移
        assertEquals(16f, SettingsMorphText.transitionTextStyle(start, end, 1.1f).fontSize.value, 0f)
        assertEquals(24f, SettingsMorphText.transitionTextStyle(start, end, 1.1f).lineHeight.value, 0f)
        assertEquals(14f, SettingsMorphText.transitionTextStyle(start, end, -0.1f).fontSize.value, 0f)
        assertEquals(20f, SettingsMorphText.transitionTextStyle(start, end, -0.1f).lineHeight.value, 0f)
    }

    // ---- ③ R1-3 降级判定：headerMorphActive ----

    @Test
    fun headerMorphIsActiveOnlyWithScopeAndAnimations() {
        assertTrue(headerMorphActive(hasSharedScope = true, animationsEnabled = true))
        assertFalse("R1-3：关动效必须走静态路径，不注册进度动画",
            headerMorphActive(hasSharedScope = true, animationsEnabled = false))
        assertFalse(headerMorphActive(hasSharedScope = false, animationsEnabled = true))
        assertFalse(headerMorphActive(hasSharedScope = false, animationsEnabled = false))
    }

    @Test
    fun headerCardShrinksAndFadesContainerToLightweightHeader() {
        assertEquals(1f, SettingsHeaderMorphMath.containerAlpha(0f), 1e-4f)
        val midAlpha = SettingsHeaderMorphMath.containerAlpha(0.5f)
        val endAlpha = SettingsHeaderMorphMath.containerAlpha(1f)
        assertTrue("变形中段容器透明度 $midAlpha 应单调收窄于起始 1f 与终点 $endAlpha 之间", midAlpha in endAlpha..1f)
        assertTrue("终点顶部标题胶囊底色必须保持可见（>= 0.70f），不可隐形", endAlpha >= 0.70f)
        assertEquals(endAlpha, SettingsHeaderMorphMath.containerAlpha(1.2f), 1e-4f)

        assertEquals(48f, SettingsHeaderMorphMath.visualHeightDp(0f), 1e-4f)
        assertEquals(40f, SettingsHeaderMorphMath.visualHeightDp(0.5f), 1e-4f)
        assertEquals(32f, SettingsHeaderMorphMath.visualHeightDp(1f), 1e-4f)
        assertEquals(12f, SettingsHeaderMorphMath.verticalPaddingDp(0f), 1e-4f)
        assertEquals(4f, SettingsHeaderMorphMath.verticalPaddingDp(1f), 1e-4f)
    }
}
