package com.example.machapp.calendar

import android.content.Context
import androidx.work.ExistingWorkPolicy
import androidx.work.ListenableWorker
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import java.time.LocalDateTime
import java.time.Duration
import java.util.concurrent.TimeUnit

object ReminderScheduler {

    fun schedule(
        context: Context,
        uniqueName: String,
        workerClass: Class<out ListenableWorker>,
        hour: Int,
        minute: Int
    ) {
        val now = LocalDateTime.now()

        var nextRun = now
            .withHour(hour)
            .withMinute(minute)
            .withSecond(0)

        if (now >= nextRun) {
            nextRun = nextRun.plusDays(1)
        }

        val delay = Duration.between(now, nextRun).toMillis()

        val request =
            OneTimeWorkRequestBuilder<ListenableWorker>()
                .setInitialDelay(delay, TimeUnit.MILLISECONDS)
                .build()

        WorkManager.getInstance(context)
            .enqueueUniqueWork(
                uniqueName,
                ExistingWorkPolicy.REPLACE,
                request
            )
    }
}
