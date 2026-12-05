package com.example.myapplication.presentation.ui.settings

import com.example.myapplication.presentation.ui.settings.stylekit.TerminalText
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 终端行网格与字符协议的可执行规格。
 *
 * 这条测试钉的正是交接文档 §9 的第 1、2 条已知问题：
 * 192dp 上首尾被切、可见行数跟着屏高变而旧实现写死。两者都是**算术**，所以能在这里钉死，
 * 不需要真机也能证明"不会再露半行"。
 */
class TerminalGridTest {

    // density 2.0：18dp = 36px，与两台真机一致
    private val linePx = 36f
    private val marginPx = 12f
    private val minContentPx = 216f

    @Test
    fun pixelWatch2At192DpFitsEightWholeRows() {
        // 384px 屏：192dp
        val lines = TerminalGrid.linesFor(384f, linePx, minContentPx, marginPx)
        assertEquals("192dp 屏必须放 8 整行", 8, lines)

        val width = TerminalGrid.contentWidthPx(384f, lines, linePx, marginPx)
        assertTrue("8 行时内容宽度必须达标（实际 $width px）", width >= minContentPx)

        // 再多一行就挤不下 —— 证明这条取舍真的在起作用，而不是永远返回上限
        val tighter = TerminalGrid.contentWidthPx(384f, lines + 1, linePx, marginPx)
        assertTrue("9 行时内容宽度必须低于门槛（实际 $tighter px），否则应放 9 行", tighter < minContentPx)
    }

    @Test
    fun ticWatchAt233DpFitsElevenWholeRows() {
        val lines = TerminalGrid.linesFor(466f, linePx, minContentPx, marginPx)
        assertEquals("233dp 屏必须放 11 整行", 11, lines)
        assertTrue(
            "11 行时内容宽度必须达标",
            TerminalGrid.contentWidthPx(466f, lines, linePx, marginPx) >= minContentPx,
        )
    }

    @Test
    fun viewportIsAlwaysAWholeNumberOfRows() {
        for (screen in listOf(384f, 466f)) {
            val lines = TerminalGrid.linesFor(screen, linePx, minContentPx, marginPx)
            val block = TerminalGrid.blockHeightPx(lines, linePx)
            // 逐像素不可能有余数：block 必须是 linePx 的整数倍 → 视口永远不会露半行
            assertEquals("视口高必须是整行倍数", 0f, block % linePx, 1e-4f)
            // 且必须装得进屏幕（否则会压到圆边）
            assertTrue("视口高 $block 不能超过屏高 $screen", block <= screen)
            // 网格块垂直居中：两侧余量对称，且不为负
            val slack = (screen - block) / 2f
            assertTrue("单侧余量必须非负（实际 $slack）", slack >= 0f)
        }
    }

    @Test
    fun degenerateScreensFallBackToTheMinimum() {
        assertEquals(TerminalGrid.MinLines, TerminalGrid.linesFor(0f, linePx, minContentPx, marginPx))
        assertEquals(TerminalGrid.MinLines, TerminalGrid.linesFor(384f, 0f, minContentPx, marginPx))
        // 屏太窄：内容宽度永远达不到门槛，也要给出最小行数而不是 0
        assertEquals(TerminalGrid.MinLines, TerminalGrid.linesFor(120f, linePx, minContentPx, marginPx))
    }

    @Test
    fun rotaryAccumulatesPixelsIntoWholeLines() {
        // 半行不够，不能跳
        val first = TerminalGrid.rotaryLines(0f, 18f, linePx)
        assertEquals(0, first.lines)
        assertEquals(18f, first.remainder, 1e-4f)

        // 再给半行：累计够一行，走一行，余数清零
        val second = TerminalGrid.rotaryLines(first.remainder, 18f, linePx)
        assertEquals(1, second.lines)
        assertEquals(0f, second.remainder, 1e-4f)

        // 一次给三行半：走三行，余半行
        val third = TerminalGrid.rotaryLines(0f, 126f, linePx)
        assertEquals(3, third.lines)
        assertEquals(18f, third.remainder, 1e-4f)
    }

    @Test
    fun rotaryScrollsBackwardsWithTheSameRemainderRule() {
        val up = TerminalGrid.rotaryLines(0f, -36f, linePx)
        assertEquals(-1, up.lines)
        assertEquals(0f, up.remainder, 1e-4f)

        // 向零取整：不够一行就一行都不走（否则反向会"回弹"一格）
        val partial = TerminalGrid.rotaryLines(0f, -20f, linePx)
        assertEquals(0, partial.lines)
        assertEquals(-20f, partial.remainder, 1e-4f)
    }

