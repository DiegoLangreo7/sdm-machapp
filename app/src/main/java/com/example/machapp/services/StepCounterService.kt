package com.example.machapp.services

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import android.os.IBinder
import android.util.Log
import androidx.core.app.NotificationCompat
import com.example.machapp.MainActivity
import com.example.machapp.R
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class StepCounterService : Service(), SensorEventListener {

    private var sensorManager: SensorManager? = null
    private var stepCounterSensor: Sensor? = null
    private var stepDetectorSensor: Sensor? = null

    private var totalSteps = 0f
    private var previousTotalSteps = 0f
    private var stepsToday = 0

    private val sharedPreferences by lazy {
        getSharedPreferences("StepCounter", Context.MODE_PRIVATE)
    }

    companion object {
        private const val NOTIFICATION_ID = 1001
        private const val CHANNEL_ID = "step_counter_channel"
        const val ACTION_START = "ACTION_START"
        const val ACTION_STOP = "ACTION_STOP"
    }

    private var notificationCheckTimer: java.util.Timer? = null

    override fun onCreate() {
        super.onCreate()
        Log.d("StepCounterService", "Service creado")

        sensorManager = getSystemService(Context.SENSOR_SERVICE) as SensorManager
        stepCounterSensor = sensorManager?.getDefaultSensor(Sensor.TYPE_STEP_COUNTER)
        stepDetectorSensor = sensorManager?.getDefaultSensor(Sensor.TYPE_STEP_DETECTOR)

        loadPreviousSteps()
        createNotificationChannel()
        startForeground(NOTIFICATION_ID, createNotification(stepsToday))
        registerSensorListener()
        startNotificationMonitoring()
    }

    private fun loadPreviousSteps() {
        val today = getCurrentDate()
        val savedDate = sharedPreferences.getString("saved_date", "")

        if (today == savedDate) {
            previousTotalSteps = sharedPreferences.getFloat("previous_total_steps", 0f)
            stepsToday = sharedPreferences.getInt("current_steps", 0)
        } else {
            previousTotalSteps = 0f
            stepsToday = 0
            sharedPreferences.edit()
                .putString("saved_date", today)
                .putFloat("previous_total_steps", 0f)
                .putInt("current_steps", 0)
                .apply()
        }

        Log.d("StepCounterService", "Pasos cargados: $stepsToday")
    }

    private fun getCurrentDate(): String {
        val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        return dateFormat.format(Date())
    }

    private fun registerSensorListener() {
        stepCounterSensor?.let { sensor ->
            sensorManager?.registerListener(this, sensor, SensorManager.SENSOR_DELAY_NORMAL)
            Log.d("StepCounterService", "Listener STEP_COUNTER registrado")
        }

        stepDetectorSensor?.let { sensor ->
            sensorManager?.registerListener(this, sensor, SensorManager.SENSOR_DELAY_NORMAL)
            Log.d("StepCounterService", "Listener STEP_DETECTOR registrado")
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                stopSelf()
            }
        }
        return START_STICKY
    }

    override fun onSensorChanged(event: SensorEvent?) {
        when (event?.sensor?.type) {
            Sensor.TYPE_STEP_COUNTER -> {
                totalSteps = event.values[0]

                if (previousTotalSteps == 0f) {
                    previousTotalSteps = totalSteps
                    sharedPreferences.edit()
                        .putFloat("previous_total_steps", totalSteps)
                        .apply()
                }

                stepsToday = (totalSteps - previousTotalSteps).toInt()
                saveAndUpdateNotification()
            }

            Sensor.TYPE_STEP_DETECTOR -> {
                stepsToday++
                saveAndUpdateNotification()
            }
        }
    }

    private fun saveAndUpdateNotification() {
        sharedPreferences.edit()
            .putInt("current_steps", stepsToday)
            .apply()

        // Actualizar notificación SILENCIOSAMENTE
        val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.notify(NOTIFICATION_ID, createNotification(stepsToday))

        Log.d("StepCounterService", "Pasos actualizados: $stepsToday")
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
        // No necesario
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Contador de Pasos",
                NotificationManager.IMPORTANCE_LOW // ← LOW = sin sonido, sin vibración
            ).apply {
                description = "Muestra el conteo de pasos en tiempo real"

                // Deshabilitar sonido y vibración
                setSound(null, null)
                enableVibration(false)
                enableLights(false)

                // Evitar que aparezca como banner emergente
                setShowBadge(false)

                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            }

            val notificationManager = getSystemService(NotificationManager::class.java)
            notificationManager.createNotificationChannel(channel)

            Log.d("StepCounterService", "Canal de notificación creado (silencioso)")
        }
    }

    private fun createNotification(steps: Int): Notification {
        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }

        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("Contador de Pasos")
            .setContentText("$steps pasos hoy")
            .setSmallIcon(R.drawable.baseline_arrow_forward_24)
            .setContentIntent(pendingIntent)

            // Hacer la notificación permanente (no se puede deslizar)
            .setOngoing(true)

            // Sin sonido, sin vibración
            .setSound(null)
            .setVibrate(null)
            .setSilent(true)

            // Prioridad baja = no interrumpe
            .setPriority(NotificationCompat.PRIORITY_LOW)

            // Visible en pantalla de bloqueo
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)

            // No se puede cerrar
            .setAutoCancel(false)

            // Sin timestamp
            .setShowWhen(false)

            // Categoría de servicio
            .setCategory(NotificationCompat.CATEGORY_SERVICE)

            // Solo actualiza el contenido, no crea nueva notificación
            .setOnlyAlertOnce(true)

            .build()
    }

    private fun startNotificationMonitoring() {
        notificationCheckTimer = java.util.Timer()
        notificationCheckTimer?.schedule(object : java.util.TimerTask() {
            override fun run() {
                ensureNotificationVisible()
            }
        }, 10000, 10000) // Verificar cada 10 segundos
    }

    private fun ensureNotificationVisible() {
        try {
            val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

            // Verificar si hay notificaciones activas
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                val activeNotifications = notificationManager.activeNotifications
                val ourNotificationExists = activeNotifications.any { it.id == NOTIFICATION_ID }

                if (!ourNotificationExists) {
                    Log.w("StepCounterService", "Notificación eliminada, recreando...")

                    // Recrear la notificación
                    startForeground(NOTIFICATION_ID, createNotification(stepsToday))
                }
            }
        } catch (e: Exception) {
            Log.e("StepCounterService", "Error verificando notificación", e)
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        notificationCheckTimer?.cancel()
        notificationCheckTimer = null
        sensorManager?.unregisterListener(this)
        Log.d("StepCounterService", "Service destruido")
    }

    override fun onBind(intent: Intent?): IBinder? = null
}