package com.example.myapplication.presentation.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.wear.compose.foundation.lazy.rememberTransformingLazyColumnState
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.Text
import com.example.myapplication.R
import com.example.myapplication.agent.AgentPreferences
import com.example.myapplication.agent.ChatSession
import com.example.myapplication.agent.ReasoningEffort
import com.example.myapplication.agent.SandboxLevel
import com.example.myapplication.agent.SettingsChangeBus
import com.example.myapplication.agent.ToolApprovalPolicy
import com.example.myapplication.presentation.ui.chat.ModalPointerBlockerScrim
import com.example.myapplication.presentation.ui.chat.WingContainerTransformMath
import com.example.myapplication.presentation.ui.chat.WingMenuHierarchy
import com.example.myapplication.presentation.ui.chat.WingMenuPage
import com.example.myapplication.presentation.ui.chat.WingMenuTransformMath
import com.example.myapplication.presentation.ui.settings.LocalAnimationsEnabled
import com.example.myapplication.presentation.ui.settings.SettingsGroupLabel
import com.example.myapplication.presentation.ui.settings.SettingsHeaderRow
import com.example.myapplication.presentation.ui.settings.SettingsInfoRow
import com.example.myapplication.presentation.ui.settings.SettingsNavRow
import com.example.myapplication.presentation.ui.settings.SettingsRowFrame
import com.example.myapplication.presentation.ui.settings.SettingsScreenScaffold
import com.example.myapplication.presentation.ui.settings.SettingsToggleRow
import com.example.myapplication.presentation.ui.settings.choiceRows
import com.example.myapplication.presentation.ui.settings.motionSpec
import com.example.myapplication.presentation.ui.settings.selectedChoiceIndex
import com.example.myapplication.presentation.ui.settings.vibrateTick
import com.example.myapplication.presentation.ui.theme.Wear
import com.example.myapplication.presentation.ui.theme.dangerContainerColor
import com.example.myapplication.presentation.ui.theme.dangerContentColor
import com.example.myapplication.presentation.ui.metrics.ScreenMetrics
import com.example.myapplication.presentation.ui.metrics.rememberScreenMetrics
import com.example.myapplication.presentation.ui.theme.WearMaterialTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class DrawerMorphPhase { Hidden, Opening, Open }

