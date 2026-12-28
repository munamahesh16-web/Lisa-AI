package com.lisa.ai

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.input.PasswordVisualTransformation
import com.lisa.ai.ui.LisaViewModel
import com.lisa.ai.ui.screens.ChatScreen
import com.lisa.ai.ui.screens.HomeScreen
import com.lisa.ai.ui.screens.MemoryScreen
import com.lisa.ai.ui.screens.SettingsScreen
import com.lisa.ai.ui.screens.ToolsScreen
import com.lisa.ai.ui.screens.VoiceScreen
import com.lisa.ai.ui.theme.LisaColors
import com.lisa.ai.ui.theme.LisaTheme

private enum class MainTab(val label: String, val icon: ImageVector) {
    HOME("Home", Icons.Rounded.Home),
    CHAT("Chat", Icons.Rounded.ChatBubbleOutline),
    VOICE("Voice", Icons.Rounded.Mic),
    TOOLS("Tools", Icons.Rounded.AutoAwesome),
    MEMORY("Memory", Icons.Rounded.Psychology),
    SETTINGS("Settings", Icons.Rounded.Settings)
}

class MainActivity : ComponentActivity() {
    private val viewModel: LisaViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            LisaTheme {
                LisaRootApp(viewModel = viewModel)
            }
        }
    }
}

