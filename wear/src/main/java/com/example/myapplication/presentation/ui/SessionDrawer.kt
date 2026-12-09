package com.example.myapplication.presentation.ui

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.myapplication.presentation.ui.chat.ModalPointerBlockerScrim
import com.example.myapplication.presentation.ui.chat.WingContainerTransformMath
import com.example.myapplication.presentation.ui.chat.WingDialogCardMetrics
import androidx.wear.compose.foundation.lazy.itemsIndexed
import androidx.wear.compose.foundation.lazy.rememberTransformingLazyColumnState
import androidx.wear.compose.material3.ButtonDefaults
import androidx.wear.compose.material3.FilledTonalButton
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.Text
import com.example.myapplication.R
import com.example.myapplication.agent.ChatSession
import com.example.myapplication.presentation.ui.chat.WingMenuHierarchy
import com.example.myapplication.presentation.ui.chat.WingMenuPage
import com.example.myapplication.presentation.ui.chat.WingMenuTransformMath
import com.example.myapplication.presentation.ui.settings.LocalAnimationsEnabled
import com.example.myapplication.presentation.ui.settings.SettingsLayout
import com.example.myapplication.presentation.ui.settings.SettingsOptionRow
import com.example.myapplication.presentation.ui.settings.SettingsRowFrame
import com.example.myapplication.presentation.ui.settings.SettingsScreenScaffold
import com.example.myapplication.presentation.ui.settings.choiceRows
import com.example.myapplication.presentation.ui.settings.motionSpec
import com.example.myapplication.presentation.ui.settings.selectedChoiceIndex
import com.example.myapplication.presentation.ui.settings.vibrateTick
import com.example.myapplication.presentation.ui.theme.Wear
import com.example.myapplication.presentation.ui.theme.WearMaterialTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

/**
 * 会话抽屉 —— 右翼的两级菜单。
 *
 * ## 层级
 * 根级只有两颗**大条目**：「模型管理」「会话管理」；点进去，同一颗圆角容器**就地变形**成子页
 * （不新开 Activity、不叠第二层容器），子页左上角一颗返回键回到根级。层级本身是纯状态机
 * [WingMenuHierarchy]，动画方向由 `WingMenuState.stack` 的深度差决定，界面不另存方向标志。
 *
 * ## 容器变形（container transform 语义，不是交叉淡入）
 * 只有**一个**圆角容器 [WingMenuPanel]：根卡 → 子页时，它的圆角 24dp→34dp、左右内缩
 * 10dp→2dp、顶部内缩 10dp→0dp 连续插值，高度随内容 `animateContentSize` 连续生长；
 * 进场层与退场层是**同一个 Box 的两层子节点**（退场层用 `matchParentSize` 不参与测量），
 * 子项按行号错峰淡入淡出。全程没有 `AnimatedContent` / `Crossfade`，没有硬切。
 * 弹簧与设置页 T2 接管同一组数字（0.78 / 380，见 [WingMenuTransformMath.morphSpring]）；
 * 内容缩放恒 1f —— 从"已存在"状态开始，绝不从 0 缩放冒出。
 *
 * ## 与左翼的对称
 * 曲率语言与左翼（`BottomInteractiveBlock` 的 22dp 圆翼）同一族：22 / 24 / 34 是一条
 * "越像页面圆角越大"的单调阶梯，只读不复用左翼实现，也不改它。
 *
 * ## 骨架
 * 仍是官方 M3E 页面骨架：SettingsScreenScaffold（弧形时间 + ScrollIndicator + EdgeButton 返回）
 * + TransformingLazyColumn（表冠走骨架内置 silkyRotary，与设置页同一套吸附与触感）；
 * 根部包 [WearMaterialTheme] 以接入官方 `MotionScheme.expressive()` 与莫奈动态色。
 * 模型切换沿用官方 `FilledTonalButton` 触发器 + `animateItem` 飞出 + 官方 `RadioButton` 单选，
 * 选中态唯一来源是 [selectedChoiceIndex]；会话行保持 48dp 下限（R3 红线）。
 */
private enum class DrawerMorphPhase { Hidden, Opening, Open, Closing }

