package com.example.myapplication.presentation.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.myapplication.presentation.ui.chat.ModalPointerBlockerScrim
import androidx.wear.compose.foundation.lazy.itemsIndexed
import androidx.wear.compose.foundation.lazy.rememberTransformingLazyColumnState
import androidx.wear.compose.material3.ButtonDefaults
import androidx.wear.compose.material3.FilledTonalButton
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.Text
import com.example.myapplication.R
import com.example.myapplication.agent.ChatSession
import com.example.myapplication.presentation.ui.settings.LocalAnimationsEnabled
import com.example.myapplication.presentation.ui.settings.SettingsGroupLabel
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
 * 会话抽屉：不透明实底，无重影
 * - 根部包裹 [WearMaterialTheme]：接入官方 `MotionScheme.expressive()` 与莫奈动态色；
 * - 容器为官方 M3E 页面语言：SettingsScreenScaffold（弧形时间 + ScrollIndicator + EdgeButton 返回）
 *   + TransformingLazyColumn，表冠滚动走骨架内置的 silkyRotary（与设置页同一套吸附与触感）；
 * - 模型切换收成一颗官方 `FilledTonalButton`（显示当前模型与总数）：点按后以官方
 *   `TransformingLazyColumnItemScope.animateItem` + `MotionScheme.expressive()` 弹性位移
 *   从下方飞出全部可用模型（官方 `RadioButton` 单选，选中态来自 [selectedChoiceIndex]）；
 * - 会话条目为双行信息 + 44dp 删除键（二次确认删除，3 秒无操作自动复原）；
 * - 右滑跟手阻尼退出，关动效（LocalAnimationsEnabled=false）时进出与回弹直接落位。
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

    AnimatedVisibility(
        visible = isOpen,
        modifier = modifier.zIndex(40f),
        enter = fadeIn(motionSpec(animationsEnabled, Wear.Motion.base())) +
            slideInHorizontally(motionSpec(animationsEnabled, Wear.Motion.page())) { it },
        exit = fadeOut(motionSpec(animationsEnabled, Wear.Motion.base())) +
            slideOutHorizontally(motionSpec(animationsEnabled, Wear.Motion.page())) { it }
    ) {
        val listState = rememberTransformingLazyColumnState()
        // 每次重新打开抽屉时恢复折叠态，先只露出一颗显示当前模型的按钮
        var modelsExpanded by remember(isOpen) { mutableStateOf(false) }

        // 横滑跟手退出 (左右两向对称，基于增量 delta 累加，杜绝局部坐标递归反向漂移闪烁)
        val dragOffsetX = remember { Animatable(0f) }
        var screenWidthPx by remember { mutableFloatStateOf(384f) }
        // 标题字号按屏宽取档（192dp 真表比 240dp 模拟器少 48dp 可用宽度）
        val screenWidthDp = LocalConfiguration.current.screenWidthDp.toFloat()
        val dismissThresholdPx = with(density) { 50.dp.toPx() }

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

            SessionDrawerModalHost(
                visible = true,
                modifier = Modifier
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Wear.Palette.Bg)
                    .onGloballyPositioned { coords ->
                        screenWidthPx = coords.size.width.toFloat()
                    }
                    // 手势节点不携带位移：位移放在内层，否则"局部坐标 + 自身平移"会互相放大
                    .pointerInput(Unit) {
                        detectHorizontalDragGestures(
                            onDragEnd = {
                                val offset = dragOffsetX.value
                                if (abs(offset) >= dismissThresholdPx) {
                                    // 退场朝手指实际拖拽的方向滑出，而不是固定向右
                                    val direction = if (offset >= 0f) 1f else -1f
                                    scope.launch {
                                        dragOffsetX.animateTo(
                                            direction * screenWidthPx,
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
                                    dragOffsetX.animateTo(0f, motionSpec(animationsEnabled, Wear.Motion.micro()))
                                }
                            },
                            onHorizontalDrag = { change, dragAmount ->
                                // 物理增量累加，手指停下时 dragAmount=0，位移保持不动，绝对无闪烁
                                change.consume()
                                val next = (dragOffsetX.value + dragAmount)
                                    .coerceIn(-screenWidthPx, screenWidthPx)
                                scope.launch {
                                    dragOffsetX.snapTo(next)
                                }
                            }
                        )
                    },
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            translationX = dragOffsetX.value
                            // 位移可正可负，衰减与判定一律按绝对值，左右两向关闭观感一致
                            alpha = (1f - abs(dragOffsetX.value) / (screenWidthPx * 1.5f)).coerceIn(0f, 1f)
                        }
                ) {
                    SettingsScreenScaffold(
                        state = listState,
                        // EdgeButton 返回与头部关闭叉号是同一个动作：滚动开了才出现的月牙返回键
                        onBack = onClose,
                        rowSpacing = SettingsLayout.RowSpacing,
                    ) { motion ->
                        // 顶部标题与关闭键
                        item(key = "header_title") {
                            SettingsRowFrame(index = 0, motion = motion) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = Wear.Space.Md),
                                    horizontalArrangement = Arrangement.spacedBy(Wear.Space.Sm),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    BasicText(
                                        text = stringResource(R.string.ui_drawer_title),
                                        modifier = Modifier.weight(1f),
                                        // 192dp 真表只剩 116dp 给标题，16sp 会把「模型与会话管理」截成
                                        // 「模型与会…」；窄屏降一档到 14sp（见 SessionDrawerHeader）
                                        style = Wear.TextTitle.copy(
                                            fontSize = SessionDrawerHeader
                                                .titleFontSizeSp(screenWidthDp)
                                                .sp
                                        ),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    CloseButton(onClick = onClose)
                                }
                            }
                        }

                        // 分区 1：上下文压缩
                        item(key = "section_compact") {
                            SettingsRowFrame(index = 1, motion = motion) {
                                SettingsGroupLabel(
                                    title = stringResource(R.string.ui_drawer_section_compact)
                                )
                            }
                        }

                        item(key = "action_compact_now") {
                            SettingsRowFrame(index = 2, motion = motion) {
                                SettingsOptionRow(
                                    text = stringResource(R.string.ui_drawer_compact_now),
                                    selected = false,
                                    onClick = {
                                        context.vibrateTick()
                                        onCompactNow()
                                    }
                                )
                            }
                        }

                        // 分区 2：模型管理（平时收成一颗官方 FilledTonalButton，点按后从下方按顺序飞出全部可用模型）
                        item(key = "section_models") {
                            SettingsRowFrame(index = 3, motion = motion) {
                                SettingsGroupLabel(
                                    title = stringResource(R.string.ui_drawer_section_models)
                                )
                            }
                        }

                        item(key = "model_trigger") {
                            val triggerLabel = activeModelLabel ?: stringResource(R.string.ui_drawer_no_models)
                            val triggerHint = if (hasModels) {
                                stringResource(
                                    if (modelsExpanded) {
                                        R.string.ui_drawer_model_count_tap_collapse
                                    } else {
                                        R.string.ui_drawer_model_count_tap_expand
                                    },
                                    availableModels.size
                                )
                            } else {
                                stringResource(R.string.ui_drawer_current_model)
                            }
                            SettingsRowFrame(index = rowIndices.modelTriggerIndex + 3, motion = motion) {
                                FilledTonalButton(
                                    onClick = {
                                        if (hasModels) {
                                            context.vibrateTick()
                                            modelsExpanded = !modelsExpanded
                                        }
                                    },
                                    enabled = hasModels,
                                    colors = if (modelsExpanded) {
                                        ButtonDefaults.filledVariantButtonColors()
                                    } else {
                                        ButtonDefaults.filledTonalButtonColors()
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = SettingsLayout.RowMinHeight),
                                    icon = {
                                        Text(
                                            text = "▾",
                                            modifier = Modifier.graphicsLayer {
                                                rotationZ = chevronRotation
                                            }
                                        )
                                    },
                                    secondaryLabel = {
                                        Text(
                                            text = triggerHint,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = triggerLabel,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                )
                            }
                        }

                        if (modelsExpanded && hasModels) {
                            choiceRows(
                                options = availableModels,
                                // 选中态唯一来源：纯函数映射，不在这里字符串比对绘制
                                selectedIndex = selectedChoiceIndex(availableModels, currentModelName),
                                motion = motion,
                                firstFrameIndex = rowIndices.modelRowsStartIndex + 3,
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

                        // 分区 3：会话管理
                        item(key = "section_sessions") {
                            Box(modifier = Modifier.animateItem(placementSpec = itemPlacementSpec)) {
                                SettingsRowFrame(index = rowIndices.newSessionIndex + 3, motion = motion) {
                                    SettingsGroupLabel(
                                        title = stringResource(R.string.ui_drawer_section_sessions)
                                    )
                                }
                            }
                        }

                        // 新开对话：单行列表项（随模型列表展开/收起平滑让位）
                        item(key = "action_new_session") {
                            Box(modifier = Modifier.animateItem(placementSpec = itemPlacementSpec)) {
                                SettingsRowFrame(index = rowIndices.newSessionIndex + 4, motion = motion) {
                                    SettingsOptionRow(
                                        text = stringResource(R.string.ui_drawer_new_chat),
                                        selected = false,
                                        onClick = onCreateSession,
                                    )
                                }
                            }
                        }

                        // 会话列表：标题 14sp + 次行 12sp + 44dp 删除键
                        itemsIndexed(sessions, key = { _, session -> session.id }) { index, session ->
                            Box(modifier = Modifier.animateItem(placementSpec = itemPlacementSpec)) {
                                SettingsRowFrame(index = rowIndices.sessionRowBase + 4 + index, motion = motion) {
                                    SessionRow(
                                        session = session,
                                        isSelected = session.id == activeSessionId,
                                        onClick = { onSelectSession(session.id) },
                                        onDelete = { onDeleteSession(session.id) }
                                    )
                                }
                            }
                        }

                        // 系统设置入口：抽屉底部的稳定入口，不再依赖"主键上滑且必须够快"这一易被判成长按的手势
                        item(key = "action_settings") {
                            Box(modifier = Modifier.animateItem(placementSpec = itemPlacementSpec)) {
                                SettingsRowFrame(index = rowIndices.sessionRowBase + 4 + sessions.size, motion = motion) {
                                    SettingsOptionRow(
                                        text = stringResource(R.string.ui_drawer_settings),
                                        selected = false,
                                        onClick = onOpenSettings,
                                    )
                                }
                            }
                        }

                        // 圆屏底部预留：脚手架 contentPadding 已给 EdgeButton 留位，
                        // 这里只垫一小段让最后一行滚到底时完整可见。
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
        confirmingDelete -> Wear.Palette.DangerSurface
        isSelected -> Wear.Palette.SurfaceAlt
        else -> Wear.Palette.Surface
    }
    // 描边一律中性：强调色不是装饰线，卡片的边界只表达"这里是一张卡"
    val strokeColor = if (confirmingDelete) Wear.Palette.Danger else Wear.Palette.Border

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