@Composable
private fun LisaRootApp(viewModel: LisaViewModel) {
    var activeTab by remember { mutableStateOf(MainTab.HOME) }
    var launchToolId by remember { mutableStateOf<String?>(null) }

    val settings by viewModel.settings.collectAsState()
    val uiState by viewModel.uiState.collectAsState()
    val toolState by viewModel.toolState.collectAsState()
    val messages by viewModel.messages.collectAsState()
    val memories by viewModel.memories.collectAsState()
    val notes by viewModel.notes.collectAsState()
    val reminders by viewModel.reminders.collectAsState()
    val tasks by viewModel.tasks.collectAsState()
    val jobs by viewModel.jobs.collectAsState()
    val customCommands by viewModel.customCommands.collectAsState()
    val voiceState by viewModel.voiceState.collectAsState()
    val accessibilityConnected by viewModel.accessibilityConnected.collectAsState()

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(uiState.snackMessage) {
        val msg = uiState.snackMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.clearBanner()
    }

    val accent = LisaColors.forMode(uiState.activeMode)

    Scaffold(
        containerColor = LisaColors.DeepNight,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            NavigationBar(containerColor = LisaColors.MoonNavy) {
                MainTab.entries.forEach { tab ->
                    NavigationBarItem(
                        selected = activeTab == tab,
                        onClick = { activeTab = tab },
                        icon = { Icon(tab.icon, contentDescription = tab.label) },
                        label = { Text(tab.label) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = accent,
                            selectedTextColor = accent,
                            unselectedIconColor = LisaColors.TextMuted,
                            unselectedTextColor = LisaColors.TextMuted,
                            indicatorColor = accent.copy(alpha = 0.16f)
                        )
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            when (activeTab) {
                MainTab.HOME -> HomeScreen(
                    activeMode = uiState.activeMode,
                    settings = settings,
                    voiceState = voiceState,
                    accessibilityConnected = accessibilityConnected,
                    memoryCount = memories.size,
                    pendingTaskCount = tasks.count { !it.isDone },
                    onSelectMode = { viewModel.selectPersonality(it) },
                    onOpenChat = { activeTab = MainTab.CHAT },
                    onOpenVoice = { activeTab = MainTab.VOICE },
                    onOpenTools = { toolId ->
                        launchToolId = toolId
                        activeTab = MainTab.TOOLS
                    },
                    onOpenMemory = { activeTab = MainTab.MEMORY },
                    onOpenSettings = { activeTab = MainTab.SETTINGS }
                )

                MainTab.CHAT -> ChatScreen(
                    activeMode = uiState.activeMode,
                    messages = messages,
                    pendingActions = uiState.pendingActionsByMessageId,
                    isSending = uiState.isSending,
                    voiceState = voiceState,
                    switchedBanner = uiState.switchedBanner,
                    onSelectMode = { viewModel.selectPersonality(it) },
                    onSendMessage = { txt, uri -> viewModel.sendChatMessage(txt, uri) },
                    onExecuteAction = { prop, id -> viewModel.executeProposal(prop, id) },
                    onDismissAction = { id -> viewModel.dismissPendingAction(id) },
                    onStartVoice = { viewModel.startVoiceInput() },
                    onStopVoice = { viewModel.stopVoiceInput() },
                    onSpeakText = { viewModel.speakText(it) },
                    onClearChat = { viewModel.clearChat() },
                    onCopied = { viewModel.showMessage("Copied to clipboard.") }
                )

                MainTab.VOICE -> VoiceScreen(
                    activeMode = uiState.activeMode,
                    settings = settings,
                    voiceState = voiceState,
                    latestReply = uiState.latestVoiceReply,
                    isThinking = uiState.isSending,
                    onSelectMode = { viewModel.selectPersonality(it) },
                    onStartListening = { viewModel.startVoiceInput() },
                    onStopListening = { viewModel.stopVoiceInput() },
                    onStopSpeaking = { viewModel.stopSpeaking() },
                    onUpdateLanguage = { viewModel.updateLanguage(it) },
                    onUpdateVoiceParams = { name, rate, pitch, cont ->
                        viewModel.updateVoice(name, rate, pitch, cont)
                    }
                )

                MainTab.TOOLS -> ToolsScreen(
                    initialToolId = launchToolId,
                    activeMode = uiState.activeMode,
                    toolState = toolState,
                    accessibilityConnected = accessibilityConnected,
                    notes = notes,
                    reminders = reminders,
                    tasks = tasks,
                    jobs = jobs,
                    customCommands = customCommands,
                    onConsumeInitialTool = { launchToolId = null },
                    onRunCoding = { l, t, p -> viewModel.runCodingStudio(l, t, p) },
                    onRunTranslator = { s, t -> viewModel.runTranslator(s, t) },
                    onRunCreator = { f, t -> viewModel.runCreatorStudio(f, t) },
                    onLoadDocument = { viewModel.loadDocument(it) },
                    onAskDocument = { viewModel.askAboutDocument(it) },
                    onFetchWeather = { viewModel.fetchWeather(it) },
                    onRunPhoneAction = { viewModel.runPhoneAction(it) },
                    onInspectScreen = { viewModel.inspectCurrentScreen() },
                    onRefreshApps = { viewModel.refreshInstalledApps() },
                    onLaunchApp = { viewModel.launchInstalledApp(it) },
                    onSetVolumePercent = { viewModel.setVolumePercent(it) },
                    onGetVolumePercent = { viewModel.getVolumePercent() },
                    onOpenAccessibilitySettings = { viewModel.openAccessibilitySettings() },
                    onOpenUrl = { viewModel.openUrl(it) },
                    onOpenCalendarDraft = { t, d, s -> viewModel.openCalendarDraft(t, d, s) },
                    onSaveNote = { viewModel.saveNote(it) },
                    onDeleteNote = { viewModel.deleteNote(it) },
                    onScheduleReminder = { t, n, m -> viewModel.scheduleReminder(t, n, m) },
                    onToggleReminder = { viewModel.toggleReminder(it) },
                    onDeleteReminder = { viewModel.deleteReminder(it) },
                    onSaveTask = { viewModel.saveTask(it) },
                    onToggleTask = { viewModel.toggleTask(it) },
                    onDeleteTask = { viewModel.deleteTask(it) },
                    onEnqueueJob = { t, p, m -> viewModel.enqueueBackgroundJob(t, p, m) },
                    onCancelJob = { viewModel.cancelBackgroundJob(it) },
                    onDeleteJob = { viewModel.deleteBackgroundJob(it) },
                    onSaveCommand = { viewModel.saveCustomCommand(it) },
                    onDeleteCommand = { viewModel.deleteCustomCommand(it) },
                    onNotify = { viewModel.showMessage(it) }
                )

                MainTab.MEMORY -> MemoryScreen(
                    settings = settings,
                    memories = memories,
                    onToggleMemory = { viewModel.updateMemoryEnabled(it) },
                    onSaveMemory = { viewModel.saveMemory(it) },
                    onDeleteMemory = { viewModel.deleteMemory(it) },
                    onClearAll = { viewModel.clearAllMemories() },
                    onExportBackup = { viewModel.exportMemoriesToUri(it) },
                    onImportBackup = { viewModel.importMemoriesFromUri(it) }
                )

                MainTab.SETTINGS -> SettingsScreen(
                    settings = settings,
                    maskedApiKey = uiState.maskedApiKey,
                    connectionResult = uiState.connectionTestResult,
                    isTestingConnection = uiState.isTestingConnection,
                    availableModels = uiState.availableModels,
                    isLoadingModels = uiState.isLoadingModels,
                    voiceState = voiceState,
                    accessibilityConnected = accessibilityConnected,
                    onSaveApiKey = { viewModel.saveApiKey(it) },
                    onTestConnection = { viewModel.testGeminiConnection() },
                    onRefreshModels = { viewModel.refreshGeminiModels() },
                    onSelectModel = { viewModel.updateModel(it) },
                    onSelectPersonality = { viewModel.selectPersonality(it, persistDefault = true) },
                    onToggleAutoSwitch = { viewModel.updateAutoSwitch(it) },
                    onUpdateNickname = { viewModel.updateNickname(it) },
                    onUpdateLanguage = { viewModel.updateLanguage(it) },
                    onUpdateCustomPrompt = { viewModel.updateCustomPrompt(it) },
                    onUpdateModelParams = { t, m -> viewModel.updateModelParams(t, m) },
                    onToggleMemory = { viewModel.updateMemoryEnabled(it) },
                    onUpdateVoice = { n, r, p, c -> viewModel.updateVoice(n, r, p, c) },
                    onRefreshVoices = { viewModel.refreshVoices() },
                    onUpdateSecurityLevel = { viewModel.updateSecurityLevel(it) },
                    onSavePin = { viewModel.savePin(it) },
                    onClearPin = { viewModel.clearPin() },
                    onSaveVoiceProfile = { viewModel.saveVoiceProfileLabel(it) },
                    onToggleBgNotifications = { viewModel.updateBackgroundNotifications(it) },
                    onOpenAccessibilitySettings = { viewModel.openAccessibilitySettings() },
                    onOpenAppSettings = { viewModel.openAppSettings() }
                )
            }
        }
    }

    // Voice Guardian PIN Gate Dialog
    val pinAction = uiState.pendingPinProtectedAction
    if (pinAction != null) {
        var pin by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { viewModel.cancelPinPrompt() },
            title = { Text("Voice Guardian Verification") },
            text = {
                Column {
                    Text("Enter your PIN to authorize: ${pinAction.label}")
                    OutlinedTextField(
                        value = pin,
                        onValueChange = { if (it.all(Char::isDigit) && it.length <= 12) pin = it },
                        label = { Text("PIN") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true
                    )
                    uiState.pinError?.let { Text(it, color = LisaColors.DangerRed) }
                }
            },
            confirmButton = {
                Button(onClick = { viewModel.verifyPinAndExecute(pin) }) { Text("Authorize") }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.cancelPinPrompt() }) { Text("Cancel") }
            }
        )
    }
}
