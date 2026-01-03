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
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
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

    private var currentUserId: String? = null
    private var isInitialized = false
    private var sensorInitialized = false

    private var isShuttingDown = false

    private val db = FirebaseFirestore.getInstance()
    private val serviceScope = CoroutineScope(Dispatchers.IO + SupervisorJob())

    private fun getSharedPreferences(): android.content.SharedPreferences {
        val prefsName = if (currentUserId != null) {
            "StepCounter_$currentUserId"
        } else {
            "StepCounter_guest"
        }
        return getSharedPreferences(prefsName, Context.MODE_PRIVATE)
    }

    companion object {
        private const val NOTIFICATION_ID = 1001
        private const val CHANNEL_ID = "step_counter_channel"
        const val ACTION_START = "ACTION_START"
        const val ACTION_STOP = "ACTION_STOP"
        const val EXTRA_USER_ID = "EXTRA_USER_ID"

        private const val FIREBASE_SYNC_INTERVAL = 5 * 60 * 1000L
        private const val SESSION_CHECK_INTERVAL = 2 * 60 * 1000L

        private const val SESSION_PREFS_NAME = "machapp_prefs"
        private const val SESSION_USER_ID_KEY = "key_user_id"
    }

    private var notificationCheckTimer: java.util.Timer? = null
    private var firebaseSyncTimer: java.util.Timer? = null
    private var sessionCheckTimer: java.util.Timer? = null
    private var lastFirebaseSyncTime = 0L

    override fun onCreate() {
        super.onCreate()
        Log.d("StepCounterService", "Service creado")

        sensorManager = getSystemService(Context.SENSOR_SERVICE) as SensorManager
        stepCounterSensor = sensorManager?.getDefaultSensor(Sensor.TYPE_STEP_COUNTER)
        stepDetectorSensor = sensorManager?.getDefaultSensor(Sensor.TYPE_STEP_DETECTOR)

        createNotificationChannel()
    }

    private fun initializeService() {
        serviceScope.launch {
            try {
                Log.d("StepCounterService", "═══════════════════════════════════")
                Log.d("StepCounterService", "🚀 INICIANDO SERVICIO")
                Log.d("StepCounterService", "👤 Usuario: $currentUserId")
                Log.d("StepCounterService", "═══════════════════════════════════")

                val firebaseData = loadStepsFromFirebase()
                loadPreviousSteps(firebaseData)

                startForeground(NOTIFICATION_ID, createNotification(stepsToday))
                registerSensorListener()
                startNotificationMonitoring()
                startFirebaseSync()
                startSessionValidation()

                isInitialized = true
                Log.d("StepCounterService", "═══════════════════════════════════")
                Log.d("StepCounterService", "✅ SERVICIO INICIALIZADO")
                Log.d("StepCounterService", "📊 Pasos iniciales: $stepsToday")
                Log.d("StepCounterService", "═══════════════════════════════════")
            } catch (e: Exception) {
                Log.e("StepCounterService", "❌ Error inicializando servicio", e)
                stopSelf()
            }
        }
    }

    private suspend fun loadStepsFromFirebase(): FirebaseStepsData? {
        if (currentUserId == null) {
            Log.w("StepCounterService", "⚠️ No hay userId")
            return null
        }

        return try {
            Log.d("StepCounterService", "📡 Consultando Firebase...")

            val document = db.collection("users")
                .document(currentUserId!!)
                .get()
                .await()

            if (document.exists()) {
                val steps = document.getLong("stepsToday")?.toInt()
                val lastDate = document.getString("lastStepDate")

                Log.d("StepCounterService", "📡 Firebase: ${steps ?: "null"} pasos, fecha: '${lastDate ?: "null"}'")

                if (steps != null && !lastDate.isNullOrEmpty()) {
                    FirebaseStepsData(steps, lastDate)
                } else {
                    Log.w("StepCounterService", "⚠️ Firebase tiene campos vacíos")
                    null
                }
            } else {
                Log.d("StepCounterService", "📡 Firebase: Usuario nuevo")
                null
            }
        } catch (e: Exception) {
            Log.e("StepCounterService", "❌ Error consultando Firebase", e)
            null
        }
    }

    private fun loadPreviousSteps(firebaseData: FirebaseStepsData?) {
        val sharedPrefs = getSharedPreferences()
        val today = getCurrentDate()

        val localDate = sharedPrefs.getString("saved_date", null)
        val localSteps = sharedPrefs.getInt("current_steps", 0)
        val localPreviousTotal = sharedPrefs.getFloat("previous_total_steps", 0f)

        Log.d("StepCounterService", "📊 Hoy: '$today' | Local: $localSteps ('$localDate') | Firebase: ${firebaseData?.steps} ('${firebaseData?.lastDate}')")

        val decision = when {
            localDate != today && firebaseData?.lastDate != today -> {
                Log.d("StepCounterService", "🆕 Día nuevo")
                DecisionData(0, 0f, true, "Día nuevo")
            }

            localDate == today -> {
                Log.d("StepCounterService", "📱 Datos locales")
                val sensorNeedsInit = localPreviousTotal == 0f
                DecisionData(localSteps, localPreviousTotal, sensorNeedsInit, "Local")
            }

            firebaseData?.lastDate == today -> {
                Log.d("StepCounterService", "☁️ Firebase (reinstalación)")
                DecisionData(firebaseData.steps, 0f, true, "Firebase")
            }

            else -> {
                Log.d("StepCounterService", "🔄 Sin datos")
                DecisionData(0, 0f, true, "Vacío")
            }
        }

        stepsToday = decision.steps
        previousTotalSteps = decision.previousTotal
        sensorInitialized = !decision.sensorNeedsInit

        saveToSharedPreferences(today, previousTotalSteps, stepsToday)

        Log.d("StepCounterService", "✅ ${decision.reason}: $stepsToday pasos")
    }

    private fun saveToSharedPreferences(date: String, previousTotal: Float, currentSteps: Int) {
        getSharedPreferences().edit()
            .putString("saved_date", date)
            .putFloat("previous_total_steps", previousTotal)
            .putInt("current_steps", currentSteps)
            .apply()
    }

    private fun getCurrentDate(): String {
        val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        return dateFormat.format(Date())
    }

    private fun registerSensorListener() {
        stepCounterSensor?.let { sensor ->
            sensorManager?.registerListener(this, sensor, SensorManager.SENSOR_DELAY_NORMAL)
            Log.d("StepCounterService", "✅ STEP_COUNTER registrado")
        }

        stepDetectorSensor?.let { sensor ->
            sensorManager?.registerListener(this, sensor, SensorManager.SENSOR_DELAY_NORMAL)
            Log.d("StepCounterService", "✅ STEP_DETECTOR registrado")
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> {
                currentUserId = intent.getStringExtra(EXTRA_USER_ID)

                if (currentUserId != null) {
                    initializeService()
                } else {
                    Log.e("StepCounterService", "❌ No userId, deteniendo")
                    stopSelf()
                }
            }
            ACTION_STOP -> {
                Log.d("StepCounterService", "🛑 ACTION_STOP recibida")
                shutdownService()
            }
        }
        return START_STICKY
    }

    override fun onSensorChanged(event: SensorEvent?) {
        // NUEVO: No procesar si estamos muriendo
        if (!isInitialized || isShuttingDown) return

        when (event?.sensor?.type) {
            Sensor.TYPE_STEP_COUNTER -> {
                totalSteps = event.values[0]

                if (!sensorInitialized) {
                    previousTotalSteps = totalSteps - stepsToday

                    Log.d("StepCounterService", "🎯 Sensor inicializado: previousTotal = $previousTotalSteps")

                    getSharedPreferences().edit()
                        .putFloat("previous_total_steps", previousTotalSteps)
                        .apply()

                    sensorInitialized = true
                }

                stepsToday = (totalSteps - previousTotalSteps).toInt()

                if (stepsToday < 0) {
                    Log.w("StepCounterService", "⚠️ Pasos negativos, corrigiendo")
                    previousTotalSteps = totalSteps
                    stepsToday = 0
                }

                saveAndUpdateNotification()
            }

            Sensor.TYPE_STEP_DETECTOR -> {
                stepsToday++
                saveAndUpdateNotification()
            }
        }
    }

    private fun saveAndUpdateNotification() {
        if (isShuttingDown) return

        getSharedPreferences().edit()
            .putInt("current_steps", stepsToday)
            .apply()

        val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.notify(NOTIFICATION_ID, createNotification(stepsToday))

        serviceScope.launch {
            syncStepsToFirebase()
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Contador de Pasos",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Muestra el conteo de pasos en tiempo real"
                setSound(null, null)
                enableVibration(false)
                enableLights(false)
                setShowBadge(false)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            }

            val notificationManager = getSystemService(NotificationManager::class.java)
            notificationManager.createNotificationChannel(channel)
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
            .setOngoing(true)
            .setSound(null)
            .setVibrate(null)
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setAutoCancel(false)
            .setShowWhen(false)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setOnlyAlertOnce(true)
            .build()
    }

    private fun startNotificationMonitoring() {
        notificationCheckTimer = java.util.Timer()
        notificationCheckTimer?.schedule(object : java.util.TimerTask() {
            override fun run() {
                if (isShuttingDown) return
                ensureNotificationVisible()
            }
        }, 10000, 10000)
    }

    private fun ensureNotificationVisible() {
        if (isShuttingDown) return

        try {
            val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                val activeNotifications = notificationManager.activeNotifications
                val ourNotificationExists = activeNotifications.any { it.id == NOTIFICATION_ID }

                if (!ourNotificationExists) {
                    Log.w("StepCounterService", "Notificación eliminada, recreando...")
                    startForeground(NOTIFICATION_ID, createNotification(stepsToday))
                }
            }
        } catch (e: Exception) {
            Log.e("StepCounterService", "Error verificando notificación", e)
        }
    }

    private fun startFirebaseSync() {
        firebaseSyncTimer = java.util.Timer()
        firebaseSyncTimer?.schedule(object : java.util.TimerTask() {
            override fun run() {
                if (isShuttingDown) return
                serviceScope.launch {
                    syncStepsToFirebase(force = true)
                }
            }
        }, FIREBASE_SYNC_INTERVAL, FIREBASE_SYNC_INTERVAL)
    }

    private suspend fun syncStepsToFirebase(force: Boolean = false) {
        if (currentUserId == null || !isInitialized || isShuttingDown) return

        val currentTime = System.currentTimeMillis()

        if (!force && (currentTime - lastFirebaseSyncTime) < 30000) {
            return
        }

        lastFirebaseSyncTime = currentTime

        try {
            val updateMap = hashMapOf<String, Any>(
                "stepsToday" to stepsToday,
                "lastStepDate" to getCurrentDate()
            )

            db.collection("users")
                .document(currentUserId!!)
                .set(updateMap, com.google.firebase.firestore.SetOptions.merge())
                .await()

            Log.d("StepCounterService", "📡 ✅ Sincronizado: $stepsToday pasos")
        } catch (e: Exception) {
            Log.e("StepCounterService", "📡 ❌ Error sincronizando", e)
        }
    }

    private fun startSessionValidation() {
        sessionCheckTimer = java.util.Timer()
        sessionCheckTimer?.schedule(object : java.util.TimerTask() {
            override fun run() {
                if (isShuttingDown) return
                validateSession()
            }
        }, SESSION_CHECK_INTERVAL, SESSION_CHECK_INTERVAL)
    }

    private fun validateSession() {
        if (isShuttingDown) return

        try {
            val sessionPrefs = getSharedPreferences(SESSION_PREFS_NAME, Context.MODE_PRIVATE)
            val activeUserId = sessionPrefs.getString(SESSION_USER_ID_KEY, null)

            Log.d("StepCounterService", "🔍 Validando: servicio=$currentUserId, sesión=$activeUserId")

            when {
                activeUserId.isNullOrEmpty() -> {
                    Log.w("StepCounterService", "⚠️ No hay sesión, deteniendo")
                    shutdownService()
                }

                activeUserId != currentUserId -> {
                    Log.w("StepCounterService", "⚠️ Usuario cambió, deteniendo")
                    shutdownService()
                }

                else -> {
                    Log.d("StepCounterService", "✅ Sesión válida")
                }
            }
        } catch (e: Exception) {
            Log.e("StepCounterService", "❌ Error validando sesión", e)
        }
    }

    private fun shutdownService() {
        if (isShuttingDown) {
            Log.w("StepCounterService", "⚠️ Ya está en proceso de apagado, ignorando")
            return
        }

        isShuttingDown = true
        Log.d("StepCounterService", "🛑 Iniciando apagado del servicio...")

        // PASO 1: Cancelar TODOS los timers INMEDIATAMENTE
        notificationCheckTimer?.cancel()
        notificationCheckTimer = null

        firebaseSyncTimer?.cancel()
        firebaseSyncTimer = null

        sessionCheckTimer?.cancel()
        sessionCheckTimer = null

        Log.d("StepCounterService", "✅ Timers cancelados")

        // PASO 2: Desregistrar sensores
        sensorManager?.unregisterListener(this)
        Log.d("StepCounterService", "✅ Sensores desregistrados")

        // PASO 3: Sincronizar última vez
        serviceScope.launch {
            try {
                syncStepsToFirebase(force = true)
                Log.d("StepCounterService", "✅ Sincronización final completada")
            } catch (e: Exception) {
                Log.e("StepCounterService", "❌ Error en sincronización final", e)
            } finally {
                // PASO 4: Cancelar coroutines y detener servicio
                serviceScope.cancel()
                stopSelf()
                Log.d("StepCounterService", "✅ Servicio detenido para usuario $currentUserId")
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()

        Log.d("StepCounterService", "🔥 onDestroy llamado")

        if (!isShuttingDown) {
            // Si llegamos aquí sin haber llamado shutdownService, hacerlo ahora
            shutdownService()
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null
}

private data class DecisionData(
    val steps: Int,
    val previousTotal: Float,
    val sensorNeedsInit: Boolean,
    val reason: String
)

data class FirebaseStepsData(
    val steps: Int,
    val lastDate: String
)