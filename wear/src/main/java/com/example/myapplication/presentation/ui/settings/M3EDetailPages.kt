package com.example.myapplication.presentation.ui.settings

import android.os.SystemClock
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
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
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.wear.compose.foundation.lazy.TransformingLazyColumnState
import androidx.wear.compose.foundation.lazy.rememberTransformingLazyColumnState
import androidx.wear.compose.material3.Card
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.Slider
import androidx.wear.compose.material3.Text
import com.example.myapplication.R
import com.example.myapplication.presentation.RotaryBus
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest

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

/** 数值详情页：标题 + 大号读数 + 官方滑杆 + 区间 + 说明。 */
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

    // R1-1 拖动节流：触拖走节流器 —— 拖动中只改内存态，值稳定满 150ms 或离开页面才写一次盘；
    // 表冠保持逐格立即写盘不变。两条路径共用 onValueChange 这一个落盘出口（SettingsStore.applyNumber）。
    val throttler = remember(item.key) {
        SliderCommitThrottler(
            min = control.min,
            max = control.max,
            commit = { change(it) },
            nowMillis = { SystemClock.elapsedRealtime() },
        )
    }
    // 拖动中的显示值：null = 没在拖动，读 store 快照。拖动中快照不更新，不给这层兜底，读数和滑块每帧回弹。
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
                // 表冠路径保持立即写盘；拖动若还留着未落盘值就作废它 —— 表冠新值优先，
                // 不然读数会被旧 pending 卡住、回不到快照值。
                throttler.cancel()
                dragValue = null
                change(next)
            }
        }
    }

    // 官方 Slider（1.7.1）是逐段步进器，没有 onValueChangeFinished，所以拖动结束的落盘时机
    // 就是"值稳定满 150ms"：每次改值重启本协程，稳定后才走 commitIfSettled。
    LaunchedEffect(dragValue) {
        if (dragValue == null) return@LaunchedEffect
        delay(SliderSettleMillis)
        if (throttler.commitIfSettled()) dragValue = null
    }
    // 离开页面（返回/切层/退出设置）兜底 flush：稳定窗没走完的最后一次改动不能丢。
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
        // 内容（标题 + 读数 + 滑杆 + 区间 + 说明）比 192dp 的屏高，
        // 关掉触摸滚动会让区间与说明两行永远不被组合出来 —— 表冠归读数，触摸负责滚。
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
                        // 拖动中只更新内存态；落盘交给稳定窗协程或离开页面时的 flush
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
        // 这一行曾经放过官方 StepperLevelIndicator 档位弧：它是整屏 Stepper 的配套件，
        // 塞进列表行会画成贴左缘的一条 214px 细弧、中间全空，还把摘要行挤进圆弧裁边。
        // 档位信息由读数 + 滑杆（≤8 档自动分段）+ 区间行已经给全，不再单独占一行。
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

/** 选项详情页：候选一次列全，当前项打勾。表冠滚列表、点选生效。 */
@Composable
fun M3EChoicePage(
    item: SettingItem,
    control: SettingControl.Choice,
    onPick: (String) -> Unit,
    onBack: () -> Unit,
) {
    val state = rememberTransformingLazyColumnState()

    SettingsScreenScaffold(state = state, onBack = onBack, rowSpacing = SettingsLayout.DetailRowSpacing) { motion ->
        item(key = "header") {
            SettingsHeaderRow(title = stringResource(item.titleRes), motion = motion, onBack = onBack)
        }
        // 行的发射与选中映射交给共享复用件：与会话抽屉的模型快捷切换同一份实现，
        // 外观与语义（键 = option.value、下标错峰、命中行打勾）与旧内联版完全一致。
        choiceRows(
            options = control.options,
            selectedIndex = selectedChoiceIndex(control.options, control.current) { option, current ->
                option.value == current
            },
            motion = motion,
            keyOf = { it.value },
            labelOf = { optionLabel(it) },
            enabled = item.enabled,
            onPick = { option -> onPick(option.value) },
        )
    }
}

