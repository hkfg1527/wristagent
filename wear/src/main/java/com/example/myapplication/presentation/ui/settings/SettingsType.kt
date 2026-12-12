package com.example.myapplication.presentation.ui.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.myapplication.presentation.ui.metrics.ScreenMetrics
import com.example.myapplication.presentation.ui.metrics.rememberScreenMetrics

/**
 * 设置页三层的响应式字号档位。
 *
 * 手表只有 192dp（Pixel Watch 2，384px@2x）与 240dp 两种真实圆屏：同一套 bodyLarge 在 192dp
 * 上会把「记忆与提示词」「图片识别（识图）」压成 记忆与提…，在 240dp 上又偏小。这里用
 * 「可用宽度 → 字号/行高/是否两列」的纯映射取代所有硬编码字号，行组件只做消费者。
 *
 * 数值口径（锚点、插值、216dp 两行分界）全部来自 [ScreenMetrics]；
 * 本类是"行组件看得懂的样子"，不再自己存一份数字。
 */
internal data class SettingsType(
    val titleSp: Float,
    val titleLineHeightSp: Float,
    val secondarySp: Float,
    val secondaryLineHeightSp: Float,
    val rowMinHeightDp: Float,
    val titleMaxLines: Int,
    val stackedValue: Boolean,
) {
    val title: TextUnit get() = titleSp.sp
    val titleLineHeight: TextUnit get() = titleLineHeightSp.sp
    val secondary: TextUnit get() = secondarySp.sp
    val secondaryLineHeight: TextUnit get() = secondaryLineHeightSp.sp
    val rowMinHeight get() = rowMinHeightDp.dp

    companion object {
        /** 最窄真实圆屏（Pixel Watch 2：384px @2x = 192dp）。 */
        const val MinWidthDp = ScreenMetrics.CompactDiameterDp

        /** 最宽真实圆屏（240dp）。超出的宽度一律按这一档处理。 */
        const val MaxWidthDp = ScreenMetrics.WideDiameterDp

        /** 最窄档（Pixel Watch 2：192dp 圆屏）。 */
        val Narrow: SettingsType = of(ScreenMetrics.ofWidth(MinWidthDp))

        /** 最宽档（240dp 圆屏）。 */
        val Wide: SettingsType = of(ScreenMetrics.ofWidth(MaxWidthDp))

        /** 按可用宽度取档位（纯函数：宽度夹取到已知档位区间，NaN 退回最窄档）。 */
        fun forWidth(widthDp: Float): SettingsType = of(ScreenMetrics.ofWidth(widthDp))

        /** [ScreenMetrics] → 行组件消费的字段。 */
        fun of(metrics: ScreenMetrics): SettingsType = SettingsType(
            titleSp = metrics.settingsTitleSp,
            titleLineHeightSp = metrics.settingsTitleLineHeightSp,
            secondarySp = metrics.settingsSecondarySp,
            secondaryLineHeightSp = metrics.settingsSecondaryLineHeightSp,
            rowMinHeightDp = metrics.settingsRowMinHeightDp,
            titleMaxLines = metrics.settingsTitleMaxLines,
            stackedValue = metrics.settingsStackedValue,
        )
    }
}

/**
 * 取当前屏幕的字号档位。
 *
 * 屏幕尺寸从 [rememberScreenMetrics] 取（唯一真源），并在宽度上做 remember：
 * 滚动期间不会重新求值，更不会重组。行组件把它当常量用即可。
 */
@Composable
internal fun rememberSettingsType(): SettingsType {
    val metrics = rememberScreenMetrics()
    return remember(metrics) { SettingsType.of(metrics) }
}
