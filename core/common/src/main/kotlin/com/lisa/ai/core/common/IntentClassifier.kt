package com.lisa.ai.core.common

/**
 * Deterministic multilingual intent classifier and automatic personality switcher.
 * Supports English, Hindi/Hinglish, and Odia keywords without needing an extra API round trip.
 */
object IntentClassifier {

    private val jarvisKeywords = listOf(
        "open ", "launch ", "chalu karo", "kholo", "khol ", "kholiba", "khul ",
        "youtube", "whatsapp", "chrome", "camera", "gallery", "settings",
        "volume", "awaz", "awaaz", "sound", "mute", "unmute",
        "play ", "pause", "stop music", "band karo", "next song", "previous song",
        "gana chalao", "song play", "songs play", "gaana", "music",
        "go home", "go back", "scroll up", "scroll down", "read screen",
        "screen padho", "tap ", "click ", "search google", "jarvis"
    )

    private val assistantKeywords = listOf(
        "remind", "reminder", "note ", "save note", "task", "todo", "to-do",
        "schedule", "calendar", "weather", "mausam", "translate", "anuvad",
        "calculate", "calc", "code", "kotlin", "python", "java", "html", "css",
        "javascript", "debug", "fix error", "explain", "summarize", "pdf",
        "document", "research", "plan ", "email", "draft", "website", "apk",
        "assistant", "yaad dilana"
    )

    private val girlfriendKeywords = listOf(
        "miss you", "love you", "pyaar", "pyar", "jaan", "baby", "sweetheart",
        "bhala pae", "bhala lage", "manakatha", "lonely", "sad", "tired",
        "happy", "mood", "romantic", "cute", "good morning", "good night",
        "kaise ho", "kaisi ho", "kemiti acha", "feeling", "girlfriend", "hug",
        "thak gaya", "udas", "bore", "talk to me", "baat karo"
    )

    fun detectMode(input: String, currentMode: PersonalityMode, autoSwitch: Boolean): PersonalityMode {
        if (!autoSwitch) return currentMode
        val lower = input.lowercase().trim()
        if (lower.isEmpty()) return currentMode

        // Explicit manual override mentions
        if (lower.contains("moon jarvis") || lower.contains("jarvis mode")) return PersonalityMode.JARVIS
        if (lower.contains("moon assistant") || lower.contains("assistant mode")) return PersonalityMode.ASSISTANT
        if (lower.contains("moon girlfriend") || lower.contains("girlfriend mode")) return PersonalityMode.GIRLFRIEND

        val jarvisScore = jarvisKeywords.count { lower.contains(it) }
        val assistantScore = assistantKeywords.count { lower.contains(it) }
        val gfScore = girlfriendKeywords.count { lower.contains(it) }

        return when {
            jarvisScore > 0 && jarvisScore >= assistantScore && jarvisScore >= gfScore -> PersonalityMode.JARVIS
            assistantScore > 0 && assistantScore >= gfScore -> PersonalityMode.ASSISTANT
            gfScore > 0 -> PersonalityMode.GIRLFRIEND
            else -> currentMode
        }
    }

