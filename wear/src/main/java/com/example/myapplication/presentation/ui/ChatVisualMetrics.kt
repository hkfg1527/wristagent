package com.example.myapplication.presentation.ui

import com.example.myapplication.presentation.ui.metrics.ScreenMetrics

/**
 * 聊天页的几何常量与纯运算：气泡与主键图形的尺寸都从这里取，
 * 让"气泡不许贴圆周""主键图形不小于圆的 40%"这类约束可以被单测钉死，而不是靠截图目测。
 */
object ChatVisualMetrics {
    /** 气泡与助手卡片的最大宽度（dp）：233dp 屏左右各留 24.5dp（旧值 200dp 只剩 3.4dp）。 */
    const val BubbleMaxWidthDp = 184f

    /**
     * 用户气泡最大宽度（dp）：内容盒的 78%。
     *
     * 旧值等于内容盒宽度（184dp），于是"用户靠右、助手靠左"在视觉上完全不可见 ——
     * 两种气泡左右边缘都贴满内容盒，只能靠 3% 的底色差区分谁在说话。
     */
    const val UserBubbleMaxWidthRatio = 0.78f

    /** 用户气泡宽度：按比例算，跟着内容盒走，不写死。 */
    fun userBubbleWidthDp(contentWidthDp: Float = BubbleMaxWidthDp): Float =
        contentWidthDp * UserBubbleMaxWidthRatio

    /** 气泡内边距（dp）：四边对称，不再上下 16.5 / 14.5。 */
    const val BubblePaddingDp = 14f

    /** 主键图形盒（dp）：52dp 圆的 42%（旧值 16×11.5dp ≈ 31%）。 */
    const val OrbGlyphDp = 22f

    /** 主键圆形直径（dp）：唯一出处是 [ScreenMetrics.OrbDiameterDp]（Wear.Size.Orb 也指向那里）。 */
    const val OrbDiameterDp = ScreenMetrics.OrbDiameterDp

    /** 气泡到屏幕左右边缘的余量（dp）。 */
    fun sideGutterDp(
        screenWidthDp: Float,
        bubbleWidthDp: Float = BubbleMaxWidthDp
    ): Float = ((screenWidthDp - bubbleWidthDp) / 2f).coerceAtLeast(0f)

    /** 气泡内文字可用宽度（dp）。 */
    fun bubbleTextWidthDp(
        bubbleWidthDp: Float = BubbleMaxWidthDp,
        paddingDp: Float = BubblePaddingDp
    ): Float = (bubbleWidthDp - paddingDp * 2f).coerceAtLeast(0f)

    /** 主键图形占圆的直径比例。 */
    fun orbGlyphRatio(
        orbDiameterDp: Float = OrbDiameterDp,
        glyphDp: Float = OrbGlyphDp
    ): Float = if (orbDiameterDp <= 0f) 0f else (glyphDp / orbDiameterDp).coerceAtMost(1f)

    /** 列表水平安全边距比例：Google Wear M3E PaddingDefaults（5.2%）。 */
    const val ListHorizontalPaddingRatio = 0.052f

    /** M3E 方正助手卡片统一水平/垂直内边距（dp）。 */
    const val AgentCardHorizontalPaddingDp = 12f
    const val AgentCardVerticalPaddingDp = 10f

    fun listHorizontalPaddingDp(screenWidthDp: Float): Float =
        if (screenWidthDp <= 0f) 0f else screenWidthDp * ListHorizontalPaddingRatio

    fun listContentWidthDp(screenWidthDp: Float): Float =
        (screenWidthDp - listHorizontalPaddingDp(screenWidthDp) * 2f).coerceAtLeast(0f)

    fun agentTextWidthDp(containerWidthDp: Float): Float =
        (containerWidthDp - AgentCardHorizontalPaddingDp * 2f).coerceAtLeast(0f)

    fun agentCardMaxWidthDp(screenWidthDp: Float): Float =
        listContentWidthDp(screenWidthDp).coerceAtMost(204f)
}