@Composable
fun SessionDrawer(
    isOpen: Boolean,
    sessions: List<ChatSession>,
    activeSessionId: String,
    currentModelName: String = "",
    availableModels: List<String> = emptyList(),
    onSelectModel: ((String) -> Unit)? = null,
    onSelectSession: (String) -> Unit,
    onCreateSession: () -> Unit,
    onDeleteSession: (String) -> Unit,
    onOpenSettings: () -> Unit = {},
    onCompactNow: () -> Unit = {},
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val animationsEnabled = LocalAnimationsEnabled.current

    val positionProgress = remember { Animatable(0f) }
    val sizeProgress = remember { Animatable(0f) }
    var phase by remember { mutableStateOf(if (isOpen) DrawerMorphPhase.Open else DrawerMorphPhase.Hidden) }
    val measuredEndRect = remember { mutableStateOf<Rect?>(null) }

    LaunchedEffect(isOpen, animationsEnabled) {
        if (isOpen) {
            if (!animationsEnabled) {
                positionProgress.snapTo(1f)
                sizeProgress.snapTo(1f)
                phase = DrawerMorphPhase.Open
                return@LaunchedEffect
            }
            phase = DrawerMorphPhase.Opening
            val posJob = launch {
                positionProgress.animateTo(
                    1f,
                    M3eMotionRouting.springFor(M3eMotionRole.ElasticDisplacement),
                )
            }
            val sizeJob = launch {
                sizeProgress.animateTo(
                    1f,
                    M3eMotionRouting.springFor(M3eMotionRole.DimensionalScale),
                )
            }
            posJob.join()
            sizeJob.join()
            phase = DrawerMorphPhase.Open
        } else if (phase != DrawerMorphPhase.Hidden) {
            if (!animationsEnabled) {
                positionProgress.snapTo(0f)
                sizeProgress.snapTo(0f)
                phase = DrawerMorphPhase.Hidden
                return@LaunchedEffect
            }
            phase = DrawerMorphPhase.Closing
            val posJob = launch {
                positionProgress.animateTo(
                    0f,
                    M3eMotionRouting.springFor(M3eMotionRole.ElasticDisplacement),
                )
            }
            val sizeJob = launch {
                sizeProgress.animateTo(
                    0f,
                    M3eMotionRouting.springFor(M3eMotionRole.DimensionalScale),
                )
            }
            posJob.join()
            sizeJob.join()
            phase = DrawerMorphPhase.Hidden
        }
    }

    if (phase == DrawerMorphPhase.Hidden) return

    val listState = rememberTransformingLazyColumnState()
    var menu by remember(isOpen) { mutableStateOf(WingMenuHierarchy.initial()) }
    var modelsExpanded by remember(isOpen, menu.page) { mutableStateOf(false) }

    val morph = remember { Animatable(WingMenuTransformMath.progressTarget(menu.page)) }
    var renderedPage by remember { mutableStateOf(menu.page) }
    var outgoingPage by remember { mutableStateOf<WingMenuPage?>(null) }

    val dragOffsetX = remember { Animatable(0f) }
    var cardWidthPx by remember { mutableFloatStateOf(384f) }
    val layoutScreenWidthDp = LocalConfiguration.current.screenWidthDp.toFloat()
    val dismissThresholdPx = with(density) { 46.dp.toPx() }

    LaunchedEffect(isOpen) {
        if (isOpen) dragOffsetX.snapTo(0f)
    }

    WearMaterialTheme {
        val motionScheme = MaterialTheme.motionScheme
        val itemFadeInSpec = remember(animationsEnabled, motionScheme) {
            motionSpec(animationsEnabled, motionScheme.defaultEffectsSpec<Float>())
        }
        val itemPlacementSpec = remember(animationsEnabled, motionScheme) {
            motionSpec(animationsEnabled, motionScheme.defaultSpatialSpec<IntOffset>())
        }
        val itemFadeOutSpec = remember(animationsEnabled, motionScheme) {
            motionSpec(animationsEnabled, motionScheme.fastEffectsSpec<Float>())
        }
        val chevronRotation by animateFloatAsState(
            targetValue = if (modelsExpanded) 180f else 0f,
            animationSpec = motionSpec(animationsEnabled, motionScheme.fastSpatialSpec()),
            label = "drawerModelChevron"
        )
        val hasModels = !ModelLabels.isEmpty(availableModels)
        val activeModelLabel = remember(currentModelName, availableModels) {
            DrawerModelMenuMath.activeModelDisplayLabel(currentModelName, availableModels)
        }
        val rowIndices = remember(availableModels.size, modelsExpanded, hasModels) {
            DrawerModelMenuMath.drawerRowIndices(
                modelCount = if (hasModels) availableModels.size else 0,
                modelsExpanded = modelsExpanded && hasModels
            )
        }
        val isRoot = WingMenuHierarchy.isRoot(menu)
        val compactPage = WingMenuTransformMath.heroIsCompact(layoutScreenWidthDp)
        val floatingCardBg = MaterialTheme.colorScheme.surfaceContainerLow
        val floatingCardBorder = MaterialTheme.colorScheme.outlineVariant
        val wingGlyphTint = MaterialTheme.colorScheme.primary
        val wingContainerBg = MaterialTheme.colorScheme.primaryContainer

        LaunchedEffect(menu.page, animationsEnabled) {
            listState.scrollToItem(0)
            val target = WingMenuTransformMath.progressTarget(menu.page)
            if (!animationsEnabled) {
                outgoingPage = null
                renderedPage = menu.page
                morph.snapTo(target)
                return@LaunchedEffect
            }
            outgoingPage = renderedPage.takeIf { it != menu.page }
            renderedPage = menu.page
            morph.animateTo(
                targetValue = target,
                animationSpec = motionSpec(animationsEnabled, WingMenuTransformMath.morphSpring())
            )
            outgoingPage = null
        }

        SessionDrawerModalHost(
            visible = true,
            modifier = modifier
        ) {
            // 与左翼输入框同款的半透明深底遮罩 + 居中 Material You 悬浮卡片容器变形
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .drawBehind {
                        drawRect(Wear.Palette.Bg.copy(alpha = WingContainerTransformMath.ScrimAlphaFraction * positionProgress.value.coerceIn(0f, 1f)))
                    },
                contentAlignment = Alignment.Center
            ) {
                val containerWidthDp = maxWidth
                val containerHeightDp = maxHeight
                val wingStartRect = remember(containerWidthDp, containerHeightDp) {
                    WingContainerTransformMath.rightWingStartRectDp(containerWidthDp, containerHeightDp)
                }
                val fallbackEndRect = remember(containerWidthDp, containerHeightDp) {
                    WingDialogCardMetrics.cardRectDp(containerWidthDp, containerHeightDp)
                }
                fun currentMorph() = WingContainerTransformMath.morphTransformOf(
                    start = wingStartRect,
                    end = measuredEndRect.value ?: fallbackEndRect,
                    positionProgress = positionProgress.value,
                    sizeProgress = sizeProgress.value,
                )
                Box(
                    modifier = Modifier
                        .size(
                            WingDialogCardMetrics.cardWidthDp(containerWidthDp),
                            WingDialogCardMetrics.cardHeightDp(containerHeightDp),
                        )
                        .onGloballyPositioned { coords ->
                            val bounds = coords.boundsInRoot()
                            cardWidthPx = coords.size.width.toFloat().coerceAtLeast(180f)
                            measuredEndRect.value = Rect(
                                bounds.left / density.density,
                                bounds.top / density.density,
                                bounds.right / density.density,
                                bounds.bottom / density.density,
                            )
                        }
                        .pointerInput(Unit) {
                            detectHorizontalDragGestures(
                                onDragEnd = {
                                    val offset = dragOffsetX.value
                                    if (abs(offset) >= dismissThresholdPx) {
                                        val direction = if (offset >= 0f) 1f else -1f
                                        scope.launch {
                                            dragOffsetX.animateTo(
                                                direction * cardWidthPx,
                                                motionSpec(animationsEnabled, Wear.Motion.quick())
                                            )
                                            onClose()
                                        }
                                    } else {
                                        scope.launch {
                                            dragOffsetX.animateTo(
                                                0f,
                                                motionSpec(animationsEnabled, Wear.Motion.micro())
                                            )
                                        }
                                    }
                                },
                                onDragCancel = {
                                    scope.launch {
                                        dragOffsetX.animateTo(
                                            0f,
                                            motionSpec(animationsEnabled, Wear.Motion.micro())
                                        )
                                    }
                                },
                                onHorizontalDrag = { change, dragAmount ->
                                    change.consume()
                                    val next = (dragOffsetX.value + dragAmount)
                                        .coerceIn(-cardWidthPx, cardWidthPx)
                                    scope.launch {
                                        dragOffsetX.snapTo(next)
                                    }
                                }
                            )
                        }
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                val m = currentMorph()
                                val cornerRadius = WingContainerTransformMath.arcRadiusDp(sizeProgress.value)
                                shape = RoundedCornerShape(cornerRadius)
                                clip = true
                                scaleX = m.scaleX
                                scaleY = m.scaleY
                                transformOrigin = TransformOrigin.Center
                                translationX = m.translationX * density.density + dragOffsetX.value
                                translationY = m.translationY * density.density
                                alpha = (1f - abs(dragOffsetX.value) / (cardWidthPx * 1.4f)).coerceIn(0f, 1f)
                            }
                            .drawBehind {
                                val surfaceAlpha = (sizeProgress.value / 0.18f).coerceIn(0f, 1f)
                                drawRect(floatingCardBg.copy(alpha = surfaceAlpha))
                                val cornerPx = WingContainerTransformMath.arcRadiusDp(sizeProgress.value).toPx()
                                drawRoundRect(
                                    color = floatingCardBorder.copy(alpha = currentMorph().borderAlpha * 0.72f),
                                    cornerRadius = CornerRadius(cornerPx, cornerPx),
                                    style = Stroke(width = 1.dp.toPx()),
                                )
                            }
                    ) {
                        // 右翼残影层：容器刚弹开瞬间保留右翼色调圆形与三横图标并反缩放归位
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .graphicsLayer { alpha = currentMorph().wingGlyphAlpha }
                                .clip(CircleShape)
                                .background(wingContainerBg),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier.graphicsLayer {
                                    val m = currentMorph()
                                    scaleX = WingContainerTransformMath.iconCounterScale(m.scaleX)
                                    scaleY = WingContainerTransformMath.iconCounterScale(m.scaleY)
                                }
                            ) {
                                MinimalistLayersIcon(tint = wingGlyphTint)
                            }
                        }

                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer { alpha = currentMorph().contentAlpha }
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .zIndex(2f)
                                    .padding(top = 6.dp, start = 4.dp, end = 4.dp, bottom = 2.dp)
                            ) {
                                SessionDrawerHeaderRow(
                                    title = when (menu.page) {
                                        WingMenuPage.Root ->
                                            stringResource(R.string.ui_drawer_title)

                                        WingMenuPage.Model ->
                                            stringResource(R.string.ui_drawer_section_models)

                                        WingMenuPage.Session ->
                                            stringResource(R.string.ui_drawer_section_sessions)
                                    },
                                    titleFontSizeSp = if (isRoot) {
                                        SessionDrawerHeader.titleFontSizeSp(layoutScreenWidthDp)
                                    } else {
                                        SessionDrawerHeader.subPageTitleFontSizeSp(layoutScreenWidthDp)
                                    },
                                    horizontalPaddingDp =
                                        SessionDrawerHeader.headerHorizontalPaddingDp(layoutScreenWidthDp),
                                    itemSpacingDp =
                                        SessionDrawerHeader.headerItemSpacingDp(layoutScreenWidthDp),
                                    showBack = !isRoot,
                                    onBack = {
                                        context.vibrateTick()
                                        menu = WingMenuHierarchy.back(menu)
                                    },
                                    onClose = onClose,
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                                    .clipToBounds()
                            ) {
                                SettingsScreenScaffold(
                                    state = listState,
                                    onBack = {
                                        if (isRoot) onClose() else menu = WingMenuHierarchy.back(menu)
                                    },
                                    showTimeText = false,
                                    showEdgeButton = false,
                                    tightCardPadding = true,
                                    rowSpacing = if (compactPage) 2.dp else SettingsLayout.RowSpacing,
                                ) { motion ->
                                    // ============ 唯一一颗会变形的圆角容器 ============
                                    item(key = "wing_menu_panel") {
                                    Box(modifier = Modifier.animateItem(placementSpec = itemPlacementSpec)) {
                                        WingMenuPanel(
                                            progress = morph.value,
                                            cornerRadiusDp = WingMenuTransformMath.cornerRadiusDp(morph.value),
                                            horizontalInsetDp = WingMenuTransformMath.horizontalInsetDp(morph.value),
                                            topInsetDp = if (compactPage) {
                                                0.dp
                                            } else {
                                                WingMenuTransformMath.topInsetDp(morph.value)
                                            },
                                            contentScale = WingMenuTransformMath.contentScale(morph.value),
                                            animationsEnabled = animationsEnabled,
                                        ) {
                                            WingMenuLevel(
                                                page = menu.page,
                                                progress = morph.value,
                                                gapDp = if (compactPage) 4.dp else Wear.Space.Sm,
                                            ) { index, childModifier ->
                                                WingPageChild(
                                                    page = menu.page,
                                                    index = index,
                                                    modifier = childModifier,
                                                    activeModelLabel = activeModelLabel,
                                                    modelCount = if (hasModels) availableModels.size else 0,
                                                    hasModels = hasModels,
                                                    modelsExpanded = modelsExpanded,
                                                    sessionCount = sessions.size,
                                                    chevronRotation = chevronRotation,
                                                    compactPage = compactPage,
                                                    onEnter = { target ->
                                                        context.vibrateTick()
                                                        menu = WingMenuHierarchy.enter(menu, target)
                                                    },
                                                    onToggleModels = {
                                                        if (hasModels) {
                                                            context.vibrateTick()
                                                            modelsExpanded = !modelsExpanded
                                                        }
                                                    },
                                                    onCompactNow = {
                                                        context.vibrateTick()
                                                        onCompactNow()
                                                    },
                                                )
                                            }
                                            outgoingPage?.takeIf { it != menu.page }?.let { leaving ->
                                                WingMenuLevel(
                                                    page = leaving,
                                                    progress = morph.value,
                                                    gapDp = if (compactPage) 4.dp else Wear.Space.Sm,
                                                    modifier = Modifier.matchParentSize(),
                                                ) { index, childModifier ->
                                                    WingPageChild(
                                                        page = leaving,
                                                        index = index,
                                                        modifier = childModifier,
                                                        activeModelLabel = activeModelLabel,
                                                        modelCount = if (hasModels) availableModels.size else 0,
                                                        hasModels = hasModels,
                                                        modelsExpanded = modelsExpanded,
                                                        sessionCount = sessions.size,
                                                        chevronRotation = chevronRotation,
                                                        compactPage = compactPage,
                                                        onEnter = {},
                                                        onToggleModels = {},
                                                        onCompactNow = {},
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                // ============ 模型子页：展开后的模型单选行 ============
                                if (menu.page == WingMenuPage.Model) {
                                    if (modelsExpanded && hasModels) {
                                        choiceRows(
                                            options = availableModels,
                                            selectedIndex = selectedChoiceIndex(availableModels, currentModelName),
                                            motion = motion,
                                            firstFrameIndex = rowIndices.modelRowsStartIndex,
                                            keyOf = { "model_$it" },
                                            labelOf = { ModelLabels.label(it).ifBlank { it } },
                                            useRadioButton = true,
                                            itemModifier = {
                                                Modifier.animateItem(
                                                    fadeInSpec = itemFadeInSpec,
                                                    placementSpec = itemPlacementSpec,
                                                    fadeOutSpec = itemFadeOutSpec
                                                )
                                            },
                                            rowWrapper = { index, content ->
                                                FlyOutModelRow(
                                                    index = index,
                                                    animationsEnabled = animationsEnabled,
                                                    content = content
                                                )
                                            },
                                            onPick = { modelKey ->
                                                context.vibrateTick()
                                                onSelectModel?.invoke(modelKey)
                                            },
                                        )
                                    }
                                }

                                // ============ 会话子页：新开 / 切换 / 删除 / 设置 ============
                                if (menu.page == WingMenuPage.Session) {
                                    item(key = "action_new_session") {
                                        Box(modifier = Modifier.animateItem(placementSpec = itemPlacementSpec)) {
                                            SettingsRowFrame(index = 2, motion = motion) {
                                                SettingsOptionRow(
                                                    text = stringResource(R.string.ui_drawer_new_chat),
                                                    selected = false,
                                                    onClick = onCreateSession,
                                                )
                                            }
                                        }
                                    }

                                    itemsIndexed(sessions, key = { _, session -> session.id }) { index, session ->
                                        Box(modifier = Modifier.animateItem(placementSpec = itemPlacementSpec)) {
                                            SettingsRowFrame(index = 3 + index, motion = motion) {
                                                SessionRow(
                                                    session = session,
                                                    isSelected = session.id == activeSessionId,
                                                    onClick = { onSelectSession(session.id) },
                                                    onDelete = { onDeleteSession(session.id) }
                                                )
                                            }
                                        }
                                    }

                                    item(key = "action_settings") {
                                        Box(modifier = Modifier.animateItem(placementSpec = itemPlacementSpec)) {
                                            SettingsRowFrame(index = 3 + sessions.size, motion = motion) {
                                                SettingsOptionRow(
                                                    text = stringResource(R.string.ui_drawer_settings),
                                                    selected = false,
                                                    onClick = onOpenSettings,
                                                )
                                            }
                                        }
                                    }
                                }

                                item(key = "bottom_reserve") {
                                    Box(modifier = Modifier.animateItem(placementSpec = itemPlacementSpec)) {
                                        Spacer(modifier = Modifier.height(Wear.Space.Lg))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
}

/** 每个层级的子项数量：根级两颗大条目，子页一条主信息 + 一颗主按钮。 */
private const val WingLevelChildCount = 2

/**
 * 会话抽屉的唯一容器：一颗会变形的圆角容器。
 *
 * 圆角 / 左右内缩 / 顶部内缩 / 高度全部由纯数学驱动，且高度随内容 `animateContentSize`
 * 连续生长 —— 没有任何一帧是"换了一个容器"。内容缩放恒 1f（不从 0 冒出）。
 */
@Composable
private fun WingMenuPanel(
    progress: Float,
    cornerRadiusDp: Dp,
    horizontalInsetDp: Dp,
    topInsetDp: Dp,
    contentScale: Float,
    animationsEnabled: Boolean,
    content: @Composable BoxScope.() -> Unit,
) {
    val shape = RoundedCornerShape(cornerRadiusDp)
    // 尺寸通道复用同一组弹簧数字（0.78 / 380），但换成布局尺寸的规格。
    // 注意：ζ=0.78 本身带约 2% 的回弹，高度会"微微收一下"—— 这是与设置页 T2 同一只手的
    // 手感来源，幅度远小于一行字的行高；几何常量（圆角/内缩）仍走 clamp(0..1)，绝不抖。
    val layoutSpring = remember {
        spring<IntSize>(
            dampingRatio = WingMenuTransformMath.MorphDampingRatio,
            stiffness = WingMenuTransformMath.MorphStiffness,
        )
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = horizontalInsetDp, end = horizontalInsetDp, top = topInsetDp)
            .animateContentSize(motionSpec(animationsEnabled, layoutSpring))
            .graphicsLayer {
                // 用户红线：从"已存在"状态开始，禁止从 0 缩放冒出（恒 1f）
                scaleX = contentScale
                scaleY = contentScale
            }
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .border(width = 1.dp, color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.72f), shape = shape)
            // 竖向留白收一档（8dp）：192dp 真表上根页整体要压进一屏，横向仍是 12dp 呼吸感
            .padding(vertical = Wear.Space.Sm, horizontal = Wear.Space.Md),
        content = content,
    )
}

/**
 * 一个层级的两个子项：只认 [WingMenuTransformMath.childProgress] 算出的自身进度。
 *
 * 根级是"离场层"：进度取补并镜像窗口，于是返回时错峰顺序天然反转 —— 界面里不需要
 * 再写一份"返回时倒着播"的分支。
 */
@Composable
private fun WingMenuLevel(
    page: WingMenuPage,
    progress: Float,
    modifier: Modifier = Modifier.fillMaxWidth(),
    gapDp: Dp = Wear.Space.Sm,
    child: @Composable (index: Int, modifier: Modifier) -> Unit,
) {
    val density = LocalDensity.current
    val leaving = page == WingMenuPage.Root
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(gapDp)) {
        for (index in 0 until WingLevelChildCount) {
            val childProgress = WingMenuTransformMath.childProgress(
                progress = progress,
                index = index,
                count = WingLevelChildCount,
                reversed = leaving,
            )
            val presence = if (leaving) 1f - childProgress else childProgress
            val risePx = with(density) {
                (WingMenuTransformMath.ChildRiseDp * (1f - presence)).toPx()
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer {
                        alpha = presence
                        translationY = risePx
                    }
            ) {
                child(index, Modifier.fillMaxWidth())
            }
        }
    }
}

/** 层级子项的内容：根级两颗大条目；模型页「当前模型 + 切换」；会话页「上下文压缩 + 立即压缩」。 */
@Composable
private fun WingPageChild(
    page: WingMenuPage,
    index: Int,
    modifier: Modifier,
    activeModelLabel: String?,
    modelCount: Int,
    hasModels: Boolean,
    modelsExpanded: Boolean,
    sessionCount: Int,
    chevronRotation: Float,
    compactPage: Boolean,
    onEnter: (WingMenuPage) -> Unit,
    onToggleModels: () -> Unit,
    onCompactNow: () -> Unit,
) {
    // 紧凑档的 hero 预算：窄屏 84dp（真机 192dp 一屏内必须放下 hero + 主按钮）
    val heroMaxHeightDp = if (compactPage) 84.dp else 104.dp
    val heroPrimaryMaxLines = if (compactPage) 1 else 2
    when (page) {
        WingMenuPage.Root -> if (index == 0) {
            WingRootEntry(
                title = stringResource(R.string.ui_drawer_section_models),
                subtitle = activeModelLabel
                    ?: stringResource(R.string.ui_drawer_no_models),
                glyph = WingGlyphKind.Ring,
                showSubtitle = !compactPage,
                modifier = modifier,
                onClick = { onEnter(WingMenuPage.Model) },
            )
        } else {
            WingRootEntry(
                title = stringResource(R.string.ui_drawer_section_sessions),
                subtitle = stringResource(R.string.ui_drawer_sessions_count, sessionCount),
                glyph = WingGlyphKind.Stack,
                showSubtitle = !compactPage,
                modifier = modifier,
                onClick = { onEnter(WingMenuPage.Session) },
            )
        }

        WingMenuPage.Model -> if (index == 0) {
            WingHero(
                // 紧凑档只剩一行「当前模型名」：页标题已经是「模型管理」，
                // 三行 hero + 官方 FilledTonalButton（自带 52dp 容器高）在 192dp 真表上会顶出弧外
                label = if (compactPage) "" else stringResource(R.string.ui_drawer_current_model),
                primary = activeModelLabel ?: stringResource(R.string.ui_drawer_no_models),
                secondary = if (modelCount > 0 && !compactPage) {
                    stringResource(R.string.ui_drawer_model_count, modelCount)
                } else {
                    null
                },
                maxHeightDp = heroMaxHeightDp,
                primaryMaxLines = heroPrimaryMaxLines,
                compact = compactPage,
                modifier = modifier,
            )
        } else {
            val triggerLabel = activeModelLabel ?: stringResource(R.string.ui_drawer_no_models)
            val triggerHint = if (hasModels) {
                stringResource(
                    if (modelsExpanded) {
                        R.string.ui_drawer_model_count_tap_collapse
                    } else {
                        R.string.ui_drawer_model_count_tap_expand
                    },
                    modelCount
                )
            } else {
                stringResource(R.string.ui_drawer_current_model)
            }
            FilledTonalButton(
                onClick = onToggleModels,
                enabled = hasModels,
                colors = if (modelsExpanded) {
                    ButtonDefaults.filledVariantButtonColors()
                } else {
                    ButtonDefaults.filledTonalButtonColors()
                },
                modifier = modifier.heightIn(min = SettingsLayout.RowMinHeight),
                icon = {
                    Text(
                        text = "▾",
                        modifier = Modifier.graphicsLayer { rotationZ = chevronRotation }
                    )
                },
                secondaryLabel = if (compactPage) {
                    // 窄屏不收次行：官方按钮带 secondaryLabel 会长到 85dp（真机实测），
                    // 一颗按钮就把「模型管理」子页顶出圆屏弧外
                    null
                } else {
                    { Text(text = triggerHint, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                },
                label = {
                    Text(text = triggerLabel, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            )
        }

        WingMenuPage.Session -> if (index == 0) {
            if (compactPage) {
                // 紧凑档：单行的分区标签（"上下文压缩"）——页标题已经是「会话管理」，
                // 按钮已经是「立即压缩」，再留两行解释就只剩"被裁"这一个结果（真机 209dp > 192dp）
                WingHero(
                    label = "",
                    primary = stringResource(R.string.ui_drawer_section_compact),
                    secondary = null,
                    maxHeightDp = heroMaxHeightDp,
                    primaryMaxLines = 1,
                    compact = true,
                    modifier = modifier,
                )
            } else {
                WingHero(
                    label = stringResource(R.string.ui_drawer_section_compact),
                    primary = stringResource(R.string.ui_drawer_compact_hint),
                    secondary = stringResource(R.string.ui_drawer_sessions_count, sessionCount),
                    maxHeightDp = heroMaxHeightDp,
                    primaryMaxLines = heroPrimaryMaxLines,
                    compact = false,
                    modifier = modifier,
                )
            }
        } else {
            FilledTonalButton(
                onClick = onCompactNow,
                colors = ButtonDefaults.filledTonalButtonColors(),
                modifier = modifier.heightIn(min = SettingsLayout.RowMinHeight),
                label = {
                    Text(
                        text = stringResource(R.string.ui_drawer_compact_now),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            )
        }
    }
}

/** 根级大条目：48dp 起步的可点整行，左侧一颗几何字形、右侧一颗 chevron。 */
@Composable
private fun WingRootEntry(
    title: String,
    subtitle: String,
    glyph: WingGlyphKind,
    showSubtitle: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(Wear.Radius.Group)
    val itemBg = if (glyph == WingGlyphKind.Ring) {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)
    } else {
        MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.72f)
    }
    val itemTint = if (glyph == WingGlyphKind.Ring) {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        MaterialTheme.colorScheme.onSecondaryContainer
    }
    Row(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(shape)
            // 内层比容器暗一档：容器是"面"，条目是"面上的按钮"，不是同色一层
            .background(itemBg)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = Wear.Space.Md, vertical = Wear.Space.Sm),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Wear.Space.Sm),
    ) {
        WingGlyph(kind = glyph, tint = itemTint)
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(1.dp),
        ) {
            BasicText(
                text = title,
                style = Wear.TextBody.copy(
                    fontWeight = FontWeight.SemiBold,
                    color = Wear.Palette.TextPrimary
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            // 窄屏只留标题：两颗大条目必须一屏内看完（192dp 真机第二颗曾被圆屏切掉）
            if (showSubtitle) {
                BasicText(
                    text = subtitle,
                    style = Wear.TextCaption,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        WingChevron(tint = Wear.Palette.TextMuted)
    }
}

/**
 * 子页主信息块：小标签 + 主值 + 可选次行，左侧一条 2dp 竖饰线把"当前在哪一页"钉住。
 *
 * 窄屏（[compact]）走两行紧凑档：标签 + 单行主值，次行省略，并且总高不超过 [maxHeightDp] ——
 * 真机 192dp 上原三行版把「立即压缩」挤到圆屏弧外。
 */
@Composable
private fun WingHero(
    label: String,
    primary: String,
    secondary: String?,
    maxHeightDp: Dp,
    primaryMaxLines: Int,
    compact: Boolean,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .heightIn(min = if (compact) 32.dp else 52.dp, max = maxHeightDp)
            .padding(horizontal = Wear.Space.Xs),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Wear.Space.Sm),
    ) {
        Box(
            modifier = Modifier
                .size(width = 2.dp, height = if (compact) 18.dp else 28.dp)
                .clip(CircleShape)
                .background(Wear.Palette.TextMuted.copy(alpha = 0.7f))
        )
        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
            if (label.isNotBlank()) {
                BasicText(
                    text = label,
                    style = Wear.TextCaption.copy(color = Wear.Palette.TextMuted),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            BasicText(
                text = primary,
                style = Wear.TextBody.copy(
                    fontWeight = FontWeight.SemiBold,
                    color = Wear.Palette.TextPrimary
                ),
                maxLines = primaryMaxLines,
                overflow = TextOverflow.Ellipsis
            )
            if (!compact && !secondary.isNullOrBlank()) {
                BasicText(
                    text = secondary,
                    style = Wear.TextCaption,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/** 根级的几何字形：环（模型）/ 三横（会话）。与设置页一样只画线，不引入图标库。 */
private enum class WingGlyphKind { Ring, Stack }

@Composable
private fun WingGlyph(kind: WingGlyphKind, tint: Color) {
    Canvas(modifier = Modifier.size(Wear.Space.Lg)) {
        val stroke = 1.4.dp.toPx()
        when (kind) {
            WingGlyphKind.Ring -> {
                drawCircle(
                    color = tint.copy(alpha = 0.55f),
                    radius = size.minDimension / 2f - stroke,
                    style = Stroke(width = stroke)
                )
                drawCircle(color = tint, radius = size.minDimension * 0.16f)
            }

            WingGlyphKind.Stack -> {
                val gap = size.height / 4f
                for (i in 0 until 3) {
                    val y = gap * (i + 0.5f)
                    drawLine(
                        color = tint.copy(alpha = 0.9f - i * 0.2f),
                        start = Offset(size.width * 0.12f, y),
                        end = Offset(size.width * 0.88f, y),
                        strokeWidth = stroke,
                        cap = StrokeCap.Round
                    )
                }
            }
        }
    }
}

/** 10dp chevron：只画线，粗细与头部返回键同一套。 */
@Composable
private fun WingChevron(tint: Color) {
    Canvas(modifier = Modifier.size(Wear.Size.ChevronGlyph)) {
        val stroke = 1.6.dp.toPx()
        drawLine(
            color = tint,
            start = Offset(size.width * 0.32f, size.height * 0.16f),
            end = Offset(size.width * 0.74f, size.height * 0.5f),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )
        drawLine(
            color = tint,
            start = Offset(size.width * 0.74f, size.height * 0.5f),
            end = Offset(size.width * 0.32f, size.height * 0.84f),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )
    }
}

/** 头部：根级只有标题 + 关闭；子页多一颗 44dp 返回键，标题左对齐紧跟返回键、换成子页名。 */
@Composable
private fun SessionDrawerHeaderRow(
    title: String,
    titleFontSizeSp: Float,
    horizontalPaddingDp: Dp,
    itemSpacingDp: Dp,
    showBack: Boolean,
    onBack: () -> Unit,
    onClose: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = horizontalPaddingDp),
        horizontalArrangement = Arrangement.spacedBy(itemSpacingDp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (showBack) {
            BackButton(onClick = onBack)
        }
        BasicText(
            text = title,
            modifier = Modifier.weight(1f),
            // 标题左对齐紧跟返回键（不居中）：子页比根级多一颗 44dp 返回键，
            // 192dp 真表上居中排法只剩 64dp，「会话管理」会被截成「会话…」。
            // 窄屏由 SessionDrawerHeader 把字号降到 12sp、内边距收到 4dp，标题拿到 84dp。
            style = Wear.TextTitle.copy(
                fontSize = titleFontSizeSp.sp,
                textAlign = TextAlign.Start
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        CloseButton(onClick = onClose)
    }
}

/**
 * 会话抽屉模态宿主：可见时提供顶层 `.zIndex(40f)` 与全屏兄弟指针拦截遮罩。
 */
@Composable
internal fun SessionDrawerModalHost(
    visible: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .then(if (visible) Modifier.zIndex(40f) else Modifier)
    ) {
        if (visible) {
            ModalPointerBlockerScrim()
        }
        content()
    }
}

/**
 * 展开后的模型行飞出动效：从下方槽位以 expressive 空间弹性弹簧（只带位移过冲、不碰 scale）
 * 逐项错峰飞入；关闭动效开关时直接落位。
 */
@Composable
private fun FlyOutModelRow(
    index: Int,
    animationsEnabled: Boolean,
    content: @Composable () -> Unit,
) {
    val density = LocalDensity.current
    val baseDistancePx = with(density) { 36.dp.toPx() }
    val stepDistancePx = with(density) { 10.dp.toPx() }
    val progress = remember(index) { Animatable(if (animationsEnabled) 0f else 1f) }

    LaunchedEffect(index, animationsEnabled) {
        if (!animationsEnabled) {
            progress.snapTo(1f)
            return@LaunchedEffect
        }
        val delayMs = DrawerModelMenuMath.flyOutDelayMs(index)
        if (delayMs > 0L) delay(delayMs)
        progress.animateTo(
            targetValue = 1f,
            animationSpec = M3eMotionRouting.springFor(M3eMotionRole.ElasticDisplacement)
        )
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                translationY = DrawerModelMenuMath.flyOutTranslationYPx(
                    progress = progress.value,
                    index = index,
                    baseDistancePx = baseDistancePx,
                    stepDistancePx = stepDistancePx
                )
                alpha = DrawerModelMenuMath.flyOutAlpha(progress.value)
            }
    ) {
        content()
    }
}

/**
 * 单个会话条目：状态点 + 标题 + 时间 + 独立删除键
 * 删除为二次确认：点 ✕ 只把本行切到确认态（删除 / 取消 两个 44dp 键），3 秒无操作自动复原，
 * 确认态只挂在 session.id 上，不会误删其它会话。
 */
@Composable
private fun SessionRow(
    session: ChatSession,
    isSelected: Boolean,
    onClick: () -> Unit,
    onDelete: () -> Unit
) {
    val timeStr = remember(session.createdAt) {
        SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(session.createdAt))
    }
    val shape = RoundedCornerShape(Wear.Radius.Control)

    var confirmingDelete by remember(session.id) { mutableStateOf(false) }
    LaunchedEffect(session.id, confirmingDelete) {
        if (confirmingDelete) {
            delay(3000)
            confirmingDelete = false
        }
    }

    val containerColor = when {
        confirmingDelete -> MaterialTheme.colorScheme.errorContainer
        isSelected -> MaterialTheme.colorScheme.primaryContainer
        else -> MaterialTheme.colorScheme.surfaceContainer
    }
    // 描边一律中性：强调色不是装饰线，卡片的边界只表达"这里是一张卡"
    val strokeColor = if (confirmingDelete) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.outlineVariant

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = SettingsLayout.RowMinHeight)
            .clip(shape)
            .background(containerColor)
            .border(1.dp, strokeColor, shape)
            // 确认态下整行不再可点，避免"确认为删除"的窗口里误切会话
            .clickable(enabled = !confirmingDelete, role = Role.Button, onClick = onClick)
            .padding(start = Wear.Space.Md, end = Wear.Space.Xs, top = Wear.Space.Xs, bottom = Wear.Space.Xs),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Wear.Space.Sm)
    ) {
        if (confirmingDelete) {
            BasicText(
                text = stringResource(R.string.ui_drawer_delete_confirm),
                modifier = Modifier.weight(1f),
                style = Wear.TextCaption.copy(color = Wear.Palette.Danger),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            ConfirmDeleteButton(
                label = stringResource(R.string.ui_common_delete),
                color = Wear.Palette.Danger,
                onClick = {
                    confirmingDelete = false
                    onDelete()
                }
            )
            ConfirmDeleteButton(
                label = stringResource(R.string.ui_common_cancel),
                color = Wear.Palette.TextSecondary,
                onClick = { confirmingDelete = false }
            )
        } else {
            // 当前会话只由一颗 6dp 点标出，与设置页"语义色只染点"同一条规则
            Box(
                modifier = Modifier
                    .size(Wear.Size.StatusBlock)
                    .clip(CircleShape)
                    .background(if (isSelected) Wear.Accent else Wear.Palette.TextMuted)
            )

            Column(modifier = Modifier.weight(1f)) {
                BasicText(
                    text = session.title,
                    style = Wear.TextBody.copy(
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (isSelected) Wear.Palette.TextPrimary else Wear.Palette.TextSecondary
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                BasicText(
                    text = timeStr,
                    style = Wear.TextMono,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            DeleteButton(onClick = { confirmingDelete = true })
        }
    }
}

/** 44dp 头部返回键：Canvas 左向 chevron，与根卡里的右向 chevron 同一套粗细。 */
@Composable
private fun BackButton(onClick: () -> Unit) {
    val backDescription = stringResource(R.string.ui_drawer_back)
    Box(
        modifier = Modifier
            .size(Wear.Size.Touch)
            .clip(CircleShape)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = backDescription },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(Wear.Space.Lg)) {
            val stroke = 1.8.dp.toPx()
            drawLine(
                color = Wear.Palette.TextPrimary,
                start = Offset(size.width * 0.62f, size.height * 0.14f),
                end = Offset(size.width * 0.26f, size.height * 0.5f),
                strokeWidth = stroke,
                cap = StrokeCap.Round
            )
            drawLine(
                color = Wear.Palette.TextPrimary,
                start = Offset(size.width * 0.26f, size.height * 0.5f),
                end = Offset(size.width * 0.62f, size.height * 0.86f),
                strokeWidth = stroke,
                cap = StrokeCap.Round
            )
        }
    }
}

/**
 * 44dp Canvas 叉号删除键：只进入确认态，不直接删数据。
 *
 * 叉号是纯图形，屏幕阅读器读不出"删除"，无障碍名称由 [contentDescription] 提供。
 */
@Composable
private fun DeleteButton(onClick: () -> Unit) {
    val deleteDescription = stringResource(R.string.ui_drawer_delete_session)
    Box(
        modifier = Modifier
            .size(Wear.Size.Touch)
            .clip(CircleShape)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = deleteDescription },
        contentAlignment = Alignment.Center
    ) {
        CrossMark(color = Wear.Palette.Danger)
    }
}

/** 44dp 确认态按钮：删除用 Danger，取消用次要文字色。 */
@Composable
private fun ConfirmDeleteButton(label: String, color: Color, onClick: () -> Unit) {
    val shape = RoundedCornerShape(Wear.Radius.Control)
    Box(
        modifier = Modifier
            .size(Wear.Size.Touch)
            .clip(shape)
            .background(Wear.Palette.Surface)
            .border(1.dp, color, shape)
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        BasicText(
            text = label,
            style = Wear.TextCaption.copy(color = color),
            maxLines = 1
        )
    }
}

/** 44dp Canvas 叉号关闭键：同样是纯图形，无障碍名称由 [contentDescription] 提供。 */
@Composable
private fun CloseButton(onClick: () -> Unit) {
    val closeDescription = stringResource(R.string.ui_drawer_close)
    Box(
        modifier = Modifier
            .size(Wear.Size.Touch)
            .clip(CircleShape)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = closeDescription },
        contentAlignment = Alignment.Center
    ) {
        CrossMark(color = Wear.Palette.TextSecondary)
    }
}

@Composable
private fun CrossMark(color: androidx.compose.ui.graphics.Color) {
    Canvas(modifier = Modifier.size(Wear.Space.Md)) {
        val inset = size.minDimension * 0.25f
        val stroke = Wear.Size.BadgeHeight.toPx() * 0.1f
        drawLine(
            color = color,
            start = Offset(inset, inset),
            end = Offset(size.width - inset, size.height - inset),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )
        drawLine(
            color = color,
            start = Offset(size.width - inset, inset),
            end = Offset(inset, size.height - inset),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )
    }
}
