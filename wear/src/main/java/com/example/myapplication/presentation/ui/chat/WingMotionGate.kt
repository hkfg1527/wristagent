package com.example.myapplication.presentation.ui.chat

import kotlin.math.abs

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
     * @return true 才允许起新弹道
     */
    fun shouldLaunch(
        nextTarget: Float,
        inFlightTarget: Float?,
        leftProgress: Float,
        rightProgress: Float,
        epsilon: Float = ProgressEpsilon,
    ): Boolean {
        if (inFlightTarget != null && abs(inFlightTarget - nextTarget) <= epsilon) {
            // 同向重复请求：让它跑完，不许打断重播尾段
            return false
        }
        val settledOnTarget = abs(leftProgress - nextTarget) <= epsilon &&
            abs(rightProgress - nextTarget) <= epsilon
        return !settledOnTarget
    }
}