/**
 * 模型与会话管理独立全屏菜单。
 *
 * 整页就是一整个菜单：骨架、标题、行全部走设置页那一套 —— [SettingsScreenScaffold] 整屏铺开
 * （弧形时间 + 右侧滚动指示器 + 设置页默认内容留白），标题是列表里的第一项（根页用
 * [SettingsGroupLabel]，子页用 [SettingsHeaderRow]），行是 [SettingsNavRow] / [SettingsInfoRow] /
 * [SettingsToggleRow] 并逐行套 [SettingsRowFrame]。抽屉不再持有标题带、行形状、行高、字号或内边距，
 * 那些数字的唯一真源是 SettingsLayout / SettingsType，抽屉只做消费者。
 *
 * 层级只有两层：根页 4 行（模型管理 / 会话管理 / Agent 快捷 / 系统设置），三个二级页（模型 / 会话 / Agent 快捷）。
 * 「关闭」不占行：关闭/返回用的那颗键就是底栏右翼（[CloseButton] / [BackButton]），打开动画播完之后
 * 一直显示在底层原位 —— 它在变形容器之外，不吃内容的透明度，也不随容器缩放。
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
    preferences: AgentPreferences? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val screenMetrics = rememberScreenMetrics()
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
            // 关闭不留动画：位置与尺寸一次性落到终点，透明度与圆角都从这两条通道派生，
            // 于是位置/尺寸/透明度/圆角"一次到位"。必须 snap 到 0f —— 落到别处会让下次
            // isOpen 从 1f 之外起跳，打开动画直接消失（只剩尾帧重演）。
            positionProgress.snapTo(0f)
            sizeProgress.snapTo(0f)
            phase = DrawerMorphPhase.Hidden
        }
    }

    if (phase == DrawerMorphPhase.Hidden) return

    val listState = rememberTransformingLazyColumnState()
    var menu by remember(isOpen) { mutableStateOf(WingMenuHierarchy.initial()) }
    // Agent 快捷是抽屉自己的二级页：右翼共享的 WingMenuPage 只有根/模型/会话三档。
    // 层级判据仍然只有一个（在根页 / 在子页），所以这里用布尔表达，不另立第三套状态机。
    var quickPageOpen by remember(isOpen) { mutableStateOf(false) }

    val dragOffsetX = remember { Animatable(0f) }
    // 初值取窗口实测宽度（px）：旧实现写死 384f，那是 192dp×2.0 的结果，换个密度就错
    var cardWidthPx by remember { mutableFloatStateOf(screenMetrics.widthDp * density.density) }
    val dismissThresholdPx = with(density) { DrawerGestureMath.DismissThresholdDp.toPx() }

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
        val hasModels = !ModelLabels.isEmpty(availableModels)
        val activeModelLabel = remember(currentModelName, availableModels) {
            DrawerModelMenuMath.activeModelDisplayLabel(currentModelName, availableModels).orEmpty()
        }
        val atRoot = WingMenuHierarchy.isRoot(menu) && !quickPageOpen
        val fullscreenBg = MaterialTheme.colorScheme.background
        val pageMorph = remember { Animatable(0f) }
        var prefRevision by remember { mutableStateOf(0) }
        val thinkingEnabled = remember(prefRevision, isOpen) { preferences?.defaultThinkingEnabled ?: true }
        val subAgentEnabled = remember(prefRevision, isOpen) { preferences?.subAgentEnabled ?: false }
        val mcpEnabled = remember(prefRevision, isOpen) { preferences?.isMcpEnabled ?: false }
        val autoSpeak = remember(prefRevision, isOpen) { preferences?.autoSpeakReplies ?: false }
        val reasoningEffort = remember(prefRevision, isOpen) {
            ReasoningEffort.fromStored(preferences?.reasoningEffort)
        }
        val sandboxLevel = remember(prefRevision, isOpen) {
            preferences?.sandboxLevel ?: SandboxLevel.WORKSPACE
        }
        val approvalPolicy = remember(prefRevision, isOpen) {
            preferences?.toolApprovalPolicy ?: ToolApprovalPolicy.RISKY
        }

        val goBackOneLevel: () -> Unit = {
            if (quickPageOpen) {
                quickPageOpen = false
            } else {
                menu = WingMenuHierarchy.back(menu)
            }
        }

        LaunchedEffect(menu.page, quickPageOpen, animationsEnabled) {
            listState.scrollToItem(0)
            val target = if (quickPageOpen) 1f else WingMenuTransformMath.progressTarget(menu.page)
            // 进子页保留形变（那是"打开"方向）；返回直接落位 —— 返回动画按设计全部去掉，
            // 且必须 snap 到目标值，否则下次再进子页会从非 0 的位置起跳。
            if (!animationsEnabled || target <= pageMorph.value) {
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
                // 形变起点是**底栏右翼**：它的坐标属于屏幕（ScreenMetrics），不属于这个容器。
                // 以前用容器 maxWidth/maxHeight 现算，容器一旦不是满屏（浮层/内嵌）起点就和底栏错位。
                val wingStartRect = remember(screenMetrics) {
                    WingContainerTransformMath.rightWingStartRectDp(screenMetrics)
                }
                val fallbackEndRect = remember(containerWidthDp, containerHeightDp) {
                    Rect(0f, 0f, containerWidthDp.value, containerHeightDp.value)
                }

                fun currentMorph() = WingContainerTransformMath.morphTransformOf(
                    start = wingStartRect,
                    end = measuredEndRect.value ?: fallbackEndRect,
                    positionProgress = positionProgress.value,
                    sizeProgress = sizeProgress.value,
                )

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .onGloballyPositioned { coords ->
                            val bounds = coords.boundsInRoot()
                            cardWidthPx = coords.size.width.toFloat()
                                .coerceAtLeast(ScreenMetrics.DrawerCardMinWidthPx)
                            measuredEndRect.value = Rect(
                                bounds.left / density.density,
                                bounds.top / density.density,
                                bounds.right / density.density,
                                bounds.bottom / density.density,
                            )
                        }
                ) {
                    val cornerRadius = WingContainerTransformMath.StartArcRadiusDp *
                        (1f - sizeProgress.value.coerceIn(0f, 1f))
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                val morph = currentMorph()
                                shape = RoundedCornerShape(cornerRadius)
                                clip = sizeProgress.value < 0.99f
                                scaleX = morph.scaleX
                                scaleY = morph.scaleY
                                transformOrigin = TransformOrigin.Center
                                translationX = morph.translationX * density.density + dragOffsetX.value
                                translationY = morph.translationY * density.density
                            }
                            .drawBehind {
                                val surfaceAlpha = (sizeProgress.value / 0.14f).coerceIn(0f, 1f)
                                drawRect(fullscreenBg.copy(alpha = surfaceAlpha))
                            }
                            .pointerInput(isOpen, atRoot) {
                                detectHorizontalDragGestures(
                                    onDragEnd = {
                                        // 方向语义照设置页：根页右滑关闭、子页左滑返回；
                                        // 不过阈值或方向不对一律直接落位，不做回弹动画。
                                        when (
                                            DrawerGestureMath.resolve(
                                                offsetPx = dragOffsetX.value,
                                                thresholdPx = dismissThresholdPx,
                                                isRoot = atRoot,
                                            )
                                        ) {
                                            DrawerGesture.Close -> onClose()
                                            DrawerGesture.Back -> {
                                                scope.launch { dragOffsetX.snapTo(0f) }
                                                goBackOneLevel()
                                            }

                                            DrawerGesture.None -> scope.launch { dragOffsetX.snapTo(0f) }
                                        }
                                    },
                                    onDragCancel = {
                                        scope.launch { dragOffsetX.snapTo(0f) }
                                    },
                                    onHorizontalDrag = { change, dragAmount ->
                                        change.consume()
                                        scope.launch {
                                            dragOffsetX.snapTo(
                                                (dragOffsetX.value + dragAmount).coerceIn(-cardWidthPx, cardWidthPx)
                                            )
                                        }
                                    }
                                )
                            }
                    ) {
                        // 正文内容：整页菜单，从手表顶上开始，标题是列表里的第一项
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer { alpha = currentMorph().contentAlpha }
                        ) {
                            SettingsScreenScaffold(
                                state = listState,
                                onBack = {
                                    if (atRoot) onClose() else goBackOneLevel()
                                },
                                showEdgeButton = false,
                            ) { motion ->
                                item(key = "title") {
                                    if (atRoot) {
                                        SettingsRowFrame(index = 0, motion = motion, playEnter = false) {
                                            SettingsGroupLabel(stringResource(R.string.ui_drawer_title))
                                        }
                                    } else {
                                        SettingsHeaderRow(
                                            title = when {
                                                quickPageOpen -> stringResource(R.string.ui_drawer_quick)
                                                menu.page == WingMenuPage.Model ->
                                                    stringResource(R.string.ui_drawer_section_models)

                                                else -> stringResource(R.string.ui_drawer_section_sessions)
                                            },
                                            motion = motion,
                                            onBack = {
                                                context.vibrateTick()
                                                goBackOneLevel()
                                            },
                                            pillWrapped = true,
                                            pillBorderColor = MaterialTheme.colorScheme.primary,
                                            pillContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                        )
                                    }
                                }

                                when {
                                    quickPageOpen -> {
                                        val prefs = preferences
                                        if (prefs != null) {
                                            DrawerQuickRow.entries.forEachIndexed { index, row ->
                                                item(key = "quick_${row.name}_$index") {
                                                    SettingsRowFrame(
                                                        index = index + 1,
                                                        motion = motion,
                                                        playEnter = false,
                                                    ) {
                                                        when (row) {
                                                            DrawerQuickRow.Thinking -> SettingsToggleRow(
                                                                title = stringResource(R.string.settings_row_default_thinking),
                                                                checked = thinkingEnabled,
                                                                onCheckedChange = { next ->
                                                                    prefs.defaultThinkingEnabled = next
                                                                    SettingsChangeBus.bump()
                                                                    prefRevision++
                                                                },
                                                            )

                                                            DrawerQuickRow.ReasoningEffort -> SettingsNavRow(
                                                                title = stringResource(R.string.settings_row_reasoning_effort),
                                                                value = stringResource(
                                                                    DrawerQuickLabels.reasoningEffortLabel(reasoningEffort)
                                                                ),
                                                                onClick = {
                                                                    context.vibrateTick()
                                                                    prefs.reasoningEffort = DrawerQuickLabels
                                                                        .nextReasoningEffort(reasoningEffort).name
                                                                    SettingsChangeBus.bump()
                                                                    prefRevision++
                                                                },
                                                            )

                                                            DrawerQuickRow.SubAgent -> SettingsToggleRow(
                                                                title = stringResource(R.string.ui_drawer_subagent),
                                                                checked = subAgentEnabled,
                                                                onCheckedChange = { next ->
                                                                    prefs.subAgentEnabled = next
                                                                    SettingsChangeBus.bump()
                                                                    prefRevision++
                                                                },
                                                            )

                                                            DrawerQuickRow.Mcp -> SettingsToggleRow(
                                                                title = stringResource(R.string.settings_row_mcp_enabled),
                                                                checked = mcpEnabled,
                                                                onCheckedChange = { next ->
                                                                    prefs.isMcpEnabled = next
                                                                    SettingsChangeBus.bump()
                                                                    prefRevision++
                                                                },
                                                            )

                                                            DrawerQuickRow.Sandbox -> SettingsNavRow(
                                                                title = stringResource(R.string.ui_drawer_sandbox_level),
                                                                value = stringResource(
                                                                    DrawerQuickLabels.sandboxLabel(sandboxLevel)
                                                                ),
                                                                onClick = {
                                                                    context.vibrateTick()
                                                                    prefs.sandboxLevel =
                                                                        DrawerQuickLabels.nextSandbox(sandboxLevel)
                                                                    SettingsChangeBus.bump()
                                                                    prefRevision++
                                                                },
                                                            )

                                                            DrawerQuickRow.Approval -> SettingsNavRow(
                                                                title = stringResource(R.string.ui_drawer_tool_approval),
                                                                value = stringResource(
                                                                    DrawerQuickLabels.approvalLabel(approvalPolicy)
                                                                ),
                                                                onClick = {
                                                                    context.vibrateTick()
                                                                    prefs.toolApprovalPolicy =
                                                                        DrawerQuickLabels.nextApproval(approvalPolicy)
                                                                    SettingsChangeBus.bump()
                                                                    prefRevision++
                                                                },
                                                            )

                                                            DrawerQuickRow.AutoSpeak -> SettingsToggleRow(
                                                                title = stringResource(R.string.settings_row_auto_speak),
                                                                checked = autoSpeak,
                                                                onCheckedChange = { next ->
                                                                    prefs.autoSpeakReplies = next
                                                                    SettingsChangeBus.bump()
                                                                    prefRevision++
                                                                },
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    menu.page == WingMenuPage.Model -> {
                                        item(key = "model_hero") {
                                            SettingsRowFrame(index = 1, motion = motion, playEnter = false) {
                                                SettingsInfoRow(
                                                    title = stringResource(R.string.ui_drawer_current_model),
                                                    value = activeModelLabel.ifBlank {
                                                        stringResource(R.string.ui_drawer_no_models)
                                                    },
                                                    subtitle = if (hasModels) {
                                                        stringResource(
                                                            R.string.ui_drawer_model_count,
                                                            availableModels.size,
                                                        )
                                                    } else {
                                                        null
                                                    },
                                                    valueColor = MaterialTheme.colorScheme.primary,
                                                )
                                            }
                                        }
                                        if (hasModels) {
                                            val selectedIdx = selectedChoiceIndex(availableModels, currentModelName)
                                            choiceRows(
                                                options = availableModels,
                                                selectedIndex = selectedIdx,
                                                motion = motion,
                                                keyOf = { "model_$it" },
                                                labelOf = { ModelLabels.label(it) },
                                                firstFrameIndex = 2,
                                                itemModifier = { _ ->
                                                    Modifier.animateItem(
                                                        fadeInSpec = itemFadeInSpec,
                                                        placementSpec = itemPlacementSpec,
                                                        fadeOutSpec = itemFadeOutSpec,
                                                    )
                                                },
                                                onPick = { model ->
                                                    onSelectModel?.invoke(model)
                                                }
                                            )
                                        }
                                    }

                                    menu.page == WingMenuPage.Session -> {
                                        item(key = "session_compact") {
                                            SettingsRowFrame(index = 1, motion = motion, playEnter = false) {
                                                SettingsNavRow(
                                                    title = stringResource(R.string.ui_drawer_compact_now),
                                                    value = "",
                                                    onClick = {
                                                        context.vibrateTick()
                                                        onCompactNow()
                                                    },
                                                )
                                            }
                                        }
                                        item(key = "session_new") {
                                            SettingsRowFrame(index = 2, motion = motion, playEnter = false) {
                                                SettingsNavRow(
                                                    title = stringResource(R.string.ui_drawer_new_chat),
                                                    value = "",
                                                    onClick = {
                                                        context.vibrateTick()
                                                        onCreateSession()
                                                    },
                                                )
                                            }
                                        }
                                        items(
                                            count = sessions.size,
                                            key = { idx -> "session_${sessions[idx].id}" }
                                        ) { idx ->
                                            val session = sessions[idx]
                                            SettingsRowFrame(index = idx + 3, motion = motion, playEnter = false) {
                                                SessionRow(
                                                    session = session,
                                                    isSelected = session.id == activeSessionId,
                                                    onClick = { onSelectSession(session.id) },
                                                    onDelete = { onDeleteSession(session.id) }
                                                )
                                            }
                                        }
                                        // 与根页那颗「系统设置」并存：会话页尾也留一个出口（HEAD 的既有行为，
                                        // QuickMenuAndInboxTest 从会话子页一路点到这里，删除等于让用户翻回根页）。
                                        item(key = "session_settings") {
                                            SettingsRowFrame(
                                                index = sessions.size + 3,
                                                motion = motion,
                                                playEnter = false,
                                            ) {
                                                SettingsNavRow(
                                                    title = stringResource(R.string.ui_drawer_settings),
                                                    value = "",
                                                    onClick = {
                                                        context.vibrateTick()
                                                        onOpenSettings()
                                                    },
                                                )
                                            }
                                        }
                                    }

                                    else -> {
                                        // 根页瘦身：关闭交给底层常驻键，这里剩四个入口（三个二级页 + 系统设置）。
                                        // 行高由设置页行原语给出。
                                        val rootRows = DrawerRootRow.entries.filter {
                                            it != DrawerRootRow.AgentQuick || preferences != null
                                        }
                                        rootRows.forEachIndexed { index, row ->
                                            item(key = "root_${row.name}") {
                                                val childProgress = WingMenuTransformMath.childProgress(
                                                    progress = pageMorph.value,
                                                    index = index,
                                                    count = rootRows.size,
                                                )
                                                val rowModifier = Modifier.graphicsLayer {
                                                    alpha = (1f - 0.15f * childProgress).coerceIn(0f, 1f)
                                                }
                                                SettingsRowFrame(
                                                    index = index + 1,
                                                    motion = motion,
                                                    playEnter = false,
                                                ) {
                                                    when (row) {
                                                        DrawerRootRow.Models -> SettingsNavRow(
                                                            title = stringResource(R.string.ui_drawer_section_models),
                                                            subtitle = activeModelLabel.ifBlank {
                                                                stringResource(R.string.ui_drawer_no_models)
                                                            },
                                                            value = "",
                                                            modifier = rowModifier,
                                                            onClick = {
                                                                context.vibrateTick()
                                                                menu = WingMenuHierarchy.enter(menu, WingMenuPage.Model)
                                                            },
                                                        )

                                                        DrawerRootRow.Sessions -> SettingsNavRow(
                                                            title = stringResource(R.string.ui_drawer_section_sessions),
                                                            subtitle = stringResource(
                                                                R.string.ui_drawer_sessions_count,
                                                                sessions.size,
                                                            ),
                                                            value = "",
                                                            modifier = rowModifier,
                                                            onClick = {
                                                                context.vibrateTick()
                                                                menu = WingMenuHierarchy.enter(menu, WingMenuPage.Session)
                                                            },
                                                        )

                                                        DrawerRootRow.AgentQuick -> SettingsNavRow(
                                                            title = stringResource(R.string.ui_drawer_quick),
                                                            value = "",
                                                            modifier = rowModifier,
                                                            onClick = {
                                                                context.vibrateTick()
                                                                quickPageOpen = true
                                                            },
                                                        )

                                                        DrawerRootRow.Settings -> SettingsNavRow(
                                                            title = stringResource(R.string.ui_drawer_settings),
                                                            value = "",
                                                            modifier = rowModifier,
                                                            onClick = {
                                                                context.vibrateTick()
                                                                onOpenSettings()
                                                            },
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }

                                // 键位留白：常驻键住在底栏右翼的位置，列表滚到底时最后一行不许压在它上面
                                item(key = "key_clearance") {
                                    Spacer(modifier = Modifier.height(WingContainerTransformMath.BarHeightDp))
                                }
                            }
                        }
                    }

                    // 底层常驻键：在变形容器之外、内容的透明度之外 —— 打开动画播完之后一直显示在原位，
                    // 关闭时抽屉整页落位，真右翼在同一处接手。
                    val keyModifier = Modifier.offset {
                        IntOffset(
                            (wingStartRect.center.x.dp - BottomBarVisualMetrics.WingVisualDiameter / 2).roundToPx(),
                            (wingStartRect.center.y.dp - BottomBarVisualMetrics.WingVisualDiameter / 2).roundToPx(),
                        )
                    }
                    if (atRoot) {
                        CloseButton(
                            onClick = {
                                context.vibrateTick()
                                onClose()
                            },
                            modifier = keyModifier,
                        )
                    } else {
                        BackButton(
                            onClick = {
                                context.vibrateTick()
                                goBackOneLevel()
                            },
                            modifier = keyModifier,
                        )
                    }
                }
            }

            BackHandler {
                if (atRoot) onClose() else goBackOneLevel()
            }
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
    var confirmingDelete by remember(session.id) { mutableStateOf(false) }

    LaunchedEffect(session.id, confirmingDelete) {
        if (confirmingDelete) {
            delay(3000)
            confirmingDelete = false
        }
    }

    val containerColor = when {
        // 武装态 = 主题唯一的危险容器档（tonal 政策），与设置页清空记忆同一套
        confirmingDelete -> dangerContainerColor()
        isSelected -> MaterialTheme.colorScheme.primaryContainer
        else -> MaterialTheme.colorScheme.surfaceContainer
    }

    // 与设置页同一条行原语（胶囊 / 行高 / 内边距全取 SettingsLayout），只把删除确认塞进 trailing
    SettingsNavRow(
        title = if (confirmingDelete) stringResource(R.string.ui_drawer_delete_confirm) else session.title,
        value = if (confirmingDelete) "" else timeStr,
        onClick = onClick,
        enabled = !confirmingDelete,
        containerColor = containerColor,
        leading = {
            // 当前会话唯一高亮标记点（6dp）
            Box(
                modifier = Modifier
                    .size(Wear.Size.StatusBlock)
                    .clip(CircleShape)
                    .background(if (isSelected) Wear.Accent else MaterialTheme.colorScheme.outline)
            )
        },
        trailing = {
            if (confirmingDelete) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Wear.Space.Xs)
                ) {
                    ConfirmDeleteButton(
                        label = stringResource(R.string.ui_common_delete),
                        color = dangerContentColor(),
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
                }
            } else {
                DeleteButton(onClick = { confirmingDelete = true })
            }
        },
    )
}

/**
 * 根页的常驻键：就是底栏那颗右翼，根页点它关抽屉。
 *
 * 热区只取可见圆（34dp）：再大一圈就会把旁边一行的尾部控件（会话的删除叉号）的点击抢走。
 */
