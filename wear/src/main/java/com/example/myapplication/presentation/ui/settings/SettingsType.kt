package com.example.myapplication.presentation.ui.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * 设置页三层的响应式字号档位。
 *
 * 手表只有 192dp（Pixel Watch 2，384px@2x）与 240dp 两种真实圆屏：同一套 `bodyLarge` 在 192dp
 * 上会把「记忆与提示词」「图片识别（识图）」压成 `记忆与提…`，在 240dp 上又偏小。这里用
 * 「可用宽度 → 字号/行高/是否两列」的纯映射取代所有硬编码字号，行组件只做消费者。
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
        const val MinWidthDp = 192f

        /** 最宽真实圆屏（240dp）。超出的宽度一律按这一档处理。 */
        const val MaxWidthDp = 240f

        /** 最窄档（Pixel Watch 2：192dp 圆屏）。 */
        val Narrow = SettingsType(
            titleSp = 13.5f,
            titleLineHeightSp = 17f,
            secondarySp = 11.5f,
            secondaryLineHeightSp = 15f,
            rowMinHeightDp = 52f,
            titleMaxLines = 2,
            stackedValue = true,
        )

        /** 最宽档（240dp 圆屏）。 */
        val Wide = SettingsType(
            titleSp = 15.5f,
            titleLineHeightSp = 20f,
            secondarySp = 12.5f,
            secondaryLineHeightSp = 16f,
            rowMinHeightDp = 56f,
            titleMaxLines = 1,
            stackedValue = false,
        )

        /** 按可用宽度取档位（纯函数：宽度夹取到已知档位区间，NaN 退回最窄档）。 */
        fun forWidth(widthDp: Float): SettingsType {
            val width = if (widthDp.isFinite()) {
                widthDp.coerceIn(MinWidthDp, MaxWidthDp)
            } else {
                MinWidthDp
            }
            if (width <= MinWidthDp) return Narrow
            if (width >= MaxWidthDp) return Wide
            val t = (width - MinWidthDp) / (MaxWidthDp - MinWidthDp)
            val twoLineUntil = MaxWidthDp - (MaxWidthDp - MinWidthDp) * 0.5f
            return SettingsType(
                titleSp = lerp(Narrow.titleSp, Wide.titleSp, t),
                titleLineHeightSp = lerp(Narrow.titleLineHeightSp, Wide.titleLineHeightSp, t),
                secondarySp = lerp(Narrow.secondarySp, Wide.secondarySp, t),
                secondaryLineHeightSp = lerp(Narrow.secondaryLineHeightSp, Wide.secondaryLineHeightSp, t),
                rowMinHeightDp = lerp(Narrow.rowMinHeightDp, Wide.rowMinHeightDp, t),
                // 半程以内（< 216dp）允许两行；再宽一行就放得下，不必折行
                titleMaxLines = if (width < twoLineUntil) Narrow.titleMaxLines else Wide.titleMaxLines,
                stackedValue = if (width < twoLineUntil) Narrow.stackedValue else Wide.stackedValue,
            )
        }

        private fun lerp(from: Float, to: Float, t: Float): Float = from + (to - from) * t
    }
}

/**
 * 取当前屏幕的字号档位。
 *
 * 读 `LocalConfiguration.screenWidthDp`（只在配置变化时变），并在宽度上做 `remember`：
 * 滚动期间不会重新求值，更不会重组。行组件把它当常量用即可。
 */
@Composable
internal fun rememberSettingsType(): SettingsType {
    val configuration = LocalConfiguration.current
    return remember(configuration.screenWidthDp) {
        SettingsType.forWidth(configuration.screenWidthDp.toFloat())
    }
}
