package com.example.myapplication.presentation.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.draw.drawBehind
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.wear.compose.foundation.lazy.rememberTransformingLazyColumnState
import androidx.wear.compose.material3.Button
import androidx.wear.compose.material3.ButtonDefaults
import androidx.wear.compose.material3.Card
import androidx.wear.compose.material3.CardDefaults
import androidx.wear.compose.material3.FilledTonalButton
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.Text
import com.example.myapplication.R
import com.example.myapplication.agent.ChatSession
import com.example.myapplication.presentation.ui.chat.ModalPointerBlockerScrim
import com.example.myapplication.presentation.ui.chat.WingContainerTransformMath
import com.example.myapplication.presentation.ui.chat.WingDialogCardMetrics
import com.example.myapplication.presentation.ui.chat.WingMenuHierarchy
import com.example.myapplication.presentation.ui.chat.WingMenuPage
import com.example.myapplication.presentation.ui.chat.WingMenuTransformMath
import com.example.myapplication.presentation.ui.settings.LocalAnimationsEnabled
import com.example.myapplication.presentation.ui.settings.SettingsLayout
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

private enum class DrawerMorphPhase { Hidden, Opening, Open, Closing }

/**
 * 模型与会话管理菜单（纯 Google Wear Material 3 重写版）。
 *
 * 复用右翼 Container Transform（[WingContainerTransformMath.rightWingStartRectDp] ↔
 * [WingDialogCardMetrics]），内部完全采用官方 Wear M3 组件（[Card]、[FilledTonalButton]、
 * [Button]、[SettingsScreenScaffold] + [TransformingLazyColumn] + [choiceRows] RadioButton），
 * 消除旧版手搓嵌套容器导致的裁切与风格割裂。
 */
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
            DrawerModelMenuMath.activeModelDisplayLabel(currentModelName, availableModels).orEmpty()
        }
        val isRoot = WingMenuHierarchy.isRoot(menu)
        val compactPage = WingMenuTransformMath.heroIsCompact(layoutScreenWidthDp)
        val floatingCardBg = MaterialTheme.colorScheme.surfaceContainerLow
        val floatingCardBorder = MaterialTheme.colorScheme.outlineVariant
        val wingGlyphTint = MaterialTheme.colorScheme.primary
        val pageMorph = remember { Animatable(WingMenuTransformMath.progressTarget(menu.page)) }

        LaunchedEffect(menu.page, animationsEnabled) {
            listState.scrollToItem(0)
            val target = WingMenuTransformMath.progressTarget(menu.page)
            if (!animationsEnabled) {
                pageMorph.snapTo(target)
            } else {
                pageMorph.animateTo(
                    targetValue = target,
                    animationSpec = WingMenuTransformMath.morphSpring()
                )
            }
        }

        SessionDrawerModalHost(
            visible = true,
            modifier = modifier
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .drawBehind {
                        drawRect(
                            Wear.Palette.Bg.copy(
                                alpha = WingContainerTransformMath.ScrimAlphaFraction *
                                    positionProgress.value.coerceIn(0f, 1f)
                            )
                        )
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
                ) {
                    val cornerRadius = WingContainerTransformMath.arcRadiusDp(sizeProgress.value)
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                val morph = currentMorph()
                                shape = RoundedCornerShape(cornerRadius)
                                clip = true
                                scaleX = morph.scaleX
                                scaleY = morph.scaleY
                                transformOrigin = TransformOrigin.Center
                                translationX = morph.translationX * density.density + dragOffsetX.value
                                translationY = morph.translationY * density.density
                            }
                            .drawBehind {
                                val morph = currentMorph()
                                val surfaceAlpha = (sizeProgress.value / 0.18f).coerceIn(0f, 1f)
                                drawRect(floatingCardBg.copy(alpha = surfaceAlpha))
                                val cornerPx = cornerRadius.toPx()
                                drawRoundRect(
                                    color = floatingCardBorder.copy(alpha = morph.borderAlpha),
                                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(cornerPx, cornerPx),
                                    style = Stroke(width = 1.dp.toPx()),
                                )
                            }
                            .pointerInput(isOpen) {
                                detectHorizontalDragGestures(
                                    onDragEnd = {
                                        if (abs(dragOffsetX.value) >= dismissThresholdPx) {
                                            if (isRoot) {
                                                onClose()
                                            } else {
                                                menu = WingMenuHierarchy.back(menu)
                                                scope.launch { dragOffsetX.animateTo(0f, spring()) }
                                            }
                                        } else {
                                            scope.launch {
                                                dragOffsetX.animateTo(0f, spring(dampingRatio = 0.72f, stiffness = 420f))
                                            }
                                        }
                                    },
                                    onDragCancel = {
                                        scope.launch { dragOffsetX.animateTo(0f, spring()) }
                                    },
                                    onHorizontalDrag = { change, dragAmount ->
                                        change.consume()
                                        scope.launch {
                                            dragOffsetX.snapTo((dragOffsetX.value + dragAmount).coerceIn(-cardWidthPx, cardWidthPx))
                                        }
                                    }
                                )
                            }
                    ) {
                        // 右翼缩微残影层（纯 Material You 语义）
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .graphicsLayer { alpha = currentMorph().wingGlyphAlpha }
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier.graphicsLayer {
                                    val morph = currentMorph()
                                    scaleX = WingContainerTransformMath.iconCounterScale(morph.scaleX)
                                    scaleY = WingContainerTransformMath.iconCounterScale(morph.scaleY)
                                }
                            ) {
                                MinimalistLayersIcon(tint = wingGlyphTint)
                            }
                        }

                        // 正文内容（纯 Google Wear M3 层级与组件）
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer { alpha = currentMorph().contentAlpha }
                                .padding(
                                    top = if (compactPage) 4.dp else Wear.Space.Xs,
                                    bottom = if (compactPage) 4.dp else Wear.Space.Xs
                                ),
                            verticalArrangement = Arrangement.spacedBy(if (compactPage) 2.dp else 4.dp)
                        ) {
                            SessionDrawerHeaderRow(
                                title = when (menu.page) {
                                    WingMenuPage.Root -> stringResource(R.string.ui_drawer_title)
                                    WingMenuPage.Model -> stringResource(R.string.ui_drawer_section_models)
                                    WingMenuPage.Session -> stringResource(R.string.ui_drawer_section_sessions)
                                },
                                titleFontSizeSp = if (isRoot) {
                                    SessionDrawerHeader.titleFontSizeSp(layoutScreenWidthDp)
                                } else {
                                    SessionDrawerHeader.subPageTitleFontSizeSp(layoutScreenWidthDp)
                                },
                                horizontalPaddingDp = SessionDrawerHeader.headerHorizontalPaddingDp(layoutScreenWidthDp),
                                itemSpacingDp = SessionDrawerHeader.headerItemSpacingDp(layoutScreenWidthDp),
                                showBack = !isRoot,
                                onBack = {
                                    context.vibrateTick()
                                    menu = WingMenuHierarchy.back(menu)
                                },
                                onClose = onClose,
                            )

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                            ) {
                                SettingsScreenScaffold(
                                    state = listState,
                                    onBack = {
                                        if (isRoot) onClose() else menu = WingMenuHierarchy.back(menu)
                                    },
                                    showTimeText = false,
                                    showEdgeButton = false,
                                    tightCardPadding = true,
                                    rowSpacing = if (compactPage) 4.dp else SettingsLayout.RowSpacing,
                                ) { motion ->
                                    when (menu.page) {
                                        WingMenuPage.Root -> {
                                            item(key = "root_models") {
                                                val childProgress = WingMenuTransformMath.childProgress(pageMorph.value, 0, 2)
                                                M3DrawerNavCard(
                                                    title = stringResource(R.string.ui_drawer_section_models),
                                                    subtitle = if (compactPage) null else activeModelLabel,
                                                    badgeText = if (hasModels) "${availableModels.size}" else null,
                                                    compact = compactPage,
                                                    modifier = Modifier.graphicsLayer { alpha = (1f - 0.15f * childProgress).coerceIn(0f, 1f) },
                                                    onClick = {
                                                        context.vibrateTick()
                                                        menu = WingMenuHierarchy.enter(menu, WingMenuPage.Model)
                                                    }
                                                )
                                            }
                                            item(key = "root_sessions") {
                                                val childProgress = WingMenuTransformMath.childProgress(pageMorph.value, 1, 2)
                                                M3DrawerNavCard(
                                                    title = stringResource(R.string.ui_drawer_section_sessions),
                                                    subtitle = if (compactPage) null else stringResource(R.string.ui_drawer_sessions_count, sessions.size),
                                                    badgeText = "${sessions.size}",
                                                    compact = compactPage,
                                                    modifier = Modifier.graphicsLayer { alpha = (1f - 0.15f * childProgress).coerceIn(0f, 1f) },
                                                    onClick = {
                                                        context.vibrateTick()
                                                        menu = WingMenuHierarchy.enter(menu, WingMenuPage.Session)
                                                    }
                                                )
                                            }
                                        }

                                        WingMenuPage.Model -> {
                                            item(key = "model_hero") {
                                                M3ModelHeroCard(
                                                    activeModelLabel = activeModelLabel,
                                                    hasModels = hasModels,
                                                    modelCount = availableModels.size,
                                                    compact = compactPage
                                                )
                                            }
                                            if (hasModels) {
                                                item(key = "model_trigger") {
                                                    FilledTonalButton(
                                                        onClick = {
                                                            context.vibrateTick()
                                                            modelsExpanded = !modelsExpanded
                                                        },
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .heightIn(min = 42.dp),
                                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                                        colors = ButtonDefaults.filledTonalButtonColors(
                                                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                                        )
                                                    ) {
                                                        Row(
                                                            modifier = Modifier.fillMaxWidth(),
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            horizontalArrangement = Arrangement.SpaceBetween
                                                        ) {
                                                            Text(
                                                                text = activeModelLabel,
                                                                style = MaterialTheme.typography.labelLarge,
                                                                maxLines = 1,
                                                                overflow = TextOverflow.Ellipsis,
                                                                modifier = Modifier.weight(1f)
                                                            )
                                                            DrawerChevronIcon(
                                                                rotationDegrees = chevronRotation,
                                                                tint = MaterialTheme.colorScheme.onSecondaryContainer
                                                            )
                                                        }
                                                    }
                                                }
                                                if (modelsExpanded) {
                                                    val selectedIdx = selectedChoiceIndex(availableModels, currentModelName)
                                                    choiceRows(
                                                        options = availableModels,
                                                        selectedIndex = selectedIdx,
                                                        motion = motion,
                                                        keyOf = { "model_$it" },
                                                        labelOf = { ModelLabels.label(it) },
                                                        firstFrameIndex = 2,
                                                        useRadioButton = true,
                                                        itemModifier = { _ ->
                                                            Modifier.animateItem(
                                                                fadeInSpec = itemFadeInSpec,
                                                                placementSpec = itemPlacementSpec,
                                                                fadeOutSpec = itemFadeOutSpec,
                                                            )
                                                        },
                                                        onPick = { model ->
                                                            onSelectModel?.invoke(model)
                                                            modelsExpanded = false
                                                        }
                                                    )
                                                }
                                            }
                                        }

                                        WingMenuPage.Session -> {
                                            item(key = "session_actions") {
                                                val actionStyle = if (compactPage) {
                                                    MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp)
                                                } else {
                                                    MaterialTheme.typography.labelMedium
                                                }
                                                val compactBtnPad = PaddingValues(horizontal = 6.dp, vertical = 4.dp)
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    FilledTonalButton(
                                                        onClick = {
                                                            context.vibrateTick()
                                                            onCompactNow()
                                                        },
                                                        modifier = Modifier
                                                            .weight(0.46f)
                                                            .heightIn(min = if (compactPage) 36.dp else 44.dp),
                                                        contentPadding = compactBtnPad,
                                                    ) {
                                                        Text(
                                                            text = stringResource(R.string.ui_drawer_compact_now),
                                                            style = actionStyle,
                                                            textAlign = TextAlign.Center,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis,
                                                        )
                                                    }
                                                    Button(
                                                        onClick = {
                                                            context.vibrateTick()
                                                            onCreateSession()
                                                        },
                                                        modifier = Modifier
                                                            .weight(0.54f)
                                                            .heightIn(min = if (compactPage) 36.dp else 44.dp),
                                                        contentPadding = compactBtnPad,
                                                    ) {
                                                        Text(
                                                            text = stringResource(R.string.ui_drawer_new_chat),
                                                            style = actionStyle,
                                                            textAlign = TextAlign.Center,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis,
                                                        )
                                                    }
                                                }
                                            }
                                            items(
                                                count = sessions.size,
                                                key = { idx -> "session_${sessions[idx].id}" }
                                            ) { idx ->
                                                val session = sessions[idx]
                                                SessionRow(
                                                    session = session,
                                                    isSelected = session.id == activeSessionId,
                                                    onClick = { onSelectSession(session.id) },
                                                    onDelete = { onDeleteSession(session.id) }
                                                )
                                            }
                                            item(key = "session_settings") {
                                                FilledTonalButton(
                                                    onClick = {
                                                        context.vibrateTick()
                                                        onOpenSettings()
                                                    },
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .heightIn(min = if (compactPage) 40.dp else SettingsLayout.RowMinHeight),
                                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                                ) {
                                                    Text(
                                                        text = stringResource(R.string.ui_drawer_settings),
                                                        style = MaterialTheme.typography.labelLarge,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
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

            BackHandler {
                if (isRoot) onClose() else menu = WingMenuHierarchy.back(menu)
            }
        }
    }
}

@Composable
private fun M3DrawerNavCard(
    title: String,
    subtitle: String?,
    badgeText: String?,
    compact: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Card(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = if (compact) 42.dp else SettingsLayout.RowMinHeight),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            contentColor = MaterialTheme.colorScheme.onSurface
        ),
        contentPadding = PaddingValues(
            horizontal = 12.dp,
            vertical = if (compact) 8.dp else 10.dp
        )
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            if (!badgeText.isNullOrBlank()) {
                Text(
                    text = badgeText,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                )
            }
            DrawerChevronIcon(
                rotationDegrees = -90f,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun M3ModelHeroCard(
    activeModelLabel: String,
    hasModels: Boolean,
    modelCount: Int,
    compact: Boolean,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .padding(horizontal = 12.dp, vertical = if (compact) 7.dp else 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(1.dp)
        ) {
            Text(
                text = stringResource(R.string.ui_drawer_current_model),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
            Text(
                text = activeModelLabel,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (!compact && hasModels) {
            Text(
                text = stringResource(R.string.ui_drawer_model_count, modelCount),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
        }
    }
}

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
    val strokeColor = if (confirmingDelete) {
        MaterialTheme.colorScheme.error
    } else {
        MaterialTheme.colorScheme.outlineVariant
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = SettingsLayout.RowMinHeight)
            .clip(shape)
            .background(containerColor)
            .border(1.dp, strokeColor, shape)
            .clickable(enabled = !confirmingDelete, role = Role.Button, onClick = onClick)
            .padding(start = Wear.Space.Md, end = Wear.Space.Xs, top = Wear.Space.Xs, bottom = Wear.Space.Xs),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Wear.Space.Sm)
    ) {
        if (confirmingDelete) {
            Text(
                text = stringResource(R.string.ui_drawer_delete_confirm),
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            ConfirmDeleteButton(
                label = stringResource(R.string.ui_common_delete),
                color = MaterialTheme.colorScheme.error,
                onClick = {
                    confirmingDelete = false
                    onDelete()
                }
            )
            ConfirmDeleteButton(
                label = stringResource(R.string.ui_common_cancel),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                onClick = { confirmingDelete = false }
            )
        } else {
            // 当前会话唯一高亮标记点（6dp）
            Box(
                modifier = Modifier
                    .size(Wear.Size.StatusBlock)
                    .clip(CircleShape)
                    .background(if (isSelected) Wear.Accent else MaterialTheme.colorScheme.outline)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = session.title,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                    ),
                    color = if (isSelected) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = timeStr,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            DeleteButton(onClick = { confirmingDelete = true })
        }
    }
}

@Composable
private fun DrawerChevronIcon(
    rotationDegrees: Float,
    tint: Color,
) {
    Canvas(
        modifier = Modifier
            .size(14.dp)
            .graphicsLayer { rotationZ = rotationDegrees }
    ) {
        val stroke = 1.6.dp.toPx()
        val path = androidx.compose.ui.graphics.Path().apply {
            moveTo(size.width * 0.2f, size.height * 0.35f)
            lineTo(size.width * 0.5f, size.height * 0.65f)
            lineTo(size.width * 0.8f, size.height * 0.35f)
        }
        drawPath(path = path, color = tint, style = Stroke(width = stroke, cap = StrokeCap.Round))
    }
}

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
        Text(
            text = title,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.titleMedium.copy(
                fontSize = titleFontSizeSp.sp,
                textAlign = TextAlign.Start
            ),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        CloseButton(onClick = onClose)
    }
}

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

@Composable
private fun BackButton(onClick: () -> Unit) {
    val backDescription = stringResource(R.string.ui_drawer_back)
    val tint = MaterialTheme.colorScheme.onSurfaceVariant
    Box(
        modifier = Modifier
            .size(Wear.Size.Touch)
            .clip(CircleShape)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = backDescription },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(12.dp)) {
            val stroke = 1.6.dp.toPx()
            val path = androidx.compose.ui.graphics.Path().apply {
                moveTo(size.width * 0.68f, size.height * 0.2f)
                lineTo(size.width * 0.32f, size.height * 0.5f)
                lineTo(size.width * 0.68f, size.height * 0.8f)
            }
            drawPath(path = path, color = tint, style = Stroke(width = stroke, cap = StrokeCap.Round))
        }
    }
}

@Composable
private fun DeleteButton(onClick: () -> Unit) {
    val deleteDescription = stringResource(R.string.ui_drawer_delete_session)
    val tint = MaterialTheme.colorScheme.onSurfaceVariant
    Box(
        modifier = Modifier
            .size(Wear.Size.Touch)
            .clip(CircleShape)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = deleteDescription },
        contentAlignment = Alignment.Center
    ) {
        CrossMark(tint)
    }
}

@Composable
private fun ConfirmDeleteButton(label: String, color: Color, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .heightIn(min = Wear.Size.Touch)
            .clip(RoundedCornerShape(Wear.Radius.Control))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = Wear.Space.Sm),
        contentAlignment = Alignment.Center
    ) {
        Text(text = label, style = MaterialTheme.typography.labelMedium, color = color)
    }
}

@Composable
private fun CloseButton(onClick: () -> Unit) {
    val closeDescription = stringResource(R.string.ui_drawer_close)
    val tint = MaterialTheme.colorScheme.onSurfaceVariant
    Box(
        modifier = Modifier
            .size(Wear.Size.Touch)
            .clip(CircleShape)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = closeDescription },
        contentAlignment = Alignment.Center
    ) {
        CrossMark(tint)
    }
}

@Composable
private fun CrossMark(color: Color) {
    Canvas(modifier = Modifier.size(10.dp)) {
        val stroke = 1.6.dp.toPx()
        drawLine(color, Offset(0f, 0f), Offset(size.width, size.height), stroke, StrokeCap.Round)
        drawLine(color, Offset(size.width, 0f), Offset(0f, size.height), stroke, StrokeCap.Round)
    }
}
