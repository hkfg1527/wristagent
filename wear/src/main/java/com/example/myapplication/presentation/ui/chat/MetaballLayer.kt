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
    // 翼体只有 Compose 实心翼一个绘制者：翼盘内部一律不画，只保留盘外的液桥与液滴。
    // 旧实现把翼盘也画一遍（白、近满不透明），收回时又被强制常亮 —— 就是"同时出现两套翼"。
    // 翼盘仍参与 smin 融合场，所以颈部还是从主球拉到翼边的同一条液态连接。
    float wingBody = smoothstep(1.0, -1.0, dWings);
    float orbBody = smoothstep(1.0, -1.0, dOrb);
    // 主球盘内的部分不裁：两翼刚起飞时翼盘与主球大面积重叠，裁掉会在球心咬出一个洞
    alpha *= 1.0 - wingBody * (1.0 - orbBody);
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
            // 收回时不再把翼面强制常亮：那会让"正在淡入的实心翼"与"满不透明的液态翼"同框重复。
            // 溶解曲线只认进度，展开与收回同一条（翼体本身已由实心翼独占绘制）。
            val wingDissolve = 1f - smoothStep(0.94f, 1f, settledProgress)
            val beadTailAlpha = if (!isCollapsingNow && beadInFlight) {
                1f - smoothStep(0.84f, 0.995f, maxBead)
            } else {
                0f
            }
            val dissolve = maxOf(wingDissolve, beadTailAlpha)
            // 色调交接收敛到 WingLiquidMotion.wingToneMix：实心翼用同一条曲线，
            // 两处若各写一个 smoothstep，翼面中途就会与液桥"半白半灰"地撞色。
            val liveWingColor = lerp(wingColor, settledWingColor, WingLiquidMotion.wingToneMix(settledProgress))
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

    /**
     * 翼面配色从"飞行中的亮白"过渡到"落定后的深面"的混合比例（0 = 亮白，1 = 深面）。
     *
     * 实心翼（BottomInteractiveBlock.WingSurface）与液桥层（本文件的 liveWingColor）读**同一条**曲线：
     * 旧实现里这条插值只属于 shader，实心翼另走一条 alpha 交叉淡化，两条曲线互相看不见，
     * 于是任何一侧的阈值一改，翼面就与颈部撞色。
     */
    fun wingToneMix(progress: Float): Float = smoothstep(WING_TONE_SETTLE_START, WING_TONE_SETTLE_END, progress)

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

/** 翼面色调交接区间：与旧 shader 一致（0.65 → 0.96），抽出来是为了让实心翼读同一条曲线。 */
private const val WING_TONE_SETTLE_START = 0.65f
private const val WING_TONE_SETTLE_END = 0.96f

/** 文件级 smoothstep：绘制阶段算"液面溶解"用。 */
private fun smoothStep(edge0: Float, edge1: Float, x: Float): Float {
    if (edge1 <= edge0) return if (x >= edge1) 1f else 0f
    val t = ((x - edge0) / (edge1 - edge0)).coerceIn(0f, 1f)
    return t * t * (3f - 2f * t)
}
