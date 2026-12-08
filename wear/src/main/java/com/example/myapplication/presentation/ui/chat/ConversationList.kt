package com.example.myapplication.presentation.ui.chat

import com.example.myapplication.presentation.ErrorMessage

import androidx.compose.foundation.gestures.ScrollableDefaults
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.myapplication.R
import androidx.wear.compose.foundation.lazy.ScalingLazyColumn
import androidx.wear.compose.foundation.lazy.ScalingLazyListState
import androidx.wear.compose.foundation.rotary.RotaryScrollableDefaults
import androidx.wear.compose.foundation.rotary.rotaryScrollable
import com.example.myapplication.agent.ApprovalVisualState
import com.example.myapplication.agent.contract.ConversationBlock
import com.example.myapplication.presentation.ChatBodyGeometry
import com.example.myapplication.presentation.ui.AgentSquareBlurBox
import com.example.myapplication.presentation.ui.ChatVisualMetrics
import com.example.myapplication.presentation.ui.RenderableConversationItem
import com.example.myapplication.presentation.ui.SpringColoredToolPill
import com.example.myapplication.presentation.ui.SpringStreamingText
import com.example.myapplication.presentation.ui.ThoughtPill
import com.example.myapplication.presentation.ui.UserChatBubble
import com.example.myapplication.presentation.ui.chat.CapsuleExpansion
import com.example.myapplication.presentation.ui.chat.CapsuleKeys
import com.example.myapplication.presentation.ui.components.Tone
import com.example.myapplication.presentation.ui.components.WearBanner
import com.example.myapplication.presentation.ui.theme.Wear

/** 连续列表：同说话者相邻两条的相接缝。
 *  不是 0：完全贴合会看起来像一张卡被切成两半，2dp 保留"这是两条消息"的暗示。 */
private val GroupSeamDp = 2.dp

/** 跨组的常规间距（与原先的 Space.Sm 一致：2dp + 10dp = 12dp）。 */
private val GroupGapDp = 10.dp

/**
 * 顶部时钟带遮罩色：不是纯黑，留约 14% 透明让内容隐约透出（用户要求"别那么黑"）。
 * DstIn 混合下 alpha 决定"抹掉多少"，0.86 即保留 14%。
 */
private val MatMaskColor = Wear.Palette.Bg.copy(alpha = 0.86f)

/** 列表条目 key：用户气泡用 block id，助手回合用回合 key，保证滚动位置稳定。 */
internal fun itemKeyOf(item: RenderableConversationItem): String = when (item) {
    is RenderableConversationItem.UserPrompt -> item.block.id
    is RenderableConversationItem.AssistantTurn -> item.key
}

/**
 * 文字与卡片一体联动滚动流 (M3 圆屏标准：边缘缩小淡出，不做整块抹除)。
 * 全屏纵向滑动，正文左右内缩 Wear.Space.Lg；靠近上下边缘时按位置自动缩小淡出，正文可与时钟/主键重叠。
 * 表冠事件由外部注入，列表只负责渲染与手势透传。
 */
