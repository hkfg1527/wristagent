package com.example.myapplication.presentation.ui.settings

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.wear.compose.foundation.lazy.TransformingLazyColumn
import androidx.wear.compose.foundation.lazy.TransformingLazyColumnScope
import androidx.wear.compose.foundation.lazy.TransformingLazyColumnState
import androidx.wear.compose.material3.ButtonDefaults
import androidx.wear.compose.material3.Card
import androidx.wear.compose.material3.CardDefaults
import androidx.wear.compose.material3.EdgeButton
import androidx.wear.compose.material3.EdgeButtonSize
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.ScreenScaffold
import androidx.wear.compose.material3.ScrollIndicator
import androidx.wear.compose.material3.SplitSwitchButton
import androidx.wear.compose.material3.Text
import androidx.wear.compose.material3.TimeText
import com.example.myapplication.R
import com.example.myapplication.presentation.ui.scroll.CircleFit
import com.example.myapplication.presentation.ui.scroll.SilkyMotion
import com.example.myapplication.presentation.ui.scroll.SilkyMotions
import com.example.myapplication.presentation.ui.scroll.rememberSilkyMotion
import com.example.myapplication.presentation.ui.scroll.silkyRotary
import com.example.myapplication.presentation.ui.scroll.silkyRow
import kotlinx.coroutines.flow.collect

/**
 * M3E 设置页的统一几何。
 *
 * 只留两条**必须**的常量：
 * 1. [RowMinHeight] —— 两种行（导航行 / 开关行）的下限高度，保证"胶囊大小统一"。
 *    官方 M3 组件本身**不再锁高**，所以统一靠下限而不是钉死：内容长高了行也跟着长。
 * 2. [RowSpacing] —— 行间间距。官方 M2.5 列表规范：间距取 4dp 的倍数，同组元素 4dp。
 *
 * 表冠、圆屏收边、逐行错峰入场**全部复用 `presentation/ui/scroll/SilkyScroll.kt`** ——
 * 那套是上一阶段在真机上反复调出来、用户认可过手感的实现，不重新发明。
 */
object SettingsLayout {

    /** 两种行的共同下限高度（Wear 触控下限 48dp）。 */
    val RowMinHeight: Dp = 48.dp

    /** 行间距：4dp 的倍数，同组元素取下限。 */
    val RowSpacing: Dp = 4.dp

    /**
     * 详情页内容区行距（修复③「头重脚轻」重排）：标题栏转为轻量后，内容行按组间 8dp
     * （仍是 4dp 的倍数）排布，视觉重心从标题移向内容。数值页内容高于屏、本来就靠滚动，
     * 不受根页面裁剪红线约束（R3 只限根页面）。
     */
    val DetailRowSpacing: Dp = 8.dp

    /** 行内左右留白（仅用于自绘的分区标题）。 */
    val RowPadding: Dp = 12.dp
}

/**
 * 设置页三层共用的骨架。
 *
 * 骨架取自 [com.example.myapplication.presentation.ui.scroll.SilkyListScreen]：
 * `ScreenScaffold`（官方弧形时间 + 右侧滚动指示器）+ `TransformingLazyColumn` +
 * `Modifier.silkyRotary(state)`（表冠接上列表、与触摸共用同一套吸附）。
 * 三层用同一个骨架，于是返回键、指示器、边距、表冠手感在三层里完全一致。
 *
 * [centered] 给详情页用：内容比屏幕矮时垂直居中，而不是从顶部堆上去留半屏空白。
 *
 * [centerFirstItem] 是 B2：列表**静止在起点**时把首项中心锚到屏心
 * （判据：首项中心 y = 屏心 ±8px）。走官方锚点偏移（负值 = 首项落在顶距之下，
 * 滚动位置仍是列表起点），数值由纯函数 [SettingsFirstItemCenter.anchorScrollOffsetPx]
 * 计算；只在「无滚动进行中 + 已在列表起点」时锚定一次，离开起点绝不干预。
 * 不用 contentPadding：真机复验证明锚点机制会在 padding 变化时自动补偿滚动，
 * padding 方案结构性无效（见 [SettingsFirstItemCenter] 的依据注释）。
 * 详情页（[centered]）不套用：它们的整叠内容已按 `CenterVertically` 居中，再锚会双重偏移，
 * 且数值页内容高于屏心，锚了会把滑杆顶出可点区。
 */
