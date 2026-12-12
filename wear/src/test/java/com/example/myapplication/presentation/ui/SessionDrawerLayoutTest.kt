package com.example.myapplication.presentation.ui

import android.content.Context
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.example.myapplication.agent.AgentPreferences
import com.example.myapplication.agent.ChatSession
import com.example.myapplication.presentation.ui.chat.WingContainerTransformMath
import com.example.myapplication.presentation.ui.settings.LocalAnimationsEnabled
import com.example.myapplication.presentation.ui.settings.SettingsType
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
 * 抽屉「整页菜单」的版面验收（Robolectric 真排版）。
 *
 * 判据来自三条设计红线：
 * 1. 菜单从手表顶上开始，**没有**固定的标题带/遮罩：标题是列表里的第一项，会跟着列表滚走；
 * 2. 根页只剩四行（模型管理 / 会话管理 / Agent 快捷 / 系统设置），关闭交给底层常驻键；
 * 3. 关闭/返回用的那颗键就是底栏右翼：打开动画播完之后一直显示在底层原位，返回时看得见、点得到。
 *
 * 高度用 600dp 的用例只是为了让所有行都进组合树，便于点按与断言；几何判据一律用 192dp 真表版面。
 */
@RunWith(RobolectricTestRunner::class)
class SessionDrawerLayoutTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val sessions = listOf(
        ChatSession(id = "s1", title = "会话甲"),
        ChatSession(id = "s2", title = "会话乙"),
    )

    private val manySessions = (1..12).map { ChatSession(id = "s$it", title = "会话$it") }

    private var closed = false

    private fun preferences(): AgentPreferences =
        AgentPreferences(ApplicationProvider.getApplicationContext<Context>())

    private fun showDrawer(
        prefs: AgentPreferences? = null,
        sessions: List<ChatSession> = this.sessions,
        animationsEnabled: Boolean = false,
    ) {
        composeRule.setContent {
            WearMaterialTheme {
                CompositionLocalProvider(LocalAnimationsEnabled provides animationsEnabled) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        SessionDrawer(
                            isOpen = true,
                            sessions = sessions,
                            activeSessionId = sessions.firstOrNull()?.id.orEmpty(),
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

    /** 常驻键必须与底栏右翼同心、同大（34dp 可见圆），不是标题带里的键。 */
    private fun assertSitsOnTheRightWing(description: String) {
        val density = composeRule.density.density
        val bounds = composeRule.onNodeWithContentDescription(description).fetchSemanticsNode().boundsInRoot
        val wing = WingContainerTransformMath.rightWingStartRectDp(192.dp, 192.dp)
        assertEquals(
            "常驻键中心必须与底栏右翼同心（x）",
            wing.center.x,
            bounds.center.x / density,
            1f,
        )
        assertEquals(
            "常驻键中心必须与底栏右翼同心（y）",
            wing.center.y,
            bounds.center.y / density,
            1f,
        )
        assertEquals(
            "常驻键必须是翼的可见直径（不随容器变形缩放）",
            BottomBarVisualMetrics.WingVisualDiameter.value,
            bounds.width / density,
            1f,
        )
        assertEquals(
            "常驻键必须是正圆",
            BottomBarVisualMetrics.WingVisualDiameter.value,
            bounds.height / density,
            1f,
        )
    }

    @Test
    @Config(sdk = [35], qualifiers = "zh-rCN-w192dp-h192dp-mdpi")
    fun theMenuStartsAtTheTopOfTheWatchWithoutATitleBand() {
        showDrawer()
        val density = composeRule.density.density
        val title = titleSemantics("模型与会话管理").boundsInRoot
        val firstRow = composeRule.onNode(hasText("模型管理") and hasClickAction()).fetchSemanticsNode()
        assertTrue(
            "标题必须从手表顶上开始（设置页默认顶距 20dp），实际 ${title.top / density}dp",
            title.top / density <= 24f,
        )
        // 标题带时代首行在标题带下面（与标题文字隔 10dp 以上）；标题回到列表里之后只隔一个行距
        assertTrue(
            "标题必须是列表里的第一项：它与首行之间只隔行距，实际 ${(firstRow.boundsInRoot.top - title.bottom) / density}dp",
            (firstRow.boundsInRoot.top - title.bottom) / density <= 6f,
        )
    }

    @Test
    @Config(sdk = [35], qualifiers = "zh-rCN-w192dp-h192dp-mdpi")
    fun theTitleIsAListItemThatScrollsAwayInsteadOfAMask() {
        showDrawer(sessions = manySessions)
        composeRule.onNodeWithText("会话管理").performClick()
        composeRule.waitForIdle()
        composeRule.onAllNodes(hasScrollAction()).onFirst().performScrollToNode(hasText("会话12"))
        composeRule.waitForIdle()
        composeRule.onNodeWithText("会话管理").assertDoesNotExist()
    }

    @Test
    @Config(sdk = [35], qualifiers = "zh-rCN-w192dp-h192dp-mdpi")
    fun theWingKeyStaysOnTheBottomLayerThroughAndAfterTheOpenAnimation() {
        composeRule.mainClock.autoAdvance = false
        showDrawer(animationsEnabled = true)
        composeRule.mainClock.advanceTimeBy(16L)
        assertSitsOnTheRightWing("关闭")
        composeRule.mainClock.autoAdvance = true
        composeRule.waitForIdle()
        assertSitsOnTheRightWing("关闭")
        composeRule.onNodeWithContentDescription("关闭").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("关闭").performClick()
        composeRule.waitForIdle()
        assertTrue("底层常驻键必须真的关抽屉", closed)
    }

    @Test
    @Config(sdk = [35], qualifiers = "zh-rCN-w192dp-h192dp-mdpi")
    fun subPagesPutTheBackKeyOnTheWingAndItGoesBackOneLevel() {
        showDrawer()
        composeRule.onNodeWithText("会话管理").performClick()
        composeRule.waitForIdle()
        assertSitsOnTheRightWing("返回")
        composeRule.onNodeWithContentDescription("返回").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("模型管理").assertExists()
        composeRule.onNodeWithContentDescription("返回").assertDoesNotExist()
        assertSitsOnTheRightWing("关闭")
    }

    @Test
    @Config(sdk = [35], qualifiers = "zh-rCN-w192dp-h192dp-mdpi")
    fun theListEndsAboveTheWingKeyAt192dp() {
        showDrawer(sessions = manySessions)
        composeRule.onNodeWithText("会话管理").performClick()
        composeRule.waitForIdle()
        // 标题 / 立即压缩 / 新开对话 / 12 条会话 / 系统设置 / 键位留白
        composeRule.onAllNodes(hasScrollAction()).onFirst().performScrollToIndex(16)
        composeRule.waitForIdle()
        val density = composeRule.density.density
        val lastRow = composeRule.onNode(hasText("系统设置") and hasClickAction()).fetchSemanticsNode()
        val keyTopDp = WingContainerTransformMath.rightWingStartRectDp(192.dp, 192.dp).top
        assertTrue(
            "列表滚到底时最后一行（底边 ${lastRow.boundsInRoot.bottom / density}dp）不许压在常驻键（顶边 ${keyTopDp}dp）上",
            lastRow.boundsInRoot.bottom / density <= keyTopDp,
        )
    }

    @Test
    @Config(sdk = [35], qualifiers = "zh-rCN-w192dp-h600dp-mdpi")
    fun rootShowsExactlyTheFourEntriesAndNoCloseRow() {
        showDrawer(preferences())
        for (title in listOf("模型管理", "会话管理", "Agent 快捷", "系统设置")) {
            composeRule.onNodeWithText(title).assertExists()
        }
        composeRule.onNodeWithText("关闭").assertDoesNotExist()
    }

    @Test
    @Config(sdk = [35], qualifiers = "zh-rCN-w192dp-h600dp-mdpi")
    fun rootTitleIsTheSettingsGroupLabel() {
        showDrawer()
        val layout = textLayout("模型与会话管理")
        assertEquals(
            "根页标题必须就是设置页的分区标题（次级字号档），抽屉不再自带标题字号",
            SettingsType.forWidth(192f).secondarySp,
            layout.layoutInput.style.fontSize.value,
            0.001f,
        )
        assertEquals("标题必须单行", 1, layout.lineCount)
    }

    @Test
    @Config(sdk = [35], qualifiers = "zh-rCN-w240dp-h600dp-mdpi")
    fun subPageTitleIsTheSettingsPillThatGoesBack() {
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
        composeRule.onNode(hasText("会话管理") and hasClickAction()).performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("模型管理").assertExists()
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
    fun theRootPageStillLeadsToSystemSettings() {
        var openedSettings = false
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
                            onOpenSettings = { openedSettings = true },
                            onClose = {},
                        )
                    }
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("系统设置").performClick()
        composeRule.waitForIdle()
        assertTrue("根页的「系统设置」必须真的进设置", openedSettings)
    }
}
