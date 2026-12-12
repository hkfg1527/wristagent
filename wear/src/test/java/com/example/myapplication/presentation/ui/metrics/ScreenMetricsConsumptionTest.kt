package com.example.myapplication.presentation.ui.metrics

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.test.junit4.createComposeRule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * 「真源读到的窗口尺寸 == qualifiers 声明的屏幕」的版面验收（Robolectric 真排版）。
 *
 * 只做一件事：在 192 / 210 / 240 三种 qualifiers 下，把 rememberScreenMetrics() 的实测值
 * 与 ScreenMetricsTest 的纯函数期望值对上 —— 证明屏幕尺寸真的从窗口读进来了，
 * 而不是某处退回旧配置、或者根本没测到（组合期读到 0 会让整套派生值静默变成最窄档）。
 *
 * 屏幕尺寸只用 @Config(qualifiers) 声明，没有任何 mock（项目硬规则）。
 * 顺带把 LocalConfiguration.screenWidthDp 读一份做对照：两者必须一致，否则说明窗口值和配置值已经分叉。
 */
@RunWith(RobolectricTestRunner::class)
class ScreenMetricsConsumptionTest {

    @get:Rule
    val composeRule = createComposeRule()

    private var captured: ScreenMetrics? = null
    private var configurationWidthDp: Float = -1f

    private fun capture() {
        composeRule.setContent {
            configurationWidthDp = LocalConfiguration.current.screenWidthDp.toFloat()
            captured = rememberScreenMetrics()
            Box(modifier = Modifier.fillMaxSize())
        }
        composeRule.waitForIdle()
    }

    private fun metrics(): ScreenMetrics = requireNotNull(captured) { "组合期没有拿到 ScreenMetrics" }

    @Test
    @Config(sdk = [35], qualifiers = "zh-rCN-w192dp-h192dp-mdpi")
    fun at192TheWindowMatchesTheCompactTier() {
        capture()
        val metrics = metrics()
        assertEquals("屏宽必须来自窗口实测", 192f, metrics.widthDp, 0.5f)
        assertEquals(192f, metrics.heightDp, 0.5f)
        assertEquals("窗口值与配置值不许分叉", configurationWidthDp, metrics.widthDp, 0.5f)
        assertEquals(ScreenTier.Compact, metrics.tier)
        assertTrue(metrics.isCompact)
        assertEquals(13.5f, metrics.settingsTitleSp, 0f)
        assertEquals(13f, metrics.greetingFontSizeSp, 0f)
        assertEquals(84f, metrics.heroMaxHeightDp, 0f)
        assertEquals(153.6f, metrics.approvalTextWidthDp, 0f)
        assertEquals(46f, metrics.approvalContentBandHeightDp, 0f)
    }

    @Test
    @Config(sdk = [35], qualifiers = "zh-rCN-w210dp-h210dp-mdpi")
    fun at210TheTierIsStandardAndTheCompactFlagIsOff() {
        capture()
        val metrics = metrics()
        assertEquals(210f, metrics.widthDp, 0.5f)
        assertEquals(ScreenTier.Standard, metrics.tier)
        assertFalse(metrics.isCompact)
        assertEquals(14.25f, metrics.settingsTitleSp, 0f)
        assertEquals(168f, metrics.approvalTextWidthDp, 0f)
    }

    @Test
    @Config(sdk = [35], qualifiers = "zh-rCN-w240dp-h240dp-mdpi")
    fun at240TheTierIsWideAndTheDerivedNumbersFollow() {
        capture()
        val metrics = metrics()
        assertEquals(240f, metrics.widthDp, 0.5f)
        assertEquals(ScreenTier.Wide, metrics.tier)
        assertEquals(15.5f, metrics.settingsTitleSp, 0f)
        assertEquals(190f, metrics.approvalTextWidthDp, 0f)
        assertEquals(94f, metrics.approvalContentBandHeightDp, 0f)
        assertEquals(1, metrics.settingsTitleMaxLines)
    }
}
