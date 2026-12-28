package com.lisa.ai.ui.screens

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckBox
import androidx.compose.material.icons.rounded.CloudQueue
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.NoteAlt
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.lisa.ai.core.accessibility.InstalledAppInfo
import com.lisa.ai.core.common.AppActionProposal
import com.lisa.ai.core.common.BackgroundJobItem
import com.lisa.ai.core.common.CalculatorEngine
import com.lisa.ai.core.common.CustomCommandItem
import com.lisa.ai.core.common.JobStatus
import com.lisa.ai.core.common.MediaCommand
import com.lisa.ai.core.common.NavAction
import com.lisa.ai.core.common.NoteItem
import com.lisa.ai.core.common.PersonalityMode
import com.lisa.ai.core.common.ReminderItem
import com.lisa.ai.core.common.TaskItem
import com.lisa.ai.ui.ToolUiState
import com.lisa.ai.ui.components.GlassCard
import com.lisa.ai.ui.theme.LisaColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private data class ToolEntry(
    val id: String,
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val accent: Color
)

private val TOOL_CATALOG = listOf(
    ToolEntry("CODING", "Coding Studio", "Kotlin, Java, Python, Web, debug & explain", Icons.Rounded.Code, LisaColors.NeonPurple),
    ToolEntry("MUSIC", "YouTube & Music", "Search songs, YT Music, media & volume", Icons.Rounded.MusicNote, LisaColors.NeonPink),
    ToolEntry("JARVIS", "Jarvis Controller", "Apps, Home/Back, scroll & screen reader", Icons.Rounded.PhoneAndroid, LisaColors.NeonBlue),
    ToolEntry("TASKS_BG", "Background AI Tasks", "WorkManager cloud jobs & notifications", Icons.Rounded.CloudQueue, LisaColors.NeonBlue),
    ToolEntry("NOTES", "Notes Manager", "Persistent local Room notes", Icons.Rounded.NoteAlt, LisaColors.SoftLavender),
    ToolEntry("REMINDERS", "Reminders", "Scheduled WorkManager alert notifications", Icons.Rounded.NotificationsActive, LisaColors.WarningAmber),
    ToolEntry("TODO", "Daily Tasks", "Checklist & priority tracker", Icons.Rounded.CheckBox, LisaColors.SuccessGreen),
    ToolEntry("TRANSLATE", "Translator", "Hindi, English, Odia & multilingual", Icons.Rounded.Translate, LisaColors.NeonPink),
    ToolEntry("CALC", "Calculator", "Safe scientific parser (no eval)", Icons.Rounded.Calculate, LisaColors.NeonBlue),
    ToolEntry("DOCS", "Doc & PDF Reader", "Pick files & ask Gemini questions", Icons.Rounded.Description, LisaColors.NeonPurple),
    ToolEntry("WEATHER", "Weather Assistant", "Live Open-Meteo city forecast", Icons.Rounded.WbSunny, LisaColors.WarningAmber),
    ToolEntry("BROWSER", "Web Search & URLs", "Launch browser searches safely", Icons.Rounded.Public, LisaColors.NeonBlue),
    ToolEntry("COMMS", "WhatsApp & Email", "Approved drafts only (never auto-sends)", Icons.Rounded.Email, LisaColors.SuccessGreen),
    ToolEntry("CALENDAR", "Calendar Assistant", "Create event drafts in device Calendar", Icons.Rounded.CalendarMonth, LisaColors.SoftLavender),
    ToolEntry("COMMANDS", "Custom Voice Cmds", "Map spoken phrases to real actions", Icons.Rounded.Mic, LisaColors.NeonPink),
    ToolEntry("CREATOR", "AI Creator Studio", "Scripts, captions, plans & ideas", Icons.Rounded.AutoAwesome, LisaColors.NeonPurple)
)