@Composable
fun SettingsScreenScaffold(
    state: TransformingLazyColumnState,
    onBack: () -> Unit,
    motion: SilkyMotion = SilkyMotions.M3e,
    centered: Boolean = false,
    centerFirstItem: Boolean = false,
    /**
     * 表冠是否驱动这个列表。
     *
     * 数值详情页关掉它：那一页的表冠属于**读数**（逐格调值），如果同时挂 `silkyRotary`，
     * 转一格会既改值又滚列表。
     */
    rotaryTarget: Boolean = true,
    userScrollEnabled: Boolean = true,
    /** 行间距：列表页取默认 4dp；详情子页传 [SettingsLayout.DetailRowSpacing] 重排内容区（修复③）。 */
    rowSpacing: Dp = SettingsLayout.RowSpacing,
    content: TransformingLazyColumnScope.(SilkyMotion) -> Unit,
) {
    val effective = rememberSilkyMotion(motion)
    val density = LocalDensity.current
    val configuration = LocalConfiguration.current
    val screenHeightPx = with(density) { configuration.screenHeightDp.dp.toPx() }
    val animated = LocalAnimationsEnabled.current
    // B2：已经按哪个首项高度锚过屏心。首项高度变了才允许重锚（系统字体缩放等），
    // 否则一次锚定后不再干预，绝不与用户滚动打架。
    var anchoredForItemHeightPx by remember { mutableIntStateOf(Int.MIN_VALUE) }
    ScreenScaffold(
        scrollState = state,
        // 官方边键：贴圆下缘的月牙形按钮，列表能往上滚时自己出来
        edgeButton = { SettingsEdgeBackButton(onBack) },
        timeText = { TimeText() },
        scrollIndicator = { ScrollIndicator(state) },
    ) { contentPadding ->
        val scaffoldTopPx = with(density) { contentPadding.calculateTopPadding().toPx() }
        if (centerFirstItem) {
            LaunchedEffect(screenHeightPx, scaffoldTopPx) {
                snapshotFlow {
                    TopRestProbe(
                        scrolling = state.isScrollInProgress,
                        canScrollBackward = state.canScrollBackward,
                        firstItemHeightPx = state.layoutInfo.visibleItems.firstOrNull()?.transformedHeight ?: 0,
                    )
                }.collect { probe ->
                    // 只在「无滚动进行中 + 已在列表起点」时锚定：一旦离开起点
                    // （canScrollBackward = true）绝不干预，用户滚到哪算哪；
                    // 回到起点时锚定偏移本身就是起点，无需再动。
                    if (probe.scrolling || probe.canScrollBackward) return@collect
                    if (probe.firstItemHeightPx <= 0) return@collect
                    if (probe.firstItemHeightPx == anchoredForItemHeightPx) return@collect
                    anchoredForItemHeightPx = probe.firstItemHeightPx
                    val offset = SettingsFirstItemCenter.anchorScrollOffsetPx(
                        screenHeightPx,
                        probe.firstItemHeightPx.toFloat(),
                        scaffoldTopPx,
                    )
                    if (offset < 0) {
                        // 负的锚点偏移 = 首项落到脚手架顶距之下（屏心），滚动位置仍是列表起点：
                        // canScrollBackward 保持 false，下拉退出手势的「在顶部」判定不受影响。
                        // 依据：1.7.1 字节码 requestScrollToItem → snapToItemIndexInternal，
                        // 构造期对 index >= 0 的偏移原样保留（负偏移受支持）；
                        // requestAnchorItem 在 1.7.1 不存在（release notes 里属 1.7.0-alpha01）。
                        if (animated) {
                            state.animateScrollToItem(0, offset)
                        } else {
                            state.requestScrollToItem(0, offset)
                        }
                    }
                }
            }
        }
        TransformingLazyColumn(
            state = state,
            contentPadding = contentPadding,
            modifier = if (rotaryTarget) Modifier.silkyRotary(state) else Modifier,
            userScrollEnabled = userScrollEnabled,
            verticalArrangement = Arrangement.spacedBy(
                rowSpacing,
                if (centered) Alignment.CenterVertically else Alignment.Top,
            ),
        ) {
            content(effective)
        }
    }
}

