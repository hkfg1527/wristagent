package com.example.myapplication.presentation.ui.chat

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import com.example.myapplication.presentation.ui.theme.WearMaterialColorScheme
import com.example.myapplication.presentation.ui.theme.monetSchemeOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 文字输入卡两颗主按钮的配色 / 圆角契约（纯决策层，JVM 可单测）。
 *
 * 改动前的实测值（侦察报告 §5）：发送键禁用态文字 2.93:1、取消键 1dp 描边对卡面 1.32:1、
 * 输入框圆角 12dp 与卡片 24dp 都不在官方 4/8/18/26/36 阶梯上。
 *
 * 判据全部可计算（WCAG 2.1 相对对比度）：
 * - 发送键可用态：primary/onPrimary，≥ 4.5:1（正文 AA）；
 * - 发送键禁用态：文字对底 ≥ 3:1，且底色亮度必须与可用态拉开 ≥ 3:1（一眼可分）；
 * - 禁用/取消的边：对卡面 ≥ 3:1（WCAG 非文本对比度），不再用 1.32:1 的发丝线；
 * - 圆角：卡 26 / 输入框 18 / 缩略图 8，全部落在官方阶梯上。
 *
 * 四档强调色一起验：回退紫 #D0BCFF、默认蓝 #4FC3F7、玫瑰、薄荷 —— 配色只取 MaterialTheme.colorScheme，
 * 强调色换了也必须成立（差异化数据，防伪实现）。
 *
 * 强调色事实（取证自 WearMaterialTheme.kt / MonetAccent.kt）：`scheme.primary` 就是动态强调色本身
 * （monetSchemeOf 把 accent 写进 primary）。用户看到的「加了个框、加深一点」来自另一件事：
 * 弹窗打开时草稿为空 → 发送键处于禁用态，而禁用态与取消键的取色里**没有任何一个角色碰 primary**
 * （全是 onSurface / onSurfaceVariant 叠卡面）。所以契约是：两颗按钮的每个状态都必须落在强调色家族里。
 */
class MultimodalDialogStyleTest {

    private val accents = listOf(
        Color(0xFFD0BCFF), // MonetAccent 回退紫
        Color(0xFF4FC3F7), // Wear.Palette.Accent 静态默认蓝
        Color(0xFFFF6B9E),
        Color(0xFF4ADE80),
    )

    /** 官方 1.7.1 圆角阶梯（javap ShapeTokens 实证）。 */
    private val officialCornerLadder = setOf(4f, 8f, 18f, 26f, 36f)

    private fun schemeFor(accent: Color) = monetSchemeOf(WearMaterialColorScheme, accent)

    @Test
    fun submitButtonKeepsThePrimaryEmphasisAndAaTextContrast() {
        for (accent in accents) {
            val scheme = schemeFor(accent)
            val palette = MultimodalDialogButtonColors.submit(scheme)

            assertEquals("scheme.primary 必须就是动态强调色本身（monetSchemeOf：primary = accent）", accent, scheme.primary)
            assertEquals("发送键底色必须是主强调色 primary", scheme.primary, palette.container)
            assertEquals("发送键文字必须吃 onPrimary", scheme.onPrimary, palette.content)
            assertTrue(
                "发送键可用态文字对比度 ${colorContrastRatio(palette.content, palette.container)}:1 " +
                    "必须 ≥ 4.5:1（强调色 $accent）",
                colorContrastRatio(palette.content, palette.container) >= 4.5f
            )
        }
    }

