package com.example.myapplication.presentation.ui.settings

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.wear.compose.foundation.lazy.TransformingLazyColumn
import androidx.wear.compose.foundation.lazy.TransformingLazyColumnDefaults
import androidx.wear.compose.foundation.lazy.items
import androidx.wear.compose.foundation.lazy.rememberTransformingLazyColumnState
import androidx.wear.compose.material3.AlertDialog
import androidx.wear.compose.material3.Card
import androidx.wear.compose.material3.ListHeader
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.ScreenScaffold
import androidx.wear.compose.material3.Slider
import androidx.wear.compose.material3.SplitSwitchButton
import androidx.wear.compose.material3.Text
import androidx.wear.compose.material3.TextButton
import androidx.wear.compose.material3.TimeText
import com.example.myapplication.R
import com.example.myapplication.presentation.RotaryBus
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

/** M3E 页的表冠闸门持有者：与终端页互斥地各自持有，退出必须释放。 */
private const val M3EValveOwner = "settings-m3e"

/**
 * M3E 圆屏收边的下限。
 *
 * 0.72 是 `docs/HANDOFF.md` §6 参数表里 M3_LIST 的取值（M3_CARD 是 0.76）：
 * 192dp 上卡片一行就要占掉大半屏，收得太狠会看不清；0.72 是"还读得清字"的下限。
 */
private const val M3EEdgeScaleMin = 0.72f

/**
 * 官方 M3E 外观的设置页。
 *
 * 三条来自 `docs/HANDOFF.md` §5.2：
 * 1. 一律 `ScreenScaffold(scrollState) { contentPadding -> TransformingLazyColumn(contentPadding = contentPadding) }`，
 *    **不写死任何 padding** —— 官方 `ScreenScaffoldDefaults.contentPadding` 本身就是
 *    「屏宽 × 5.2% / 屏高 × 10%」，这正是"间距用百分比"的本体。
 * 2. 不手绘分区徽标：分区用官方 `ListHeader`，行用官方 `Card` / `SplitSwitchButton` / `Slider`。
 * 3. 横竖都不越过圆屏安全区：安全区由 `ScreenScaffold` + `TransformingLazyColumn` 自己保证，
 *    本文件不再加任何"往内缩"的手工补偿。
 *
 * 表冠口径：**不用** 官方 `rotaryScrollableBehavior`（默认值在 1.7.1 里是 `behavior()`，不吸附），
 * 也**不**依赖 Compose 焦点（真机上焦点会被别处拿走，见 `RotaryBus` 的注释）。
 * 这里把 Activity 层送来的增量按 [RotaryBus.PixelsPerUnit] 还原成"几张卡"，
 * 再用 `animateScrollToItem` 落到目标项 —— 一次刻度正好吸附一张卡，长按自动走一屏。
 */
