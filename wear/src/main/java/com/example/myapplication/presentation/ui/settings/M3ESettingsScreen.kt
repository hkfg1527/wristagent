package com.example.myapplication.presentation.ui.settings

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableFloatState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.wear.compose.foundation.lazy.TransformingLazyColumnState
import androidx.wear.compose.foundation.lazy.itemsIndexed
import androidx.wear.compose.foundation.lazy.rememberTransformingLazyColumnState
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.Text
import com.example.myapplication.R
import com.example.myapplication.presentation.RotaryBus

/** M3E 页的表冠阀门持有者：与终端页互斥地各自持有，退出必须释放。 */
private const val M3EValveOwner = "settings-m3e"

/** 三层路由：分区列表 → 分区内的行 → 单项详情页。 */
internal sealed interface M3ERoute {
    data object Sections : M3ERoute
    data class Section(val id: SettingsSectionId) : M3ERoute
    data class Detail(val key: SettingsKey) : M3ERoute
}

internal fun initialRouteFor(initialSection: SettingsSectionId?): M3ERoute =
    if (initialSection == null) M3ERoute.Sections else M3ERoute.Section(initialSection)

private fun M3ERoute.depth(): Int = when (this) {
    M3ERoute.Sections -> SettingsRouteDepth.Sections
    is M3ERoute.Section -> SettingsRouteDepth.Section
    is M3ERoute.Detail -> SettingsRouteDepth.Detail
}

/**
 * 官方 M3E 外观的设置页（莫奈动态色彩 + 60fps 单胶囊 GPU 变形 + 触摸/表冠双模曲线）。
 */
