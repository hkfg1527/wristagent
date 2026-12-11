package com.example.myapplication.presentation.ui

/**
 * 底栏纵向基线的**唯一真源**（纯函数，JVM 可单测）。
 *
 * 真机症状（2026-12-11）：主键在静息/飞行/落定三态里有三个不同位置、收回时往上跳一下、
 * 收起成小条时整条越出屏底。根因不是某个系数写错，而是**同一条位移被写了三遍**：
 * 命中热区 translationY 一份、视觉 Box（热区的子节点）再叠一份、液桥画布自己算一份。
 *
 * 所以这里只留一个函数：它返回"整簇（液桥层 + 两翼 + 主键）相对栏心的纵向位移"，
 * 由唯一的容器节点消费一次。任何节点都不许再叠第二层 translationY。
 *
 * 口径（Pixel Watch 2，384×384px、密度 2.0 → 屏 192dp）：
 * - 底栏底边 = 192 − 18（BottomBarBottomInset）= 174dp，栏高 58dp → 栏心 145dp = 290px；
 * - collapseFraction = 1（完整主键）：位移 [RestOffsetDp] = 0 → 主球与两翼同心于 145dp（290px），
 *   与 [com.example.myapplication.presentation.ui.chat.WingContainerTransformMath] 钉住的翼心一致
 *   （底栏容器形变从翼心起跳，主球若再偏 6dp，两个形态就永远对不齐）；
 * - collapseFraction = 0（收起小条）：位移 [CollapsedDropDp] = 24 → 小条中心 169dp = 338px，
 *   仍在屏内（旧实现被叠加两遍 → 209dp = 418px，整条落在屏外一帧都画不出来）。
 *
 * 位移只与 collapseFraction 有关，与 mode（审批/录音/停止/展开）无关 —— 形态切换不许动基线。
 */
internal object BottomBarBaseline {

    /** 收起态（collapseFraction = 0）整簇相对栏心再下沉的量：145 + 24 = 169dp（338px）。 */
    const val CollapsedDropDp = 24f

    /** 静息/落定位移：0。主球与两翼必须同心，旧实现的 6dp 静息下沉正是 12px 错位的来源。 */
    const val RestOffsetDp = 0f

    /** 整簇纵向位移（dp）：唯一真源。 */
    fun offsetDp(collapseFraction: Float): Float {
        val cf = collapseFraction.coerceIn(0f, 1f)
        return RestOffsetDp * cf + CollapsedDropDp * (1f - cf)
    }

    /** 栏心 y（dp）：屏高 − 底距 − 半栏高。 */
    fun blockCenterYDp(screenHeightDp: Float, bottomInsetDp: Float, blockHeightDp: Float): Float =
        screenHeightDp - bottomInsetDp - blockHeightDp / 2f

    /** 主键/小条中心 y（dp）= 栏心 + 位移。 */
    fun orbCenterYDp(
        screenHeightDp: Float,
        bottomInsetDp: Float,
        blockHeightDp: Float,
        collapseFraction: Float,
    ): Float = blockCenterYDp(screenHeightDp, bottomInsetDp, blockHeightDp) + offsetDp(collapseFraction)
}
