package com.lisa.ai.workers

import android.Manifest
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.lisa.ai.LisaApp
import com.lisa.ai.MainActivity
import com.lisa.ai.R
import com.lisa.ai.core.ai.PersonalityPromptEngine
import com.lisa.ai.core.common.JobStatus
import com.lisa.ai.core.common.PersonalityMode
import com.lisa.ai.core.network.GeminiRequest

class BackgroundAiWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val jobId = inputData.getLong(KEY_JOB_ID, -1L)
        if (jobId <= 0L) return Result.failure()

        val app = applicationContext as? LisaApp ?: return Result.failure()
        val repo = app.container.repository
        val settingsRepo = app.container.settingsRepository
        val gemini = app.container.geminiClient

        val job = repo.getJobById(jobId) ?: return Result.failure()
        if (job.status == JobStatus.CANCELLED) return Result.success()

        repo.updateJobState(jobId, JobStatus.RUNNING, progress = 25)
        val settings = settingsRepo.getSettings()
        val apiKey = settingsRepo.getDecryptedApiKey()

        if (apiKey.isBlank()) {
            val err = "Gemini API key not configured. Open Settings → Gemini API."
            repo.updateJobState(jobId, JobStatus.FAILED, progress = 0, errorText = err)
            if (settings.backgroundNotificationsEnabled) {
                LisaNotifications.showTaskNotification(applicationContext, jobId.toInt(), "Task Failed: ${job.title}", err)
            }
            return Result.failure()
        }

        val memories = if (settings.memoryEnabled) repo.getAllMemories() else emptyList()
        val systemPrompt = PersonalityPromptEngine.buildSystemPrompt(job.mode, settings, memories)
        repo.updateJobState(jobId, JobStatus.RUNNING, progress = 60)

        val response = gemini.generateReply(
            GeminiRequest(
                apiKey = apiKey,
                model = settings.selectedModel,
                systemPrompt = systemPrompt,
                history = emptyList(),
                userMessage = job.prompt,
                temperature = settings.temperature,
                maxOutputTokens = settings.maxOutputTokens.coerceAtLeast(1536)
            )
        )

        return response.fold(
            onSuccess = { text ->
                repo.updateJobState(jobId, JobStatus.COMPLETED, progress = 100, resultText = text)
                if (settings.backgroundNotificationsEnabled) {
                    LisaNotifications.showTaskNotification(
                        applicationContext,
                        jobId.toInt(),
                        "Lisa finished: ${job.title}",
                        text.take(120)
                    )
                }
                Result.success()
            },
            onFailure = { err ->
                val message = err.message ?: "Background AI task failed"
                repo.updateJobState(jobId, JobStatus.FAILED, progress = 0, errorText = message)
                if (settings.backgroundNotificationsEnabled) {
                    LisaNotifications.showTaskNotification(
                        applicationContext,
                        jobId.toInt(),
                        "Lisa task failed: ${job.title}",
                        message.take(120)
                    )
                }
                Result.retry()
            }
        )
    }

    companion object {
        const val KEY_JOB_ID = "job_id"
    }
}

class ReminderWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val reminderId = inputData.getLong(KEY_REMINDER_ID, 0L)
        val title = inputData.getString(KEY_REMINDER_TITLE).orEmpty().ifBlank { "Lisa AI Reminder" }
        val notes = inputData.getString(KEY_REMINDER_NOTES).orEmpty()

        LisaNotifications.showReminderNotification(
            applicationContext,
            notificationId = (10000 + reminderId).toInt(),
            title = title,
            body = notes.ifBlank { "Hey! Lisa is reminding you right now." }
        )
        return Result.success()
    }

    companion object {
        const val KEY_REMINDER_ID = "reminder_id"
        const val KEY_REMINDER_TITLE = "reminder_title"
        const val KEY_REMINDER_NOTES = "reminder_notes"
    }
}

object LisaNotifications {
    private fun canNotify(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    private fun openAppIntent(context: Context): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        return PendingIntent.getActivity(
            context, 0, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    fun showTaskNotification(context: Context, notificationId: Int, title: String, body: String) {
        if (!canNotify(context)) return
        val notif = NotificationCompat.Builder(context, LisaApp.CHANNEL_TASKS)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(openAppIntent(context))
            .setAutoCancel(true)
            .build()
        runCatching { NotificationManagerCompat.from(context).notify(notificationId, notif) }
    }

    fun showReminderNotification(context: Context, notificationId: Int, title: String, body: String) {
        if (!canNotify(context)) return
        val notif = NotificationCompat.Builder(context, LisaApp.CHANNEL_REMINDERS)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("Reminder: $title")
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(openAppIntent(context))
            .setAutoCancel(true)
            .build()
        runCatching { NotificationManagerCompat.from(context).notify(notificationId, notif) }
    }
}
