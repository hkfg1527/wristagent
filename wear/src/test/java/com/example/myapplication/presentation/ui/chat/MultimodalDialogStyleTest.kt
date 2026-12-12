package com.example.myapplication.presentation.ui.chat

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 文字输入卡的**几何**契约（纯决策层，JVM 可单测）。
 *
 * 以前这个文件还钉着两颗主按钮的配色（自建 MultimodalDialogButtonColors 的叠色判据）。
 * 那套自建色源已经整体退役：按钮一律吃官方 1.7.1 的默认槽位（发送 = primary/onPrimary、
 * 禁用 = OnSurface@0.12/@0.38、取消 = outlined 的透明 + outline 描边 + onSurface），
 * 「不许手写第二套按钮配色」改由源码层的 [com.example.myapplication.presentation.ui.ButtonStyleSourceGuardTest]
 * 与 [com.example.myapplication.presentation.ui.DangerColorPolicyTest] 守 —— 那两条比"某个调色函数输出多少"更硬：
 * 它们扫真实源文件，出现第二处手写 ButtonColors 就红。
 *
 * 这里只留**尺寸/几何**判据：卡片 26 / 输入框 18 / 缩略图 8 必须落在官方 4/8/18/26/36 阶梯上，
 * 形变链（翼半径 17 → 卡片 26）单调且夹在 0..1。
 */
class MultimodalDialogStyleTest {

    /** 官方 1.7.1 圆角阶梯（javap ShapeTokens 实证）。 */
    private val officialCornerLadder = setOf(4f, 8f, 18f, 26f, 36f)

    @Test
    fun cornersSitOnTheOfficialWearLadder() {
        assertTrue(
            "卡片圆角 " + MultimodalDialogShape.CardCornerRadiusDp + " 必须在官方阶梯 " + officialCornerLadder + " 上" +
                "（改动前 24dp 不在档）",
            MultimodalDialogShape.CardCornerRadiusDp.value in officialCornerLadder
        )
        assertTrue(
            "输入框圆角 " + MultimodalDialogShape.InputCornerRadiusDp + " 必须在官方阶梯 " + officialCornerLadder + " 上" +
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
    fun theCardCornerIsTheThemeLargeSlot() {
        // 26dp 就是官方 ShapeTokens.CornerLarge，也就是 WearShapes.large 下发的那一枚：
        // 卡片的圆角与官方 Card 组件同一个来源，不再各记一个数字。
        assertEquals(
            "卡片圆角必须等于主题 large 槽位的 26dp",
            26f,
            MultimodalDialogShape.CardCornerRadiusDp.value,
            1e-3f
        )
        assertEquals(
            "输入框圆角必须等于主题 medium 槽位的 18dp",
            18f,
            MultimodalDialogShape.InputCornerRadiusDp.value,
            1e-3f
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
