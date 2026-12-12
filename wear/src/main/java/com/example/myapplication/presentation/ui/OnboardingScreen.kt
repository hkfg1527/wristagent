package com.example.myapplication.presentation.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.wear.compose.material3.MaterialTheme
import com.example.myapplication.agent.AgentPreferences
import com.example.myapplication.presentation.ui.metrics.ScreenMetrics
import com.example.myapplication.presentation.ui.metrics.rememberScreenMetrics
import com.example.myapplication.presentation.ui.settings.LocalAnimationsEnabled
import com.example.myapplication.presentation.ui.settings.motionSpec
import com.example.myapplication.presentation.ui.theme.Wear
import com.example.myapplication.presentation.ui.theme.WearMaterialTheme
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlinx.coroutines.delay

/** 引导页的一页文案：标题与说明都必须单行放得下对应屏幕尺寸的正文列。 */
internal data class OnboardingPage(
    val title: String,
    val description: String
)

/**
 * 引导页的纯逻辑：第几页、按钮文案、页码点状态。
 *
 * 五页各对应一条**真实存在**的手势：
 * 1. 长按主键 340ms 起录、松手发送 —— BottomInteractiveBlock 的长按计时器
 * 2. 轻触主键：恒为语音起录（文字输入由左翼一步打开）
 * 3. 主键上滑超过 38dp 进设置
 * 4. 主键横滑超过 22dp 弹开左右两翼（左翼打开输入框，右翼打开会话抽屉）
 * 5. 审批滑轨与表冠：单击拒绝，左滑到 85% 才放行
 */
internal object OnboardingPager {
    /** 页数：与页码点个数恒等，不允许各自漂移。 */
    const val PageCount = 5

    /** 五页文案：标题 ≤8 字、说明 ≤20 字，且说明单行适配 192dp 与 233dp/240dp 正文列。 */
    val Pages: List<OnboardingPage> = listOf(
        OnboardingPage(
            title = "按住说话",
            description = "长按0.34秒，松手发送"
        ),
        OnboardingPage(
            title = "轻触主键",
            description = "单击恒为语音起录"
        ),
        OnboardingPage(
            title = "上滑设置",
            description = "上滑越过 28dp 进设置"
        ),
        OnboardingPage(
            title = "横滑两翼",
            description = "左翼打字，右翼开会话"
        ),
        OnboardingPage(
            title = "滑动放行",
            description = "左滑放行，点按拒绝"
        )
    )

    /** 跳过键文案。 */
    const val SkipLabel: String = "跳过"

    /** 翻页：末页不再前进。 */
    fun next(current: Int): Int = (current + 1).coerceIn(0, PageCount - 1)

    /** 是否已经是最后一页。 */
    fun isLast(index: Int): Boolean = index >= PageCount - 1

    /** 跳过入口是否出现：最后一页的按钮已经是"开始"，不再并排两个出口。 */
    fun canSkip(index: Int): Boolean = index in 0 until PageCount && !isLast(index)

    /** 页脚按钮文案：末页是"开始"，其余是"继续"。 */
    fun actionLabel(index: Int): String = if (isLast(index)) "开始" else "继续"

    /** 页码点是否点亮：只有当前页那一个点亮。 */
    fun isDotActive(dot: Int, page: Int): Boolean = dot == page
}

/** 按屏幕直径计算后的引导页几何规格表。 */
internal data class OnboardingLayoutSpec(
    val circleDiameterDp: Float,
    val contentWidthDp: Float,
    val titleWidthDp: Float,
    val illustrationDp: Float,
    val frameRadiusDp: Float,
    val titleLineDp: Float,
    val descriptionLineDp: Float,
    val descriptionFontSp: Float,
    val textGroupGapDp: Float,
    val footerGapDp: Float,
    val footerHeightDp: Float,
    val skipWidthDp: Float,
    val actionWidthDp: Float,
    val dotsWidthDp: Float,
    val dotsRowHeightDp: Float,
    val footerMiddleGapDp: Float,
    val footerWidthDp: Float,
    val bodyHeightDp: Float,
    val contentHeightDp: Float,
    val contentTopDp: Float,
    val contentCenterOffsetDp: Float,
    val illustrationTopDp: Float,
    val titleTopDp: Float,
    val descriptionTopDp: Float,
    val dotsTopDp: Float,
    val footerTopDp: Float
)

internal data class OnboardingLayoutRow(
    val name: String,
    val widthDp: Float,
    val heightDp: Float,
    val topDp: Float
)

/**
 * 引导页响应式双屏几何：所有尺寸按屏幕最小直径计算，192dp(384px) 与 233dp/240dp(480px) 均零裁切。
 */
internal object OnboardingGeometry {
    /** 紧凑手表直径（dp）：384px @2x（真源：[ScreenMetrics.CompactDiameterDp]）。 */
    const val CompactCircleDiameterDp = ScreenMetrics.CompactDiameterDp

