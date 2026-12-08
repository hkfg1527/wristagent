package com.example.myapplication.presentation.ui.settings

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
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
import kotlin.math.roundToInt

/**
 * 设置页的 60fps 单胶囊容器变形与路由转场宿主。
 *
 * 摒弃旧版 `SharedTransitionLayout` / `ResizeMode.RemeasureToBounds` / `settingsChordWidth`
 * 引发的每帧重排与双文本叠层残影：
 * - 分区列表 ↔ 分区页：只由被点击的那一颗胶囊按钮在独立 GPU 覆盖层里平滑缩小至紧贴居中标题文字
 *   的圆角胶囊框（带可见容器底色与边框环）并平稳升至顶部标题栏；全程由 `graphicsLayer` 与
 *   `drawBehind` 驱动，零每帧 relayout、无超调（`dampingRatio = 1f`）、遵守 [LocalAnimationsEnabled]；
 * - 分区页 ↔ 详情页：沿用方向对称的轻位移淡入淡出（[routeMotion]）。
 */
internal object SettingsContainerTransform {

    const val ContentFadeMs = 150
    const val ContentFadeDelayMs = 50
    const val ContentFadeOutMs = 90

    /** 无超调（critically damped）：禁止过冲回弹引起缩放抖动。 */
    private const val MorphDampingRatio = 1f
    private const val MorphStiffness = Spring.StiffnessMediumLow

    fun pillMorphSpring(): SpringSpec<Float> = spring(
        dampingRatio = MorphDampingRatio,
        stiffness = MorphStiffness,
    )

    fun titleSlideSpring(): SpringSpec<Float> = pillMorphSpring()
}

/** 三层路由的深度，供 [routeMotion] 判方向。 */
internal object SettingsRouteDepth {
    const val Sections = 0
    const val Section = 1
    const val Detail = 2
}

/** 层间动效的类型。 */
internal enum class SettingsRouteMotion {
    Shared,
    Forward,
    Backward,
}

internal fun routeMotion(fromDepth: Int, toDepth: Int): SettingsRouteMotion =
    if (fromDepth == SettingsRouteDepth.Detail || toDepth == SettingsRouteDepth.Detail) {
        if (toDepth > fromDepth) SettingsRouteMotion.Forward else SettingsRouteMotion.Backward
    } else {
        SettingsRouteMotion.Shared
    }

/** 单胶囊变形的起点快照：由被点击的分区按钮在根坐标系中采集。 */
internal class PillMorphOrigin(
    val sectionId: SettingsSectionId,
    val title: String,
    val boundsInRoot: Rect,
    val accentColor: Color,
    val containerColor: Color,
    val startStyle: TextStyle,
)

/**
 * 单胶囊变形运行时状态，供 [SettingsRouteHost]、[M3ESectionsPage]、[M3ESectionPage] 共享协调：
 * 确保飞行期间源卡片与目标静态胶囊均抑制绘制，画面里始终只有这一个胶囊（零双文本残影）。
 */
internal class PillMorphController {
    var activeSectionId by mutableStateOf<SettingsSectionId?>(null)
    var isMorphing by mutableStateOf(false)
    var targetPillCenter by mutableStateOf<Offset?>(null)
}

/**
 * 60fps 三层路由宿主的转场容器（无 `SharedTransitionLayout`、无每帧 relayout）。
 */
