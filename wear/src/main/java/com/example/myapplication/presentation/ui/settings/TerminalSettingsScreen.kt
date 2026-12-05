package com.example.myapplication.presentation.ui.settings

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.requiredHeight
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.myapplication.R
import com.example.myapplication.presentation.RotaryBus
import com.example.myapplication.presentation.ui.settings.stylekit.TerminalPalette
import com.example.myapplication.presentation.ui.settings.stylekit.TerminalText
import kotlin.math.roundToInt

/** 终端页的表冠闸门持有者：退出必须释放（`RotaryBus` 按持有者计数，不是布尔量）。 */
private const val TerminalValveOwner = "settings-terminal"

/** 左右滑过多少 dp 算一格：太短会误触，太长在 192dp 屏上滑不出来。 */
private const val NudgeCellDp = 22f

/**
 * 终端外观的设置页。
 *
 * 三条硬规矩来自 `docs/HANDOFF.md` §5.3：
 * 1. **行数按屏高推导**，不写死。推导在 [TerminalGrid]，这里只消费结果；视口高严格等于
 *    `行数 × 行高`，所以任何屏上都不会露半个行 —— 192dp 上首尾被切的根因就是露了半行。
 * 2. 不压圆边：整块网格垂直居中，左右内缩由弦长算出（[TerminalGrid.contentWidthPx]），
 *    于是同一列数值在整页里始终对齐。
 * 3. 只在终端上 `RotaryBus.acquire/release`，`DisposableEffect` 里成对。
 *
 * 交互口径：表冠 / 上下键逐行（长按由 Activity 层换算成一屏）；**视口中点那一行是光标行**，
 * 反白显示；确认键执行光标行；数值行左右滑调值；文本行确认后进页内编辑。
 */
