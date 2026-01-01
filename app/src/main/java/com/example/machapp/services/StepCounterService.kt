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
        return START_STICKY // Se reinicia si el sistema lo mata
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

        // Actualizar notificación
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
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Muestra el conteo de pasos actual"
                setShowBadge(false)
            }

            val notificationManager = getSystemService(NotificationManager::class.java)
            notificationManager.createNotificationChannel(channel)
        }
    }

    private fun createNotification(steps: Int): Notification {
        val intent = Intent(this, MainActivity::class.java)
        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            intent,
            PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("Contador de Pasos")
            .setContentText("$steps pasos hoy")
            .setSmallIcon(R.drawable.baseline_arrow_forward_24) // Tu icono de pasos
            .setContentIntent(pendingIntent)
            .setOngoing(true) // No se puede deslizar para cerrar
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .build()
    }

    override fun onDestroy() {
        super.onDestroy()
        sensorManager?.unregisterListener(this)
        Log.d("StepCounterService", "Service destruido")
    }

    override fun onBind(intent: Intent?): IBinder? = null
}