package com.example.myapplication.presentation.ui.settings

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import kotlin.math.min
import kotlin.math.sqrt

/**
 * 圆屏收边：元素越靠屏幕上下两端，圆的可视宽度越窄，等比缩小它。
 *
 * 为什么必须是"等比"且**只做一次**（`docs/HANDOFF.md` §6 第 2 条）：早期实现只收宽度，
 * 把行压扁；后来又在外层乘了一次缩放，造成双重压缩。现在几何只由这里负责，
 * 而且只缩 `graphicsLayer`（图形层），**不改布局宽高** —— 字号与换行都不受影响。
 *
 * @param top 元素上边在屏幕坐标里的 y（px）
 * @param bottom 元素下边的 y（px）
 * @param itemWidth 元素自身宽度（px）—— 比弦窄就不该缩，所以和"自己"比，而不是和屏宽比
 * @param screenHeight 屏高（px，圆屏上等于屏宽）
 */
fun circleFitScale(
    top: Float,
    bottom: Float,
    itemWidth: Float,
    screenHeight: Float,
    minScale: Float = 0.72f,
): Float {
    if (itemWidth <= 0f || screenHeight <= 0f) return 1f
    val radius = screenHeight / 2f
    val mid = (top + bottom) / 2f

    // 上边、中线、下边三处的弦长取最小：一条跨过圆弧的元素，收在"最窄那一处"才不会被切
    val narrowest = listOf(top, mid, bottom).minOf { y -> chordWidthAt(y, radius) }
    val ratio = (narrowest / itemWidth).coerceIn(0f, 1f)
    return ratio.coerceIn(minScale, 1f)
}

/**
 * y 处的弦宽：圆心在中线，半径 `screenHeight / 2`。
 *
 * y 落在圆外（`|dy| >= r`）时弦长为 0 —— 那些行本来就只有一角可见，交给淡出处理。
 */
fun chordWidthAt(y: Float, radius: Float): Float {
    if (radius <= 0f) return 0f
    val dy = y - radius
    val squared = radius * radius - dy * dy
    if (squared <= 0f) return 0f
    return 2f * sqrt(squared)
}

/**
 * 边缘淡出：**几何之外的那一半**。
 *
 * 为什么光有缩放不够：`y=380` 处圆弦只有 78px 宽，任何卡片都不可能缩进去（缩到 0 就没内容了）。
 * 所以靠近圆弧的行必须**淡到看不见**，让"离开屏幕"是一条渐变而不是一刀切。
 *
 * @param centerY 元素中心在屏幕坐标里的 y
 * @return 0f..1f；d ≤ [startD] 时全不透明，d ≥ [endD] 时完全消失
 */
fun circleFadeAlpha(
    centerY: Float,
    screenHeight: Float,
    startD: Float = 0.72f,
    endD: Float = 0.99f,
): Float {
    if (screenHeight <= 0f) return 1f
    val radius = screenHeight / 2f
    val d = (kotlin.math.abs(centerY - radius) / radius).coerceIn(0f, 1f)
    if (d <= startD) return 1f
    if (d >= endD) return 0f
    return 1f - (d - startD) / (endD - startD)
}

/**
 * 把 [circleFitScale] 应用到一段内容的图形层。
 *
 * 缩放**不改变布局**：相邻行不会因此抖动，文本也不会被挤成两行。
 * 位置用 `positionInRoot` 拿，root 就是整块表盘，所以不需要被告知"视口在哪"。
 */
@Composable
fun CircleFit(
    screenHeightPx: Float,
    minScale: Float = 0.72f,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    var scale by remember { mutableFloatStateOf(1f) }
    var alpha by remember { mutableFloatStateOf(1f) }
    Box(
        modifier = modifier.onGloballyPositioned { coords ->
            val top = coords.positionInRoot().y
            val bottom = top + coords.size.height
            val nextScale = circleFitScale(top, bottom, coords.size.width.toFloat(), screenHeightPx, minScale)
            val nextAlpha = circleFadeAlpha((top + bottom) / 2f, screenHeightPx)
            if (nextScale != scale) scale = nextScale
            if (nextAlpha != alpha) alpha = nextAlpha
        },
    ) {
        Box(
            modifier = Modifier.graphicsLayer {
                // 两轴同值：任何只改一轴的做法都是横向形变（HANDOFF §6 明确禁止）
                scaleX = scale
                scaleY = scale
                this.alpha = alpha
            },
        ) {
            content()
        }
    }
}