    /** 默认参考直径（dp）：466px @2x，保持已有大屏比例基准（真源：[ScreenMetrics.ReferenceDiameterDp]）。 */
    const val CircleDiameterDp = ScreenMetrics.ReferenceDiameterDp

    /** 模拟器参考直径（dp）：480px @2x（真源：[ScreenMetrics.WideDiameterDp]）。 */
    const val EmulatedCircleDiameterDp = ScreenMetrics.WideDiameterDp

    const val EntryShiftDp = 4f
    val GapDp: Float = Wear.Space.Xs.value
    val DotSizeDp: Float = Wear.Space.Xs.value
    val DotsWidthDp: Float =
        DotSizeDp * OnboardingPager.PageCount + GapDp * (OnboardingPager.PageCount - 1).coerceAtLeast(0)
    val DotsRowHeightDp: Float = DotSizeDp

    private val defaultSpec: OnboardingLayoutSpec = layoutFor(CircleDiameterDp)

    val ContentWidthDp: Float = defaultSpec.contentWidthDp
    val IllustrationDp: Float = defaultSpec.illustrationDp
    val TitleLineDp: Float = defaultSpec.titleLineDp
    val DescriptionLineDp: Float = defaultSpec.descriptionLineDp
    val TextGroupGapDp: Float = defaultSpec.textGroupGapDp
    val FooterGapDp: Float = defaultSpec.footerGapDp
    val FrameRadiusDp: Float = defaultSpec.frameRadiusDp
    val FooterHeightDp: Float = defaultSpec.footerHeightDp
    val SkipWidthDp: Float = defaultSpec.skipWidthDp
    val ActionWidthDp: Float = defaultSpec.actionWidthDp
    val FooterMiddleGapDp: Float = defaultSpec.footerMiddleGapDp
    val FooterWidthDp: Float = defaultSpec.footerWidthDp
    val BodyHeightDp: Float = defaultSpec.bodyHeightDp
    val ContentHeightDp: Float = defaultSpec.contentHeightDp
    val ContentTopDp: Float = defaultSpec.contentTopDp
    val ContentCenterOffsetDp: Float = defaultSpec.contentCenterOffsetDp
    val IllustrationTopDp: Float = defaultSpec.illustrationTopDp
    val TitleTopDp: Float = defaultSpec.titleTopDp
    val DescriptionTopDp: Float = defaultSpec.descriptionTopDp
    val DotsTopDp: Float = defaultSpec.dotsTopDp
    val FooterTopDp: Float = defaultSpec.footerTopDp

    /**
     * 按当前圆屏直径生成整套不越界布局参数：
     * - diameter <= 192dp：紧缩示意(56dp)、页脚间距(12dp)与行高，使角点半径 <= 92.91dp (< 96dp)；
     * - diameter >= 233dp：完整保留 96dp 示意与 176dp 正文列，角点半径 <= 114.40dp (< 116.5dp)；
     * - 中间尺寸线性插值，凸圆弦约束自然全部满足。
     */
    fun layoutFor(circleDiameterDp: Float): OnboardingLayoutSpec {
        // 直径夹取与 0..1 插值位置都由唯一真源给出（ScreenMetrics.onboardingProgress）
        val metrics = ScreenMetrics.of(circleDiameterDp, circleDiameterDp)
        val safeDiameter = metrics.circleDiameterDp
        val t = metrics.onboardingProgress

        val illustrationDp = lerp(56f, 96f, t)
        val frameRadiusDp = lerp(24f, 40f, t)
        val titleWidthDp = lerp(152f, 176f, t)
        val contentWidthDp = lerp(160f, 176f, t)
        val titleLineDp = lerp(22f, 24f, t)
        val descriptionLineDp = lerp(18f, 20f, t)
        val descriptionFontSp = lerp(14f, 15f, t)
        val textGroupGapDp = lerp(2f, Wear.Space.Xs.value, t)
        val footerGapDp = lerp(4f, Wear.Space.Sm.value, t)
        val skipWidthDp = Wear.Size.Touch.value
        val actionWidthDp = 48f
        val footerHeightDp = Wear.Size.Touch.value
        val fullMiddleGap = GapDp + DotsWidthDp + GapDp
        val footerMiddleGapDp = lerp(12f, fullMiddleGap, t)
        val footerWidthDp = skipWidthDp + footerMiddleGapDp + actionWidthDp
        val bodyHeightDp = illustrationDp + titleLineDp + descriptionLineDp
        val contentHeightDp =
            bodyHeightDp + textGroupGapDp + DotsRowHeightDp + footerGapDp + footerHeightDp
        val contentTopDp = lerp(-75f, -106f, t)
        val contentCenterOffsetDp = contentTopDp + contentHeightDp / 2f
        val illustrationTopDp = contentTopDp
        val titleTopDp = illustrationTopDp + illustrationDp
        val descriptionTopDp = titleTopDp + titleLineDp
        val dotsTopDp = descriptionTopDp + descriptionLineDp + textGroupGapDp
        val footerTopDp = dotsTopDp + DotsRowHeightDp + footerGapDp

        return OnboardingLayoutSpec(
            circleDiameterDp = safeDiameter,
            contentWidthDp = contentWidthDp,
            titleWidthDp = titleWidthDp,
            illustrationDp = illustrationDp,
            frameRadiusDp = frameRadiusDp,
            titleLineDp = titleLineDp,
            descriptionLineDp = descriptionLineDp,
            descriptionFontSp = descriptionFontSp,
            textGroupGapDp = textGroupGapDp,
            footerGapDp = footerGapDp,
            footerHeightDp = footerHeightDp,
            skipWidthDp = skipWidthDp,
            actionWidthDp = actionWidthDp,
            dotsWidthDp = DotsWidthDp,
            dotsRowHeightDp = DotsRowHeightDp,
            footerMiddleGapDp = footerMiddleGapDp,
            footerWidthDp = footerWidthDp,
            bodyHeightDp = bodyHeightDp,
            contentHeightDp = contentHeightDp,
            contentTopDp = contentTopDp,
            contentCenterOffsetDp = contentCenterOffsetDp,
            illustrationTopDp = illustrationTopDp,
            titleTopDp = titleTopDp,
            descriptionTopDp = descriptionTopDp,
            dotsTopDp = dotsTopDp,
            footerTopDp = footerTopDp
        )
    }