@Composable
fun TerminalSettingsScreen(
    store: SettingsStore,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val densityScale = density.density

    val linePx = TerminalGrid.linePx(densityScale)
    val lineDp = TerminalGrid.LineHeightDp.dp

    val valuesState = remember { mutableStateOf(store.snapshot()) }
    val cursorState = remember { mutableIntStateOf(0) }
    val remainderState = remember { mutableFloatStateOf(0f) }
    val editingState = remember { mutableStateOf<SettingsKey?>(null) }

    val values = valuesState.value
    val rows = remember(values) { terminalRows(values) }

    val textStyle = TextStyle(
        color = TerminalPalette.Foreground,
        fontFamily = FontFamily.Monospace,
        fontSize = TerminalGrid.FontSizeSp.sp,
        // 必须显式给 lineHeight：等宽字体默认行高约 22sp，会把 18dp 的行撑到 44px（真机实测过）。
        lineHeight = TerminalGrid.FontSizeSp.sp,
    )
    val dimStyle = textStyle.copy(color = TerminalPalette.ForegroundDim)

    // 版本号取编译期常量：`PackageManager.getPackageInfo(..., 0).versionName` 在本机（targetSdk 37）
    // 实测返回空串，横幅会变成一条没有版本号的 `wristagent` —— 终端顶栏的意义就是"这一版是什么"。
    val versionName = com.example.myapplication.BuildConfig.VERSION_NAME

    BackHandler(enabled = editingState.value == null) { onBack() }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(TerminalPalette.Background),
    ) {
        val screenPx = constraints.maxWidth.toFloat()
        val lines = TerminalGrid.linesFor(
            screenSizePx = screenPx,
            linePx = linePx,
            minContentPx = TerminalGrid.minContentPx(densityScale),
            marginPx = TerminalGrid.marginPx(densityScale),
        )
        // 顶部横幅 1 行 + 底部状态行 1 行，其余全是内容行（200 行总表版式：横幅 → 内容 → 状态）
        val bodyLines = (lines - 2).coerceAtLeast(1)
        val contentWidth = with(density) {
            TerminalGrid.contentWidthPx(
                screenPx,
                lines,
                linePx,
                TerminalGrid.marginPx(densityScale),
            ).toDp()
        }
        val maxOffset = (rows.size - bodyLines).coerceAtLeast(0)

        // 光标是**独立状态**，视口跟着光标走：先把光标尽量放在中点，到两端时贴边。
        // 旧模型把光标钉在"偏移 + 半屏"，于是最后 bodyLines/2 行永远选不中（末尾的「外观风格」就中招）。
        val cursor = cursorState.intValue.coerceIn(0, (rows.size - 1).coerceAtLeast(0))
        val offset = (cursor - bodyLines / 2).coerceIn(0, maxOffset)
        val currentSection = rows.getOrNull(cursor)?.let { stringResource(it.sectionTitleRes) }.orEmpty()

        DisposableEffect(Unit) {
            RotaryBus.acquire(TerminalValveOwner)
            onDispose { RotaryBus.release(TerminalValveOwner) }
        }

        /**
         * 像素增量 -> 整行。**读写的都是 remember 出来的状态对象**（不是捕获的局部副本），
         * 所以 `LaunchedEffect` 里跑起来永远是当前值，不会因为重组而拿到旧偏移。
         */
        fun scrollByPixels(delta: Float) {
            val step = TerminalGrid.rotaryLines(remainderState.floatValue, delta, linePx)
            remainderState.floatValue = step.remainder
            if (step.lines == 0) return
            val next = (cursorState.intValue + step.lines).coerceIn(0, (rows.size - 1).coerceAtLeast(0))
            if (next != cursorState.intValue) {
                cursorState.intValue = next
                context.vibrateTick()
            }
        }

        fun activate(index: Int) {
            val item = rows.getOrNull(index)?.item ?: return
            if (!item.enabled) {
                context.vibrateConfirm()
                return
            }
            when (val control = item.control) {
                is SettingControl.Toggle -> {
                    store.applyToggle(item.key, !control.on)
                    context.vibrateConfirm()
                }
                is SettingControl.Choice -> {
                    // 终端没有子页：确认键在候选项里循环。少一层页面就少一次迷路。
                    val at = control.options.indexOfFirst { it.value == control.current }
                    val next = control.options[((at + 1).coerceAtLeast(0)) % control.options.size].value
                    store.applyChoice(item.key, next)
                    context.vibrateConfirm()
                }
                is SettingControl.Text -> {
                    editingState.value = item.key
                    context.vibrateConfirm()
                }
                is SettingControl.Number -> context.vibrateTick()
            }
            valuesState.value = store.snapshot()
        }

        fun nudge(index: Int, steps: Int) {
            val item = rows.getOrNull(index)?.item ?: return
            if (!item.enabled) return
            val control = item.control as? SettingControl.Number ?: return
            store.applyNumber(
                item.key,
                stepNumber(control.value, steps, control.min, control.max, control.step),
            )
            valuesState.value = store.snapshot()
            context.vibrateTick()
        }

        // 表冠 / 确认键：只订阅，不依赖 Compose 焦点（真机上焦点经常被别处拿走）
        LaunchedEffect(values.rotaryGain, maxOffset, linePx) {
            RotaryBus.events.collect { delta -> scrollByPixels(delta * values.rotaryGain) }
        }
        LaunchedEffect(rows, maxOffset, bodyLines) {
            RotaryBus.activations.collect {
                activate(cursorState.intValue.coerceIn(0, (rows.size - 1).coerceAtLeast(0)))
            }
        }

        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .width(contentWidth),
        ) {
            // 顶栏：`wristagent vX.Y.Z`
            //
            // 字号 10sp 是**量出来的**，不是审美：12sp 等宽在 192dp 上每字符 ≈ 13.5px，
            // 而网格可用宽只有 115dp（230px）—— 20 字符需要 ≈ 270px，会被裁成 `wristagent v0.0.0`。
            // 10sp 每字符 ≈ 11.25px，正好装下；状态行仍用 12sp。
            val bannerStyle = dimStyle.copy(
                fontSize = (TerminalGrid.FontSizeSp - 2f).sp,
                lineHeight = (TerminalGrid.FontSizeSp - 2f).sp,
            )
            BasicText(
                text = TerminalText.BANNER_PREFIX + versionName,
                style = bannerStyle,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Clip,
                modifier = Modifier.fillMaxWidth().height(lineDp),
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(lineDp * bodyLines)
                    .clipToBounds()
                    .pointerInput(maxOffset) {
                        detectVerticalDragGestures { _, dragAmount -> scrollByPixels(-dragAmount) }
                    },
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    // 只渲染"当前窗口"里的行。
                    //
                    // 之前是"整列 + 负偏移"的虚拟滚动，真机上滚深了就空白（实测：偏移 15 行只剩半屏、
                    // 20 行全空）—— 外层固定高度会把超出的行压成 0 高，`requiredHeight` 也没能救回来。
                    // 行数本来就知道（bodyLines），直接切片最简单也最稳，且整行对齐、永不露半行。
                    val visibleRows = rows.drop(offset).take(bodyLines)
                    visibleRows.forEachIndexed { i, row ->
                        val index = offset + i
                        val selected = index == cursor
                        TerminalRowLine(
                            row = row,
                            selected = selected,
                            lineHeight = lineDp,
                            style = textStyle,
                            dimStyle = dimStyle,
                            modifier = Modifier.fillMaxWidth().then(
                                if (row.item?.control is SettingControl.Number) {
                                    Modifier.pointerInput(index, row.item) {
                                        val cell = NudgeCellDp * densityScale
                                        var acc = 0f
                                        detectHorizontalDragGestures(onDragEnd = { acc = 0f }) { _, dx ->
                                            acc += dx
                                            while (acc >= cell) {
                                                acc -= cell
                                                nudge(index, 1)
                                            }
                                            while (acc <= -cell) {
                                                acc += cell
                                                nudge(index, -1)
                                            }
                                        }
                                    }
                                } else {
                                    Modifier
                                },
                            ),
                        )
                    }
                }
            }

            // 底部状态行：页码/总页 · 行数 · 当前分区
            BasicText(
                text = TerminalText.statusLine(
                    page = offset / bodyLines + 1,
                    pages = (rows.size + bodyLines - 1) / bodyLines,
                    lines = rows.size,
                    section = currentSection,
                ),
                style = dimStyle,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Clip,
                modifier = Modifier.fillMaxWidth().height(lineDp),
            )
        }
    }

    val editKey = editingState.value
    if (editKey != null) {
        val editItem = rows.firstOrNull { it.item?.key == editKey }?.item
        if (editItem != null) {
            TerminalTextEditor(
                titleRes = editItem.titleRes,
                key = editKey,
                store = store,
                onDone = {
                    valuesState.value = store.snapshot()
                    editingState.value = null
                },
                onCancel = { editingState.value = null },
            )
        } else {
            editingState.value = null
        }
    }
}

