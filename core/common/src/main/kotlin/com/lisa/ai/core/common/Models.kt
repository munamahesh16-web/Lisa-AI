package com.lisa.ai.core.common

enum class PersonalityMode(
    val id: String,
    val displayName: String,
    val subtitle: String,
    val accentHex: Long,
    val badge: String
) {
    GIRLFRIEND(
        id = "GIRLFRIEND",
        displayName = "Moon Girlfriend",
        subtitle = "Sweet, caring, romantic AI companion",
        accentHex = 0xFFF472B6,
        badge = "Girlfriend"
    ),
    ASSISTANT(
        id = "ASSISTANT",
        displayName = "Moon Assistant",
        subtitle = "Productivity, notes, reminders & research",
        accentHex = 0xFF8B5CF6,
        badge = "Assistant"
    ),
    JARVIS(
        id = "JARVIS",
        displayName = "Moon Jarvis",
        subtitle = "Voice commands, apps & phone control",
        accentHex = 0xFF38BDF8,
        badge = "Jarvis"
    );

    companion object {
        fun fromId(id: String?): PersonalityMode =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: GIRLFRIEND
    }
}

enum class LanguagePref(val code: String, val displayName: String, val bcp47: String) {
    AUTO("auto", "Auto (HI / EN / OR)", "en-IN"),
    ENGLISH("en", "English", "en-IN"),
    HINDI("hi", "हिन्दी (Hindi)", "hi-IN"),
    ODIA("or", "ଓଡ଼ିଆ (Odia)", "or-IN");

    companion object {
        fun fromCode(code: String?): LanguagePref =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: AUTO
    }
}

enum class SecurityLevel(val id: String, val displayName: String, val description: String) {
    STANDARD("STANDARD", "Standard", "Confirm sensitive actions (WhatsApp, email, delete)."),
    STRICT("STRICT", "Strict", "Require PIN for Jarvis control, memory wipe, and drafts."),
    PARANOID("PARANOID", "Maximum", "Require PIN for every action and screen inspection.");

    companion object {
        fun fromId(id: String?): SecurityLevel =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: STANDARD
    }
}

enum class JobStatus(val id: String) {
    QUEUED("QUEUED"),
    RUNNING("RUNNING"),
    COMPLETED("COMPLETED"),
    FAILED("FAILED"),
    CANCELLED("CANCELLED");

    companion object {
        fun fromId(id: String?): JobStatus =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: QUEUED
    }
}

enum class MessageRole {
    USER,
    ASSISTANT,
    SYSTEM
}

data class ChatMessage(
    val id: Long = 0L,
    val sessionId: String = "default",
    val role: MessageRole,
    val content: String,
    val mode: PersonalityMode,
    val timestamp: Long = System.currentTimeMillis(),
    val pendingAction: AppActionProposal? = null,
    val isError: Boolean = false
)

data class MemoryItem(
    val id: Long = 0L,
    val key: String,
    val value: String,
    val category: String = "Preference",
    val updatedAt: Long = System.currentTimeMillis()
)

data class NoteItem(
    val id: Long = 0L,
    val title: String,
    val content: String,
    val updatedAt: Long = System.currentTimeMillis()
)

data class ReminderItem(
    val id: Long = 0L,
    val title: String,
    val notes: String = "",
    val triggerAtMillis: Long,
    val isCompleted: Boolean = false,
    val workRequestId: String = ""
)

