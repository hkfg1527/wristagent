package com.example.myapplication.presentation.ui.settings

import kotlin.math.floor
import kotlin.math.sqrt

/**
 * 终端屏的**行网格几何**（纯函数，无 Compose、无 Android）。
 *
 * 为什么要它：192dp 上首尾被切不是"行距错了"，是**行数被写死**。旧实现里能找到两处写死
 * （滚动条 12 格、翻页 `RotaryBus.PageLines = 10`），而 384px ÷ 36px = **10.67 行** ——
 * 半个行露在视口边缘，`clipToBounds` 只裁行内不裁视口，于是首行剩半截、末行被切断。
 *
 * 这里的规矩很简单：**行数由屏高推导，且视口高度严格对齐到整行**，于是永远不出现半行。
 *
 * 同时解决横向：圆屏在上下两端弦长很短，满宽字符会被圆弧切掉。整块网格是一个居中的矩形，
 * 取它上/下边缘里"离屏心更远"的那个算半弦长，得到**统一**的左右内缩 ——
 * 统一而不是逐行算，否则同一列数值会随行左右跳动，读起来像在抖。
 */
object TerminalGrid {

    /** 行高：density 2.0 下 36px，与 0.0.0.288 之前的真机实测一致。 */
    const val LineHeightDp = 18f

    /** 等宽正文字号。 */
    const val FontSizeSp = 12f

    /**
     * 网格块左右各留的空白（dp）。
     *
     * 只按**横向**算：块在屏幕上垂直居中，上下自然有余量（192dp 屏上 8 行占 144dp，上下各剩 24dp），
     * 所以不需要另加垂直留白参数 —— 弦长公式已经把"块的上/下边缘"算进去了。
     */
    const val MarginDp = 6f

    /** 内容至少要这么宽（dp）才值得多放一行：低于它，`> 标题 [ ON  ]` 会被挤成两行。 */
    const val MinContentWidthDp = 108f

    /** 最少行数：再窄也要能显示 3 行，否则该换设备而不是换布局。 */
    const val MinLines = 3

    fun linePx(density: Float): Float = LineHeightDp * density

    fun marginPx(density: Float): Float = MarginDp * density
    fun minContentPx(density: Float): Float = MinContentWidthDp * density

    /**
     * 该屏最多能放几行**完整**的行。
     *
     * 从"屏高能塞下的最多行数"往下试，第一个让内容宽度达标的行数即答案 ——
     * 行数越多，网格块越高，可用的水平弦长越短，所以这是一条单调的取舍，不需要搜索。
     */
    fun linesFor(
        screenSizePx: Float,
        linePx: Float,
        minContentPx: Float,
        marginPx: Float,
    ): Int {
        if (screenSizePx <= 0f || linePx <= 0f) return MinLines
        val maxLines = floor(screenSizePx / linePx).toInt()
        for (lines in maxLines downTo MinLines) {
            if (contentWidthPx(screenSizePx, lines, linePx, marginPx) >= minContentPx) return lines
        }
        return MinLines
    }

    /**
     * 给定行数时，网格块里可用的内容宽度（px）。
     *
     * 圆半径 `r = 屏宽/2`；网格块高 `blockH = lines × linePx`；块的上/下边缘离屏心 `blockH/2`。
     * 该处的半弦长 `√(r² − dy²)`，再扣掉两侧留白。
     */
    fun contentWidthPx(screenSizePx: Float, lines: Int, linePx: Float, marginPx: Float): Float {
        if (screenSizePx <= 0f) return 0f
        val radius = screenSizePx / 2f
        val dy = (lines.coerceAtLeast(1) * linePx) / 2f
        val squared = radius * radius - dy * dy
        if (squared <= 0f) return 0f
        return 2f * sqrt(squared) - 2f * marginPx
    }

    /** 网格块的总高（严格 = 行数 × 行高）：视口高必须用它，才不会露半行。 */
    fun blockHeightPx(lines: Int, linePx: Float): Float = lines.coerceAtLeast(1) * linePx

    /**
     * 表冠像素增量 -> 行数，余数留到下一次。
     *
     * 终端是**连续滚动、不吸附**（与 M3E 的 `snapFlingBehavior` 相反），
     * 所以这里只把像素累计够一行就走一行，向零取整（不够一行不跳）。
     */
    fun rotaryLines(accumulated: Float, delta: Float, linePx: Float): RotaryStep {
        if (linePx <= 0f) return RotaryStep(0f, 0)
        val total = accumulated + delta
        val lines = (total / linePx).toInt()
        return RotaryStep(total - lines * linePx, lines)
    }
}

/** 表冠滚动的结果：剩余像素 + 这一步该走几行（正 = 向下翻）。 */
data class RotaryStep(val remainder: Float, val lines: Int)
