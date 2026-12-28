package com.lisa.ai.core.accessibility

import android.app.SearchManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioManager
import android.net.Uri
import android.provider.AlarmClock
import android.provider.CalendarContract
import android.provider.MediaStore
import android.provider.Settings
import android.view.KeyEvent
import com.lisa.ai.core.common.ActionExecutionResult
import com.lisa.ai.core.common.AppActionProposal
import com.lisa.ai.core.common.MediaCommand
import com.lisa.ai.core.common.NavAction
import com.lisa.ai.core.common.VolumeDirection
import java.net.URLEncoder

data class InstalledAppInfo(
    val label: String,
    val packageName: String
)

/**
 * Executes official Android Intents, AudioManager media/volume controls,
 * and delegates authorized screen interactions to LisaAccessibilityService.
 */
class PhoneController(private val context: Context) {

    fun isAccessibilityEnabled(): Boolean = LisaAccessibilityService.getInstance() != null

    fun openAccessibilitySettings() {
        val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    fun openAppSettings() {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", context.packageName, null)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    fun listInstalledApps(): List<InstalledAppInfo> {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN).apply { addCategory(Intent.CATEGORY_LAUNCHER) }
        return runCatching {
            pm.queryIntentActivities(intent, PackageManager.MATCH_DEFAULT_ONLY)
                .map {
                    InstalledAppInfo(
                        label = it.loadLabel(pm).toString(),
                        packageName = it.activityInfo.packageName
                    )
                }
                .distinctBy { it.packageName }
                .sortedBy { it.label.lowercase() }
        }.getOrDefault(emptyList())
    }

    fun executeAction(proposal: AppActionProposal): ActionExecutionResult = when (proposal) {
        is AppActionProposal.OpenApp -> openApp(proposal.appName, proposal.packageHint)
        is AppActionProposal.SearchYouTube -> searchYouTube(proposal.query, proposal.musicApp)
        is AppActionProposal.MediaControl -> sendMediaCommand(proposal.command)
        is AppActionProposal.AdjustVolume -> adjustVolume(proposal.direction)
        is AppActionProposal.GlobalNav -> performGlobalNav(proposal.navAction)
        is AppActionProposal.ScrollScreen -> scrollScreen(proposal.down)
        is AppActionProposal.ReadScreen -> readScreen()
        is AppActionProposal.ClickElement -> clickElement(proposal.textQuery)
        is AppActionProposal.DraftWhatsApp -> openWhatsAppDraft(proposal.phoneOrName, proposal.message)
        is AppActionProposal.DraftEmail -> openEmailDraft(proposal.recipient, proposal.subject, proposal.body)
        is AppActionProposal.WebSearch -> openWebSearch(proposal.query)
        is AppActionProposal.OpenSettings -> openPhoneSettings(proposal.section)
        is AppActionProposal.CreateNote,
        is AppActionProposal.CreateReminder -> ActionExecutionResult(false, "Handled by Lisa database repository.")
    }

    fun openApp(appName: String, packageHint: String = ""): ActionExecutionResult {
        val pm = context.packageManager
        val specialIntent: Intent? = when (packageHint) {
            "INTENT_CAMERA" -> Intent(MediaStore.ACTION_IMAGE_CAPTURE)
            "INTENT_GALLERY" -> Intent(Intent.ACTION_VIEW).apply { type = "image/*" }
            "INTENT_CLOCK" -> Intent(AlarmClock.ACTION_SHOW_ALARMS)
            "INTENT_DIALER" -> Intent(Intent.ACTION_DIAL)
            else -> null
        }
        if (specialIntent != null) {
            specialIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            return runCatching {
                context.startActivity(specialIntent)
                ActionExecutionResult(true, "Opened $appName.")
            }.getOrElse {
                ActionExecutionResult(false, "No app available to open $appName.")
            }
        }

        val resolvedPackage = when {
            packageHint.isNotBlank() && pm.getLaunchIntentForPackage(packageHint) != null -> packageHint
            else -> listInstalledApps()
                .firstOrNull {
                    it.label.equals(appName, ignoreCase = true) ||
                        it.label.lowercase().contains(appName.lowercase()) ||
                        it.packageName.lowercase().contains(appName.lowercase())
                }?.packageName
        }

        if (resolvedPackage == null) {
            return ActionExecutionResult(false, "Could not find installed app matching '$appName'.")
        }
        return launchPackage(resolvedPackage, appName)
    }

    fun launchPackage(packageName: String, label: String = packageName): ActionExecutionResult {
        val launchIntent = context.packageManager.getLaunchIntentForPackage(packageName)
            ?: return ActionExecutionResult(false, "$label cannot be launched directly.")
        launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return runCatching {
            context.startActivity(launchIntent)
            ActionExecutionResult(true, "Opened $label.")
        }.getOrElse {
            ActionExecutionResult(false, "Failed to open $label: ${it.message}")
        }
    }

    fun openPhoneSettings(section: String = ""): ActionExecutionResult {
        val action = when (section.lowercase()) {
            "wifi" -> Settings.ACTION_WIFI_SETTINGS
            "bluetooth" -> Settings.ACTION_BLUETOOTH_SETTINGS
            "display" -> Settings.ACTION_DISPLAY_SETTINGS
            "sound" -> Settings.ACTION_SOUND_SETTINGS
            "battery" -> Settings.ACTION_BATTERY_SAVER_SETTINGS
            else -> Settings.ACTION_SETTINGS
        }
        return runCatching {
            context.startActivity(Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            ActionExecutionResult(true, "Opened phone settings.")
        }.getOrElse {
            ActionExecutionResult(false, "Could not open settings: ${it.message}")
        }
    }

    fun searchYouTube(query: String, preferYouTubeMusic: Boolean): ActionExecutionResult {
        val encoded = URLEncoder.encode(query.trim(), "UTF-8")
        val targetPackage = if (preferYouTubeMusic) "com.google.android.apps.youtube.music" else "com.google.android.youtube"
        val url = if (preferYouTubeMusic) {
            "https://music.youtube.com/search?q=$encoded"
        } else {
            "https://www.youtube.com/results?search_query=$encoded"
        }
        val appIntent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            setPackage(targetPackage)
        }
        return runCatching {
            if (appIntent.resolveActivity(context.packageManager) != null) {
                context.startActivity(appIntent)
                ActionExecutionResult(
                    true,
                    "Opened ${if (preferYouTubeMusic) "YouTube Music" else "YouTube"} search for '$query'. Tap a result to play (platform restrictions prevent guaranteed auto-play)."
                )
            } else {
                val browserIntent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(browserIntent)
                ActionExecutionResult(
                    true,
                    "Opened search results for '$query' in browser."
                )
            }
        }.getOrElse {
            ActionExecutionResult(false, "Unable to open YouTube search: ${it.message}")
        }
    }

    fun sendMediaCommand(command: MediaCommand): ActionExecutionResult {
        val audio = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        val keyCode = when (command) {
            MediaCommand.PLAY_PAUSE -> KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE
            MediaCommand.NEXT -> KeyEvent.KEYCODE_MEDIA_NEXT
            MediaCommand.PREVIOUS -> KeyEvent.KEYCODE_MEDIA_PREVIOUS
            MediaCommand.STOP -> KeyEvent.KEYCODE_MEDIA_STOP
        }
        return runCatching {
            audio.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, keyCode))
            audio.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_UP, keyCode))
            ActionExecutionResult(
                true,
                "Sent '${command.displayName}' media key to active media session (only affects apps supporting media buttons)."
            )
        }.getOrElse {
            ActionExecutionResult(false, "Failed to dispatch media command: ${it.message}")
        }
    }

    fun adjustVolume(direction: VolumeDirection): ActionExecutionResult {
        val audio = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        val adj = when (direction) {
            VolumeDirection.UP -> AudioManager.ADJUST_RAISE
            VolumeDirection.DOWN -> AudioManager.ADJUST_LOWER
            VolumeDirection.MUTE -> AudioManager.ADJUST_TOGGLE_MUTE
        }
        return runCatching {
            audio.adjustStreamVolume(AudioManager.STREAM_MUSIC, adj, AudioManager.FLAG_SHOW_UI)
            val current = audio.getStreamVolume(AudioManager.STREAM_MUSIC)
            val max = audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
            ActionExecutionResult(true, "Media volume adjusted (${current}/$max).")
        }.getOrElse {
            ActionExecutionResult(false, "Could not adjust volume: ${it.message}")
        }
    }

    fun setVolumePercent(percent: Int): ActionExecutionResult {
        val audio = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        val max = audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
        val target = ((percent.coerceIn(0, 100) / 100f) * max).toInt()
        return runCatching {
            audio.setStreamVolume(AudioManager.STREAM_MUSIC, target, AudioManager.FLAG_SHOW_UI)
            ActionExecutionResult(true, "Media volume set to $percent% ($target/$max).")
        }.getOrElse {
            ActionExecutionResult(false, "Could not set volume: ${it.message}")
        }
    }

    fun getVolumePercent(): Int {
        val audio = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        val max = audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        val cur = audio.getStreamVolume(AudioManager.STREAM_MUSIC)
        return ((cur * 100f) / max).toInt()
    }

    fun performGlobalNav(action: NavAction): ActionExecutionResult {
        val service = LisaAccessibilityService.getInstance()
            ?: return ActionExecutionResult(
                false,
                "Enable 'Lisa AI Accessibility' in Settings → Permissions to use ${action.displayName}."
            )
        val ok = service.performNav(action)
        return ActionExecutionResult(ok, if (ok) "Performed ${action.displayName}." else "Failed to perform ${action.displayName}.")
    }

    fun scrollScreen(down: Boolean): ActionExecutionResult {
        val service = LisaAccessibilityService.getInstance()
            ?: return ActionExecutionResult(false, "Enable Accessibility permission first to scroll the screen.")
        return service.scroll(down)
    }

    fun readScreen(): ActionExecutionResult {
        val service = LisaAccessibilityService.getInstance()
            ?: return ActionExecutionResult(false, "Enable Accessibility permission first to read visible screen text.")
        val text = service.readVisibleScreenText()
        return if (text.isBlank()) {
            ActionExecutionResult(true, "No readable text found on the current screen.")
        } else {
            ActionExecutionResult(true, text.take(3000))
        }
    }

    fun clickElement(query: String): ActionExecutionResult {
        val service = LisaAccessibilityService.getInstance()
            ?: return ActionExecutionResult(false, "Enable Accessibility permission first to tap screen elements.")
        return service.clickByText(query)
    }

    fun enterTextOnScreen(text: String): ActionExecutionResult {
        val service = LisaAccessibilityService.getInstance()
            ?: return ActionExecutionResult(false, "Enable Accessibility permission first to enter text.")
        return service.enterTextIntoFocusedField(text)
    }

    fun openWebSearch(query: String): ActionExecutionResult {
        val encoded = URLEncoder.encode(query.trim(), "UTF-8")
        val searchIntent = Intent(Intent.ACTION_WEB_SEARCH).apply {
            putExtra(SearchManager.QUERY, query)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching {
            if (searchIntent.resolveActivity(context.packageManager) != null) {
                context.startActivity(searchIntent)
            } else {
                context.startActivity(
                    Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com/search?q=$encoded"))
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
            }
            ActionExecutionResult(true, "Opened web search for '$query'.")
        }.getOrElse {
            ActionExecutionResult(false, "Could not open web search: ${it.message}")
        }
    }

    fun openUrl(rawUrl: String): ActionExecutionResult {
        val url = rawUrl.trim().let {
            if (it.startsWith("http://") || it.startsWith("https://")) it else "https://$it"
        }
        return runCatching {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            ActionExecutionResult(true, "Opened $url.")
        }.getOrElse {
            ActionExecutionResult(false, "Invalid URL or no browser found.")
        }
    }

    fun openWhatsAppDraft(phoneOrEmpty: String, message: String): ActionExecutionResult {
        val digits = phoneOrEmpty.filter { it.isDigit() }
        val encoded = URLEncoder.encode(message, "UTF-8")
        val intent = if (digits.length >= 8) {
            Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/$digits?text=$encoded"))
        } else {
            Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, message)
                setPackage("com.whatsapp")
            }
        }
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return runCatching {
            context.startActivity(intent)
            ActionExecutionResult(true, "Opened WhatsApp draft for your review and manual send.")
        }.getOrElse {
            ActionExecutionResult(false, "WhatsApp is not installed or could not handle the draft.")
        }
    }

    fun openEmailDraft(recipient: String, subject: String, body: String): ActionExecutionResult {
        val intent = Intent(Intent.ACTION_SENDTO).apply {
            data = Uri.parse("mailto:")
            if (recipient.isNotBlank()) putExtra(Intent.EXTRA_EMAIL, arrayOf(recipient.trim()))
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_TEXT, body)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching {
            context.startActivity(intent)
            ActionExecutionResult(true, "Opened email draft for your review and manual send.")
        }.getOrElse {
            ActionExecutionResult(false, "No email app found on this device.")
        }
    }

    fun openCalendarEventDraft(title: String, description: String, startMillis: Long): ActionExecutionResult {
        val intent = Intent(Intent.ACTION_INSERT).apply {
            data = CalendarContract.Events.CONTENT_URI
            putExtra(CalendarContract.Events.TITLE, title)
            putExtra(CalendarContract.Events.DESCRIPTION, description)
            putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, startMillis)
            putExtra(CalendarContract.EXTRA_EVENT_END_TIME, startMillis + 60 * 60 * 1000L)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching {
            context.startActivity(intent)
            ActionExecutionResult(true, "Opened Calendar app to confirm event '$title'.")
        }.getOrElse {
            ActionExecutionResult(false, "No Calendar app found on this device.")
        }
    }
}