/** 终端的一行：分区头（[item] == null）或普通设置行。 */
private data class TerminalRow(
    /** 该行所属分区的标题资源（给底部状态行）。 */
    val sectionTitleRes: Int,
    /** null = 分区头。 */
    val item: SettingItem? = null,
)

/** 快照 -> 终端行。分区头自成一行，不额外占行（`# 标题 ─────`）。 */
private fun terminalRows(values: SettingsValues): List<TerminalRow> = buildList {
    buildSettingsSections(values).forEach { section ->
        add(TerminalRow(sectionTitleRes = section.titleRes))
        section.items.forEach { item ->
            add(TerminalRow(sectionTitleRes = section.titleRes, item = item))
        }
    }
}

/**
 * 一行终端文本。
 *
 * 选中行反白（绿底黑字）；分区头画 `# 标题 ─────`；数值行在选中时用字符条替代表述，
 * 让"这一行能左右调"这件事在选中态自己说出来。
 */
@Composable
private fun TerminalRowLine(
    row: TerminalRow,
    selected: Boolean,
    lineHeight: Dp,
    style: TextStyle,
    dimStyle: TextStyle,
    modifier: Modifier = Modifier,
) {
    val fill = if (selected) TerminalPalette.Selected else null
    val foreground = if (selected) TerminalPalette.OnSelected else TerminalPalette.Foreground
    val background = if (fill != null) Modifier.background(fill) else Modifier

    Box(
        modifier = modifier.height(lineHeight).then(background),
        contentAlignment = Alignment.CenterStart,
    ) {
        val item = row.item
        if (item == null) {
            BasicText(
                text = TerminalText.sectionHeader(stringResource(row.sectionTitleRes)),
                style = dimStyle.copy(color = if (selected) foreground else TerminalPalette.ForegroundDim),
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Clip,
            )
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // 标题与取值各占一半：取值长时**两侧都省略**，而不是把标题挤成空
                // （真机实测过：`https://api.deepseek.com` 会把「接口地址」整条挤没）
                BasicText(
                    text = TerminalText.decorate(stringResource(item.titleRes), active = selected),
                    style = style.copy(color = if (item.enabled) foreground else dimStyle.color),
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                BasicText(
                    text = terminalValueText(item, selected),
                    style = style.copy(
                        color = if (item.enabled) foreground else dimStyle.color,
                        textAlign = androidx.compose.ui.text.style.TextAlign.End,
                    ),
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

/** 右列取值：开关是 `[ ON  ]`、选项是标签、数值是数字（选中时加字符条）、文本是掩码或内容。 */
@Composable
private fun terminalValueText(item: SettingItem, selected: Boolean): String = when (val control = item.control) {
    is SettingControl.Toggle -> TerminalText.toggleValue(control.on)
    is SettingControl.Choice -> {
        val option = control.options.firstOrNull { it.value == control.current }
        val label = option?.labelRes?.let { stringResource(it) } ?: control.current
        if (selected) "$label ▸" else label
    }
    is SettingControl.Number -> {
        val number = formatNumber(control.value, control.decimals)
        val unit = control.unitRes?.let { stringResource(it, number) } ?: number
        if (selected) TerminalText.valueBar(control.value, control.min, control.max) + " " + unit else unit
    }
    is SettingControl.Text -> when {
        !control.secret -> control.display
        control.display == MASKED_SECRET -> stringResource(R.string.settings_value_secret_set)
        else -> stringResource(R.string.settings_value_secret_unset)
    }
}

/**
 * 终端页内文本编辑（全屏浮层）。
 *
 * **输入框永远从空开始**：密钥类的原文不参与任何回填，所以"掩码被写回"这条路不存在。
 * 校验失败不写盘、只把原因打在下面一行 —— 终端里报错就该是"一行字 + 光标还在"。
 */
@Composable
private fun TerminalTextEditor(
    @androidx.annotation.StringRes titleRes: Int,
    key: SettingsKey,
    store: SettingsStore,
    onDone: () -> Unit,
    onCancel: () -> Unit,
) {
    var draft by remember { mutableStateOf("") }
    var problem by remember { mutableStateOf<EndpointProblem?>(null) }
    val focusRequester = remember { FocusRequester() }
    val style = TextStyle(
        color = TerminalPalette.Foreground,
        fontFamily = FontFamily.Monospace,
        fontSize = TerminalGrid.FontSizeSp.sp,
        lineHeight = TerminalGrid.FontSizeSp.sp,
    )
    val dimStyle = style.copy(color = TerminalPalette.ForegroundDim)

    BackHandler { onCancel() }
    LaunchedEffect(Unit) { runCatching { focusRequester.requestFocus() } }

    fun save() {
        val error = when (key) {
            SettingsKey.BASE_URL -> validateEndpoint(draft)
            SettingsKey.MCP_ENDPOINT -> validateEndpoint(draft, allowEmpty = true)
            // 空值 = 清空密钥，是合法操作
            else -> null
        }
        if (error != null) {
            problem = error
            return
        }
        store.applyText(key, draft)
        onDone()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(TerminalPalette.Background),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp, vertical = 40.dp),
        ) {
            BasicText(
                text = TerminalText.sectionHeader(stringResource(titleRes)),
                style = dimStyle,
            )
            // 输入行：`> ` + 输入框（空时显示暗色占位）
            Row(verticalAlignment = Alignment.CenterVertically) {
                BasicText(text = TerminalText.ROW_PREFIX, style = style)
                Box(modifier = Modifier.weight(1f)) {
                    if (draft.isEmpty()) {
                        BasicText(text = TerminalText.CURSOR_BLOCK, style = dimStyle)
                    }
                    BasicTextField(
                        value = draft,
                        onValueChange = {
                            draft = it
                            problem = null
                        },
                        textStyle = style,
                        cursorBrush = SolidColor(TerminalPalette.Foreground),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = { save() }),
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(focusRequester),
                    )
                }
            }
            // 校验失败：只写原因，不写盘
            val error = problem
            if (error != null) {
                BasicText(
                    text = TerminalText.ROW_PREFIX + stringResource(error.messageRes()),
                    style = style,
                )
            }
            BasicText(
                text = TerminalText.sectionHeader(stringResource(R.string.settings_terminal_hint_save)),
                style = dimStyle,
            )
        }
    }
}
