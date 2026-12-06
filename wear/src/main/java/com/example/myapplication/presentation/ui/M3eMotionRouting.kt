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

/** 两翼错峰的启动延迟（毫秒）：呼出左先右后，收回右先左后（对称撤退）。 */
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
     * 两翼错峰表：错峰量复用 [Wear.Motion.Stagger]（40ms）。
     * 负值与 0 都归并为"两翼同帧"，不会把负延迟当成立即跳帧。
     */
    fun wingStaggerDelays(expanding: Boolean, staggerMs: Long = Wear.Motion.Stagger): WingStaggerDelays {
        val stagger = staggerMs.coerceAtLeast(0L)
        return if (expanding) {
            WingStaggerDelays(leftStartMs = 0L, rightStartMs = stagger)
        } else {
            WingStaggerDelays(leftStartMs = stagger, rightStartMs = 0L)
        }
    }
}