@Composable
fun M3ESettingsScreen(
    store: SettingsStore,
    onBack: () -> Unit,
    initialSection: SettingsSectionId? = null,
) {
    val context = LocalContext.current
    var values by remember { mutableStateOf(store.snapshot()) }
    val sections = remember(values) { buildSettingsSections(values) }
    var route by remember(initialSection) { mutableStateOf(initialRouteFor(initialSection)) }
    val sectionsState = rememberTransformingLazyColumnState()
    val pullProgress = remember { mutableFloatStateOf(0f) }
    var pillOrigin by remember { mutableStateOf<PillMorphOrigin?>(null) }
    val pillController = remember { PillMorphController() }

    fun refresh() {
        values = store.snapshot()
    }

    LaunchedEffect(route) { refresh() }

    DisposableEffect(Unit) {
        RotaryBus.acquire(M3EValveOwner)
        onDispose { RotaryBus.release(M3EValveOwner) }
    }

    val goBack: () -> Unit = {
        route = when (val current = route) {
            M3ERoute.Sections -> {
                onBack()
                M3ERoute.Sections
            }
            is M3ERoute.Section -> M3ERoute.Sections
            is M3ERoute.Detail -> sections.sectionOfKey(current.key)?.let { M3ERoute.Section(it.id) }
                ?: M3ERoute.Sections
        }
    }
    BackHandler(onBack = goBack)

    SettingsRouteHost(
        target = route,
        modifier = Modifier
            .fillMaxSize()
            .settingsGestureBack(
                enabled = true,
                isAtTop = { route == M3ERoute.Sections && !sectionsState.canScrollBackward },
                onBack = goBack,
                pullProgress = pullProgress,
            ),
        motionOf = { from, to -> routeMotion(from.depth(), to.depth()) },
        pillOrigin = pillOrigin,
        sectionIdOf = { r -> (r as? M3ERoute.Section)?.id },
        isSectionsRoot = { r -> r is M3ERoute.Sections },
        pillController = pillController,
    ) { current ->
        when (current) {
            M3ERoute.Sections -> M3ESectionsPage(
                sections = sections,
                values = values,
                state = sectionsState,
                pullProgress = pullProgress,
                pillController = pillController,
                onOpen = { sectionId, origin ->
                    pillOrigin = origin
                    route = M3ERoute.Section(sectionId)
                },
                onBack = onBack,
            )

            is M3ERoute.Section -> {
                val section = sections.firstOrNull { it.id == current.id }
                if (section == null) {
                    route = M3ERoute.Sections
                } else {
                    M3ESectionPage(
                        section = section,
                        pillController = pillController,
                        onToggle = { key, on ->
                            store.applyToggle(key, on)
                            refresh()
                        },
                        onOpenDetail = { route = M3ERoute.Detail(it) },
                        onBack = { route = M3ERoute.Sections },
                    )
                }
            }

            is M3ERoute.Detail -> {
                val item = sections.itemOf(current.key)
                if (item == null) {
                    route = M3ERoute.Sections
                } else {
                    val back = {
                        route = sections.sectionOfKey(item.key)?.let { M3ERoute.Section(it.id) }
                            ?: M3ERoute.Sections
                    }
                    when (val control = item.control) {
                        is SettingControl.Number -> M3ENumberPage(
                            item = item,
                            control = control,
                            onValueChange = { next ->
                                store.applyNumber(item.key, next)
                                refresh()
                            },
                            onBack = back,
                        )

                        is SettingControl.Choice -> M3EChoicePage(
                            item = item,
                            control = control,
                            onPick = { picked ->
                                when (item.key) {
                                    SettingsKey.FONT_SCALE -> {
                                        FontScaleTier.entries.firstOrNull { it.name == picked }
                                            ?.let { applyFontScaleTier(context, it) }
                                        store.applyChoice(item.key, picked)
                                    }
                                    SettingsKey.ACCENT_PRESET -> {
                                        if (picked == "MONET") {
                                            applyMonetAccent(context)
                                        } else {
                                            AccentPreset.entries.firstOrNull { it.name == picked }
                                                ?.let { applyAccentPreset(context, it) }
                                        }
                                        store.applyChoice(item.key, picked)
                                    }
                                    SettingsKey.PROVIDER_PROFILE -> {
                                        store.applyChoice(item.key, picked)
                                        store.applyProviderProfile(picked)
                                    }
                                    else -> store.applyChoice(item.key, picked)
                                }
                                refresh()
                                back()
                            },
                            onBack = back,
                        )

                        is SettingControl.Text -> M3ETextPage(
                            item = item,
                            onSave = { text ->
                                store.applyText(item.key, text)
                                refresh()
                                back()
                            },
                            onBack = back,
                        )

                        is SettingControl.Toggle -> {
                            route = sections.sectionOfKey(item.key)?.let { M3ERoute.Section(it.id) }
                                ?: M3ERoute.Sections
                        }

                        is SettingControl.Info -> M3EInfoPage(
                            item = item,
                            control = control,
                            onBack = back,
                        )

                        is SettingControl.ModelTuning -> M3EModelTuningPage(
                            item = item,
                            control = control,
                            onSaveTuning = { next ->
                                store.saveModelConfig(next)
                                refresh()
                            },
                            onBack = back,
                        )

                        is SettingControl.Action -> M3EActionPage(
                            item = item,
                            control = control,
                            onFetchModels = {
                                val outcome = store.fetchRemoteModels()
                                refresh()
                                outcome
                            },
                            onSelectModel = { modelId ->
                                store.applyChoice(SettingsKey.MODEL, modelId)
                                refresh()
                            },
                            onBack = back,
                        )

                        is SettingControl.MemoryList -> M3EMemoryListPage(
                            item = item,
                            initialEntries = store.listMemoryEntries(),
                            onLoadEntries = { store.listMemoryEntries() },
                            onAddEntry = { text ->
                                val created = store.addMemoryEntry(text)
                                refresh()
                                created
                            },
                            onDeleteEntry = { id ->
                                val deleted = store.deleteMemoryEntry(id)
                                refresh()
                                deleted
                            },
                            onClearOnlyMemory = {
                                store.clearOnlyMemory()
                                refresh()
                            },
                            onBack = back,
                        )
                    }
                }
            }
        }
    }
}

