package com.example.periodtrackingapp

import android.app.Application
import androidx.work.ExistingPeriodicWorkPolicy // controls what happens if a duplicate work exists
import androidx.work.PeriodicWorkRequestBuilder //  builds a repeating background task
import androidx.work.WorkManager // the system that manages and schedules background tasks
import java.util.concurrent.TimeUnit // provides constants like TimeUnit.DAYS for time durations


class PeriodApp : Application() {


    override fun onCreate() {
        super.onCreate()

        // Build a periodic work request that runs PeriodReminderWorker once per day
        val workRequest =
            PeriodicWorkRequestBuilder<PeriodReminderWorker>(
                1, TimeUnit.DAYS // Repeat interval: every 1 day
            ).build() // Finalises and creates the WorkRequest object

        // Schedule the periodic work with WorkManager
        WorkManager.getInstance(this).enqueueUniquePeriodicWork(
            "periodReminderDaily",             // Unique name — prevents duplicate tasks
            ExistingPeriodicWorkPolicy.KEEP,   // If a task already exists, keep it (don't replace)
            workRequest                        // The work request to enqueue
        )
    }
}