@Composable
private fun CloseButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    val closeDescription = stringResource(R.string.ui_drawer_close)
    Box(
        modifier = modifier
            .size(BottomBarVisualMetrics.WingVisualDiameter)
            .clip(CircleShape)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = closeDescription },
        contentAlignment = Alignment.Center
    ) {
        WingKeySurface()
    }
}

/** 子页的常驻键：同一颗右翼，子页点它返回上一级。 */
@Composable
private fun BackButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    val backDescription = stringResource(R.string.ui_drawer_back)
    Box(
        modifier = modifier
            .size(BottomBarVisualMetrics.WingVisualDiameter)
            .clip(CircleShape)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = backDescription },
        contentAlignment = Alignment.Center
    ) {
        WingKeySurface()
    }
}

/** 常驻键的表面：与底栏右翼落定态同一套颜色（深面 + 细描边 + 主题主色图标）。 */
@Composable
private fun WingKeySurface() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        MinimalistLayersIcon(tint = MaterialTheme.colorScheme.primary)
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
private fun CrossMark(color: Color) {
    Canvas(modifier = Modifier.size(10.dp)) {
        val stroke = 1.6.dp.toPx()
        drawLine(color, Offset(0f, 0f), Offset(size.width, size.height), stroke, StrokeCap.Round)
        drawLine(color, Offset(size.width, 0f), Offset(0f, size.height), stroke, StrokeCap.Round)
    }
}