/**
 * 文本详情页：输入 + 保存。
 *
 * **密钥行永远从空开始**（原文不参与回填）；非密钥行用现值起步，改一个字符不必整串重打，
 * 也不会因为"直接点保存"把已有值清空。
 * 不自动聚焦：表上键盘是整屏的，一进页就弹键盘会把页面本身盖住 —— 先看清再决定要不要改。
 *
 * **输入框不撤**。只有手表、没有手机的人也必须能改这些字段，所以"去网页端改"只能是提示，
 * 不能是唯一入口（用户 2026-12-06 明确否掉过"手表不可输入"的写法）。页面上同时给字符数：
 * 长提示词写到哪一步，是这一页唯一能自己判断"该换设备了"的依据。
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
    // 密钥空草稿的二次确认：第一次点保存只把提示打出来并上膛，第二次才真的清空。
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
    // 提示行要在脚手架之外算好：脚手架的 content 是**非 @Composable** 的 DSL lambda，
    // 里面只能调 item { } / items { }，不能直接调 stringResource。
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
                        .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.10f))
                        .padding(horizontal = 14.dp, vertical = 10.dp),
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
                        // 空输入框必须自证是输入框：没有占位时它就是一条空白胶囊，
                        // 密钥页尤其要命（那一页的草稿永远从空开始）。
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
                // 保存是一个动作而不是"标题 + 取值"两列，所以用标题卡（文字居中，与页头一致）；
                // 上膛后按钮自己改口 —— 用户盯着的是这个按钮，提示行在圆屏下缘未必看得见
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
        // 输入框留在手表上（只有手表的人也得能改），只是把更长的编辑路径指出来：
        // 圆屏上敲一屏文本是"能用但难受"，网页控制台才是这类字段的主场。
        //
        // 密钥行不给这条提示：那等于把"填密钥"引到局域网明文 HTTP + 4 位码的控制台上，
        // 安全账不划算；而且密钥既不长、也不是长文本场景。
        //
        // 字符数同理不给密钥行：那一页的输入框**永远从空开始**（原文不回填），
        // 显示"0 字符"会让人以为密钥是空的，一保存就等于清掉。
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

/**
 * 只读信息页（网页控制台）：访问码 + 监听地址。
 *
 * 为什么不挤在列表行里：`ip:port` 在 192dp 的行右半列会被截成 `192.16…`，而这一页的
 * 全部价值就是「能被读出来、照着敲进手机浏览器」—— 所以访问码用 displaySmall、地址用
 * bodyLarge，都居中、都不省略。
 *
 * 复制挂在**整张卡**上，不另起一行按钮：192dp 竖着只放得下两张卡，
 * 多一行就会把它挤进底部约 40px 的触摸死角，用户进来第一眼恰好按不到（真机量过）。
 *
 * 访问码与地址**必须在同一张卡里**：分成两张时地址会被挤到圆屏下缘那条窄弦上，
 * `192.168.167.239:8080` 二十个字符当场被裁成 `192.168.167.239:80`（真机量过）。
 *
 * 服务没在跑时**不给复制动作**：半个地址打开只会得到 401，用户会以为服务坏了。
 */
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
    // Wear 上复制完不会弹系统提示（那枚剪贴板气泡只在手机上出现），所以这一页必须自己回执：
    // 否则点下去除了"什么都没发生"没有第二种可能。回执借用底部那行说明的位置，不加新行。
    //
    // 计时用**递增序号**而不是布尔：1.4 秒内连点时布尔不变，计时器不会重启，
    // 「已复制」会在第一次点击后就提前消失，看起来像第二次没生效。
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
                                maxLines = 1,
                            )
                        }
                        Text(
                            text = address,
                            // bodyLarge 在卡片内边距里放不下 20 个字符（真机实测会少最后一位），
                            // 降一档刚好整行放下 —— 这一页存在的意义就是"不被截断"。
                            // 仍然显式给 Ellipsis：万一以后地址更长或系统字体放大，至少看得出被截了，
                            // 而不是静默少一位数字。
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
                                // 失败也必须说一声：点了整张卡却毫无变化，比没这个功能更糟
                                R.string.settings_console_copy_failed
                            }
                            flashSeq++
                        },
                        modifier = box,
                    ) { body() }
                } else {
                    // 同一个 `Card` 的另一个重载（没有 onClick 的那个），不是另一套组件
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

/** 「已复制」/「复制失败」这两个回执在屏幕上停留多久。 */
private const val FlashDurationMs = 1_400L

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
    // 只读行：地址本身（行右半列放不下会省略，详情页里是完整的）
    is SettingControl.Info -> control.address.ifBlank {
        stringResource(R.string.settings_console_not_running)
    }
}