    @Test
    fun rotaryGuardRejectsZeroLineHeight() {
        val step = TerminalGrid.rotaryLines(5f, 100f, 0f)
        assertEquals(0, step.lines)
        assertEquals(0f, step.remainder, 1e-4f)
    }

    @Test
    fun toggleValuesAreTheSameWidthSoTheRightColumnStaysAligned() {
        assertEquals("[ ON  ]", TerminalText.toggleValue(true))
        assertEquals("[ OFF ]", TerminalText.toggleValue(false))
        assertEquals(
            "ON / OFF 必须等宽，否则右列会随开关状态左右跳",
            TerminalText.toggleValue(true).length,
            TerminalText.toggleValue(false).length,
        )
    }

    @Test
    fun valueBarFillsProportionallyAndClamps() {
        assertEquals("[■■■■□□□□]", TerminalText.valueBar(0.5f, 0f, 1f))
        assertEquals("[□□□□□□□□]", TerminalText.valueBar(0f, 0f, 1f))
        assertEquals("[■■■■■■■■]", TerminalText.valueBar(1f, 0f, 1f))
        assertEquals("[■■■■■■■■]", TerminalText.valueBar(9f, 0f, 1f))
        assertEquals("[□□□□□□□□]", TerminalText.valueBar(-9f, 0f, 1f))
    }

    @Test
    fun valueBarSurvivesAnInvertedRange() {
        // 配错的区间按 0% 处理，不抛异常
        assertEquals("[□□□□□□□□]", TerminalText.valueBar(0.5f, 1f, 0f))
    }

    @Test
    fun valueBarRendersAnExactEightCellWidth() {
        for (v in listOf(0f, 0.13f, 0.5f, 0.87f, 1f)) {
            assertEquals("格子数必须恒为 8（含两侧方括号共 10 字符）", 10, TerminalText.valueBar(v, 0f, 1f).length)
        }
    }

    @Test
    fun decorateNeverDoublePrefixes() {
        assertEquals("> 设备状态", TerminalText.decorate("设备状态"))
        assertEquals(">> 设备状态", TerminalText.decorate("设备状态", active = true))
        // 已经带前缀（或子项缩进）时不再叠加
        assertEquals("> 设备状态", TerminalText.decorate("> 设备状态"))
        assertEquals(">> 设备状态", TerminalText.decorate(">> 设备状态", active = true))
        assertEquals("  └ 力度", TerminalText.decorate("  └ 力度"))
    }

    @Test
    fun cursorBlinksOnAHalfPeriod() {
        assertEquals(TerminalText.CURSOR_BLOCK, TerminalText.cursor(0))
        assertEquals("前半周期亮", TerminalText.CURSOR_BLOCK, TerminalText.cursor(599))
        assertEquals("后半周期灭", " ", TerminalText.cursor(600))
        assertEquals(TerminalText.CURSOR_BLOCK, TerminalText.cursor(1200))
        // 负相位按 0 处理，不能闪成随机
        assertEquals(TerminalText.CURSOR_BLOCK, TerminalText.cursor(-5))
    }

    @Test
    fun statusLineClampsAnOutOfRangePage() {
        assertEquals("2/4 · 25L · 连接", TerminalText.statusLine(2, 4, 25, "连接"))
        // 页码越界（滚动过程中会短暂出现）不许打印 0/4 或 9/4
        assertEquals("1/4 · 25L · 连接", TerminalText.statusLine(0, 4, 25, "连接"))
        assertEquals("4/4 · 25L · 连接", TerminalText.statusLine(9, 4, 25, "连接"))
        assertEquals("1/1 · 0L · 连接", TerminalText.statusLine(1, 0, 0, "连接"))
    }

    @Test
    fun ruleStaysShortEnoughForTheRoundScreen() {
        val rule = TerminalText.rule()
        assertEquals(TerminalText.RULE_CELLS, rule.length)
        assertTrue("规则线只用一种字符", rule.all { it == '─' })
        // 12sp 等宽约 7.2dp/字 → 26 字 ≈ 187dp，装进 192dp 屏且不碰圆边
        assertTrue("规则线必须够短", TerminalText.RULE_CELLS <= 26)
    }
}
