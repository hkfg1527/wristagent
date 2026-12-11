package com.example.myapplication.presentation.ui

import android.content.Context
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.text.TextLayoutResult
import androidx.test.core.app.ApplicationProvider
import com.example.myapplication.agent.AgentPreferences
import com.example.myapplication.agent.ChatSession
import com.example.myapplication.presentation.ui.settings.LocalAnimationsEnabled
import com.example.myapplication.presentation.ui.theme.WearMaterialTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.math.abs

/**
 * 抽屉标题居中 / 根页瘦身 / 关闭通路的版面验收（Robolectric 真排版）。
 *
 * 判据来自两条设计红线：
 * 1. 根页标题「模型与会话管理」必须在**整屏宽度**内居中（不是被关闭键挤过之后剩余宽度里居中），
 *    且 7 个汉字在 192dp 真表上必须整条显示、不许省略；
 * 2. 原来堆在根页的 7 行 Agent 快捷必须整体搬进二级页，根页只留 5 行。
 *
 * 高度用 600dp：横向档位只看屏宽，纵向放大只是让所有行都进组合树，便于点按与断言。
 */
@RunWith(RobolectricTestRunner::class)
class SessionDrawerLayoutTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val sessions = listOf(
        ChatSession(id = "s1", title = "会话甲"),
        ChatSession(id = "s2", title = "会话乙"),
    )

    private var closed = false

    private fun preferences(): AgentPreferences =
        AgentPreferences(ApplicationProvider.getApplicationContext<Context>())

    private fun showDrawer(prefs: AgentPreferences? = null) {
        composeRule.setContent {
            WearMaterialTheme {
                CompositionLocalProvider(LocalAnimationsEnabled provides false) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        SessionDrawer(
                            isOpen = true,
                            sessions = sessions,
                            activeSessionId = "s1",
                            currentModelName = "deepseek-chat",
                            availableModels = listOf("deepseek-chat", "gpt-4o"),
                            onSelectSession = {},
                            onCreateSession = {},
                            onDeleteSession = {},
                            onCompactNow = {},
                            onClose = { closed = true },
                            preferences = prefs,
                        )
                    }
                }
            }
        }
        composeRule.waitForIdle()
    }

    private fun titleSemantics(text: String) =
        composeRule.onNodeWithText(text, useUnmergedTree = true).fetchSemanticsNode()

    private fun textLayout(text: String): TextLayoutResult {
        val results = mutableListOf<TextLayoutResult>()
        titleSemantics(text).config[SemanticsActions.GetTextLayoutResult].action?.invoke(results)
        assertTrue("标题必须提供 TextLayoutResult 语义，否则省略判定是瞎的", results.isNotEmpty())
        return results.first()
    }

    @Test
    @Config(sdk = [35], qualifiers = "zh-rCN-w192dp-h600dp-mdpi")
    fun rootTitleIsCenteredOnTheWholeScreenAt192dp() {
        showDrawer()
        val node = titleSemantics("模型与会话管理")
        val density = composeRule.density.density
        val leftGap = node.boundsInRoot.left / density
        val rightGap = 192f - node.boundsInRoot.right / density
        assertTrue(
            "标题左右留白必须对称（左 ${leftGap}dp / 右 ${rightGap}dp），差超过 2dp 就不是屏心居中",
            abs(leftGap - rightGap) <= 2f,
        )
    }

    @Test
    @Config(sdk = [35], qualifiers = "zh-rCN-w192dp-h600dp-mdpi")
    fun rootTitleIsCompleteAndInsideTheAvailableBandAt192dp() {
        showDrawer()
        val layout = textLayout("模型与会话管理")
        assertFalse("192dp 上标题不许被省略成「模型与会…」", layout.hasVisualOverflow)
        assertEquals("标题必须单行", 1, layout.lineCount)
        val density = composeRule.density.density
        val glyphWidthDp = (layout.getLineRight(0) - layout.getLineLeft(0)) / density
        val band = SessionDrawerHeader.titleAvailableWidthDp(192f)
        assertTrue("标题文字宽度 ${glyphWidthDp}dp 超过可用宽度 ${band}dp", glyphWidthDp <= band + 0.5f)
        assertTrue("标题必须真的排出了字（宽度 > 0）", glyphWidthDp > 0f)
        assertEquals("标题字号必须来自设置页档位", SessionDrawerHeader.titleFontSizeSp(192f), layout.layoutInput.style.fontSize.value, 0.001f)
    }

    @Test
    @Config(sdk = [35], qualifiers = "zh-rCN-w240dp-h600dp-mdpi")
    fun subPageTitleIsCenteredToo() {
        showDrawer()
        composeRule.onNodeWithText("会话管理").performClick()
        composeRule.waitForIdle()
        val node = titleSemantics("会话管理")
        val density = composeRule.density.density
        val leftGap = node.boundsInRoot.left / density
        val rightGap = 240f - node.boundsInRoot.right / density
        assertTrue(
            "子页标题必须同样居中（左 ${leftGap}dp / 右 ${rightGap}dp）",
            abs(leftGap - rightGap) <= 2f,
        )
        assertFalse("子页标题不许省略", textLayout("会话管理").hasVisualOverflow)
    }

    @Test
    @Config(sdk = [35], qualifiers = "zh-rCN-w192dp-h600dp-mdpi")
    fun agentQuickRowsLiveOnTheirOwnPage() {
        showDrawer(preferences())
        // 根页不许再出现快捷项
        composeRule.onNodeWithText("执行权限").assertDoesNotExist()
        composeRule.onNodeWithText("工具审批").assertDoesNotExist()
        composeRule.onNodeWithText("子代理协同").assertDoesNotExist()

        composeRule.onNodeWithText("Agent 快捷").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithText("执行权限").assertIsDisplayed()
        composeRule.onNodeWithText("工具审批").assertIsDisplayed()
        composeRule.onNodeWithText("子代理协同").assertIsDisplayed()
        // 与设置页同义的词只留一个：推理努力（不再有「推理深度」）
        composeRule.onNodeWithText("推理努力").assertExists()
        composeRule.onNodeWithText("推理深度").assertDoesNotExist()
    }

    @Test
    @Config(sdk = [35], qualifiers = "zh-rCN-w192dp-h600dp-mdpi")
    fun rootShowsTheFiveUnifiedEntriesAndTheCloseRowCloses() {
        showDrawer(preferences())
        for (title in listOf("模型管理", "会话管理", "Agent 快捷", "系统设置", "关闭")) {
            composeRule.onNodeWithText(title).assertExists()
        }
        composeRule.onNodeWithText("关闭").performClick()
        composeRule.waitForIdle()
        assertTrue("根页「关闭」条目必须真的关抽屉", closed)
    }

    @Test
    @Config(sdk = [35], qualifiers = "zh-rCN-w192dp-h600dp-mdpi")
    fun crossKeyStillClosesTheDrawer() {
        showDrawer()
        composeRule.onNodeWithContentDescription("关闭").performClick()
        composeRule.waitForIdle()
        assertTrue("右上角 × 必须保留为关闭通路", closed)
    }
}
