package com.example.myapplication.presentation.ui.settings

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 响应式字号档位（[SettingsType]）的可执行规格。
 *
 * 192dp（Pixel Watch 2，384px@2x）上「记忆与提示词」「图片识别（识图）」这类条目会被压成
 * `记忆与提…` —— 根因不是文案太长，是字号与两列布局在窄屏上不合理。这里把「窄屏降字号 +
 * 允许换行」的判据钉成纯函数，行/分区头只是消费者：
 *
 * 1. 192dp：标题 13–14sp、次要文字 11–12sp，标题允许 2 行（换行，不靠 ellipsis 掩盖）。
 * 2. 240dp 圆屏：整档放大，且宽度增大时字号单调不减。
 * 3. 行高下限在任何档位都不低于 Wear 的 52dp 触控规格（[SettingsLayout.RowMinHeight]）。
 * 4. 退化输入（0 / NaN / 超宽）夹取，不产生 NaN 或负字号。
 */
class SettingsTypeScaleTest {

    private fun typeAt(widthDp: Float) = SettingsType.forWidth(widthDp)

    // ---- 192dp 窄屏 ----

    @Test
    fun narrowScreenUsesThirteenToFourteenSpTitleAndElevenToTwelveSpSecondary() {
        val type = typeAt(192f)
        assertTrue("192dp 标题必须在 13–14sp，实得 ${type.titleSp}sp", type.titleSp in 13f..14f)
        assertTrue("192dp 次要文字必须在 11–12sp，实得 ${type.secondarySp}sp", type.secondarySp in 11f..12f)
        assertTrue("次要文字必须小于标题，实得 ${type.secondarySp} / ${type.titleSp}", type.secondarySp < type.titleSp)
        assertTrue("行高必须大于字号，实得 ${type.titleLineHeightSp} / ${type.titleSp}", type.titleLineHeightSp > type.titleSp)
        assertTrue(
            "次要文字行高必须大于次要字号，实得 ${type.secondaryLineHeightSp} / ${type.secondarySp}",
            type.secondaryLineHeightSp > type.secondarySp,
        )
    }

    @Test
    fun narrowScreenWrapsItsTitleInsteadOfEllipsizingIt() {
        val narrow = typeAt(192f)
        assertEquals("192dp 标题必须允许 2 行：宁可换行也不要 `记忆与提…`", 2, narrow.titleMaxLines)
        assertTrue("192dp 行必须把取值落到第二行（左右两列放不下）", narrow.stackedValue)
    }

    // ---- 240dp 圆屏 ----

    @Test
    fun wideScreenScalesTheWholeTypeStackUp() {
        val narrow = typeAt(192f)
        val wide = typeAt(240f)
        assertTrue("240dp 标题必须比 192dp 大（${wide.titleSp} vs ${narrow.titleSp}）", wide.titleSp > narrow.titleSp)
        assertTrue("240dp 标题应在 14.5–17sp，实得 ${wide.titleSp}sp", wide.titleSp in 14.5f..17f)
        assertTrue("240dp 次要文字应在 12–13.5sp，实得 ${wide.secondarySp}sp", wide.secondarySp in 12f..13.5f)
        assertEquals("240dp 一行放得下，标题只留 1 行", 1, wide.titleMaxLines)
        assertFalse("240dp 足够宽，取值保持右侧一列", wide.stackedValue)
    }

    @Test
    fun titleSizeIsMonotonicAcrossTheWatchWidthRange() {
        var previous = 0f
        var width = 160
        while (width <= 320) {
            val current = typeAt(width.toFloat()).titleSp
            assertTrue(
                "宽度 $width dp 的标题字号 ${current}sp 不得小于更窄档位（单调不减）",
                current >= previous - 1e-4f,
            )
            previous = current
            width += 8
        }
    }

    // ---- 行高下限 ----

    @Test
    fun rowHeightNeverDropsBelowTheWearTouchTarget() {
        listOf(160f, 192f, 220f, 240f).forEach { width ->
            val type = typeAt(width)
            assertTrue(
                "$width dp 的行高下限 ${type.rowMinHeightDp}dp 不得低于 52dp（Wear M3 触控规格）",
                type.rowMinHeightDp >= 52f,
            )
            assertTrue(
                "$width dp 的行高下限不得低于既有常量 ${SettingsLayout.RowMinHeight.value}dp",
                type.rowMinHeightDp >= SettingsLayout.RowMinHeight.value - 1e-4f,
            )
        }
    }

    @Test
    fun widerScreenGetsAtLeastAsMuchRowBreathingRoom() {
        assertTrue(
            "240dp 的行高下限不得小于 192dp（${typeAt(240f).rowMinHeightDp} vs ${typeAt(192f).rowMinHeightDp}）",
            typeAt(240f).rowMinHeightDp >= typeAt(192f).rowMinHeightDp - 1e-4f,
        )
    }

    // ---- 退化输入 ----

    @Test
    fun degenerateWidthsClampIntoTheKnownTiers() {
        val floor = typeAt(0f)
        val nan = typeAt(Float.NaN)
        val huge = typeAt(9999f)

        assertTrue("0dp 标题必须有限，实得 ${floor.titleSp}", floor.titleSp.isFinite())
        assertTrue("NaN 宽度必须回落到有限档位，实得 ${nan.titleSp}", nan.titleSp.isFinite())
        assertTrue("超宽屏标题必须有限，实得 ${huge.titleSp}", huge.titleSp.isFinite())
        assertTrue("字号不可能为负，实得 ${floor.titleSp}", floor.titleSp > 0f)
        assertTrue(
            "最窄档不得低于 192dp 档（夹取而不是继续压缩），实得 ${floor.titleSp} / ${typeAt(192f).titleSp}",
            floor.titleSp >= typeAt(192f).titleSp - 1e-4f,
        )
        assertTrue(
            "超宽屏必须夹在上限 18sp 之内，实得 ${huge.titleSp}sp",
            huge.titleSp <= 18f + 1e-4f,
        )
        assertEquals(
            "超宽屏夹取后与 240dp 档一致",
            typeAt(240f).titleSp,
            huge.titleSp,
            1e-4f,
        )
    }
}
