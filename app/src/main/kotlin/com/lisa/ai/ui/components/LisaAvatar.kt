package com.lisa.ai.ui.components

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
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.lisa.ai.core.common.PersonalityMode
import com.lisa.ai.ui.theme.LisaColors
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * Animated futuristic female AI moon avatar rendered cleanly with Jetpack Compose Canvas.
 * Reacts smoothly to active personality mode, listening RMS level, and speaking state.
 */
@Composable
fun LisaAvatar(
    mode: PersonalityMode,
    isListening: Boolean = false,
    isSpeaking: Boolean = false,
    rmsLevel: Float = 0f,
    size: Dp = 210.dp,
    modifier: Modifier = Modifier
) {
    val accent = LisaColors.forMode(mode)
    val secondaryAccent = when (mode) {
        PersonalityMode.GIRLFRIEND -> LisaColors.NeonPurple
        PersonalityMode.ASSISTANT -> LisaColors.NeonBlue
        PersonalityMode.JARVIS -> LisaColors.NeonPurple
    }

    val infinite = rememberInfiniteTransition(label = "lisa_avatar_anim")
    val breath by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2600, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "breath"
    )
    val orbit by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(14000, easing = LinearEasing), RepeatMode.Restart),
        label = "orbit"
    )
    val blinkCycle by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(4200, easing = LinearEasing), RepeatMode.Restart),
        label = "blink"
    )
    val talkWave by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(420, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "talk"
    )

    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val cx = w / 2f
        val cy = h / 2f
        val r = minOf(w, h) * 0.42f
        val floatY = (breath - 0.5f) * (r * 0.06f)

        val energy = when {
            isSpeaking -> 0.5f + talkWave * 0.5f
            isListening -> 0.3f + rmsLevel * 0.7f
            else -> breath * 0.25f
        }

        // Deep glowing moon aura
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    accent.copy(alpha = 0.38f + energy * 0.22f),
                    secondaryAccent.copy(alpha = 0.16f),
                    Color.Transparent
                ),
                center = Offset(cx, cy),
                radius = r * (1.28f + energy * 0.15f)
            ),
            radius = r * (1.28f + energy * 0.15f),
            center = Offset(cx, cy)
        )

        // Pulsing sound rings when active
        if (isListening || isSpeaking) {
            for (ring in 1..2) {
                val ringScale = 1.02f + ring * 0.11f + energy * 0.09f
                drawCircle(
                    color = accent.copy(alpha = (0.45f / ring) * (0.5f + energy * 0.5f)),
                    radius = r * ringScale,
                    center = Offset(cx, cy),
                    style = Stroke(width = 2.5f)
                )
            }
        }

        // Orbiting crescent & particles
        rotate(degrees = orbit, pivot = Offset(cx, cy)) {
            drawCircle(
                color = accent.copy(alpha = 0.28f),
                radius = r * 1.05f,
                center = Offset(cx, cy),
                style = Stroke(width = 1.8f)
            )
            for (i in 0..5) {
                val angle = Math.toRadians((i * 60).toDouble())
                val px = cx + (r * 1.05f * cos(angle)).toFloat()
                val py = cy + (r * 1.05f * sin(angle)).toFloat()
                drawCircle(
                    color = if (i % 2 == 0) accent else LisaColors.NeonBlue,
                    radius = if (i % 3 == 0) 5.5f else 3.2f,
                    center = Offset(px, py)
                )
            }
        }

        // Moon backdrop disc
        drawCircle(
            brush = Brush.linearGradient(
                colors = listOf(Color(0xFF1A1F47), Color(0xFF0B0E24), Color(0xFF1D1438)),
                start = Offset(cx - r, cy - r),
                end = Offset(cx + r, cy + r)
            ),
            radius = r * 0.88f,
            center = Offset(cx, cy)
        )

        // Stylized female AI silhouette: flowing hair back layer
        val hairPath = Path().apply {
            moveTo(cx - r * 0.48f, cy + floatY + r * 0.55f)
            cubicTo(
                cx - r * 0.62f, cy + floatY - r * 0.1f,
                cx - r * 0.44f, cy + floatY - r * 0.64f,
                cx, cy + floatY - r * 0.60f
            )
            cubicTo(
                cx + r * 0.44f, cy + floatY - r * 0.64f,
                cx + r * 0.62f, cy + floatY - r * 0.1f,
                cx + r * 0.48f, cy + floatY + r * 0.55f
            )
            lineTo(cx + r * 0.25f, cy + floatY + r * 0.45f)
            lineTo(cx - r * 0.25f, cy + floatY + r * 0.45f)
            close()
        }
        drawPath(
            path = hairPath,
            brush = Brush.verticalGradient(
                colors = listOf(accent.copy(alpha = 0.95f), Color(0xFF311B69), Color(0xFF141838))
            )
        )

        // Neck & shoulders
        val shoulders = Path().apply {
            moveTo(cx - r * 0.54f, cy + floatY + r * 0.65f)
            cubicTo(
                cx - r * 0.44f, cy + floatY + r * 0.40f,
                cx - r * 0.18f, cy + floatY + r * 0.36f,
                cx, cy + floatY + r * 0.38f
            )
            cubicTo(
                cx + r * 0.18f, cy + floatY + r * 0.36f,
                cx + r * 0.44f, cy + floatY + r * 0.40f,
                cx + r * 0.54f, cy + floatY + r * 0.65f
            )
            close()
        }
        drawPath(
            path = shoulders,
            brush = Brush.linearGradient(
                colors = listOf(secondaryAccent.copy(alpha = 0.8f), Color(0xFF1E224A))
            )
        )
        // Soft luminous collar accent
        drawArc(
            color = accent.copy(alpha = 0.85f),
            startAngle = 15f,
            sweepAngle = 150f,
            useCenter = false,
            topLeft = Offset(cx - r * 0.20f, cy + floatY + r * 0.34f),
            size = Size(r * 0.40f, r * 0.18f),
            style = Stroke(width = 3.5f, cap = StrokeCap.Round)
        )
        // Neck
        drawRoundRect(
            color = Color(0xFFFFD9C8),
            topLeft = Offset(cx - r * 0.09f, cy + floatY + r * 0.22f),
            size = Size(r * 0.18f, r * 0.20f),
            cornerRadius = CornerRadius(12f, 12f)
        )

        // Face oval
        val faceW = r * 0.64f
        val faceH = r * 0.72f
        drawOval(
            brush = Brush.verticalGradient(
                colors = listOf(Color(0xFFFFE5D9), Color(0xFFF6C6B4))
            ),
            topLeft = Offset(cx - faceW / 2f, cy + floatY - faceH * 0.56f),
            size = Size(faceW, faceH)
        )

        // Hair bangs swooping gracefully
        val bangs = Path().apply {
            moveTo(cx - faceW * 0.56f, cy + floatY - faceH * 0.12f)
            cubicTo(
                cx - faceW * 0.48f, cy + floatY - faceH * 0.78f,
                cx + faceW * 0.48f, cy + floatY - faceH * 0.78f,
                cx + faceW * 0.56f, cy + floatY - faceH * 0.12f
            )
            cubicTo(
                cx + faceW * 0.34f, cy + floatY - faceH * 0.42f,
                cx - faceW * 0.08f, cy + floatY - faceH * 0.30f,
                cx - faceW * 0.56f, cy + floatY - faceH * 0.12f
            )
            close()
        }
        drawPath(
            path = bangs,
            brush = Brush.linearGradient(
                colors = listOf(accent, Color(0xFF4C1D95))
            )
        )

        // Forehead crescent moon gem
        drawCircle(
            color = LisaColors.NeonBlue,
            radius = r * 0.032f,
            center = Offset(cx, cy + floatY - r * 0.24f)
        )

        // Soft blush cheeks
        val blushColor = LisaColors.NeonPink.copy(alpha = if (mode == PersonalityMode.GIRLFRIEND) 0.36f else 0.18f)
        drawOval(
            color = blushColor,
            topLeft = Offset(cx - r * 0.23f, cy + floatY + r * 0.01f),
            size = Size(r * 0.11f, r * 0.055f)
        )
        drawOval(
            color = blushColor,
            topLeft = Offset(cx + r * 0.12f, cy + floatY + r * 0.01f),
            size = Size(r * 0.11f, r * 0.055f)
        )

        // Eyes with periodic blinking
        val isBlinking = blinkCycle > 0.94f
        val eyeY = cy + floatY - r * 0.065f
        val leftEyeX = cx - r * 0.135f
        val rightEyeX = cx + r * 0.135f

        if (isBlinking) {
            listOf(leftEyeX, rightEyeX).forEach { ex ->
                drawLine(
                    color = Color(0xFF281A45),
                    start = Offset(ex - r * 0.055f, eyeY),
                    end = Offset(ex + r * 0.055f, eyeY),
                    strokeWidth = 4f,
                    cap = StrokeCap.Round
                )
            }
        } else {
            listOf(leftEyeX, rightEyeX).forEach { ex ->
                drawCircle(color = Color(0xFF1F163B), radius = r * 0.06f, center = Offset(ex, eyeY))
                drawCircle(color = accent, radius = r * 0.036f, center = Offset(ex, eyeY + r * 0.006f))
                drawCircle(color = Color.White, radius = r * 0.018f, center = Offset(ex - r * 0.016f, eyeY - r * 0.016f))
            }
        }

        // Expressive lips / lip-sync animation
        val mouthY = cy + floatY + r * 0.11f
        if (isSpeaking) {
            val openH = r * (0.04f + abs(sin(talkWave * Math.PI)).toFloat() * 0.055f)
            drawOval(
                color = Color(0xFFD94A7B),
                topLeft = Offset(cx - r * 0.075f, mouthY - openH / 2f),
                size = Size(r * 0.15f, openH)
            )
        } else {
            drawArc(
                color = Color(0xFFD94A7B),
                startAngle = 15f,
                sweepAngle = 150f,
                useCenter = false,
                topLeft = Offset(cx - r * 0.085f, mouthY - r * 0.05f),
                size = Size(r * 0.17f, r * 0.095f),
                style = Stroke(width = 4.2f, cap = StrokeCap.Round)
            )
        }

        // Subtle outer border ring
        drawCircle(
            brush = Brush.sweepGradient(listOf(accent, secondaryAccent, LisaColors.NeonBlue, accent)),
            radius = r * 0.88f,
            center = Offset(cx, cy),
            style = Stroke(width = 3.2f)
        )
    }
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    borderColor: Color = LisaColors.BorderGlow,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val cardModifier = if (onClick != null) {
        modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).clickable(onClick = onClick)
    } else {
        modifier.fillMaxWidth()
    }
    Card(
        modifier = cardModifier,
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = LisaColors.CardSurface.copy(alpha = 0.92f)),
        border = BorderStroke(1.dp, borderColor.copy(alpha = 0.7f))
    ) {
        Column(modifier = Modifier.padding(16.dp), content = content)
    }
}

@Composable
fun PersonalityPillRow(
    activeMode: PersonalityMode,
    onSelect: (PersonalityMode) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        PersonalityMode.entries.forEach { mode ->
            val selected = mode == activeMode
            val accent = LisaColors.forMode(mode)
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { onSelect(mode) },
                shape = RoundedCornerShape(14.dp),
                color = if (selected) accent.copy(alpha = 0.22f) else LisaColors.CardSurface,
                border = BorderStroke(
                    width = if (selected) 1.5.dp else 1.dp,
                    color = if (selected) accent else LisaColors.BorderGlow
                )
            ) {
                Box(
                    modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = mode.badge,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        color = if (selected) accent else LisaColors.TextSecondary,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
fun StatusDotBadge(
    label: String,
    active: Boolean,
    activeColor: Color = LisaColors.SuccessGreen,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = (if (active) activeColor else LisaColors.TextMuted).copy(alpha = 0.14f),
        border = BorderStroke(1.dp, (if (active) activeColor else LisaColors.BorderGlow).copy(alpha = 0.6f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(if (active) activeColor else LisaColors.WarningAmber)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = if (active) LisaColors.TextPrimary else LisaColors.TextSecondary
            )
        }
    }
}
