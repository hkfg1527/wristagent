package com.example.myapplication.presentation.ui.chat

import android.graphics.RuntimeShader
import android.os.Build
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.toArgb

/**
 * 纯 SDF（无 blur）AGSL `RuntimeShader` 融球层。
 *
 * 画在两翼与主键的**下方**，负责拉丝颈部、断桥卫星珠、主球受击外鼓与亮色高光轮廓；
 * 设备/Robolectric 不支持或编译失败时 `try/catch` 自动静默退化，只画原本的圆形按钮，绝不崩溃。
 *
 * 逐帧参数以 lambda 传入、在**绘制阶段**求值：进度是 `Animatable`，在组合期读一次就等于整块每帧重组。
 */
private const val METABALL_AGSL = """
uniform float3 uOrb;
uniform float3 uWingL;
uniform float3 uWingR;
uniform float3 uBeadL;
uniform float3 uBeadR;
uniform float uSmoothK;
// 颜色 uniform 必须显式声明 layout(color)：否则 setColorUniform 会抛
// IllegalArgumentException，被外层的 try/catch 静默吞掉 —— 液态层就永远画不出来（0.0.0.316 的真机症状）。
layout(color) uniform half4 uOrbColor;
layout(color) uniform half4 uWingColor;

float sdCircle(float2 p, float3 c) {
    if (c.z <= 0.01) return 1e5;
    return length(p - c.xy) - c.z;
}

float smin(float a, float b, float k) {
    if (k <= 0.01) return min(a, b);
    float h = max(k - abs(a - b), 0.0) / k;
    return min(a, b) - h * h * k * 0.25;
}

half4 main(float2 fragCoord) {
    float dOrb = sdCircle(fragCoord, uOrb);
    float dWingL = sdCircle(fragCoord, uWingL);
    float dWingR = sdCircle(fragCoord, uWingR);
    float dBeadL = sdCircle(fragCoord, uBeadL);
    float dBeadR = sdCircle(fragCoord, uBeadR);

    float dWings = min(dWingL, dWingR);
    float dBeads = min(dBeadL, dBeadR);

    float dField = smin(dOrb, dWings, uSmoothK);
    dField = smin(dField, dBeads, uSmoothK * 0.78);

    float alpha = smoothstep(1.0, -1.0, dField);
    if (alpha <= 0.004) return half4(0.0);

    float wingWeight = smoothstep(-uSmoothK * 0.12, uSmoothK * 0.36, dOrb - dWings);
    // 纯色平整融合：按用户要求移除一切高光、光泽、描边发光（bridgeHighlight / coreThread / beadHighlight / rimGlow）
    float4 rgb = mix(uOrbColor, uWingColor, wingWeight);

    return half4(rgb.rgb * alpha, rgb.a * alpha);
}
"""

@Composable
internal fun MetaballLayer(
    orbBaseRadiusPx: Float,
    wingBaseRadiusPx: Float,
    wingMaxOffsetPx: Float,
    leftProgress: () -> Float,
    rightProgress: () -> Float,
    leftBeadProgress: () -> Float,
    rightBeadProgress: () -> Float,
    collapsing: () -> Boolean,
    animationsEnabled: Boolean,
    orbColor: Color,
    wingColor: Color,
    settledWingColor: Color = wingColor,
    modifier: Modifier = Modifier,
) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return

    val shaderState = remember {
        runCatching { RuntimeShader(METABALL_AGSL) }
            .onFailure { android.util.Log.w("Metaball", "RuntimeShader compile failed", it) }
            .getOrNull()
    } ?: return

    Canvas(modifier = modifier) {
        // 所有进度都在这里读：只失效绘制，不推翻组合与布局。
        val snapshot = MetaballFieldMath.evaluate(
            centerX = size.width / 2f,
            centerY = size.height / 2f,
            orbBaseRadiusPx = orbBaseRadiusPx,
            wingBaseRadiusPx = wingBaseRadiusPx,
            wingMaxOffsetPx = wingMaxOffsetPx,
            leftProgress = leftProgress(),
            rightProgress = rightProgress(),
            leftBeadProgress = leftBeadProgress(),
            rightBeadProgress = rightBeadProgress(),
            animationsEnabled = animationsEnabled,
            collapsing = collapsing(),
        )
        if (!snapshot.active) return@Canvas

        val drew = runCatching {
            // 延长水波纹/液体寿命：双翼落位或合拢期间只要断桥液滴或桥颈仍在运动，就持续保留至完全归位零连接
            val settledProgress = maxOf(leftProgress(), rightProgress()).coerceIn(0f, 1f)
            val leftBead = leftBeadProgress()
            val rightBead = rightBeadProgress()
            val maxBead = maxOf(leftBead, rightBead).coerceIn(0f, 1f)
            val beadInFlight = (leftBead > 0.005f && leftBead < 0.992f) ||
                (rightBead > 0.005f && rightBead < 0.992f)
            val isCollapsingNow = collapsing()
            val wingDissolve = if (isCollapsingNow) 1f else 1f - smoothStep(0.94f, 1f, settledProgress)
            val beadTailAlpha = if (!isCollapsingNow && beadInFlight) {
                1f - smoothStep(0.84f, 0.995f, maxBead)
            } else {
                0f
            }
            val dissolve = maxOf(wingDissolve, beadTailAlpha)
            val liveWingColor = lerp(wingColor, settledWingColor, smoothStep(0.65f, 0.96f, settledProgress))
            shaderState.setFloatUniform("uOrb", snapshot.orb.x, snapshot.orb.y, snapshot.orb.radius)
            shaderState.setFloatUniform("uWingL", snapshot.leftWing.x, snapshot.leftWing.y, snapshot.leftWing.radius)
            shaderState.setFloatUniform("uWingR", snapshot.rightWing.x, snapshot.rightWing.y, snapshot.rightWing.radius)
            shaderState.setFloatUniform("uBeadL", snapshot.leftBead.x, snapshot.leftBead.y, snapshot.leftBead.radius)
            shaderState.setFloatUniform("uBeadR", snapshot.rightBead.x, snapshot.rightBead.y, snapshot.rightBead.radius)
            shaderState.setFloatUniform("uSmoothK", snapshot.smoothK)
            shaderState.setColorUniform("uOrbColor", orbColor.toArgb())
            shaderState.setColorUniform("uWingColor", liveWingColor.toArgb())
            drawRect(brush = ShaderBrush(shaderState), alpha = dissolve)
        }.onFailure { android.util.Log.w("Metaball", "shader draw failed", it) }
        if (drew.isFailure) return@Canvas
    }
}

