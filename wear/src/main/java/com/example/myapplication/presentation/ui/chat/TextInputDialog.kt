package com.example.myapplication.presentation.ui.chat

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.foundation.clickable
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.wear.compose.material3.Button
import androidx.wear.compose.material3.FilledTonalButton
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.OutlinedButton
import androidx.wear.compose.material3.Text
import com.example.myapplication.R
import com.example.myapplication.presentation.TextInputState
import com.example.myapplication.presentation.ui.M3eMotionRole
import com.example.myapplication.presentation.ui.M3eMotionRouting
import com.example.myapplication.presentation.ui.MinimalistKeyboardIcon
import com.example.myapplication.presentation.ui.settings.LocalAnimationsEnabled
import com.example.myapplication.presentation.ui.theme.Wear
import com.example.myapplication.presentation.ui.theme.WearMaterialTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/** 形变状态机：宿主在 ChatScreen 无条件组合，由 visible 门控进出。 */
private enum class MorphPhase { Hidden, Opening, Open, Closing }

/**
 * 自定义文本输入弹窗（M3E 卡片语言 + 左翼 container transform，避让输入法）。
 *
 * 调用方**无条件组合**并传 [visible]（内部门控 Hidden/Opening/Open/Closing）：
 * 进入时内容从 [WingContainerTransformMath.wingStartRectDp] 弹开成卡片，
 * 退出时按同一条时间线收回。退出动画期间输入框继续显示快照文本 ——
 * Submit 会立刻清空 draft.text，不能让快照跟着变白。
 *
 * 卡片 rect 取自 [WingDialogCardMetrics] 的官方比例（屏宽 5.2% / 屏高 10% 边距）：
 * 官方 1.7.1 的 Dialog 是全屏独立窗口、装不下自绘形变宿主，尺寸语义退而取官方默认
 * 比例 —— 旧的内容自包裹尺寸（≈208×124dp @240 屏）在这里是抱怨点，必须保持官方比例的
 * 215×192dp。输入法弹出时 size() 被父约束收压，内容随 [androidx.compose.foundation.layout.Column]
 * 的 weight 自动收缩，按钮永远在卡内。
 *
 * 常规内容只有三样东西：输入框、取消、发送。
 */
