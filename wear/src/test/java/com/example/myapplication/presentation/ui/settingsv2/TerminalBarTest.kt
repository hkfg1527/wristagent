package com.example.myapplication.presentation.ui.settingsv2

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.wear.compose.material3.MaterialTheme
import com.example.myapplication.presentation.ui.settingsv2.style.TerminalBarCells
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * TERMINAL 的字符进度条必须**跟得上步进滑杆**。
 *
 * 真机背景（0.0.0.280 实测）：温度是 0..1.5 的 **14 档**步进滑杆（0.1 一档），而进度条只有 5 格，
 * 每格 0.3 —— 于是按 + 从 0.7 到 0.8（数字变了）格子数**一格不动**，视觉上"没反应"。
 * 现在改成 [TerminalBarCells]=10 格 + 四舍五入：0.7→5 格、0.8→5 格、0.9→6 格、1.0→7 格，
 * 每按一次基本都能看到格子变化；15 格虽然能 1:1（0.1/格），但 `[■■■■■■■□□□□□□□□] 0.7`
 * 是 17 字符 ≈245px，会把标题列挤没 —— 所以停在 10 格。
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w220dp-h1000dp")
class TerminalBarTest {

    @get:Rule
    val compose = createComposeRule()

    private fun render(value: Float, text: String) {
        compose.setContent {
            MaterialTheme {
                SettingsV2Screen(
                    style = SettingsV2Style.TERMINAL,
                    sections = listOf(
                        SettingsV2Section(
                            title = "区",
                            rows = listOf(
                                SettingsV2Row(
                                    key = "temperature",
                                    title = "温度",
                                    trailing = RowTrailing.Slider(value, 0f..1.5f, steps = 14) {},
                                    sliderText = text,
                                ),
                            ),
                        ),
                    ),
                )
            }
        }
        compose.waitForIdle()
    }

    private fun expectBar(expected: String) {
        assertTrue(
            "进度条必须是 `$expected`，实际渲染里没有这一串",
            compose.onAllNodesWithText(expected, substring = true).fetchSemanticsNodes().isNotEmpty(),
        )
    }

    @Test
    fun barHasTenCells() {
        // 格子数是公开常量：5 格那版跟不上 0.1 一档的滑杆，这里钉住 10
        assertEquals("进度条格子数必须是 10（见类注释的取舍）", 10, TerminalBarCells)
    }

    @Test
    fun midValueFillsHalfTheBar() {
        // 0.75 / 1.5 = 0.5 -> 5 格（四舍五入，不是截断）
        render(0.75f, "0.8")
        expectBar("[■■■■■□□□□□] 0.8")
    }

    @Test
    fun eachStepMovesTheBarOnMostPresses() {
        // 0.9 / 1.5 = 0.6 -> 6 格：与上一档 5 格相比确实动了
        render(0.9f, "0.9")
        expectBar("[■■■■■■□□□□] 0.9")
    }

    @Test
    fun topOfRangeIsFullAndBottomIsEmpty() {
        render(1.5f, "1.5")
        expectBar("[■■■■■■■■■■] 1.5")
    }
}
