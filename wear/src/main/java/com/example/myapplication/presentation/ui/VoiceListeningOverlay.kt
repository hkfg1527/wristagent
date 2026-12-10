package com.example.myapplication.presentation.ui

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.wear.compose.material3.ButtonDefaults
import androidx.wear.compose.material3.FilledTonalButton
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.Text
import com.example.myapplication.R
import com.example.myapplication.presentation.ui.settings.LocalAnimationsEnabled
import com.example.myapplication.presentation.ui.theme.Wear
import com.example.myapplication.presentation.ui.theme.WearMaterialTheme

/**
 * 语音倾听悬浮层（Material You 渐变脉冲环 + 柔波涟漪，遵守动画总开关）。
 */
@Composable
fun VoiceListeningOverlay(
    onCancel: () -> Unit
) {
    val animationsEnabled = LocalAnimationsEnabled.current
    val waveScale: Float
    val ringAlpha: Float
    val secondaryPhase: Float
    if (animationsEnabled) {
        val infiniteTransition = rememberInfiniteTransition(label = "voicePulse")
        waveScale = infiniteTransition.animateFloat(
            initialValue = 0.88f,
            targetValue = 1.24f,
            animationSpec = infiniteRepeatable(
                animation = tween(720, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "waveScale"
        ).value
        ringAlpha = infiniteTransition.animateFloat(
            initialValue = 0.52f,
            targetValue = 0.14f,
            animationSpec = infiniteRepeatable(
                animation = tween(720, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "ringAlpha"
        ).value
        secondaryPhase = infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(1400, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "secondaryPhase"
        ).value
    } else {
        waveScale = 1f
        ringAlpha = 0.36f
        secondaryPhase = 0f
    }

    val cancelLabel = stringResource(R.string.ui_listening_cancel)
    WearMaterialTheme {
        val primary = MaterialTheme.colorScheme.primary
        val tertiary = MaterialTheme.colorScheme.tertiary
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Wear.Palette.Bg.copy(alpha = 0.94f))
                .clickable(onClickLabel = cancelLabel, onClick = onCancel),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(Wear.Space.Sm)
            ) {
                Box(
                    modifier = Modifier.size(84.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val baseRadius = size.minDimension / 2f
                        // Material You 径向渐变柔晕，随说话节拍轻微呼吸
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    primary.copy(alpha = 0.24f * ringAlpha * 1.4f),
                                    tertiary.copy(alpha = 0.10f),
                                    Color.Transparent
                                ),
                                center = center,
                                radius = baseRadius * waveScale
                            ),
                            radius = baseRadius * waveScale
                        )
                        // 主脉冲环 + 次波纹平滑扩展淡出
                        drawCircle(
                            color = primary.copy(alpha = ringAlpha),
                            radius = baseRadius * 0.72f * waveScale,
                            style = Stroke(width = 1.8.dp.toPx())
                        )
                        if (animationsEnabled) {
                            val outerRadius = baseRadius * (0.64f + 0.36f * secondaryPhase)
                            val outerAlpha = (1f - secondaryPhase) * 0.34f
                            drawCircle(
                                brush = Brush.linearGradient(
                                    colors = listOf(primary.copy(alpha = outerAlpha), tertiary.copy(alpha = outerAlpha)),
                                    start = Offset.Zero,
                                    end = Offset(size.width, size.height)
                                ),
                                radius = outerRadius,
                                style = Stroke(width = 1.4.dp.toPx())
                            )
                        }
                    }

                    // 核心麦克风圆球（渐变与动态声波波形）
                    Box(
                        modifier = Modifier
                            .size(50.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(primary, tertiary)
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        MinimalistSoundwaveIcon(
                            tint = MaterialTheme.colorScheme.onPrimary,
                            isRecording = true,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                Text(
                    text = stringResource(R.string.ui_listening),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1
                )

                Text(
                    text = stringResource(R.string.ui_listening_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )

                FilledTonalButton(
                    onClick = onCancel,
                    shape = CircleShape,
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer,
                        contentColor = MaterialTheme.colorScheme.onErrorContainer
                    ),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                    modifier = Modifier
                        .padding(top = Wear.Space.Xs)
                        .heightIn(min = Wear.Size.Touch)
                ) {
                    Text(
                        text = stringResource(R.string.ui_common_cancel),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        maxLines = 1
                    )
                }
            }
        }
    }
}