@Composable
fun ToolsScreen(
    initialToolId: String?,
    activeMode: PersonalityMode,
    toolState: ToolUiState,
    accessibilityConnected: Boolean,
    notes: List<NoteItem>,
    reminders: List<ReminderItem>,
    tasks: List<TaskItem>,
    jobs: List<BackgroundJobItem>,
    customCommands: List<CustomCommandItem>,
    onConsumeInitialTool: () -> Unit,
    onRunCoding: (String, String, String) -> Unit,
    onRunTranslator: (String, String) -> Unit,
    onRunCreator: (String, String) -> Unit,
    onLoadDocument: (android.net.Uri) -> Unit,
    onAskDocument: (String) -> Unit,
    onFetchWeather: (String) -> Unit,
    onRunPhoneAction: (AppActionProposal) -> Unit,
    onInspectScreen: () -> Unit,
    onRefreshApps: () -> Unit,
    onLaunchApp: (InstalledAppInfo) -> Unit,
    onSetVolumePercent: (Int) -> Unit,
    onGetVolumePercent: () -> Int,
    onOpenAccessibilitySettings: () -> Unit,
    onOpenUrl: (String) -> Unit,
    onOpenCalendarDraft: (String, String, Long) -> Unit,
    onSaveNote: (NoteItem) -> Unit,
    onDeleteNote: (NoteItem) -> Unit,
    onScheduleReminder: (String, String, Long) -> Unit,
    onToggleReminder: (ReminderItem) -> Unit,
    onDeleteReminder: (ReminderItem) -> Unit,
    onSaveTask: (TaskItem) -> Unit,
    onToggleTask: (TaskItem) -> Unit,
    onDeleteTask: (TaskItem) -> Unit,
    onEnqueueJob: (String, String, PersonalityMode) -> Unit,
    onCancelJob: (BackgroundJobItem) -> Unit,
    onDeleteJob: (BackgroundJobItem) -> Unit,
    onSaveCommand: (CustomCommandItem) -> Unit,
    onDeleteCommand: (CustomCommandItem) -> Unit,
    onNotify: (String) -> Unit
) {
    var selectedTool by remember(initialToolId) {
        mutableStateOf(initialToolId.also { if (it != null) onConsumeInitialTool() })
    }

    if (selectedTool == null) {
        LazyColumn(
            modifier = Modifier.fillMaxSize().background(LisaColors.DeepNight),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Text("AI Tools Hub", style = MaterialTheme.typography.headlineMedium)
                Text("16 real working modules powered by Gemini, Room, WorkManager & Android APIs.", style = MaterialTheme.typography.bodyMedium)
                Spacer(modifier = Modifier.height(6.dp))
            }
            items(TOOL_CATALOG.chunked(2)) { pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    pair.forEach { entry ->
                        GlassCard(
                            modifier = Modifier.weight(1f),
                            borderColor = entry.accent.copy(alpha = 0.45f),
                            onClick = { selectedTool = entry.id }
                        ) {
                            Icon(entry.icon, contentDescription = null, tint = entry.accent, modifier = Modifier.size(26.dp))
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(entry.title, style = MaterialTheme.typography.titleMedium, maxLines = 1)
                            Text(entry.subtitle, style = MaterialTheme.typography.labelSmall, color = LisaColors.TextSecondary, maxLines = 2)
                        }
                    }
                    if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
        return
    }

    val toolMeta = TOOL_CATALOG.firstOrNull { it.id == selectedTool }
    Column(modifier = Modifier.fillMaxSize().background(LisaColors.DeepNight)) {
        Row(
            modifier = Modifier.fillMaxWidth().background(LisaColors.MoonNavy).padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = { selectedTool = null }) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = LisaColors.TextPrimary)
            }
            Text(toolMeta?.title ?: "Tool", style = MaterialTheme.typography.titleLarge)
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (selectedTool) {
                "CODING" -> item { CodingStudioPanel(toolState, onRunCoding, onNotify) }
                "MUSIC" -> item { MusicAssistantPanel(onRunPhoneAction, onGetVolumePercent, onSetVolumePercent) }
                "JARVIS" -> item {
                    JarvisControllerPanel(
                        accessibilityConnected, toolState,
                        onOpenAccessibilitySettings, onRunPhoneAction, onInspectScreen, onRefreshApps, onLaunchApp
                    )
                }
                "TASKS_BG" -> item { BackgroundJobsPanel(activeMode, jobs, onEnqueueJob, onCancelJob, onDeleteJob) }
                "NOTES" -> item { NotesPanel(notes, onSaveNote, onDeleteNote) }
                "REMINDERS" -> item { RemindersPanel(reminders, onScheduleReminder, onToggleReminder, onDeleteReminder) }
                "TODO" -> item { TasksPanel(tasks, onSaveTask, onToggleTask, onDeleteTask) }
                "TRANSLATE" -> item { TranslatorPanel(toolState, onRunTranslator, onNotify) }
                "CALC" -> item { CalculatorPanel() }
                "DOCS" -> item { DocumentReaderPanel(toolState, onLoadDocument, onAskDocument) }
                "WEATHER" -> item { WeatherPanel(toolState, onFetchWeather) }
                "BROWSER" -> item { BrowserPanel(onRunPhoneAction, onOpenUrl) }
                "COMMS" -> item { CommsDraftPanel(onRunPhoneAction) }
                "CALENDAR" -> item { CalendarPanel(onOpenCalendarDraft) }
                "COMMANDS" -> item { CustomCommandsPanel(customCommands, onSaveCommand, onDeleteCommand) }
                "CREATOR" -> item { CreatorStudioPanel(toolState, onRunCreator, onNotify) }
            }
        }
    }
}

