package com.example.myapplication.presentation.ui

import androidx.compose.animation.core.SpringSpec
import com.example.myapplication.presentation.ui.theme.Wear

/**
 * P-M3E M1 过冲分流的两种用途（决策表见 [M3eMotionRouting]，纯函数已测）。
 */
enum class M3eMotionRole {
    /** 位移 / 透明度 / 描边等品牌弹性时刻：吃 expressive 空间档，允许过冲。 */
    ElasticDisplacement,

    /** 尺寸、scale、几何分量：必不过冲（"凡是改变 scale 的动画必须不过冲"，WearTokens.kt:104 硬约束）。 */
    DimensionalScale
}

/** 两翼的启动延迟（毫秒）。当前恒为 0：左右同帧起跑。 */
data class WingStaggerDelays(val leftStartMs: Long, val rightStartMs: Long)

/**
 * M1 动效分流决策表：规格选择与错峰延迟的唯一来源。
 *
 * 纯函数、无 Compose 运行时依赖，JVM 单测直接覆盖（M3eMotionRoutingTest）。
 * 规格本体在 Wear.Motion 令牌里（expressiveSpatial / scaleSafe），这里只做"用途 → 规格"的路由，
 * 保证"哪些动效吃 expressive、哪些锁稳"只有这一处答案。
 */
object M3eMotionRouting {

    fun springFor(role: M3eMotionRole): SpringSpec<Float> = when (role) {
        M3eMotionRole.ElasticDisplacement -> Wear.Motion.expressiveSpatial()
        M3eMotionRole.DimensionalScale -> Wear.Motion.scaleSafe()
    }

    /**
     * 两翼启动延迟表。
     *
     * 曾经是"左先右后 40ms"的错峰表；真机观感是**两侧弹出速度不一致**（先动的那侧先到位，
     * 另一侧还在飞），用户明确否掉。现在恒为同帧起跑：一次形变只有一个节拍，
     * 形变的层次交给位移曲线本身，而不是靠左右时间差伪造。
     *
     * 保留这个纯函数是为了把"同帧"这条决策留在可单测的接缝上，
     * 而不是散落在调用点的 `delay()` 里。
     */
    fun wingStaggerDelays(expanding: Boolean, staggerMs: Long = Wear.Motion.Stagger): WingStaggerDelays {
        // 参数保留签名兼容（调用方仍可传入），实现上不再区分方向与延迟量。
        @Suppress("UNUSED_PARAMETER")
        val ignoredStagger = staggerMs.coerceAtLeast(0L)
        return WingStaggerDelays(leftStartMs = 0L, rightStartMs = 0L)
    }
}
