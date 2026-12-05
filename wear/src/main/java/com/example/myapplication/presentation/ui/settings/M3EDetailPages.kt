package com.example.myapplication.presentation.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.wear.compose.foundation.lazy.TransformingLazyColumnState
import androidx.wear.compose.foundation.lazy.itemsIndexed
import androidx.wear.compose.foundation.lazy.rememberTransformingLazyColumnState
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.Slider
import androidx.wear.compose.material3.StepperLevelIndicator
import androidx.wear.compose.material3.Text
import com.example.myapplication.R
import com.example.myapplication.presentation.RotaryBus
import kotlinx.coroutines.flow.collectLatest
import kotlin.math.roundToInt

/**
 * M3E 的第三层：单个设置项的详情页。
 *
 * 三页共用同一个骨架 [SettingsScreenScaffold]，行都由 [SettingsRowFrame] 包一层 ——
 * 于是"缩进、对齐、行高、入场错峰、边缘收边"与第二层完全一致，切换层级不会跳。
 *
 * 表冠分工：
 * - 数值页：表冠调**读数**（`rotaryTarget = false`，不让它同时滚列表）；
 * - 选项页：表冠滚**列表**（交给 `silkyRotary`）；
 * - 文本页：表冠不动（键盘/光标属于系统）。
 */