@Composable
private fun CodingStudioPanel(
    state: ToolUiState,
    onRun: (String, String, String) -> Unit,
    onNotify: (String) -> Unit
) {
    val languages = listOf("Kotlin", "Python", "Java", "HTML/CSS/JS", "Compose UI")
    val tasks = listOf("Generate Code", "Explain", "Debug & Fix", "Project Structure")
    var lang by remember { mutableStateOf(languages.first()) }
    var task by remember { mutableStateOf(tasks.first()) }
    var prompt by remember { mutableStateOf("") }
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current

    GlassCard {
        Text("Moon Coding Studio", style = MaterialTheme.typography.titleLarge)
        Text("Generated code is never executed directly on your phone. Review and run in a safe sandbox or IDE.", style = MaterialTheme.typography.labelSmall)
        Spacer(modifier = Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
            languages.take(3).forEach { l ->
                FilterChip(selected = lang == l, onClick = { lang = l }, label = { Text(l) })
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            languages.drop(3).forEach { l ->
                FilterChip(selected = lang == l, onClick = { lang = l }, label = { Text(l) })
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            tasks.take(2).forEach { t -> FilterChip(selected = task == t, onClick = { task = t }, label = { Text(t) }) }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            tasks.drop(2).forEach { t -> FilterChip(selected = task == t, onClick = { task = t }, label = { Text(t) }) }
        }
        OutlinedTextField(
            value = prompt,
            onValueChange = { prompt = it },
            label = { Text("Describe app, feature, bug, or paste code...") },
            minLines = 4,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(8.dp))
        Button(
            onClick = { onRun(lang, task, prompt) },
            enabled = prompt.isNotBlank() && !state.codeLoading,
            modifier = Modifier.fillMaxWidth()
        ) {
            if (state.codeLoading) CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
            else Text("Run with Gemini")
        }
        state.codeError?.let { Text(it, color = LisaColors.DangerRed, style = MaterialTheme.typography.bodyMedium) }
        if (state.codeOutput.isNotBlank()) {
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = {
                    clipboard.setText(AnnotatedString(state.codeOutput))
                    onNotify("Code copied.")
                }) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Copy")
                }
                OutlinedButton(onClick = {
                    val share = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, state.codeOutput)
                    }
                    context.startActivity(Intent.createChooser(share, "Share code"))
                }) { Text("Share") }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(state.codeOutput, fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.bodyMedium, color = LisaColors.TextPrimary)
        }
    }
}

@Composable
private fun MusicAssistantPanel(
    onAction: (AppActionProposal) -> Unit,
    getVolume: () -> Int,
    setVolume: (Int) -> Unit
) {
    var query by remember { mutableStateOf("") }
    var vol by remember { mutableFloatStateOf(getVolume().toFloat()) }

    GlassCard {
        Text("YouTube & YouTube Music", style = MaterialTheme.typography.titleLarge)
        Text("Opens official search results and sends standard media session keys. Auto-play may require tapping a track due to platform rules.", style = MaterialTheme.typography.labelSmall)
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            label = { Text("Song, artist, or mood (e.g. Arijit Singh)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = { onAction(AppActionProposal.SearchYouTube(query, musicApp = false)) },
                enabled = query.isNotBlank(),
                modifier = Modifier.weight(1f)
            ) { Text("YouTube") }
            Button(
                onClick = { onAction(AppActionProposal.SearchYouTube(query, musicApp = true)) },
                enabled = query.isNotBlank(),
                modifier = Modifier.weight(1f)
            ) { Text("YT Music") }
        }
        Spacer(modifier = Modifier.height(10.dp))
        Text("Active Media Session Controls", style = MaterialTheme.typography.titleMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth().padding(top = 6.dp)) {
            OutlinedButton(onClick = { onAction(AppActionProposal.MediaControl(MediaCommand.PREVIOUS)) }, modifier = Modifier.weight(1f)) { Text("Prev") }
            OutlinedButton(onClick = { onAction(AppActionProposal.MediaControl(MediaCommand.PLAY_PAUSE)) }, modifier = Modifier.weight(1f)) { Text("Play/Pause") }
            OutlinedButton(onClick = { onAction(AppActionProposal.MediaControl(MediaCommand.NEXT)) }, modifier = Modifier.weight(1f)) { Text("Next") }
        }
        Spacer(modifier = Modifier.height(10.dp))
        Text("Media Volume: ${vol.toInt()}%", style = MaterialTheme.typography.labelMedium)
        Slider(value = vol, onValueChange = { vol = it }, onValueChangeFinished = { setVolume(vol.toInt()) }, valueRange = 0f..100f)
    }
}

