package com.example.myapplication.presentation.ui.theme

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * 「按钮统一吃官方默认色」这条整改的前提：官方默认 = 运行时强调色。
 *
 * 1.7.1 的 Button / FilledTonalButton / OutlinedButton 默认容器分别是 primary / surfaceContainer / 透明，
 * 所以调用点全部改回官方默认之后，**主操作是不是跟着设置里的强调色走，全看 primary 本身**。
 * [monetSchemeOf] 是这层投影：primary 必须等于强调色本身（恒等，不是再取一次调色板）。
 *
 * 这条断言原来寄生在文本输入卡那套手搓配色里，整改把那一套删干净后就没人在钉它了；
 * 现在钉在投影层，不依赖任何控件的具体实现。
 */
class AccentBecomesPrimaryTest {

    private val accents = listOf(
        Color(0xFFD0BCFF), // MonetAccent 回退紫
        Color(0xFF4FC3F7), // Wear.Palette.Accent 默认蓝
        Color(0xFFFF6B9E),
        Color(0xFF4ADE80),
        Color(0xFFFF8A65),
    )

    @Test
    fun everyAccentBecomesThePrimaryItself() {
        accents.forEach { accent ->
            assertEquals(
                "primary 必须是强调色本身，否则「官方按钮默认色」不再跟着设置里的强调色走",
                accent,
                monetSchemeOf(WearMaterialColorScheme, accent).primary,
            )
        }
    }

    @Test
    fun differentAccentsProduceDifferentPrimaries() {
        val primaries = accents.map { monetSchemeOf(WearMaterialColorScheme, it).primary }

        assertEquals(
            "五档强调色必须得到五个不同的 primary（写死一个值会在这里露馅）",
            accents.size,
            primaries.distinct().size,
        )
    }
}
