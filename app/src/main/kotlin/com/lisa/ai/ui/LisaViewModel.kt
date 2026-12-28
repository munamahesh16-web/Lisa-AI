package com.lisa.ai.ui

import android.app.Application
import android.content.Context
import android.net.Uri
import android.util.Base64
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import com.lisa.ai.LisaApp
import com.lisa.ai.core.accessibility.InstalledAppInfo
import com.lisa.ai.core.accessibility.LisaAccessibilityService
import com.lisa.ai.core.common.ActionExecutionResult
import com.lisa.ai.core.common.AppActionProposal
import com.lisa.ai.core.common.BackgroundJobItem
import com.lisa.ai.core.common.ChatMessage
import com.lisa.ai.core.common.ConnectionTestResult
import com.lisa.ai.core.common.CustomCommandItem
import com.lisa.ai.core.common.GeminiModelInfo
import com.lisa.ai.core.common.JobStatus
import com.lisa.ai.core.common.LanguagePref
import com.lisa.ai.core.common.LisaSettings
import com.lisa.ai.core.common.MemoryItem
import com.lisa.ai.core.common.MessageRole
import com.lisa.ai.core.common.NoteItem
import com.lisa.ai.core.common.PersonalityMode
import com.lisa.ai.core.common.ReminderItem
import com.lisa.ai.core.common.ScreenElementInfo
import com.lisa.ai.core.common.SecurityLevel
import com.lisa.ai.core.common.TaskItem
import com.lisa.ai.core.database.MemoryBackupCodec
import com.lisa.ai.core.network.GeminiImagePart
import com.lisa.ai.core.network.WeatherReport
import com.lisa.ai.core.security.PinHasher
import com.lisa.ai.core.voice.VoiceUiState
import com.lisa.ai.workers.BackgroundAiWorker
import com.lisa.ai.workers.ReminderWorker
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID
import java.util.concurrent.TimeUnit

data class ToolUiState(
    val codeOutput: String = "",
    val codeLoading: Boolean = false,
    val codeError: String? = null,
    val translateOutput: String = "",
    val translateLoading: Boolean = false,
    val translateError: String? = null,
    val creatorOutput: String = "",
    val creatorLoading: Boolean = false,
    val creatorError: String? = null,
    val docFileName: String = "",
    val docTextPreview: String = "",
    val docAnswer: String = "",
    val docLoading: Boolean = false,
    val docError: String? = null,
    val weatherReport: WeatherReport? = null,
    val weatherLoading: Boolean = false,
    val weatherError: String? = null,
    val screenText: String = "",
    val screenElements: List<ScreenElementInfo> = emptyList(),
    val installedApps: List<InstalledAppInfo> = emptyList(),
    val lastActionFeedback: String? = null
)

data class LisaMainState(
    val activeMode: PersonalityMode = PersonalityMode.GIRLFRIEND,
    val isSending: Boolean = false,
    val switchedBanner: String? = null,
    val pendingActionsByMessageId: Map<Long, AppActionProposal> = emptyMap(),
    val latestVoiceReply: String = "",
    val connectionTestResult: ConnectionTestResult? = null,
    val isTestingConnection: Boolean = false,
    val availableModels: List<GeminiModelInfo> = LisaSettings.FALLBACK_MODELS,
    val isLoadingModels: Boolean = false,
    val maskedApiKey: String = "Not configured",
    val snackMessage: String? = null,
    val pendingPinProtectedAction: AppActionProposal? = null,
    val pinError: String? = null
)

class LisaViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as LisaApp
    private val container = app.container
    private val repo = container.repository
    private val settingsRepo = container.settingsRepository
    private val brain = container.brain
    private val speech = container.speechManager
    private val phone = container.phoneController
    private val workManager = WorkManager.getInstance(application)

    val settings: StateFlow<LisaSettings> = settingsRepo.settingsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, LisaSettings())

    val messages: StateFlow<List<ChatMessage>> = repo.observeMessages()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val memories: StateFlow<List<MemoryItem>> = repo.observeMemories()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val notes: StateFlow<List<NoteItem>> = repo.observeNotes()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val reminders: StateFlow<List<ReminderItem>> = repo.observeReminders()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val tasks: StateFlow<List<TaskItem>> = repo.observeTasks()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val jobs: StateFlow<List<BackgroundJobItem>> = repo.observeJobs()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val customCommands: StateFlow<List<CustomCommandItem>> = repo.observeCustomCommands()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val voiceState: StateFlow<VoiceUiState> = speech.state
    val accessibilityConnected: StateFlow<Boolean> = LisaAccessibilityService.connected

    private val _uiState = MutableStateFlow(LisaMainState())
    val uiState: StateFlow<LisaMainState> = _uiState.asStateFlow()

    private val _toolState = MutableStateFlow(ToolUiState())
    val toolState: StateFlow<ToolUiState> = _toolState.asStateFlow()

    init {
        viewModelScope.launch {
            val s = settingsRepo.getSettings()
            _uiState.update { it.copy(activeMode = s.defaultPersonality) }
            refreshMaskedKey()
            speech.applyVoiceSettings(s.language, s.voiceName, s.speechRate, s.speechPitch)
        }
        viewModelScope.launch {
            settings.collect { s ->
                speech.applyVoiceSettings(s.language, s.voiceName, s.speechRate, s.speechPitch)
            }
        }
        refreshInstalledApps()
    }

    fun selectPersonality(mode: PersonalityMode, persistDefault: Boolean = false) {
        _uiState.update { it.copy(activeMode = mode, switchedBanner = "Switched to ${mode.displayName}") }
        if (persistDefault) {
            viewModelScope.launch { settingsRepo.updateDefaultPersonality(mode) }
        }
    }

    fun clearBanner() {
        _uiState.update { it.copy(switchedBanner = null, snackMessage = null) }
    }

    fun showMessage(msg: String) {
        _uiState.update { it.copy(snackMessage = msg) }
    }

    fun sendChatMessage(text: String, imageUri: Uri? = null, speakReply: Boolean = false) {
        val trimmed = text.trim()
        if (trimmed.isEmpty() && imageUri == null) return
        val prompt = trimmed.ifEmpty { "Please describe and explain this image." }

        viewModelScope.launch {
            _uiState.update { it.copy(isSending = true) }
            val imagePart = imageUri?.let { readImageAsBase64(app, it) }
            val reply = brain.processMessage(
                userText = prompt,
                currentMode = _uiState.value.activeMode,
                imagePart = imagePart,
                saveToHistory = true
            )
            // Attach pending action to the latest assistant message if present
            val recent = repo.getRecentMessages(limit = 3)
            val lastAssistantId = recent.lastOrNull { it.role == MessageRole.ASSISTANT }?.id
            val updatedPending = _uiState.value.pendingActionsByMessageId.toMutableMap()
            val proposed = reply.proposedAction
            if (lastAssistantId != null && proposed != null) {
                updatedPending[lastAssistantId] = proposed
            }
            _uiState.update {
                it.copy(
                    activeMode = reply.resolvedMode,
                    isSending = false,
                    switchedBanner = if (reply.modeSwitched) "Auto-switched to ${reply.resolvedMode.displayName}" else null,
                    pendingActionsByMessageId = updatedPending,
                    latestVoiceReply = reply.message.content
                )
            }
            if (speakReply) {
                val shouldContinue = settings.value.continuousVoiceMode
                speech.speak(reply.message.content) {
                    if (shouldContinue) startVoiceInput()
                }
            }
        }
    }

    fun startVoiceInput() {
        speech.startListening(settings.value.language) { transcript ->
            sendChatMessage(transcript, speakReply = true)
        }
    }

    fun stopVoiceInput() = speech.stopListening()
    fun speakText(text: String) = speech.speak(text)
    fun stopSpeaking() = speech.stopSpeaking()
    fun refreshVoices() = speech.refreshVoices()
    fun clearVoiceError() = speech.clearError()

    fun executeProposal(proposal: AppActionProposal, messageId: Long? = null, bypassPin: Boolean = false) {
        val currentSettings = settings.value
        val needsPin = !bypassPin && currentSettings.hasPin && when (currentSettings.securityLevel) {
            SecurityLevel.STANDARD -> false
            SecurityLevel.STRICT -> proposal is AppActionProposal.DraftWhatsApp ||
                proposal is AppActionProposal.DraftEmail ||
                proposal is AppActionProposal.ReadScreen ||
                proposal is AppActionProposal.ClickElement
            SecurityLevel.PARANOID -> true
        }
        if (needsPin) {
            _uiState.update { it.copy(pendingPinProtectedAction = proposal, pinError = null) }
            return
        }

        viewModelScope.launch {
            val result: ActionExecutionResult = when (proposal) {
                is AppActionProposal.CreateNote -> {
                    repo.saveNote(NoteItem(title = proposal.title, content = proposal.content))
                    ActionExecutionResult(true, "Saved note: ${proposal.title}")
                }
                is AppActionProposal.CreateReminder -> {
                    scheduleReminder(proposal.title, "Voice reminder from Lisa AI", proposal.minutesFromNow)
                    ActionExecutionResult(true, "Reminder set for ${proposal.minutesFromNow} min from now.")
                }
                is AppActionProposal.ReadScreen -> {
                    val res = phone.readScreen()
                    if (res.success && proposal.summarizeWithAi) {
                        val summary = brain.runToolPrompt(
                            systemInstruction = "Explain what is visible on this Android screen concisely and helpfully.",
                            prompt = "Visible screen text:\n${res.message}"
                        ).getOrElse { res.message }
                        _toolState.update { it.copy(screenText = summary) }
                        ActionExecutionResult(true, summary)
                    } else {
                        if (res.success) _toolState.update { it.copy(screenText = res.message) }
                        res
                    }
                }
                else -> phone.executeAction(proposal)
            }

            if (messageId != null) {
                _uiState.update {
                    it.copy(pendingActionsByMessageId = it.pendingActionsByMessageId - messageId)
                }
            }
            _toolState.update { it.copy(lastActionFeedback = result.message) }
            _uiState.update { it.copy(snackMessage = result.message) }
        }
    }

    fun dismissPendingAction(messageId: Long) {
        _uiState.update { it.copy(pendingActionsByMessageId = it.pendingActionsByMessageId - messageId) }
    }

    fun verifyPinAndExecute(pin: String) {
        val pending = _uiState.value.pendingPinProtectedAction ?: return
        viewModelScope.launch {
            if (settingsRepo.verifyPin(pin)) {
                _uiState.update { it.copy(pendingPinProtectedAction = null, pinError = null) }
                executeProposal(pending, bypassPin = true)
            } else {
                _uiState.update { it.copy(pinError = "Incorrect PIN. Try again.") }
            }
        }
    }

    fun cancelPinPrompt() {
        _uiState.update { it.copy(pendingPinProtectedAction = null, pinError = null) }
    }

    fun clearChat() {
        viewModelScope.launch {
            repo.clearChat()
            _uiState.update { it.copy(pendingActionsByMessageId = emptyMap(), snackMessage = "Conversation history cleared.") }
        }
    }

    // --- Settings & Gemini ---
    fun saveApiKey(rawKey: String) {
        viewModelScope.launch {
            settingsRepo.saveApiKey(rawKey)
            refreshMaskedKey()
            _uiState.update {
                it.copy(
                    connectionTestResult = null,
                    snackMessage = if (rawKey.isBlank()) "API key removed." else "Gemini API key encrypted with Android Keystore and saved."
                )
            }
        }
    }

    fun refreshMaskedKey() {
        viewModelScope.launch {
            val raw = settingsRepo.getDecryptedApiKey()
            _uiState.update { it.copy(maskedApiKey = PinHasher.maskApiKey(raw)) }
        }
    }

    fun testGeminiConnection() {
        viewModelScope.launch {
            _uiState.update { it.copy(isTestingConnection = true, connectionTestResult = null) }
            val key = settingsRepo.getDecryptedApiKey()
            val model = settings.value.selectedModel
            val result = container.geminiClient.testConnection(
                key,
                model,
                onModelResolved = { newModel ->
                    viewModelScope.launch { settingsRepo.updateSelectedModel(newModel) }
                }
            )
            _uiState.update { it.copy(isTestingConnection = false, connectionTestResult = result) }
        }
    }

    fun refreshGeminiModels() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingModels = true) }
            val key = settingsRepo.getDecryptedApiKey()
            val res = container.geminiClient.listModels(key)
            res.fold(
                onSuccess = { models ->
                    val list = models.ifEmpty { LisaSettings.FALLBACK_MODELS }
                    _uiState.update {
                        it.copy(
                            isLoadingModels = false,
                            availableModels = list,
                            snackMessage = "Loaded ${list.size} available Gemini models."
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            isLoadingModels = false,
                            snackMessage = err.message ?: "Could not fetch models."
                        )
                    }
                }
            )
        }
    }

    fun updateModel(id: String) = viewModelScope.launch { settingsRepo.updateSelectedModel(id) }
    fun updateAutoSwitch(enabled: Boolean) = viewModelScope.launch { settingsRepo.updateAutoSwitch(enabled) }
    fun updateLanguage(lang: LanguagePref) = viewModelScope.launch { settingsRepo.updateLanguage(lang) }
    fun updateNickname(name: String) = viewModelScope.launch { settingsRepo.updateNickname(name) }
    fun updateCustomPrompt(prompt: String) = viewModelScope.launch { settingsRepo.updateCustomSystemPrompt(prompt) }
    fun updateModelParams(temp: Float, maxTokens: Int) = viewModelScope.launch { settingsRepo.updateModelParams(temp, maxTokens) }
    fun updateMemoryEnabled(enabled: Boolean) = viewModelScope.launch { settingsRepo.updateMemoryEnabled(enabled) }
    fun updateVoice(voiceName: String, rate: Float, pitch: Float, continuous: Boolean) =
        viewModelScope.launch { settingsRepo.updateVoiceSettings(voiceName, rate, pitch, continuous) }
    fun updateSecurityLevel(level: SecurityLevel) = viewModelScope.launch { settingsRepo.updateSecurityLevel(level) }
    fun updateBackgroundNotifications(enabled: Boolean) = viewModelScope.launch { settingsRepo.updateBackgroundNotifications(enabled) }
    fun saveVoiceProfileLabel(label: String) = viewModelScope.launch {
        settingsRepo.updateVoiceProfileLabel(label)
        showMessage("Voice profile label saved (PIN fallback always protects sensitive actions).")
    }

    fun savePin(pin: String) {
        viewModelScope.launch {
            runCatching { settingsRepo.savePin(pin) }
                .onSuccess { showMessage("Voice Guardian PIN saved securely.") }
                .onFailure { showMessage(it.message ?: "Invalid PIN (use 4-12 digits).") }
        }
    }

    fun clearPin() = viewModelScope.launch {
        settingsRepo.clearPin()
        showMessage("Voice Guardian PIN cleared.")
    }

    // --- Memory ---
    fun saveMemory(item: MemoryItem) = viewModelScope.launch {
        repo.saveMemory(item)
        showMessage("Memory saved.")
    }

    fun deleteMemory(item: MemoryItem) = viewModelScope.launch { repo.deleteMemory(item) }
    fun clearAllMemories() = viewModelScope.launch {
        repo.clearAllMemories()
        showMessage("All memories deleted.")
    }

    fun exportMemoriesToUri(uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                val json = MemoryBackupCodec.encode(repo.getAllMemories())
                app.contentResolver.openOutputStream(uri)?.use { it.write(json.toByteArray(Charsets.UTF_8)) }
                    ?: error("Unable to open destination file.")
            }.onSuccess { showMessage("Memories exported as JSON backup.") }
                .onFailure { showMessage("Export failed: ${it.message}") }
        }
    }

    fun importMemoriesFromUri(uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                val json = app.contentResolver.openInputStream(uri)?.use {
                    it.bufferedReader().readText()
                } ?: error("Unable to read backup file.")
                val items = MemoryBackupCodec.decode(json).getOrThrow()
                items.forEach { repo.saveMemory(it) }
                items.size
            }.onSuccess { count -> showMessage("Imported $count memories.") }
                .onFailure { showMessage("Import failed: ${it.message}") }
        }
    }

    // --- Notes, Reminders, Tasks, Custom Commands ---
    fun saveNote(item: NoteItem) = viewModelScope.launch {
        repo.saveNote(item)
        showMessage("Note saved.")
    }
    fun deleteNote(item: NoteItem) = viewModelScope.launch { repo.deleteNote(item) }

    fun scheduleReminder(title: String, notes: String, delayMinutes: Long) {
        viewModelScope.launch {
            val safeDelay = delayMinutes.coerceAtLeast(1L)
            val triggerAt = System.currentTimeMillis() + safeDelay * 60_000L
            val request = OneTimeWorkRequestBuilder<ReminderWorker>()
                .setInitialDelay(safeDelay, TimeUnit.MINUTES)
                .setInputData(
                    workDataOf(
                        ReminderWorker.KEY_REMINDER_TITLE to title,
                        ReminderWorker.KEY_REMINDER_NOTES to notes
                    )
                )
                .build()
            workManager.enqueue(request)
            repo.saveReminder(
                ReminderItem(
                    title = title,
                    notes = notes,
                    triggerAtMillis = triggerAt,
                    workRequestId = request.id.toString()
                )
            )
            showMessage("Reminder scheduled in $safeDelay min.")
        }
    }

    fun toggleReminder(item: ReminderItem) = viewModelScope.launch {
        repo.setReminderCompleted(item.id, !item.isCompleted)
    }

    fun deleteReminder(item: ReminderItem) = viewModelScope.launch {
        if (item.workRequestId.isNotBlank()) {
            runCatching { workManager.cancelWorkById(UUID.fromString(item.workRequestId)) }
        }
        repo.deleteReminder(item)
    }

    fun saveTask(item: TaskItem) = viewModelScope.launch { repo.saveTask(item) }
    fun toggleTask(item: TaskItem) = viewModelScope.launch { repo.setTaskDone(item.id, !item.isDone) }
    fun deleteTask(item: TaskItem) = viewModelScope.launch { repo.deleteTask(item) }

    fun saveCustomCommand(item: CustomCommandItem) = viewModelScope.launch {
        repo.saveCustomCommand(item)
        showMessage("Custom command saved.")
    }
    fun deleteCustomCommand(item: CustomCommandItem) = viewModelScope.launch { repo.deleteCustomCommand(item) }

    // --- Background AI Tasks (WorkManager) ---
    fun enqueueBackgroundJob(title: String, prompt: String, mode: PersonalityMode) {
        viewModelScope.launch {
            val jobId = repo.saveJob(
                BackgroundJobItem(
                    title = title.trim().ifEmpty { prompt.take(32) },
                    prompt = prompt.trim(),
                    mode = mode,
                    status = JobStatus.QUEUED,
                    progress = 5
                )
            )
            val request = OneTimeWorkRequestBuilder<BackgroundAiWorker>()
                .setConstraints(
                    Constraints.Builder()
                        .setRequiredNetworkType(NetworkType.CONNECTED)
                        .build()
                )
                .setInputData(workDataOf(BackgroundAiWorker.KEY_JOB_ID to jobId))
                .build()
            repo.updateJobWorkId(jobId, request.id.toString())
            workManager.enqueueUniqueWork(
                "lisa_job_$jobId",
                ExistingWorkPolicy.REPLACE,
                request
            )
            showMessage("Queued background AI task '$title'. You'll be notified when done.")
        }
    }

    fun cancelBackgroundJob(job: BackgroundJobItem) = viewModelScope.launch {
        if (job.workRequestId.isNotBlank()) {
            runCatching { workManager.cancelWorkById(UUID.fromString(job.workRequestId)) }
        }
        repo.updateJobState(job.id, JobStatus.CANCELLED, job.progress, job.resultText, "Cancelled by user")
    }

    fun deleteBackgroundJob(job: BackgroundJobItem) = viewModelScope.launch {
        if (job.workRequestId.isNotBlank()) {
            runCatching { workManager.cancelWorkById(UUID.fromString(job.workRequestId)) }
        }
        repo.deleteJob(job)
    }

    // --- AI Tools ---
    fun runCodingStudio(language: String, taskType: String, prompt: String) {
        viewModelScope.launch {
            _toolState.update { it.copy(codeLoading = true, codeError = null) }
            val res = brain.runToolPrompt(
                systemInstruction = "You are Moon Coding Studio inside Lisa AI. Produce clean, complete, well-commented $language code for the user's request ($taskType). Never claim you executed code on the phone; note that code must be reviewed and run in a safe sandbox or IDE.",
                prompt = prompt,
                temperature = 0.25f,
                maxTokens = 2048
            )
            res.fold(
                onSuccess = { out -> _toolState.update { it.copy(codeLoading = false, codeOutput = out) } },
                onFailure = { err -> _toolState.update { it.copy(codeLoading = false, codeError = err.message) } }
            )
        }
    }

    fun runTranslator(sourceText: String, targetLang: String) {
        viewModelScope.launch {
            _toolState.update { it.copy(translateLoading = true, translateError = null) }
            val res = brain.runToolPrompt(
                systemInstruction = "You are a fluent multilingual translator specializing in Hindi, English, Odia, and world languages. Return the natural translation clearly, followed by a brief pronunciation guide if helpful.",
                prompt = "Translate the following into $targetLang:\n\n$sourceText",
                temperature = 0.2f
            )
            res.fold(
                onSuccess = { out -> _toolState.update { it.copy(translateLoading = false, translateOutput = out) } },
                onFailure = { err -> _toolState.update { it.copy(translateLoading = false, translateError = err.message) } }
            )
        }
    }

    fun runCreatorStudio(format: String, topic: String) {
        viewModelScope.launch {
            _toolState.update { it.copy(creatorLoading = true, creatorError = null) }
            val res = brain.runToolPrompt(
                systemInstruction = "You are Moon AI Creator Studio. Generate high-impact, creative, ready-to-use content in the requested format ($format). Match the user's language (English, Hindi, or Odia).",
                prompt = topic,
                temperature = 0.85f
            )
            res.fold(
                onSuccess = { out -> _toolState.update { it.copy(creatorLoading = false, creatorOutput = out) } },
                onFailure = { err -> _toolState.update { it.copy(creatorLoading = false, creatorError = err.message) } }
            )
        }
    }

    fun loadDocument(uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                val cr = app.contentResolver
                val mime = cr.getType(uri).orEmpty()
                val name = uri.lastPathSegment?.substringAfterLast('/') ?: "document"
                val text = if (mime.contains("pdf")) {
                    val bytes = cr.openInputStream(uri)?.use { it.readBytes() } ?: ByteArray(0)
                    extractSimplePdfText(bytes).ifBlank {
                        "Binary PDF loaded (${bytes.size / 1024} KB). Plain-text extraction is limited for compressed PDFs; paste text or ask a question with a text/markdown/source file."
                    }
                } else {
                    cr.openInputStream(uri)?.use { it.bufferedReader().readText() }.orEmpty().take(18_000)
                }
                name to text
            }.onSuccess { (name, text) ->
                _toolState.update { it.copy(docFileName = name, docTextPreview = text, docError = null, docAnswer = "") }
            }.onFailure { err ->
                _toolState.update { it.copy(docError = "Could not read file: ${err.message}") }
            }
        }
    }

    fun askAboutDocument(question: String) {
        val doc = _toolState.value.docTextPreview
        if (doc.isBlank()) {
            _toolState.update { it.copy(docError = "Select a file or paste document text first.") }
            return
        }
        viewModelScope.launch {
            _toolState.update { it.copy(docLoading = true, docError = null) }
            val res = brain.runToolPrompt(
                systemInstruction = "Answer accurately based ONLY on the provided document excerpt. If details are missing, say so.",
                prompt = "Document:\n${doc.take(14_000)}\n\nRequest: $question"
            )
            res.fold(
                onSuccess = { out -> _toolState.update { it.copy(docLoading = false, docAnswer = out) } },
                onFailure = { err -> _toolState.update { it.copy(docLoading = false, docError = err.message) } }
            )
        }
    }

    fun fetchWeather(city: String) {
        viewModelScope.launch {
            _toolState.update { it.copy(weatherLoading = true, weatherError = null) }
            val res = container.weatherClient.getWeather(city)
            res.fold(
                onSuccess = { report -> _toolState.update { it.copy(weatherLoading = false, weatherReport = report) } },
                onFailure = { err -> _toolState.update { it.copy(weatherLoading = false, weatherError = err.message) } }
            )
        }
    }

    fun refreshInstalledApps() {
        viewModelScope.launch(Dispatchers.IO) {
            val apps = phone.listInstalledApps()
            _toolState.update { it.copy(installedApps = apps) }
        }
    }

    fun inspectCurrentScreen() {
        val service = LisaAccessibilityService.getInstance()
        if (service == null) {
            _toolState.update { it.copy(lastActionFeedback = "Enable Accessibility permission first in Settings.") }
            return
        }
        val elements = service.inspectScreenElements(60)
        val text = service.readVisibleScreenText()
        _toolState.update {
            it.copy(
                screenElements = elements,
                screenText = text.ifBlank { "No text elements exposed by current window." },
                lastActionFeedback = "Read ${elements.size} UI elements (user-authorized)."
            )
        }
    }

    fun launchInstalledApp(appInfo: InstalledAppInfo) {
        val res = phone.launchPackage(appInfo.packageName, appInfo.label)
        _toolState.update { it.copy(lastActionFeedback = res.message) }
        showMessage(res.message)
    }

    fun runPhoneAction(proposal: AppActionProposal) = executeProposal(proposal)
    fun setVolumePercent(percent: Int) {
        val res = phone.setVolumePercent(percent)
        _toolState.update { it.copy(lastActionFeedback = res.message) }
    }
    fun getVolumePercent(): Int = phone.getVolumePercent()
    fun openAccessibilitySettings() = phone.openAccessibilitySettings()
    fun openAppSettings() = phone.openAppSettings()
    fun openUrl(url: String) {
        val res = phone.openUrl(url)
        showMessage(res.message)
    }
    fun openCalendarDraft(title: String, desc: String, startMillis: Long) {
        val res = phone.openCalendarEventDraft(title, desc, startMillis)
        showMessage(res.message)
    }

    override fun onCleared() {
        super.onCleared()
        speech.release()
    }

    private suspend fun readImageAsBase64(context: Context, uri: Uri): GeminiImagePart? =
        withContext(Dispatchers.IO) {
            runCatching {
                val mime = context.contentResolver.getType(uri) ?: "image/jpeg"
                val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                    ?: return@runCatching null
                if (bytes.size > 4 * 1024 * 1024) return@runCatching null
                GeminiImagePart(mime, Base64.encodeToString(bytes, Base64.NO_WRAP))
            }.getOrNull()
        }

    /** Lightweight printable-ASCII extraction for uncompressed PDF text streams. */
    private fun extractSimplePdfText(bytes: ByteArray): String {
        val raw = String(bytes, Charsets.ISO_8859_1)
        val matches = Regex("""\(([^()]{3,160})\)\s*Tj""").findAll(raw)
        return matches.map { it.groupValues[1] }.take(200).joinToString(" ").trim()
    }
}
