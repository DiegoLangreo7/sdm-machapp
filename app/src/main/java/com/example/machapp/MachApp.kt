package com.example.machapp

import android.annotation.SuppressLint
import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.example.machapp.calendar.EveningTrainingReminderWorker
import com.example.machapp.calendar.MorningTrainingReminderWorker
import com.example.machapp.data.SessionManager
import java.time.Duration
import java.time.LocalDateTime
import java.util.concurrent.TimeUnit

class MachApp : Application() {

    val sessionManager: SessionManager by lazy {
        SessionManager(this)
    }

    override fun onCreate() {
        super.onCreate()
        createTrainingNotificationChannel()
        scheduleMorningTrainingReminder()
        scheduleEveningTrainingReminder()
    }
    private fun scheduleMorningTrainingReminder() {

        val now = LocalDateTime.now()
        var nextRun = now.withHour(8).withMinute(0).withSecond(0)

        if (now >= nextRun) {
            nextRun = nextRun.plusDays(1)
        }

        val delay = Duration.between(now, nextRun).toMillis()

        val workRequest =
            OneTimeWorkRequestBuilder<MorningTrainingReminderWorker>()
                .setInitialDelay(delay, TimeUnit.MILLISECONDS)
                .build()

        WorkManager.getInstance(this)
            .enqueueUniqueWork(
                "morning_training_reminder",
                ExistingWorkPolicy.REPLACE,
                workRequest
            )
    }

    private fun createTrainingNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channelId = "training_reminders"
            val channelName = "Entrenamiento"
            val channelDescription = "Recordatorios diarios de entrenamiento"
            val importance = NotificationManager.IMPORTANCE_LOW

            val channel = NotificationChannel(
                channelId,
                channelName,
                importance
            ).apply {
                description = channelDescription
            }
            val notificationManager =
                getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

            notificationManager.createNotificationChannel(channel)
        }
    }
    private fun scheduleEveningTrainingReminder() {

        val now = LocalDateTime.now()
        var nextRun = now.withHour(20).withMinute(0).withSecond(0)

        if (now >= nextRun) {
            nextRun = nextRun.plusDays(1)
        }

        val delay = Duration.between(now, nextRun).toMillis()

        val request =
            OneTimeWorkRequestBuilder<EveningTrainingReminderWorker>()
                .setInitialDelay(delay, TimeUnit.MILLISECONDS)
                .build()

        WorkManager.getInstance(this)
            .enqueueUniqueWork(
                "evening_training_reminder",
                ExistingWorkPolicy.REPLACE,
                request
            )
    }



}