@Composable
private fun JarvisControllerPanel(
    accessibilityConnected: Boolean,
    state: ToolUiState,
    onOpenSettings: () -> Unit,
    onAction: (AppActionProposal) -> Unit,
    onInspectScreen: () -> Unit,
    onRefreshApps: () -> Unit,
    onLaunchApp: (InstalledAppInfo) -> Unit
) {
    var tapTarget by remember { mutableStateOf("") }
    var appFilter by remember { mutableStateOf("") }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        GlassCard(borderColor = if (accessibilityConnected) LisaColors.SuccessGreen else LisaColors.WarningAmber) {
            Text(
                if (accessibilityConnected) "Accessibility Service: Active" else "Accessibility Service: Not Enabled",
                style = MaterialTheme.typography.titleMedium,
                color = if (accessibilityConnected) LisaColors.SuccessGreen else LisaColors.WarningAmber
            )
            Text("Required for Home/Back/Recents, scrolling, reading visible screen text, and authorized tapping.", style = MaterialTheme.typography.labelSmall)
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedButton(onClick = onOpenSettings) { Text(if (accessibilityConnected) "Manage Permission" else "Enable Accessibility") }
        }

        GlassCard {
            Text("Quick Phone Controls", style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedButton(onClick = { onAction(AppActionProposal.GlobalNav(NavAction.HOME)) }, modifier = Modifier.weight(1f)) { Text("Home") }
                OutlinedButton(onClick = { onAction(AppActionProposal.GlobalNav(NavAction.BACK)) }, modifier = Modifier.weight(1f)) { Text("Back") }
                OutlinedButton(onClick = { onAction(AppActionProposal.GlobalNav(NavAction.RECENTS)) }, modifier = Modifier.weight(1f)) { Text("Recents") }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(top = 6.dp)) {
                OutlinedButton(onClick = { onAction(AppActionProposal.ScrollScreen(down = false)) }, modifier = Modifier.weight(1f)) { Text("Scroll Up") }
                OutlinedButton(onClick = { onAction(AppActionProposal.ScrollScreen(down = true)) }, modifier = Modifier.weight(1f)) { Text("Scroll Down") }
                OutlinedButton(onClick = { onAction(AppActionProposal.OpenSettings()) }, modifier = Modifier.weight(1f)) { Text("Settings") }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(value = tapTarget, onValueChange = { tapTarget = it }, label = { Text("Tap element by label") }, singleLine = true, modifier = Modifier.weight(1f))
                Button(onClick = { onAction(AppActionProposal.ClickElement(tapTarget)) }, enabled = tapTarget.isNotBlank()) { Text("Tap") }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Button(onClick = onInspectScreen, modifier = Modifier.fillMaxWidth()) { Text("Read Visible Screen Elements (Authorized)") }
            state.lastActionFeedback?.let {
                Spacer(modifier = Modifier.height(6.dp))
                Text(it, style = MaterialTheme.typography.labelMedium, color = LisaColors.NeonBlue)
            }
            if (state.screenText.isNotBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(state.screenText.take(600), style = MaterialTheme.typography.bodyMedium)
            }
        }

        GlassCard {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Installed App Launcher (${state.installedApps.size})", style = MaterialTheme.typography.titleMedium)
                OutlinedButton(onClick = onRefreshApps) { Text("Refresh") }
            }
            OutlinedTextField(value = appFilter, onValueChange = { appFilter = it }, label = { Text("Filter apps...") }, singleLine = true, modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp))
            val matches = state.installedApps.filter { appFilter.isBlank() || it.label.contains(appFilter, ignoreCase = true) }.take(20)
            matches.chunked(2).forEach { pair ->
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
                    pair.forEach { app ->
                        OutlinedButton(onClick = { onLaunchApp(app) }, modifier = Modifier.weight(1f)) {
                            Text(app.label, maxLines = 1)
                        }
                    }
                    if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun BackgroundJobsPanel(
    mode: PersonalityMode,
    jobs: List<BackgroundJobItem>,
    onEnqueue: (String, String, PersonalityMode) -> Unit,
    onCancel: (BackgroundJobItem) -> Unit,
    onDelete: (BackgroundJobItem) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var prompt by remember { mutableStateOf("") }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        GlassCard {
            Text("Queue Background Gemini Task", style = MaterialTheme.typography.titleMedium)
            Text("Runs reliably via WorkManager even after you close the app, respecting Android battery limits.", style = MaterialTheme.typography.labelSmall)
            Spacer(modifier = Modifier.height(6.dp))
            OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Task title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Spacer(modifier = Modifier.height(6.dp))
            OutlinedTextField(value = prompt, onValueChange = { prompt = it }, label = { Text("Prompt for Lisa to finish in background") }, minLines = 2, modifier = Modifier.fillMaxWidth())
            Spacer(modifier = Modifier.height(8.dp))
            Button(
                onClick = {
                    onEnqueue(title, prompt, mode)
                    title = ""; prompt = ""
                },
                enabled = prompt.isNotBlank(),
                modifier = Modifier.fillMaxWidth()
            ) { Text("Queue Task") }
        }

        jobs.forEach { job ->
            GlassCard {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(job.title, style = MaterialTheme.typography.titleMedium)
                        Text("${job.status.id} • ${job.progress}%", style = MaterialTheme.typography.labelSmall, color = LisaColors.NeonBlue)
                    }
                    if (job.status == JobStatus.RUNNING || job.status == JobStatus.QUEUED) {
                        OutlinedButton(onClick = { onCancel(job) }) { Text("Cancel") }
                    }
                    IconButton(onClick = { onDelete(job) }) { Icon(Icons.Rounded.Delete, contentDescription = "Delete", tint = LisaColors.DangerRed) }
                }
                if (job.status == JobStatus.RUNNING || job.status == JobStatus.QUEUED) {
                    LinearProgressIndicator(progress = { job.progress / 100f }, modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp))
                }
                if (job.resultText.isNotBlank()) Text(job.resultText.take(600), style = MaterialTheme.typography.bodyMedium)
                if (job.errorText.isNotBlank()) Text(job.errorText, style = MaterialTheme.typography.bodyMedium, color = LisaColors.DangerRed)
            }
        }
    }
}

