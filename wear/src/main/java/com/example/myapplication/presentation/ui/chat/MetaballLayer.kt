package com.example.myapplication.presentation.ui.chat

import android.graphics.RuntimeShader
import android.os.Build
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.toArgb

/**
 * 纯 SDF（无 blur）AGSL `RuntimeShader` 融球连线层。
 *
 * 画在两翼与主键的**下方**，只负责拉丝颈部、断桥卫星珠与主球半径微脉冲；
 * 设备/Robolectric 不支持或编译失败时 `try/catch` 自动静默退化，只画原本的圆形按钮，绝不崩溃。
 */
private const val METABALL_AGSL = """
uniform float3 uOrb;
uniform float3 uWingL;
uniform float3 uWingR;
uniform float3 uBeadL;
uniform float3 uBeadR;
uniform float uSmoothK;
uniform float4 uOrbColor;
uniform float4 uWingColor;
uniform float4 uAccentColor;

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

    float wingWeight = clamp((dOrb - dWings) / max(uSmoothK, 1.0) * 0.5 + 0.5, 0.0, 1.0);
    float4 activeWingTone = mix(uWingColor, uAccentColor, 0.42);
    float4 baseRgb = mix(uOrbColor, activeWingTone, wingWeight * 0.68);

    // 颈部、卫星珠与边缘轮廓提亮液态光泽，确保 OLED 小屏下清晰可见拉丝断桥与回融
    float bridgeHighlight = smoothstep(uSmoothK * 0.90, 0.0, abs(dOrb - dWings));
    float beadHighlight = smoothstep(14.0, 0.0, dBeads);
    float rimGlow = smoothstep(3.8, 0.0, abs(dField)) * 0.36;
    float accentMix = clamp(bridgeHighlight * 0.72 + beadHighlight * 0.88 + rimGlow, 0.0, 0.94);
    float4 highlightTone = mix(uAccentColor, uOrbColor, 0.34);
    float4 rgb = mix(baseRgb, highlightTone, accentMix);

    return half4(rgb.rgb * alpha, rgb.a * alpha);
}
"""

@Composable
internal fun MetaballLayer(
    snapshot: MetaballFieldSnapshot,
    orbColor: Color,
    wingColor: Color,
    accentColor: Color,
    modifier: Modifier = Modifier,
) {
    if (!snapshot.active) return
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return

    val shaderState = remember {
        runCatching { RuntimeShader(METABALL_AGSL) }.getOrNull()
    } ?: return

    Canvas(modifier = modifier.fillMaxSize()) {
        val drew = runCatching {
            shaderState.setFloatUniform("uOrb", snapshot.orb.x, snapshot.orb.y, snapshot.orb.radius)
            shaderState.setFloatUniform("uWingL", snapshot.leftWing.x, snapshot.leftWing.y, snapshot.leftWing.radius)
            shaderState.setFloatUniform("uWingR", snapshot.rightWing.x, snapshot.rightWing.y, snapshot.rightWing.radius)
            shaderState.setFloatUniform("uBeadL", snapshot.leftBead.x, snapshot.leftBead.y, snapshot.leftBead.radius)
            shaderState.setFloatUniform("uBeadR", snapshot.rightBead.x, snapshot.rightBead.y, snapshot.rightBead.radius)
            shaderState.setFloatUniform("uSmoothK", snapshot.smoothK)
            shaderState.setColorUniform("uOrbColor", orbColor.toArgb())
            shaderState.setColorUniform("uWingColor", wingColor.toArgb())
            shaderState.setColorUniform("uAccentColor", accentColor.toArgb())
            drawRect(brush = ShaderBrush(shaderState))
        }
        if (drew.isFailure) return@Canvas
    }
}