    /** 提取某套布局规格下的全部 5 行边界，用于单测零裁切校验。 */
    fun rowsFor(spec: OnboardingLayoutSpec): List<OnboardingLayoutRow> = listOf(
        OnboardingLayoutRow("示意图", spec.illustrationDp, spec.illustrationDp, spec.illustrationTopDp),
        OnboardingLayoutRow("标题", spec.titleWidthDp, spec.titleLineDp, spec.titleTopDp),
        OnboardingLayoutRow("说明", spec.contentWidthDp, spec.descriptionLineDp, spec.descriptionTopDp),
        OnboardingLayoutRow("页码点", spec.dotsWidthDp, spec.dotsRowHeightDp, spec.dotsTopDp),
        OnboardingLayoutRow("页脚", spec.footerWidthDp, spec.footerHeightDp, spec.footerTopDp)
    )

    /** 矩形最远角点到圆心的距离。 */
    fun farthestCornerRadiusDp(widthDp: Float, heightDp: Float, topDp: Float): Float {
        val halfWidth = widthDp / 2f
        val farY = maxOf(abs(topDp), abs(topDp + heightDp))
        return sqrt(halfWidth * halfWidth + farY * farY)
    }

    /** 整块是否落在圆内。 */
    fun fitsInCircle(
        widthDp: Float,
        heightDp: Float,
        topDp: Float,
        circleDiameterDp: Float = CircleDiameterDp
    ): Boolean = farthestCornerRadiusDp(widthDp, heightDp, topDp) <= circleDiameterDp / 2f

    private fun lerp(start: Float, stop: Float, fraction: Float): Float =
        start + (stop - start) * fraction
}

/**
 * 引导页：开场点阵汇聚 -> 底座/表针/进度弧形变 -> 真实本机初始化（配置延后至设置）-> 五页手势教学。
 */