@Composable
private fun NotesPanel(notes: List<NoteItem>, onSave: (NoteItem) -> Unit, onDelete: (NoteItem) -> Unit) {
    var title by remember { mutableStateOf("") }
    var content by remember { mutableStateOf("") }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        GlassCard {
            OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Note title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Spacer(modifier = Modifier.height(6.dp))
            OutlinedTextField(value = content, onValueChange = { content = it }, label = { Text("Note details") }, minLines = 3, modifier = Modifier.fillMaxWidth())
            Spacer(modifier = Modifier.height(8.dp))
            Button(
                onClick = {
                    onSave(NoteItem(title = title.ifBlank { "Note" }, content = content))
                    title = ""; content = ""
                },
                enabled = content.isNotBlank(),
                modifier = Modifier.fillMaxWidth()
            ) { Text("Save Note") }
        }
        notes.forEach { n ->
            GlassCard {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(n.title, style = MaterialTheme.typography.titleMedium)
                        Text(n.content, style = MaterialTheme.typography.bodyMedium)
                    }
                    IconButton(onClick = { onDelete(n) }) { Icon(Icons.Rounded.Delete, contentDescription = "Delete", tint = LisaColors.DangerRed) }
                }
            }
        }
    }
}

@Composable
private fun RemindersPanel(
    reminders: List<ReminderItem>,
    onSchedule: (String, String, Long) -> Unit,
    onToggle: (ReminderItem) -> Unit,
    onDelete: (ReminderItem) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var minsText by remember { mutableStateOf("15") }
    val sdf = remember { SimpleDateFormat("MMM d, hh:mm a", Locale.getDefault()) }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        GlassCard {
            OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Remind me to...") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Spacer(modifier = Modifier.height(6.dp))
            OutlinedTextField(value = minsText, onValueChange = { if (it.all(Char::isDigit)) minsText = it }, label = { Text("In how many minutes?") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Spacer(modifier = Modifier.height(8.dp))
            Button(
                onClick = {
                    onSchedule(title, "", minsText.toLongOrNull() ?: 15L)
                    title = ""
                },
                enabled = title.isNotBlank(),
                modifier = Modifier.fillMaxWidth()
            ) { Text("Schedule Notification") }
        }
        reminders.forEach { r ->
            GlassCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = r.isCompleted, onCheckedChange = { onToggle(r) })
                    Column(modifier = Modifier.weight(1f)) {
                        Text(r.title, style = MaterialTheme.typography.titleMedium)
                        Text(sdf.format(Date(r.triggerAtMillis)), style = MaterialTheme.typography.labelSmall, color = LisaColors.NeonBlue)
                    }
                    IconButton(onClick = { onDelete(r) }) { Icon(Icons.Rounded.Delete, contentDescription = "Delete", tint = LisaColors.DangerRed) }
                }
            }
        }
    }
}

