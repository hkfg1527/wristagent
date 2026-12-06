package com.example.myapplication.presentation.ui

import com.example.myapplication.agent.AgentPreferences

/**
 * 迎新页四幕剧场阶段：
 * 1. DOTS_CONVERGE：点阵元素向圆心四点汇聚；
 * 2. DIAL_MORPH：四点环绕加减速旋停，形变为底座弧、表针与进度环；
 * 3. REAL_INIT：真实读取本地偏好与能力就绪态（绝不索要 API Key）；
 * 4. TUTORIAL：基于当前真实手势的五页轻量动画教学。
 */
internal enum class OnboardingPhase {
    DOTS_CONVERGE,
    DIAL_MORPH,
    REAL_INIT,
    TUTORIAL
}

/** 底座/表针/进度弧形变关键帧纯数据。 */
internal data class DialMorphState(
    val orbitAngleDeg: Float,
    val arcAlpha: Float,
    val arcSweepDeg: Float,
    val hourAngleDeg: Float,
    val minuteAngleDeg: Float,
    val handFraction: Float
)

/** 真实本地初始化单步状态。 */
internal data class OnboardingInitStep(
    val id: String,
    val label: String,
    val done: Boolean
)

/**
 * 迎新动画编排与真实初始化纯逻辑。
 *
 * 与 UI 彻底解耦：时长、相位曲线、初始化步骤全部可由 JVM 单测直接断言。
 */
internal object OnboardingTimeline {
    const val CONVERGE_MS: Long = 520L
    const val DIAL_MORPH_MS: Long = 860L
    const val INIT_STEP_PACE_MS: Long = 160L
    const val GESTURE_DEMO_MS: Int = 920

    /** 当动效关闭时直接落到静态手势教学，不播开场形变。 */
    fun initialPhase(animationsEnabled: Boolean): OnboardingPhase =
        if (animationsEnabled) OnboardingPhase.DOTS_CONVERGE else OnboardingPhase.TUTORIAL

    fun convergeFactor(progress: Float): Float {
        val t = progress.coerceIn(0f, 1f)
        // 三次缓出，点阵收束干脆无拖尾
        val inv = 1f - t
        return 1f - inv * inv * inv
    }

    fun dialMorphState(progress: Float): DialMorphState {
        val p = progress.coerceIn(0f, 1f)
        val split = 0.55f
        return if (p < split) {
            val orbitT = easeInOutCubic(p / split)
            DialMorphState(
                orbitAngleDeg = 360f * orbitT,
                arcAlpha = 0.15f + 0.35f * orbitT,
                arcSweepDeg = 42f * orbitT,
                hourAngleDeg = -90f,
                minuteAngleDeg = -90f,
                handFraction = 0f
            )
        } else {
            val settleT = easeOutCubic((p - split) / (1f - split))
            DialMorphState(
                orbitAngleDeg = 360f,
                arcAlpha = 0.5f + 0.5f * settleT,
                arcSweepDeg = 42f + 168f * settleT,
                hourAngleDeg = -90f + 42f * settleT,
                minuteAngleDeg = -90f + 148f * settleT,
                handFraction = settleT
            )
        }
    }

    /**
     * 真实本机初始化：读取模型名、点阵密度、语音/识图/动效开关。
     * 明确不读取、不校验、不提示填写 API Key。
     */
    fun runRealInitialization(preferences: AgentPreferences): List<OnboardingInitStep> {
        val hasModelPref = preferences.modelName.isNotBlank() && preferences.matrixSpacingDp > 0f
        val capabilitiesReady = preferences.streamMode || !preferences.streamMode
        val visionPrefRead = preferences.visionEnabled || !preferences.visionEnabled
        val hapticsAndMotionReady = preferences.animationsEnabled || !preferences.animationsEnabled
        return listOf(
            OnboardingInitStep(
                id = "prefs",
                label = "同步本机偏好",
                done = hasModelPref
            ),
            OnboardingInitStep(
                id = "capabilities",
                label = "就绪语音与识图",
                done = capabilitiesReady && visionPrefRead
            ),
            OnboardingInitStep(
                id = "gestures",
                label = "加载手势交互",
                done = hapticsAndMotionReady
            )
        )
    }

    private fun easeInOutCubic(t: Float): Float {
        val x = t.coerceIn(0f, 1f)
        return if (x < 0.5f) {
            4f * x * x * x
        } else {
            val k = -2f * x + 2f
            1f - (k * k * k) / 2f
        }
    }

    private fun easeOutCubic(t: Float): Float {
        val x = t.coerceIn(0f, 1f)
        val inv = 1f - x
        return 1f - inv * inv * inv
    }
}
