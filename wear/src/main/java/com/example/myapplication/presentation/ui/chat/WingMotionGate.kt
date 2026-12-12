package com.example.myapplication.presentation.ui.chat

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/**
 * 两翼开合弹道的**唯一放行闸**（纯函数，JVM 可单测）。
 *
 * 真机症状（2026-12-11）：展开动画播完之后"尾段又跳了两三次"才停。成因不是弹簧，
 * 而是每次回调都会 `cancel()` 掉正在跑的那条弹道、再从当前值重新 `animateTo`：
 * 起始值已经贴在目标上，于是整条动画只剩最后一小段被反复重演。
 * 闸门挡掉两种重复请求 ——「同向且已在飞行中」与「已经停在目标位」，
 * 保证一次开合只有一条弹道。
 */
object WingMotionGate {

    /** 进度是 0..1 的位移通道，1e-3 远小于 1 像素，用作"到位"判定。 */
    const val ProgressEpsilon = 1e-3f

    /**
     * @param nextTarget 新请求的目标（1f = 展开，0f = 收回）
     * @param inFlightTarget 正在跑的弹道目标；null 表示当前没有弹道
     * @param leftProgress 左翼当前进度
     * @param rightProgress 右翼当前进度
     * @param toneSettled 翼面色调是否已经到位（位置到位但色调没到位时仍要起一条弹道把色调补完）
     * @return true 才允许起新弹道
     */
    fun shouldLaunch(
        nextTarget: Float,
        inFlightTarget: Float?,
        leftProgress: Float,
        rightProgress: Float,
        epsilon: Float = ProgressEpsilon,
        toneSettled: Boolean = true,
    ): Boolean {
        if (inFlightTarget != null && abs(inFlightTarget - nextTarget) <= epsilon) {
            // 同向重复请求：让它跑完，不许打断重播尾段
            return false
        }
        val settledOnTarget = abs(leftProgress - nextTarget) <= epsilon &&
            abs(rightProgress - nextTarget) <= epsilon
        // 收回是"先把色调拉回液态白、再融合"：色调归白的那一段里位置还停在展开位，
        // 此时又要求展开，位置无事可做，但色调必须补完，否则翼面会永远停在半白半灰。
        return !settledOnTarget || !toneSettled
    }

    /**
     * 两条翼**快到目标**的判定阈值：0.06 是 1..0 行程的 6%（约 3dp 位移）。
     *
     * 取这个值的理由：弹簧的尾段（最后 6%）肉眼已是"停住了"，此时取消重启，
     * 起点与终点几乎重合 —— 屏上看到的就是"尾帧又跳两三次"。
     */
    const val ReverseSettleSlop = 0.06f

    /**
     * 反向请求的"尾段拦截"判定（纯函数）。
     *
     * [shouldLaunch] 已经挡掉「同向重复」与「已停稳」，但**反向恒放行**：于是 p 已到 0.99
     * （展开马上就停）时来的"收起"会把这条弹道 cancel 掉、再从 0.99 重起，只重演尾帧。
     * 规则：反向请求若落在"已经快落定"的那一小段，就让当前弹道走完再改道（返回 true）；
     * 半程反向是用户真的改主意，仍然立刻改道（返回 false）。
     *
     * 现状（2026-12-12 融球大修后）：弹道已不再调用它 —— 进度阻尼 1.0 且初速被夹取之后，
     * 反向重启本身单调、不再重演尾帧，等它走完反而会拖慢"先变白再融合"。
     * 函数与契约原样保留（WingMotionGateReverseTest 仍钉着它），新调用方不要再接。
     */
    fun shouldDeferToInFlight(
        nextTarget: Float,
        inFlightTarget: Float?,
        leftProgress: Float,
        rightProgress: Float,
        settleSlop: Float = ReverseSettleSlop,
        epsilon: Float = ProgressEpsilon,
    ): Boolean {
        if (inFlightTarget == null) return false
        // 同向重复交给 shouldLaunch，不走"等待"这条路
        if (abs(inFlightTarget - nextTarget) <= epsilon) return false
        val nearSide = min(leftProgress, rightProgress)
        val farSide = max(leftProgress, rightProgress)
        return abs(nearSide - inFlightTarget) <= settleSlop &&
            abs(farSide - inFlightTarget) <= settleSlop
    }
}
