package com.example.myapplication.presentation.ui.settings

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableFloatState
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.wear.compose.material3.MaterialTheme
import kotlin.math.abs

/**
 * 设置页的「手势返回」。
 *
 * 三条手势共用一个指针节点，靠**方向互斥**区分，不会互相误触发：
 * - **左滑**（`dx < 0`）任意层级：回到上一层；在第一层就是退出设置页。
 * - **最顶上猛下滑**（`dy > 0`）：只在第一层生效，退出设置页。
 *
 * ## 为什么手写，不用官方 `SwipeToDismissBox`
 *
 * 1. 方向相反。它的锚点在 `BasicSwipeToDismissBox` 里写死成 `Default → 0f`、
 *    `Dismissed → +屏宽 px`，也就是**左边缘起手向右滑**；`swipeableState` 是 `internal`，
 *    外部改不了锚点。这里要的是从右往左。
 * 2. 语义不同。它是"本页被划走、露出背景页"的两态容器，这里是一个三态路由。
 *
 * ## 为什么不用 `NestedScrollConnection`
 *
 * [com.example.myapplication.presentation.ui.scroll.silkyRotary] 内部的 `rotaryScrollable`
 * 会自建 `NestedScrollDispatcher` 往祖先链派发，而且派发前已经 `reverseIfNeeded()` ——
 * **转表冠会被读成"向下拖"**，`source` 两路都是 `UserInput`，无法区分。
 * 指针流里没有表冠，天然干净；顺便还能在起手那一刻准确取到"列表是否在顶部"。
 *
 * ## 为什么全程不消费事件
 *
 * 竖滑要照常交给列表，`ScreenScaffold` 的 overscroll 回弹也要照常拉伸 ——
 * 那层回弹正是"用力下拉"的天然反馈，吃掉事件反而会让列表变僵。
 *
 * 横滑同理不会被任何子控件抢：这一版的官方 `Slider` 其实是**步进器**
 * （`SliderKt` 里没有任何拖动/指针代码，真机上只能点轨道与 ± 按钮），
 * `SplitSwitchButton` 与 `Card` 也只吃点击。所以"左滑"在每一行上都畅通。
 * 真机实测：65dp 的长左滑会返回，20dp 的短左滑不动，点滑杆的 `+` 只调值不返回。
 *
 * 唯一被让出横向拖动的是文本详情页的 `BasicTextField`（单行光标拖动）——
 * 那里长按选择仍然可用，但"横向拖光标"会优先被判成返回，这是刻意的取舍。
 */
