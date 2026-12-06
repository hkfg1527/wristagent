package com.example.myapplication.presentation.ui.settings

import kotlin.math.round

/**
 * B2：首项到屏心所需的**锚点偏移**计算。
 *
 * 判据：列表静止在列表起点时，首项中心 y = 屏心 ±8px（真机 384px 屏 → 192；480px 模拟器 → 240）。
 *
 * 实现走官方锚点：`TransformingLazyColumnState.requestScrollToItem(index, scrollOffset)`
 * 直接设置锚点项与锚点偏移（1.7.1 字节码：`requestScrollToItem` → `snapToItemIndexInternal`，
 * 构造期对 `index >= 0` 的偏移值原样保留，负偏移是受支持的表示）。
 * **负偏移**把首项放到脚手架顶距之下（屏心），而滚动位置仍是列表起点——
 * `canScrollBackward` 保持 false，下拉退出手势的「在顶部」判定不受影响。
 *
 * 为什么不用 contentPadding：真机复验证明 `TransformingLazyColumn` 的锚点机制会在
 * contentPadding 变化时**自动补偿滚动**（锚点项保持视口原位，padding 被吃成
 * 「可往上滚」的余量），padding 方案在这个列表上结构性无效。
 * 为什么不用 `requestAnchorItem` / `TransformingLazyColumnAnchorType`：1.7.1 AAR
 * 字节扫描 0 命中（release notes 里它属于 1.7.0-alpha01，未进本项目的 1.7.1 stable）。
 *
 * 观察时机（静止且在起点才锚定）与呈现（开动效 `animateScrollToItem` 滑入、关动效
 * `requestScrollToItem` 直接落位）在 [SettingsScreenScaffold] 里接线，纯视觉/动效豁免测试。
 */
object SettingsFirstItemCenter {

    /**
     * 让首项中心落到屏心所需的锚点偏移（px，传给 `requestScrollToItem` 的 `scrollOffset`）。
     *
     * 语义：首项 top 应落在脚手架顶距之下 `(屏高 − 首项高)/2 − existingTopPaddingPx` 处，
     * 锚点偏移取其**相反数**（负值 = 首项被压到顶距之下）。首项比屏幕还高、或目标距离
     * 非正（顶距已经够大）时返回 0：首项贴着顶距，不制造向下的偏移，也不把后续行
     * 顶进圆屏底部那条不可点的触摸死角。
     */
    fun anchorScrollOffsetPx(screenHeightPx: Float, firstItemHeightPx: Float, existingTopPaddingPx: Float): Int {
        if (screenHeightPx <= 0f || firstItemHeightPx <= 0f) return 0
        val distanceBelowPadding = (screenHeightPx - firstItemHeightPx) / 2f - existingTopPaddingPx
        return if (distanceBelowPadding > 0f) -round(distanceBelowPadding).toInt() else 0
    }

    /**
     * 设置根页首屏居中所需的顶部安全垫高（dp）：让第 1 张分区卡（「连接」）在 pinToStart() 下
     * 首帧中心精确落在屏心，同时保持 canScrollBackward == false。
     */
    fun sectionsTopPaddingDp(
        screenHeightDp: Float,
        firstSectionHeightDp: Float = 48f,
        groupHeaderHeightDp: Float = 20f,
        rowSpacingDp: Float = 4f,
    ): Float {
        if (screenHeightDp <= 0f || firstSectionHeightDp <= 0f) return 0f
        return (screenHeightDp / 2f - firstSectionHeightDp / 2f - groupHeaderHeightDp - rowSpacingDp)
            .coerceAtLeast(0f)
    }
}
