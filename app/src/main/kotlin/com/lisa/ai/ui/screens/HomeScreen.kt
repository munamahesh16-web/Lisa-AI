package com.lisa.ai.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.lisa.ai.core.common.LisaSettings
import com.lisa.ai.core.common.PersonalityMode
import com.lisa.ai.core.voice.VoiceUiState
import com.lisa.ai.ui.components.GlassCard
import com.lisa.ai.ui.components.LisaAvatar
import com.lisa.ai.ui.components.PersonalityPillRow
import com.lisa.ai.ui.components.StatusDotBadge
import com.lisa.ai.ui.theme.LisaColors

@Composable
fun HomeScreen(
    activeMode: PersonalityMode,
    settings: LisaSettings,
    voiceState: VoiceUiState,
    accessibilityConnected: Boolean,
    memoryCount: Int,
    pendingTaskCount: Int,
    onSelectMode: (PersonalityMode) -> Unit,
    onOpenChat: () -> Unit,
    onOpenVoice: () -> Unit,
    onOpenTools: (String?) -> Unit,
    onOpenMemory: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val accent = LisaColors.forMode(activeMode)
    val greeting = when (activeMode) {
        PersonalityMode.GIRLFRIEND -> "Hey ${settings.nickname}, missed you! How is your heart today?"
        PersonalityMode.ASSISTANT -> "Ready to plan, write, research, or organize, ${settings.nickname}."
        PersonalityMode.JARVIS -> "Systems ready, ${settings.nickname}. Speak or tap a phone command."
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF0E1130), LisaColors.DeepNight, Color(0xFF08091A))
                )
            ),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "LISA AI",
                        style = MaterialTheme.typography.headlineMedium,
                        color = LisaColors.TextPrimary
                    )
                    Text(
                        text = activeMode.displayName + " • Gemini",
                        style = MaterialTheme.typography.labelMedium,
                        color = accent
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatusDotBadge(
                        label = if (settings.hasApiKey) "Gemini" else "No Key",
                        active = settings.hasApiKey,
                        activeColor = LisaColors.SuccessGreen,
                        modifier = Modifier.clickable { onOpenSettings() }
                    )
                    StatusDotBadge(
                        label = if (accessibilityConnected) "Jarvis" else "Setup",
                        active = accessibilityConnected,
                        activeColor = LisaColors.NeonBlue,
                        modifier = Modifier.clickable { onOpenSettings() }
                    )
                }
            }
        }

        // Animated Moon AI Avatar Hero
        item {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                LisaAvatar(
                    mode = activeMode,
                    isListening = voiceState.isListening,
                    isSpeaking = voiceState.isSpeaking,
                    rmsLevel = voiceState.rmsLevel,
                    size = 215.dp
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = greeting,
                    style = MaterialTheme.typography.bodyLarge,
                    color = LisaColors.TextPrimary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 12.dp)
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = activeMode.subtitle,
                    style = MaterialTheme.typography.labelMedium,
                    color = LisaColors.TextSecondary,
                    textAlign = TextAlign.Center
                )
            }
        }

        // Personality Switcher
        item {
            PersonalityPillRow(
                activeMode = activeMode,
                onSelect = onSelectMode
            )
        }

        // Primary Voice & Chat CTA Row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Button(
                    onClick = onOpenVoice,
                    modifier = Modifier.weight(1f).height(54.dp),
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = accent)
                ) {
                    Icon(Icons.Rounded.Mic, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Talk to Lisa", fontWeight = FontWeight.Bold)
                }
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .height(54.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .clickable { onOpenChat() },
                    shape = RoundedCornerShape(18.dp),
                    color = LisaColors.CardElevated,
                    border = BorderStroke(1.dp, LisaColors.BorderGlow)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(Icons.Rounded.ChatBubbleOutline, contentDescription = null, tint = LisaColors.NeonBlue)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("AI Chat", color = LisaColors.TextPrimary, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        // Quick Setup Warning if Gemini Key missing
        if (!settings.hasApiKey) {
            item {
                GlassCard(
                    borderColor = LisaColors.WarningAmber.copy(alpha = 0.7f),
                    onClick = onOpenSettings
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = LisaColors.WarningAmber)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Connect Google Gemini", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "Tap to enter your API key (encrypted with Android Keystore).",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                        Icon(Icons.Rounded.Settings, contentDescription = null, tint = LisaColors.WarningAmber)
                    }
                }
            }
        }

        // Quick Actions Grid
        item {
            Text("Quick Launch", style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                QuickTile("Coding Studio", "Kotlin, Py, Web", Icons.Rounded.Code, LisaColors.NeonPurple, Modifier.weight(1f)) {
                    onOpenTools("CODING")
                }
                QuickTile("Music & YT", "Play & control", Icons.Rounded.MusicNote, LisaColors.NeonPink, Modifier.weight(1f)) {
                    onOpenTools("MUSIC")
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                QuickTile("Jarvis Control", "Apps & screen", Icons.Rounded.PhoneAndroid, LisaColors.NeonBlue, Modifier.weight(1f)) {
                    onOpenTools("JARVIS")
                }
                QuickTile("Weather", "Live forecast", Icons.Rounded.WbSunny, LisaColors.WarningAmber, Modifier.weight(1f)) {
                    onOpenTools("WEATHER")
                }
            }
        }

        // Memory & Tasks Overview
        item {
            GlassCard(onClick = onOpenMemory) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(LisaColors.NeonPurple.copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Psychology, contentDescription = null, tint = LisaColors.SoftLavender)
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text("Personal Memory & Tasks", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "$memoryCount saved memories • $pendingTaskCount open tasks",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                    Text(
                        if (settings.memoryEnabled) "ON" else "OFF",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (settings.memoryEnabled) LisaColors.SuccessGreen else LisaColors.TextMuted,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        item { Spacer(modifier = Modifier.height(8.dp)) }
    }
}

@Composable
private fun QuickTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    color: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    GlassCard(modifier = modifier, borderColor = color.copy(alpha = 0.45f), onClick = onClick) {
        Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(26.dp))
        Spacer(modifier = Modifier.height(8.dp))
        Text(title, style = MaterialTheme.typography.titleMedium, maxLines = 1)
        Text(subtitle, style = MaterialTheme.typography.labelSmall, color = LisaColors.TextSecondary)
    }
}