@Composable
fun M3ESettingsScreen(
    store: SettingsStore,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val state = rememberTransformingLazyColumnState()
    val scope = rememberCoroutineScope()

    val valuesState = remember { mutableStateOf(store.snapshot()) }
    val values = valuesState.value
    val sections = remember(values) { buildSettingsSections(values) }

    var editing by remember { mutableStateOf<SettingsKey?>(null) }

    // 圆屏收边用整块表盘的尺寸：root 的坐标系就是表盘，所以这里直接取屏幕尺寸
    val density = androidx.compose.ui.platform.LocalDensity.current
    val configuration = androidx.compose.ui.platform.LocalConfiguration.current
    val screenHeightPx = configuration.screenHeightDp * density.density

    BackHandler(enabled = editing == null) { onBack() }

    fun refresh() {
        valuesState.value = store.snapshot()
    }

    DisposableEffect(Unit) {
        RotaryBus.acquire(M3EValveOwner)
        onDispose { RotaryBus.release(M3EValveOwner) }
    }

    LaunchedEffect(state, sections) {
        RotaryBus.events.collect { delta ->
            // 一个物理刻度 = 一张卡；长按（Activity 层已按 PageLines 放大）自动变成一屏
            val rows = (abs(delta) / RotaryBus.PixelsPerUnit).roundToInt().coerceAtLeast(1)
            val target = state.anchorItemIndex + if (delta > 0f) rows else -rows
            state.animateScrollToItem(target.coerceIn(0, (sections.sumOf { it.items.size } + sections.size - 1)))
            context.vibrateTick()
        }
    }

    ScreenScaffold(
        scrollState = state,
        // 注：`TimeText()` 在 1.7.1 的这个重载里没有画出来（实测：槽位换成纯色 Text 同样不可见，
        // 顶部 y[0..144] 全黑）。这里不保留一个"看起来有时钟"的死代码，改为不显示时钟。
    ) { contentPadding ->
        TransformingLazyColumn(
            state = state,
            contentPadding = contentPadding,
            flingBehavior = TransformingLazyColumnDefaults.snapFlingBehavior(state),
            // 关掉库自带的表冠通道：否则与上面的 RotaryBus 同时生效，一格会走两张卡
            rotaryScrollableBehavior = null,
        ) {
            sections.forEach { section ->
                item(key = "header-${section.titleRes}") {
                    CircleFit(screenHeightPx, M3EEdgeScaleMin) {
                        ListHeader { Text(stringResource(section.titleRes)) }
                    }
                }
                items(section.items, key = { it.key.name }) { item ->
                    CircleFit(screenHeightPx, M3EEdgeScaleMin) {
                        SettingRow(
                            item = item,
                            store = store,
                            onChanged = { refresh() },
                            onEditText = { editing = it },
                            onCycleChoice = { key, control ->
                                val at = control.options.indexOfFirst { it.value == control.current }
                                val next = control.options[(at + 1).mod(control.options.size)].value
                                store.applyChoice(key, next)
                                refresh()
                            },
                            onStep = { key, control, steps ->
                                store.applyNumber(
                                    key,
                                    stepNumber(control.value, steps, control.min, control.max, control.step),
                                )
                                refresh()
                            },
                        )
                    }
                }
            }
        }
    }

    val editKey = editing
    if (editKey != null) {
        val item = sections.flatMap { it.items }.firstOrNull { it.key == editKey }
        if (item != null) {
            SettingsTextDialog(
                item = item,
                onDismiss = { editing = null },
                onSave = { text ->
                    store.applyText(editKey, text)
                    refresh()
                    editing = null
                    scope.launch { /* 保存后无需额外动作 */ }
                },
            )
        } else {
            editing = null
        }
    }
}

/**
 * 一行设置：按控件类型选官方组件。
 *
 * 所有可选组件都在 `compose-material3:1.7.1` 的 `classes.jar` 里核过签名，
 * 不自己拼外壳、不手绘徽标。
 */
@Composable
private fun SettingRow(
    item: SettingItem,
    store: SettingsStore,
    onChanged: () -> Unit,
    onEditText: (SettingsKey) -> Unit,
    onCycleChoice: (SettingsKey, SettingControl.Choice) -> Unit,
    onStep: (SettingsKey, SettingControl.Number, Int) -> Unit,
) {
    when (val control = item.control) {
        is SettingControl.Toggle -> SplitSwitchButton(
            checked = control.on,
            onCheckedChange = { next ->
                store.applyToggle(item.key, next)
                onChanged()
            },
            toggleContentDescription = null,
            onContainerClick = {
                store.applyToggle(item.key, !control.on)
                onChanged()
            },
            enabled = item.enabled,
            label = { Text(stringResource(item.titleRes)) },
        )

        is SettingControl.Number -> Card(
            onClick = { onStep(item.key, control, 1) },
            enabled = item.enabled,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(item.titleRes),
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.bodyMedium,
                )
                Text(
                    text = numberText(control),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            Slider(
                value = control.value,
                onValueChange = { next ->
                    store.applyNumber(item.key, next)
                    onChanged()
                },
                steps = sliderSteps(control),
                valueRange = control.min..control.max,
                segmented = sliderSteps(control) <= 8,
                enabled = item.enabled,
                modifier = Modifier.padding(top = 8.dp),
            )
        }

        is SettingControl.Choice -> Card(
            onClick = { onCycleChoice(item.key, control) },
            enabled = item.enabled,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(item.titleRes),
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.bodyMedium,
                )
                Text(
                    text = choiceLabel(control),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }

        is SettingControl.Text -> Card(
            onClick = { onEditText(item.key) },
            enabled = item.enabled,
        ) {
            Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = stringResource(item.titleRes),
                    style = MaterialTheme.typography.bodyMedium,
                )
                Text(
                    text = textDisplay(control),
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 1,
                )
            }
        }
    }
}

