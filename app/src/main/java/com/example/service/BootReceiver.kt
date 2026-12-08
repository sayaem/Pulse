package com.example.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.PulseApplication
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != Intent.ACTION_BOOT_COMPLETED) return

        StepCounterService.startIfPermitted(context)

        val pendingResult = goAsync()
        val app = context.applicationContext as? PulseApplication
        if (app == null) {
            pendingResult.finish()
            return
        }

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val prefs = app.preferencesRepository.getPreferencesSnapshot()
                WaterReminderScheduler.schedule(
                    context = context,
                    enabled = prefs.notificationsEnabled,
                    hour = prefs.reminderHour,
                    minute = prefs.reminderMinute,
                )
            } finally {
                pendingResult.finish()
            }
        }
    }
}
