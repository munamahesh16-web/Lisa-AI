package com.lisa.ai.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.lisa.ai.core.common.LanguagePref
import com.lisa.ai.core.common.LisaSettings
import com.lisa.ai.core.common.PersonalityMode
import com.lisa.ai.core.voice.VoiceUiState
import com.lisa.ai.ui.components.GlassCard
import com.lisa.ai.ui.components.LisaAvatar
import com.lisa.ai.ui.components.PersonalityPillRow
import com.lisa.ai.ui.theme.LisaColors

@Composable
fun VoiceScreen(
    activeMode: PersonalityMode,
    settings: LisaSettings,
    voiceState: VoiceUiState,
    latestReply: String,
    isThinking: Boolean,
    onSelectMode: (PersonalityMode) -> Unit,
    onStartListening: () -> Unit,
    onStopListening: () -> Unit,
    onStopSpeaking: () -> Unit,
    onUpdateLanguage: (LanguagePref) -> Unit,
    onUpdateVoiceParams: (String, Float, Float, Boolean) -> Unit
) {
    val context = LocalContext.current
    val accent = LisaColors.forMode(activeMode)
    var hasMicPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                PackageManager.PERMISSION_GRANTED
        )
    }

    val micLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        hasMicPermission = granted
        if (granted) onStartListening()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(accent.copy(alpha = 0.16f), LisaColors.DeepNight, LisaColors.DeepNight)
                )
            )
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("Voice Assistant", style = MaterialTheme.typography.headlineMedium)
        PersonalityPillRow(activeMode = activeMode, onSelect = onSelectMode)

        LisaAvatar(
            mode = activeMode,
            isListening = voiceState.isListening,
            isSpeaking = voiceState.isSpeaking,
            rmsLevel = voiceState.rmsLevel,
            size = 225.dp
        )

        Text(
            text = when {
                isThinking -> "Lisa is thinking..."
                voiceState.isListening -> voiceState.partialTranscript.ifBlank { "Listening..." }
                voiceState.isSpeaking -> "Speaking reply..."
                else -> voiceState.statusText
            },
            style = MaterialTheme.typography.titleMedium,
            color = accent,
            textAlign = TextAlign.Center
        )

        if (!voiceState.errorText.isNullOrBlank()) {
            Text(
                text = voiceState.errorText!!,
                style = MaterialTheme.typography.bodyMedium,
                color = LisaColors.DangerRed,
                textAlign = TextAlign.Center
            )
        }

        // Big glowing mic / interrupt orb
        Row(
            horizontalArrangement = Arrangement.spacedBy(18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(84.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            if (voiceState.isListening) listOf(LisaColors.DangerRed, LisaColors.NeonPink)
                            else listOf(accent, LisaColors.NeonPurple)
                        )
                    )
                    .clickable {
                        when {
                            voiceState.isListening -> onStopListening()
                            voiceState.isSpeaking -> onStopSpeaking()
                            !hasMicPermission -> micLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            else -> onStartListening()
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (voiceState.isListening || voiceState.isSpeaking) Icons.Rounded.Stop else Icons.Rounded.Mic,
                    contentDescription = "Microphone",
                    tint = LisaColors.DeepNight,
                    modifier = Modifier.size(38.dp)
                )
            }
        }

        if (voiceState.lastFinalTranscript.isNotBlank() || latestReply.isNotBlank()) {
            GlassCard {
                if (voiceState.lastFinalTranscript.isNotBlank()) {
                    Text("You said:", style = MaterialTheme.typography.labelSmall, color = LisaColors.NeonBlue)
                    Text(voiceState.lastFinalTranscript, style = MaterialTheme.typography.bodyMedium, color = LisaColors.TextPrimary)
                    Spacer(modifier = Modifier.height(8.dp))
                }
                if (latestReply.isNotBlank()) {
                    Text("Lisa replied:", style = MaterialTheme.typography.labelSmall, color = accent)
                    Text(latestReply, style = MaterialTheme.typography.bodyMedium, color = LisaColors.TextPrimary)
                }
            }
        }

        // Language chips
        GlassCard {
            Text("Voice Language", style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                LanguagePref.entries.forEach { lang ->
                    FilterChip(
                        selected = settings.language == lang,
                        onClick = { onUpdateLanguage(lang) },
                        label = { Text(lang.code.uppercase(), maxLines = 1) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = accent.copy(alpha = 0.25f),
                            selectedLabelColor = accent
                        )
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Continuous Conversation", style = MaterialTheme.typography.bodyLarge)
                    Text("Automatically listen again after Lisa finishes speaking", style = MaterialTheme.typography.labelSmall)
                }
                Switch(
                    checked = settings.continuousVoiceMode,
                    onCheckedChange = { onUpdateVoiceParams(settings.voiceName, settings.speechRate, settings.speechPitch, it) }
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text("Speaking Speed: ${String.format(java.util.Locale.US, "%.2fx", settings.speechRate)}", style = MaterialTheme.typography.labelMedium)
            Slider(
                value = settings.speechRate,
                onValueChange = { onUpdateVoiceParams(settings.voiceName, it, settings.speechPitch, settings.continuousVoiceMode) },
                valueRange = 0.6f..1.6f
            )
            Text(
                "Tip: Select a specific installed female voice in Settings → Voice & Audio. Wake-word listening runs while foreground UI is open to honor Android microphone privacy rules.",
                style = MaterialTheme.typography.labelSmall,
                color = LisaColors.TextMuted
            )
        }
    }
}
