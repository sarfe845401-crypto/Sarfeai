package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.PendingAction
import com.example.data.VoiceState
import com.example.ui.theme.AmberWarn
import com.example.ui.theme.CoralStop
import com.example.ui.theme.DeepElectricBlue
import com.example.ui.theme.DeepViolet
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldOnline
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceElevated
import kotlin.math.PI
import kotlin.math.sin

@Composable
fun SarfeOrb(
    voiceState: VoiceState,
    rmsLevel: Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 210.dp
) {
    val infinite = rememberInfiniteTransition(label = "sarfe_orb")
    val pulse by infinite.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = when (voiceState) {
                    VoiceState.LISTENING -> 650
                    VoiceState.THINKING -> 800
                    VoiceState.SPEAKING -> 550
                    else -> 2200
                },
                easing = FastOutSlowInEasing
            ),
            repeatMode = RepeatMode.Reverse
        ),
        label = "orb_pulse"
    )
    val rotation by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = when (voiceState) {
                    VoiceState.THINKING -> 2600
                    VoiceState.LISTENING -> 4200
                    VoiceState.SPEAKING -> 3200
                    else -> 12000
                },
                easing = LinearEasing
            )
        ),
        label = "orb_rotation"
    )

    val primaryGlow = when (voiceState) {
        VoiceState.LISTENING -> EmeraldOnline
        VoiceState.THINKING -> NeonViolet
        VoiceState.SPEAKING -> ElectricBlue
        VoiceState.ERROR -> CoralStop
        VoiceState.IDLE -> ElectricBlue
    }
    val secondaryGlow = when (voiceState) {
        VoiceState.LISTENING -> ElectricBlue
        VoiceState.THINKING -> DeepElectricBlue
        VoiceState.SPEAKING -> NeonViolet
        VoiceState.ERROR -> AmberWarn
        VoiceState.IDLE -> DeepViolet
    }

    val rmsBoost = (rmsLevel * 0.22f).coerceIn(0f, 0.22f)
    val interactionSource = remember { MutableInteractionSource() }

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .semantics {
                contentDescription = when (voiceState) {
                    VoiceState.LISTENING -> "Listening. Tap to stop."
                    VoiceState.SPEAKING -> "Sarfe AI is speaking. Tap to interrupt."
                    VoiceState.THINKING -> "Sarfe AI is thinking."
                    else -> "Tap to speak to Sarfe AI."
                }
            }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(this.size.width / 2f, this.size.height / 2f)
            val baseRadius = this.size.minDimension / 2f

            // Outer ambient halo
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        primaryGlow.copy(alpha = 0.28f + rmsBoost * 0.5f),
                        secondaryGlow.copy(alpha = 0.14f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = baseRadius * (pulse + rmsBoost).coerceAtMost(1.0f)
                ),
                radius = baseRadius,
                center = center
            )

            // Rotating orbital energy ring 1
            rotate(degrees = rotation, pivot = center) {
                val r = baseRadius * 0.78f
                drawArc(
                    brush = Brush.sweepGradient(
                        listOf(Color.Transparent, primaryGlow.copy(alpha = 0.85f), secondaryGlow, Color.Transparent),
                        center = center
                    ),
                    startAngle = 0f,
                    sweepAngle = 210f,
                    useCenter = false,
                    topLeft = Offset(center.x - r, center.y - r),
                    size = Size(r * 2f, r * 2f),
                    style = Stroke(width = 3.5.dp.toPx(), cap = StrokeCap.Round)
                )
            }

            // Counter-rotating orbital ring 2
            rotate(degrees = -rotation * 1.4f, pivot = center) {
                val r = baseRadius * 0.68f
                drawArc(
                    brush = Brush.sweepGradient(
                        listOf(Color.Transparent, secondaryGlow.copy(alpha = 0.75f), Color.White.copy(alpha = 0.6f), Color.Transparent),
                        center = center
                    ),
                    startAngle = 120f,
                    sweepAngle = 150f,
                    useCenter = false,
                    topLeft = Offset(center.x - r, center.y - r),
                    size = Size(r * 2f, r * 2f),
                    style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
                )
            }

            // Sculpted glass core sphere
            val coreRadius = baseRadius * (0.50f * (0.95f + (pulse - 0.92f) * 0.5f) + rmsBoost * 0.25f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.92f),
                        primaryGlow.copy(alpha = 0.95f),
                        secondaryGlow.copy(alpha = 0.85f),
                        Color(0xFF0A1024)
                    ),
                    center = Offset(center.x - coreRadius * 0.28f, center.y - coreRadius * 0.30f),
                    radius = coreRadius * 1.35f
                ),
                radius = coreRadius,
                center = center
            )

            // Crisp specular rim
            drawCircle(
                color = Color.White.copy(alpha = 0.28f),
                radius = coreRadius,
                center = center,
                style = Stroke(width = 1.2.dp.toPx())
            )
        }

        val centerIcon = when (voiceState) {
            VoiceState.LISTENING -> Icons.Rounded.GraphicEq
            VoiceState.SPEAKING -> Icons.Rounded.GraphicEq
            VoiceState.THINKING -> Icons.Rounded.AutoAwesome
            VoiceState.ERROR -> Icons.Rounded.Warning
            VoiceState.IDLE -> Icons.Rounded.Mic
        }
        Icon(
            imageVector = centerIcon,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(34.dp)
        )
    }
}

