package com.example.myapplication.presentation.ui.chat

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 守卫「一次开合只许一条弹道」：重复请求不许打断正在跑的动画，
 * 否则起始值已贴目标、只有尾段被反复重演（真机症状："尾帧循环几次"）。
 */
class WingMotionGateTest {

    @Test
    fun sameTargetWhileInFlightIsIgnored() {
        assertFalse(WingMotionGate.shouldLaunch(1f, 1f, 0.6f, 0.6f))
        assertFalse(WingMotionGate.shouldLaunch(0f, 0f, 0.4f, 0.4f))
    }

    @Test
    fun sameTargetWhileAlreadySettledIsIgnored() {
        assertFalse(WingMotionGate.shouldLaunch(1f, null, 1f, 1f))
        assertFalse(WingMotionGate.shouldLaunch(0f, null, 0f, 0f))
    }

    @Test
    fun oppositeTargetAlwaysLaunches() {
        assertTrue("飞行中反向：必须立刻改道", WingMotionGate.shouldLaunch(0f, 1f, 0.7f, 0.7f))
        assertTrue("停在展开位要求收回：必须起弹道", WingMotionGate.shouldLaunch(0f, null, 1f, 1f))
    }

    @Test
    fun freshRequestFromRestLaunches() {
        assertTrue(WingMotionGate.shouldLaunch(1f, null, 0f, 0f))
    }

    @Test
    fun halfFlownWithoutInflightTargetStillLaunches() {
        // 弹道被外部取消后目标记录已清空，但进度停在半路 —— 仍然要能重新起飞
        assertTrue(WingMotionGate.shouldLaunch(1f, null, 0.45f, 0.45f))
    }

    @Test
    fun toleranceTreatsNearlySettledAsSettled() {
        assertFalse(WingMotionGate.shouldLaunch(1f, null, 1f - 5e-4f, 1f - 5e-4f))
        assertTrue(WingMotionGate.shouldLaunch(1f, null, 1f - 0.05f, 1f - 0.05f))
    }
}