/** 数值行的取值文本（带单位资源）。 */
@Composable
private fun numberText(control: SettingControl.Number): String {
    val number = formatNumber(control.value, control.decimals)
    return control.unitRes?.let { stringResource(it, number) } ?: number
}

/** 选项行的取值文本。 */
@Composable
private fun choiceLabel(control: SettingControl.Choice): String {
    val option = control.options.firstOrNull { it.value == control.current }
    return option?.labelRes?.let { stringResource(it) } ?: control.current
}

/** 文本行的取值文本：密钥类只显示"已设置/未设置"，绝不显示原文。 */
@Composable
private fun textDisplay(control: SettingControl.Text): String = when {
    !control.secret -> control.display
    control.display == MASKED_SECRET -> stringResource(R.string.settings_value_secret_set)
    else -> stringResource(R.string.settings_value_secret_unset)
}

/** 官方 `Slider` 的 `steps` 是"两端之间的中间档数"，所以是区间数减一。 */
private fun sliderSteps(control: SettingControl.Number): Int {
    val intervals = ((control.max - control.min) / control.step).roundToInt()
    return (intervals - 1).coerceIn(0, 32)
}

/**
 * M3E 的文本编辑弹窗：官方 `AlertDialog`（确认/取消形态）+ 上游 `BasicTextField`。
 *
 * Wear material3 1.7.1 **没有任何文本输入组件**（`classes.jar` 全量枚举过：无 `TextField` /
 * `OutlinedTextField`），官方预期的做法就是自己拿上游 `BasicTextField` 套一层。
 *
 * 输入框**永远从空开始**：密钥原文不回填，"掩码被写回"这条路因此不存在。
 */
@Composable
private fun SettingsTextDialog(
    item: SettingItem,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
) {
    val secret = (item.control as? SettingControl.Text)?.secret == true
    var draft by remember { mutableStateOf("") }
    var problem by remember { mutableStateOf<EndpointProblem?>(null) }

    fun submit() {
        val error = validateSettingText(item.key, draft)
        if (error != null) {
            problem = error
            return
        }
        onSave(draft)
    }

    val error = problem
    AlertDialog(
        visible = true,
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = { submit() }) {
                Text(stringResource(R.string.settings_action_save))
            }
        },
        title = { Text(stringResource(item.titleRes)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                BasicTextField(
                    value = draft,
                    onValueChange = {
                        draft = it
                        problem = null
                    },
                    textStyle = MaterialTheme.typography.bodyMedium,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        imeAction = ImeAction.Done,
                        keyboardType = if (secret) {
                            androidx.compose.ui.text.input.KeyboardType.Password
                        } else {
                            androidx.compose.ui.text.input.KeyboardType.Text
                        },
                    ),
                    keyboardActions = KeyboardActions(onDone = { submit() }),
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(
                    text = error?.let { stringResource(it.messageRes()) }
                        ?: item.summaryRes?.let { stringResource(it) }
                        .orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        },
    )
}