@Composable
fun VoiceWaveform(
    active: Boolean,
    rmsLevel: Float,
    color: Color = ElectricBlue,
    modifier: Modifier = Modifier
) {
    val infinite = rememberInfiniteTransition(label = "waveform")
    val phase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = LinearEasing)
        ),
        label = "wave_phase"
    )

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(32.dp)
    ) {
        val barCount = 28
        val spacing = size.width / barCount
        val barWidth = (spacing * 0.45f).coerceAtLeast(3.dp.toPx())
        val midY = size.height / 2f

        for (i in 0 until barCount) {
            val wave = sin(phase + i * 0.48f).let { (it + 1f) / 2f }
            val envelope = sin((i.toFloat() / (barCount - 1)) * PI).toFloat()
            val amp = if (active) {
                (0.22f + wave * (0.45f + rmsLevel * 0.35f)) * envelope
            } else {
                (0.10f + wave * 0.08f) * envelope
            }
            val barH = (amp * size.height).coerceAtLeast(3.dp.toPx())
            val x = i * spacing + spacing / 2f - barWidth / 2f
            drawRoundRect(
                brush = Brush.verticalGradient(
                    listOf(color.copy(alpha = 0.9f), NeonViolet.copy(alpha = 0.7f))
                ),
                topLeft = Offset(x, midY - barH / 2f),
                size = Size(barWidth, barH),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(barWidth / 2f, barWidth / 2f)
            )
        }
    }
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    borderColor: Color = ObsidianBorder,
    accentGradient: Boolean = false,
    content: @Composable ColumnScope.() -> Unit
) {
    val bgBrush = if (accentGradient) {
        Brush.linearGradient(
            listOf(
                ObsidianSurfaceElevated.copy(alpha = 0.94f),
                Color(0xFF151936).copy(alpha = 0.92f)
            )
        )
    } else {
        Brush.linearGradient(
            listOf(
                ObsidianSurface.copy(alpha = 0.92f),
                ObsidianSurfaceElevated.copy(alpha = 0.80f)
            )
        )
    }
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        color = Color.Transparent,
        border = BorderStroke(1.dp, borderColor.copy(alpha = 0.8f)),
        tonalElevation = 0.dp
    ) {
        Column(
            modifier = Modifier
                .background(bgBrush)
                .padding(16.dp),
            content = content
        )
    }
}

@Composable
fun StatusPill(
    label: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = color.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.45f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(color)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = color,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
fun ActionConfirmationDialog(
    action: PendingAction,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianSurfaceElevated,
        icon = {
            Icon(
                imageVector = Icons.Rounded.Security,
                contentDescription = null,
                tint = ElectricBlue
            )
        },
        title = {
            Text(
                text = action.title,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = action.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (action.target.isNotBlank() || action.phoneNumber.isNotBlank()) {
                    GlassCard(borderColor = ElectricBlue.copy(alpha = 0.4f)) {
                        if (action.target.isNotBlank()) {
                            Text(
                                text = "Target: ${action.target}",
                                style = MaterialTheme.typography.titleSmall,
                                color = ElectricBlue
                            )
                        }
                        if (action.phoneNumber.isNotBlank()) {
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "Number: ${action.phoneNumber}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        if (action.message.isNotBlank()) {
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = action.message,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue)
            ) {
                Text("Confirm & Proceed")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
fun PermissionRationaleDialog(
    title: String,
    reason: String,
    onAllow: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianSurfaceElevated,
        icon = { Icon(Icons.Rounded.Security, contentDescription = null, tint = NeonViolet) },
        title = { Text(title, style = MaterialTheme.typography.titleLarge) },
        text = { Text(reason, style = MaterialTheme.typography.bodyMedium) },
        confirmButton = {
            Button(onClick = onAllow) {
                Text("Grant Permission")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Not Now")
            }
        }
    )
}