// ---------------------------------------------------------------------------
// 抽屉的行序 / 手势 / 取值文案：全部是纯函数，单测钉住语义，UI 只做消费者。
// ---------------------------------------------------------------------------

/**
 * 根页条目，顺序即自上而下。
 *
 * 瘦身的判据就写在这里：根页只留四个入口。「关闭」不占行（底层常驻键就是关闭）；
 * 「系统设置」留在根页 —— 它是离开抽屉的入口，藏进二级页等于让用户多翻一层。行高仍由设置页行原语给 56dp。
 */
internal enum class DrawerRootRow { Models, Sessions, AgentQuick, Settings }

/** Agent 快捷二级页的条目，顺序即自上而下（与设置页同义的项复用 settings_* 文案）。 */
internal enum class DrawerQuickRow { Thinking, ReasoningEffort, SubAgent, Mcp, Sandbox, Approval, AutoSpeak }

/** 松手时的手势结论。 */
internal enum class DrawerGesture { None, Close, Back }

/**
 * 横滑手势判定。
 *
 * 方向语义照设置页：根页只认右滑关闭，子页只认左滑返回；其余情况（方向不对、距离不足）
 * 一律返回 DrawerGesture.None 直接落回原位。做成纯函数是为了让"阈值本身算不算过线"
 * 这类边界可以被断言，而不是埋在一个闭包里。
 */
