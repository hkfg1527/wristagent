package com.example.myapplication.presentation.ui.chat

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/**
 * 绒球（融球 metaball）最简体积版的距离场与弹簧参数纯函数。
 *
 * 设计冻结口径（见 `PROJECT-2026-12-06.md` §9 与 `SESSION-2026-12-07-303.md` §9.1）：
 * - 左右两翼同时展开时共 5 个距离场（1 主球 + 2 侧翼 + 2 断桥卫星珠），单 pass AGSL SDF 即可，成本可忽略；
 * - 所有过冲只进入 shader 半径/位置参数，绝不碰布局 `scale`（守 `WearTokens.kt:104` 红线）；
 * - `animationsEnabled = false` 或两端完全落定静止时关闭 shader（零空闲开销）。
 */
data class MetaballCircle(
    val x: Float = 0f,
    val y: Float = 0f,
    val radius: Float = 0f,
)

data class MetaballFieldSnapshot(
    val active: Boolean = false,
    val orb: MetaballCircle = MetaballCircle(),
    val leftWing: MetaballCircle = MetaballCircle(),
    val rightWing: MetaballCircle = MetaballCircle(),
    val leftBead: MetaballCircle = MetaballCircle(),
    val rightBead: MetaballCircle = MetaballCircle(),
    val smoothK: Float = 0f,
    val reverseMergeActive: Boolean = false,
)

object MetaballFieldMath {

    const val BREAK_THRESHOLD = 0.68f
    const val SETTLED_EPSILON = 0.005f
    const val REVERSE_MERGE_ENTER_PROGRESS = 0.88f
    const val REVERSE_MERGE_EXIT_PROGRESS = 0.12f
    /** 平滑系数比例：必须 >= 1.0×主球半径，真机上才有一整段可辨的液态桥（旧值 0.72 只有 1~2 帧）。 */
    private const val SMOOTH_K_RATIO = 1.34f
    private const val REVERSE_MERGE_SMOOTH_K_RATIO = 1.30f
    private const val MAX_STRETCH_SHRINK = 0.06f
    private const val MAX_IMPACT_SWELL = 0.07f

    /**
     * 两翼起飞时的视觉尺度：0.86f -> 1.0f，平移为主、轻微放大。
     *
     * 旧实现从 0.45 倍（配合 alpha）淡入，观感是"两个小球凭空变大"，而不是"液滴从主球滑出"。
     */
    const val WING_SCALE_START = 0.86f

    /** 翼进度 -> 视觉尺度：位移吃弹性，尺度只做轻微放大（单调、两端夹取）。 */
    fun wingScaleOf(progress: Float): Float =
        WING_SCALE_START + (1f - WING_SCALE_START) * progress.coerceIn(0f, 1f)

    /**
     * 两翼撞回主球时主球的受击微弹（M3E Expressive 回弹，阻尼比 0.62）。
     *
     * 输入是 0..1 的受击时间轴，输出以 1.0f 为中心的缩放倍率 —— 先外扩、再轻压、最后收稳：
     * 阻尼正弦 e^(-4.2t)·sin(3πt)，第一拍峰值约 +5.5%，随后的负半周轻压约 -1.7%，终点回到 1.0。
     * 只作用于 GPU 图层缩放，不参与布局（翼与主球都没有需要重排的文字）。
     */
    const val IMPACT_DAMPING_RATIO = 0.62f

    fun orbImpactScale(elapsedFraction: Float): Float {
        val t = elapsedFraction.coerceIn(0f, 1f)
        if (t >= 1f) return 1f
        val decay = kotlin.math.exp(-4.2f * t)
        val wave = sin(3f * PI.toFloat() * t)
        return (1f + 0.14f * decay * wave).coerceIn(0.90f, 1.10f)
    }

    /** 多项式 smooth-min（Inigo Quilez 经典公式）：k<=0 时退化为普通 min。 */
    fun smoothMin(d1: Float, d2: Float, k: Float): Float {
        if (k <= 0f) return min(d1, d2)
        val h = max(k - abs(d1 - d2), 0f) / k
        return min(d1, d2) - h * h * k * 0.25f
    }

