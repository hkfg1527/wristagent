package com.example.myapplication.presentation.ui

import com.example.myapplication.agent.AgentPreferences
import com.example.myapplication.agent.FakeSharedPreferences
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 迎新动画编排与真实本地初始化测试：
 * - 关动效直达教学阶段，开动效从点阵汇聚开场；
 * - 旋转形变曲线从星轨平稳落到表针与进度弧；
 * - 真实初始化不依懒 API Key、三步全部就绪。
 */
class OnboardingTimelineTest {

    @Test
    fun initialPhaseRespectsAnimationsToggle() {
        assertEquals(OnboardingPhase.DOTS_CONVERGE, OnboardingTimeline.initialPhase(animationsEnabled = true))
        assertEquals(OnboardingPhase.TUTORIAL, OnboardingTimeline.initialPhase(animationsEnabled = false))
    }

    @Test
    fun convergeFactorClampsAndIncreasesMonotonically() {
        assertEquals(0f, OnboardingTimeline.convergeFactor(-0.2f), 0.001f)
        assertEquals(1f, OnboardingTimeline.convergeFactor(1.4f), 0.001f)
        val early = OnboardingTimeline.convergeFactor(0.25f)
        val late = OnboardingTimeline.convergeFactor(0.75f)
        assertTrue(early > 0f && late > early && late < 1f)
    }

    @Test
    fun dialMorphTransitionsFromOrbitPhaseToSettledHandsAndArc() {
        val orbiting = OnboardingTimeline.dialMorphState(0.25f)
        assertEquals(0f, orbiting.handFraction, 0.001f)
        assertTrue(orbiting.orbitAngleDeg > 0f && orbiting.orbitAngleDeg < 360f)

        val settled = OnboardingTimeline.dialMorphState(1.0f)
        assertEquals(1f, settled.handFraction, 0.001f)
        assertEquals(360f, settled.orbitAngleDeg, 0.001f)
        assertEquals(210f, settled.arcSweepDeg, 0.01f)
        assertEquals(1f, settled.arcAlpha, 0.001f)
        assertTrue(settled.minuteAngleDeg > settled.hourAngleDeg)
    }

    @Test
    fun realInitializationCompletesWithoutRequiringApiKey() {
        val prefs = AgentPreferences(FakeSharedPreferences())
        assertEquals("", prefs.apiKey)
        val steps = OnboardingTimeline.runRealInitialization(prefs)
        assertEquals(3, steps.size)
        assertTrue("缺少 API Key 时本地初始化仍须全部就绪", steps.all { it.done })
        assertFalse("步骤文案不得出现索要 API Key 提示", steps.any { it.label.contains("Key", ignoreCase = true) })
    }
}