/** 第一层：莫奈富视觉分区列表。 */
@Composable
private fun M3ESectionsPage(
    sections: List<SettingSection>,
    values: SettingsValues,
    state: TransformingLazyColumnState,
    pullProgress: MutableFloatState,
    pillController: PillMorphController,
    onOpen: (SettingsSectionId, PillMorphOrigin) -> Unit,
    onBack: () -> Unit,
) {
    val sectionBounds = remember { mutableMapOf<SettingsSectionId, Rect>() }

    Box(modifier = Modifier.fillMaxSize()) {
        SettingsScreenScaffold(state = state, onBack = onBack, centerFirstItem = true) { motion ->
            item(key = "header") {
                SettingsRowFrame(index = 0, motion = motion) {
                    SettingsGroupLabel(stringResource(R.string.settings_title))
                }
            }
            itemsIndexed(sections, key = { _, section -> section.id.name }) { index, section ->
                val visual = sectionVisualSpec(section.id)
                val (badgeBg, badgeTint, accentRing) = resolveMonetColors(visual.tonalRole)
                val titleText = stringResource(section.titleRes)
                val subtitleText = sectionSubtitle(section.id, values)
                val cardTitleStyle = MaterialTheme.typography.bodyMedium
                val surfaceColor = MaterialTheme.colorScheme.surfaceContainer
                val isSuppressed = pillController.isMorphing && pillController.activeSectionId == section.id

                SettingsRowFrame(index = index + 1, motion = motion, fit = true) {
                    SettingsNavRow(
                        title = titleText,
                        value = "",
                        subtitle = subtitleText,
                        titleMaxLines = 1,
                        titleStyle = cardTitleStyle,
                        containerColor = surfaceColor,
                        leading = {
                            SectionTonalBadge(
                                icon = visual.icon,
                                containerColor = badgeBg,
                                tint = badgeTint,
                            )
                        },
                        trailing = {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(percent = 50))
                                    .background(badgeBg.copy(alpha = 0.72f))
                                    .padding(horizontal = 8.dp, vertical = 3.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = section.items.size.toString(),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = badgeTint,
                                    maxLines = 1,
                                )
                            }
                        },
                        onClick = {
                            val bounds = sectionBounds[section.id] ?: Rect.Zero
                            onOpen(
                                section.id,
                                PillMorphOrigin(
                                    sectionId = section.id,
                                    title = titleText,
                                    boundsInRoot = bounds,
                                    accentColor = accentRing,
                                    containerColor = surfaceColor,
                                    startStyle = cardTitleStyle,
                                ),
                            )
                        },
                        modifier = Modifier
                            .graphicsLayer { alpha = if (isSuppressed) 0f else 1f }
                            .onGloballyPositioned { coords ->
                                if (coords.size.width > 0 && coords.size.height > 0) {
                                    sectionBounds[section.id] = coords.boundsInRoot()
                                }
                            },
                    )
                }
            }
        }
        SettingsPullExitHint(pullProgress)
    }
}

/** 第二层：分区内设置项。顶部为紧贴标题文本的莫奈边框胶囊，点击返回。 */
@Composable
private fun M3ESectionPage(
    section: SettingSection,
    pillController: PillMorphController,
    onToggle: (SettingsKey, Boolean) -> Unit,
    onOpenDetail: (SettingsKey) -> Unit,
    onBack: () -> Unit,
) {
    val state = rememberTransformingLazyColumnState()
    val visual = sectionVisualSpec(section.id)
    val (_, _, accentRing) = resolveMonetColors(visual.tonalRole)
    val isSuppressed = pillController.isMorphing && pillController.activeSectionId == section.id

    SettingsScreenScaffold(state = state, onBack = onBack) { motion ->
        item(key = "header") {
            SettingsHeaderRow(
                title = stringResource(section.titleRes),
                motion = motion,
                onBack = onBack,
                pillWrapped = true,
                pillBorderColor = accentRing,
                pillContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                alphaOverride = if (isSuppressed) 0f else 1f,
                onPillPositioned = { center ->
                    pillController.targetPillCenter = center
                },
            )
        }
        itemsIndexed(section.items, key = { _, item -> item.key.name }) { index, item ->
            SettingsRowFrame(index = index + 1, motion = motion) {
                when (val control = item.control) {
                    is SettingControl.Toggle -> SettingsToggleRow(
                        title = stringResource(item.titleRes),
                        checked = control.on,
                        enabled = item.enabled,
                        onCheckedChange = { onToggle(item.key, it) },
                    )

                    else -> {
                        val valueStr = settingValueText(item)
                        val highlight = item.enabled && valueStr.isNotEmpty() &&
                            (control is SettingControl.ModelTuning || control is SettingControl.MemoryList || control is SettingControl.Action)
                        SettingsNavRow(
                            title = stringResource(item.titleRes),
                            value = valueStr,
                            enabled = item.enabled,
                            valueColor = if (highlight) accentRing else null,
                            onClick = { onOpenDetail(item.key) },
                        )
                    }
                }
            }
        }
    }
}

/** Monet 色调角色（分区卡片语义色映射）。 */
internal enum class MonetTonalRole {
    DEFAULT,
    PRIMARY,
    SECONDARY,
    TERTIARY,
}

/** 分区图标标识（对应 M3E 分区卡片向量图标）。 */
internal enum class SectionIcon {
    DEFAULT,
    CONNECTION,
    MCP,
    GENERATION,
    CONTEXT,
    TOOLS,
    VOICE,
    APPEARANCE,
    MEMORY,
}

