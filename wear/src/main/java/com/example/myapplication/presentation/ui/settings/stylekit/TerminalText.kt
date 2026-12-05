package com.example.myapplication.presentation.ui.settings.stylekit

import kotlin.math.roundToInt

/**
 * 终端档的**文本形态真源**：前缀、取值、字符条、光标。
 *
 * 放在 stylekit 而不是渲染文件里，是为了让"前缀怎么加、加几层"能被单测钉住 ——
 * 终端最容易出的事故是前缀重复拼（`> > 标题`）或把用户自己输入的 `>` 也当成前缀。
 *
 * 0.0.0.288 之前这份真源与 `TerminalStyle.kt` 里的内联版本**口径不一致**
 * （字符条 8 格 vs 10 格；`[ ON  ]` 两空格 vs `[ ON ]` 一空格），重写后统一到这里一份，
 * 采用 V2 实际渲染的口径（对齐的 `[ ON  ]` / `[ OFF ]`、8 格字符条在 192dp 上不换行）。
 */
object TerminalText {

    /** 普通行前缀（可点的行）。 */
    const val ROW_PREFIX = "> "

    /** 选中 / 焦点行前缀：双尖括号表示"这条在焦点上"。 */
    const val ACTIVE_PREFIX = ">> "

    /** 只读行 / 副标题的缩进：不画前缀，避免整页全是 `>` 抢注意力。 */
    const val READONLY_INDENT = "  "

    /** 子项缩进（挂在副标题下）。 */
    const val CHILD_PREFIX = "  └ "

    /** 分区头前缀。 */
    const val SECTION_PREFIX = "# "

    /** 规则线字符。 */
    const val RULE_CHAR = "─"

    /** 规则线长度：30 个 `─` 在 192dp 上不会碰到圆边（12sp 等宽 ≈ 7.2dp/字 → 216dp 太长）。 */
    const val RULE_CELLS = 26

    /** 分区头尾部的短横线长度：标题占掉大半行，留 6 格正好收尾。 */
    const val HEADER_RULE_CELLS = 6

    /** 数值条格子数。 */
    const val BAR_CELLS = 8

    /** 光标方块。 */
    const val CURSOR_BLOCK = "█"

    /** 光标周期（毫秒）：亮一半、灭一半。 */
    const val CURSOR_PERIOD_MS = 600L

    /** 开关取值：`[ ON  ]` / `[ OFF ]`，两者等宽（4 字符），右列才对得齐。 */
    fun toggleValue(on: Boolean): String = if (on) "[ ON  ]" else "[ OFF ]"

    /** 规则线。 */
    fun rule(cells: Int = RULE_CELLS): String = RULE_CHAR.repeat(cells.coerceIn(1, 40))

    /** 分区头：`# 标题 ─────`，标题与短横线同一行，不额外占一行。 */
    fun sectionHeader(title: String, ruleCells: Int = HEADER_RULE_CELLS): String =
        SECTION_PREFIX + title + " " + rule(ruleCells)

    /**
     * 给一行标题加前缀；已经是前缀形态就不再叠加。
     *
     * 终端在"整页"与"子页弹层"里共用同一套行渲染，一处拼错就会变成 `> > 标题`。
     */
    fun decorate(title: String, active: Boolean = false): String {
        if (title.startsWith(ROW_PREFIX) || title.startsWith(ACTIVE_PREFIX) || title.startsWith(CHILD_PREFIX)) {
            return title
        }
        return (if (active) ACTIVE_PREFIX else ROW_PREFIX) + title
    }

    /**
     * 数值条：`[■■■■□□□□]`。
     *
     * 区间非法（上界 <= 下界）时按 0% 处理，不抛异常 —— 设置项里确实出现过 range 配错。
     */
    fun valueBar(value: Float, rangeStart: Float, rangeEnd: Float, cells: Int = BAR_CELLS): String {
        val safeCells = cells.coerceIn(1, 24)
        val span = rangeEnd - rangeStart
        val ratio = if (span <= 0f) 0f else ((value - rangeStart) / span).coerceIn(0f, 1f)
        val filled = (ratio * safeCells).roundToInt().coerceIn(0, safeCells)
        return "[" + "■".repeat(filled) + "□".repeat(safeCells - filled) + "]"
    }

    /** 光标在某一时刻的形态：前半周期亮、后半周期灭。纯函数，时序能被单测钉住。 */
    fun cursor(phaseMs: Long, periodMs: Long = CURSOR_PERIOD_MS): String {
        val period = if (periodMs <= 0L) CURSOR_PERIOD_MS else periodMs
        val phase = if (phaseMs < 0L) 0L else phaseMs
        return if ((phase / period) % 2L == 0L) CURSOR_BLOCK else " "
    }

    /** 底部状态行：`页码/总页 · 行数 · 分区名`。 */
    fun statusLine(page: Int, pages: Int, lines: Int, section: String): String {
        val safePages = pages.coerceAtLeast(1)
        val safePage = page.coerceIn(1, safePages)
        return "$safePage/$safePages · ${lines}L · $section"
    }

    /**
     * 顶栏前缀：`wristagent v`。
     *
     * 版本段由页面单独画（见 `TerminalSettingsScreen` 的顶栏注释），所以这里只留前缀常量，
     * 不再拼接整串 —— 产品名不翻译，也不必为一行字引一条格式化资源。
     */
    const val BANNER_PREFIX = "wristagent v"
}