@Composable
private fun TasksPanel(tasks: List<TaskItem>, onSave: (TaskItem) -> Unit, onToggle: (TaskItem) -> Unit, onDelete: (TaskItem) -> Unit) {
    var title by remember { mutableStateOf("") }
    var priority by remember { mutableStateOf("Normal") }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        GlassCard {
            OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("New daily task") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(vertical = 6.dp)) {
                listOf("High", "Normal", "Low").forEach { p -> FilterChip(selected = priority == p, onClick = { priority = p }, label = { Text(p) }) }
            }
            Button(
                onClick = { onSave(TaskItem(title = title, priority = priority)); title = "" },
                enabled = title.isNotBlank(),
                modifier = Modifier.fillMaxWidth()
            ) { Text("Add Task") }
        }
        tasks.forEach { t ->
            GlassCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = t.isDone, onCheckedChange = { onToggle(t) })
                    Column(modifier = Modifier.weight(1f)) {
                        Text(t.title, style = MaterialTheme.typography.bodyLarge)
                        Text("Priority: ${t.priority}", style = MaterialTheme.typography.labelSmall)
                    }
                    IconButton(onClick = { onDelete(t) }) { Icon(Icons.Rounded.Delete, contentDescription = "Delete", tint = LisaColors.DangerRed) }
                }
            }
        }
    }
}

@Composable
private fun TranslatorPanel(state: ToolUiState, onRun: (String, String) -> Unit, onNotify: (String) -> Unit) {
    var source by remember { mutableStateOf("") }
    var target by remember { mutableStateOf("Hindi") }
    val clipboard = LocalClipboardManager.current
    GlassCard {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("Hindi", "English", "Odia", "Spanish").forEach { lang ->
                FilterChip(selected = target == lang, onClick = { target = lang }, label = { Text(lang) })
            }
        }
        OutlinedTextField(value = source, onValueChange = { source = it }, label = { Text("Text to translate") }, minLines = 3, modifier = Modifier.fillMaxWidth())
        Spacer(modifier = Modifier.height(8.dp))
        Button(onClick = { onRun(source, target) }, enabled = source.isNotBlank() && !state.translateLoading, modifier = Modifier.fillMaxWidth()) {
            if (state.translateLoading) CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
            else Text("Translate to $target")
        }
        state.translateError?.let { Text(it, color = LisaColors.DangerRed) }
        if (state.translateOutput.isNotBlank()) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(state.translateOutput, style = MaterialTheme.typography.bodyLarge)
            OutlinedButton(onClick = { clipboard.setText(AnnotatedString(state.translateOutput)); onNotify("Copied translation.") }) { Text("Copy") }
        }
    }
}

@Composable
private fun CalculatorPanel() {
    var expr by remember { mutableStateOf("") }
    var output by remember { mutableStateOf("Enter expression e.g. (12 + 8) * sqrt(16)") }
    GlassCard {
        Text("Safe Scientific Calculator", style = MaterialTheme.typography.titleMedium)
        Text("Supports + - * / ^ % parentheses, sqrt(), sin(), cos(), tan(), log(), ln(), abs(), pi, e.", style = MaterialTheme.typography.labelSmall)
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedTextField(value = expr, onValueChange = { expr = it }, label = { Text("Expression") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        Spacer(modifier = Modifier.height(8.dp))
        Button(onClick = {
            output = CalculatorEngine.evaluate(expr).fold(
                onSuccess = { "= ${CalculatorEngine.formatResult(it)}" },
                onFailure = { "Error: ${it.message}" }
            )
        }, modifier = Modifier.fillMaxWidth()) { Text("Calculate") }
        Spacer(modifier = Modifier.height(8.dp))
        Text(output, style = MaterialTheme.typography.headlineMedium, color = LisaColors.NeonBlue)
    }
}

@Composable
private fun DocumentReaderPanel(state: ToolUiState, onLoad: (android.net.Uri) -> Unit, onAsk: (String) -> Unit) {
    var question by remember { mutableStateOf("Summarize the key points clearly.") }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) onLoad(uri)
    }
    GlassCard {
        Button(onClick = { picker.launch(arrayOf("text/*", "application/pdf", "application/json", "*/*")) }, modifier = Modifier.fillMaxWidth()) {
            Text("Pick Document / Code / PDF")
        }
        if (state.docFileName.isNotBlank()) {
            Spacer(modifier = Modifier.height(6.dp))
            Text("Loaded: ${state.docFileName}", style = MaterialTheme.typography.labelMedium, color = LisaColors.NeonBlue)
            Text(state.docTextPreview.take(400), style = MaterialTheme.typography.bodyMedium)
        }
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedTextField(value = question, onValueChange = { question = it }, label = { Text("Question about document") }, modifier = Modifier.fillMaxWidth())
        Spacer(modifier = Modifier.height(8.dp))
        Button(onClick = { onAsk(question) }, enabled = state.docTextPreview.isNotBlank() && !state.docLoading, modifier = Modifier.fillMaxWidth()) {
            if (state.docLoading) CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
            else Text("Ask Gemini")
        }
        state.docError?.let { Text(it, color = LisaColors.DangerRed) }
        if (state.docAnswer.isNotBlank()) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(state.docAnswer, style = MaterialTheme.typography.bodyLarge)
        }
    }
}

