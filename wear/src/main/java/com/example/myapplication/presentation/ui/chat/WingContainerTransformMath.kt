package com.example.myapplication.presentation.ui.chat

import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.myapplication.presentation.ui.theme.Wear
import kotlin.math.hypot
import kotlin.math.min

/**
 * P-M3E M2：左翼 → 文字输入框 container transform 的纯几何 / 纯插值层（JVM 可单测）。
 *
 * 翼几何常数一一对应 [com.example.myapplication.presentation.ui.BottomInteractiveBlock]
 * 的真实布局：底栏常驻高度 58dp（IdleBlockHeight）+ 底距 18dp → 翼中心 y = H − 47；
 * 翼命中区 44dp（Wear.Size.Touch）、翼中心 x = W/2 − 49dp。
 * 在 192dp（384px）小圆屏上，含 5% expressive 位移过冲时外缘仍 ≤ 93.1dp < 96dp（零裁切）。
 */
object WingContainerTransformMath {

    /** 翼命中区直径 = 形变起始容器直径：44dp。 */
    val WingSizeDp: Dp = Wear.Size.Touch

    /** 翼中心相对屏中线的水平偏移：x = W/2 − 49dp（与 52dp 主键留 1dp 缝，192dp 屏下过冲零裁切）。 */
    val WingCenterOffsetXDp: Dp = 49.dp

    /** 底栏常驻高度（IdleBlockHeight）：翼竖直居中于栏内。 */
    val BarHeightDp: Dp = 58.dp

    /** 底栏底距（ChatScreen.BottomBarBottomInset）：抬到 18dp 避开 192dp 圆屏底部窄弦裁切。 */
    val BottomInsetDp: Dp = 18.dp

    fun wingFitsInsideRoundScreen(
        screenWidth: Dp,
        screenHeight: Dp,
        overshootMultiplier: Float = 1.05f,
    ): Boolean {
        val w = screenWidth.value
        val h = screenHeight.value
        val radius = min(w, h) / 2f
        if (radius <= 0f) return false
        val dx = WingCenterOffsetXDp.value * overshootMultiplier
        val wingCenterY = h - BottomInsetDp.value - BarHeightDp.value / 2f
        val dy = wingCenterY - h / 2f
        val wingRadius = WingSizeDp.value / 2f
        return hypot(dx, dy) + wingRadius <= radius
    }

    /** 图标反缩放倍率：抵消容器缩小，让 15×11dp 键盘图标在退场全过程保持原始尺寸不糊缩。 */
    fun iconCounterScale(containerScale: Float): Float = 1f / containerScale.coerceAtLeast(0.20f)

    /** 形变起始圆角 = 翼半径 22dp。 */
    val StartArcRadiusDp: Dp = WingSizeDp / 2f

    /** 遮罩基线系数：终态遮罩 = Bg × 0.9（与旧弹窗同款观感）。 */
    const val ScrimAlphaFraction = 0.9f

    /**
     * 左翼的屏幕 rect（dp 系）：240dp 屏 = Rect(48,177,92,221)。
     */
    fun wingStartRectDp(w: Dp, h: Dp): Rect {
        val centerX = w / 2f - WingCenterOffsetXDp
        val centerY = h - BottomInsetDp - BarHeightDp / 2f
        val half = WingSizeDp / 2f
        return Rect(
            (centerX - half).value,
            (centerY - half).value,
            (centerX + half).value,
            (centerY + half).value
        )
    }

    /**
     * 容器圆角从翼圆 22dp 连续长到卡片 24dp（Wear.Radius.Card）。
     * 属尺寸通道：scaleSafe 必不过冲，但这里仍按 0..1 夹取保证纯函数自洽。
     */
    fun arcRadiusDp(sizeProgress: Float): Dp {
        val p = sizeProgress.coerceIn(0f, 1f)
        return StartArcRadiusDp + (Wear.Radius.Card - StartArcRadiusDp) * p
    }

    /**
     * 逐帧形变量。内容布局在**最终 rect**，动画期只做 graphicsLayer 变换（不触发 re-layout）：
     * - scale：startSize→endSize 按 sizeProgress 插值（p=0 恰为 startSize/endSize）；
     * - 平移 = (start.center − end.center) × (1 − positionProgress)：p=0 把位于最终 rect 的
     *   内容搬到翼上、p=1 回到布局原位 —— 与"内容位于最终 rect"互补的标准 container-transform 式；
     * - 位置与尺寸双通道独立（位置过冲不拖动尺寸，尺寸滞后不拖动位置）；
     * - 四个 alpha 全部 clamp(0..1)：position 过冲（expressive 空间档允许）不泄漏到颜色上。
     */
    fun morphTransformOf(
        start: Rect,
        end: Rect,
        positionProgress: Float,
        sizeProgress: Float
    ): WingMorphTransform {
        val travel = 1f - positionProgress
        val position = positionProgress.coerceIn(0f, 1f)
        return WingMorphTransform(
            scaleX = scaleComponent(start.width, end.width, sizeProgress),
            scaleY = scaleComponent(start.height, end.height, sizeProgress),
            translationX = (start.center.x - end.center.x) * travel,
            translationY = (start.center.y - end.center.y) * travel,
            contentAlpha = position,
            wingGlyphAlpha = 1f - position,
            scrimAlpha = position * ScrimAlphaFraction,
            borderAlpha = position
        )
    }

    /** 单轴 scale 分量：startSize→endSize 按 sizeProgress 插值；end 为 0 时退化 1（防 NaN 毒化图层）。 */
    private fun scaleComponent(startSize: Float, endSize: Float, sizeProgress: Float): Float {
        if (endSize <= 0f) return 1f
        val startFraction = startSize / endSize
        return startFraction + (1f - startFraction) * sizeProgress
    }
}

/** 一次逐帧形变的全部输出。alpha 值域 0..1（scrim 上限 [WingContainerTransformMath.ScrimAlphaFraction]）。 */
data class WingMorphTransform(
    val scaleX: Float,
    val scaleY: Float,
    val translationX: Float,
    val translationY: Float,
    val contentAlpha: Float,
    val wingGlyphAlpha: Float,
    val scrimAlpha: Float,
    val borderAlpha: Float
)
