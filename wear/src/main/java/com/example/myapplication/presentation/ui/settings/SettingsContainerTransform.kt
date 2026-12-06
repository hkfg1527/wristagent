package com.example.myapplication.presentation.ui.settings

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.BoundsTransform
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.SharedTransitionScope.ResizeMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.wear.compose.material3.Card
import androidx.wear.compose.material3.CardDefaults
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.Text
import com.example.myapplication.presentation.ui.scroll.SilkyMotion
import com.example.myapplication.presentation.ui.scroll.circleFitScale
import kotlin.math.roundToInt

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
 *
 * ## R1-3 转正（0.0.0.299 起，不再是"可抛弃"的预览）
 *
 * 1. **返回方向连续性**：第二层 ↔ 第三层之间没有共享元素对，原来进出两个方向都是同一段
 *    淡入淡出，返回没有"回到上一层"的方向感。现在 [SettingsRouteHost] 按路由深度区分方向：
 *    进详情从下方浮入，返回从上方落回，互为镜像（[routeMotion]）；有共享元素对的层间
 *    保持纯淡入淡出 —— 整页位移会与 `sharedBounds` 的 morph 叠加打架。
 * 2. **关动效必退化**：`animationsEnabled=false` 时 [SettingsRouteHost] 的 Enter/Exit 全置
 *    `None`（AnimatedContent 不再保留两份内容做动画），且 [settingsSharedContainer] 不再注册
 *    共享键、不挂 `sharedBounds` —— 两者缺一不可，否则残留的注册键会让下一次转场闪烁。
 *    结果就是与 0.0.0.298 一致的直接切换。
 */
internal object SettingsContainerTransform {

    /** 新页面内容的淡入时长。容器自己在飞，内容只轻轻浮上来。 */
    const val ContentFadeMs = 150

    /** 等容器先动起来一点，再让内容出现。 */
    const val ContentFadeDelayMs = 60

    /** 旧页面淡出：短，不拖尾。 */
    const val ContentFadeOutMs = 90

    /** 容器边界与标题滑行共用的弹簧参数：官方 M3 默认空间手感（0.82 阻尼），允许少量过冲。 */
    private const val MorphDampingRatio = 0.82f
    private const val MorphStiffness = Spring.StiffnessMediumLow

    /**
     * 容器边界的补间：弹簧，落位带一点回弹 —— 谷歌 M3 的默认空间手感，不是我自己配的数。
     *
     * 关掉动效时换成 snap，直接落位（[motionSpec] 是设置页唯一的降级入口）。
     */
    fun bounds(enabled: Boolean): BoundsTransform = BoundsTransform { _, _ ->
        motionSpec(
            enabled,
            spring<Rect>(
                dampingRatio = MorphDampingRatio,
                stiffness = MorphStiffness,
                visibilityThreshold = Rect.VisibilityThreshold,
            ),
        )
    }

    /** 标题滑行进度的弹簧：与 [bounds] 的边界弹簧同参 —— 文字与容器同一条飞行轨迹。 */
    fun titleSlideSpring(): SpringSpec<Float> = spring(
        dampingRatio = MorphDampingRatio,
        stiffness = MorphStiffness,
    )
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

/** 三层路由的深度，供 [routeMotion] 判方向。 */
internal object SettingsRouteDepth {
    const val Sections = 0
    const val Section = 1
    const val Detail = 2
}

/** 层间动效的类型。 */
internal enum class SettingsRouteMotion {
    /** 两页之间有共享元素（分区卡 ↔ 分区标题条）：只淡入淡出，避免整页位移与 morph 叠加。 */
    Shared,

    /** 向更深层前进（…→ 详情页）：新页从下方浮入。 */
    Forward,