/**
 * 液态分离期的取色规则（纯函数，可单测）。
 *
 * 落定后的翼面是深色 `SurfaceAlt`，但**飞行中的液面不能是深色**：OLED 黑底上会糊成一坨，
 * 颈部与断桥全部消失。所以液态阶段用"主球亮色 ←→ 强调色"的亮调，落定后再交给实心翼面。
 */
internal object MetaballLiquidTone {

    /** 液态翼色向强调色靠拢的比例：够"液体"又不至于变成一块霓虹。 */
    private const val ACCENT_MIX = 0.42f

    /** 让液面在 OLED 黑底上自带一点自发光，避免中灰糊死。 */
    private const val SELF_LIGHT = 0.06f

    /**
     * 飞行中的液态翼色。`surfaceAlt`（落定后的深色翼面）只作为语义参照，不参与混合——
     * 混进来就会把整个 blob 拉成黑团（0.0.0.316 的真机缺陷）。
     */
    fun wingTone(orb: Color, accent: Color, surfaceAlt: Color): Color {
        @Suppress("UNUSED_EXPRESSION")
        surfaceAlt
        return lerp(lerp(orb, accent, ACCENT_MIX), Color.White, SELF_LIGHT)
    }

    fun liquidBase(orb: Color, accent: Color, surfaceAlt: Color, wingWeight: Float): Color =
        lerp(orb, wingTone(orb, accent, surfaceAlt), wingWeight.coerceIn(0f, 1f))
}

/**
 * 熔球过渡期的实心面交接规则（与 shader 绘制同一套进度，纯函数可单测）。
 *
 * 飞行中（0.08..0.94）由 shader 全权负责球体与两翼的融合渲染，实心面几乎透明；
 * 落定/收回到位后实心面渐入，避免"液态 blob 里浮着一块死白圆盘"。
 */
internal object WingLiquidMotion {

    fun surfaceAlpha(progress: Float): Float = smoothstep(0.94f, 1f, progress)

    fun iconAlpha(progress: Float): Float = smoothstep(0.62f, 0.80f, progress)

    /** 主球实心面：飞行中降到 0.14，落定与收起时回到 1。 */
    fun solidAlpha(progress: Float): Float {
        val active = smoothstep(0.02f, 0.08f, progress) * (1f - smoothstep(0.94f, 1f, progress))
        return 1f - 0.86f * active
    }

    private fun smoothstep(edge0: Float, edge1: Float, x: Float): Float {
        if (edge1 <= edge0) return if (x >= edge1) 1f else 0f
        val t = ((x - edge0) / (edge1 - edge0)).coerceIn(0f, 1f)
        return t * t * (3f - 2f * t)
    }
}

/** 文件级 smoothstep：绘制阶段算"液面溶解"用。 */
private fun smoothStep(edge0: Float, edge1: Float, x: Float): Float {
    if (edge1 <= edge0) return if (x >= edge1) 1f else 0f
    val t = ((x - edge0) / (edge1 - edge0)).coerceIn(0f, 1f)
    return t * t * (3f - 2f * t)
}