@Composable
internal fun <T> SettingsRouteHost(
    target: T,
    modifier: Modifier = Modifier,
    motionOf: (T, T) -> SettingsRouteMotion = { _, _ -> SettingsRouteMotion.Shared },
    pillOrigin: PillMorphOrigin? = null,
    sectionIdOf: (T) -> SettingsSectionId? = { null },
    isSectionsRoot: (T) -> Boolean = { false },
    pillController: PillMorphController = remember { PillMorphController() },
    content: @Composable (target: T) -> Unit,
) {
    val animated = LocalAnimationsEnabled.current
    val density = LocalDensity.current
    val configuration = LocalConfiguration.current
    val screenWidthPx = with(density) { configuration.screenWidthDp.dp.toPx() }
    val topFallbackYPx = with(density) { 46.dp.toPx() }

    val progress = remember { Animatable(1f) }
    var previousTarget by remember { mutableStateOf(target) }
    var forwardMorph by remember { mutableStateOf(true) }
    var runningOrigin by remember { mutableStateOf<PillMorphOrigin?>(null) }

    LaunchedEffect(target, animated) {
        val from = previousTarget
        previousTarget = target
        val toSection = sectionIdOf(target)
        val fromSection = sectionIdOf(from)
        val enteringSection = isSectionsRoot(from) && toSection != null
        val returningSections = fromSection != null && isSectionsRoot(target)
        val origin = pillOrigin?.takeIf {
            (it.sectionId == toSection || it.sectionId == fromSection) && !it.boundsInRoot.isEmpty
        }

        if (animated && origin != null && (enteringSection || returningSections)) {
            runningOrigin = origin
            forwardMorph = enteringSection
            pillController.activeSectionId = origin.sectionId
            pillController.isMorphing = true
            progress.snapTo(if (enteringSection) 0f else 1f)
            progress.animateTo(
                targetValue = if (enteringSection) 1f else 0f,
                animationSpec = SettingsContainerTransform.pillMorphSpring(),
            )
            pillController.isMorphing = false
            pillController.activeSectionId = null
            runningOrigin = null
        } else {
            pillController.isMorphing = false
            pillController.activeSectionId = null
            runningOrigin = null
            progress.snapTo(1f)
        }
    }

    Box(modifier = modifier) {
        AnimatedContent(
            targetState = target,
            transitionSpec = {
                when {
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
            content(state)
        }

        val activeOrigin = runningOrigin
        if (pillController.isMorphing && activeOrigin != null) {
            SinglePillMorphOverlay(
                origin = activeOrigin,
                progress = progress.value,
                targetCenter = pillController.targetPillCenter ?: Offset(screenWidthPx / 2f, topFallbackYPx),
            )
        }
    }
}

/**
 * 60fps GPU 驱动的单胶囊覆盖层：
 * - 胶囊底色与边框通过 `drawBehind` 直接绘制在 GPU 画布上（零每帧 relayout）；
 * - 单一标题 `Text` 仅在首次文本排版后通过 `graphicsLayer { translationX; translationY }` 移动，
 *   全过程无任何第二份文字出现。
 */
@Composable
private fun SinglePillMorphOverlay(
    origin: PillMorphOrigin,
    progress: Float,
    targetCenter: Offset,
) {
    val density = LocalDensity.current
    val horizontalPadPx = with(density) { 28.dp.toPx() }
    val strokePx = with(density) { 1.5.dp.toPx() }
    val originHeightDp = with(density) { origin.boundsInRoot.height.toDp().value }.coerceAtLeast(36f)
    val startTextOffsetPx = with(density) { 54.dp.toPx() }
    val endStyle = MaterialTheme.typography.bodyMedium
    val style = SettingsMorphText.transitionTextStyle(origin.startStyle, endStyle, progress)

    var textWidthPx by remember(origin.title) { mutableFloatStateOf(0f) }
    val defaultLineHeightPx = with(density) { 20.dp.toPx() }
    var textHeightPx by remember(origin.title) { mutableFloatStateOf(defaultLineHeightPx) }

    val p = progress.coerceIn(0f, 1f)
    val wrappedWidthPx = if (textWidthPx > 0f) {
        (textWidthPx + horizontalPadPx).coerceIn(with(density) { 88.dp.toPx() }, origin.boundsInRoot.width)
    } else {
        origin.boundsInRoot.width * 0.55f
    }

    val currentW = PillHeaderMorphMath.boxWidthPx(origin.boundsInRoot.width, wrappedWidthPx, p)
    val currentH = with(density) {
        PillHeaderMorphMath.boxHeightDp(p, startDp = originHeightDp, endDp = 36f).dp.toPx()
    }
    val centerX = origin.boundsInRoot.center.x + (targetCenter.x - origin.boundsInRoot.center.x) * p
    val centerY = origin.boundsInRoot.center.y + (targetCenter.y - origin.boundsInRoot.center.y) * p
    val bgColor = origin.containerColor.copy(alpha = SettingsHeaderMorphMath.containerAlpha(p))
    val borderColor = origin.accentColor.copy(alpha = SettingsHeaderMorphMath.borderAlpha(p))

    Box(
        modifier = Modifier
            .fillMaxSize()
            .drawBehind {
                val left = centerX - currentW / 2f
                val top = centerY - currentH / 2f
                val radius = CornerRadius(currentH / 2f, currentH / 2f)
                drawRoundRect(
                    color = bgColor,
                    topLeft = Offset(left, top),
                    size = Size(currentW, currentH),
                    cornerRadius = radius,
                )
                drawRoundRect(
                    color = borderColor,
                    topLeft = Offset(left, top),
                    size = Size(currentW, currentH),
                    cornerRadius = radius,
                    style = Stroke(width = strokePx),
                )
            },
    ) {
        Text(
            text = origin.title,
            style = style,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            onTextLayout = { result ->
                textWidthPx = result.size.width.toFloat()
                textHeightPx = result.size.height.toFloat()
            },
            modifier = Modifier
                .graphicsLayer {
                    val startX = origin.boundsInRoot.left + startTextOffsetPx
                    val endX = centerX - textWidthPx / 2f
                    translationX = startX + (endX - startX) * p
                    translationY = centerY - textHeightPx / 2f
                },
        )
    }
}

private const val RouteSlideDivisor = 8

/**
 * 标题条是否参与容器变形（纯函数，保留 R1-3 降级契约供 [SettingsTitleSlideTest] 验证）。
 */
internal fun headerMorphActive(hasSharedScope: Boolean, animationsEnabled: Boolean): Boolean =
    hasSharedScope && animationsEnabled

internal class SettingsHeaderMorph(
    val progress: Float,
    val startStyle: TextStyle,
)

/**
 * 标题滑行几何（纯函数，保留 [SettingsTitleSlideTest] 契约）。
 */
internal object SettingsTitleSlide {
    fun startToCenterOffsetPx(containerWidthPx: Float, textWidthPx: Float, progress: Float): Float {
        if (!containerWidthPx.isFinite() || containerWidthPx <= 0f || !textWidthPx.isFinite()) return 0f
        val text = textWidthPx.coerceIn(0f, containerWidthPx)
        return (containerWidthPx - text) / 2f * progress
    }
}

internal fun Modifier.settingsTitleSlide(progress: Float): Modifier = layout { measurable, constraints ->
    if (!constraints.hasBoundedWidth) {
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
 * 二级页标题胶囊变形纯数学：
 * - `containerAlpha(1f) = 0.78f`（>= 0.70f，落定后保留清晰高对比底色，永不透明消失）；
 * - `borderAlpha(1f) = 0.80f`（>= 0.65f，落定后保留可见莫奈边框环）。
 */
internal object SettingsHeaderMorphMath {
    fun containerAlpha(progress: Float): Float {
        val p = progress.coerceIn(0f, 1f)
        return 1f - 0.22f * p
    }

    fun borderAlpha(progress: Float): Float {
        val p = progress.coerceIn(0f, 1f)
        return 0.25f + 0.55f * p
    }

    fun visualHeightDp(progress: Float, startDp: Float = 48f, endDp: Float = 32f): Float {
        val p = progress.coerceIn(0f, 1f)
        return startDp + (endDp - startDp) * p
    }

    fun verticalPaddingDp(progress: Float, startDp: Float = 12f, endDp: Float = 4f): Float {
        val p = progress.coerceIn(0f, 1f)
        return startDp + (endDp - startDp) * p
    }
}

/**
 * 单胶囊收窄变形数学：
 * - 宽度从全宽平滑收窄到紧贴标题文本宽度（p=1）；
 * - 高度从 56dp（p=0）平滑收窄到 36dp（p=1）；
 * - 单个标题在收窄盒内从 Start 滑向居中，无双文本叠层。
 */
internal object PillHeaderMorphMath {
    fun boxWidthPx(fullWidthPx: Float, wrappedTextWidthPx: Float, progress: Float): Float {
        if (!fullWidthPx.isFinite() || fullWidthPx <= 0f) return 0f
        val wrapped = if (!wrappedTextWidthPx.isFinite() || wrappedTextWidthPx <= 0f) {
            fullWidthPx
        } else {
            wrappedTextWidthPx.coerceIn(0f, fullWidthPx)
        }
        val p = progress.coerceIn(0f, 1f)
        return fullWidthPx + (wrapped - fullWidthPx) * p
    }

    fun boxHeightDp(progress: Float, startDp: Float = 56f, endDp: Float = 36f): Float {
        val p = progress.coerceIn(0f, 1f)
        return startDp + (endDp - startDp) * p
    }

    fun titleOffsetX(boxWidthPx: Float, textWidthPx: Float, progress: Float): Float {
        if (!boxWidthPx.isFinite() || boxWidthPx <= 0f || !textWidthPx.isFinite()) return 0f
        val text = textWidthPx.coerceIn(0f, boxWidthPx)
        val p = progress.coerceIn(0f, 1f)
        return (boxWidthPx - text) / 2f * p
    }
}

/** 兼容委托对象，指向 [PillHeaderMorphMath]。 */
internal object SettingsPillWrapperMorphMath {
    fun boxWidthPx(fullWidthPx: Float, wrappedTextWidthPx: Float, progress: Float): Float =
        PillHeaderMorphMath.boxWidthPx(fullWidthPx, wrappedTextWidthPx, progress)

    fun boxHeightDp(progress: Float, startDp: Float = 56f, endDp: Float = 36f): Float =
        PillHeaderMorphMath.boxHeightDp(progress, startDp, endDp)

    fun titleOffsetX(boxWidthPx: Float, textWidthPx: Float, progress: Float): Float =
        PillHeaderMorphMath.titleOffsetX(boxWidthPx, textWidthPx, progress)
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
        ?: if (light) 36.dp else SettingsLayout.RowMinHeight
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

/** 居中容器行（不再依赖 `settingsChordWidth`，缩放交由列表 `CircleFit` 双模曲线承担）。 */
@Composable
internal fun SettingsFittedRow(
    minScale: Float,
    content: @Composable () -> Unit,
) {
    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        content()
    }
}

/**
 * 一页顶部的标题条。
 *
 * - 当 [pillWrapped] 为 true（二级分区页落定态）时：渲染紧贴文字宽度的圆角胶囊（高度 36dp、
 *   可见容器底色 + 可见莫奈边框环），与单胶囊变形终点像素对齐；
 * - 当 [pillWrapped] 为 false（详情子页）时：渲染轻量化居中标题条。
 */
@Composable
internal fun SettingsHeaderRow(
    title: String,
    motion: SilkyMotion,
    onBack: (() -> Unit)? = null,
    pillWrapped: Boolean = false,
    pillBorderColor: Color? = null,
    pillContainerColor: Color? = null,
    alphaOverride: Float = 1f,
    onPillPositioned: ((Offset) -> Unit)? = null,
) {
    if (pillWrapped) {
        val pillShape = RoundedCornerShape(percent = 50)
        val bg = (pillContainerColor ?: MaterialTheme.colorScheme.surfaceContainerHigh)
            .copy(alpha = SettingsHeaderMorphMath.containerAlpha(1f))
        val border = (pillBorderColor ?: MaterialTheme.colorScheme.primary)
            .copy(alpha = SettingsHeaderMorphMath.borderAlpha(1f))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer { alpha = alphaOverride },
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .wrapContentWidth()
                    .heightIn(min = PillHeaderMorphMath.boxHeightDp(1f).dp)
                    .clip(pillShape)
                    .background(bg, pillShape)
                    .border(width = 1.5.dp, color = border, shape = pillShape)
                    .then(
                        if (onBack != null) {
                            Modifier.clickable(role = Role.Button, onClick = onBack)
                        } else {
                            Modifier
                        },
                    )
                    .onGloballyPositioned { coords ->
                        if (coords.size.width > 0 && coords.size.height > 0) {
                            val pos = coords.positionInRoot()
                            onPillPositioned?.invoke(
                                Offset(
                                    pos.x + coords.size.width / 2f,
                                    pos.y + coords.size.height / 2f,
                                ),
                            )
                        }
                    }
                    .padding(horizontal = 14.dp, vertical = 6.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                )
            }
        }
    } else {
        Box(
            modifier = Modifier.fillMaxWidth().graphicsLayer { alpha = alphaOverride },
            contentAlignment = Alignment.Center,
        ) {
            SettingsHeaderCard(
                title = title,
                onClick = onBack,
                light = true,
            )
        }
    }
}