/** B2 的静止态观察样本：是否滚动中、是否在列表起点、首项高度。 */
private data class TopRestProbe(
    val scrolling: Boolean,
    val canScrollBackward: Boolean,
    val firstItemHeightPx: Int,
)

/**
 * 底部月牙返回键（官方 `EdgeButton`）。
 *
 * `ScreenScaffold` 只在列表**还能往上滚**时才把它画出来 —— 这正是"会出来一个类似月牙的
 * 返回键"该有的行为：静止在顶部时不占地方、不遮内容，滚开了才出现。
 * 形状由官方 `EdgeButtonShape` 算（贴住圆屏下缘的那一弯），不需要自定义 shape。
 *
 * 早先试过自绘一条常驻胶囊，真机上会永久压住列表最后一行，弃用。
 */
@Composable
fun SettingsEdgeBackButton(onBack: () -> Unit) {
    val label = stringResource(R.string.settings_detail_back)
    EdgeButton(
        onClick = onBack,
        buttonSize = EdgeButtonSize.Small,
        colors = ButtonDefaults.buttonColors(),
        modifier = Modifier.semantics { contentDescription = label },
    ) {
        Text(
            text = "‹",
            style = MaterialTheme.typography.titleLarge,
            textAlign = TextAlign.Center,
        )
    }
}

/**
 * 一行的装饰：错峰入场 + 边缘淡出 + 等比收边。
 *
 * 收边只做一次（[CircleFit] 缩 `graphicsLayer` 的比例），淡出只改 alpha ——
 * 这条分工在 `SilkyScroll.kt` 的注释里写死了：再乘一次缩放就是双重压缩，行会被压扁。
 *
 * @param index 行序号，决定入场错峰的延迟
 * @param fit 是否交给 [CircleFit] 用 `graphicsLayer` 收边。
 *   参与容器变形的行必须传 `false`，改用 [settingsChordWidth] 的**布局宽度**收边 ——
 *   否则共享元素读到的是没缩过的边界，动画起点会先跳一下。
 */
@Composable
fun SettingsRowFrame(
    index: Int,
    motion: SilkyMotion,
    fit: Boolean = true,
    content: @Composable () -> Unit,
) {
    Box(modifier = Modifier.fillMaxWidth().silkyRow(index, motion)) {
        if (fit) {
            CircleFit(minScale = motion.edgeScaleMin) { content() }
        } else {
            content()
        }
    }
}

/**
 * 导航行：标题在左、取值在右。
 *
 * 高度只给 [SettingsLayout.RowMinHeight] 下限。取值列**按内容取宽、最多占一半**，
 * 剩下的整段宽度归标题：240dp 的边缘行半列只有 135–179px，两列对半分时
 * `Request timeout` / `Temperature` 这类标题必被截断，而它们的取值其实只有 `40 s`。
 * 取值确实很长（接口地址）时照旧省略，完整值在详情页里。
 *
 * B1：标题字号/行高随行的展开比例联动（[SettingsMorphText]）——屏心回到基准字号，
 * 靠近上下缘按收边下限缩小。比例只看行中心的竖直位置，量位置用 `onGloballyPositioned`，
 * 收敛性与 `CircleFit` 同源（字号只影响内容高度，行高由 48dp 下限主导，不会振荡）。
 *
 * @param titleMaxLines 标题允许几行。第一层分区卡传 2：`Memory & prompt` 在半列里放不下。
 * @param titleStyle 标题字号。第一层分区卡传 `bodyMedium`：边缘卡的标题列只有 167px，
 *   `Connection` / `Generation` 用 `bodyLarge` 会在词中间折行（`Connectio` / `n`）。
 * @param edgeScaleMin 展开比例的下限，与行的收边下限保持同一条曲线（[SilkyMotion.edgeScaleMin]）。
 */
