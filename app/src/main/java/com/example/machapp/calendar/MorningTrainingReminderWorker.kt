package com.example.machapp.calendar

import android.app.NotificationManager
import android.content.Context
import androidx.core.app.NotificationCompat
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.machapp.R
import kotlinx.coroutines.flow.first

class MorningTrainingReminderWorker(
    context: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(context, workerParams) {

    override suspend fun doWork(): Result {

        val notification = NotificationCompat.Builder(
            applicationContext,
            "training_reminders"
        )
            .setSmallIcon(R.drawable.ic_dumbbell)
            .setContentTitle(
                applicationContext.getString(R.string.notif_training_morning_title)
            )
            .setContentText(
                applicationContext.getString(R.string.notif_training_morning_text)
            )
            .setAutoCancel(true)
            .build()

        val notificationManager =
            applicationContext.getSystemService(Context.NOTIFICATION_SERVICE)
                    as NotificationManager

        notificationManager.notify(1001, notification)
        reScheduleForTomorrow()
        return Result.success()
    }

    private suspend fun reScheduleForTomorrow() {
        val prefs = NotificationPreferences(applicationContext)
        val (h, m) = prefs.morningTime.first()

        ReminderScheduler.schedule(
            context = applicationContext,
            uniqueName = "morning_training_reminder",
            workerClass = MorningTrainingReminderWorker::class.java,
            hour = h,
            minute = m
        )
    }
}
