package com.example.myapplication.presentation.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.wear.compose.foundation.CurvedAlignment
import androidx.wear.compose.foundation.CurvedLayout
import androidx.wear.compose.foundation.CurvedModifier
import androidx.wear.compose.foundation.padding
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.curvedText
import com.example.myapplication.presentation.ui.settings.clockPattern
import com.example.myapplication.presentation.ui.settings.rememberClockFormat
import com.example.myapplication.presentation.ui.theme.Wear
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** 弧心角度：0° 为 3 点钟方向、角度顺时针递增，270° 即屏幕正上方。 */
private const val CLOCK_ANCHOR_DEGREES = 270f

/** 时钟可用弧长上限：正上方 ±64°（合计 128°），留足顶部字形余量绝不被圆边裁切。 */
private const val CLOCK_MAX_SWEEP_DEGREES = 128f

/** 时钟走官方弧形字阶 arcMedium，不再对某个字号做乘法缩放。 */

/**
 * 顶部时间：官方 Wear 曲面文字 (CurvedLayout + M3 curvedText)，沿屏幕圆形外缘贴在正上方。
 * 字号/字重/颜色全部取自设计令牌，不做任何硬编码。
 */
/**
 * 自给自足版本：时间状态由时钟自己持有。
 *
 * 之前时间状态放在 ChatScreen 里，每秒变化会让**整棵 ChatScreen 重组**（实测待机时那些 20ms+ 的重帧
 * 几乎都落在秒跳变的瞬间）。把状态下沉到这一个 composable 后，每秒只有时钟自己重组，
 * 列表/底栏/点阵都不会被牵连。
 */
@Composable
fun TopClockBar(modifier: Modifier = Modifier) {
    // 时间制式来自设置页的 CLOCK_FORMAT（24 小时 / 12 小时）：换制式时重新建 formatter，
    // 图案由纯函数 clockPattern 决定（24 小时制与旧实现的 "HH:mm" 逐字相同，升级不变样）。
    val clockFormat = rememberClockFormat()
    val formatter = remember(clockFormat) { SimpleDateFormat(clockPattern(clockFormat), Locale.getDefault()) }
    var timeText by remember { mutableStateOf(formatter.format(Date())) }
    // key 必须是制式而不是 Unit：停在旧 closure 里的循环会一直用旧的 formatter，
    // 换制式后要等这个 composable 重新进入才会变
    LaunchedEffect(clockFormat) {
        while (true) {
            timeText = formatter.format(Date())
            // 对齐到下一个整秒：固定 1000ms 会与系统秒边界漂移，偶发跳秒
            delay(1000L - System.currentTimeMillis() % 1000L)
        }
    }
    TopClockBar(timeText = timeText, modifier = modifier)
}

@Composable
fun TopClockBar(
    timeText: String,
    modifier: Modifier = Modifier
) {
    // CurvedLayout 的 content 是 SubcomposeLayout 的非组合作用域，主题必须在外面读
    val arcStyle = MaterialTheme.typography.arcMedium
    Box(modifier = modifier) {
        // 顶部柔和渐变遮罩（36dp 高）：时钟字形本身占 y 12..46px，28dp 时 0.55 处就已衰减到 0.42，
        // 正文从时钟底下滚过时会和时刻叠字。这里把顶端做够实、边缘全透明渐出，
        // 仍然**不是**一块硬切的黑带（主人明确否过那种样式）。
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(36.dp)
                .align(Alignment.TopCenter)
                .background(
                    Brush.verticalGradient(
                        0f to Wear.Palette.Bg.copy(alpha = 0.94f),
                        0.52f to Wear.Palette.Bg.copy(alpha = 0.72f),
                        0.78f to Wear.Palette.Bg.copy(alpha = 0.25f),
                        1f to Color.Transparent
                    )
                )
        )
        CurvedLayout(
            modifier = Modifier.matchParentSize(),
            anchor = CLOCK_ANCHOR_DEGREES,
            radialAlignment = CurvedAlignment.Radial.Outer
        ) {
            curvedText(
                text = timeText,
                modifier = CurvedModifier.padding(
                    outer = Wear.Space.Xs,
                    inner = 0.dp,
                    before = 0.dp,
                    after = 0.dp
                ),
                maxSweepAngle = CLOCK_MAX_SWEEP_DEGREES,
                // 默认角向（Normal）即为贴合顶缘的 ∩ 弧：两端下垂、中间最高，且字形正立
                // 时钟比行标题暗一档：高对比次色读得清且不过分压暗列表顶部
                color = Wear.Palette.TextSecondary,
                fontSize = arcStyle.fontSize,
                fontWeight = arcStyle.fontWeight
            )
        }
    }
}
