package com.example.myapplication.presentation.ui.settings

import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.TextUnitType
import androidx.compose.ui.unit.sp

/**
 * B1：行内标题字号/行高随「展开比例」联动。
 *
 * 展开比例 = 行中心离屏心的接近程度：屏心 1（完全展开）、上下缘 0，之间线性。
 * 字号与行高用同一条线性映射（下限 = 行收边的 `edgeScaleMin`），
 * 所以标题相对卡片永远 ≤ 基准比例，不会反向溢出胶囊。
 *
 * 刻意**不用**弦长（`circleFitScale`）算这个比例：48dp 的行居中时弦长比例只有
 * ≈0.968（见 `SettingsMorphTextTest.chordScaleAtCenterIsNotOneWhichIsWhyPositionIsUsed`），
 * 按弦长算屏心标题永远比基准字号小 3%，"展开到屏心"回不到原字号。
 *
 * 这里没有接官方 `transformedHeight` / `SurfaceTransformation` 三件套：那是
 * `docs/DECISIONS-PENDING.md` R2#13 已否决的整表替换（官方 spec 与圆几何无关，
 * 且与既有 `CircleFit` 叠加会双重压缩）；官方 API 的逐字节签名查证记录在
 * `docs/M3E-COMPONENT-MAP.md` §7 与 `docs/QUESTIONS-FOR-PREVIOUS-DEV.md` D1。
 */
object SettingsMorphText {

    /**
     * 展开比例：1 = 屏心（完全展开），0 = 上下缘，之间线性；出界夹取。
     *
     * [rowCenterYPx] 未测量（NaN）或 [screenHeightPx] ≤ 0 时按完全展开处理，
     * 首帧保持基准字号，量到位置后再收敛，与 `CircleFit` 的启动行为一致。
     */
    fun expansionRatio(rowCenterYPx: Float, screenHeightPx: Float): Float {
        if (screenHeightPx <= 0f || rowCenterYPx.isNaN()) return 1f
        val half = screenHeightPx / 2f
        return (1f - kotlin.math.abs(rowCenterYPx - half) / half).coerceIn(0f, 1f)
    }

    /** 字号/行高的缩放系数：屏心 = 1，边缘 = [minScale]，之间线性。 */
    fun textScaleFactor(ratio: Float, minScale: Float): Float {
        val lo = minScale.coerceIn(0.1f, 1f)
        return lo + (1f - lo) * ratio.coerceIn(0f, 1f)
    }

    /**
     * 把展开比例应用到一个标题样式：缩 `fontSize` 与 `lineHeight`（sp 才缩，
     * 未指定的保持未指定）；比例已到 1（屏心）时原样返回，避免无谓的样式拷贝。
     */
    fun morphedTextStyle(
        base: androidx.compose.ui.text.TextStyle,
        rowCenterYPx: Float,
        screenHeightPx: Float,
        minScale: Float,
    ): androidx.compose.ui.text.TextStyle {
        val factor = textScaleFactor(expansionRatio(rowCenterYPx, screenHeightPx), minScale)
        if (factor >= 1f) return base
        return base.copy(
            fontSize = scaled(base.fontSize, factor),
            lineHeight = scaled(base.lineHeight, factor),
        )
    }

    /**
     * 修复②：容器变形飞行中的标题样式连续曲线（纯函数）。
     *
     * p=0 精确等于起点样式（源分区卡的标题），p=1 精确等于终点样式（标题条的静态样式，
     * 与现状逐字段一致）；之间对 fontSize/lineHeight 线性插值，全程有限、无 NaN。
     * 与既有 [morphedTextStyle]（按 morphCenterYPx 键控的滚动联动）**叠加**使用：
     * 滚动联动管列表行，这条曲线只管飞行中的标题条，互不干扰。
     *
     * 弹簧过冲帧（progress > 1）直接夹到终点样式：字号不做"呼吸"，落位回弹只留给
     * 水平位移（见 SettingsTitleSlide）。无法插值的单位（未指定/em）落到终点值 ——
     * 终点拥有最终外观，只有两端同为 sp 才可插。
     */
    fun transitionTextStyle(start: TextStyle, end: TextStyle, progress: Float): TextStyle {
        if (progress <= 0f) return start
        if (progress >= 1f) return end
        return end.copy(
            fontSize = lerpSp(start.fontSize, end.fontSize, progress),
            lineHeight = lerpSp(start.lineHeight, end.lineHeight, progress),
        )
    }

    private fun lerpSp(from: TextUnit, to: TextUnit, progress: Float): TextUnit =
        if (from.type == TextUnitType.Sp && to.type == TextUnitType.Sp) {
            (from.value + (to.value - from.value) * progress).sp
        } else {
            to
        }

    private fun scaled(unit: TextUnit, factor: Float): TextUnit =
        if (unit.type == TextUnitType.Sp) (unit.value * factor).sp else unit
}
