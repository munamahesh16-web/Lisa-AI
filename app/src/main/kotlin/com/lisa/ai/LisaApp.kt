package com.lisa.ai

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import com.lisa.ai.core.accessibility.PhoneController
import com.lisa.ai.core.ai.LisaBrain
import com.lisa.ai.core.database.LisaDatabase
import com.lisa.ai.core.database.LisaRepository
import com.lisa.ai.core.network.GeminiApiClient
import com.lisa.ai.core.network.WeatherApiClient
import com.lisa.ai.core.security.SettingsRepository
import com.lisa.ai.core.voice.LisaSpeechManager

class LisaAppContainer(context: Context) {
    val settingsRepository = SettingsRepository(context)
    val database = LisaDatabase.getInstance(context)
    val repository = LisaRepository(database)
    val geminiClient = GeminiApiClient()
    val weatherClient = WeatherApiClient()
    val phoneController = PhoneController(context)
    val speechManager = LisaSpeechManager(context)
    val brain = LisaBrain(geminiClient, repository, settingsRepository)
}

class LisaApp : Application() {
    lateinit var container: LisaAppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = LisaAppContainer(this)
        createNotificationChannels()
    }

    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val tasksChannel = NotificationChannel(
                CHANNEL_TASKS,
                "Lisa AI Background Tasks",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Completion and progress updates for background AI jobs"
            }
            val reminderChannel = NotificationChannel(
                CHANNEL_REMINDERS,
                "Lisa AI Reminders",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Scheduled reminders created with Lisa AI"
            }
            nm.createNotificationChannel(tasksChannel)
            nm.createNotificationChannel(reminderChannel)
        }
    }

    companion object {
        const val CHANNEL_TASKS = "lisa_tasks"
        const val CHANNEL_REMINDERS = "lisa_reminders"
    }
}
