package com.example.machapp.calendar

import android.app.NotificationManager
import android.content.Context
import androidx.core.app.NotificationCompat
import com.example.machapp.R

object TrainingNotificationHelper {

    fun showTrainingCompleted(context: Context) {

        val notification = NotificationCompat.Builder(
            context,
            "training_reminders"
        )
            .setSmallIcon(R.drawable.ic_dumbbell)
            .setContentTitle(
                context.getString(
                    R.string.notif_training_completed_title
                )
            )
            .setContentText(
                context.getString(
                    R.string.notif_training_completed_text
                )
            )
            .setAutoCancel(true)
            .build()

        val manager =
            context.getSystemService(
                Context.NOTIFICATION_SERVICE
            ) as
                    NotificationManager

        manager.notify(2001, notification)
    }
}
