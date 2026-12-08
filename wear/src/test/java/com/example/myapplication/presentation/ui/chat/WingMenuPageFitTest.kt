package com.example.myapplication.presentation.ui.chat

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.myapplication.agent.ChatSession
import com.example.myapplication.presentation.ui.ModelLabels
import com.example.myapplication.presentation.ui.SessionDrawer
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

/**
 * 右翼两级菜单在 **192dp 真表**上的"不滚动也能看全"验收（T4 真机缺陷回归）。
 *
 * 真机（Pixel Watch 2 / 384px / 192dp）两处裁切：
 * 1. 根页第二颗大条目「会话管理」被圆屏切掉；
 * 2. 会话子页「立即压缩」按钮落在屏底弧外。
 *
 * 关键：这里必须把**窗口配置**也设成 192dp（`w192dp-h192dp-mdpi`），否则
 * `LocalConfiguration.screenWidthDp` 仍是手机的 411dp，紧凑档根本不触发 —— 那测的就不是真机。
 *
 * 判据：条目的**未被裁切的布局边界**（`boundsInRoot`）必须落在版面内、并留 8dp 底边安全距；
 * 一旦内容溢出或需要滚动，底边就会越过这条线。
 */
@RunWith(RobolectricTestRunner::class)
class WingMenuPageFitTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val sessions = listOf(
        ChatSession(id = "s1", title = "会话甲"),
        ChatSession(id = "s2", title = "会话乙"),
    )

    private var capturedHeightDp: Float = 0f

    private fun showDrawer() {
        composeRule.setContent {
            capturedHeightDp = LocalConfiguration.current.screenHeightDp.toFloat()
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
                            onClose = {},
                        )
                    }
                }
            }
        }
        composeRule.waitForIdle()
    }

    private fun screenHeightDp(): Float = capturedHeightDp

    private fun assertSitsAboveBottomArc(
        rule: ComposeContentTestRule,
        label: String,
        pageHeight: Float,
        mustBeClickable: Boolean = false,
    ) {
        // 模型名同时出现在 hero 与切换按钮上：只认可点的那颗
        val interaction = if (mustBeClickable) {
            rule.onNode(hasText(label) and hasClickAction())
        } else {
            rule.onNodeWithText(label)
        }
        val node = interaction.fetchSemanticsNode()
        val inRoot = node.boundsInRoot
        val safeBottom = pageHeight - 8f
        assertTrue(
            "$label 的布局底边必须落在 ${pageHeight}dp 版面内" +
                "（boundsInRoot.bottom=${inRoot.bottom / rule.density.density} > ${safeBottom}dp）—— 越过即真机被切",
            inRoot.bottom / rule.density.density <= safeBottom + 0.5f
        )
        assertTrue(
            "$label 必须真的画得出来（boundsInWindow 被父级裁剪后仍非空）",
            node.boundsInWindow.height > 0f
        )
    }

    @Test
    @Config(sdk = [35], qualifiers = "zh-rCN-w192dp-h192dp-mdpi")
    fun rootPageKeepsBothBigEntriesOnScreenAt192dp() {
        showDrawer()
        assertEquals("配置必须真的是 192dp 手表版面", 192f, screenHeightDp(), 1f)
        // 根级第二颗（会话管理）正是真机上被切掉的那颗
        assertSitsAboveBottomArc(composeRule, "会话管理", 192f)
        assertSitsAboveBottomArc(composeRule, "模型管理", 192f)
    }

    @Test
    @Config(sdk = [35], qualifiers = "zh-rCN-w192dp-h192dp-mdpi")
    fun sessionSubPageKeepsCompactButtonOnScreenAt192dp() {
        showDrawer()
        composeRule.onNodeWithText("会话管理").performClick()
        composeRule.waitForIdle()
        // hero + 主按钮必须一屏内看完，真机缺陷就是这颗按钮掉到弧外
        assertSitsAboveBottomArc(composeRule, "立即压缩", 192f)
    }

    @Test
    @Config(sdk = [35], qualifiers = "zh-rCN-w192dp-h192dp-mdpi")
    fun modelSubPageKeepsSwitchTriggerOnScreenAt192dp() {
        showDrawer()
        composeRule.onNodeWithText("模型管理").performClick()
        composeRule.waitForIdle()
        val label = ModelLabels.label("deepseek-chat")
        assertSitsAboveBottomArc(composeRule, label, 192f, mustBeClickable = true)
    }

    @Test
    @Config(sdk = [35], qualifiers = "zh-rCN-w192dp-h192dp-mdpi")
    fun subPageTitleIsNotEllipsizedAt192dp() {
        showDrawer()
        composeRule.onNodeWithText("会话管理").performClick()
        composeRule.waitForIdle()

        // 语义文本即便被省略也是全串，所以必须读 TextLayoutResult 看真实排版
        val results = mutableListOf<TextLayoutResult>()
        composeRule.onNodeWithText("会话管理").fetchSemanticsNode()
            .config[SemanticsActions.GetTextLayoutResult]
            .action
            ?.invoke(results)
        assertTrue("标题必须提供 TextLayoutResult 语义（否则椭断检测是瞎的）", results.isNotEmpty())
        val layout = results.first()
        assertFalse(
            "子页标题不许再被省略成「会话…」（hasVisualOverflow=true，lineCount=${layout.lineCount}）",
            layout.hasVisualOverflow
        )
        assertTrue("标题必须单行放得下", layout.lineCount == 1)
    }

    @Test
    @Config(sdk = [35], qualifiers = "zh-rCN-w240dp-h240dp-mdpi")
    fun wideScreenStillShowsTheSameTwoLevelMenuAt240dp() {
        // 240dp 是模拟器/测试基准档：紧凑档不得反向污染宽屏
        showDrawer()
        composeRule.onNodeWithText("模型管理").assertIsDisplayed()
        composeRule.onNodeWithText("会话管理").assertIsDisplayed()
        composeRule.onNode(hasText("会话管理") and hasClickAction()).performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("立即压缩").assertIsDisplayed()
    }
}
