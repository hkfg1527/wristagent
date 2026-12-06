package com.example.myapplication.presentation.ui

import android.annotation.SuppressLint
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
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
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.myapplication.agent.AgentPreferences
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
            description = "上滑越过 38dp 进设置"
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
    /** 紧凑手表直径（dp）：384px @2x。 */
    const val CompactCircleDiameterDp = 192f

    /** 默认参考直径（dp）：466px @2x，保持已有大屏比例基准。 */
    const val CircleDiameterDp = 233f

    /** 模拟器参考直径（dp）：480px @2x。 */
    const val EmulatedCircleDiameterDp = 240f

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
        val safeDiameter = circleDiameterDp.coerceAtLeast(CompactCircleDiameterDp)
        val t = ((safeDiameter - CompactCircleDiameterDp) /
            (CircleDiameterDp - CompactCircleDiameterDp)).coerceIn(0f, 1f)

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
@SuppressLint("ConfigurationScreenWidthHeight")
@Composable
fun OnboardingScreen(
    modifier: Modifier = Modifier,
    preferences: AgentPreferences,
    onFinish: () -> Unit
) {
    val configuration = LocalConfiguration.current
    val screenDiameterDp = minOf(configuration.screenWidthDp, configuration.screenHeightDp)
        .toFloat()
        .coerceAtLeast(OnboardingGeometry.CompactCircleDiameterDp)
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
            UnifiedMatrixCanvas(
                modifier = Modifier.fillMaxSize(),
                thinkingIntensity = if (phase == OnboardingPhase.TUTORIAL) 0.15f else 0.45f,
                isRecordingVoice = false,
                gridSpacingDp = preferences.matrixSpacingDp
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

/** 开场三幕剧场：四点汇聚 -> 底座/表针/进度弧形变 -> 真实初始化进表。 */
@Composable
private fun IntroTheaterBody(
    phase: OnboardingPhase,
    introProgress: Float,
    initProgress: Float,
    statusLabel: String,
    layout: OnboardingLayoutSpec
) {
    val accent = Wear.Accent
    val accentSoft = Wear.AccentSurface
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
            val center = Offset(cx, cy)
            val ringRadius = layout.frameRadiusDp * unit
            val dotRadius = px(3.2f)
            val dotColors = listOf(
                accent,
                Wear.Palette.Orb,
                accent.copy(alpha = 0.72f),
                Wear.Palette.TextSecondary
            )

            when (phase) {
                OnboardingPhase.DOTS_CONVERGE -> {
                    val t = OnboardingTimeline.convergeFactor(introProgress)
                    val startSpread = ringRadius * 1.1f
                    val endSpread = ringRadius * 0.42f
                    val currentSpread = startSpread + (endSpread - startSpread) * t
                    val startAngles = listOf(-135f, -45f, 45f, 135f)
                    val endAngles = listOf(-90f, 0f, 90f, 180f)
                    for (i in 0 until 4) {
                        val aDeg = startAngles[i] + (endAngles[i] - startAngles[i]) * t
                        val aRad = (aDeg * PI / 180.0).toFloat()
                        drawCircle(
                            color = dotColors[i],
                            radius = dotRadius,
                            center = Offset(cx + cos(aRad) * currentSpread, cy + sin(aRad) * currentSpread)
                        )
                    }
                }

                OnboardingPhase.DIAL_MORPH -> {
                    val state = OnboardingTimeline.dialMorphState(introProgress)
                    val orbitRadius = ringRadius * (0.42f + 0.32f * state.handFraction)
                    drawArc(
                        color = Wear.Palette.Border.copy(alpha = state.arcAlpha),
                        startAngle = 35f,
                        sweepAngle = 110f,
                        useCenter = false,
                        topLeft = Offset(cx - ringRadius, cy - ringRadius),
                        size = Size(ringRadius * 2f, ringRadius * 2f),
                        style = Stroke(width = px(1.75f), cap = StrokeCap.Round)
                    )
                    drawArc(
                        color = accent.copy(alpha = state.arcAlpha),
                        startAngle = -90f,
                        sweepAngle = state.arcSweepDeg,
                        useCenter = false,
                        topLeft = Offset(cx - ringRadius * 0.84f, cy - ringRadius * 0.84f),
                        size = Size(ringRadius * 1.68f, ringRadius * 1.68f),
                        style = Stroke(width = px(2.5f), cap = StrokeCap.Round)
                    )
                    if (state.handFraction < 0.75f) {
                        val dotFade = 1f - (state.handFraction / 0.75f)
                        for (i in 0 until 4) {
                            val aRad = ((state.orbitAngleDeg + i * 90f - 90f) * PI / 180.0).toFloat()
                            drawCircle(
                                color = dotColors[i].copy(alpha = dotFade),
                                radius = dotRadius * (1f - 0.35f * state.handFraction),
                                center = Offset(cx + cos(aRad) * orbitRadius, cy + sin(aRad) * orbitRadius)
                            )
                        }
                    }
                    if (state.handFraction > 0f) {
                        drawWatchHands(
                            center = center,
                            hourRad = (state.hourAngleDeg * PI / 180.0).toFloat(),
                            minuteRad = (state.minuteAngleDeg * PI / 180.0).toFloat(),
                            hourLen = ringRadius * 0.44f * state.handFraction,
                            minuteLen = ringRadius * 0.64f * state.handFraction,
                            accent = accent,
                            unit = unit
                        )
                    }
                }

                OnboardingPhase.REAL_INIT, OnboardingPhase.TUTORIAL -> {
                    val p = initProgress.coerceIn(0f, 1f)
                    val innerRadius = ringRadius * 0.84f
                    drawCircle(
                        color = accentSoft,
                        radius = ringRadius,
                        center = center,
                        style = Stroke(width = px(1.5f))
                    )
                    drawArc(
                        color = accent,
                        startAngle = -90f,
                        sweepAngle = 210f + 150f * p,
                        useCenter = false,
                        topLeft = Offset(cx - innerRadius, cy - innerRadius),
                        size = Size(innerRadius * 2f, innerRadius * 2f),
                        style = Stroke(width = px(2.75f), cap = StrokeCap.Round)
                    )
                    drawWatchHands(
                        center = center,
                        hourRad = (-48f * PI / 180.0).toFloat(),
                        minuteRad = ((58f + 360f * p) * PI / 180.0).toFloat(),
                        hourLen = ringRadius * 0.44f,
                        minuteLen = ringRadius * 0.64f,
                        accent = accent,
                        unit = unit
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

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawWatchHands(
    center: Offset,
    hourRad: Float,
    minuteRad: Float,
    hourLen: Float,
    minuteLen: Float,
    accent: androidx.compose.ui.graphics.Color,
    unit: Float
) {
    drawLine(
        color = Wear.Palette.Orb,
        start = center,
        end = Offset(center.x + cos(hourRad) * hourLen, center.y + sin(hourRad) * hourLen),
        strokeWidth = 2.6f * unit,
        cap = StrokeCap.Round
    )
    drawLine(
        color = accent,
        start = center,
        end = Offset(center.x + cos(minuteRad) * minuteLen, center.y + sin(minuteRad) * minuteLen),
        strokeWidth = 2.0f * unit,
        cap = StrokeCap.Round
    )
    drawCircle(color = Wear.Palette.Orb, radius = 2.5f * unit, center = center)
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

/** 单页正文：示意图形 + 标题 + 说明。 */
@Composable
private fun PageBody(page: Int, layout: OnboardingLayoutSpec) {
    val copy = OnboardingPager.Pages[page]
    Column(
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        GestureIllustration(page = page, layout = layout)
        // 宽高都钉死成几何表里的数值：排版实测高矮与"落在圆周内"的判据是同一组数字
        BasicText(
            text = copy.title,
            modifier = Modifier
                .width(layout.titleWidthDp.dp)
                .height(layout.titleLineDp.dp),
            style = Wear.TextTitle.copy(textAlign = TextAlign.Center),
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
 * 页脚：[跳过] …… [继续/开始]，左右分置、中段留空。
 */
@Composable
private fun OnboardingFooter(
    page: Int,
    layout: OnboardingLayoutSpec,
    onSkip: () -> Unit,
    onAction: () -> Unit
) {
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
                    .background(Wear.Palette.Orb),
                contentAlignment = Alignment.Center
            ) {
                BasicText(
                    text = actionLabel,
                    style = Wear.TextCaption.copy(color = Wear.Palette.Bg),
                    maxLines = 1
                )
            }
        }
    }
}

/**
 * 五个页码点：只有当前页点亮，未点亮的一档仍取最暗可读色。
 */
@Composable
private fun PageDots(page: Int, layout: OnboardingLayoutSpec) {
    val accent = Wear.Accent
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
            Box(
                modifier = Modifier
                    .size(OnboardingGeometry.DotSizeDp.dp)
                    .clip(CircleShape)
                    .background(
                        if (OnboardingPager.isDotActive(index, page)) {
                            accent
                        } else {
                            Wear.Palette.TextMuted
                        }
                    )
            )
        }
    }
}

/**
 * 五页共用等比缩放到当前屏画布的外环与方位点；每次切入单发轻动效演练当前手势，完成后落定可读终态。
 */
@Composable
private fun GestureIllustration(page: Int, layout: OnboardingLayoutSpec) {
    val accent = Wear.Accent
    val accentSurface = Wear.AccentSurface
    val animationsEnabled = LocalAnimationsEnabled.current
    val demoProgress = remember(page) { Animatable(if (animationsEnabled) 0f else 1f) }

    LaunchedEffect(page, animationsEnabled) {
        if (!animationsEnabled) {
            demoProgress.snapTo(1f)
        } else {
            demoProgress.snapTo(0f)
            val spec = if (page == 2 || page == 3) {
                M3eMotionRouting.springFor(M3eMotionRole.ElasticDisplacement)
            } else {
                tween(durationMillis = OnboardingTimeline.GESTURE_DEMO_MS)
            }
            demoProgress.animateTo(1f, animationSpec = spec)
        }
    }

    val p = demoProgress.value
    Canvas(
        modifier = Modifier
            .size(layout.illustrationDp.dp)
            .semantics { contentDescription = OnboardingPager.Pages[page].title }
    ) {
        // 以 96dp 基准缩放，保障小屏(56dp)与大屏(96dp)线条、触点几何等比收束不溢画布
        val unit = size.minDimension / OnboardingGeometry.IllustrationDp
        val cx = size.width / 2f
        val cy = size.height / 2f
        fun px(value: Float): Float = value * unit
        val center = Offset(cx, cy)
        val frameRadius = px(OnboardingGeometry.FrameRadiusDp)

        drawCircle(
            color = Wear.Palette.Border,
            radius = frameRadius,
            center = center,
            style = Stroke(width = px(1.5f))
        )
        val anchors = listOf(
            Offset(cx, cy - frameRadius),
            Offset(cx + frameRadius, cy),
            Offset(cx, cy + frameRadius),
            Offset(cx - frameRadius, cy)
        )
        anchors.forEachIndexed { index, anchor ->
            drawCircle(
                color = if (index == page % anchors.size) accent else Wear.Palette.TextMuted,
                radius = px(if (index == page % anchors.size) 2.5f else 1.75f),
                center = anchor
            )
        }

        when (page) {
            // 持续按压：进度弧沿外环扫出 285°，键内三段波形随进场稳定落位。
            0 -> {
                val orbRadius = px(22f)
                val progressRadius = px(33f)
                val sweep = (60f + 225f * p.coerceIn(0f, 1f)).coerceAtMost(285f)
                drawArc(
                    color = accent,
                    startAngle = -90f,
                    sweepAngle = sweep,
                    useCenter = false,
                    topLeft = Offset(cx - progressRadius, cy - progressRadius),
                    size = Size(progressRadius * 2f, progressRadius * 2f),
                    style = Stroke(width = px(2.5f), cap = StrokeCap.Round)
                )
                drawCircle(color = Wear.Palette.Orb, radius = orbRadius, center = center)
                val waveBoost = sin(p.coerceIn(0f, 1f) * PI).toFloat() * 4f
                val heights = listOf(9f + waveBoost * 0.6f, 19f + waveBoost, 13f + waveBoost * 0.7f)
                heights.forEachIndexed { index, height ->
                    val x = cx + (index - 1) * px(7f)
                    val half = px(height) / 2f
                    drawLine(
                        color = Wear.Palette.Bg,
                        start = Offset(x, cy - half),
                        end = Offset(x, cy + half),
                        strokeWidth = px(3f),
                        cap = StrokeCap.Round
                    )
                }
            }

            // 单击：响应弧展开 110°，上方触点落位表达单击起录。
            1 -> {
                val orbRadius = px(22f)
                val responseRadius = px(33f)
                val t = p.coerceIn(0f, 1f)
                val sweep = 110f * t
                drawArc(
                    color = accent,
                    startAngle = -55f,
                    sweepAngle = sweep,
                    useCenter = false,
                    topLeft = Offset(cx - responseRadius, cy - responseRadius),
                    size = Size(responseRadius * 2f, responseRadius * 2f),
                    style = Stroke(width = px(2.5f), cap = StrokeCap.Round)
                )
                drawCircle(color = Wear.Palette.Orb, radius = orbRadius, center = center)
                drawLine(
                    color = Wear.Palette.Bg,
                    start = Offset(cx, cy - px(9f)),
                    end = Offset(cx, cy + px(9f)),
                    strokeWidth = px(3f),
                    cap = StrokeCap.Round
                )
                drawCircle(color = Wear.Palette.Bg, radius = px(1.5f), center = Offset(cx - px(7f), cy))
                drawCircle(color = Wear.Palette.Bg, radius = px(1.5f), center = Offset(cx + px(7f), cy))
                drawCircle(
                    color = accent.copy(alpha = 0.35f + 0.65f * t),
                    radius = px(4f),
                    center = Offset(cx, cy - px(27f - 4f * t))
                )
            }

            // 上滑：主键沿轨迹从下端上移，使用 expressive 空间位移档，三枚轨迹点依次点亮。
            2 -> {
                val t = p
                val orbCenter = Offset(cx, cy + px(24f - 6f * t))
                drawLine(
                    color = Wear.Palette.Border,
                    start = Offset(cx, cy - px(28f)),
                    end = Offset(cx, orbCenter.y - px(15f)),
                    strokeWidth = px(2f),
                    cap = StrokeCap.Round
                )
                listOf(8f, 15f, 22f).forEachIndexed { idx, y ->
                    val lit = p.coerceIn(0f, 1f) > (idx + 1) * 0.25f
                    drawCircle(
                        color = if (lit) accent else Wear.Palette.TextMuted,
                        radius = px(if (lit) 2.1f else 1.75f),
                        center = Offset(cx, cy - px(y))
                    )
                }
                drawCircle(color = Wear.Palette.Orb, radius = px(15f), center = orbCenter)
                val tip = Offset(cx, cy - px(31f))
                drawLine(
                    color = accent,
                    start = Offset(cx - px(8f), tip.y + px(8f)),
                    end = tip,
                    strokeWidth = px(3f),
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = accent,
                    start = Offset(cx + px(8f), tip.y + px(8f)),
                    end = tip,
                    strokeWidth = px(3f),
                    cap = StrokeCap.Round
                )
            }

            // 横滑：主键向左右弹性滑出两翼（expressive 位移），不改变元素 scale。
            3 -> {
                val orbRadius = px(14f)
                val wingRadius = px(11f)
                val wingSpread = px(32f) * p
                val leftWing = Offset(cx - wingSpread, cy)
                val rightWing = Offset(cx + wingSpread, cy)
                if (wingSpread > wingRadius * 0.8f) {
                    drawLine(
                        color = Wear.Palette.Border,
                        start = Offset(leftWing.x + wingRadius, cy),
                        end = Offset(rightWing.x - wingRadius, cy),
                        strokeWidth = px(1.5f)
                    )
                }
                val wingAlpha = p.coerceIn(0f, 1f)
                drawCircle(color = Wear.Palette.SurfaceAlt.copy(alpha = wingAlpha), radius = wingRadius, center = leftWing)
                drawCircle(
                    color = Wear.Palette.Border.copy(alpha = wingAlpha),
                    radius = wingRadius,
                    center = leftWing,
                    style = Stroke(width = px(1.5f))
                )
                listOf(-4f, 0f, 4f).forEach { row ->
                    listOf(-4f, 0f, 4f).forEach { column ->
                        drawCircle(
                            color = Wear.Palette.TextSecondary.copy(alpha = wingAlpha),
                            radius = px(1f),
                            center = Offset(leftWing.x + px(column), leftWing.y + px(row))
                        )
                    }
                }
                drawCircle(color = accentSurface.copy(alpha = wingAlpha), radius = wingRadius, center = rightWing)
                drawCircle(
                    color = accent.copy(alpha = wingAlpha),
                    radius = wingRadius,
                    center = rightWing,
                    style = Stroke(width = px(1.5f))
                )
                listOf(-4f, 0f, 4f).forEach { y ->
                    drawLine(
                        color = accent.copy(alpha = wingAlpha),
                        start = Offset(rightWing.x - px(5f), rightWing.y + px(y)),
                        end = Offset(rightWing.x + px(5f), rightWing.y + px(y)),
                        strokeWidth = px(1.5f),
                        cap = StrokeCap.Round
                    )
                }
                drawCircle(color = Wear.Palette.Orb, radius = orbRadius, center = center)
            }

            // 审批：拇指平滑左滑至 85% 放行阈值，左侧单色强调面随滑扫显影。
            else -> {
                val trackWidth = px(72f)
                val trackHeight = px(24f)
                val thumbRadius = px(10f)
                val left = cx - trackWidth / 2f
                val top = cy - trackHeight / 2f
                val right = left + trackWidth
                val capsule = Path().apply {
                    addRoundRect(
                        RoundRect(
                            rect = Rect(left, top, right, top + trackHeight),
                            cornerRadius = CornerRadius(px(12f), px(12f))
                        )
                    )
                }
                val travel = trackWidth - px(6f) - thumbRadius * 2f
                val sweepFrac = 0.85f * p.coerceIn(0f, 1f)
                val thumbCenterX = right - px(3f) - thumbRadius - travel * sweepFrac
                val sweptEdge = thumbCenterX + thumbRadius
                drawPath(path = capsule, color = Wear.Palette.SurfaceAlt)
                clipPath(capsule) {
                    drawRect(
                        color = accentSurface,
                        topLeft = Offset(left, top),
                        size = Size((sweptEdge - left).coerceAtLeast(0f), trackHeight)
                    )
                }
                drawLine(
                    color = accent,
                    start = Offset(sweptEdge, top + px(4f)),
                    end = Offset(sweptEdge, top + trackHeight - px(4f)),
                    strokeWidth = px(1.5f),
                    cap = StrokeCap.Round
                )
                val thumbCenter = Offset(thumbCenterX, cy)
                drawCircle(color = Wear.Palette.Orb, radius = thumbRadius, center = thumbCenter)
                drawCircle(
                    color = Wear.Palette.TextPrimary,
                    radius = thumbRadius,
                    center = thumbCenter,
                    style = Stroke(width = px(1.5f))
                )
                val tip = Offset(thumbCenterX - px(4f), cy)
                drawLine(
                    color = Wear.Palette.Bg,
                    start = Offset(tip.x + px(4f), cy - px(4f)),
                    end = tip,
                    strokeWidth = px(1.75f),
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = Wear.Palette.Bg,
                    start = Offset(tip.x + px(4f), cy + px(4f)),
                    end = tip,
                    strokeWidth = px(1.75f),
                    cap = StrokeCap.Round
                )
            }
        }
    }
}
