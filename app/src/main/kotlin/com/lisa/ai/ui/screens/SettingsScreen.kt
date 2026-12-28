package com.lisa.ai.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.lisa.ai.core.common.ConnectionTestResult
import com.lisa.ai.core.common.GeminiModelInfo
import com.lisa.ai.core.common.LanguagePref
import com.lisa.ai.core.common.LisaSettings
import com.lisa.ai.core.common.PersonalityMode
import com.lisa.ai.core.common.SecurityLevel
import com.lisa.ai.core.voice.VoiceUiState
import com.lisa.ai.ui.components.GlassCard
import com.lisa.ai.ui.components.PersonalityPillRow
import com.lisa.ai.ui.components.StatusDotBadge
import com.lisa.ai.ui.theme.LisaColors

@Composable
fun SettingsScreen(
    settings: LisaSettings,
    maskedApiKey: String,
    connectionResult: ConnectionTestResult?,
    isTestingConnection: Boolean,
    availableModels: List<GeminiModelInfo>,
    isLoadingModels: Boolean,
    voiceState: VoiceUiState,
    accessibilityConnected: Boolean,
    onSaveApiKey: (String) -> Unit,
    onTestConnection: () -> Unit,
    onRefreshModels: () -> Unit,
    onSelectModel: (String) -> Unit,
    onSelectPersonality: (PersonalityMode) -> Unit,
    onToggleAutoSwitch: (Boolean) -> Unit,
    onUpdateNickname: (String) -> Unit,
    onUpdateLanguage: (LanguagePref) -> Unit,
    onUpdateCustomPrompt: (String) -> Unit,
    onUpdateModelParams: (Float, Int) -> Unit,
    onToggleMemory: (Boolean) -> Unit,
    onUpdateVoice: (String, Float, Float, Boolean) -> Unit,
    onRefreshVoices: () -> Unit,
    onUpdateSecurityLevel: (SecurityLevel) -> Unit,
    onSavePin: (String) -> Unit,
    onClearPin: () -> Unit,
    onSaveVoiceProfile: (String) -> Unit,
    onToggleBgNotifications: (Boolean) -> Unit,
    onOpenAccessibilitySettings: () -> Unit,
    onOpenAppSettings: () -> Unit
) {
    var apiKeyInput by remember { mutableStateOf("") }
    var showKey by remember { mutableStateOf(false) }
    var nicknameInput by remember(settings.nickname) { mutableStateOf(settings.nickname) }
    var promptInput by remember(settings.customSystemPrompt) { mutableStateOf(settings.customSystemPrompt) }
    var pinInput by remember { mutableStateOf("") }
    var voiceProfileInput by remember(settings.voiceProfileLabel) { mutableStateOf(settings.voiceProfileLabel) }

    val notifPermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    val micPermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(LisaColors.DeepNight),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text("Settings", style = MaterialTheme.typography.headlineMedium)
            Text("Gemini AI Brain, Personalities, Voice, Permissions & Security", style = MaterialTheme.typography.bodyMedium)
        }

        // 1. Gemini API Brain
        item {
            GlassCard(borderColor = LisaColors.NeonPurple.copy(alpha = 0.7f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Key, contentDescription = null, tint = LisaColors.NeonPurple)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Google Gemini API", style = MaterialTheme.typography.titleLarge)
                    }
                    StatusDotBadge(
                        label = if (settings.hasApiKey) "Saved" else "Missing",
                        active = settings.hasApiKey
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text("Current key: $maskedApiKey", style = MaterialTheme.typography.labelMedium, color = LisaColors.SoftLavender)
                Text(
                    "Encrypted locally with Android Keystore (AES-256-GCM). For public production builds, route requests through your own backend proxy instead of shipping keys in client APKs.",
                    style = MaterialTheme.typography.labelSmall,
                    color = LisaColors.TextMuted
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = apiKeyInput,
                    onValueChange = { apiKeyInput = it },
                    label = { Text("Paste Gemini API Key (AIza...)") },
                    visualTransformation = if (showKey) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { showKey = !showKey }) {
                            Icon(if (showKey) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility, contentDescription = "Toggle visibility")
                        }
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            onSaveApiKey(apiKeyInput)
                            apiKeyInput = ""
                        },
                        enabled = apiKeyInput.isNotBlank(),
                        modifier = Modifier.weight(1f)
                    ) { Text("Save Key") }
                    OutlinedButton(
                        onClick = onTestConnection,
                        enabled = settings.hasApiKey && !isTestingConnection,
                        modifier = Modifier.weight(1f)
                    ) {
                        if (isTestingConnection) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        } else {
                            Text("Test API")
                        }
                    }
                }
                if (settings.hasApiKey) {
                    TextButton(onClick = { onSaveApiKey("") }) {
                        Text("Remove saved API key", color = LisaColors.DangerRed)
                    }
                }
                if (connectionResult != null) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = (if (connectionResult.success) LisaColors.SuccessGreen else LisaColors.DangerRed).copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, if (connectionResult.success) LisaColors.SuccessGreen else LisaColors.DangerRed),
                        modifier = Modifier.fillMaxWidth().padding(top = 6.dp)
                    ) {
                        Text(
                            text = connectionResult.message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (connectionResult.success) LisaColors.SuccessGreen else LisaColors.DangerRed,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Gemini Model", style = MaterialTheme.typography.titleMedium)
                    OutlinedButton(onClick = onRefreshModels, enabled = settings.hasApiKey && !isLoadingModels) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(if (isLoadingModels) "Loading..." else "Refresh")
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    availableModels.take(20).forEach { model ->
                        val selected = model.id == settings.selectedModel
                        Surface(
                            modifier = Modifier.fillMaxWidth().clickable { onSelectModel(model.id) },
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) LisaColors.NeonPurple.copy(alpha = 0.22f) else LisaColors.CardElevated,
                            border = BorderStroke(1.dp, if (selected) LisaColors.NeonPurple else LisaColors.BorderGlow)
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(model.displayName, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
                                    Text(model.id, style = MaterialTheme.typography.labelSmall, color = LisaColors.TextSecondary)
                                }
                                if (selected) Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = LisaColors.NeonPurple)
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                Text("Temperature: ${String.format(java.util.Locale.US, "%.2f", settings.temperature)}", style = MaterialTheme.typography.labelMedium)
                Slider(
                    value = settings.temperature,
                    onValueChange = { onUpdateModelParams(it, settings.maxOutputTokens) },
                    valueRange = 0f..1.4f
                )
                Text("Max output tokens: ${settings.maxOutputTokens}", style = MaterialTheme.typography.labelMedium)
                Slider(
                    value = settings.maxOutputTokens.toFloat(),
                    onValueChange = { onUpdateModelParams(settings.temperature, it.toInt()) },
                    valueRange = 256f..4096f
                )
                OutlinedTextField(
                    value = promptInput,
                    onValueChange = { promptInput = it },
                    label = { Text("Custom System Prompt (optional)") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(6.dp))
                OutlinedButton(onClick = { onUpdateCustomPrompt(promptInput) }) {
                    Text("Save Custom Prompt")
                }
            }
        }

        // 2. Personality & Language
        item {
            GlassCard {
                Text("Personality & Language", style = MaterialTheme.typography.titleLarge)
                Spacer(modifier = Modifier.height(8.dp))
                PersonalityPillRow(activeMode = settings.defaultPersonality, onSelect = onSelectPersonality)
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Automatic Personality Switching", style = MaterialTheme.typography.bodyLarge)
                        Text("Switch between Girlfriend, Assistant, and Jarvis based on context", style = MaterialTheme.typography.labelSmall)
                    }
                    Switch(checked = settings.autoSwitchPersonality, onCheckedChange = onToggleAutoSwitch)
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = nicknameInput,
                        onValueChange = { nicknameInput = it },
                        label = { Text("Your Nickname") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Button(onClick = { onUpdateNickname(nicknameInput) }) { Text("Save") }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Text("Preferred Language", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    LanguagePref.entries.forEach { lang ->
                        FilterChip(
                            selected = settings.language == lang,
                            onClick = { onUpdateLanguage(lang) },
                            label = { Text(lang.code.uppercase()) },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = LisaColors.NeonPink.copy(alpha = 0.25f))
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Use Saved Memories", style = MaterialTheme.typography.bodyLarge)
                    Switch(checked = settings.memoryEnabled, onCheckedChange = onToggleMemory)
                }
            }
        }

        // 3. Voice & Audio
        item {
            GlassCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Voice & Audio", style = MaterialTheme.typography.titleLarge)
                    TextButton(onClick = onRefreshVoices) { Text("Refresh voices") }
                }
                Text("Speaking Speed: ${String.format(java.util.Locale.US, "%.2fx", settings.speechRate)}", style = MaterialTheme.typography.labelMedium)
                Slider(
                    value = settings.speechRate,
                    onValueChange = { onUpdateVoice(settings.voiceName, it, settings.speechPitch, settings.continuousVoiceMode) },
                    valueRange = 0.5f..1.8f
                )
                Text("Voice Pitch: ${String.format(java.util.Locale.US, "%.2f", settings.speechPitch)}", style = MaterialTheme.typography.labelMedium)
                Slider(
                    value = settings.speechPitch,
                    onValueChange = { onUpdateVoice(settings.voiceName, settings.speechRate, it, settings.continuousVoiceMode) },
                    valueRange = 0.7f..1.5f
                )
                Text("Installed TTS Voices (EN / HI / OR)", style = MaterialTheme.typography.labelMedium)
                Spacer(modifier = Modifier.height(4.dp))
                if (voiceState.availableVoices.isEmpty()) {
                    Text("No device TTS voices listed yet. Install Google Speech Services voice packs for Hindi/Odia.", style = MaterialTheme.typography.labelSmall)
                } else {
                    voiceState.availableVoices.take(6).forEach { voice ->
                        val selected = voice.name == settings.voiceName
                        Surface(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp).clickable {
                                onUpdateVoice(voice.name, settings.speechRate, settings.speechPitch, settings.continuousVoiceMode)
                            },
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) LisaColors.NeonBlue.copy(alpha = 0.2f) else LisaColors.CardElevated,
                            border = BorderStroke(1.dp, if (selected) LisaColors.NeonBlue else LisaColors.BorderGlow)
                        ) {
                            Text(
                                text = (if (voice.isFemaleHint) "★ " else "") + voice.displayLabel,
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (selected) LisaColors.NeonBlue else LisaColors.TextPrimary,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                }
            }
        }

        // 4. Permissions & Background Tasks
        item {
            GlassCard {
                Text("Permissions & System", style = MaterialTheme.typography.titleLarge)
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Rounded.AccessibilityNew, contentDescription = null, tint = LisaColors.NeonBlue)
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text("Accessibility Service", style = MaterialTheme.typography.titleMedium)
                            Text(
                                if (accessibilityConnected) "Enabled for user-approved Jarvis actions" else "Disabled (needed for scroll/read/tap/Home/Back)",
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    }
                    OutlinedButton(onClick = onOpenAccessibilitySettings) {
                        Text(if (accessibilityConnected) "Manage" else "Enable")
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { micPermLauncher.launch(Manifest.permission.RECORD_AUDIO) },
                        modifier = Modifier.weight(1f)
                    ) { Text("Mic Permission") }
                    OutlinedButton(
                        onClick = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                onOpenAppSettings()
                            }
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.Notifications, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Alerts")
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Background Task Notifications", style = MaterialTheme.typography.bodyLarge)
                    Switch(checked = settings.backgroundNotificationsEnabled, onCheckedChange = onToggleBgNotifications)
                }
            }
        }

        // 5. Security & Voice Guardian
        item {
            GlassCard(borderColor = LisaColors.NeonBlue.copy(alpha = 0.55f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Security, contentDescription = null, tint = LisaColors.NeonBlue)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Security & Voice Guardian", style = MaterialTheme.typography.titleLarge)
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    "Android's built-in SpeechRecognizer does not perform biometric voiceprint verification, so sensitive operations are protected by your manual PIN (PBKDF2-SHA256 + Keystore).",
                    style = MaterialTheme.typography.labelSmall
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    SecurityLevel.entries.forEach { lvl ->
                        FilterChip(
                            selected = settings.securityLevel == lvl,
                            onClick = { onUpdateSecurityLevel(lvl) },
                            label = { Text(lvl.displayName) }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = pinInput,
                        onValueChange = { if (it.all(Char::isDigit) && it.length <= 12) pinInput = it },
                        label = { Text(if (settings.hasPin) "Change PIN (4-12 digits)" else "Set Guardian PIN") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = {
                            onSavePin(pinInput)
                            pinInput = ""
                        },
                        enabled = pinInput.length >= 4
                    ) { Text("Set") }
                }
                if (settings.hasPin) {
                    TextButton(onClick = onClearPin) {
                        Text("Remove PIN", color = LisaColors.DangerRed)
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = voiceProfileInput,
                        onValueChange = { voiceProfileInput = it },
                        label = { Text("Authorized Speaker Label (optional)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedButton(onClick = { onSaveVoiceProfile(voiceProfileInput) }) { Text("Save") }
                }
            }
        }

        // 6. Privacy & About
        item {
            GlassCard {
                Text("About Lisa AI", style = MaterialTheme.typography.titleLarge)
                Spacer(modifier = Modifier.height(4.dp))
                Text("Version 1.0.1 • Modular Kotlin + Jetpack Compose + Room + WorkManager + Google Gemini", style = MaterialTheme.typography.bodyMedium)
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    "Privacy guarantees:\n• Never records microphone audio secretly\n• Never captures screen contents secretly\n• Never sends WhatsApp messages or emails without your approval\n• Never executes arbitrary AI-generated code on your device",
                    style = MaterialTheme.typography.labelSmall,
                    color = LisaColors.TextSecondary
                )
            }
        }
    }
}
