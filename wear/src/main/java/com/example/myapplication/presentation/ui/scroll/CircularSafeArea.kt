package com.example.myapplication.presentation.ui.scroll

/**
 * 圆屏安全区：所有横向撑开的行都必须收在**内切圆**里，否则两端会被表壳圆边切平。
 *
 * 后台实测（384px 圆屏，172dp 行宽）：居中行未收时 x=20..363，四角到圆心 180.3px，
 * 距可见圆边只剩 11.7px，两端看起来就是"被裁切"。这里按行自身矩形与圆的几何关系
 * 求一个 `scaleX` 上限，把四角压到 `SafeFraction * R` 以内。
 *
 * 只做上限：表冠横向微展（×1.05）仍可生效，只是不能把行推出圆外。
 */
object CircularSafeArea {

    /** 行四角允许达到的最大半径占比（0.90 → 384px 屏上留 19px 边距）。 */
    const val SafeFraction = 0.90f

    /**
     * 求 [requestedScaleX] 在圆屏内的上限。
     *
     * 行以自身中心缩放，缩放后矩形半宽 = `rowWidthPx * scaleX / 2`、半高 = `rowHeightPx / 2`
     * （[rowHeightPx] 传入**已按 verticalScale 缩放后**的高度）。要求四角落在
     * 半径 `min(viewportWidth, viewportHeight) / 2 * safeFraction` 的圆内：
     *
     * `(halfW)^2 + (|centerY - viewportHeight/2| + halfH)^2 <= R^2`
     *
     * - 行已经整块越过安全圆（上下边缘行）→ 原样返回 [requestedScaleX]，交给边缘淡出处理；
     * - 输入非法（NaN/Inf/非正尺寸）→ 原样返回，绝不让布局因为一次坏测量崩掉。
     */
    fun clampScaleX(
        requestedScaleX: Float,
        rowWidthPx: Float,
        rowHeightPx: Float,
        centerY: Float,
        viewportWidthPx: Float,
        viewportHeightPx: Float,
        safeFraction: Float = SafeFraction,
    ): Float {
        if (!requestedScaleX.isFinite()) return 1f
        if (!rowWidthPx.isFinite() || rowWidthPx <= 0f) return requestedScaleX
        if (!rowHeightPx.isFinite() || rowHeightPx <= 0f) return requestedScaleX
        if (!centerY.isFinite()) return requestedScaleX
        if (!viewportWidthPx.isFinite() || viewportWidthPx <= 0f) return requestedScaleX
        if (!viewportHeightPx.isFinite() || viewportHeightPx <= 0f) return requestedScaleX
        val fraction = safeFraction.takeIf { it.isFinite() }?.coerceIn(0.5f, 1f) ?: SafeFraction
        val radius = minOf(viewportWidthPx, viewportHeightPx) / 2f * fraction
        val dy = kotlin.math.abs(centerY - viewportHeightPx / 2f)
        val reach = dy + rowHeightPx / 2f
        val budget = radius * radius - reach * reach
        if (budget <= 0f) return requestedScaleX
        val limit = 2f * kotlin.math.sqrt(budget) / rowWidthPx
        return minOf(requestedScaleX, limit)
    }
}
