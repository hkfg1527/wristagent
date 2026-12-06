package com.example.myapplication.presentation.ui

/**
 * 收起进度 → 贴底弧条（ChatScreen.drawCurvedBottomHandle）绘制参数的插值，P-M3E M1 交付②。
 *
 * 旧实现把 alpha 写死成 ((p - 0.55) / 0.30).coerceIn(0,1) * 0.62：弧条要等坍缩进度越过 0.55
 * 的硬门才淡入，主键收起与弧条成形是两段割裂的动效。新契约是**连续插值**：
 * alpha 从 p = [AlphaRampStart] 起经 smoothstep 软坡升到 [MaxAlpha]，全程无跳变；
 * sweep 保持 18°→48° 线性（几何不变量，受 CurvedBottomHandleMathTest 锁定）。
 *
 * 纯函数、无 Compose / DrawScope 依赖，JVM 单测直接覆盖。
 */
object CurvedBottomHandleMath {

    /** 弧条最小张角：刚出现时只是主键脚下的一小段。 */
    const val MinSweepDegrees = 18f

    /** 弧条最大张角：旧实现同值（48°），贴底把手的几何上限不变。 */
    const val MaxSweepDegrees = 48f

    /** 弧条满幅不透明度：旧实现同值 0.62，不增亮不抢正文。 */
    const val MaxAlpha = 0.62f

    /** alpha 软坡起点：主键收起的前 10% 仍保持完全不可见，避免刚起势就叠色。 */
    const val AlphaRampStart = 0.10f

    /** alpha 软坡终点：到 80% 已达满幅，最后 20% 只做半径与张角的贴边收尾。 */
    const val AlphaRampEnd = 0.80f

    /** 弧条在坍缩进度 p 下的全部绘制参数。radiusMix 是 48dp→贴底半径的插值系数。 */
    data class Draw(val sweepDegrees: Float, val radiusMix: Float, val alpha: Float)

    fun drawSpec(progress: Float): Draw {
        val p = progress.coerceIn(0f, 1f)
        val ramp = ((p - AlphaRampStart) / (AlphaRampEnd - AlphaRampStart)).coerceIn(0f, 1f)
        val smooth = ramp * ramp * (3f - 2f * ramp)
        return Draw(
            sweepDegrees = MinSweepDegrees + (MaxSweepDegrees - MinSweepDegrees) * p,
            radiusMix = p,
            alpha = MaxAlpha * smooth
        )
    }
}