    /**
     * Extracts safe, actionable intents from user utterances in English / Hindi / Hinglish / Odia.
     * Sensitive actions (WhatsApp drafts, Email drafts, screen reads, screen taps) ALWAYS require confirmation.
     */
    fun extractAction(rawInput: String): AppActionProposal? {
        val text = rawInput.trim()
        val lower = text.lowercase()
            .replace(Regex("^(hey |hi |ok |okay )?(lisa|moon)[, ]+"), "")
            .trim()

        // Music & YouTube commands
        val isMusicCommand = lower.contains("youtube music") || lower.contains("yt music")
        val playPatterns = listOf(
            Regex("""^(?:play|search)\s+(.+?)\s+(?:on|in)\s+youtube(?:\s+music)?$"""),
            Regex("""^(.+?)\s+(?:ka\s+gana|ka\s+gaana|gana|gaana|song|songs)\s+(?:chalao|play karo|bajao|lagao)$"""),
            Regex("""^(?:chalao|play)\s+(.+?)\s+(?:gana|gaana|song|songs)$"""),
            Regex("""^play\s+(.+)$""")
        )
        for (pattern in playPatterns) {
            val match = pattern.find(lower)
            if (match != null) {
                val query = match.groupValues[1]
                    .replace(Regex("""\b(on youtube|in youtube|youtube music|yt music)\b"""), "")
                    .trim()
                if (query.isNotBlank() && query !in listOf("pause", "music", "song", "songs", "next", "previous")) {
                    return AppActionProposal.SearchYouTube(query, musicApp = isMusicCommand || query.contains("song"))
                }
            }
        }

        when {
            lower.contains("next song") || lower.contains("agla gana") || lower == "next track" || lower == "next" ->
                return AppActionProposal.MediaControl(MediaCommand.NEXT)
            lower.contains("previous song") || lower.contains("pichla gana") || lower == "previous track" ->
                return AppActionProposal.MediaControl(MediaCommand.PREVIOUS)
            lower.contains("pause music") || lower.contains("music pause") || lower.contains("gana roko") ->
                return AppActionProposal.MediaControl(MediaCommand.PLAY_PAUSE)
            lower.contains("stop music") || lower.contains("music band karo") || lower.contains("gana band karo") ->
                return AppActionProposal.MediaControl(MediaCommand.STOP)
            lower.contains("resume music") || lower.contains("play music") ->
                return AppActionProposal.MediaControl(MediaCommand.PLAY_PAUSE)
        }

        // Volume commands
        when {
            lower.contains("volume up") || lower.contains("awaz badhao") || lower.contains("awaaz badhao") || lower.contains("sound badhao") ->
                return AppActionProposal.AdjustVolume(VolumeDirection.UP)
            lower.contains("volume down") || lower.contains("awaz kam") || lower.contains("awaaz kam") || lower.contains("sound kam") ->
                return AppActionProposal.AdjustVolume(VolumeDirection.DOWN)
            lower == "mute" || lower.contains("mute volume") || lower.contains("unmute") ->
                return AppActionProposal.AdjustVolume(VolumeDirection.MUTE)
        }

        // Global navigation & screen actions
        when {
            lower == "go home" || lower == "home screen" || lower.contains("home jao") ->
                return AppActionProposal.GlobalNav(NavAction.HOME)
            lower == "go back" || lower == "back" || lower.contains("peeche jao") ->
                return AppActionProposal.GlobalNav(NavAction.BACK)
            lower.contains("recents") || lower.contains("recent apps") ->
                return AppActionProposal.GlobalNav(NavAction.RECENTS)
            lower.contains("notifications") || lower.contains("open notifications") ->
                return AppActionProposal.GlobalNav(NavAction.NOTIFICATIONS)
            lower.contains("scroll down") || lower.contains("neeche scroll") ->
                return AppActionProposal.ScrollScreen(down = true)
            lower.contains("scroll up") || lower.contains("upar scroll") ->
                return AppActionProposal.ScrollScreen(down = false)
            lower.contains("read screen") || lower.contains("screen padho") || lower.contains("what is on screen") || lower.contains("explain screen") ->
                return AppActionProposal.ReadScreen(summarizeWithAi = lower.contains("explain") || lower.contains("what is"))
        }

        // Tap visible element
        val tapMatch = Regex("""^(?:tap|click)\s+(?:on\s+)?(.+)$""").find(lower)
        if (tapMatch != null) {
            val target = tapMatch.groupValues[1].trim()
            if (target.isNotBlank()) return AppActionProposal.ClickElement(target)
        }

        // Open known or generic apps
        val openPatterns = listOf(
            Regex("""^(?:open|launch|start)\s+(.+)$"""),
            Regex("""^(.+?)\s+(?:kholo|khol|chalu karo|kholiba)$""")
        )
        for (pattern in openPatterns) {
            val match = pattern.find(lower)
            if (match != null) {
                val app = match.groupValues[1].trim().removePrefix("the ").removePrefix("app ").trim()
                if (app.contains("setting")) return AppActionProposal.OpenSettings()
                val hint = knownAppPackageHint(app)
                if (app.isNotBlank()) return AppActionProposal.OpenApp(app.replaceFirstChar { it.uppercase() }, hint)
            }
        }

        // Web search
        val searchMatch = Regex("""^(?:search google for|google search|search web for|search for)\s+(.+)$""").find(lower)
        if (searchMatch != null) {
            val q = searchMatch.groupValues[1].trim()
            if (q.isNotBlank()) return AppActionProposal.WebSearch(q)
        }

        // WhatsApp draft (always requires explicit confirmation!)
        val waMatch = Regex("""^(?:send |draft )?(?:a )?whatsapp (?:message )?to\s+(.+?)(?:\s+saying|\s*:\s*|\s+that\s+)(.+)$""", RegexOption.IGNORE_CASE)
            .find(text.replace(Regex("^(hey |hi |ok |okay )?(lisa|moon)[, ]+", RegexOption.IGNORE_CASE), ""))
        if (waMatch != null) {
            return AppActionProposal.DraftWhatsApp(waMatch.groupValues[1].trim(), waMatch.groupValues[2].trim())
        }

        // Email draft (always requires explicit confirmation!)
        val emailMatch = Regex("""^(?:send |draft )?(?:an )?email to\s+(\S+@\S+)(?:\s+saying|\s*:\s*|\s+about\s+)(.+)$""", RegexOption.IGNORE_CASE)
            .find(text.replace(Regex("^(hey |hi |ok |okay )?(lisa|moon)[, ]+", RegexOption.IGNORE_CASE), ""))
        if (emailMatch != null) {
            return AppActionProposal.DraftEmail(
                recipient = emailMatch.groupValues[1].trim(),
                subject = "Message from Lisa AI",
                body = emailMatch.groupValues[2].trim()
            )
        }

        // Quick note creation
        val noteMatch = Regex("""^(?:save note|take a note|note down|create note)[:\s]+(.+)$""", RegexOption.IGNORE_CASE)
            .find(text.replace(Regex("^(hey |hi |ok |okay )?(lisa|moon)[, ]+", RegexOption.IGNORE_CASE), ""))
        if (noteMatch != null) {
            val content = noteMatch.groupValues[1].trim()
            val title = content.take(36).let { if (content.length > 36) "$it..." else it }
            return AppActionProposal.CreateNote(title, content)
        }

        // Quick reminder creation
        val remMatch = Regex("""^remind me (?:to )?(.+?)(?:\s+in\s+(\d+)\s*(min|mins|minute|minutes|hour|hours|hr|hrs))?$""", RegexOption.IGNORE_CASE)
            .find(text.replace(Regex("^(hey |hi |ok |okay )?(lisa|moon)[, ]+", RegexOption.IGNORE_CASE), ""))
        if (remMatch != null) {
            val title = remMatch.groupValues[1].trim()
            val num = remMatch.groupValues[2].toLongOrNull() ?: 30L
            val unit = remMatch.groupValues[3].lowercase()
            val mins = if (unit.startsWith("h")) num * 60L else num
            return AppActionProposal.CreateReminder(title, mins)
        }

        return null
    }

    fun knownAppPackageHint(rawName: String): String {
        val name = rawName.lowercase().trim()
        return when {
            name.contains("youtube music") || name.contains("yt music") -> "com.google.android.apps.youtube.music"
            name.contains("youtube") -> "com.google.android.youtube"
            name.contains("whatsapp") -> "com.whatsapp"
            name.contains("chrome") -> "com.android.chrome"
            name.contains("instagram") -> "com.instagram.android"
            name.contains("telegram") -> "org.telegram.messenger"
            name.contains("spotify") -> "com.spotify.music"
            name.contains("gmail") -> "com.google.android.gm"
            name.contains("maps") -> "com.google.android.apps.maps"
            name.contains("calculator") -> "com.google.android.calculator"
            name.contains("camera") -> "INTENT_CAMERA"
            name.contains("gallery") || name.contains("photos") -> "INTENT_GALLERY"
            name.contains("clock") || name.contains("alarm") -> "INTENT_CLOCK"
            name.contains("dialer") || name.contains("phone") -> "INTENT_DIALER"
            else -> ""
        }
    }
}