data class TaskItem(
    val id: Long = 0L,
    val title: String,
    val priority: String = "Normal",
    val isDone: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

data class BackgroundJobItem(
    val id: Long = 0L,
    val title: String,
    val prompt: String,
    val mode: PersonalityMode,
    val status: JobStatus,
    val progress: Int = 0,
    val resultText: String = "",
    val errorText: String = "",
    val workRequestId: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

data class CustomCommandItem(
    val id: Long = 0L,
    val phrase: String,
    val actionType: String, // OPEN_APP, YOUTUBE_SEARCH, SPEAK_REPLY, SWITCH_MODE, BACKGROUND_TASK
    val target: String,
    val createdAt: Long = System.currentTimeMillis()
)

data class GeminiModelInfo(
    val id: String,
    val displayName: String,
    val description: String = "",
    val supportsVision: Boolean = true
)

data class ConnectionTestResult(
    val success: Boolean,
    val message: String,
    val latencyMs: Long = 0L,
    val modelUsed: String = ""
)

data class LisaSettings(
    val selectedModel: String = DEFAULT_GEMINI_MODEL,
    val defaultPersonality: PersonalityMode = PersonalityMode.GIRLFRIEND,
    val autoSwitchPersonality: Boolean = true,
    val language: LanguagePref = LanguagePref.AUTO,
    val nickname: String = "Jaan",
    val customSystemPrompt: String = "",
    val temperature: Float = 0.7f,
    val maxOutputTokens: Int = 1024,
    val memoryEnabled: Boolean = true,
    val voiceName: String = "",
    val speechRate: Float = 1.0f,
    val speechPitch: Float = 1.05f,
    val continuousVoiceMode: Boolean = false,
    val backgroundNotificationsEnabled: Boolean = true,
    val securityLevel: SecurityLevel = SecurityLevel.STANDARD,
    val voiceProfileLabel: String = "",
    val hasApiKey: Boolean = false,
    val hasPin: Boolean = false
) {
    companion object {
        const val DEFAULT_GEMINI_MODEL = "gemini-3.5-flash-lite"
        val LEGACY_DEPRECATED_MODELS = setOf(
            "gemini-2.5-flash",
            "gemini-2.5-pro",
            "gemini-2.0-flash",
            "gemini-2.0-flash-lite",
            "gemini-1.5-flash",
            "gemini-1.5-pro",
            "gemini-3.5-flash"
        )
        val FALLBACK_MODELS = listOf(
            GeminiModelInfo("gemini-3.5-flash-lite", "Gemini 3.5 Flash-Lite", "Fast, low-cost & free-tier friendly (recommended)"),
            GeminiModelInfo("gemini-3.8-flash", "Gemini 3.8 Flash", "Latest intelligent Flash for chat, coding & agents"),
            GeminiModelInfo("gemini-3.6-flash", "Gemini 3.6 Flash", "Balanced speed and reasoning (free tier)"),
            GeminiModelInfo("gemini-helium", "Gemini Helium", "Newest high-speed flagship model (free tier)"),
            GeminiModelInfo("gemini-4-hydrogen", "Gemini 4 Hydrogen", "Everyday coding & agentic model (free tier)")
        )
    }
}

sealed class AppActionProposal(val label: String, val requiresConfirmation: Boolean) {
    data class OpenApp(val appName: String, val packageHint: String = "") :
        AppActionProposal("Open $appName", requiresConfirmation = false)

    data class SearchYouTube(val query: String, val musicApp: Boolean = false) :
        AppActionProposal("Search ${if (musicApp) "YouTube Music" else "YouTube"}: $query", requiresConfirmation = false)

    data class MediaControl(val command: MediaCommand) :
        AppActionProposal("Media: ${command.displayName}", requiresConfirmation = false)

    data class AdjustVolume(val direction: VolumeDirection) :
        AppActionProposal("Volume: ${direction.displayName}", requiresConfirmation = false)

    data class GlobalNav(val navAction: NavAction) :
        AppActionProposal("Navigate: ${navAction.displayName}", requiresConfirmation = false)

    data class ScrollScreen(val down: Boolean) :
        AppActionProposal("Scroll ${if (down) "down" else "up"}", requiresConfirmation = false)

    data class ReadScreen(val summarizeWithAi: Boolean = false) :
        AppActionProposal("Read visible screen text", requiresConfirmation = true)

    data class ClickElement(val textQuery: String) :
        AppActionProposal("Tap '$textQuery' on screen", requiresConfirmation = true)

    data class DraftWhatsApp(val phoneOrName: String, val message: String) :
        AppActionProposal("Draft WhatsApp message (approval required)", requiresConfirmation = true)

    data class DraftEmail(val recipient: String, val subject: String, val body: String) :
        AppActionProposal("Draft Email (approval required)", requiresConfirmation = true)

    data class CreateNote(val title: String, val content: String) :
        AppActionProposal("Save note: $title", requiresConfirmation = false)

    data class CreateReminder(val title: String, val minutesFromNow: Long) :
        AppActionProposal("Set reminder: $title", requiresConfirmation = false)

    data class WebSearch(val query: String) :
        AppActionProposal("Search web: $query", requiresConfirmation = false)

    data class OpenSettings(val section: String = "") :
        AppActionProposal("Open phone settings", requiresConfirmation = false)
}

enum class MediaCommand(val displayName: String) {
    PLAY_PAUSE("Play / Pause"),
    NEXT("Next track"),
    PREVIOUS("Previous track"),
    STOP("Stop")
}

enum class VolumeDirection(val displayName: String) {
    UP("Up"),
    DOWN("Down"),
    MUTE("Mute / Unmute")
}

enum class NavAction(val displayName: String) {
    HOME("Home"),
    BACK("Back"),
    RECENTS("Recents"),
    NOTIFICATIONS("Notifications")
}

data class ScreenElementInfo(
    val text: String,
    val contentDescription: String,
    val className: String,
    val isClickable: Boolean,
    val isEditable: Boolean,
    val boundsSummary: String
)

data class ActionExecutionResult(
    val success: Boolean,
    val message: String
)