    /** 侧翼进度跨越断桥阈值时，桥体拉断并在断点侧冒出卫星小珠。 */
    fun isBrokenOff(progress: Float): Boolean = progress >= BREAK_THRESHOLD

    /** 反向合拢时是否正经过连接/拉丝重融区间。 */
    fun inReverseMergeZone(progress: Float): Boolean =
        progress in REVERSE_MERGE_EXIT_PROGRESS..REVERSE_MERGE_ENTER_PROGRESS

    /**
     * 主球半径倍率：
     * - 未断桥前随拉伸进度略微内收（表面张力被拉走体积，最多 -6%）；
     * - 断桥后卫星珠撞回主球末端（0.72..1.0）短暂外鼓（最多 +7%）再回正圆。
     */
    fun orbRadiusMultiplier(
        wingStretchProgress: Float,
        beadImpactProgress: Float,
    ): Float {
        val stretchFactor = (wingStretchProgress.coerceIn(0f, BREAK_THRESHOLD) / BREAK_THRESHOLD)
        val shrink = MAX_STRETCH_SHRINK * sin(stretchFactor * PI).toFloat()

        val p = beadImpactProgress.coerceIn(0f, 1f)
        val swell = if (p in 0.72f..0.999f) {
            val phase = (p - 0.72f) / 0.28f
            MAX_IMPACT_SWELL * sin(phase * PI).toFloat()
        } else {
            0f
        }
        return (1f - shrink + swell).coerceIn(0.90f, 1.10f)
    }

