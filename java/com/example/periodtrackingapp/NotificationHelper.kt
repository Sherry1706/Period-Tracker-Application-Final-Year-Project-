package com.example.periodtrackingapp

import android.app.NotificationChannel
import android.app.NotificationManager // the system service that manages all notifications
import android.content.Context
import android.os.Build
import androidx.work.* // work constraints (e.g. only run on WiFi); we use NONE here
import java.util.concurrent.TimeUnit // used to specify time duration units (e.g. MINUTES, HOURS)

object NotificationHelper {

    fun setup(context: Context) {
        createChannel(context)
        // Schedule the periodic background reminder worker
        scheduleDailyWorker(context)
    }

    // Creates the notification channel that all period reminders will use
    private fun createChannel(context: Context) {
        // Notification channels are only required on Android 8 (Oreo) and higher
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            // Creates a new NotificationChannel with:
            val channel = NotificationChannel(
                PeriodReminderWorker.CHANNEL_ID,        // Unique ID string for this channel
                "Period Reminders",                     // User-visible name in Settings
                NotificationManager.IMPORTANCE_HIGH     // High = shows banner + sound
            ).apply {
                // Description shown in the app's notification settings page
                description = "Daily log nudges and upcoming-period alerts"
            }

            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager  // Gets the NotificationManager system service
            manager.createNotificationChannel(channel)  // Registers the channel with the system (must be done before posting any notification)
        }
    }

    // Schedules the PeriodReminderWorker to run repeatedly in the background
    private fun scheduleDailyWorker(context: Context) {
        // Build a periodic work request
        // Change to 24, TimeUnit.HOURS for a real production app
        val request = PeriodicWorkRequestBuilder<PeriodReminderWorker>(
            15, TimeUnit.MINUTES // Run every 15 minutes (emulator-friendly)
        )
            .setConstraints(Constraints.NONE) // No constraints — run regardless of network/charging
            .build() // Builds the final PeriodicWorkRequest object

        // Enqueue the work with a unique name to prevent duplicates
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            "PeriodDailyReminder",             // Unique name to identify this recurring task
            ExistingPeriodicWorkPolicy.KEEP,   // If it's already running, don't restart it
            request                            // The work request to schedule
        )
    }
}