/** 数值详情页：标题 + 大号读数 + 官方滑杆 + 档位进度 + 区间 + 说明。 */
@Composable
fun M3ENumberPage(
    item: SettingItem,
    control: SettingControl.Number,
    onValueChange: (Float) -> Unit,
    onBack: () -> Unit,
) {
    // 表冠协程只启动一次，所以必须用 rememberUpdatedState 读当前值：
    // 直接捕获 control 会让每格都从进页时的旧值算起，转到底也只能走一格。
    val latest by rememberUpdatedState(control)
    val change by rememberUpdatedState(onValueChange)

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
            if (next != current.value) change(next)
        }
    }

    val state = rememberTransformingLazyColumnState()
    val summaryRes = item.summaryRes
    val summary = if (summaryRes != null) stringResource(summaryRes) else null
    // 当前档位：滑杆与进度条共用同一份栅格，所以两者永远一致
    val step = if (control.step <= 0f) {
        0
    } else {
        ((control.value - control.min) / control.step).roundToInt().coerceIn(0, control.intervals)
    }

    SettingsScreenScaffold(
        state = state,
        onBack = onBack,
        centered = true,
        rotaryTarget = false,
        userScrollEnabled = false,
    ) { motion ->
        item(key = "title") {
            SettingsRowFrame(index = 0, motion = motion) {
                SettingsGroupLabel(stringResource(item.titleRes))
            }
        }
        item(key = "value") {
            SettingsRowFrame(index = 1, motion = motion) {
                Text(
                    text = numberValueText(control),
                    style = MaterialTheme.typography.displaySmall,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                )
            }
        }
        item(key = "slider") {
            SettingsRowFrame(index = 2, motion = motion) {
                Slider(
                    value = control.value,
                    onValueChange = { onValueChange(it) },
                    steps = sliderSteps(control),
                    valueRange = control.min..control.max,
                    segmented = control.intervals <= 8,
                    enabled = item.enabled,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
        // 档位进度：官方 StepperLevelIndicator，把"第几档 / 共几档"画成一圈分段弧
        if (control.intervals in 1..32) {
            item(key = "level") {
                SettingsRowFrame(index = 3, motion = motion) {
                    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        StepperLevelIndicator(
                            value = { step },
                            valueProgression = 0..control.intervals,
                            enabled = item.enabled,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        }
        item(key = "range") {
            SettingsRowFrame(index = 4, motion = motion) {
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
                SettingsRowFrame(index = 5, motion = motion) {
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

/** 选项详情页：候选一次列全，当前项打勾。表冠滚列表、点选生效。 */
@Composable
fun M3EChoicePage(
    item: SettingItem,
    control: SettingControl.Choice,
    onPick: (String) -> Unit,
    onBack: () -> Unit,
) {
    val state = rememberTransformingLazyColumnState()

    SettingsScreenScaffold(state = state, onBack = onBack) { motion ->
        item(key = "header") {
            SettingsRowFrame(index = 0, motion = motion) {
                SettingsGroupLabel(stringResource(item.titleRes))
            }
        }
        itemsIndexed(control.options, key = { _, option -> option.value }) { index, option ->
            SettingsRowFrame(index = index + 1, motion = motion) {
                SettingsOptionRow(
                    text = optionLabel(option),
                    selected = option.value == control.current,
                    enabled = item.enabled,
                    onClick = { onPick(option.value) },
                )
            }
        }
    }
}

/**
 * 文本详情页：输入 + 保存。
 *
 * **密钥行永远从空开始**（原文不参与回填）；非密钥行用现值起步，改一个字符不必整串重打，
 * 也不会因为"直接点保存"把已有值清空。
 * 不自动聚焦：表上键盘是整屏的，一进页就弹键盘会把页面本身盖住 —— 先看清再决定要不要改。
 */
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
    val focusRequester = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current

    fun submit() {
        val error = validateSettingText(item.key, draft)
        if (error != null) {
            problem = error
            return
        }
        onSave(draft)
    }

    val state = rememberTransformingLazyColumnState()
    // 提示行要在脚手架之外算好：脚手架的 content 是**非 @Composable** 的 DSL lambda，
    // 里面只能调 item { } / items { }，不能直接调 stringResource。
    val hintRes = problem?.messageRes() ?: item.summaryRes
    val hint = if (hintRes != null) stringResource(hintRes) else null

    SettingsScreenScaffold(state = state, onBack = onBack, centered = true) { motion ->
        item(key = "title") {
            SettingsRowFrame(index = 0, motion = motion) {
                SettingsGroupLabel(stringResource(item.titleRes))
            }
        }
        item(key = "field") {
            SettingsRowFrame(index = 1, motion = motion) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(percent = 50))
                        .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.10f))
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                ) {
                    BasicTextField(
                        value = draft,
                        onValueChange = {
                            draft = it
                            problem = null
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
                        modifier = Modifier.fillMaxWidth().focusRequester(focusRequester),
                    )
                }
            }
        }
        item(key = "save") {
            SettingsRowFrame(index = 2, motion = motion) {
                SettingsNavRow(
                    title = stringResource(R.string.settings_action_save),
                    value = "",
                    onClick = {
                        focusManager.clearFocus()
                        submit()
                    },
                )
            }
        }
        if (hint != null) {
            item(key = "hint") {
                SettingsRowFrame(index = 3, motion = motion) {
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

/** 官方 `Slider` 的 `steps` 是"两端之间的中间档数"，所以是区间数减一。 */
internal fun sliderSteps(control: SettingControl.Number): Int =
    (control.intervals - 1).coerceIn(0, 64)

/** 数值行的取值文本（带单位资源）。 */
@Composable
internal fun numberValueText(control: SettingControl.Number): String =
    numberText(control, control.value)

/**
 * 数值 + 单位。
 *
 * 比例项（压缩阈值 / 播报音量）在这里统一换算成百分数：真值 0.65 → 显示「65%」。
 */
@Composable
internal fun numberText(control: SettingControl.Number, value: Float): String {
    val shown = if (control.percent) value * 100f else value
    val decimals = if (control.percent) 0 else control.decimals
    val number = formatNumber(shown, decimals)
    return control.unitRes?.let { stringResource(it, number) } ?: number
}

/** 选项标签。 */
@Composable
internal fun optionLabel(option: ChoiceOption): String =
    option.labelRes?.let { stringResource(it) } ?: option.value

/** 一行的取值文本：开关 `ON/OFF`、选项标签、数值、文本（密钥只显示是否已设置）。 */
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
}