internal object DrawerGestureMath {

    /** 触发阈值：与旧实现一致（46dp）。 */
    val DismissThresholdDp: Dp = 46.dp

    fun resolve(offsetPx: Float, thresholdPx: Float, isRoot: Boolean): DrawerGesture = when {
        isRoot && offsetPx >= thresholdPx -> DrawerGesture.Close
        !isRoot && offsetPx <= -thresholdPx -> DrawerGesture.Back
        else -> DrawerGesture.None
    }
}

/**
 * 快捷页取值档位的文案与循环。
 *
 * 文案只认设置页已有的键：推理档位复用 settings_reasoning_*，避免"推理深度 / 推理努力"
 * 这种同一件事两个名字的老问题；沙箱与审批在设置页没有同名行，才各立一组 ui_drawer_* 键。
 */
internal object DrawerQuickLabels {

    fun reasoningEffortLabel(effort: ReasoningEffort): Int = when (effort) {
        ReasoningEffort.NONE -> R.string.settings_reasoning_off
        ReasoningEffort.LOW -> R.string.settings_reasoning_low
        ReasoningEffort.MEDIUM -> R.string.settings_reasoning_medium
        ReasoningEffort.HIGH -> R.string.settings_reasoning_high
    }

    /** 循环顺序：关闭 → 低 → 中 → 高 → 关闭（点击一次前进一档）。 */
    fun nextReasoningEffort(effort: ReasoningEffort): ReasoningEffort {
        val order = ReasoningEffort.entries
        return order[(order.indexOf(effort) + 1) % order.size]
    }

    fun sandboxLabel(level: SandboxLevel): Int = when (level) {
        SandboxLevel.READ_ONLY -> R.string.ui_drawer_sandbox_read_only
        SandboxLevel.WORKSPACE -> R.string.ui_drawer_sandbox_workspace
        SandboxLevel.FULL -> R.string.ui_drawer_sandbox_full
    }

    fun nextSandbox(level: SandboxLevel): SandboxLevel {
        val order = SandboxLevel.entries
        return order[(order.indexOf(level) + 1) % order.size]
    }

    fun approvalLabel(policy: ToolApprovalPolicy): Int = when (policy) {
        ToolApprovalPolicy.ALWAYS -> R.string.ui_drawer_approval_always
        ToolApprovalPolicy.RISKY -> R.string.ui_drawer_approval_risky
        ToolApprovalPolicy.NEVER -> R.string.ui_drawer_approval_never
    }

    fun nextApproval(policy: ToolApprovalPolicy): ToolApprovalPolicy {
        val order = ToolApprovalPolicy.entries
        return order[(order.indexOf(policy) + 1) % order.size]
    }
}
