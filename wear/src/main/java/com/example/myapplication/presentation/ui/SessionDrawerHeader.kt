package com.example.myapplication.presentation.ui

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.myapplication.presentation.ui.chat.WingMenuTransformMath
import com.example.myapplication.presentation.ui.settings.SettingsType
import com.example.myapplication.presentation.ui.theme.Wear
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.sqrt

/**
 * 抽屉标题栏的排版判据（纯运算，不碰 Compose）。
 *
 * 字号只有一个来源：[SettingsType]（设置页窄屏 13.5sp / 宽屏 15.5sp）。旧实现把字号钉成
 * 14/16sp 两档，又给子页单开 12sp 第三档 —— 同一个标题在两页上大小不同，且 192dp 真表上
 * 左侧标题中心偏离屏心 31dp（居中的其实是"剩余宽度"，不是屏宽）。
 *
 * 居中靠结构而不是靠对齐方式：标题的可排版宽度恒等于「屏宽 − 左右各一颗 44dp 触控键」，
 * 两颗键各自让出等宽的一道之后，"在剩余宽度里居中"与"在整屏宽度里居中"是同一件事，
 * 标题也不会压到键的矩形上。192dp 上「模型与会话管理」7 个汉字 × 13.5sp ≈ 94.5dp，
 * 进 104dp 的带里还余 9.5dp —— 不需要缩小字号也能整条显示。
 */
object SessionDrawerHeader {

    /** 标题行高度：与一颗 44dp 触控键同高，键与标题共用同一条垂直中心线。 */
    val HeaderHeightDp: Dp = Wear.Size.Touch

    /**
     * 标题左右留白：各让出一颗 44dp 触控键。
     *
     * 为什么正好是触控键宽：右侧永远有一颗关闭键，子页左侧还有返回键；把标题收窄到
     * 「两颗键之间」之后，居中与不压键是同一条约束的两个结果，不必再为子页单独算一套内边距。
     */
    val TitleSideInsetDp: Dp = Wear.Size.Touch

    /** 窄屏顶距：抽屉首行与圆屏上缘之间的呼吸（沿用旧紧凑档）。 */
    val CompactTopPaddingDp: Dp = 6.dp

    /** 宽屏顶距：旧舒适档。 */
    val WideTopPaddingDp: Dp = 12.dp

    /** 键中心到圆边必须留出的余量：贴边会让图标落在圆外。 */
    private const val CircleMarginDp = 4f

    private fun isCompact(screenWidthDp: Float): Boolean =
        screenWidthDp > 0f && screenWidthDp < WingMenuTransformMath.CompactPageWidthThreshold

    /** 标题行上方的留白：窄屏 6dp、其余 12dp。 */
    fun topPaddingDp(screenWidthDp: Float): Dp =
        if (isCompact(screenWidthDp)) CompactTopPaddingDp else WideTopPaddingDp

    /** 标题字号：直接取设置页档位，抽屉不再持有自己的数字。 */
    fun titleFontSizeSp(screenWidthDp: Float): Float =
        SettingsType.forWidth(screenWidthDp).titleSp

    /** 标题行高：同上（窄屏 17sp / 宽屏 20sp）。 */
    fun titleLineHeightSp(screenWidthDp: Float): Float =
        SettingsType.forWidth(screenWidthDp).titleLineHeightSp

    /** 标题可排版宽度 = 屏宽 − 左右各一颗 44dp 触控键。 */
    fun titleAvailableWidthDp(screenWidthDp: Float): Float =
        screenWidthDp - 2f * TitleSideInsetDp.value

    /**
     * 44dp 触控键的水平内缩。
     *
     * 圆屏的右上角在圆外：键的热区可以贴住标题行，图标却必须留在圆内，否则真机上根本看不见
     * （240dp 圆屏按 12dp 内缩算，图标中心离圆心 121.6dp > 半径 120dp）。这里按圆边几何反解：
     * 键中心到圆心保留 [CircleMarginDp] 余量，再向上取整到整 dp。
     * 结果：192dp → 13dp，240dp → 21dp。
     */
    fun keyInsetDp(screenWidthDp: Float): Dp {
        if (screenWidthDp <= 0f) return Wear.Space.Sm
        val radius = screenWidthDp / 2f
        val keyRadius = Wear.Size.Touch.value / 2f
        val headerCenterY = topPaddingDp(screenWidthDp).value + keyRadius
        val dy = headerCenterY - radius
        val limit = radius - CircleMarginDp
        val maxDx = sqrt(max(0f, limit * limit - dy * dy))
        val inset = radius - maxDx - keyRadius
        return ceil(inset).coerceAtLeast(0f).dp
    }
}
