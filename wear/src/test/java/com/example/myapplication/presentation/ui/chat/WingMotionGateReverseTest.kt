package com.example.myapplication.presentation.ui.chat

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 尾帧保护：反向请求不许在"上一条弹道只剩尾段"时取消重启。
 *
 * 真机症状：两翼展开/收回的尾段又跳两三次。闸门已经挡掉同向重复，但反向恒放行 ——
 * 于是 p 已到 0.99（展开马上就停）时来一个"收起"，会把这条几乎落定的弹道 cancel 掉、
 * 再从 0.99 重起，只重演尾帧。规则：反向请求若发生在"已经快落定"的那一小段，
 * 就等它走完再改道（不取消）；早早就反向（用户真的改主意）仍然立刻改道。
 */
class WingMotionGateReverseTest {

    @Test
    fun reverseWhileNearlySettledWaitsForTheFlightToFinish() {
        assertTrue(
            "展开已到 0.99 时请求收起：必须等落地，不许取消重播尾段",
            WingMotionGate.shouldDeferToInFlight(0f, 1f, 0.99f, 0.99f)
        )
        assertTrue(
            "收起已到 0.01 时请求展开：同样等落地",
            WingMotionGate.shouldDeferToInFlight(1f, 0f, 0.01f, 0.01f)
        )
    }

    @Test
    fun reverseMidFlightStillRelaunchesImmediately() {
        assertFalse(
            "半程反向是用户真的改主意，必须立刻改道",
            WingMotionGate.shouldDeferToInFlight(0f, 1f, 0.5f, 0.5f)
        )
        assertFalse(
            "弹道刚开始（还没走远）也必须立刻改道",
            WingMotionGate.shouldDeferToInFlight(0f, 1f, 0.2f, 0.2f)
        )
    }

    @Test
    fun sameDirectionRequestIsNeverDeferred() {
        // 同向重复交给 shouldLaunch 挡，不走"等待"这条路
        assertFalse(WingMotionGate.shouldDeferToInFlight(1f, 1f, 0.99f, 0.99f))
    }

    @Test
    fun idleGateNeverDefers() {
        assertFalse(WingMotionGate.shouldDeferToInFlight(1f, null, 0f, 0f))
    }

    @Test
    fun deferralKeepsTheForwardGateContract() {
        // 反向拦截不许连累原本的放行表（oppositeTargetAlwaysLaunches 仍然成立）
        assertTrue(WingMotionGate.shouldLaunch(0f, 1f, 0.7f, 0.7f))
    }
}
