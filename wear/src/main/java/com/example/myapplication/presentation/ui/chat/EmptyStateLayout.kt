package com.example.myapplication.presentation.ui.chat

import com.example.myapplication.presentation.ui.metrics.ScreenMetrics

/**
 * 192dp 紧凑圆屏的空态排版常量（纯函数，JVM 可测）。
 *
 * 缺陷来源（真机证据 pw2_set_top.png，0.0.0.314 台账）：
 * 问候卡 y≈36.5..149.5dp，中心 Orb 顶部 y≈128.5dp —— 卡片底边压住主球 21dp。
 * 修法不是把卡片往下推（下面就是 Orb），而是三件事同时收紧：
 *  1) 问候卡正文降到 13sp / 17sp 行高（192dp 可用弦宽只有约 146dp，16sp 的中文四行就撑满）；
 *  2) 整列内容上提，让卡片底边让出安全间隔；
 *  3) 主球顶部保留 [MinOrbGapDp] 的安全间隔。
 *
 * 具体数值现在由 [ScreenMetrics] 统一给出（断点、字号、行高、上提量、内边距全在那里），
 * 本对象只留一层薄适配：外部调用点与既有单测继续按宽度查询，不再各存一份数字。
 */
object EmptyStateLayout {

    /** 紧凑屏判定阈值（真源：[ScreenMetrics.CompactWidthThresholdDp]）。 */
    const val CompactWidthDp = ScreenMetrics.CompactWidthThresholdDp

    /** 警告行底部与中心 Orb 顶部之间必须留出的最小间隔（8~12dp 区间取中值）。 */
    const val MinOrbGapDp = ScreenMetrics.EmptyStateMinOrbGapDp

    /** 紧凑屏问候卡垂直内边距（上下各一份）。 */
    const val CompactGreetingCardPaddingDp = ScreenMetrics.GreetingCardCompactPaddingDp

    fun isCompact(screenWidthDp: Float): Boolean = ScreenMetrics.ofWidth(screenWidthDp).isCompact

    /** 问候卡正文字号：紧凑屏 13sp，常规 16sp。 */
    fun greetingFontSizeSp(screenWidthDp: Float): Float =
        ScreenMetrics.ofWidth(screenWidthDp).greetingFontSizeSp

    /** 问候卡行高：紧凑屏 17sp（约 1.31×），常规 22sp。 */
    fun greetingLineHeightSp(screenWidthDp: Float): Float =
        ScreenMetrics.ofWidth(screenWidthDp).greetingLineHeightSp

    /** 空态整列上提量：紧凑屏 12dp，常规 0dp。 */
    fun listLiftDp(screenWidthDp: Float): Float =
        ScreenMetrics.ofWidth(screenWidthDp).emptyStateLiftDp

    /**
     * 问候卡垂直内边距：紧凑屏收窄到 [CompactGreetingCardPaddingDp]，常规沿用卡片默认值。
     *
     * 真机实测（home-fresh.png，0.0.0.316）：上提 10dp 后卡片底边 y=124.5dp、主球顶边 y=124dp，
     * 间距只剩 -0.5dp——卡片仍是"贴着球"。卡里正文已降到 13sp，剩下能省的只有内边距。
     */
    fun greetingCardVerticalPaddingDp(
        screenWidthDp: Float,
        defaultVerticalPaddingDp: Float,
    ): Float = if (isCompact(screenWidthDp)) CompactGreetingCardPaddingDp else defaultVerticalPaddingDp
}
