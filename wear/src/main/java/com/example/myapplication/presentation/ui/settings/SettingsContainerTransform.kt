package com.example.myapplication.presentation.ui.settings

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.BoundsTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.SharedTransitionScope.ResizeMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.wear.compose.material3.Card
import androidx.wear.compose.material3.CardDefaults
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.Text
import com.example.myapplication.presentation.ui.scroll.SilkyMotion
import com.example.myapplication.presentation.ui.scroll.circleFitScale

/**
 * 设置页的**容器变形**（Material 3 的 shared-element container transform）。
 *
 * 做法是官方的三层组合，没有自造接口：
 *
 * ```kotlin
 * SharedTransitionLayout {                       // 提供 SharedTransitionScope + 绘制覆盖层
 *     AnimatedContent(route) { r -> ... }        // 提供 AnimatedVisibilityScope，并保留退场的那一页
 *         // 两个页面里同一个 key 的容器各挂一次 sharedBounds(...)
 *     }
 * }
 * ```
 *
 * ## 为什么端点用「弦长宽度」而不是 [com.example.myapplication.presentation.ui.scroll.CircleFit]
 *
 * 共享元素的对齐靠 **lookahead 布局坐标**。`CircleFit` 是用 `graphicsLayer` 缩放出来的，
 * 布局宽度始终是整行的宽度 —— 共享元素拿到的是"没缩过"的边界，而屏幕上看到的是缩过的，
 * 于是动画起点会先跳一下再走。
 *
 * [settingsChordWidth] 把同一个比例（`弦长 / 屏宽`）改成**布局宽度**：画出来的宽度与
 * `CircleFit` 逐像素一致，但布局宽度等于绘制宽度，两端严丝合缝，没有起点跳变，落地也不弹。
 *
 * ## 只在"同一种行"之间变形的理由
 *
 * 第一层的分区卡全是同一种卡，统一改成弦长宽度不会破坏一致性；第二层是导航行与开关行混排，
 * 开关行（`SplitSwitchButton`）仍是整行，所以第二层 → 第三层不接共享元素，只做轻淡入淡出。
 */
internal object SettingsContainerTransform {

    /** 新页面内容的淡入时长。容器自己在飞，内容只轻轻浮上来。 */
    const val ContentFadeMs = 150

    /** 等容器先动起来一点，再让内容出现。 */
    const val ContentFadeDelayMs = 60

    /** 旧页面淡出：短，不拖尾。 */
    const val ContentFadeOutMs = 90

    /**
     * 容器边界的补间：弹簧，落位带一点回弹 —— 谷歌 M3 的默认空间手感，不是我自己配的数。
     *
     * 关掉动效时换成 snap，直接落位（[motionSpec] 是设置页唯一的降级入口）。
     */
    fun bounds(enabled: Boolean): BoundsTransform = BoundsTransform { _, _ ->
        motionSpec(
            enabled,
            spring<Rect>(
                dampingRatio = 0.82f,
                stiffness = Spring.StiffnessMediumLow,
                visibilityThreshold = Rect.VisibilityThreshold,
            ),
        )
    }
}

/**
 * 一次变形所需的两个 scope。
 *
 * `shared` 用来 `rememberSharedContentState` / 挂 `sharedBounds`；
 * `visibility` 是 `AnimatedContentScope`（它实现 `AnimatedVisibilityScope`），
 * 告诉共享元素"我这一份是这一次转场里的哪一边"。
 *
 * 传 `null` 表示"这一页不参与变形"，修饰符会原样返回。
 */
internal class SettingsSharedScope(
    val shared: SharedTransitionScope,
    val visibility: AnimatedVisibilityScope,
)

/** 共享元素的 key：同一个 key 在出、入两页各出现一次才会配对。 */
internal object SettingsSharedKeys {

    /** 分区卡 ↔ 分区页标题条。 */
    fun section(id: SettingsSectionId): String = "settings/section/${id.name}"
}

/**
 * 三层路由的转场宿主。
 *
 * [content] 会为**旧的与新的一页各调用一次**（`AnimatedContent` 在转场期间同时保留两份），
 * 所以 `content` 里不能做"只该做一次"的事（申请阀门、发请求）。
 */
@Composable
internal fun <T> SettingsRouteHost(
    target: T,
    modifier: Modifier = Modifier,
    content: @Composable (target: T, scope: SettingsSharedScope) -> Unit,
) {
    val animated = LocalAnimationsEnabled.current
    SharedTransitionLayout(modifier = modifier) {
        val shared = this
        AnimatedContent(
            targetState = target,
            transitionSpec = {
                val base = if (animated) {
                    fadeIn(tween(durationMillis = SettingsContainerTransform.ContentFadeMs, delayMillis = SettingsContainerTransform.ContentFadeDelayMs))
                        .togetherWith(fadeOut(tween(durationMillis = SettingsContainerTransform.ContentFadeOutMs)))
                } else {
                    EnterTransition.None togetherWith ExitTransition.None
                }
                base
            },
            label = "settings-route",
        ) { state ->
            content(state, SettingsSharedScope(shared, this))
        }
    }
}

/**
 * 给容器挂上共享边界。[scope] 为 null 时原样返回，页面可以单独使用。
 *
 * `resizeMode = RemeasureToBounds`：容器要真的重新测量/重排（内容跟着变），不是把旧内容拉皮尺。
 * 默认的 `scaleToBounds` 会把文字拉伸，在圆屏上看起来像被压扁。
 */
