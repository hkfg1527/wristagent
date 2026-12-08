package com.example.myapplication.presentation.ui.settings

import android.os.SystemClock
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.wear.compose.foundation.lazy.itemsIndexed
import androidx.wear.compose.foundation.lazy.rememberTransformingLazyColumnState
import androidx.wear.compose.material3.Card
import androidx.wear.compose.material3.CardDefaults
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.Slider
import androidx.wear.compose.material3.Text
import com.example.myapplication.R
import com.example.myapplication.agent.ReasoningEffort
import com.example.myapplication.agent.contract.MemoryEntry
import com.example.myapplication.presentation.RotaryBus
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

/**
 * M3E 的第三层：单个设置项的详情页。
 *
 * 三页共用同一个骨架 [SettingsScreenScaffold]，行都由 [SettingsRowFrame] 包一层 ——
 * 于是"缩进、对齐、行高、入场错峰、双模缩放"与第二层完全一致，切换层级不会跳。
 */

/** 数值详情页：标题 + 大号读数 + 官方滑杆 + 区间 + 说明。 */
@Composable
fun M3ENumberPage(
    item: SettingItem,
    control: SettingControl.Number,
    onValueChange: (Float) -> Unit,
    onBack: () -> Unit,
) {
    val latest by rememberUpdatedState(control)
    val change by rememberUpdatedState(onValueChange)

    val throttler = remember(item.key) {
        SliderCommitThrottler(
            min = control.min,
            max = control.max,
            commit = { change(it) },
            nowMillis = { SystemClock.elapsedRealtime() },
        )
    }
    var dragValue by remember(item.key) { mutableStateOf<Float?>(null) }

    LaunchedEffect(Unit) {
        RotaryBus.events.collectLatest { delta ->
            val current = latest
            val next = stepNumber(
                current.value,
                if (delta > 0f) 1 else -1,
                current.min,
                current.max,
                current.step,
            )
            if (next != current.value) {
                throttler.cancel()
                dragValue = null
                change(next)
            }
        }
    }

    LaunchedEffect(dragValue) {
        if (dragValue == null) return@LaunchedEffect
        delay(SliderSettleMillis)
        if (throttler.commitIfSettled()) dragValue = null
    }
    DisposableEffect(item.key) {
        onDispose { throttler.flush() }
    }

    val state = rememberTransformingLazyColumnState()
    val summaryRes = item.summaryRes
    val summary = if (summaryRes != null) stringResource(summaryRes) else null

    SettingsScreenScaffold(
        state = state,
        onBack = onBack,
        centered = true,
        rotaryTarget = false,
        userScrollEnabled = true,
        rowSpacing = SettingsLayout.DetailRowSpacing,
    ) { motion ->
        item(key = "title") {
            SettingsHeaderRow(title = stringResource(item.titleRes), motion = motion, onBack = onBack)
        }
        item(key = "value") {
            SettingsRowFrame(index = 1, motion = motion) {
                Text(
                    text = numberText(control, dragValue ?: control.value),
                    style = MaterialTheme.typography.displaySmall,
                    color = MaterialTheme.colorScheme.primary,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                )
            }
        }
        item(key = "slider") {
            SettingsRowFrame(index = 2, motion = motion) {
                Slider(
                    value = dragValue ?: control.value,
                    onValueChange = { next ->
                        if (throttler.onValueChange(next)) dragValue = next
                    },
                    steps = sliderSteps(control),
                    valueRange = control.min..control.max,
                    segmented = control.intervals <= 8,
                    enabled = item.enabled,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
        item(key = "range") {
            SettingsRowFrame(index = 3, motion = motion) {
                Text(
                    text = stringResource(
                        R.string.settings_detail_range,
                        numberText(control, control.min),
                        numberText(control, control.max),
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
        if (summary != null) {
            item(key = "summary") {
                SettingsRowFrame(index = 4, motion = motion) {
                    Text(
                        text = summary,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}

/**
 * 选项详情页：候选一次列全，当前项莫奈主容器高亮并打勾。
 * 针对 [SettingsKey.ACCENT_PRESET] 自动绘制色板圆点，针对 [SettingsKey.FONT_SCALE] 附带比例徽标。
 */
@Composable
fun M3EChoicePage(
    item: SettingItem,
    control: SettingControl.Choice,
    onPick: (String) -> Unit,
    onBack: () -> Unit,
) {
    val state = rememberTransformingLazyColumnState()
    val selectedIdx = selectedChoiceIndex(control.options, control.current) { option, current ->
        option.value == current
    }

    SettingsScreenScaffold(state = state, onBack = onBack, rowSpacing = SettingsLayout.DetailRowSpacing) { motion ->
        item(key = "header") {
            SettingsHeaderRow(title = stringResource(item.titleRes), motion = motion, onBack = onBack)
        }
        when (item.key) {
            SettingsKey.ACCENT_PRESET -> {
                itemsIndexed(control.options, key = { _, opt -> opt.value }) { index, option ->
                    val swatch = AccentPreset.entries.firstOrNull { it.name == option.value }?.color
                    SettingsRowFrame(index = index + 1, motion = motion) {
                        SettingsOptionRow(
                            text = optionLabel(option),
                            selected = index == selectedIdx,
                            enabled = item.enabled,
                            onClick = { onPick(option.value) },
                            leading = {
                                val swatchModifier = Modifier
                                    .size(16.dp)
                                    .clip(CircleShape)
                                    .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
                                if (swatch != null) {
                                    Box(modifier = swatchModifier.background(swatch))
                                } else {
                                    Box(
                                        modifier = swatchModifier.background(
                                            Brush.sweepGradient(
                                                listOf(
                                                    MaterialTheme.colorScheme.primary,
                                                    MaterialTheme.colorScheme.secondary,
                                                    MaterialTheme.colorScheme.tertiary,
                                                    MaterialTheme.colorScheme.primary,
                                                ),
                                            ),
                                        ),
                                    )
                                }
                            },
                        )
                    }
                }
            }

            SettingsKey.FONT_SCALE -> {
                itemsIndexed(control.options, key = { _, opt -> opt.value }) { index, option ->
                    val tier = FontScaleTier.entries.firstOrNull { it.name == option.value }
                    SettingsRowFrame(index = index + 1, motion = motion) {
                        SettingsOptionRow(
                            text = optionLabel(option),
                            selected = index == selectedIdx,
                            enabled = item.enabled,
                            badge = tier?.percent,
                            onClick = { onPick(option.value) },
                        )
                    }
                }
            }

            else -> {
                choiceRows(
                    options = control.options,
                    selectedIndex = selectedIdx,
                    motion = motion,
                    keyOf = { it.value },
                    labelOf = { optionLabel(it) },
                    enabled = item.enabled,
                    onPick = { option -> onPick(option.value) },
                )
            }
        }
    }
}

/** 文本详情页：输入 + 保存。 */
@Composable
fun M3ETextPage(
    item: SettingItem,
    onSave: (String) -> Unit,
    onBack: () -> Unit,
) {
    val control = item.control as? SettingControl.Text
    val secret = control?.secret == true
    var draft by remember(item.key) {
        mutableStateOf(if (secret) "" else control?.display.orEmpty())
    }
    var problem by remember(item.key) { mutableStateOf<EndpointProblem?>(null) }
    var armed by remember(item.key) { mutableStateOf(false) }
    val focusRequester = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current

    fun submit() {
        val error = validateSettingText(item.key, draft)
        if (error != null) {
            if (error == EndpointProblem.CLEAR_CONFIRM && armed) {
                onSave(draft)
                return
            }
            problem = error
            armed = error == EndpointProblem.CLEAR_CONFIRM
            return
        }
        onSave(draft)
    }

    val state = rememberTransformingLazyColumnState()
    val hintRes = problem?.messageRes() ?: item.summaryRes
    val hint = if (hintRes != null) stringResource(hintRes) else null

    SettingsScreenScaffold(
        state = state,
        onBack = onBack,
        centered = true,
        rowSpacing = SettingsLayout.DetailRowSpacing,
    ) { motion ->
        item(key = "title") {
            SettingsHeaderRow(title = stringResource(item.titleRes), motion = motion, onBack = onBack)
        }
        item(key = "field") {
            SettingsRowFrame(index = 1, motion = motion) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(percent = 50))
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                ) {
                    BasicTextField(
                        value = draft,
                        onValueChange = {
                            draft = it
                            problem = null
                            armed = false
                        },
                        textStyle = MaterialTheme.typography.bodyLarge.copy(
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center,
                        ),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            imeAction = ImeAction.Done,
                            keyboardType = if (secret) KeyboardType.Password else KeyboardType.Text,
                        ),
                        keyboardActions = KeyboardActions(onDone = {
                            focusManager.clearFocus()
                            submit()
                        }),
                        decorationBox = { innerTextField ->
                            Box(modifier = Modifier.fillMaxWidth()) {
                                if (draft.isEmpty()) {
                                    Text(
                                        text = stringResource(
                                            if (secret) {
                                                R.string.settings_text_placeholder_secret
                                            } else {
                                                R.string.settings_text_placeholder
                                            },
                                        ),
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center,
                                        maxLines = 1,
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                }
                                innerTextField()
                            }
                        },
                        modifier = Modifier.fillMaxWidth().focusRequester(focusRequester),
                    )
                }
            }
        }
        if (!secret) {
            item(key = "count") {
                SettingsRowFrame(index = 2, motion = motion) {
                    Text(
                        text = stringResource(R.string.settings_text_chars, draft.length),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
        item(key = "save") {
            SettingsRowFrame(index = 3, motion = motion) {
                SettingsHeaderCard(
                    title = stringResource(
                        if (armed) R.string.settings_action_save_clear else R.string.settings_action_save,
                    ),
                    onClick = {
                        focusManager.clearFocus()
                        submit()
                    },
                )
            }
        }
        if (!secret) {
            item(key = "web") {
                SettingsRowFrame(index = 4, motion = motion) {
                    Text(
                        text = stringResource(R.string.settings_text_web_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
        if (hint != null) {
            item(key = "hint") {
                SettingsRowFrame(index = 5, motion = motion) {
                    Text(
                        text = hint,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}

/** 只读信息页（网页控制台）：访问码 + 监听地址。 */
@Composable
fun M3EInfoPage(
    item: SettingItem,
    control: SettingControl.Info,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val state = rememberTransformingLazyColumnState()
    val summaryRes = item.summaryRes
    val summary = if (summaryRes != null) stringResource(summaryRes) else null
    val copyLabel = stringResource(item.titleRes)
    var flashRes by remember(item.key) { mutableStateOf<Int?>(null) }
    var flashSeq by remember(item.key) { mutableStateOf(0) }
    LaunchedEffect(flashSeq) {
        if (flashSeq > 0) {
            delay(FlashDurationMs)
            flashRes = null
        }
    }
    val flash = flashRes
    val feedback = if (flash != null) stringResource(flash) else summary
    val code = control.code.ifBlank { stringResource(R.string.settings_console_code_missing) }
    val address = control.address.ifBlank { stringResource(R.string.settings_console_not_running) }
    val copyable = control.copyText.isNotBlank()

    SettingsScreenScaffold(
        state = state,
        onBack = onBack,
        centered = true,
        rowSpacing = SettingsLayout.DetailRowSpacing,
    ) { motion ->
        item(key = "title") {
            SettingsHeaderRow(title = stringResource(item.titleRes), motion = motion, onBack = onBack)
        }
        item(key = "console") {
            SettingsRowFrame(index = 1, motion = motion) {
                val box = Modifier
                    .fillMaxWidth()
                    .heightIn(min = SettingsLayout.RowMinHeight)
                val body: @Composable () -> Unit = {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.settings_console_code_label),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                            )
                            Text(
                                text = code,
                                style = MaterialTheme.typography.displaySmall,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                            )
                        }
                        Text(
                            text = address,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
                if (copyable) {
                    Card(
                        onClick = {
                            flashRes = if (
                                context.copySettingText(copyLabel, control.copyText)
                            ) {
                                context.vibrateTick()
                                R.string.settings_console_copied
                            } else {
                                R.string.settings_console_copy_failed
                            }
                            flashSeq++
                        },
                        modifier = box,
                    ) { body() }
                } else {
                    Card(modifier = box) { body() }
                }
            }
        }
        if (feedback != null) {
            item(key = "feedback") {
                SettingsRowFrame(index = 2, motion = motion) {
                    Text(
                        text = feedback,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}

/**
 * 单模型能力与采样参数调校页（[SettingControl.ModelTuning]）：
 * - 模型标识莫奈标签；
 * - Tool Call / Vision / Thinking 能力开关；
 * - [ReasoningEffort] 四档推理深度；
 * - Temperature / Top-P 单模型覆盖开关与 Slider 调节。
 */
@Composable
internal fun M3EModelTuningPage(
    item: SettingItem,
    control: SettingControl.ModelTuning,
    onSaveTuning: (SettingControl.ModelTuning) -> Unit,
    onBack: () -> Unit,
) {
    val state = rememberTransformingLazyColumnState()
    var tuning by remember(control.modelId, control) { mutableStateOf(control) }

    fun update(next: SettingControl.ModelTuning) {
        tuning = next
        onSaveTuning(next)
    }

    SettingsScreenScaffold(
        state = state,
        onBack = onBack,
        rowSpacing = SettingsLayout.DetailRowSpacing,
    ) { motion ->
        item(key = "header") {
            SettingsHeaderRow(title = stringResource(item.titleRes), motion = motion, onBack = onBack)
        }
        item(key = "model_badge") {
            SettingsRowFrame(index = 1, motion = motion) {
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = tuning.modelId.ifBlank { stringResource(R.string.settings_value_empty) },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .clip(RoundedCornerShape(percent = 50))
                            .background(MaterialTheme.colorScheme.primaryContainer)
                            .padding(horizontal = 14.dp, vertical = 6.dp),
                    )
                }
            }
        }
        item(key = "tool_call") {
            SettingsRowFrame(index = 2, motion = motion) {
                SettingsToggleRow(
                    title = "Tool call",
                    checked = tuning.supportsToolCall,
                    onCheckedChange = { update(tuning.copy(supportsToolCall = it)) },
                )
            }
        }
        item(key = "vision") {
            SettingsRowFrame(index = 3, motion = motion) {
                SettingsToggleRow(
                    title = stringResource(R.string.settings_row_vision_enabled),
                    checked = tuning.supportsVision,
                    onCheckedChange = { update(tuning.copy(supportsVision = it)) },
                )
            }
        }
        item(key = "thinking") {
            SettingsRowFrame(index = 4, motion = motion) {
                SettingsToggleRow(
                    title = stringResource(R.string.settings_row_default_thinking),
                    checked = tuning.supportsThinking,
                    onCheckedChange = { update(tuning.copy(supportsThinking = it)) },
                )
            }
        }
        item(key = "effort_label") {
            SettingsRowFrame(index = 5, motion = motion) {
                SettingsGroupLabel(stringResource(R.string.settings_row_reasoning_effort))
            }
        }
        itemsIndexed(ReasoningEffort.entries, key = { _, e -> "effort_${e.name}" }) { idx, effort ->
            val label = when (effort) {
                ReasoningEffort.NONE -> stringResource(R.string.settings_reasoning_off)
                ReasoningEffort.LOW -> stringResource(R.string.settings_reasoning_low)
                ReasoningEffort.MEDIUM -> stringResource(R.string.settings_reasoning_medium)
                ReasoningEffort.HIGH -> stringResource(R.string.settings_reasoning_high)
            }
            SettingsRowFrame(index = 6 + idx, motion = motion) {
                SettingsOptionRow(
                    text = label,
                    selected = tuning.effort == effort,
                    onClick = { update(tuning.copy(effort = effort)) },
                )
            }
        }
        item(key = "temp_toggle") {
            val activeTemp = tuning.tempOverride
            SettingsRowFrame(index = 10, motion = motion) {
                SettingsToggleRow(
                    title = if (activeTemp != null) {
                        "${stringResource(R.string.settings_row_temperature)}: ${formatNumber(activeTemp, 1)}"
                    } else {
                        "${stringResource(R.string.settings_row_temperature)} (Global)"
                    },
                    checked = activeTemp != null,
                    onCheckedChange = { enabled ->
                        update(tuning.copy(tempOverride = if (enabled) 0.7f else null))
                    },
                )
            }
        }
        if (tuning.tempOverride != null) {
            item(key = "temp_slider") {
                val value = tuning.tempOverride ?: 0.7f
                SettingsRowFrame(index = 11, motion = motion) {
                    Slider(
                        value = value.coerceIn(0f, 2f),
                        onValueChange = { raw ->
                            val snapped = stepNumber(raw, 0, 0f, 2f, 0.1f)
                            update(tuning.copy(tempOverride = snapped))
                        },
                        steps = 19,
                        valueRange = 0f..2f,
                        segmented = false,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
        item(key = "top_p_toggle") {
            val activeTopP = tuning.topPOverride
            SettingsRowFrame(index = 12, motion = motion) {
                SettingsToggleRow(
                    title = if (activeTopP != null) {
                        "${stringResource(R.string.settings_row_top_p)}: ${formatNumber(activeTopP, 2)}"
                    } else {
                        "${stringResource(R.string.settings_row_top_p)} (Global)"
                    },
                    checked = activeTopP != null,
                    onCheckedChange = { enabled ->
                        update(tuning.copy(topPOverride = if (enabled) 0.95f else null))
                    },
                )
            }
        }
        if (tuning.topPOverride != null) {
            item(key = "top_p_slider") {
                val value = tuning.topPOverride ?: 0.95f
                SettingsRowFrame(index = 13, motion = motion) {
                    Slider(
                        value = value.coerceIn(0.1f, 1.0f),
                        onValueChange = { raw ->
                            val snapped = stepNumber(raw, 0, 0.1f, 1.0f, 0.05f)
                            update(tuning.copy(topPOverride = snapped))
                        },
                        steps = 17,
                        valueRange = 0.1f..1.0f,
                        segmented = false,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}

/**
 * 动作型详情页（[SettingControl.Action] — 一键拉取远端模型列表 & 状态回执）。
 */
@Composable
internal fun M3EActionPage(
    item: SettingItem,
    control: SettingControl.Action,
    onFetchModels: suspend () -> ModelFetchOutcome,
    onSelectModel: (String) -> Unit,
    onBack: () -> Unit,
) {
    val state = rememberTransformingLazyColumnState()
    val scope = rememberCoroutineScope()
    var running by remember(item.key) { mutableStateOf(false) }
    var outcome by remember(item.key) { mutableStateOf<ModelFetchOutcome?>(null) }

    val failureText = when (val result = outcome) {
        is ModelFetchOutcome.Failure -> if (result.reason == ModelFetchFailure.HTTP) {
            stringResource(ModelCatalog.errorTextRes(result.reason), result.statusCode?.toString() ?: "?")
        } else {
            stringResource(ModelCatalog.errorTextRes(result.reason))
        }
        else -> null
    }
    val fallbackHint = control.statusLabel.ifBlank {
        item.summaryRes?.let { stringResource(it) }.orEmpty()
    }

    SettingsScreenScaffold(
        state = state,
        onBack = onBack,
        centered = true,
        rowSpacing = SettingsLayout.DetailRowSpacing,
    ) { motion ->
        item(key = "header") {
            SettingsHeaderRow(title = stringResource(item.titleRes), motion = motion, onBack = onBack)
        }
        item(key = "trigger") {
            SettingsRowFrame(index = 1, motion = motion) {
                Card(
                    onClick = {
                        if (!running) {
                            running = true
                            scope.launch {
                                outcome = onFetchModels()
                                running = false
                            }
                        }
                    },
                    enabled = item.enabled && !running,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                    contentPadding = SettingsLayout.RowContentPadding,
                    modifier = Modifier.fillMaxWidth().heightIn(min = SettingsLayout.RowMinHeight),
                ) {
                    Text(
                        text = if (running) {
                            "…"
                        } else {
                            stringResource(R.string.settings_action_run)
                        },
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
        when (val result = outcome) {
            is ModelFetchOutcome.Success -> {
                item(key = "fetch_summary") {
                    SettingsRowFrame(index = 2, motion = motion) {
                        Text(
                            text = "${result.modelIds.size} models · ${result.latencyMs}ms",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
                itemsIndexed(result.modelIds.take(16), key = { _, id -> "fetched_$id" }) { idx, modelId ->
                    SettingsRowFrame(index = 3 + idx, motion = motion) {
                        SettingsOptionRow(
                            text = modelId,
                            selected = false,
                            onClick = {
                                onSelectModel(modelId)
                                onBack()
                            },
                        )
                    }
                }
            }

            is ModelFetchOutcome.Failure -> {
                item(key = "fetch_error") {
                    SettingsRowFrame(index = 2, motion = motion) {
                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.errorContainer,
                            ),
                            contentPadding = SettingsLayout.RowContentPadding,
                            modifier = Modifier.fillMaxWidth().heightIn(min = SettingsLayout.RowMinHeight),
                        ) {
                            Text(
                                text = failureText.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
            }

            null -> {
                if (fallbackHint.isNotBlank()) {
                    item(key = "status_hint") {
                        SettingsRowFrame(index = 2, motion = motion) {
                            Text(
                                text = fallbackHint,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * 长期记忆条目管理页（[SettingControl.MemoryList]）：
 * 查看全部条目 / 新增记忆 / 逐条删除 / 二次确认仅清空记忆（绝不清除连接与偏好设置）。
 */
@Composable
internal fun M3EMemoryListPage(
    item: SettingItem,
    initialEntries: List<MemoryEntry>,
    onLoadEntries: () -> List<MemoryEntry>,
    onAddEntry: (String) -> MemoryEntry?,
    onDeleteEntry: (String) -> Boolean,
    onClearOnlyMemory: () -> Unit,
    onBack: () -> Unit,
) {
    val state = rememberTransformingLazyColumnState()
    val focusManager = LocalFocusManager.current
    var entries by remember(item.key) { mutableStateOf(initialEntries) }
    var draft by remember(item.key) { mutableStateOf("") }
    var feedback by remember(item.key) { mutableStateOf<String?>(null) }
    var clearArmed by remember(item.key) { mutableStateOf(false) }

    fun submitNew() {
        val text = draft.trim()
        if (text.isEmpty()) {
            feedback = "Cannot be empty"
            return
        }
        val created = onAddEntry(text)
        if (created != null) {
            draft = ""
            feedback = null
            clearArmed = false
            entries = onLoadEntries()
        } else {
            feedback = "Duplicate or full"
        }
    }

    SettingsScreenScaffold(
        state = state,
        onBack = onBack,
        rowSpacing = SettingsLayout.DetailRowSpacing,
    ) { motion ->
        item(key = "header") {
            SettingsHeaderRow(title = stringResource(item.titleRes), motion = motion, onBack = onBack)
        }
        item(key = "add_field") {
            SettingsRowFrame(index = 1, motion = motion) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(percent = 50))
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                ) {
                    BasicTextField(
                        value = draft,
                        onValueChange = {
                            draft = it
                            feedback = null
                            clearArmed = false
                        },
                        textStyle = MaterialTheme.typography.bodyMedium.copy(
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center,
                        ),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = {
                            focusManager.clearFocus()
                            submitNew()
                        }),
                        decorationBox = { inner ->
                            Box(modifier = Modifier.fillMaxWidth()) {
                                if (draft.isEmpty()) {
                                    Text(
                                        text = stringResource(R.string.settings_text_placeholder),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center,
                                        maxLines = 1,
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                }
                                inner()
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
        item(key = "add_save") {
            SettingsRowFrame(index = 2, motion = motion) {
                Card(
                    onClick = {
                        focusManager.clearFocus()
                        submitNew()
                    },
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                    contentPadding = SettingsLayout.RowContentPadding,
                    modifier = Modifier.fillMaxWidth().heightIn(min = SettingsLayout.RowMinHeight),
                ) {
                    Text(
                        text = stringResource(R.string.settings_action_save),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
        if (feedback != null) {
            item(key = "mem_feedback") {
                SettingsRowFrame(index = 3, motion = motion) {
                    Text(
                        text = feedback.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
        if (entries.isEmpty()) {
            item(key = "mem_empty") {
                SettingsRowFrame(index = 4, motion = motion) {
                    Text(
                        text = stringResource(R.string.settings_value_empty),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                    )
                }
            }
        } else {
            itemsIndexed(entries, key = { _, entry -> "mem_${entry.id}" }) { idx, entry ->
                SettingsRowFrame(index = 4 + idx, motion = motion) {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                        contentPadding = SettingsLayout.RowContentPadding,
                        modifier = Modifier.fillMaxWidth().heightIn(min = SettingsLayout.RowMinHeight),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = entry.content,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.errorContainer)
                                    .clickable(role = Role.Button) {
                                        if (onDeleteEntry(entry.id)) {
                                            entries = onLoadEntries()
                                            clearArmed = false
                                        }
                                    },
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = "✕",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                )
                            }
                        }
                    }
                }
            }
            item(key = "mem_clear_all") {
                SettingsRowFrame(index = 4 + entries.size, motion = motion) {
                    Card(
                        onClick = {
                            if (clearArmed) {
                                onClearOnlyMemory()
                                entries = onLoadEntries()
                                clearArmed = false
                            } else {
                                clearArmed = true
                            }
                        },
                        colors = CardDefaults.cardColors(
                            containerColor = if (clearArmed) {
                                MaterialTheme.colorScheme.error
                            } else {
                                MaterialTheme.colorScheme.errorContainer
                            },
                        ),
                        contentPadding = SettingsLayout.RowContentPadding,
                        modifier = Modifier.fillMaxWidth().heightIn(min = SettingsLayout.RowMinHeight),
                    ) {
                        Text(
                            text = if (clearArmed) "Confirm clear memory?" else "Clear memory",
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (clearArmed) {
                                MaterialTheme.colorScheme.onError
                            } else {
                                MaterialTheme.colorScheme.onErrorContainer
                            },
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        }
    }
}

private const val FlashDurationMs = 1_400L

internal fun sliderSteps(control: SettingControl.Number): Int =
    (control.intervals - 1).coerceIn(0, 64)

@Composable
internal fun numberValueText(control: SettingControl.Number): String =
    numberText(control, control.value)

@Composable
internal fun numberText(control: SettingControl.Number, value: Float): String {
    val shown = if (control.percent) value * 100f else value
    val decimals = if (control.percent) 0 else control.decimals
    val number = formatNumber(shown, decimals)
    return control.unitRes?.let { stringResource(it, number) } ?: number
}

@Composable
internal fun optionLabel(option: ChoiceOption): String =
    option.labelRes?.let { stringResource(it) } ?: option.value

@Composable
internal fun settingValueText(item: SettingItem): String = when (val control = item.control) {
    is SettingControl.Toggle -> if (control.on) "ON" else "OFF"
    is SettingControl.Choice -> control.options
        .firstOrNull { it.value == control.current }
        ?.let { optionLabel(it) }
        ?: control.current
    is SettingControl.Number -> numberValueText(control)
    is SettingControl.Text -> when {
        !control.secret -> control.display.ifBlank { stringResource(R.string.settings_value_empty) }
        control.display == MASKED_SECRET -> stringResource(R.string.settings_value_secret_set)
        else -> stringResource(R.string.settings_value_secret_unset)
    }
    is SettingControl.Info -> control.address.ifBlank {
        stringResource(R.string.settings_console_not_running)
    }
    is SettingControl.ModelTuning -> control.modelId.ifBlank {
        stringResource(R.string.settings_value_empty)
    }
    is SettingControl.Action -> control.statusLabel.ifBlank {
        stringResource(R.string.settings_action_run)
    }
    is SettingControl.MemoryList -> stringResource(R.string.settings_section_items, control.count)
}
