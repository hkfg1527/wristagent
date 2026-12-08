package com.example.myapplication.presentation.ui.chat

/**
 * 192dp 紧凑圆屏的空态排版常量（纯函数，JVM 可测）。
 *
 * 缺陷来源（真机证据 `pw2_set_top.png`，0.0.0.314 台账）：
 * 问候卡 y≈36.5..149.5dp，中心 Orb 顶部 y≈128.5dp —— 卡片底边压住主球 21dp。
 * 修法不是把卡片往下推（下面就是 Orb），而是三件事同时收紧：
 *  1) 问候卡正文降到 13sp / 17sp 行高（192dp 可用弦宽只有约 146dp，16sp 的中文四行就撑满）；
 *  2) 整列内容上提，让卡片底边让出安全间隔；
 *  3) 主球顶部保留 [MinOrbGapDp] 的安全间隔。
 */
object EmptyStateLayout {

    /** 紧凑屏判定：窄于 210dp（Pixel Watch 2 为 192dp，240dp 模拟器不启用）。 */
    const val CompactWidthDp = 210f

    /** 警告行底部与中心 Orb 顶部之间必须留出的最小间隔（8~12dp 区间取中值）。 */
    const val MinOrbGapDp = 10f

    fun isCompact(screenWidthDp: Float): Boolean =
        screenWidthDp > 0f && screenWidthDp < CompactWidthDp

    /** 问候卡正文字号：紧凑屏 13sp，常规 16sp。 */
    fun greetingFontSizeSp(screenWidthDp: Float): Float =
        if (isCompact(screenWidthDp)) 13f else 16f

    /** 问候卡行高：紧凑屏 17sp（约 1.31×），常规 22sp。 */
    fun greetingLineHeightSp(screenWidthDp: Float): Float =
        if (isCompact(screenWidthDp)) 17f else 22f

    /** 空态整列上提量：紧凑屏 12dp，常规 0dp。 */
    fun listLiftDp(screenWidthDp: Float): Float =
        if (isCompact(screenWidthDp)) 12f else 0f

    /**
     * 问候卡垂直内边距：紧凑屏收窄到 [CompactGreetingCardPaddingDp]，常规沿用卡片默认值。
     *
     * 真机实测（`home-fresh.png`，0.0.0.316）：上提 10dp 后卡片底边 y=124.5dp、主球顶边 y=124dp，
     * 间距只剩 -0.5dp——卡片仍是"贴着球"。卡里正文已降到 13sp，剩下能省的只有内边距。
     */
    fun greetingCardVerticalPaddingDp(
        screenWidthDp: Float,
        defaultVerticalPaddingDp: Float,
    ): Float = if (isCompact(screenWidthDp)) CompactGreetingCardPaddingDp else defaultVerticalPaddingDp

    /** 紧凑屏问候卡垂直内边距（上下各一份）。 */
    const val CompactGreetingCardPaddingDp = 6f
}
