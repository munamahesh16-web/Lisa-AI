package com.lisa.ai.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.lisa.ai.core.common.AppActionProposal
import com.lisa.ai.core.common.ChatMessage
import com.lisa.ai.core.common.MessageRole
import com.lisa.ai.core.common.PersonalityMode
import com.lisa.ai.core.voice.VoiceUiState
import com.lisa.ai.ui.components.PersonalityPillRow
import com.lisa.ai.ui.theme.LisaColors

@Composable
fun ChatScreen(
    activeMode: PersonalityMode,
    messages: List<ChatMessage>,
    pendingActions: Map<Long, AppActionProposal>,
    isSending: Boolean,
    voiceState: VoiceUiState,
    switchedBanner: String?,
    onSelectMode: (PersonalityMode) -> Unit,
    onSendMessage: (String, Uri?) -> Unit,
    onExecuteAction: (AppActionProposal, Long) -> Unit,
    onDismissAction: (Long) -> Unit,
    onStartVoice: () -> Unit,
    onStopVoice: () -> Unit,
    onSpeakText: (String) -> Unit,
    onClearChat: () -> Unit,
    onCopied: () -> Unit
) {
    var inputText by remember { mutableStateOf("") }
    var attachedImageUri by remember { mutableStateOf<Uri?>(null) }
    val listState = rememberLazyListState()
    val clipboard = LocalClipboardManager.current
    val accent = LisaColors.forMode(activeMode)

    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) attachedImageUri = uri
    }

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(LisaColors.DeepNight)
    ) {
        // Header
        Surface(color = LisaColors.MoonNavy, tonalElevation = 4.dp) {
            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Lisa AI Chat", style = MaterialTheme.typography.titleLarge)
                        Text(
                            activeMode.displayName + " • HI / EN / OR",
                            style = MaterialTheme.typography.labelSmall,
                            color = accent
                        )
                    }
                    IconButton(onClick = onClearChat) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Clear chat", tint = LisaColors.TextSecondary)
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                PersonalityPillRow(activeMode = activeMode, onSelect = onSelectMode)
                if (!switchedBanner.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = switchedBanner,
                        style = MaterialTheme.typography.labelSmall,
                        color = accent
                    )
                }
            }
        }

        // Messages
        LazyColumn(
            state = listState,
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (messages.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = LisaColors.CardSurface,
                        border = BorderStroke(1.dp, LisaColors.BorderGlow),
                        modifier = Modifier.fillMaxWidth().padding(top = 24.dp)
                    ) {
                        Column(modifier = Modifier.padding(18.dp)) {
                            Text("Start chatting with Lisa", style = MaterialTheme.typography.titleMedium)
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                "Try:\n• \"Hey Moon, aaj mera mood thoda low hai\"\n• \"Moon, Arijit Singh ka gana chalao\"\n• \"Open YouTube\" or \"Remind me to drink water in 30 mins\"\n• \"Write a Kotlin function for palindrome\"",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }
            }

            items(messages, key = { it.id }) { msg ->
                val isUser = msg.role == MessageRole.USER
                val modeColor = LisaColors.forMode(msg.mode)
                val proposal = pendingActions[msg.id] ?: msg.pendingAction

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = if (isUser) Alignment.End else Alignment.Start
                ) {
                    Surface(
                        shape = RoundedCornerShape(
                            topStart = 18.dp,
                            topEnd = 18.dp,
                            bottomStart = if (isUser) 18.dp else 6.dp,
                            bottomEnd = if (isUser) 6.dp else 18.dp
                        ),
                        color = when {
                            isUser -> modeColor.copy(alpha = 0.25f)
                            msg.isError -> LisaColors.DangerRed.copy(alpha = 0.16f)
                            else -> LisaColors.CardSurface
                        },
                        border = BorderStroke(
                            1.dp,
                            when {
                                isUser -> modeColor.copy(alpha = 0.65f)
                                msg.isError -> LisaColors.DangerRed.copy(alpha = 0.6f)
                                else -> LisaColors.BorderGlow
                            }
                        ),
                        modifier = Modifier.widthIn(max = 315.dp)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            if (!isUser) {
                                Text(
                                    text = msg.mode.badge,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = modeColor,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.height(3.dp))
                            }
                            Text(text = msg.content, style = MaterialTheme.typography.bodyLarge)
                            if (!isUser) {
                                Row(
                                    modifier = Modifier.padding(top = 6.dp),
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    IconButton(
                                        onClick = { onSpeakText(msg.content) },
                                        modifier = Modifier.size(28.dp)
                                    ) {
                                        Icon(
                                            Icons.AutoMirrored.Rounded.VolumeUp,
                                            contentDescription = "Speak",
                                            tint = LisaColors.TextSecondary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            clipboard.setText(AnnotatedString(msg.content))
                                            onCopied()
                                        },
                                        modifier = Modifier.size(28.dp)
                                    ) {
                                        Icon(
                                            Icons.Rounded.ContentCopy,
                                            contentDescription = "Copy",
                                            tint = LisaColors.TextSecondary,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Action Proposal Confirmation Card
                    if (proposal != null) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = LisaColors.CardElevated,
                            border = BorderStroke(1.dp, LisaColors.NeonBlue.copy(alpha = 0.6f)),
                            modifier = Modifier.widthIn(max = 315.dp)
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text(
                                    text = if (proposal.requiresConfirmation) "Approval Required" else "Suggested Action",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (proposal.requiresConfirmation) LisaColors.WarningAmber else LisaColors.NeonBlue,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(proposal.label, style = MaterialTheme.typography.bodyMedium, color = LisaColors.TextPrimary)
                                Spacer(modifier = Modifier.height(6.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        onClick = { onExecuteAction(proposal, msg.id) },
                                        colors = ButtonDefaults.buttonColors(containerColor = LisaColors.NeonBlue),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                        modifier = Modifier.height(34.dp)
                                    ) {
                                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(15.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(if (proposal.requiresConfirmation) "Confirm" else "Run", style = MaterialTheme.typography.labelMedium, color = LisaColors.DeepNight)
                                    }
                                    OutlinedButton(
                                        onClick = { onDismissAction(msg.id) },
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                        modifier = Modifier.height(34.dp)
                                    ) {
                                        Text("Dismiss", style = MaterialTheme.typography.labelMedium)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (isSending) {
                item {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(vertical = 4.dp)
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = accent
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Lisa is thinking...", style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }

        // Attachment chip
        if (attachedImageUri != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(LisaColors.MoonNavy)
                    .padding(horizontal = 14.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Image attached for Gemini Vision",
                    style = MaterialTheme.typography.labelMedium,
                    color = LisaColors.NeonBlue,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = { attachedImageUri = null }, modifier = Modifier.size(28.dp)) {
                    Icon(Icons.Rounded.Close, contentDescription = "Remove image", tint = LisaColors.TextSecondary)
                }
            }
        }

        // Input Composer
        Surface(color = LisaColors.MoonNavy, tonalElevation = 6.dp) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { imagePicker.launch("image/*") }) {
                    Icon(Icons.Rounded.AttachFile, contentDescription = "Attach image", tint = LisaColors.TextSecondary)
                }
                OutlinedTextField(
                    value = inputText,
                    onValueChange = { inputText = it },
                    placeholder = { Text("Message Lisa in HI / EN / OR...", style = MaterialTheme.typography.bodyMedium) },
                    modifier = Modifier.weight(1f),
                    maxLines = 4,
                    shape = RoundedCornerShape(22.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = accent,
                        unfocusedBorderColor = LisaColors.BorderGlow,
                        focusedContainerColor = LisaColors.CardSurface,
                        unfocusedContainerColor = LisaColors.CardSurface
                    )
                )
                Spacer(modifier = Modifier.width(6.dp))
                IconButton(
                    onClick = {
                        if (voiceState.isListening) onStopVoice() else onStartVoice()
                    },
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(if (voiceState.isListening) LisaColors.DangerRed else LisaColors.CardElevated)
                ) {
                    Icon(
                        if (voiceState.isListening) Icons.Rounded.Stop else Icons.Rounded.Mic,
                        contentDescription = "Voice input",
                        tint = LisaColors.TextPrimary
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
                IconButton(
                    onClick = {
                        val txt = inputText
                        val img = attachedImageUri
                        inputText = ""
                        attachedImageUri = null
                        onSendMessage(txt, img)
                    },
                    enabled = !isSending && (inputText.isNotBlank() || attachedImageUri != null),
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(accent)
                ) {
                    Icon(
                        Icons.AutoMirrored.Rounded.Send,
                        contentDescription = "Send",
                        tint = LisaColors.DeepNight
                    )
                }
            }
        }
    }
}