@Composable
internal fun TextInputDialog(
    visible: Boolean,
    draft: TextInputState,
    onChange: (String) -> Unit,
    onCancel: () -> Unit,
    onSubmit: () -> Unit,
    visionEnabled: Boolean = false,
    onPickImage: () -> Unit = {},
    onRemoveImage: (Int) -> Unit = {},
    modifier: Modifier = Modifier,
    /** 形变相位回调：(steadyOpen, morphActive) 供 ChatScreen 衔接底栏与左翼显隐，避免开合闪跳。 */
    onMorphPhaseChanged: (Boolean, Boolean) -> Unit = { _, _ -> },
    /**
     * 语音入口：唯一保留的显式起麦方式之一（另一处是底栏主键按住说话）。
     *
     * 传 null 表示调用方没有接入语音链路，按钮整块不出现；
     * 亮屏 / 锁屏 / 摇腕 / 常驻监听等自动唤起路径已因续航问题整体删除，这里不存在任何自动触发。
     */
    onVoiceInput: (() -> Unit)? = null
) {
    val animationsEnabled = LocalAnimationsEnabled.current
    var phase by remember { mutableStateOf(MorphPhase.Hidden) }
    // 退出动画期的文本快照：Submit 路径会清空状态，收起途中不能再让输入框闪成空白
    var closingTextSnapshot by remember { mutableStateOf("") }

    // 双通道进度：位移吃 ElasticDisplacement（expressive 空间档，允许过冲），
    // 尺寸吃 DimensionalScale（scaleSafe 1.0/500，必不过冲 —— WearTokens.kt:104 硬约束）
    val positionProgress = remember { Animatable(0f) }
    val sizeProgress = remember { Animatable(0f) }

    LaunchedEffect(visible, animationsEnabled) {
        when {
            visible -> {
                if (phase != MorphPhase.Open) {
                    closingTextSnapshot = ""
                    phase = MorphPhase.Opening
                    onMorphPhaseChanged(false, true)
                    runMorphTo(positionProgress, sizeProgress, 1f, animationsEnabled)
                    phase = MorphPhase.Open
                    onMorphPhaseChanged(true, false)
                }
            }

            phase != MorphPhase.Hidden -> {
                if (phase != MorphPhase.Closing) closingTextSnapshot = draft.text
                phase = MorphPhase.Closing
                onMorphPhaseChanged(false, true)
                runMorphTo(positionProgress, sizeProgress, 0f, animationsEnabled)
                phase = MorphPhase.Hidden
                onMorphPhaseChanged(false, false)
            }
        }
    }

    if (phase == MorphPhase.Hidden && !visible) {
        // 宿主仍无条件组合，但完全隐藏时零像素出场
        return
    }

    val isClosing = phase == MorphPhase.Closing || (!visible && phase != MorphPhase.Hidden)
    // 返回键只关弹窗，绝不退 Activity；收起途中仍拦住返回：防双触发，也不把 Back 透传出去
    BackHandler(enabled = visible || isClosing) {
        if (!isClosing) {
            closingTextSnapshot = draft.text
            onCancel()
        }
    }

    val density = LocalDensity.current
    val windowPx = LocalWindowInfo.current.containerSize
    val screenWidthDp = (windowPx.width / density.density).dp
    val screenHeightDp = (windowPx.height / density.density).dp
    val wingStartRect = WingContainerTransformMath.wingStartRectDp(screenWidthDp, screenHeightDp)
    // 预计算最终卡片 rect：首帧无需等 onGloballyPositioned 就能定位，消除首帧中心卡片闪跳；
    // 若弹出 IME 压缩父约束，再由 onGloballyPositioned 实测覆盖。
    val defaultEndRect = WingDialogCardMetrics.cardRectDp(screenWidthDp, screenHeightDp)
    val measuredEndRect = remember { mutableStateOf<Rect?>(null) }
    val currentMorph: () -> WingMorphTransform = {
        val endRect = measuredEndRect.value ?: defaultEndRect
        WingContainerTransformMath.morphTransformOf(
            start = wingStartRect,
            end = endRect,
            positionProgress = positionProgress.value,
            sizeProgress = sizeProgress.value
        )
    }
    val shownText = if (isClosing) closingTextSnapshot else draft.text

    fun closeWithSnapshot(action: () -> Unit) {
        closingTextSnapshot = draft.text
        action()
    }

    // M3E 卡片语言：官方 colorScheme（含运行时强调色）与 shape 档只在这个主题里成立
    WearMaterialTheme {
        val cardColor = MaterialTheme.colorScheme.surfaceContainer
        Box(
            modifier = modifier
                .fillMaxSize()
                // 遮罩与边框/位移/圆角全部推迟到绘制/图层阶段读取 Animatable，杜绝形变期逐帧重组输入法树
                .drawBehind {
                    drawRect(Wear.Palette.Bg.copy(alpha = currentMorph().scrimAlpha))
                }
                // 外层承接口感遮罩，内容整体抬到输入法上沿之上；
                // 卡片自身的官方边距已烘焙进下面的固定尺寸，这里不再叠一层 padding
                .imePadding(),
            contentAlignment = Alignment.Center
        ) {
            // 定位容器：按官方比例取固定卡片 rect（输入法收压时由父约束自动收紧），实测卡片最终 rect
            Box(
                modifier = Modifier
                    .size(
                        WingDialogCardMetrics.cardWidthDp(screenWidthDp),
                        WingDialogCardMetrics.cardHeightDp(screenHeightDp)
                    )
                    .onGloballyPositioned { coords ->
                        val bounds = coords.boundsInRoot()
                        measuredEndRect.value = Rect(
                            bounds.left / density.density,
                            bounds.top / density.density,
                            bounds.right / density.density,
                            bounds.bottom / density.density
                        )
                    }
            ) {
                // 形变层：内容位于最终 rect，形变期逐帧只做 graphicsLayer（不触发 re-layout 与重组）
                Box(
                    modifier = Modifier.graphicsLayer {
                        val morph = currentMorph()
                        val cornerRadius = WingContainerTransformMath.arcRadiusDp(sizeProgress.value)
                        shape = RoundedCornerShape(cornerRadius)
                        clip = true
                        scaleX = morph.scaleX
                        scaleY = morph.scaleY
                        transformOrigin = TransformOrigin.Center
                        translationX = morph.translationX * density.density
                        translationY = morph.translationY * density.density
                    }
                ) {
                    // 卡面：随尺寸进度淡出过渡到左翼 AltSurface 圆面，消除退出终点跳变
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .drawBehind {
                                val morph = currentMorph()
                                val surfaceAlpha = (sizeProgress.value / 0.18f).coerceIn(0f, 1f)
                                drawRect(cardColor.copy(alpha = surfaceAlpha))
                                val cornerPx = WingContainerTransformMath.arcRadiusDp(sizeProgress.value).toPx()
                                drawRoundRect(
                                    color = Wear.Palette.Border.copy(alpha = morph.borderAlpha),
                                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(cornerPx, cornerPx),
                                    style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.dp.toPx())
                                )
                            }
                    ) {
                        // 翼残影层：形变起点就是左翼圆（SurfaceAlt 底 + 反缩放键盘字形），
                        // 键盘图标用 iconCounterScale 抵消容器缩小，退场时保持 15×11dp 顺滑归位
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .graphicsLayer { alpha = currentMorph().wingGlyphAlpha }
                                .clip(CircleShape)
                                .background(Wear.Palette.SurfaceAlt)
                                .border(1.dp, Wear.Palette.Border, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier.graphicsLayer {
                                    val morph = currentMorph()
                                    scaleX = WingContainerTransformMath.iconCounterScale(morph.scaleX)
                                    scaleY = WingContainerTransformMath.iconCounterScale(morph.scaleY)
                                }
                            ) {
                                MinimalistKeyboardIcon(tint = Wear.Palette.TextSecondary)
                            }
                        }

                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(Wear.Space.Md)
                                .graphicsLayer { alpha = currentMorph().contentAlpha },
                            horizontalAlignment = Alignment.CenterHorizontally,
                            // 官方 AlertDialogDefaults.VerticalArrangement = spacedBy(4.dp)：内容组间距收紧
                            verticalArrangement = Arrangement.spacedBy(Wear.Space.Xs)
                        ) {
                            // 输入框吃掉按钮之外的剩余高度（上限 120dp，超出内部滚动），
                            // 卡片被输入法收压时随 weight 收缩；行高下限 48dp 是硬约束
                            BasicTextField(
                                value = shownText,
                                onValueChange = onChange,
                                textStyle = Wear.TextBody,
                                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                                keyboardActions = KeyboardActions(
                                    onSend = { closeWithSnapshot(onSubmit) }
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(
                                        min = WingDialogCardMetrics.MinInputRowHeightDp,
                                        max = 120.dp
                                    )
                                    .clip(RoundedCornerShape(Wear.Radius.Control))
                                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                    .padding(Wear.Space.Md)
                            )

                            if (visionEnabled && draft.attachedImages.isNotEmpty()) {
                                Text(
                                    text = stringResource(R.string.ui_input_remove_image, draft.attachedImages.size),
                                    style = Wear.TextCaption.copy(color = MaterialTheme.colorScheme.primary),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(36.dp)
                                        .semantics { role = Role.Button }
                                        .clickable { onRemoveImage(draft.attachedImages.lastIndex) }
                                        .padding(horizontal = Wear.Space.Xs, vertical = Wear.Space.Xs)
                                )
                            }

                            if (onVoiceInput != null || visionEnabled) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(Wear.Space.Xs),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (onVoiceInput != null) {
                                        // 只有用户手指落到这颗按钮上才起麦：弹窗打开本身不触发录音
                                        OutlinedButton(
                                            onClick = onVoiceInput,
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(Wear.Size.Touch)
                                        ) {
                                            Text(
                                                text = stringResource(R.string.wearchat_dialog_mic),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                    if (visionEnabled) {
                                        FilledTonalButton(
                                            onClick = onPickImage,
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(Wear.Size.Touch)
                                        ) {
                                            Text(
                                                text = stringResource(R.string.ui_input_add_image),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(Wear.Space.Xs),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedButton(
                                    onClick = { closeWithSnapshot(onCancel) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(Wear.Size.Touch)
                                ) {
                                    Text(
                                        text = stringResource(R.string.wearchat_dialog_cancel),
                                        maxLines = 1
                                    )
                                }
                                Button(
                                    onClick = { closeWithSnapshot(onSubmit) },
                                    enabled = draft.text.isNotBlank() || draft.attachedImages.isNotEmpty(),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(Wear.Size.Touch)
                                ) {
                                    Text(
                                        text = stringResource(R.string.wearchat_dialog_send),
                                        maxLines = 1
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

/**
 * 双通道形变的一次到位：位移（ElasticDisplacement，允许过冲）与尺寸（DimensionalScale，
 * 必不过冲）并行起弹簧，两条都落定才算形变结束；动画总开关关闭时 snap 直接到位、无弹簧传播。
 */
private suspend fun CoroutineScope.runMorphTo(
    positionProgress: Animatable<Float, AnimationVector1D>,
    sizeProgress: Animatable<Float, AnimationVector1D>,
    target: Float,
    animationsEnabled: Boolean
) {
    if (!animationsEnabled) {
        positionProgress.snapTo(target)
        sizeProgress.snapTo(target)
        return
    }
    val positionJob = launch {
        positionProgress.animateTo(
            targetValue = target,
            animationSpec = M3eMotionRouting.springFor(M3eMotionRole.ElasticDisplacement)
        )
    }
    sizeProgress.animateTo(
        targetValue = target,
        animationSpec = M3eMotionRouting.springFor(M3eMotionRole.DimensionalScale)
    )
    positionJob.join()
}
