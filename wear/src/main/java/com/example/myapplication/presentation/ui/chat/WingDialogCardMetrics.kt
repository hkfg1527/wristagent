package com.example.myapplication.presentation.ui.chat

import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.myapplication.presentation.ui.metrics.ScreenMetrics

/**
 * TextInputDialog 卡片的官方比例几何（JVM 可单测）。
 *
 * 官方 androidx.wear.compose.material3 1.7.1 的 Dialog 是全屏独立窗口（javap DialogKt 实证：
 * `Dialog(visible, onDismissRequest, modifier, properties, content)`，自带 fade/scale 进出场
 * 与 SwipeToDismissBox），容纳不了左翼 container transform 的自绘宿主 —— 因此按官方
 * 默认比例语义（javap PaddingDefaults / AlertDialogDefaults 实证）重排自绘卡片：
 * - 水平边距 = 屏宽 × 5.2%（`horizontalContentPaddingPercentage = 5.2f`）；
 * - 垂直边距 = 屏高 × 10%（`verticalContentPaddingPercentage = 10.0f`）；
 * - 内容组间距 = spacedBy(4.dp)（`AlertDialogDefaults.VerticalArrangement`）。
 *
 * 单位约定：入参出参都是 dp 系，卡片 rect 随屏尺寸纯比例推导，绝不写死尺寸。
 */
object WingDialogCardMetrics {

    /**
     * 水平边距占屏宽百分比（1.7.1 javap：PaddingDefaults.horizontalContentPaddingPercentage）。
     *
     * 数值本体收在 [ScreenMetrics]（容器变形与输入卡必须同一份比例），这里只做 dp 系包装。
     */
    const val HorizontalMarginPercent = ScreenMetrics.DialogHorizontalMarginPercent

    /** 垂直边距占屏高百分比（1.7.1 javap：PaddingDefaults.verticalContentPaddingPercentage）。 */
    const val VerticalMarginPercent = ScreenMetrics.DialogVerticalMarginPercent

    /** 单侧水平边距：屏宽 × 5.2%。 */
    fun horizontalMarginDp(screenWidth: Dp): Dp = screenWidth * (HorizontalMarginPercent / 100f)

    /** 单侧垂直边距：屏高 × 10%。 */
    fun verticalMarginDp(screenHeight: Dp): Dp = screenHeight * (VerticalMarginPercent / 100f)

    /** 卡片宽：屏宽减去两侧官方水平边距。 */
    fun cardWidthDp(screenWidth: Dp): Dp = screenWidth - horizontalMarginDp(screenWidth) * 2f

    /** 卡片高：屏高减去上下官方垂直边距。 */
    fun cardHeightDp(screenHeight: Dp): Dp = screenHeight - verticalMarginDp(screenHeight) * 2f

    /** 卡片在屏幕上的预估最终 rect（dp 系），首帧无需等待 onGloballyPositioned 即可直接定位。 */
    fun cardRectDp(screenWidth: Dp, screenHeight: Dp): Rect {
        val mx = horizontalMarginDp(screenWidth).value
        val my = verticalMarginDp(screenHeight).value
        return Rect(mx, my, screenWidth.value - mx, screenHeight.value - my)
    }
}
