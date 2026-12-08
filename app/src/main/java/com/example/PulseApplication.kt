package com.example

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import com.example.data.PulseDatabase
import com.example.data.PulseRepository
import com.example.data.UserPreferencesRepository
import com.example.service.StepCounterService
import com.example.service.WaterReminderScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class PulseApplication : Application() {

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    val database: PulseDatabase by lazy { PulseDatabase.getInstance(this) }
    val preferencesRepository: UserPreferencesRepository by lazy { UserPreferencesRepository(this) }
    val repository: PulseRepository by lazy {
        PulseRepository(
            context = this,
            dao = database.dailyHealthDao(),
            preferencesRepository = preferencesRepository,
        )
    }

    override fun onCreate() {
        super.onCreate()
        createNotificationChannels()
        appScope.launch {
            val prefs = preferencesRepository.getPreferencesSnapshot()
            WaterReminderScheduler.schedule(
                context = this@PulseApplication,
                enabled = prefs.notificationsEnabled,
                hour = prefs.reminderHour,
                minute = prefs.reminderMinute,
            )
            if (prefs.onboardingCompleted) {
                StepCounterService.startIfPermitted(this@PulseApplication)
            }
        }
    }

    private fun createNotificationChannels() {
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val stepChannel = NotificationChannel(
            CHANNEL_STEP_SERVICE,
            getString(R.string.service_channel_name),
            NotificationManager.IMPORTANCE_LOW,
        ).apply {
            description = getString(R.string.service_channel_desc)
            setShowBadge(false)
        }

        val reminderChannel = NotificationChannel(
            CHANNEL_WATER_REMINDER,
            getString(R.string.reminder_channel_name),
            NotificationManager.IMPORTANCE_DEFAULT,
        ).apply {
            description = getString(R.string.reminder_channel_desc)
        }

        manager.createNotificationChannel(stepChannel)
        manager.createNotificationChannel(reminderChannel)
    }

    companion object {
        const val CHANNEL_STEP_SERVICE = "pulse_step_service"
        const val CHANNEL_WATER_REMINDER = "pulse_water_reminder"
    }
}