    /** 返回上一层（详情页 → …）：新页从上方落回，与前进互为镜像。 */
    Backward,
}

/**
 * 由一对路由深度决定层间动效。**任一侧是详情页**才给方向感（那一段没有共享元素，
 * 方向感就是连续性的全部来源）；其余层间有共享元素对，保持淡入淡出。
 * 纯函数，见 [SettingsMorphTextTest] 同目录的路由判定测试。
 */
internal fun routeMotion(fromDepth: Int, toDepth: Int): SettingsRouteMotion =
    if (fromDepth == SettingsRouteDepth.Detail || toDepth == SettingsRouteDepth.Detail) {
        if (toDepth > fromDepth) SettingsRouteMotion.Forward else SettingsRouteMotion.Backward
    } else {
        SettingsRouteMotion.Shared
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
    /** 由路由对（出发页, 目标页）决定层间动效；缺省一律淡入淡出。 */
    motionOf: (T, T) -> SettingsRouteMotion = { _, _ -> SettingsRouteMotion.Shared },
    content: @Composable (target: T, scope: SettingsSharedScope) -> Unit,
) {
    val animated = LocalAnimationsEnabled.current
    SharedTransitionLayout(modifier = modifier) {
        val shared = this
        AnimatedContent(
            targetState = target,
            transitionSpec = {
                when {
                    // R1-3 降级依据：关掉动效必须退化为「直接切换」。Enter/Exit 全置 None 后
                    // AnimatedContent 不再保留两份内容做动画；配套地 settingsSharedContainer
                    // 也不再注册共享键（见其注释）—— 两处必须同时成立，否则残留的注册键
                    // 会在下一次转场闪烁。
                    !animated -> EnterTransition.None togetherWith ExitTransition.None

                    motionOf(initialState, targetState) == SettingsRouteMotion.Forward ->
                        (
                            fadeIn(
                                tween(
                                    durationMillis = SettingsContainerTransform.ContentFadeMs,
                                    delayMillis = SettingsContainerTransform.ContentFadeDelayMs,
                                ),
                            ) + slideInVertically(
                                tween(durationMillis = SettingsContainerTransform.ContentFadeMs),
                                initialOffsetY = { it / RouteSlideDivisor },
                            )
                            ).togetherWith(fadeOut(tween(durationMillis = SettingsContainerTransform.ContentFadeOutMs)))

                    motionOf(initialState, targetState) == SettingsRouteMotion.Backward ->
                        (
                            fadeIn(
                                tween(
                                    durationMillis = SettingsContainerTransform.ContentFadeMs,
                                    delayMillis = SettingsContainerTransform.ContentFadeDelayMs,
                                ),
                            ) + slideInVertically(
                                tween(durationMillis = SettingsContainerTransform.ContentFadeMs),
                                initialOffsetY = { -it / RouteSlideDivisor },
                            )
                            ).togetherWith(fadeOut(tween(durationMillis = SettingsContainerTransform.ContentFadeOutMs)))

                    else ->
                        fadeIn(
                            tween(
                                durationMillis = SettingsContainerTransform.ContentFadeMs,
                                delayMillis = SettingsContainerTransform.ContentFadeDelayMs,
                            ),
                        ).togetherWith(fadeOut(tween(durationMillis = SettingsContainerTransform.ContentFadeOutMs)))
                }
            },
            label = "settings-route",
        ) { state ->
            content(state, SettingsSharedScope(shared, this))
        }
    }
}

/** 前进/返回时的整页竖直位移 = 页高的 1/8（384px 屏上是 48px，浮入感而不喧宾）。 */
private const val RouteSlideDivisor = 8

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
    // R1-3 降级依据：关掉动效时不注册共享键、不挂 sharedBounds。sharedBounds 挂上就会
    // 在 SharedTransitionLayout 里登记 key，若残留到下一次转场会出现一帧旧边界的闪烁；
    // 与 SettingsRouteHost 的 Enter/Exit=None 配合，关掉动效 = 与 0.0.0.298 一致的直接切换。
    if (!animated) return this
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
 * 标题条是否参与容器变形（纯函数，便于单测）。
 * R1-3：无共享 scope 或关动效时必须走静态路径 —— 与 settingsSharedContainer 不注册
 * 共享键同一处约束，静态渲染逐字段等于改动前。测试见 SettingsTitleSlideTest。
 */
internal fun headerMorphActive(hasSharedScope: Boolean, animationsEnabled: Boolean): Boolean =
    hasSharedScope && animationsEnabled

/**
 * 标题条参与变形时的连续插值输入（修复①②）：[SettingsHeaderRow] 在组合期算好，
 * [SettingsHeaderCard] 只消费，不自己读转场状态 —— 可替换、易测。
 */
internal class SettingsHeaderMorph(
    /** 转场进度：0 = 变形开始（与源卡片对齐），1 = 落位；弹簧过冲帧允许 > 1。 */
    val progress: Float,
    /** 源卡片（变形起点）的标题样式，p=0 端点与之逐字段一致。 */
    val startStyle: TextStyle,
)

/**
 * 修复①的滑行几何（纯函数）：标题按 Start 排版后，从 Start 滑到 Center 的水平偏移量。
 * 容器无界/非正、文本宽度非有限时退回 0 —— Start 与 Center 的渲染本就一致，无位移可加。
 */
internal object SettingsTitleSlide {
    fun startToCenterOffsetPx(containerWidthPx: Float, textWidthPx: Float, progress: Float): Float {
        if (!containerWidthPx.isFinite() || containerWidthPx <= 0f || !textWidthPx.isFinite()) return 0f
        val text = textWidthPx.coerceIn(0f, containerWidthPx)
        return (containerWidthPx - text) / 2f * progress
    }
}

/**
 * 修复①：标题文本沿飞行轨迹从 Start 对齐位置惯性滑动到 Center。
 *
 * 文本按 Start 排版，再按转场进度向中心平移 [SettingsTitleSlide.startToCenterOffsetPx]·进度
 * —— 「对齐切换」被连续插值取代：p=1 时位移量恰为居中偏移，与 `textAlign=Center` 的渲染
 * 逐像素一致，因此"到达后切换对齐"这件事根本不存在，没有可跳变的布局切换。
 * 过冲帧（progress > 1）允许略过中心再被弹簧拉回（与边界弹簧同参，见 titleSlideSpring）。
 */
internal fun Modifier.settingsTitleSlide(progress: Float): Modifier = layout { measurable, constraints ->
    if (!constraints.hasBoundedWidth) {
        // 防御分支：无界宽度下无所谓 Start→Center（两者渲染一致），原样量放。
        val unbounded = measurable.measure(constraints)
        return@layout layout(unbounded.width, unbounded.height) { unbounded.place(0, 0) }
    }
    val placeable = measurable.measure(constraints.copy(minWidth = 0))
    val x = SettingsTitleSlide.startToCenterOffsetPx(
        containerWidthPx = constraints.maxWidth.toFloat(),
        textWidthPx = placeable.width.toFloat(),
        progress = progress,
    )
    layout(constraints.maxWidth, placeable.height) {
        placeable.place(x.roundToInt(), 0)
    }
}

/**
 * 共享元素落点的转场进度（修复①②的驱动源）：由 AnimatedVisibilityScope 自带的
 * EnterExit 转场驱动，0→1 与容器飞行的边界弹簧同参。关动效时调用方不会走到这里
 * （见 [headerMorphActive]），静态路径不注册任何进度动画。
 */
@Composable
private fun rememberHeaderMorphProgress(scope: SettingsSharedScope): Float {
    val progress = scope.visibility.transition.animateFloat(
        transitionSpec = { SettingsContainerTransform.titleSlideSpring() },
        targetValueByState = { state -> if (state == EnterExitState.Visible) 1f else 0f },
        label = "settings-header-morph",
    )
    return progress.value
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
 *
 * [light] = 轻量标题栏（修复③）：无卡片表面，直接坐在页面背景上 —— 详情子页的标题不再是
 * 与内容卡争重量的最重一块，视觉权重让给内容区。高度仍守住 `RowMinHeight` 下限
 * （R3：所有行高 ≥ 48dp，标题栏也是可点行）。
 *
 * [morph] 非空 = 参与容器变形：标题样式与水平对齐随转场进度连续插值（修复①②）。
 */
/**
 * 二级页标题卡变形时的轻量化纯数学：
 * - 转场进度 p=0（刚从分区卡抬起）保留完整卡片底与 48dp 高；
 * - 随着 p->1 落定为轻量居中标题：背景渐淡至透明、最小高度缩到 32dp、内边距收窄，
 *   降低二级菜单顶部重心，把视觉焦点让给下面的设置条目。
 */
internal object SettingsHeaderMorphMath {
    fun containerAlpha(progress: Float): Float = 1f - progress.coerceIn(0f, 1f)

    fun visualHeightDp(progress: Float, startDp: Float = 48f, endDp: Float = 32f): Float {
        val p = progress.coerceIn(0f, 1f)
        return startDp + (endDp - startDp) * p
    }

    fun verticalPaddingDp(progress: Float, startDp: Float = 12f, endDp: Float = 4f): Float {
        val p = progress.coerceIn(0f, 1f)
        return startDp + (endDp - startDp) * p
    }
}

@Composable
internal fun SettingsHeaderCard(
    title: String,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    light: Boolean = false,
    morph: SettingsHeaderMorph? = null,
) {
    val visualHeight = morph?.let { SettingsHeaderMorphMath.visualHeightDp(it.progress).dp }
        ?: if (light) 34.dp else SettingsLayout.RowMinHeight
    val sizing = modifier.fillMaxWidth().heightIn(min = visualHeight)
    if (light) {
        Box(
            modifier = sizing.then(
                if (onClick == null) Modifier else Modifier.clickable(role = Role.Button, onClick = onClick),
            ),
            contentAlignment = Alignment.Center,
        ) {
            SettingsHeaderTitle(title, morph)
        }
    } else if (morph != null) {
        val bgAlpha = SettingsHeaderMorphMath.containerAlpha(morph.progress)
        val vPad = SettingsHeaderMorphMath.verticalPaddingDp(morph.progress).dp
        val colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = bgAlpha)
        )
        val padding = PaddingValues(horizontal = 12.dp, vertical = vPad)
        if (onClick == null) {
            Card(modifier = sizing, colors = colors, contentPadding = padding) {
                SettingsHeaderTitle(title, morph)
            }
        } else {
            Card(onClick = onClick, modifier = sizing, colors = colors, contentPadding = padding) {
                SettingsHeaderTitle(title, morph)
            }
        }
    } else if (onClick == null) {
        Card(modifier = sizing) { SettingsHeaderTitle(title, morph) }
    } else {
        Card(onClick = onClick, modifier = sizing) { SettingsHeaderTitle(title, morph) }
    }
}