@Composable
fun OnboardingScreen(
    modifier: Modifier = Modifier,
    preferences: AgentPreferences,
    onFinish: () -> Unit
) {
    // 圆屏直径只从唯一真源来：短边、且不低于最窄真实圆屏（192dp）
    val screenDiameterDp = rememberScreenMetrics().circleDiameterDp
    val layout = remember(screenDiameterDp) { OnboardingGeometry.layoutFor(screenDiameterDp) }

    val animationsEnabled = LocalAnimationsEnabled.current
    var phase by remember(animationsEnabled) {
        mutableStateOf(OnboardingTimeline.initialPhase(animationsEnabled))
    }
    var page by remember { mutableIntStateOf(0) }
    val introProgress = remember { Animatable(0f) }
    val initProgress = remember { Animatable(0f) }
    var initStatusLabel by remember { mutableStateOf("正在设置") }

    // 两条出口共用同一个收尾：先写完成标记再交给上层，保证"跳过"与"开始"都不会再回到引导页
    val finishOnboarding: () -> Unit = {
        preferences.hasCompletedOnboarding = true
        onFinish()
    }

    LaunchedEffect(animationsEnabled) {
        val initSteps = OnboardingTimeline.runRealInitialization(preferences)
        if (!animationsEnabled) {
            phase = OnboardingPhase.TUTORIAL
            return@LaunchedEffect
        }
        phase = OnboardingPhase.DOTS_CONVERGE
        introProgress.snapTo(0f)
        introProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = OnboardingTimeline.CONVERGE_MS.toInt())
        )
        phase = OnboardingPhase.DIAL_MORPH
        introProgress.snapTo(0f)
        introProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = OnboardingTimeline.DIAL_MORPH_MS.toInt())
        )
        phase = OnboardingPhase.REAL_INIT
        val stepCount = initSteps.size.coerceAtLeast(1)
        initSteps.forEachIndexed { index, step ->
            initStatusLabel = step.label
            initProgress.animateTo(
                targetValue = (index + 1).toFloat() / stepCount.toFloat(),
                animationSpec = tween(durationMillis = OnboardingTimeline.INIT_STEP_PACE_MS.toInt())
            )
            delay(40L)
        }
        phase = OnboardingPhase.TUTORIAL
    }

    WearMaterialTheme {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(Wear.Palette.Bg)
        ) {
            // 突出点阵的新手引导主角场：随页次产生波纹/气流/左右展开脉冲
            OnboardingMatrixBackdrop(
                activePage = if (phase == OnboardingPhase.TUTORIAL) page else -1,
                gridSpacingDp = preferences.matrixSpacingDp,
                animationsEnabled = animationsEnabled,
                modifier = Modifier.fillMaxSize(),
            )

            AnimatedContent(
                targetState = phase == OnboardingPhase.TUTORIAL,
                transitionSpec = {
                    (
                        fadeIn(motionSpec(animationsEnabled, Wear.Motion.page())) +
                            slideInVertically(
                                animationSpec = motionSpec(animationsEnabled, Wear.Motion.page()),
                                initialOffsetY = { fullHeight ->
                                    (fullHeight * OnboardingGeometry.EntryShiftDp /
                                        layout.bodyHeightDp).toInt()
                                }
                            )
                        ) togetherWith fadeOut(motionSpec(animationsEnabled, Wear.Motion.page()))
                },
                label = "onboardingStage"
            ) { inTutorial ->
                Box(modifier = Modifier.fillMaxSize()) {
                    Column(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .offset(y = layout.contentCenterOffsetDp.dp)
                            .width(layout.contentWidthDp.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        if (!inTutorial) {
                            IntroTheaterBody(
                                phase = phase,
                                introProgress = introProgress.value,
                                initProgress = initProgress.value,
                                statusLabel = initStatusLabel,
                                layout = layout
                            )
                            Spacer(Modifier.height(layout.textGroupGapDp.dp))
                            Spacer(Modifier.height(layout.dotsRowHeightDp.dp))
                            Spacer(Modifier.height(layout.footerGapDp.dp))
                            IntroSkipFooter(layout = layout, onSkip = finishOnboarding)
                        } else {
                            // 4dp 轻推只作用于正文；页码与页脚保持空间锚点，切换途中按钮始终可点
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(layout.bodyHeightDp.dp),
                                contentAlignment = Alignment.TopCenter
                            ) {
                                AnimatedContent(
                                    targetState = page,
                                    transitionSpec = {
                                        (
                                            fadeIn(motionSpec(animationsEnabled, Wear.Motion.page())) +
                                                slideInVertically(
                                                    animationSpec = motionSpec(animationsEnabled, Wear.Motion.page()),
                                                    initialOffsetY = { fullHeight ->
                                                        (fullHeight * OnboardingGeometry.EntryShiftDp /
                                                            layout.bodyHeightDp).toInt()
                                                    }
                                                )
                                            ) togetherWith fadeOut(motionSpec(animationsEnabled, Wear.Motion.page()))
                                    },
                                    label = "onboardingPage"
                                ) { current ->
                                    PageBody(page = current, layout = layout)
                                }
                            }

                            Spacer(Modifier.height(layout.textGroupGapDp.dp))
                            PageDots(page = page, layout = layout)
                            Spacer(Modifier.height(layout.footerGapDp.dp))

                            OnboardingFooter(
                                page = page,
                                layout = layout,
                                onSkip = finishOnboarding,
                                onAction = {
                                    if (OnboardingPager.isLast(page)) {
                                        finishOnboarding()
                                    } else {
                                        page = OnboardingPager.next(page)
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

/** 开场三幕剧场：高亮点阵汇聚 → M3E 莫奈几何色块拼合 → 真实初始化进度。 */
@Composable
private fun IntroTheaterBody(
    phase: OnboardingPhase,
    introProgress: Float,
    initProgress: Float,
    statusLabel: String,
    layout: OnboardingLayoutSpec
) {
    val primary = MaterialTheme.colorScheme.primary
    val primaryContainer = MaterialTheme.colorScheme.primaryContainer
    val secondaryContainer = MaterialTheme.colorScheme.secondaryContainer
    val tertiaryContainer = MaterialTheme.colorScheme.tertiaryContainer
    val surfaceHigh = MaterialTheme.colorScheme.surfaceContainerHigh
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(layout.bodyHeightDp.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Canvas(
            modifier = Modifier
                .size(layout.illustrationDp.dp)
                .semantics { contentDescription = "Wrist Agent 启动引导" }
        ) {
            val unit = size.minDimension / layout.illustrationDp
            fun px(value: Float): Float = value * unit
            val cx = size.width / 2f
            val cy = size.height / 2f
            val ringRadius = layout.frameRadiusDp * unit

            when (phase) {
                OnboardingPhase.DOTS_CONVERGE -> {
                    val t = OnboardingTimeline.convergeFactor(introProgress)
                    val spread = ringRadius * (0.95f - 0.56f * t)
                    val blockColors = listOf(primary, primaryContainer, secondaryContainer, tertiaryContainer)
                    val blockCorners = px(6f + 8f * t)
                    val blockSize = px(12f + 10f * t)
                    val angles = listOf(-135f, -45f, 45f, 135f)
                    for (i in 0 until 4) {
                        val rad = ((angles[i] + 45f * t) * PI / 180.0).toFloat()
                        val bx = cx + cos(rad) * spread
                        val by = cy + sin(rad) * spread
                        drawRoundRect(
                            color = blockColors[i].copy(alpha = 0.45f + 0.55f * t),
                            topLeft = Offset(bx - blockSize / 2f, by - blockSize / 2f),
                            size = Size(blockSize, blockSize),
                            cornerRadius = CornerRadius(blockCorners, blockCorners),
                        )
                    }
                }

                OnboardingPhase.DIAL_MORPH -> {
                    val state = OnboardingTimeline.dialMorphState(introProgress)
                    val p = state.handFraction
                    val baseSize = px(58f + 10f * p)
                    drawRoundRect(
                        color = surfaceHigh.copy(alpha = 0.72f + 0.22f * state.arcAlpha),
                        topLeft = Offset(cx - baseSize / 2f, cy - baseSize / 2f),
                        size = Size(baseSize, baseSize),
                        cornerRadius = CornerRadius(px(18f + 10f * p), px(18f + 10f * p)),
                    )
                    val tileW = px(30f)
                    val tileH = px(20f)
                    val slide = px(12f * (1f - p))
                    drawRoundRect(
                        color = primaryContainer.copy(alpha = 0.92f),
                        topLeft = Offset(cx - tileW / 2f - slide, cy - tileH - px(2f)),
                        size = Size(tileW, tileH),
                        cornerRadius = CornerRadius(px(10f), px(10f)),
                    )
                    drawRoundRect(
                        color = tertiaryContainer.copy(alpha = 0.92f),
                        topLeft = Offset(cx - tileW / 2f + slide, cy + px(2f)),
                        size = Size(tileW, tileH),
                        cornerRadius = CornerRadius(px(10f), px(10f)),
                    )
                    drawCircle(color = primary, radius = px(7f * (0.4f + 0.6f * p)), center = Offset(cx, cy))
                }

                OnboardingPhase.REAL_INIT, OnboardingPhase.TUTORIAL -> {
                    val p = initProgress.coerceIn(0f, 1f)
                    val outerW = px(72f)
                    val outerH = px(44f)
                    drawRoundRect(
                        color = surfaceHigh,
                        topLeft = Offset(cx - outerW / 2f, cy - outerH / 2f),
                        size = Size(outerW, outerH),
                        cornerRadius = CornerRadius(px(22f), px(22f)),
                    )
                    val fillW = (outerW - px(8f)) * p
                    if (fillW > 0f) {
                        drawRoundRect(
                            color = primaryContainer,
                            topLeft = Offset(cx - outerW / 2f + px(4f), cy - outerH / 2f + px(4f)),
                            size = Size(fillW, outerH - px(8f)),
                            cornerRadius = CornerRadius(px(18f), px(18f)),
                        )
                    }
                    drawCircle(
                        color = primary,
                        radius = px(8f),
                        center = Offset(cx - outerW / 2f + px(14f) + (outerW - px(28f)) * p, cy),
                    )
                }
            }
        }

        val title = if (phase == OnboardingPhase.REAL_INIT) "正在设置" else "Wrist Agent"
        val subtitle = if (phase == OnboardingPhase.REAL_INIT) statusLabel else "准备唤醒腕上助手"
        BasicText(
            text = title,
            modifier = Modifier
                .width(layout.titleWidthDp.dp)
                .height(layout.titleLineDp.dp),
            style = Wear.TextTitle.copy(textAlign = TextAlign.Center),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        BasicText(
            text = subtitle,
            modifier = Modifier
                .width(layout.contentWidthDp.dp)
                .height(layout.descriptionLineDp.dp),
            style = Wear.TextBody.copy(
                fontSize = layout.descriptionFontSp.sp,
                color = Wear.Palette.TextSecondary,
                textAlign = TextAlign.Center
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun OnboardingMatrixBackdrop(
    activePage: Int,
    gridSpacingDp: Float,
    animationsEnabled: Boolean,
    modifier: Modifier = Modifier,
) {
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val tertiary = MaterialTheme.colorScheme.tertiary
    val waveAnim = remember(activePage) { Animatable(0f) }
    LaunchedEffect(activePage, animationsEnabled) {
        if (!animationsEnabled) {
            waveAnim.snapTo(0.45f)
        } else {
            waveAnim.snapTo(0f)
            waveAnim.animateTo(
                targetValue = 0.55f,
                animationSpec = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
            )
        }
    }
    val infinitePhase = waveAnim.value

    Canvas(modifier = modifier) {
        val spacing = gridSpacingDp.coerceIn(10f, 18f).dp.toPx()
        val cx = size.width / 2f
        val cy = size.height / 2f
        val maxR = size.minDimension / 2f - 4.dp.toPx()
        val baseDotR = 1.6.dp.toPx()
        val cols = (size.width / spacing).toInt() + 1
        val rows = (size.height / spacing).toInt() + 1
        val xStart = cx - (cols / 2) * spacing
        val yStart = cy - (rows / 2) * spacing

        for (row in 0..rows) {
            val y = yStart + row * spacing
            for (col in 0..cols) {
                val x = xStart + col * spacing
                val dx = x - cx
                val dy = y - cy
                val dist = sqrt(dx * dx + dy * dy)
                if (dist > maxR) continue

                val edgeFade = (1f - (dist / maxR) * 0.65f).coerceIn(0.15f, 1f)
                val normX = dx / maxR
                val normY = dy / maxR
                val wave = when (activePage) {
                    0, 1 -> {
                        val ringDist = abs((dist / maxR) - infinitePhase)
                        (1f - (ringDist / 0.26f)).coerceIn(0f, 1f)
                    }
                    2 -> {
                        val focusY = 0.6f - infinitePhase * 1.3f
                        val band = abs(normY - focusY)
                        if (abs(normX) < 0.35f) (1f - band / 0.25f).coerceIn(0f, 1f) else 0f
                    }
                    3 -> {
                        val lateralWave = abs(abs(normX) - infinitePhase * 0.85f)
                        if (abs(normY - 0.15f) < 0.30f) (1f - lateralWave / 0.24f).coerceIn(0f, 1f) else 0f
                    }
                    4 -> {
                        val sweepX = 0.7f - infinitePhase * 1.4f
                        (1f - abs(normX - sweepX) / 0.25f).coerceIn(0f, 1f)
                    }
                    else -> {
                        val pulse = 0.5f + 0.5f * sin((infinitePhase * 2f * PI + (row + col) * 0.4).toFloat())
                        pulse * 0.65f
                    }
                }
                val highlightTone = when {
                    activePage == 2 || activePage == 3 -> lerp(primary, secondary, 0.35f)
                    activePage == 4 -> tertiary
                    else -> primary
                }
                val dotColor = lerp(Wear.Palette.TextMuted.copy(alpha = 0.42f), highlightTone, wave)
                drawCircle(
                    color = dotColor.copy(alpha = (0.28f + 0.68f * wave) * edgeFade),
                    radius = baseDotR * (1f + 0.95f * wave),
                    center = Offset(x, y),
                )
            }
        }
    }
}

@Composable
private fun IntroSkipFooter(layout: OnboardingLayoutSpec, onSkip: () -> Unit) {
    Row(
        modifier = Modifier
            .width(layout.footerWidthDp.dp)
            .height(layout.footerHeightDp.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Start
    ) {
        val skipLabel = OnboardingPager.SkipLabel
        Box(
            modifier = Modifier
                .width(layout.skipWidthDp.dp)
                .fillMaxHeight()
                .clip(CircleShape)
                .clickable(onClickLabel = skipLabel, role = Role.Button, onClick = onSkip)
                .semantics { contentDescription = skipLabel },
            contentAlignment = Alignment.Center
        ) {
            BasicText(
                text = skipLabel,
                style = Wear.TextCaption,
                maxLines = 1
            )
        }
    }
}

/** 单页正文：几何色块拼接舞台 + 精简标题与说明。 */
@Composable
private fun PageBody(page: Int, layout: OnboardingLayoutSpec) {
    val copy = OnboardingPager.Pages[page]
    Column(
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        ColorBlockCluster(page = page, layout = layout)
        // 宽高都钉死成几何表里的数值：排版实测高矮与"落在圆周内"的判据是同一组数字
        BasicText(
            text = copy.title,
            modifier = Modifier
                .width(layout.titleWidthDp.dp)
                .height(layout.titleLineDp.dp),
            style = Wear.TextTitle.copy(
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        BasicText(
            text = copy.description,
            modifier = Modifier
                .width(layout.contentWidthDp.dp)
                .height(layout.descriptionLineDp.dp),
            style = Wear.TextBody.copy(
                fontSize = layout.descriptionFontSp.sp,
                color = Wear.Palette.TextSecondary,
                textAlign = TextAlign.Center
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * 页脚：[跳过] …… [继续/开始]，采用 Material You 莫奈主键色块胶囊。
 */
@Composable
private fun OnboardingFooter(
    page: Int,
    layout: OnboardingLayoutSpec,
    onSkip: () -> Unit,
    onAction: () -> Unit
) {
    val pillBg = MaterialTheme.colorScheme.primary
    val pillFg = MaterialTheme.colorScheme.onPrimary
    val skipBg = MaterialTheme.colorScheme.surfaceContainerHigh
    Row(
        modifier = Modifier
            .width(layout.footerWidthDp.dp)
            .height(layout.footerHeightDp.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        if (OnboardingPager.canSkip(page)) {
            val skipLabel = OnboardingPager.SkipLabel
            Box(
                modifier = Modifier
                    .width(layout.skipWidthDp.dp)
                    .fillMaxHeight()
                    .clip(CircleShape)
                    .background(skipBg.copy(alpha = 0.65f))
                    .clickable(onClickLabel = skipLabel, role = Role.Button, onClick = onSkip)
                    .semantics { contentDescription = skipLabel },
                contentAlignment = Alignment.Center
            ) {
                BasicText(
                    text = skipLabel,
                    style = Wear.TextCaption,
                    maxLines = 1
                )
            }
        } else {
            Spacer(Modifier.width(layout.skipWidthDp.dp))
        }

        val actionLabel = OnboardingPager.actionLabel(page)
        Box(
            modifier = Modifier
                .width(layout.actionWidthDp.dp)
                .fillMaxHeight()
                .clip(CircleShape)
                .clickable(onClickLabel = actionLabel, role = Role.Button, onClick = onAction)
                .semantics { contentDescription = actionLabel },
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .width(layout.actionWidthDp.dp)
                    .height(Wear.Size.ChipHeight)
                    .clip(RoundedCornerShape(Wear.Radius.Pill))
                    .background(pillBg),
                contentAlignment = Alignment.Center
            ) {
                BasicText(
                    text = actionLabel,
                    style = Wear.TextCaption.copy(
                        color = pillFg,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    maxLines = 1
                )
            }
        }
    }
}

/**
 * 五个页码点：只有当前页点亮，与点阵几何语言统一。
 */
@Composable
private fun PageDots(page: Int, layout: OnboardingLayoutSpec) {
    val activeColor = MaterialTheme.colorScheme.primary
    Row(
        modifier = Modifier
            .width(layout.dotsWidthDp.dp)
            .height(layout.dotsRowHeightDp.dp)
            .semantics {
                contentDescription = "第 ${page + 1} 页，共 ${OnboardingPager.PageCount} 页"
            },
        horizontalArrangement = Arrangement.spacedBy(OnboardingGeometry.GapDp.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        repeat(OnboardingPager.PageCount) { index ->
            val active = OnboardingPager.isDotActive(index, page)
            Box(
                modifier = Modifier
                    .size(OnboardingGeometry.DotSizeDp.dp)
                    .clip(CircleShape)
                    .background(
                        if (active) activeColor else Wear.Palette.TextMuted
                    )
            )
        }
    }
}

/**
 * M3E 几何色块拼接动画舞台：以莫奈多色阶圆角块、胶囊与圆球的位移/拼合动画直接呈现手势意图，
 * 取代旧版单调的纯线框演示。
 */
@Composable
private fun ColorBlockCluster(page: Int, layout: OnboardingLayoutSpec) {
    val primary = MaterialTheme.colorScheme.primary
    val primaryContainer = MaterialTheme.colorScheme.primaryContainer
    val secondaryContainer = MaterialTheme.colorScheme.secondaryContainer
    val tertiaryContainer = MaterialTheme.colorScheme.tertiaryContainer
    val surfaceHigh = MaterialTheme.colorScheme.surfaceContainerHigh
    val animationsEnabled = LocalAnimationsEnabled.current
    val demoProgress = remember(page) { Animatable(if (animationsEnabled) 0f else 1f) }

    LaunchedEffect(page, animationsEnabled) {
        if (!animationsEnabled) {
            demoProgress.snapTo(1f)
        } else {
            demoProgress.snapTo(0f)
            demoProgress.animateTo(
                1f,
                animationSpec = M3eMotionRouting.springFor(M3eMotionRole.ElasticDisplacement),
            )
        }
    }

    val p = demoProgress.value
    val pClamped = p.coerceIn(0f, 1f)
    Canvas(
        modifier = Modifier
            .size(layout.illustrationDp.dp)
            .semantics { contentDescription = OnboardingPager.Pages[page].title }
    ) {
        val unit = size.minDimension / OnboardingGeometry.IllustrationDp
        val cx = size.width / 2f
        val cy = size.height / 2f
        fun px(value: Float): Float = value * unit

        when (page) {
            0 -> {
                val pulseW = px(44f + 28f * p)
                val pulseH = px(28f + 16f * pClamped)
                drawRoundRect(
                    color = primaryContainer.copy(alpha = 0.85f),
                    topLeft = Offset(cx - pulseW / 2f, cy - pulseH / 2f),
                    size = Size(pulseW, pulseH),
                    cornerRadius = CornerRadius(pulseH / 2f, pulseH / 2f),
                )
                drawRoundRect(
                    color = secondaryContainer,
                    topLeft = Offset(cx - px(26f), cy - px(22f) + px(6f) * (1f - pClamped)),
                    size = Size(px(24f), px(20f)),
                    cornerRadius = CornerRadius(px(8f), px(8f)),
                )
                drawRoundRect(
                    color = tertiaryContainer,
                    topLeft = Offset(cx + px(2f), cy + px(2f) - px(6f) * (1f - pClamped)),
                    size = Size(px(24f), px(20f)),
                    cornerRadius = CornerRadius(px(8f), px(8f)),
                )
                drawCircle(color = primary, radius = px(13f), center = Offset(cx, cy))
            }

            1 -> {
                val drop = px(16f * (1f - pClamped))
                drawRoundRect(
                    color = surfaceHigh,
                    topLeft = Offset(cx - px(34f), cy - px(18f)),
                    size = Size(px(68f), px(40f)),
                    cornerRadius = CornerRadius(px(20f), px(20f)),
                )
                drawRoundRect(
                    color = tertiaryContainer,
                    topLeft = Offset(cx - px(18f), cy - px(30f) + drop),
                    size = Size(px(36f), px(14f)),
                    cornerRadius = CornerRadius(px(7f), px(7f)),
                )
                drawCircle(color = primary, radius = px(15f), center = Offset(cx, cy + px(4f)))
                drawCircle(color = primaryContainer, radius = px(6f), center = Offset(cx, cy + px(4f)))
            }

            2 -> {
                val lift = px(14f * p)
                drawRoundRect(
                    color = tertiaryContainer,
                    topLeft = Offset(cx - px(28f), cy - px(30f) - lift * 0.25f),
                    size = Size(px(56f), px(16f)),
                    cornerRadius = CornerRadius(px(8f), px(8f)),
                )
                drawRoundRect(
                    color = secondaryContainer,
                    topLeft = Offset(cx - px(32f), cy - px(10f) - lift * 0.45f),
                    size = Size(px(64f), px(18f)),
                    cornerRadius = CornerRadius(px(9f), px(9f)),
                )
                drawRoundRect(
                    color = primary,
                    topLeft = Offset(cx - px(18f), cy + px(18f) - lift),
                    size = Size(px(36f), px(20f)),
                    cornerRadius = CornerRadius(px(10f), px(10f)),
                )
            }

            3 -> {
                val spread = px(26f * p)
                drawRoundRect(
                    color = secondaryContainer,
                    topLeft = Offset(cx - spread - px(13f), cy - px(14f)),
                    size = Size(px(26f), px(28f)),
                    cornerRadius = CornerRadius(px(13f), px(13f)),
                )
                drawRoundRect(
                    color = primaryContainer,
                    topLeft = Offset(cx + spread - px(13f), cy - px(14f)),
                    size = Size(px(26f), px(28f)),
                    cornerRadius = CornerRadius(px(13f), px(13f)),
                )
                drawRoundRect(
                    color = surfaceHigh,
                    topLeft = Offset(cx - px(14f), cy - px(16f)),
                    size = Size(px(28f), px(32f)),
                    cornerRadius = CornerRadius(px(14f), px(14f)),
                )
                drawCircle(color = primary, radius = px(11f), center = Offset(cx, cy))
            }

            else -> {
                val trackW = px(72f)
                val trackH = px(28f)
                val left = cx - trackW / 2f
                val top = cy - trackH / 2f
                drawRoundRect(
                    color = surfaceHigh,
                    topLeft = Offset(left, top),
                    size = Size(trackW, trackH),
                    cornerRadius = CornerRadius(trackH / 2f, trackH / 2f),
                )
                val sweep = (trackW - px(10f)) * pClamped + px(10f)
                drawRoundRect(
                    color = primaryContainer,
                    topLeft = Offset(left + px(3f), top + px(3f)),
                    size = Size(sweep - px(6f), trackH - px(6f)),
                    cornerRadius = CornerRadius(trackH / 2f, trackH / 2f),
                )
                val thumbX = left + trackW - px(14f) - (trackW - px(28f)) * pClamped
                drawCircle(color = primary, radius = px(11f), center = Offset(thumbX, cy))
                drawCircle(color = tertiaryContainer, radius = px(4.5f), center = Offset(left + px(14f), cy))
            }
        }
    }
}