/** 分区卡片的视觉规格：图标 + Monet 色调角色。 */
internal data class SectionVisualSpec(
    val icon: SectionIcon = SectionIcon.DEFAULT,
    val tonalRole: MonetTonalRole = MonetTonalRole.DEFAULT,
)

/** 8 个设置分区各自的独立图标与莫奈色阶映射。 */
internal fun sectionVisualSpec(id: SettingsSectionId): SectionVisualSpec = when (id) {
    SettingsSectionId.CONNECTION -> SectionVisualSpec(SectionIcon.CONNECTION, MonetTonalRole.PRIMARY)
    SettingsSectionId.MCP -> SectionVisualSpec(SectionIcon.MCP, MonetTonalRole.SECONDARY)
    SettingsSectionId.GENERATION -> SectionVisualSpec(SectionIcon.GENERATION, MonetTonalRole.TERTIARY)
    SettingsSectionId.CONTEXT -> SectionVisualSpec(SectionIcon.CONTEXT, MonetTonalRole.PRIMARY)
    SettingsSectionId.TOOLS -> SectionVisualSpec(SectionIcon.TOOLS, MonetTonalRole.SECONDARY)
    SettingsSectionId.VOICE -> SectionVisualSpec(SectionIcon.VOICE, MonetTonalRole.TERTIARY)
    SettingsSectionId.APPEARANCE -> SectionVisualSpec(SectionIcon.APPEARANCE, MonetTonalRole.PRIMARY)
    SettingsSectionId.MEMORY -> SectionVisualSpec(SectionIcon.MEMORY, MonetTonalRole.SECONDARY)
}

@Composable
private fun resolveMonetColors(role: MonetTonalRole): Triple<Color, Color, Color> = when (role) {
    MonetTonalRole.PRIMARY, MonetTonalRole.DEFAULT -> Triple(
        MaterialTheme.colorScheme.primaryContainer,
        MaterialTheme.colorScheme.onPrimaryContainer,
        MaterialTheme.colorScheme.primary,
    )
    MonetTonalRole.SECONDARY -> Triple(
        MaterialTheme.colorScheme.secondaryContainer,
        MaterialTheme.colorScheme.secondary,
        MaterialTheme.colorScheme.secondary,
    )
    MonetTonalRole.TERTIARY -> Triple(
        MaterialTheme.colorScheme.tertiaryContainer,
        MaterialTheme.colorScheme.tertiary,
        MaterialTheme.colorScheme.tertiary,
    )
}

@Composable
private fun sectionSubtitle(id: SettingsSectionId, values: SettingsValues): String = when (id) {
    SettingsSectionId.CONNECTION -> values.modelName.ifBlank { stringResource(R.string.settings_value_empty) }
    SettingsSectionId.MCP -> if (values.mcpEnabled) "ON" else "OFF"
    SettingsSectionId.GENERATION -> "T=${formatNumber(values.temperature, 1)} · ${values.reasoningEffort.name}"
    SettingsSectionId.CONTEXT -> "${values.maxContextTurns} turns"
    SettingsSectionId.TOOLS -> {
        val count = listOf(
            values.toolDeviceStatus,
            values.toolVibrate,
            values.toolWeather,
            values.toolWebSearch,
        ).count { it }
        "$count/4 active"
    }
    SettingsSectionId.VOICE -> when {
        values.asr && values.autoSpeak -> "ASR + TTS"
        values.asr -> "ASR"
        values.autoSpeak -> "TTS"
        else -> "OFF"
    }
    SettingsSectionId.APPEARANCE -> "${values.fontScaleTier.percent} · ${values.accentPreset}"
    SettingsSectionId.MEMORY -> "${values.memoryEntryCount} entries"
}

@Composable
private fun SectionTonalBadge(
    icon: SectionIcon,
    containerColor: Color,
    tint: Color,
) {
    val vector = remember(icon) { sectionIconVector(icon) }
    Box(
        modifier = Modifier
            .size(34.dp)
            .clip(CircleShape)
            .background(containerColor),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            painter = rememberVectorPainter(vector),
            contentDescription = null,
            colorFilter = ColorFilter.tint(tint),
            modifier = Modifier.size(18.dp),
        )
    }
}

