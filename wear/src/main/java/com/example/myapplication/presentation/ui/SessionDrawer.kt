package com.example.myapplication.presentation.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.ui.draw.clipToBounds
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
import androidx.wear.compose.material3.SwitchButton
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
import com.example.myapplication.presentation.ui.chat.WingDialogCardMetrics
import com.example.myapplication.presentation.ui.chat.WingMenuHierarchy
import com.example.myapplication.presentation.ui.chat.WingMenuPage
import com.example.myapplication.presentation.ui.chat.WingMenuTransformMath
import com.example.myapplication.presentation.ui.settings.LocalAnimationsEnabled
import com.example.myapplication.presentation.ui.settings.SettingsInfoRow
import com.example.myapplication.presentation.ui.settings.SettingsLayout
import com.example.myapplication.presentation.ui.settings.SettingsNavRow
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
 * 模型与会话管理独立全屏菜单（纯 Google Wear Material 3 重写 + Agent 快捷控制台）。
 *
 * 点击右翼按钮后，从右翼位置（[WingContainerTransformMath.rightWingStartRectDp]）通过弹性容器变形
 * 平滑展开至**全屏独立页面**（消除小浮窗内嵌拥挤感）；内部完全采用官方 Wear M3 [Card]、
 * [SwitchButton]、[FilledTonalButton]、[Button] 与 [RadioButton]，并在主页补充常用 Agent
 * 快捷开关（深度思考规划 / 推理深度 / 子代理协作 / MCP / 自动播报 / 沙箱权限）。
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
        val fullscreenBg = MaterialTheme.colorScheme.background
        val wingGlyphTint = MaterialTheme.colorScheme.primary
        val pageMorph = remember { Animatable(WingMenuTransformMath.progressTarget(menu.page)) }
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
                            cardWidthPx = coords.size.width.toFloat().coerceAtLeast(180f)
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

                        // 正文内容（纯 Google Wear M3 独立全屏页面层级与常用 Agent 快捷功能）
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer { alpha = currentMorph().contentAlpha }
                                // 底部必须留出 8dp 以上安全距：全屏化之后列表 viewport 会一直延伸到
                                // 屏底，192dp 圆屏的最后一行 boundsInRoot.bottom 会等于 190dp，
                                // 正好落在圆弧之外（WingMenuPageFitTest 钉住 ≤184dp）。
                                .padding(
                                    top = if (compactPage) 6.dp else 12.dp,
                                    bottom = if (compactPage) 10.dp else 2.dp
                                ),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            SessionDrawerHeaderRow(
                                // 标题栏压在最上层并自带实底：任何滚动位置都不透字（A1）
                                modifier = Modifier
                                    .zIndex(1f)
                                    .background(fullscreenBg),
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
                                horizontalPaddingDp = SessionDrawerHeader.headerHorizontalPaddingDp(
                                    layoutScreenWidthDp,
                                    showBack = !isRoot,
                                ),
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
                                    // 列表必须被裁在自己的盒子里：TransformingLazyColumn 的缩放入场
                                    // 会画出边界外，滚起来就压到标题上（A1 真机证据）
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
                                            if (preferences != null) {
                                                item(key = "agent_quick_label") {
                                                    Text(
                                                        text = "Agent 快捷",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                                                    )
                                                }
                                                item(key = "quick_thinking_plan") {
                                                    SwitchButton(
                                                        checked = thinkingEnabled,
                                                        onCheckedChange = { next ->
                                                            context.vibrateTick()
                                                            preferences.defaultThinkingEnabled = next
                                                            SettingsChangeBus.bump()
                                                            prefRevision++
                                                        },
                                                        modifier = Modifier.fillMaxWidth().heightIn(min = SettingsLayout.RowMinHeight),
                                                        label = {
                                                            Text(
                                                                text = "深度规划与思考",
                                                                maxLines = 1,
                                                                overflow = TextOverflow.Ellipsis
                                                            )
                                                        }
                                                    )
                                                }
                                                item(key = "quick_reasoning_effort") {
                                                    val nextEffort = when (reasoningEffort) {
                                                        ReasoningEffort.NONE -> ReasoningEffort.LOW
                                                        ReasoningEffort.LOW -> ReasoningEffort.MEDIUM
                                                        ReasoningEffort.MEDIUM -> ReasoningEffort.HIGH
                                                        ReasoningEffort.HIGH -> ReasoningEffort.NONE
                                                    }
                                                    val effortLabel = when (reasoningEffort) {
                                                        ReasoningEffort.NONE -> "关闭"
                                                        ReasoningEffort.LOW -> "轻量"
                                                        ReasoningEffort.MEDIUM -> "均衡"
                                                        ReasoningEffort.HIGH -> "深度"
                                                    }
                                                    FilledTonalButton(
                                                        onClick = {
                                                            context.vibrateTick()
                                                            preferences.reasoningEffort = nextEffort.name
                                                            SettingsChangeBus.bump()
                                                            prefRevision++
                                                        },
                                                        modifier = Modifier.fillMaxWidth().heightIn(min = SettingsLayout.RowMinHeight),
                                                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                                    ) {
                                                        Row(
                                                            modifier = Modifier.fillMaxWidth(),
                                                            horizontalArrangement = Arrangement.SpaceBetween,
                                                            verticalAlignment = Alignment.CenterVertically
                                                        ) {
                                                            Text(text = "推理深度", maxLines = 1)
                                                            Text(
                                                                text = effortLabel,
                                                                color = MaterialTheme.colorScheme.primary,
                                                                maxLines = 1
                                                            )
                                                        }
                                                    }
                                                }
                                                item(key = "quick_subagent") {
                                                    SwitchButton(
                                                        checked = subAgentEnabled,
                                                        onCheckedChange = { next ->
                                                            context.vibrateTick()
                                                            preferences.subAgentEnabled = next
                                                            SettingsChangeBus.bump()
                                                            prefRevision++
                                                        },
                                                        modifier = Modifier.fillMaxWidth().heightIn(min = SettingsLayout.RowMinHeight),
                                                        label = {
                                                            Text(
                                                                text = "子代理协同",
                                                                maxLines = 1,
                                                                overflow = TextOverflow.Ellipsis
                                                            )
                                                        }
                                                    )
                                                }
                                                item(key = "quick_mcp") {
                                                    SwitchButton(
                                                        checked = mcpEnabled,
                                                        onCheckedChange = { next ->
                                                            context.vibrateTick()
                                                            preferences.isMcpEnabled = next
                                                            SettingsChangeBus.bump()
                                                            prefRevision++
                                                        },
                                                        modifier = Modifier.fillMaxWidth().heightIn(min = SettingsLayout.RowMinHeight),
                                                        label = {
                                                            Text(
                                                                text = "MCP 外部工具",
                                                                maxLines = 1,
                                                                overflow = TextOverflow.Ellipsis
                                                            )
                                                        }
                                                    )
                                                }
                                                item(key = "quick_sandbox") {
                                                    val nextSandbox = when (sandboxLevel) {
                                                        SandboxLevel.READ_ONLY -> SandboxLevel.WORKSPACE
                                                        SandboxLevel.WORKSPACE -> SandboxLevel.FULL
                                                        SandboxLevel.FULL -> SandboxLevel.READ_ONLY
                                                    }
                                                    val sandboxLabel = when (sandboxLevel) {
                                                        SandboxLevel.READ_ONLY -> "只读"
                                                        SandboxLevel.WORKSPACE -> "工作区"
                                                        SandboxLevel.FULL -> "全权限"
                                                    }
                                                    FilledTonalButton(
                                                        onClick = {
                                                            context.vibrateTick()
                                                            preferences.sandboxLevel = nextSandbox
                                                            SettingsChangeBus.bump()
                                                            prefRevision++
                                                        },
                                                        modifier = Modifier.fillMaxWidth().heightIn(min = SettingsLayout.RowMinHeight),
                                                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                                    ) {
                                                        Row(
                                                            modifier = Modifier.fillMaxWidth(),
                                                            horizontalArrangement = Arrangement.SpaceBetween,
                                                            verticalAlignment = Alignment.CenterVertically
                                                        ) {
                                                            Text(text = "执行权限", maxLines = 1)
                                                            Text(
                                                                text = sandboxLabel,
                                                                color = MaterialTheme.colorScheme.primary,
                                                                maxLines = 1
                                                            )
                                                        }
                                                    }
                                                }
                                                item(key = "quick_approval_policy") {
                                                    val nextPolicy = when (approvalPolicy) {
                                                        ToolApprovalPolicy.ALWAYS -> ToolApprovalPolicy.RISKY
                                                        ToolApprovalPolicy.RISKY -> ToolApprovalPolicy.NEVER
                                                        ToolApprovalPolicy.NEVER -> ToolApprovalPolicy.ALWAYS
                                                    }
                                                    val policyLabel = when (approvalPolicy) {
                                                        ToolApprovalPolicy.ALWAYS -> "全确认"
                                                        ToolApprovalPolicy.RISKY -> "仅高风险"
                                                        ToolApprovalPolicy.NEVER -> "自动放行"
                                                    }
                                                    FilledTonalButton(
                                                        onClick = {
                                                            context.vibrateTick()
                                                            preferences.toolApprovalPolicy = nextPolicy
                                                            SettingsChangeBus.bump()
                                                            prefRevision++
                                                        },
                                                        modifier = Modifier.fillMaxWidth().heightIn(min = SettingsLayout.RowMinHeight),
                                                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                                    ) {
                                                        Row(
                                                            modifier = Modifier.fillMaxWidth(),
                                                            horizontalArrangement = Arrangement.SpaceBetween,
                                                            verticalAlignment = Alignment.CenterVertically
                                                        ) {
                                                            Text(text = "工具审批", maxLines = 1)
                                                            Text(
                                                                text = policyLabel,
                                                                color = MaterialTheme.colorScheme.primary,
                                                                maxLines = 1
                                                            )
                                                        }
                                                    }
                                                }
                                                item(key = "quick_autospeak") {
                                                    SwitchButton(
                                                        checked = autoSpeak,
                                                        onCheckedChange = { next ->
                                                            context.vibrateTick()
                                                            preferences.autoSpeakReplies = next
                                                            SettingsChangeBus.bump()
                                                            prefRevision++
                                                        },
                                                        modifier = Modifier.fillMaxWidth().heightIn(min = SettingsLayout.RowMinHeight),
                                                        label = {
                                                            Text(
                                                                text = "语音自动播报",
                                                                maxLines = 1,
                                                                overflow = TextOverflow.Ellipsis
                                                            )
                                                        }
                                                    )
                                                }
                                                item(key = "root_settings_btn") {
                                                    FilledTonalButton(
                                                        onClick = {
                                                            context.vibrateTick()
                                                            onOpenSettings()
                                                        },
                                                        modifier = Modifier.fillMaxWidth().heightIn(min = SettingsLayout.RowMinHeight),
                                                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                                    ) {
                                                        Text(
                                                            text = stringResource(R.string.ui_drawer_settings),
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    }
                                                }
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

/**
 * 抽屉导航行：**直接复用设置页的行原语**（[SettingsNavRow]）。
 *
 * 这一页以前是自绘的 18dp 圆角卡 + chevron，和设置页的 50% 胶囊、56dp 行高、14dp 内边距
 * 全都不一样，于是同一个应用里出现两套行语言（主人原话："照搬设置页，不许自己做"）。
 * 保留的只有数据与回调：[badgeText] 落到设置行右侧的取值列，chevron 按设置页语义去掉。
 */
@Composable
private fun M3DrawerNavCard(
    title: String,
    subtitle: String?,
    badgeText: String?,
    compact: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    // 与设置页同一套视觉语言：50% 胶囊 + 14dp 内边距 + 右列取值。
    // 高度不取 SettingsNavRow 的 56dp：192dp 圆屏的悬浮页要在不滚动的前提下塞进
    // 标题 + 两个大条目（WingMenuPageFitTest 钉住 boundsInRoot.bottom ≤ 184dp），
    // 所以这里保留本页的紧凑高度，只统一形状与排版。
    Card(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = if (compact) 42.dp else SettingsLayout.RowMinHeight),
        shape = RoundedCornerShape(percent = 50),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            contentColor = MaterialTheme.colorScheme.onSurface
        ),
        contentPadding = SettingsLayout.RowContentPadding
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontSize = if (compact) 14.sp else 16.sp,
                    ),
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
    // 与设置页同一套胶囊几何（50% 圆角 + 56dp 下限 + 14dp 内边距），不再自绘 16dp 小方块
    // 与设置页同一套胶囊形状；高度沿用本页紧凑档（同上：192dp 不滚动要放得下）
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = if (compact) 36.dp else SettingsLayout.RowMinHeight)
            .clip(RoundedCornerShape(percent = 50))
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .padding(horizontal = SettingsLayout.RowPadding, vertical = if (compact) 6.dp else 10.dp),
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
                style = if (compact) MaterialTheme.typography.bodyMedium else MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (hasModels) {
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
                }
            } else {
                DeleteButton(onClick = { confirmingDelete = true })
            }
        },
    )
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
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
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