@Composable
internal fun Modifier.settingsSharedContainer(
    scope: SettingsSharedScope?,
    key: String,
): Modifier {
    if (scope == null) return this
    val animated = LocalAnimationsEnabled.current
    val boundsTransform = remember(animated) { SettingsContainerTransform.bounds(animated) }
    return with(scope.shared) {
        this@settingsSharedContainer.sharedBounds(
            sharedContentState = rememberSharedContentState(key),
            animatedVisibilityScope = scope.visibility,
            boundsTransform = boundsTransform,
            resizeMode = ResizeMode.RemeasureToBounds,
        )
    }
}

/**
 * 「弦长宽度」：按元素所在竖直位置把宽度收进圆里，**改的是布局宽度，不是缩放**。
 *
 * 比例算法与 [com.example.myapplication.presentation.ui.scroll.CircleFit] 完全一致
 * （取上边/中线/下边三处弦长的最小值 ÷ 屏宽，再夹到 [minScale]），所以画出来一样宽。
 * 区别只在于：这边宽度就是真实宽度，共享元素因此能对齐。
 *
 * 高度不依赖宽度（行都是单行 + 固定下限），所以量一次就收敛，不会反复抖动。
 */
@Composable
internal fun Modifier.settingsChordWidth(minScale: Float = 0.76f): Modifier {
    val configuration = LocalConfiguration.current
    val density = LocalDensity.current
    val screenWidth = with(density) { configuration.screenWidthDp.dp.toPx() }
    val screenHeight = with(density) { configuration.screenHeightDp.dp.toPx() }

    // 初值取屏心中间：第一帧按整宽测量，量到位置后第二帧收窄，与 CircleFit 的启动行为一致。
    var top by remember { mutableFloatStateOf(screenHeight / 2f - 24f) }
    var height by remember { mutableFloatStateOf(48f) }
    val fraction = circleFitScale(top, top + height, screenWidth, screenHeight, minScale)

    return this
        .fillMaxWidth(fraction)
        .onGloballyPositioned { coordinates ->
            if (coordinates.size.height > 0) {
                top = coordinates.positionInRoot().y
                height = coordinates.size.height.toFloat()
            }
        }
}

/**
 * 分区页 / 详情页顶部的标题条：**容器与第一层那张分区卡完全相同**，[onClick] 非空时可点。
 *
 * 直接复用官方 `Card` 的两个重载（带 `onClick` 的可点版 / 不带的静态版），不再自绘：
 * 自绘要自己补形状、容器色、内边距三件，任一项对不上，共享元素落地那一刻就会露出色差或高差 ——
 * 那正是"变形"最容易穿帮的地方。可点版还白拿官方涟漪与按钮语义。
 *
 * 高度刻意用 `heightIn(min = SettingsLayout.RowMinHeight)` 而**不是** `CardDefaults.Height`：
 * 官方卡片的 `defaultMinSize(64dp)` 在 `heightIn(48dp)` 之内是空操作，真机量到的行高就是 48dp
 * （与 [SettingsNavRow] 同宽同高），照抄 64dp 会让标题条比源卡片高 16dp，落地时往上一弹。
 */
@Composable
internal fun SettingsHeaderCard(
    title: String,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
) {
    val sizing = modifier.fillMaxWidth().heightIn(min = SettingsLayout.RowMinHeight)
    if (onClick == null) {
        Card(modifier = sizing) { SettingsHeaderTitle(title) }
    } else {
        Card(onClick = onClick, modifier = sizing) { SettingsHeaderTitle(title) }
    }
}

/** 标题文字：只做"一行、省略号、垂直居中"，容器与外边距交给官方 `Card`。 */
@Composable
private fun SettingsHeaderTitle(title: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge,
            color = CardDefaults.cardColors().contentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

/**
 * 一行「按弦长收窄并居中」的容器，也是共享元素的挂载点。
 *
 * 收窄交给布局（[settingsChordWidth]），居中交给外层 Box 的 `contentAlignment`：
 * `fillMaxWidth(比例)` 是**从起点收**的，不额外居中整行会左偏（真机上第一版就是这样，
 * 288 宽的卡贴在 x=20，右边缘只到 308）。
 *
 * 共享修饰符挂在收窄后的这一层，于是 `sharedBounds` 量到的边界就是真正画出来的边界。
 */
@Composable
internal fun SettingsFittedRow(
    minScale: Float,
    sharedScope: SettingsSharedScope? = null,
    sharedKey: String? = null,
    content: @Composable () -> Unit,
) {
    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Box(
            modifier = Modifier
                .settingsSharedContainer(if (sharedKey == null) null else sharedScope, sharedKey.orEmpty())
                .settingsChordWidth(minScale),
        ) {
            content()
        }
    }
}

/**
 * 一页顶部的标题条。
 *
 * 不包 [SettingsRowFrame]：标题条是变形的落点，不该再叠一层入场淡入 ——
 * 那会让它在容器落位的同时才浮上来，看起来像"晚了一拍"。边缘淡出同理留给下面的行。
 *
 * [sharedKey] 非空时这一条就是共享元素的落点；第一层那张同名卡是起点。
 * [onBack] 非空时整条可点 —— 它本来就在列表最顶上，点它回去比再找月牙键快。
 */
@Composable
internal fun SettingsHeaderRow(
    title: String,
    motion: SilkyMotion,
    scope: SettingsSharedScope? = null,
    sharedKey: String? = null,
    onBack: (() -> Unit)? = null,
) {
    SettingsFittedRow(
        minScale = motion.edgeScaleMin,
        sharedScope = scope,
        sharedKey = sharedKey,
    ) {
        SettingsHeaderCard(title = title, onClick = onBack)
    }
}