@Composable
fun SettingsNavRow(
    title: String,
    value: String,
    enabled: Boolean = true,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    titleMaxLines: Int = 1,
    titleStyle: TextStyle = MaterialTheme.typography.bodyLarge,
    edgeScaleMin: Float = SilkyMotions.M3e.edgeScaleMin,
) {
    val morphCenterYPx = remember { mutableFloatStateOf(Float.NaN) }
    val density = LocalDensity.current
    val configuration = LocalConfiguration.current
    val screenHeightPx = with(density) { configuration.screenHeightDp.dp.toPx() }
    Card(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = SettingsLayout.RowMinHeight)
            .onGloballyPositioned { coordinates ->
                if (coordinates.size.height > 0) {
                    morphCenterYPx.floatValue =
                        coordinates.positionInRoot().y + coordinates.size.height / 2f
                }
            },
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val valueMaxWidth = maxWidth * 0.5f
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = title,
                    style = SettingsMorphText.morphedTextStyle(
                        titleStyle,
                        morphCenterYPx.floatValue,
                        screenHeightPx,
                        edgeScaleMin,
                    ),
                    maxLines = titleMaxLines,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = value,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.End,
                    modifier = Modifier.widthIn(max = valueMaxWidth),
                )
            }
        }
    }
}

/**
 * 开关行：官方 `SplitSwitchButton`（左标题右开关），下限高度与导航行相同。
 *
 * 官方组件自带"点标签也能切换"的语义（`onContainerClick`），所以不需要再包一层 Card。
 * B1：标题字号/行高随展开比例联动，与 [SettingsNavRow] 同一条曲线。
 */
@Composable
fun SettingsToggleRow(
    title: String,
    checked: Boolean,
    enabled: Boolean = true,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    edgeScaleMin: Float = SilkyMotions.M3e.edgeScaleMin,
) {
    val morphCenterYPx = remember { mutableFloatStateOf(Float.NaN) }
    val density = LocalDensity.current
    val configuration = LocalConfiguration.current
    val screenHeightPx = with(density) { configuration.screenHeightDp.dp.toPx() }
    SplitSwitchButton(
        checked = checked,
        onCheckedChange = onCheckedChange,
        toggleContentDescription = null,
        onContainerClick = { onCheckedChange(!checked) },
        enabled = enabled,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = SettingsLayout.RowMinHeight)
            .onGloballyPositioned { coordinates ->
                if (coordinates.size.height > 0) {
                    morphCenterYPx.floatValue =
                        coordinates.positionInRoot().y + coordinates.size.height / 2f
                }
            },
        label = {
            Text(
                text = title,
                style = SettingsMorphText.morphedTextStyle(
                    MaterialTheme.typography.bodyLarge,
                    morphCenterYPx.floatValue,
                    screenHeightPx,
                    edgeScaleMin,
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
    )
}

/**
 * 选项行（详情页专用）：一整行只放一个候选值，选中项在右侧打勾。
 *
 * 为什么不用 [SettingsNavRow]：那种行是"标题半列 + 取值半列"，而候选项本身就是取值 ——
 * 半列会把 `deepseek-reasoner` 截成 `deepse…`，两个模型看起来一模一样（真机上出现过）。
 * 这里让文字占满整行，字号也降一档，长 ID 才有机会完整显示。
 */
@Composable
fun SettingsOptionRow(
    text: String,
    selected: Boolean,
    enabled: Boolean = true,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    edgeScaleMin: Float = SilkyMotions.M3e.edgeScaleMin,
) {
    val morphCenterYPx = remember { mutableFloatStateOf(Float.NaN) }
    val density = LocalDensity.current
    val configuration = LocalConfiguration.current
    val screenHeightPx = with(density) { configuration.screenHeightDp.dp.toPx() }
    Card(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = SettingsLayout.RowMinHeight)
            .onGloballyPositioned { coordinates ->
                if (coordinates.size.height > 0) {
                    morphCenterYPx.floatValue =
                        coordinates.positionInRoot().y + coordinates.size.height / 2f
                }
            },
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = text,
                style = SettingsMorphText.morphedTextStyle(
                    MaterialTheme.typography.bodyMedium,
                    morphCenterYPx.floatValue,
                    screenHeightPx,
                    edgeScaleMin,
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            if (selected) {
                Text(
                    text = "✓",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}

/** 分区标题：一行小字，不占一张卡的位置，也不手绘任何徽标。 */@Composable
fun SettingsGroupLabel(title: String, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.fillMaxWidth().padding(horizontal = SettingsLayout.RowPadding),
        contentAlignment = Alignment.CenterStart,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