@Composable
internal fun Modifier.settingsGestureBack(
    enabled: Boolean,
    /** 起手那一刻当前列表是否已经在顶部；不在顶点就不做下拉退出。 */
    isAtTop: () -> Boolean,
    onBack: () -> Unit,
    /** 下拉进度 0..1，仅用于顶部那个提示箭头；松手后归零。 */
    pullProgress: MutableFloatState,
): Modifier {
    val latestAtTop = rememberUpdatedState(isAtTop)
    val latestBack = rememberUpdatedState(onBack)
    val density = LocalDensity.current

    return this.pointerInput(enabled, density) {
        if (!enabled) return@pointerInput
        val slop = with(density) { SwipeSlop.toPx() }
        val backDistance = with(density) { SwipeBackDistance.toPx() }
        val pullDistance = with(density) { PullBackDistance.toPx() }

        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            // 顶部判定必须在起手时取样：滚动中途 canScrollBackward 会变。
            val startedAtTop = latestAtTop.value()

            var dx = 0f
            var dy = 0f
            var axis = Axis.None
            var releasedAt = down.uptimeMillis
            var shouldBack = false

            try {
                while (true) {
                    val event = awaitPointerEvent(PointerEventPass.Main)
                    val change = event.changes.firstOrNull { it.id == down.id } ?: break
                    if (!change.pressed) {
                        releasedAt = change.uptimeMillis
                        break
                    }
                    dx = change.position.x - down.position.x
                    dy = change.position.y - down.position.y
                    if (axis == Axis.None) {
                        // 先到先锁：锁定后另一轴不再改判，斜滑不会两边同时成立。
                        // 横轴额外要求"还没被消费"——子控件（例如会吃横向拖动的控件）
                        // 先消费了就不该再由这里判成返回。
                        // **纵轴不能加这个判断**：列表在顶部下拉时 overscroll 会消费增量，
                        // 加了下拉退出就永远不会生效。
                        if (abs(dx) > slop && abs(dx) > abs(dy) * AxisBias) {
                            if (!change.isConsumed) axis = Axis.Horizontal
                        } else if (abs(dy) > slop && abs(dy) > abs(dx) * AxisBias) {
                            axis = Axis.Vertical
                        }
                    }
                    if (axis == Axis.Vertical && startedAtTop) {
                        pullProgress.floatValue = (dy / pullDistance).coerceIn(0f, 1f)
                    }
                }

                val elapsed = releasedAt - down.uptimeMillis
                shouldBack = when (axis) {
                    // 左滑：手指往左，dx 为负。
                    Axis.Horizontal -> dx <= -backDistance
                    // 猛下滑：既有足够位移，又够快（慢拖只当普通回弹，不误退）。
                    Axis.Vertical -> startedAtTop && dy >= pullDistance && elapsed <= PullFastWindowMs
                    Axis.None -> false
                }
            } finally {
                // 协程被取消（节点离开组合、key 变化）时也要复位，否则顶部箭头会永久残留。
                pullProgress.floatValue = 0f
            }
            if (shouldBack) latestBack.value()
        }
    }
}

/**
 * 顶部那条"下拉可退出"的提示箭头。
 *
 * 只在 [pullProgress] 大于 0 时出现，透明度跟着进度走；不占布局、不吃点击。
 * 位置刻意贴到圆屏正上方（`top = 10.dp`）：那一带弦长最窄，只放得下一个箭头。
 */
@Composable
internal fun SettingsPullExitHint(pullProgress: MutableFloatState) {
    val progress = pullProgress.floatValue
    if (progress <= 0.01f) return
    val color = MaterialTheme.colorScheme.onSurfaceVariant
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Canvas(
            modifier = Modifier
                .padding(top = 10.dp)
                .size(18.dp)
                .graphicsLayer {
                    alpha = progress
                    scaleX = 0.7f + 0.3f * progress
                    scaleY = 0.7f + 0.3f * progress
                },
        ) {
            val half = size.width * 0.34f
            val cx = size.width / 2f
            val top = size.height * 0.32f
            val bottom = size.height * 0.68f
            val stroke = 2.2.dp.toPx()
            drawLine(
                color = color,
                start = Offset(cx - half, top),
                end = Offset(cx, bottom),
                strokeWidth = stroke,
                cap = StrokeCap.Round,
            )
            drawLine(
                color = color,
                start = Offset(cx + half, top),
                end = Offset(cx, bottom),
                strokeWidth = stroke,
                cap = StrokeCap.Round,
            )
        }
    }
}

/** 手势主轴：一旦锁定就不再改判。 */
private enum class Axis { None, Horizontal, Vertical }

/** 起手多远才开始判方向。与底栏主键同一量级（那里是 22dp）。 */
private val SwipeSlop = 22.dp

/** 左滑要滑过多少才算"返回"。比一次性滑动略长，避免点按时手抖误退。 */
private val SwipeBackDistance = 56.dp

/** 顶部下拉要拉过多少才算"退出"。约 1/3 屏高，够用力才触发。 */
private val PullBackDistance = 64.dp

/** 下拉必须在这么短的时间内完成，否则只当普通回弹。 */
private const val PullFastWindowMs = 400L

/** 横纵比：某一轴要明显压过另一轴才算锁定。 */
private const val AxisBias = 1.4f