    @Test
    fun submitDisabledStaysReadableAndClearlyDistinctFromEnabled() {
        for (accent in accents) {
            val scheme = schemeFor(accent)
            val palette = MultimodalDialogButtonColors.submit(scheme)

            assertEquals(
                "禁用态底色必须是强调色配套面 primaryDim（同一强调色家族），不许退回 onSurface@12% 中性灰",
                scheme.primaryDim,
                palette.disabledContainer
            )
            assertEquals(
                "禁用态描边必须由强调色 primary 推导（EdgeAlpha 叠在禁用底上），不许用中性灰描边",
                scheme.primary.copy(alpha = MultimodalDialogButtonColors.EdgeAlpha)
                    .compositeOver(palette.disabledContainer),
                palette.disabledBorder
            )
            assertTrue(
                "发送键禁用态文字对比度 ${colorContrastRatio(palette.disabledContent, palette.disabledContainer)}:1 " +
                    "必须 ≥ 3:1（改动前 2.93:1，强调色 $accent）",
                colorContrastRatio(palette.disabledContent, palette.disabledContainer) >= 3f
            )
            assertTrue(
                "禁用态底色与可用态对比度 ${colorContrastRatio(palette.disabledContainer, palette.container)}:1 " +
                    "必须 ≥ 3:1，否则「有字/无字」两种状态一眼分不出（强调色 $accent）",
                colorContrastRatio(palette.disabledContainer, palette.container) >= 3f
            )
            assertNotNull(
                "禁用态必须有可见描边：tonal 底对卡面不足 3:1，没有边就读不出按钮边界",
                palette.disabledBorder
            )
            val disabledBorder = palette.disabledBorder!!
            assertTrue(
                "禁用态描边对卡面对比度 ${colorContrastRatio(disabledBorder, scheme.surfaceContainer)}:1 必须 ≥ 3:1",
                colorContrastRatio(disabledBorder, scheme.surfaceContainer) >= 3f
            )
            assertEquals("描边必须由色板角色推导，不许硬编码", 1f, palette.borderWidthDp, 0.001f)
        }
    }

    @Test
    fun cancelButtonIsTonalAccentWithAnAccentEdgeInsteadOfACardAndGreyHairline() {
        for (accent in accents) {
            val scheme = schemeFor(accent)
            val palette = MultimodalDialogButtonColors.cancel(scheme)

            assertEquals(
                "取消键底色必须是强调色的 tonal 容器 primaryContainer（同一强调色家族），不许只是卡面",
                scheme.primaryContainer,
                palette.container
            )
            assertEquals(
                "取消键文字必须吃 onPrimaryContainer（= 强调色）",
                scheme.onPrimaryContainer,
                palette.content
            )
            assertTrue(
                "取消键文字对比度 ${colorContrastRatio(palette.content, palette.container)}:1 必须 ≥ 4.5:1",
                colorContrastRatio(palette.content, palette.container) >= 4.5f
            )
            assertNotNull("取消键必须有可见描边", palette.border)
            val border = palette.border!!
            assertEquals(
                "取消键描边必须由强调色 primary 推导（EdgeAlpha 叠在 tonal 底上），不许用中性灰描边",
                scheme.primary.copy(alpha = MultimodalDialogButtonColors.EdgeAlpha).compositeOver(palette.container),
                border
            )
            assertTrue(
                "取消键描边对卡面对比度 ${colorContrastRatio(border, scheme.surfaceContainer)}:1 必须 ≥ 3:1" +
                    "（改动前 outline 1.32:1，等于没画）",
                colorContrastRatio(border, scheme.surfaceContainer) >= 3f
            )
        }
    }

    @Test
    fun bothButtonsFollowTheAccentInsteadOfAFixedColor() {
        val cancelContainers = accents.map { MultimodalDialogButtonColors.cancel(schemeFor(it)).container }
        val cancelEdges = accents.map { MultimodalDialogButtonColors.cancel(schemeFor(it)).border }
        val disabledFills = accents.map { MultimodalDialogButtonColors.submit(schemeFor(it)).disabledContainer }
        val disabledEdges = accents.map { MultimodalDialogButtonColors.submit(schemeFor(it)).disabledBorder }

        assertEquals("四档强调色必须得到四个不同的取消键底色（硬编码颜色会在这里露馅）", 4, cancelContainers.distinct().size)
        assertEquals("四档强调色必须得到四条不同的取消键描边", 4, cancelEdges.distinct().size)
        assertEquals("四档强调色必须得到四个不同的禁用发送键底色", 4, disabledFills.distinct().size)
        assertEquals("四档强调色必须得到四条不同的禁用发送键描边", 4, disabledEdges.distinct().size)

        for (accent in accents) {
            val scheme = schemeFor(accent)
            val cancel = MultimodalDialogButtonColors.cancel(scheme)
            val submit = MultimodalDialogButtonColors.submit(scheme)
            assertTrue(
                "取消键底色与禁用发送键底色必须是两个角色，否则分不出哪颗是哪颗（强调色 $accent）",
                cancel.container != submit.disabledContainer
            )
        }
    }