@Composable
internal fun ConversationList(
    items: List<RenderableConversationItem>,
    listState: ScalingLazyListState,
    focusRequester: FocusRequester,
    listAlpha: Float,
    isApprovalFocus: Boolean,
    listBlurEffect: BlurEffect,
    errorMessage: String?,
    isStreamingBurst: Boolean,
    approvalVisualState: ApprovalVisualState,
    isTaskCompleted: Boolean,
    thinkingIntensity: Float,
    isRecordingVoice: Boolean,
    shockwaveProgress: Float,
    gridSpacingDp: Float,
    /** 已展开的胶囊键（ViewModel 持有）：滚动与重组都不会把它折回去。 */
    expandedCapsules: Set<String>,
    onToggleCapsule: (String) -> Unit,
    /** 简洁模式（ChatUiState.compactMode）：只收紧正文行高与块间距，见 [ChatBodyGeometry]。 */
    compactMode: Boolean = false,
    /**
     * 判定层认定的"新入场"条目 key（MessageEntranceState.entrancePendingKeys）：
     * 只有这些 key 的条目允许播入场动效，播不播再由 AnimatedMessageCard 的一次性标记收敛成一次。
     */
    entrancePendingKeys: Set<String> = emptySet(),
    /**
     * 空态引导判定结果（EmptyStatePolicy 产出，R2-1）：Hidden 时入口与警示都不渲染。
     * 入口卡**不进** [items] —— 入场判定只认消息条目，入口天然无关。
     */
    emptyStateGuidance: EmptyStateGuidance = EmptyStateGuidance.Hidden,
    /** 空态「配置连接」入口与问候卡警示微行的统一深跳动作：进设置页连接分区。 */
    onConfigureConnection: () -> Unit = {},
    /** 空态「打开设置」入口：进设置根页。 */
    onOpenEmptyStateSettings: () -> Unit = {},
    /** 模态弹窗/审批态打开时禁止主列表用户滚动，避免手势透传到底层列表。 */
    userScrollEnabled: Boolean = true,
    modifier: Modifier = Modifier
) {
    val body = ChatBodyGeometry.of(compactMode)
    val screenWidthDp = LocalConfiguration.current.screenWidthDp.toFloat()
    val cardMaxWidth = ChatVisualMetrics.agentCardMaxWidthDp(screenWidthDp).dp
    val listContentWidthDp = ChatVisualMetrics.listContentWidthDp(screenWidthDp)
    val userMaxWidth = ChatVisualMetrics.userBubbleWidthDp(listContentWidthDp).dp

    ConversationListScaffold(
        items = items,
        listState = listState,
        focusRequester = focusRequester,
        listAlpha = listAlpha,
        isApprovalFocus = isApprovalFocus,
        listBlurEffect = listBlurEffect,
        errorMessage = errorMessage,
        compactMode = compactMode,
        entrancePendingKeys = entrancePendingKeys,
        emptyStateGuidance = emptyStateGuidance,
        onConfigureConnection = onConfigureConnection,
        onOpenEmptyStateSettings = onOpenEmptyStateSettings,
        userScrollEnabled = userScrollEnabled,
        modifier = modifier,
    ) { index, item, hasUserPrompt ->
        when (item) {
            is RenderableConversationItem.UserPrompt -> {
                // 用户指令：允许右对齐聊天气泡样式，随手势一体滚动
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.CenterEnd
                ) {
                    UserChatBubble(
                        modifier = Modifier.widthIn(
                            max = userMaxWidth
                        )
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            if (item.block.imageCount > 0) {
                                BasicText(
                                    text = stringResource(R.string.ui_chat_attached_images, item.block.imageCount),
                                    style = Wear.TextCaption.copy(
                                        color = Wear.Accent,
                                        textAlign = TextAlign.End
                                    )
                                )
                            }
                            BasicText(
                                text = item.block.content,
                                // CJK 行距 1.43×：旧值继承 bodyMedium 的 1.18 倍，
                                // 中文行间墨距只剩 3.5dp，整段读成一堵灰墙；简洁模式再收 2sp
                                style = Wear.TextBody.copy(lineHeight = body.lineHeightSp.sp)
                            )
                        }
                    }
                }
            }

            is RenderableConversationItem.AssistantTurn -> {
                // Agent 回复：绝不用聊天气泡，Surface 实底卡片 + 1dp 描边
                // 思考胶囊、工具调用与逐字流式文本 100% 完整包含在卡片内部
                // 问候卡且密钥未配置时在卡内补一条警示微行（只出现在空态，普通消息卡不带）
                val isGreetingCard = EmptyStatePolicy.isGreetingTurn(item)
                // 192dp 圆屏空态：问候卡正文降到 13sp/17sp，否则四行中文撑到主球上（见 EmptyStateLayout）
                val greetingBodyStyle = if (isGreetingCard && EmptyStateLayout.isCompact(screenWidthDp)) {
                    Wear.TextBody.copy(
                        fontSize = EmptyStateLayout.greetingFontSizeSp(screenWidthDp).sp,
                        lineHeight = EmptyStateLayout.greetingLineHeightSp(screenWidthDp).sp
                    )
                } else {
                    Wear.TextBody
                }
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = if (hasUserPrompt) Alignment.CenterStart else Alignment.Center
                ) {
                    AgentSquareBlurBox(
                        modifier = Modifier.widthIn(max = cardMaxWidth),
                        // 连续列表：上/下一条也是助手回复时，相接那一侧收口并贴紧
                        groupedWithPrevious = items.getOrNull(index - 1) is RenderableConversationItem.AssistantTurn,
                        groupedWithNext = items.getOrNull(index + 1) is RenderableConversationItem.AssistantTurn,
                        approvalVisualState = approvalVisualState,
                        isTaskCompletedTrigger = isTaskCompleted,
                        thinkingIntensity = thinkingIntensity,
                        isRecordingVoice = isRecordingVoice,
                        shockwaveProgress = shockwaveProgress,
                        gridSpacingDp = gridSpacingDp,
                        // 192dp 空态：问候卡垂直内边距收窄，卡片底边才让得开主球顶部
                        verticalPaddingDp = if (isGreetingCard) {
                            EmptyStateLayout.greetingCardVerticalPaddingDp(
                                screenWidthDp = screenWidthDp,
                                defaultVerticalPaddingDp = ChatVisualMetrics.AgentCardVerticalPaddingDp
                            )
                        } else {
                            null
                        }
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            // 段间距随简洁模式收紧：常规 5dp，简洁 1dp
                            verticalArrangement = Arrangement.spacedBy(body.blockSpacingDp.dp)
                        ) {
                            item.blocks.forEach { block ->
                                when (block) {
                                    is ConversationBlock.Thought -> {
                                        // 思考小胶囊：标题随流式进度翻牌，展开态由 ViewModel 记住
                                        val key = CapsuleKeys.of(block)
                                        ThoughtPill(
                                            thought = block,
                                            isExpanded = CapsuleExpansion.isExpanded(expandedCapsules, key),
                                            onToggle = { onToggleCapsule(key) }
                                        )
                                    }

                                    is ConversationBlock.ToolCall -> {
                                        // 彩色工具调用小胶囊 (专属颜色、状态干了什么、弹性展开，内嵌在方框内)
                                        val key = CapsuleKeys.of(block)
                                        SpringColoredToolPill(
                                            toolCall = block,
                                            isExpanded = CapsuleExpansion.isExpanded(expandedCapsules, key),
                                            onToggle = { onToggleCapsule(key) }
                                        )
                                    }

                                    is ConversationBlock.Text -> {
                                        // 弹性逐字生成流式文本 (带弹簧微晶跃动与呼吸跳动光标)
                                        SpringStreamingText(
                                            text = block.content,
                                            isStreaming = block.isStreaming,
                                            textAlign = if (hasUserPrompt) TextAlign.Start else TextAlign.Center,
                                            bodyStyle = greetingBodyStyle,
                                            // 单次刷新吐出十几字以上就是"过快"：不做逐字动画，只直接刷新文本
                                        )
                                    }
                                }
                            }

                            // R2-1 问候卡内嵌警示微行：只在空态且 apiKey 为空时渲染整行。
                            // 放在问候卡自己的 Column 尾部，普通消息卡（判定为假）几何分毫不动。
                            if (isGreetingCard && emptyStateGuidance.connectionWarningVisible) {
                                ConnectionWarningRow(
                                    onConfigureConnection = onConfigureConnection,
                                    modifier = Modifier.padding(top = body.blockSpacingDp.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * 对话滚动流骨架：负责 [ScalingLazyColumn] 滚动隔离（[userScrollEnabled]）、边缘淡出与空态槽位。
 */
@Composable
internal fun ConversationListScaffold(
    items: List<RenderableConversationItem>,
    listState: ScalingLazyListState,
    focusRequester: FocusRequester,
    listAlpha: Float,
    isApprovalFocus: Boolean,
    listBlurEffect: BlurEffect,
    errorMessage: String?,
    compactMode: Boolean = false,
    entrancePendingKeys: Set<String> = emptySet(),
    emptyStateGuidance: EmptyStateGuidance = EmptyStateGuidance.Hidden,
    onConfigureConnection: () -> Unit = {},
    onOpenEmptyStateSettings: () -> Unit = {},
    userScrollEnabled: Boolean = true,
    modifier: Modifier = Modifier,
    renderItem: @Composable (index: Int, item: RenderableConversationItem, hasUserPrompt: Boolean) -> Unit,
) {
    val screenWidthDp = LocalConfiguration.current.screenWidthDp.toFloat()
    val horizontalPaddingDp = ChatVisualMetrics.listHorizontalPaddingDp(screenWidthDp).dp
    // 空态紧凑屏整列上提：问候卡底边必须让开主球顶部（EmptyStateLayout 已按实测几何定档）
    val density = LocalDensity.current
    val emptyStateLiftPx = with(density) { EmptyStateLayout.listLiftDp(screenWidthDp).dp.toPx() }
    val emptyStateLiftActive =
        emptyStateGuidance != EmptyStateGuidance.Hidden && emptyStateLiftPx > 0f

    ScalingLazyColumn(
        state = listState,
        userScrollEnabled = userScrollEnabled,
        // 显式钉死连续衰减惯性，不吃库默认值（默认随时可能随版本改成吸附）
        flingBehavior = ScrollableDefaults.flingBehavior(),
        // autoCentering = null：默认 AutoCenteringParams 会为 itemIndex 预留顶部空间，
        // 本项目曾写死 itemIndex = 0，于是"第 0 项能滚到圆心"变成滚动锚点 —— 每轮新消息到达后
        // 视图被拉回列表开头，新内容落在视口外。关掉后位置控制完全交给"最后一条居中"逻辑。
        autoCentering = null,
        // 关掉库内建的 rotary：表冠由下方 Modifier.rotaryScrollable 显式接管，焦点请求器留在调用方手里
        // （库内建那条走 requestFocusOnHierarchyActive，与"由调用方 requester 抢焦点"不能混用）；
        // 系统拉伸越界同样关掉，越界手感统一走 graphicsLayer。
        rotaryScrollableBehavior = null,
        overscrollEffect = null,
        // top 必须让开顶部曲面时钟：14dp 时首条卡片会直接压到时钟上（真表 192dp 屏上尤其明显）；
        // 取 TopContentInset(34dp) + Space.Md(12dp) = 46dp，既在时钟下方、又只让掉一点点高度。
        // bottom 让最后一项能滚到圆屏中心（见 Wear.Size.ListCenterReach）
        contentPadding = PaddingValues(
            top = Wear.Size.TopContentInset + Wear.Space.Md,
            bottom = Wear.Size.ListCenterReach
        ),
        modifier = modifier
            .fillMaxSize()
            // 审批沉浸：整列正文退到 35% 并轻度模糊（只糊列表图层，点阵画布保持清晰）；
            // 图层被缓存，模糊只在列表内容真正变化时重算，不是每帧全屏后处理
            .graphicsLayer {
                alpha = listAlpha
                renderEffect = if (isApprovalFocus) listBlurEffect else null
                if (emptyStateLiftActive) translationY = -emptyStateLiftPx
            }
            // 边缘淡出：DstIn 必须落在离屏图层里，否则会把下方已画的点阵一起抹掉。
            // 顶部渐隐必须盖住整个曲面时钟带（TopContentInset=34dp），
            // 否则长回复向上滚动时正文会从时钟底下穿出来、和 "22:57" 叠字（真表 192dp 屏上尤其明显）；
            // 底部只需让开一点点，给底栏留白的边缘收口。
            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
            // drawWithCache 只在**尺寸变化**时重建渐变，滚动时直接复用同一个 Brush。
            // 原来放在 drawWithContent 里，等于每次重绘都 new 一个 verticalGradient（滚动时每帧一次）。
            .drawWithCache {
                val clockBandPx = Wear.Size.TopContentInset.toPx()   // 34dp：曲面时钟占的高度
                val rampPx = 8.dp.toPx()                              // 收口用得很短，避免"半透明半可见"
                val bottomEdgePx = 14.dp.toPx()
                val heightPx = size.height
                val brush = if (heightPx > clockBandPx + bottomEdgePx) {
                    // 不是从 0 线性拉到 34dp（那样这段里只是半透明、字仍可见），
                    // 而是"先整段抹干净，最后 8dp 快速收口"，这样正文绝不会压在时钟上。
                    val solidUntilPx = (clockBandPx - rampPx).coerceAtLeast(0f)
                    Brush.verticalGradient(
                        0f to Color.Transparent,
                        (solidUntilPx / heightPx).coerceIn(0f, 1f) to Color.Transparent,
                        // 不再 100% 抹黑：留约 14% 透出，让时钟带里能隐约看到内容而不是一块死黑
                        (clockBandPx / heightPx).coerceIn(0f, 1f) to MatMaskColor,
                        ((heightPx - bottomEdgePx) / heightPx).coerceIn(0f, 1f) to MatMaskColor,
                        1f to Color.Transparent
                    )
                } else {
                    null
                }
                onDrawWithContent {
                    drawContent()
                    if (brush != null) {
                        drawRect(brush = brush, blendMode = BlendMode.DstIn)
                    }
                }
            }
            .padding(horizontal = horizontalPaddingDp)
            // 官方 M3E 表冠：刻度→位移、松手惯性(RotaryFlingHandler + RotaryVelocityTracker)、
            // 平台触感(RotaryHapticsType.ScrollTick)全部由 behavior 提供，不再自造增益与震动阈值。
            // 展开后是 rotaryHandler(...).focusRequester(fr).focusTargetWithSemantics()，
            // 焦点目标已经由它自己装好，后面不能再叠 focusable()（会多出一个收不到 rotary 的焦点节点）。
            // 模态或审批遮罩在场时（userScrollEnabled=false）一并禁用表冠滚动。
            .then(
                if (userScrollEnabled) {
                    Modifier.rotaryScrollable(
                        behavior = RotaryScrollableDefaults.behavior(listState),
                        focusRequester = focusRequester
                    )
                } else {
                    Modifier
                }
            ),
        horizontalAlignment = Alignment.Start,
        // 连续列表：项间距收到 2dp，组间呼吸由每项自己的 bottom padding 补足（见下）
        verticalArrangement = Arrangement.spacedBy(GroupSeamDp)
    ) {
        // 顶部不再保留大留白：正文允许与弧形时钟重叠，只由列表自身的边缘缩放淡出收敛
        // 依次渲染对话结构流 (用户右对齐气泡 vs Assistant 纯正方形框，工具调用完整内嵌)
        // 自适应对齐：同屏有用户消息时，回答靠左（对话感）；整屏只剩回答时，居中（独白感）
        val hasUserPrompt = items.any { it is RenderableConversationItem.UserPrompt }

        items(
            count = items.size,
            key = { index -> itemKeyOf(items[index]) }
        ) { index ->
            val item = items[index]
            val itemKey = itemKeyOf(item)
            // 组内相接 2dp；跨组补到常规 12dp。两条规则只在这里生效，别处不用知道分组细节。
            val continuesGroup = item is RenderableConversationItem.AssistantTurn &&
                items.getOrNull(index + 1) is RenderableConversationItem.AssistantTurn
            AnimatedMessageCard(
                key = itemKey,
                enterAnimated = itemKey in entrancePendingKeys,
                modifier = Modifier.padding(bottom = if (continuesGroup) 0.dp else GroupGapDp)
            ) {
                renderItem(index, item, hasUserPrompt)
            }
        }

        // 错误提示 (随列表一体滚动)
        if (!errorMessage.isNullOrBlank()) {
            // 只说人话：原始 provider JSON 不进气泡（映射规则见 ErrorMessage）
            item { WearBanner(text = ErrorMessage.display(errorMessage), tone = Tone.DANGER) }
        }
    }
}
