package com.example.myapplication.presentation.ui

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.myapplication.presentation.ui.theme.Wear

/**
 * 会话抽屉标题的排版判据（纯运算，不碰 Compose）。
 *
 * 为什么要有这个：抽屉标题行固定让出 44dp 关闭键 + 8dp 间距 + 左右各 12dp，
 * 192dp 屏上留给标题的只有 116dp。`titleMedium`(16sp) 下「模型与会话管理」需要约 112dp
 * 的纯字宽，再加上字距与省略号就直接被截成「模型与会…」（Pixel Watch 2 实测）。
 * 240dp 屏有 164dp 可用，16sp 完好，所以只在窄屏降一档到 `titleSmall`(14sp)：
 * 7 个中文字降到约 98dp，17 字符英文降到约 109dp，都进得去。
 */
object SessionDrawerHeader {

    /**
     * 低于这个宽度（dp）就降一档字号。
     *
     * 实测两档都不够用 16sp：
     * - 192dp 真表：可用 116dp，「模型与会话管理」16sp 就截成「模型与会…」；
     * - 240dp 模拟器：可用约 146dp，「Models & Sessions」16sp 实测约 148dp，同样截成「Models & Sessio…」
     *   （`.dsh-shots/r3-emu-drawer3.png`）。
     * 所以 250dp 以下统一 14sp：中文约 98dp、英文约 129dp，两档都进得去。
     */
    const val CompactScreenWidthDp = 250f

    /** 标题字号：窄屏 14sp，其余 16sp（= MaterialTheme titleMedium 的默认值）。 */
    fun titleFontSizeSp(screenWidthDp: Float): Float =
        if (screenWidthDp > 0f && screenWidthDp < CompactScreenWidthDp) 14f else 16f

    /**
     * 子页标题的窄屏阈值。
     *
     * 为什么单独一档：子页头部比根级多一颗 44dp 返回键，192dp 真表排完
     * 「返回 44 + 间距 + 标题 + 间距 + 关闭 44 + 左右内边距」后只给标题剩 64dp，
     * 14sp 的「会话管理」在真机字体缩放下被截成「会话…」（Pixel Watch 2 实测）。
     * 所以 210dp 以下：内边距收到 4dp、间距收到 6dp、字号降到 12sp，标题拿到 84dp 且左对齐紧跟返回键。
     */
    const val NarrowPageWidthDp = 210f

    private fun isNarrow(screenWidthDp: Float): Boolean =
        screenWidthDp > 0f && screenWidthDp < NarrowPageWidthDp

    /** 子页标题字号：窄屏 12sp（4 个汉字约 48dp，84dp 里放得下），其余沿用根级档。 */
    fun subPageTitleFontSizeSp(screenWidthDp: Float): Float =
        if (isNarrow(screenWidthDp)) 12f else titleFontSizeSp(screenWidthDp)

    /**
     * 根级标题行左内边距：16dp。
     *
     * 根级没有返回键，之前沿用子页的 4dp，标题 x 只有 8px —— 384px 圆屏的黑边压在字形上
     * （A1 真机证据：标题 bounds [8,33][276,79]，左侧被卡片压住）。16dp 下 x=32px，离开圆边。
     */
    val RootHorizontalPadding: Dp = 16.dp

    /**
     * 标题行左右内边距：根级 16dp；子页窄屏 4dp（给返回键+标题挤出空间），其余 12dp。
     *
     * @param showBack 是否渲染返回键：根级传 false 走 [RootHorizontalPadding]。
     */
    fun headerHorizontalPaddingDp(screenWidthDp: Float, showBack: Boolean = true): Dp =
        if (!showBack) RootHorizontalPadding
        else if (isNarrow(screenWidthDp)) 4.dp else Wear.Space.Md

    /** 标题行子项间距：窄屏 6dp，其余 8dp。 */
    fun headerItemSpacingDp(screenWidthDp: Float): Dp =
        if (isNarrow(screenWidthDp)) 6.dp else Wear.Space.Sm

    /**
     * 子页标题的可排版宽度：屏宽 − 左右内边距 − 返回键 − 关闭键 − 两段间距。
     *
     * 192dp 下 = 192 − 8 − 44 − 44 − 12 = 84dp；「会话管理」12sp 约 48dp，留 36dp 余量。
     */
    fun subPageTitleMaxWidthDp(screenWidthDp: Float): Float =
        screenWidthDp -
            2f * headerHorizontalPaddingDp(screenWidthDp).value -
            2f * Wear.Size.Touch.value -
            2f * headerItemSpacingDp(screenWidthDp).value
}