/**
 * 标题文字：一行、超长省略、水平居中。
 *
 * 参与变形时（[morph] 非空）：样式走 [SettingsMorphText.transitionTextStyle] 的连续曲线
 * （终点收缩为更轻的 bodyMedium 15sp），水平对齐交给 [settingsTitleSlide] 的位移插值。
 */
@Composable
private fun SettingsHeaderTitle(title: String, morph: SettingsHeaderMorph? = null) {
    val endStyle = if (morph != null) MaterialTheme.typography.bodyMedium else MaterialTheme.typography.bodyLarge
    val style = morph
        ?.let { SettingsMorphText.transitionTextStyle(it.startStyle, endStyle, it.progress) }
        ?: endStyle
    if (morph == null) {
        Text(
            text = title,
            style = style,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
    } else {
        Text(
            text = title,
            style = style,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.fillMaxWidth().settingsTitleSlide(morph.progress),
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
 *
 * [startStyle] 非空 = 标题参与容器变形（修复①②）：转场期间样式与对齐按
 * [headerMorphActive] 判定后连续插值，落位回到静态外观。非共享落点（详情子页）
 * 不传即走静态路径，同时自动获得轻量标题栏（[SettingsHeaderCard] 的 light）。
 */
@Composable
internal fun SettingsHeaderRow(
    title: String,
    motion: SilkyMotion,
    scope: SettingsSharedScope? = null,
    sharedKey: String? = null,
    onBack: (() -> Unit)? = null,
    startStyle: TextStyle? = null,
) {
    val animated = LocalAnimationsEnabled.current
    val morph = if (startStyle != null && headerMorphActive(scope != null, animated)) {
        SettingsHeaderMorph(
            progress = rememberHeaderMorphProgress(scope!!),
            startStyle = startStyle,
        )
    } else {
        null
    }
    SettingsFittedRow(
        minScale = motion.edgeScaleMin,
        sharedScope = scope,
        sharedKey = sharedKey,
    ) {
        SettingsHeaderCard(
            title = title,
            onClick = onBack,
            light = sharedKey == null,
            morph = morph,
        )
    }
}