private fun sectionIconVector(icon: SectionIcon): ImageVector = ImageVector.Builder(
    name = icon.name,
    defaultWidth = 24.dp,
    defaultHeight = 24.dp,
    viewportWidth = 24f,
    viewportHeight = 24f,
).apply {
    val stroke = SolidColor(Color.White)
    when (icon) {
        SectionIcon.CONNECTION, SectionIcon.DEFAULT -> {
            // Link / network node glyph
            path(stroke = stroke, strokeLineWidth = 2f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(10f, 13f)
                arcTo(5f, 5f, 0f, false, false, 17.54f, 13.54f)
                lineTo(20.54f, 10.54f)
                arcTo(5f, 5f, 0f, false, false, 13.46f, 3.46f)
                lineTo(11.75f, 5.17f)
                moveTo(14f, 11f)
                arcTo(5f, 5f, 0f, false, false, 6.46f, 10.46f)
                lineTo(3.46f, 13.46f)
                arcTo(5f, 5f, 0f, false, false, 10.54f, 20.54f)
                lineTo(12.24f, 18.84f)
            }
        }
        SectionIcon.MCP -> {
            // Hub / extension plug glyph
            path(stroke = stroke, strokeLineWidth = 2f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(12f, 3f)
                lineTo(12f, 8f)
                moveTo(12f, 16f)
                lineTo(12f, 21f)
                moveTo(3f, 12f)
                lineTo(8f, 12f)
                moveTo(16f, 12f)
                lineTo(21f, 12f)
                moveTo(15f, 12f)
                arcTo(3f, 3f, 0f, true, true, 9f, 12f)
                arcTo(3f, 3f, 0f, true, true, 15f, 12f)
            }
        }
        SectionIcon.GENERATION -> {
            // Spark / AI generation star
            path(stroke = stroke, strokeLineWidth = 2f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(12f, 2.5f)
                lineTo(14.4f, 9.6f)
                lineTo(21.5f, 12f)
                lineTo(14.4f, 14.4f)
                lineTo(12f, 21.5f)
                lineTo(9.6f, 14.4f)
                lineTo(2.5f, 12f)
                lineTo(9.6f, 9.6f)
                close()
            }
        }
        SectionIcon.CONTEXT -> {
            // Layered stack glyph
            path(stroke = stroke, strokeLineWidth = 2f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(12f, 3f)
                lineTo(3f, 8f)
                lineTo(12f, 13f)
                lineTo(21f, 8f)
                close()
                moveTo(3f, 12.5f)
                lineTo(12f, 17.5f)
                lineTo(21f, 12.5f)
                moveTo(3f, 17f)
                lineTo(12f, 22f)
                lineTo(21f, 17f)
            }
        }
        SectionIcon.TOOLS -> {
            // Tune sliders glyph
            path(stroke = stroke, strokeLineWidth = 2f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(4f, 6f)
                lineTo(20f, 6f)
                moveTo(4f, 12f)
                lineTo(20f, 12f)
                moveTo(4f, 18f)
                lineTo(20f, 18f)
                moveTo(9f, 4f)
                lineTo(9f, 8f)
                moveTo(15f, 10f)
                lineTo(15f, 14f)
                moveTo(10f, 16f)
                lineTo(10f, 20f)
            }
        }
        SectionIcon.VOICE -> {
            // Microphone glyph
            path(stroke = stroke, strokeLineWidth = 2f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(12f, 3f)
                arcTo(3f, 3f, 0f, false, false, 9f, 6f)
                lineTo(9f, 11f)
                arcTo(3f, 3f, 0f, false, false, 15f, 11f)
                lineTo(15f, 6f)
                arcTo(3f, 3f, 0f, false, false, 12f, 3f)
                moveTo(5f, 11f)
                arcTo(7f, 7f, 0f, false, false, 19f, 11f)
                moveTo(12f, 18f)
                lineTo(12f, 21f)
                moveTo(9f, 21f)
                lineTo(15f, 21f)
            }
        }
        SectionIcon.APPEARANCE -> {
            // Contrast / palette circle glyph
            path(stroke = stroke, strokeLineWidth = 2f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(21f, 12f)
                arcTo(9f, 9f, 0f, true, true, 3f, 12f)
                arcTo(9f, 9f, 0f, true, true, 21f, 12f)
                moveTo(12f, 3f)
                lineTo(12f, 21f)
                moveTo(12f, 8f)
                lineTo(17f, 8f)
                moveTo(12f, 12f)
                lineTo(19f, 12f)
                moveTo(12f, 16f)
                lineTo(17f, 16f)
            }
        }
        SectionIcon.MEMORY -> {
            // Bookmark / persistent memory glyph
            path(stroke = stroke, strokeLineWidth = 2f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(6f, 4f)
                lineTo(18f, 4f)
                lineTo(18f, 20f)
                lineTo(12f, 16f)
                lineTo(6f, 20f)
                close()
            }
        }
    }
}.build()
