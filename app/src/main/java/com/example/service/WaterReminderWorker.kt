package com.example.service

import android.Manifest
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.MainActivity
import com.example.PulseApplication
import com.example.R
import java.time.Duration
import java.time.ZonedDateTime
import java.util.concurrent.TimeUnit

class WaterReminderWorker(
    appContext: Context,
    workerParams: WorkerParameters,
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val app = applicationContext as PulseApplication
        val prefs = app.preferencesRepository.getPreferencesSnapshot()

        if (prefs.notificationsEnabled && canPostNotifications(applicationContext)) {
            showReminderNotification()
        }

        if (prefs.notificationsEnabled) {
            WaterReminderScheduler.schedule(
                context = applicationContext,
                enabled = true,
                hour = prefs.reminderHour,
                minute = prefs.reminderMinute,
                forceNextDay = true,
            )
        }

        return Result.success()
    }

    private fun showReminderNotification() {
        val launchIntent = Intent(applicationContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            applicationContext,
            1,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val notification = NotificationCompat.Builder(
            applicationContext,
            PulseApplication.CHANNEL_WATER_REMINDER,
        )
            .setSmallIcon(R.drawable.ic_pulse_notification)
            .setContentTitle(applicationContext.getString(R.string.reminder_notif_title))
            .setContentText(applicationContext.getString(R.string.reminder_notif_text))
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        val manager = applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.notify(REMINDER_NOTIFICATION_ID, notification)
    }

    private fun canPostNotifications(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    companion object {
        private const val REMINDER_NOTIFICATION_ID = 2001
    }
}

object WaterReminderScheduler {
    private const val UNIQUE_WORK_NAME = "pulse_daily_water_reminder"

    fun schedule(
        context: Context,
        enabled: Boolean,
        hour: Int,
        minute: Int,
        forceNextDay: Boolean = false,
    ) {
        val workManager = WorkManager.getInstance(context)
        if (!enabled) {
            workManager.cancelUniqueWork(UNIQUE_WORK_NAME)
            return
        }

        val now = ZonedDateTime.now()
        var target = now.withHour(hour.coerceIn(0, 23))
            .withMinute(minute.coerceIn(0, 59))
            .withSecond(0)
            .withNano(0)

        if (forceNextDay || !target.isAfter(now)) {
            target = target.plusDays(1)
        }

        val delayMinutes = Duration.between(now, target).toMinutes().coerceAtLeast(1L)
        val request = OneTimeWorkRequestBuilder<WaterReminderWorker>()
            .setInitialDelay(delayMinutes, TimeUnit.MINUTES)
            .build()

        workManager.enqueueUniqueWork(
            UNIQUE_WORK_NAME,
            ExistingWorkPolicy.REPLACE,
            request,
        )
    }
}
