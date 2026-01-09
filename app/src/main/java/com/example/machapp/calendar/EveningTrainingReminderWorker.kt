package com.example.machapp.calendar

import android.app.NotificationManager
import com.example.machapp.R
import android.content.Context
import androidx.core.app.NotificationCompat
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.machapp.data.SessionManager
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await
import java.time.LocalDate
import java.time.format.DateTimeFormatter

class EveningTrainingReminderWorker(
    context: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(context, workerParams) {

    override suspend fun doWork(): Result {

        val userId = SessionManager(applicationContext).getUserId()
            ?: return Result.success()

        val today = LocalDate.now()
        val dateKey = today.format(DateTimeFormatter.ofPattern("yyyyMMdd"))
        val dayCode = today.dayOfWeek.name.substring(0, 3)

        val db = FirebaseFirestore.getInstance()

        val workoutId = db.collection("users")
            .document(userId)
            .get()
            .await()
            .getString("activeWorkOutId")
            ?: return Result.success()

        val exercisesSnapshot = db.collection("exercises")
            .whereEqualTo("workoutId", workoutId)
            .whereArrayContains("dayCodes", dayCode)
            .get()
            .await()

        if (exercisesSnapshot.isEmpty) return Result.success()

        val doneSnapshot = db.collection("users")
            .document(userId)
            .collection("exerciseStatus")
            .whereEqualTo("dateKey", dateKey)
            .get()
            .await()

        val doneMap = doneSnapshot.documents.associate {
            it.getString("exerciseId")!! to it.getBoolean("isCompleted")!!
        }

        val hasPending = exercisesSnapshot.documents.any { doc ->
            doneMap[doc.id] != true
        }

        if (hasPending) {
            sendNotification()
        }
        reScheduleForTomorrow()
        return Result.success()
    }
    private fun reScheduleForTomorrow() {
        ReminderScheduler.schedule(
            context = applicationContext,
            uniqueName = "evening_training_reminder",
            workerClass = EveningTrainingReminderWorker::class.java,
            hour = 20,
            minute = 0
        )
    }


    private fun sendNotification() {
        val notification = NotificationCompat.Builder(
            applicationContext,
            "training_reminders"
        )
            .setSmallIcon(R.drawable.ic_dumbbell)
            .setContentTitle(
                applicationContext.getString(
                    R.string.notif_training_evening_title)
            )
            .setContentText(
                applicationContext.getString(
                    R.string.notif_training_evening_text)
            )
            .setAutoCancel(true)
            .build()
        val manager =
            applicationContext.getSystemService(
                Context.NOTIFICATION_SERVICE
            ) as NotificationManager
        manager.notify(1002, notification)
    }
}
