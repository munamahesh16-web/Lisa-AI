package com.lisa.ai.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.lisa.ai.core.common.PersonalityMode

object LisaColors {
    val DeepNight = Color(0xFF060816)
    val MoonNavy = Color(0xFF0C1026)
    val CardSurface = Color(0xFF141A36)
    val CardElevated = Color(0xFF1B2246)
    val BorderGlow = Color(0xFF2B3566)

    val NeonPurple = Color(0xFF8B5CF6)
    val NeonBlue = Color(0xFF38BDF8)
    val NeonPink = Color(0xFFF472B6)
    val SoftLavender = Color(0xFFC4B5FD)
    val SuccessGreen = Color(0xFF34D399)
    val WarningAmber = Color(0xFFFBBF24)
    val DangerRed = Color(0xFFFB7185)

    val TextPrimary = Color(0xFFF3F4FF)
    val TextSecondary = Color(0xFFA5B0D6)
    val TextMuted = Color(0xFF6B76A0)

    fun forMode(mode: PersonalityMode): Color = when (mode) {
        PersonalityMode.GIRLFRIEND -> NeonPink
        PersonalityMode.ASSISTANT -> NeonPurple
        PersonalityMode.JARVIS -> NeonBlue
    }
}

private val LisaDarkColorScheme = darkColorScheme(
    primary = LisaColors.NeonPurple,
    onPrimary = Color.White,
    secondary = LisaColors.NeonPink,
    onSecondary = Color(0xFF220718),
    tertiary = LisaColors.NeonBlue,
    onTertiary = Color(0xFF031926),
    background = LisaColors.DeepNight,
    onBackground = LisaColors.TextPrimary,
    surface = LisaColors.MoonNavy,
    onSurface = LisaColors.TextPrimary,
    surfaceVariant = LisaColors.CardSurface,
    onSurfaceVariant = LisaColors.TextSecondary,
    outline = LisaColors.BorderGlow,
    error = LisaColors.DangerRed
)

private val LisaTypography = Typography(
    headlineLarge = TextStyle(
        fontSize = 28.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.5).sp,
        color = LisaColors.TextPrimary
    ),
    headlineMedium = TextStyle(
        fontSize = 22.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.2).sp,
        color = LisaColors.TextPrimary
    ),
    titleLarge = TextStyle(
        fontSize = 18.sp,
        fontWeight = FontWeight.SemiBold,
        color = LisaColors.TextPrimary
    ),
    titleMedium = TextStyle(
        fontSize = 15.sp,
        fontWeight = FontWeight.SemiBold,
        color = LisaColors.TextPrimary
    ),
    bodyLarge = TextStyle(
        fontSize = 15.sp,
        lineHeight = 22.sp,
        color = LisaColors.TextPrimary
    ),
    bodyMedium = TextStyle(
        fontSize = 13.5.sp,
        lineHeight = 19.sp,
        color = LisaColors.TextSecondary
    ),
    labelMedium = TextStyle(
        fontSize = 12.sp,
        fontWeight = FontWeight.Medium,
        color = LisaColors.TextSecondary
    ),
    labelSmall = TextStyle(
        fontSize = 10.5.sp,
        fontWeight = FontWeight.Medium,
        color = LisaColors.TextMuted
    )
)

@Composable
fun LisaTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = LisaDarkColorScheme,
        typography = LisaTypography,
        content = content
    )
}