    fun evaluate(
        centerX: Float,
        centerY: Float,
        orbBaseRadiusPx: Float,
        wingBaseRadiusPx: Float,
        wingMaxOffsetPx: Float,
        leftProgress: Float,
        rightProgress: Float,
        leftBeadProgress: Float,
        rightBeadProgress: Float,
        animationsEnabled: Boolean,
        collapsing: Boolean = false,
    ): MetaballFieldSnapshot {
        if (!animationsEnabled || orbBaseRadiusPx <= 0f || wingBaseRadiusPx <= 0f) {
            return MetaballFieldSnapshot(active = false)
        }

        val leftMotionActive = leftProgress > 0.02f &&
            (collapsing ||
                abs(leftProgress - 1f) > SETTLED_EPSILON ||
                (leftBeadProgress > 0f && leftBeadProgress < 1f - SETTLED_EPSILON))
        val rightMotionActive = rightProgress > 0.02f &&
            (collapsing ||
                abs(rightProgress - 1f) > SETTLED_EPSILON ||
                (rightBeadProgress > 0f && rightBeadProgress < 1f - SETTLED_EPSILON))

        if (!leftMotionActive && !rightMotionActive) {
            return MetaballFieldSnapshot(active = false)
        }

        val reverseMergeActive = collapsing &&
            (inReverseMergeZone(leftProgress) || inReverseMergeZone(rightProgress))

        val stretchLeft = if (collapsing) {
            if (inReverseMergeZone(leftProgress)) leftProgress.coerceAtMost(BREAK_THRESHOLD) else 0f
        } else {
            if (!isBrokenOff(leftProgress)) leftProgress.coerceAtLeast(0f) else 0f
        }
        val stretchRight = if (collapsing) {
            if (inReverseMergeZone(rightProgress)) rightProgress.coerceAtMost(BREAK_THRESHOLD) else 0f
        } else {
            if (!isBrokenOff(rightProgress)) rightProgress.coerceAtLeast(0f) else 0f
        }
        val maxStretch = max(stretchLeft, stretchRight)
        val maxImpact = max(
            if (collapsing) {
                if (inReverseMergeZone(leftProgress)) leftBeadProgress else 0f
            } else {
                if (isBrokenOff(leftProgress)) leftBeadProgress else 0f
            },
            if (collapsing) {
                if (inReverseMergeZone(rightProgress)) rightBeadProgress else 0f
            } else {
                if (isBrokenOff(rightProgress)) rightBeadProgress else 0f
            },
        )
        val orbRadius = orbBaseRadiusPx * orbRadiusMultiplier(maxStretch, maxImpact)

        val leftAlpha = leftProgress.coerceIn(0f, 1f)
        val rightAlpha = rightProgress.coerceIn(0f, 1f)
        val leftWing = if (leftAlpha > 0.02f) {
            MetaballCircle(
                x = centerX - wingMaxOffsetPx * leftProgress,
                y = centerY,
                radius = wingBaseRadiusPx * wingScaleOf(leftProgress),
            )
        } else {
            MetaballCircle()
        }
        val rightWing = if (rightAlpha > 0.02f) {
            MetaballCircle(
                x = centerX + wingMaxOffsetPx * rightProgress,
                y = centerY,
                radius = wingBaseRadiusPx * wingScaleOf(rightProgress),
            )
        } else {
            MetaballCircle()
        }

        val leftBead = evaluateBead(
            centerX = centerX,
            centerY = centerY,
            directionSign = -1f,
            wingMaxOffsetPx = wingMaxOffsetPx,
            wingBaseRadiusPx = wingBaseRadiusPx,
            wingProgress = leftProgress,
            beadProgress = leftBeadProgress,
            collapsing = collapsing,
        )
        val rightBead = evaluateBead(
            centerX = centerX,
            centerY = centerY,
            directionSign = 1f,
            wingMaxOffsetPx = wingMaxOffsetPx,
            wingBaseRadiusPx = wingBaseRadiusPx,
            wingProgress = rightProgress,
            beadProgress = rightBeadProgress,
            collapsing = collapsing,
        )

        val smoothK = orbBaseRadiusPx *
            if (reverseMergeActive) REVERSE_MERGE_SMOOTH_K_RATIO else SMOOTH_K_RATIO
        return MetaballFieldSnapshot(
            active = true,
            orb = MetaballCircle(centerX, centerY, orbRadius),
            leftWing = leftWing,
            rightWing = rightWing,
            leftBead = leftBead,
            rightBead = rightBead,
            smoothK = smoothK,
            reverseMergeActive = reverseMergeActive,
        )
    }

    private fun evaluateBead(
        centerX: Float,
        centerY: Float,
        directionSign: Float,
        wingMaxOffsetPx: Float,
        wingBaseRadiusPx: Float,
        wingProgress: Float,
        beadProgress: Float,
        collapsing: Boolean,
    ): MetaballCircle {
        if (beadProgress >= 1f - SETTLED_EPSILON) {
            return MetaballCircle()
        }
        val p = beadProgress.coerceIn(0f, 1f)
        if (collapsing) {
            if (!inReverseMergeZone(wingProgress)) return MetaballCircle()
            val bridgeReachX = centerX + directionSign * (wingMaxOffsetPx * wingProgress * 0.62f)
            val beadX = bridgeReachX + (centerX - bridgeReachX) * (p * 0.55f)
            val beadRadius = wingBaseRadiusPx * 0.34f * (1f - p * 0.65f)
            return if (beadRadius > 0.5f) {
                MetaballCircle(x = beadX, y = centerY, radius = beadRadius)
            } else {
                MetaballCircle()
            }
        }
        if (!isBrokenOff(wingProgress)) {
            return MetaballCircle()
        }
        val breakPointX = centerX + directionSign * (wingMaxOffsetPx * BREAK_THRESHOLD * 0.85f)
        val beadX = breakPointX + (centerX - breakPointX) * p
        val beadRadius = wingBaseRadiusPx * 0.30f * (1f - p * 0.82f)
        return if (beadRadius > 0.5f) {
            MetaballCircle(x = beadX, y = centerY, radius = beadRadius)
        } else {
            MetaballCircle()
        }
    }
}