    @Test
    fun cornersSitOnTheOfficialWearLadder() {
        assertTrue(
            "卡片圆角 ${MultimodalDialogShape.CardCornerRadiusDp} 必须在官方阶梯 $officialCornerLadder 上" +
                "（改动前 24dp 不在档）",
            MultimodalDialogShape.CardCornerRadiusDp.value in officialCornerLadder
        )
        assertTrue(
            "输入框圆角 ${MultimodalDialogShape.InputCornerRadiusDp} 必须在官方阶梯 $officialCornerLadder 上" +
                "（改动前 12dp 不在档）",
            MultimodalDialogShape.InputCornerRadiusDp.value in officialCornerLadder
        )
        assertEquals(
            "缩略图圆角是官方 CornerSmall 8dp，保持不变",
            8f,
            MultimodalDialogShape.ThumbnailCornerRadiusDp.value,
            1e-3f
        )
        assertTrue(
            "同一张卡的圆角必须单调：卡片 > 输入框 > 缩略图",
            MultimodalDialogShape.CardCornerRadiusDp > MultimodalDialogShape.InputCornerRadiusDp &&
                MultimodalDialogShape.InputCornerRadiusDp > MultimodalDialogShape.ThumbnailCornerRadiusDp
        )
    }

    @Test
    fun cardCornerRampKeepsTheWingStartAndGrowsToTheCardRadius() {
        // 形变起点必须是翼的半径（17dp = 34dp 翼直径的一半），终点才是卡片圆角
        assertEquals("形变起点 = 翼半径 17dp，不许动", 17f, MultimodalDialogShape.cardCornerRadiusDp(0f).value, 1e-3f)
        assertEquals(
            "落定圆角 = 官方 CornerLarge 26dp",
            MultimodalDialogShape.CardCornerRadiusDp.value,
            MultimodalDialogShape.cardCornerRadiusDp(1f).value,
            1e-3f
        )
        assertTrue(
            "圆角插值必须单调递增（expressive 弹簧过冲也不许回退）",
            MultimodalDialogShape.cardCornerRadiusDp(0.5f) > MultimodalDialogShape.cardCornerRadiusDp(0.25f)
        )
        assertEquals("过冲夹在 0", 17f, MultimodalDialogShape.cardCornerRadiusDp(-0.4f).value, 1e-3f)
        assertEquals(
            "过冲夹在 1",
            MultimodalDialogShape.CardCornerRadiusDp.value,
            MultimodalDialogShape.cardCornerRadiusDp(1.6f).value,
            1e-3f
        )
    }

    @Test
    fun contrastRatioMatchesKnownPairs() {
        // 三角验证对比度工具本身：黑/白 = 21:1；同色 = 1:1
        assertEquals(21f, colorContrastRatio(Color.Black, Color.White), 0.01f)
        assertEquals(1f, colorContrastRatio(Color.White, Color.White), 0.01f)
        // 半透明必须先按底扁平化，不允许把 alpha 当亮度用
        val card = Color(0xFF251D36)
        val flattened = Color(0xFFF5F7FA).copy(alpha = 0.5f).compositeOver(card)
        assertTrue(colorContrastRatio(flattened, card) < colorContrastRatio(Color(0xFFF5F7FA), card))
    }
}