@Composable
private fun WeatherPanel(state: ToolUiState, onFetch: (String) -> Unit) {
    var city by remember { mutableStateOf("Bhubaneswar") }
    GlassCard {
        Text("Live Weather (Open-Meteo)", style = MaterialTheme.typography.titleMedium)
        Spacer(modifier = Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(value = city, onValueChange = { city = it }, label = { Text("City") }, singleLine = true, modifier = Modifier.weight(1f))
            Button(onClick = { onFetch(city) }, enabled = city.isNotBlank() && !state.weatherLoading) { Text("Check") }
        }
        if (state.weatherLoading) CircularProgressIndicator(modifier = Modifier.padding(top = 8.dp).size(20.dp), strokeWidth = 2.dp)
        state.weatherError?.let { Text(it, color = LisaColors.DangerRed, modifier = Modifier.padding(top = 8.dp)) }
        state.weatherReport?.let { w ->
            Spacer(modifier = Modifier.height(10.dp))
            Text("${w.city}, ${w.country}", style = MaterialTheme.typography.titleLarge)
            Text("${w.temperatureC}°C • ${w.condition}", style = MaterialTheme.typography.headlineMedium, color = LisaColors.WarningAmber)
            Text("Feels like ${w.apparentTempC}°C • Humidity ${w.humidityPercent}% • Wind ${w.windKmh} km/h", style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun BrowserPanel(onAction: (AppActionProposal) -> Unit, onOpenUrl: (String) -> Unit) {
    var query by remember { mutableStateOf("") }
    var url by remember { mutableStateOf("") }
    GlassCard {
        OutlinedTextField(value = query, onValueChange = { query = it }, label = { Text("Google / Web search query") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        Spacer(modifier = Modifier.height(6.dp))
        Button(onClick = { onAction(AppActionProposal.WebSearch(query)) }, enabled = query.isNotBlank(), modifier = Modifier.fillMaxWidth()) { Text("Search Web") }
        Spacer(modifier = Modifier.height(12.dp))
        OutlinedTextField(value = url, onValueChange = { url = it }, label = { Text("Open URL (e.g. ai.google.dev)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        Spacer(modifier = Modifier.height(6.dp))
        OutlinedButton(onClick = { onOpenUrl(url) }, enabled = url.isNotBlank(), modifier = Modifier.fillMaxWidth()) { Text("Open in Browser") }
    }
}

@Composable
private fun CommsDraftPanel(onAction: (AppActionProposal) -> Unit) {
    var waPhone by remember { mutableStateOf("") }
    var waMsg by remember { mutableStateOf("") }
    var emailTo by remember { mutableStateOf("") }
    var emailSubj by remember { mutableStateOf("") }
    var emailBody by remember { mutableStateOf("") }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        GlassCard {
            Text("WhatsApp Draft (User Approval)", style = MaterialTheme.typography.titleMedium)
            Text("Opens WhatsApp pre-filled so YOU review and tap Send. Never sends automatically.", style = MaterialTheme.typography.labelSmall)
            OutlinedTextField(value = waPhone, onValueChange = { waPhone = it }, label = { Text("Phone with country code (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = waMsg, onValueChange = { waMsg = it }, label = { Text("Message") }, minLines = 2, modifier = Modifier.fillMaxWidth())
            Spacer(modifier = Modifier.height(6.dp))
            Button(onClick = { onAction(AppActionProposal.DraftWhatsApp(waPhone, waMsg)) }, enabled = waMsg.isNotBlank(), modifier = Modifier.fillMaxWidth()) { Text("Open WhatsApp Draft") }
        }
        GlassCard {
            Text("Email Draft (User Approval)", style = MaterialTheme.typography.titleMedium)
            OutlinedTextField(value = emailTo, onValueChange = { emailTo = it }, label = { Text("Recipient email") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = emailSubj, onValueChange = { emailSubj = it }, label = { Text("Subject") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = emailBody, onValueChange = { emailBody = it }, label = { Text("Body") }, minLines = 2, modifier = Modifier.fillMaxWidth())
            Spacer(modifier = Modifier.height(6.dp))
            Button(onClick = { onAction(AppActionProposal.DraftEmail(emailTo, emailSubj, emailBody)) }, enabled = emailBody.isNotBlank(), modifier = Modifier.fillMaxWidth()) { Text("Open Email Draft") }
        }
    }
}

@Composable
private fun CalendarPanel(onOpenDraft: (String, String, Long) -> Unit) {
    var title by remember { mutableStateOf("") }
    var desc by remember { mutableStateOf("") }
    var hoursAhead by remember { mutableStateOf("2") }
    GlassCard {
        Text("Calendar Event Assistant", style = MaterialTheme.typography.titleMedium)
        OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Event title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Description") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = hoursAhead, onValueChange = { if (it.all(Char::isDigit)) hoursAhead = it }, label = { Text("Hours from now") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        Spacer(modifier = Modifier.height(8.dp))
        Button(onClick = {
            val hrs = hoursAhead.toLongOrNull() ?: 2L
            onOpenDraft(title, desc, System.currentTimeMillis() + hrs * 3_600_000L)
        }, enabled = title.isNotBlank(), modifier = Modifier.fillMaxWidth()) { Text("Create in Calendar App") }
    }
}

@Composable
private fun CustomCommandsPanel(
    commands: List<CustomCommandItem>,
    onSave: (CustomCommandItem) -> Unit,
    onDelete: (CustomCommandItem) -> Unit
) {
    var phrase by remember { mutableStateOf("") }
    var actionType by remember { mutableStateOf("OPEN_APP") }
    var target by remember { mutableStateOf("") }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        GlassCard {
            Text("Add Custom Voice Command", style = MaterialTheme.typography.titleMedium)
            OutlinedTextField(value = phrase, onValueChange = { phrase = it }, label = { Text("When I say (e.g. study time)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(vertical = 6.dp)) {
                listOf("OPEN_APP", "YOUTUBE_SEARCH", "WEB_SEARCH").forEach { t ->
                    FilterChip(selected = actionType == t, onClick = { actionType = t }, label = { Text(t.replace("_", " ")) })
                }
            }
            OutlinedTextField(value = target, onValueChange = { target = it }, label = { Text("Target (app name or search query)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Spacer(modifier = Modifier.height(6.dp))
            Button(
                onClick = {
                    onSave(CustomCommandItem(phrase = phrase, actionType = actionType, target = target))
                    phrase = ""; target = ""
                },
                enabled = phrase.isNotBlank() && target.isNotBlank(),
                modifier = Modifier.fillMaxWidth()
            ) { Text("Save Command") }
        }
        commands.forEach { cmd ->
            GlassCard {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("\"${cmd.phrase}\"", style = MaterialTheme.typography.titleMedium, color = LisaColors.NeonPink)
                        Text("${cmd.actionType} → ${cmd.target}", style = MaterialTheme.typography.bodyMedium)
                    }
                    IconButton(onClick = { onDelete(cmd) }) { Icon(Icons.Rounded.Delete, contentDescription = "Delete", tint = LisaColors.DangerRed) }
                }
            }
        }
    }
}

@Composable
private fun CreatorStudioPanel(state: ToolUiState, onRun: (String, String) -> Unit, onNotify: (String) -> Unit) {
    val formats = listOf("Reel Script", "Love Letter", "YouTube Outline", "Landing Page Copy")
    var format by remember { mutableStateOf(formats.first()) }
    var topic by remember { mutableStateOf("") }
    val clipboard = LocalClipboardManager.current
    GlassCard {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            formats.take(2).forEach { f -> FilterChip(selected = format == f, onClick = { format = f }, label = { Text(f) }) }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            formats.drop(2).forEach { f -> FilterChip(selected = format == f, onClick = { format = f }, label = { Text(f) }) }
        }
        OutlinedTextField(value = topic, onValueChange = { topic = it }, label = { Text("Topic or idea...") }, minLines = 3, modifier = Modifier.fillMaxWidth())
        Spacer(modifier = Modifier.height(8.dp))
        Button(onClick = { onRun(format, topic) }, enabled = topic.isNotBlank() && !state.creatorLoading, modifier = Modifier.fillMaxWidth()) {
            if (state.creatorLoading) CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
            else Text("Generate with Gemini")
        }
        state.creatorError?.let { Text(it, color = LisaColors.DangerRed) }
        if (state.creatorOutput.isNotBlank()) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(state.creatorOutput, style = MaterialTheme.typography.bodyLarge)
            OutlinedButton(onClick = { clipboard.setText(AnnotatedString(state.creatorOutput)); onNotify("Copied.") }) { Text("Copy") }
        }
    }
}
