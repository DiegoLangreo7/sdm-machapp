package com.example.machapp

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
import com.example.machapp.calendar.ReminderScheduler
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
        // Arranque inicial
        ReminderScheduler.schedule(
            this,
            "morning_training_reminder",
            MorningTrainingReminderWorker::class.java,
            8,
            0
        )

        ReminderScheduler.schedule(
            this,
            "evening_training_reminder",
            EveningTrainingReminderWorker::class.java,
            20,
            0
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
                getSystemService(NOTIFICATION_SERVICE) as NotificationManager

            notificationManager.createNotificationChannel(channel)
        }
    }



}