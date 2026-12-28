package com.lisa.ai.core.ai

import com.lisa.ai.core.common.AppActionProposal
import com.lisa.ai.core.common.ChatMessage
import com.lisa.ai.core.common.CustomCommandItem
import com.lisa.ai.core.common.IntentClassifier
import com.lisa.ai.core.common.LisaSettings
import com.lisa.ai.core.common.MessageRole
import com.lisa.ai.core.common.PersonalityMode
import com.lisa.ai.core.database.LisaRepository
import com.lisa.ai.core.network.GeminiApiClient
import com.lisa.ai.core.network.GeminiImagePart
import com.lisa.ai.core.network.GeminiRequest
import com.lisa.ai.core.security.SettingsRepository

data class BrainReply(
    val message: ChatMessage,
    val resolvedMode: PersonalityMode,
    val modeSwitched: Boolean,
    val proposedAction: AppActionProposal?
)

class LisaBrain(
    private val geminiClient: GeminiApiClient,
    private val repository: LisaRepository,
    private val settingsRepository: SettingsRepository
) {

    suspend fun processMessage(
        userText: String,
        currentMode: PersonalityMode,
        imagePart: GeminiImagePart? = null,
        saveToHistory: Boolean = true
    ): BrainReply {
        val settings = settingsRepository.getSettings()
        val apiKey = settingsRepository.getDecryptedApiKey()
        val detectedMode = IntentClassifier.detectMode(userText, currentMode, settings.autoSwitchPersonality)
        val switched = detectedMode != currentMode

        // Match custom voice commands first
        val customAction = findCustomCommandAction(userText, repository.getAllCustomCommands())
        val proposedAction = customAction ?: IntentClassifier.extractAction(userText)

        if (saveToHistory) {
            repository.saveMessage(
                ChatMessage(
                    role = MessageRole.USER,
                    content = userText,
                    mode = detectedMode
                )
            )
        }

        // If user has no API key yet, still honor real local phone commands honestly!
        if (apiKey.isBlank()) {
            val fallbackText = if (proposedAction != null) {
                if (proposedAction.requiresConfirmation) {
                    "I understood your command: ${proposedAction.label}. Tap Confirm below to proceed safely. (Add your Gemini API key in Settings for full AI conversations.)"
                } else {
                    "Got it! Ready to run: ${proposedAction.label}. (Connect your Gemini API key in Settings to unlock full conversational intelligence.)"
                }
            } else {
                "Hi ${settings.nickname}! My phone controls work offline, and to chat with my Gemini AI brain please add your Google Gemini API key in Settings → Gemini API."
            }
            val assistantMsg = ChatMessage(
                role = MessageRole.ASSISTANT,
                content = fallbackText,
                mode = detectedMode,
                pendingAction = proposedAction,
                isError = proposedAction == null
            )
            if (saveToHistory) repository.saveMessage(assistantMsg)
            return BrainReply(assistantMsg, detectedMode, switched, proposedAction)
        }

        val memories = if (settings.memoryEnabled) repository.getAllMemories() else emptyList()
        val history = if (saveToHistory) repository.getRecentMessages(limit = 16) else emptyList()
        val systemPrompt = PersonalityPromptEngine.buildSystemPrompt(detectedMode, settings, memories)

        var resolvedModel: String? = null
        val result = geminiClient.generateReply(
            GeminiRequest(
                apiKey = apiKey,
                model = settings.selectedModel,
                systemPrompt = systemPrompt,
                history = history.dropLast(if (saveToHistory && history.isNotEmpty()) 1 else 0),
                userMessage = userText,
                temperature = settings.temperature,
                maxOutputTokens = settings.maxOutputTokens,
                imagePart = imagePart
            ),
            onModelResolved = { newModel -> resolvedModel = newModel }
        )
        resolvedModel?.let { settingsRepository.updateSelectedModel(it) }

        val assistantMsg = result.fold(
            onSuccess = { reply ->
                ChatMessage(
                    role = MessageRole.ASSISTANT,
                    content = reply,
                    mode = detectedMode,
                    pendingAction = proposedAction,
                    isError = false
                )
            },
            onFailure = { err ->
                ChatMessage(
                    role = MessageRole.ASSISTANT,
                    content = err.message ?: "Could not reach Gemini API.",
                    mode = detectedMode,
                    pendingAction = proposedAction,
                    isError = true
                )
            }
        )

        if (saveToHistory) repository.saveMessage(assistantMsg)
        return BrainReply(assistantMsg, detectedMode, switched, proposedAction)
    }

    suspend fun runToolPrompt(
        systemInstruction: String,
        prompt: String,
        imagePart: GeminiImagePart? = null,
        temperature: Float? = null,
        maxTokens: Int? = null
    ): Result<String> {
        val settings: LisaSettings = settingsRepository.getSettings()
        val apiKey = settingsRepository.getDecryptedApiKey()
        if (apiKey.isBlank()) {
            return Result.failure(IllegalStateException("Gemini API key is not set. Add it in Settings → Gemini API."))
        }
        return geminiClient.generateReply(
            GeminiRequest(
                apiKey = apiKey,
                model = settings.selectedModel,
                systemPrompt = systemInstruction,
                history = emptyList(),
                userMessage = prompt,
                temperature = temperature ?: settings.temperature,
                maxOutputTokens = maxTokens ?: settings.maxOutputTokens.coerceAtLeast(1536),
                imagePart = imagePart
            )
        )
    }

    private fun findCustomCommandAction(input: String, commands: List<CustomCommandItem>): AppActionProposal? {
        val lower = input.lowercase().trim()
        val match = commands.firstOrNull { lower.contains(it.phrase.lowercase().trim()) && it.phrase.isNotBlank() }
            ?: return null
        return when (match.actionType) {
            "OPEN_APP" -> AppActionProposal.OpenApp(
                appName = match.target,
                packageHint = IntentClassifier.knownAppPackageHint(match.target)
            )
            "YOUTUBE_SEARCH" -> AppActionProposal.SearchYouTube(match.target, musicApp = true)
            "WEB_SEARCH" -> AppActionProposal.WebSearch(match.target)
            else -> null
        }
    }
}
