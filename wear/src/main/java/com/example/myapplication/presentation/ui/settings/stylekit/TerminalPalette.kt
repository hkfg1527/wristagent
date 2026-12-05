package com.example.myapplication.presentation.ui.settings.stylekit

import androidx.compose.ui.graphics.Color
import com.example.myapplication.appearance.SettingsStyle

/**
 * 终端档的配色与"是不是终端档"的唯一判定。
 *
 * 设计依据 `docs/UI-REBUILD-PLAN.md` §3.6：终端只用一色（绿），底色压到近黑，
 * 不叠主题强调色。渲染侧只读这里，避免绿色散落在多个文件里各写一遍。
 *
 * 四枚色值都对齐 0.0.0.288 之前的 V2 终端实测口径（`SettingsV2Style.TERMINAL.identity`），
 * 不是重新挑的颜色：底色 `#0B0F0C`、前景 `#3BFF9A`、副标题 `#1E7A4E` 当时已经上过真机。
 */
object TerminalPalette {

    /** 前景（标签 / 数值 / 前缀）：终端绿。 */
    val Foreground = Color(0xFF3BFF9A)

    /** 底色：比全局背景更冷更暗，保证绿色高对比但整体低亮度。 */
    val Background = Color(0xFF0B0F0C)

    /** 次要前景：副标题、规则线、滚动条。V2 实测值，比前景暗一档但仍是绿色系。 */
    val ForegroundDim = Color(0xFF1E7A4E)

    /** 选中行的反白：绿底黑字（终端里"当前行"就长这样）。 */
    val Selected = Foreground
    val OnSelected = Background

    /** 只有终端档吃这套配色。 */
    fun isTerminal(style: SettingsStyle): Boolean = style == SettingsStyle.TERMINAL
}
