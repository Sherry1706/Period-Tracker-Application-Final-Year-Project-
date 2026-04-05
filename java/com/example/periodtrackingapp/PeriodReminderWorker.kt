package com.example.periodtrackingapp

import android.content.Context
import androidx.core.app.NotificationCompat// builds notifications in a backwards-compatible way
import androidx.core.app.NotificationManagerCompat // posts notifications in a backwards-compatible way
import androidx.work.Worker // the base class for background work tasks
import androidx.work.WorkerParameters //provides parameters/context for the Worker

class PeriodReminderWorker(
    context: Context,       // The application context
    params: WorkerParameters // Configuration and input data from WorkManager
) : Worker(context, params) {


    override fun doWork(): Result { // doWork() is the main function called by WorkManager when it's time to do the task
        val prefs = applicationContext.getSharedPreferences("PeriodTracking", Context.MODE_PRIVATE) // Opens SharedPreferences to read the user's period settings
        val lastPeriod = prefs.getLong("lastPeriodDate", 0L)
        val cycleLength = prefs.getInt("cycleLength", 28)
        val reminderDays = prefs.getInt("reminderDays", 2)   // Reads how many days before the period the user wants a reminder (default 2)
        val oneDayMillis = 24L * 60L * 60L * 1000L  // Number of milliseconds in one full day (used for date math)
        val now = System.currentTimeMillis() // Current time in milliseconds

        //Section 1: Daily Log Reminder
        // This fires every day to remind the user to log their symptoms/period


        val todayMidnight = (now / oneDayMillis) * oneDayMillis // Calculates the start of today (rounds down to midnight) using integer division
        val lastDailyNotif = prefs.getLong("lastDailyLogNotif", 0L) // Reads when the last daily notification was sent (0L if never)

        if (lastDailyNotif < todayMidnight) {
            showDailyLogReminder() // Send the daily log nudge notification
            prefs.edit().putLong("lastDailyLogNotif", now).apply()  // Record the current time as the last time we sent this notification
        }

        //  Section 2: Upcoming Period Prediction Reminder
        // This fires a few days before the next predicted period


        if (lastPeriod != 0L && reminderDays > 0) { // Only run this check if a period date is set and reminders are enabled

            val nextPeriod = lastPeriod + (cycleLength * oneDayMillis) // Calculate when the next period is expected (last period + one cycle)

            val reminderTime = nextPeriod - (reminderDays * oneDayMillis) // Calculate when the reminder should fire (X days before next period)

            // Check if current time is within the reminder day window

            if (now in reminderTime until (reminderTime + oneDayMillis)) { // "in reminderTime until (reminderTime + oneDayMillis)" means "within today's reminder day"


                val lastNotifiedFor = prefs.getLong("lastNotifiedReminderTime", 0L)   // Check if we've already sent this specific reminder (avoid duplicate)
                if (lastNotifiedFor != reminderTime) {

                    showPeriodPredictionReminder(reminderDays) // Send the prediction reminder

                    prefs.edit().putLong("lastNotifiedReminderTime", reminderTime).apply()  // Save this reminder time so we don't send it again today
                }
            }
        }


        return Result.success() //  tell WorkManager the task completed
    }

    // Builds and shows the daily "don't forget to log" notification
    private fun showDailyLogReminder() {

        val notification = NotificationCompat.Builder(applicationContext, CHANNEL_ID)

            .setSmallIcon(R.drawable.ic_launcher_foreground) // The small icon shown in the status bar

            .setContentTitle("Period Tracker 🌸")            // Bold title of the notification

            .setContentText("Don't forget to log your period or symptoms today!") // Body text

            .setPriority(NotificationCompat.PRIORITY_DEFAULT) // Normal priority (no sound/vibration override)

            .setAutoCancel(true) // Dismiss the notification when the user taps it

            .build()

        // Posts the notification using the unique NOTIF_ID_DAILY ID
        // Using a consistent ID means Android replaces the old notification instead of stacking them
        NotificationManagerCompat.from(applicationContext).notify(NOTIF_ID_DAILY, notification)
    }

    // Builds and shows the "your period is coming" prediction notification
    private fun showPeriodPredictionReminder(reminderDays: Int) {
        val notification = NotificationCompat.Builder(applicationContext, CHANNEL_ID)

            .setSmallIcon(R.drawable.ic_launcher_foreground) // Status bar icon

            .setContentTitle("Period Reminder")           // Notification title

            .setContentText("Your period is expected in $reminderDays day(s).") // Body with dynamic days count

            .setPriority(NotificationCompat.PRIORITY_HIGH)  // High priority — shows as a banner

            .setAutoCancel(true)                            // Auto-dismiss when tapped

            .build()

        // Posts with NOTIF_ID_PREDICTION so it doesn't conflict with the daily reminder
        NotificationManagerCompat.from(applicationContext).notify(NOTIF_ID_PREDICTION, notification)
    }

    // companion object holds constants shared across the class (like static fields in Java)
    companion object {
        const val CHANNEL_ID = "PERIOD_CHANNEL"   // Must match the channel created in NotificationHelper
        const val NOTIF_ID_DAILY = 1000           // Unique ID for the daily log reminder notification
        const val NOTIF_ID_PREDICTION = 1001      // Unique ID for the period prediction notification
    }
}