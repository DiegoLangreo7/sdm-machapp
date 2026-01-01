package com.example.machapp.progress

import android.util.Log
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.machapp.data.SessionManager
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.util.Calendar
import kotlin.math.abs
import kotlin.math.round

class ProgressViewModel(private val sessionManager: SessionManager) : ViewModel() {

    private val db = FirebaseFirestore.getInstance()
    private val currentUserId = sessionManager.getUserId()

    private val _userHeightCm = MutableLiveData<Double?>()
    val userHeightCm: LiveData<Double?> = _userHeightCm

    private val _latestWeight = MutableLiveData<WeightEntry?>()
    val latestWeight: LiveData<WeightEntry?> = _latestWeight

    private val _weightChangePercent = MutableLiveData<Double>()
    val weightChangePercent: LiveData<Double> = _weightChangePercent

    private val _weightHistory = MutableLiveData<List<WeightEntry>>()
    val weightHistory: LiveData<List<WeightEntry>> = _weightHistory

    private val _totalWeightChange = MutableLiveData<Double?>()
    val totalWeightChange: LiveData<Double?> = _totalWeightChange

    private val _idealWeightRange = MutableLiveData<String?>()
    val idealWeightRange: LiveData<String?> = _idealWeightRange

    private val _bmiValue = MutableLiveData<Double?>()
    val bmiValue: LiveData<Double?> = _bmiValue

    private val _bmiStatus = MutableLiveData<String?>()
    val bmiStatus: LiveData<String?> = _bmiStatus

    private val _isLoading = MutableLiveData<Boolean>()
    val isLoading: LiveData<Boolean> = _isLoading

    private val _errorMessage = MutableLiveData<String?>()
    val errorMessage: LiveData<String?> = _errorMessage

    private val _saveSuccess = MutableLiveData<Boolean>()
    val saveSuccess: LiveData<Boolean> = _saveSuccess

    // Nuevo LiveData para pasos
    private val _stepCount = MutableLiveData<Int>()
    val stepCount: LiveData<Int> = _stepCount

    // Nuevo LiveData para solicitar confirmación
    private val _requiresConfirmation = MutableLiveData<WeightConfirmationData?>()
    val requiresConfirmation: LiveData<WeightConfirmationData?> = _requiresConfirmation

    // Constantes para validación
    companion object {
        private const val HOURS_24_IN_MILLIS = 24 * 60 * 60 * 1000L
        private const val ABRUPT_CHANGE_THRESHOLD = 0.05 // 5% de cambio se considera brusco
    }

    init {
        loadAllData()
    }

    /**
     * Actualiza el contador de pasos en la UI
     */
    fun updateStepCount(steps: Int) {
        _stepCount.value = steps
    }

    fun loadAllData() {
        viewModelScope.launch {
            _isLoading.value = true
            loadUserData()
            loadWeightData()
            _isLoading.value = false
        }
    }

    private suspend fun loadUserData() {
        if (currentUserId == null) {
            Log.e("ProgressViewModel", "No hay usuario logueado")
            return
        }
        try {
            val doc = db.collection("users").document(currentUserId).get().await()
            if (doc.exists()) {
                val height = doc.getDouble("heightCm")
                _userHeightCm.postValue(height)
            }
        } catch (e: Exception) {
            _errorMessage.postValue("Error al cargar usuario: ${e.message}")
        }
    }

    private suspend fun loadWeightData() {
        if (currentUserId == null) return
        try {
            Log.d("ProgressViewModel", "Buscando en colección raíz 'weight_entries' para userId: $currentUserId")

            val snapshot = db.collection("weight_entries")
                .whereEqualTo("userId", currentUserId)
                .get()
                .await()

            if (snapshot.isEmpty) {
                Log.w("ProgressViewModel", "No se encontraron pesos para este usuario.")
            }

            val allHistoryRaw = snapshot.documents.mapNotNull { doc ->
                val entry = doc.toObject(WeightEntry::class.java)
                entry?.copy(id = doc.id) // Guardamos el ID del documento
            }

            // Ordenamos por timestamp en memoria
            val allHistory = allHistoryRaw.sortedBy { it.timestamp }

            // Lógica de 30 días
            val calendar = Calendar.getInstance()
            calendar.add(Calendar.DAY_OF_YEAR, -30)
            val thirtyDaysAgo = calendar.timeInMillis

            val historySince30Days = allHistory.filter { it.timestamp >= thirtyDaysAgo }
            val latest = allHistory.lastOrNull()

            _weightHistory.postValue(historySince30Days)
            _latestWeight.postValue(latest)

            // Cálculo Porcentual Mensual
            if (historySince30Days.size > 1) {
                val firstMonth = historySince30Days.first().weightKg
                val last = latest?.weightKg ?: 0.0
                val change = ((last - firstMonth) / firstMonth) * 100
                _weightChangePercent.postValue(change)
            } else {
                _weightChangePercent.postValue(0.0)
            }

            // Cálculo Total Histórico
            if (allHistory.size > 1) {
                val firstEver = allHistory.first().weightKg
                val last = latest?.weightKg ?: 0.0
                _totalWeightChange.postValue(last - firstEver)
            } else {
                _totalWeightChange.postValue(0.0)
            }

            calculateBmi(_userHeightCm.value, latest?.weightKg)

        } catch (e: Exception) {
            _errorMessage.postValue("Error historial: ${e.message}")
            Log.e("ProgressViewModel", "Error loading weight", e)
        }
    }

    fun saveHeight(heightCm: Double) {
        if (currentUserId == null) return
        viewModelScope.launch {
            _isLoading.value = true
            try {
                val updateMap = hashMapOf<String, Any>("heightCm" to heightCm)
                db.collection("users").document(currentUserId)
                    .set(updateMap, com.google.firebase.firestore.SetOptions.merge())
                    .await()

                _userHeightCm.postValue(heightCm)
                calculateBmi(heightCm, _latestWeight.value?.weightKg)
                _saveSuccess.postValue(true)
            } catch (e: Exception) {
                _errorMessage.postValue("Error al guardar altura: ${e.message}")
            } finally {
                _isLoading.value = false
            }
        }
    }

    /**
     * Guarda un nuevo peso con validaciones:
     * 1. Elimina entradas dentro de las últimas 24h
     * 2. Solicita confirmación si el cambio es brusco (>5%) y NO está en 24h
     */
    fun saveNewWeight(weightKg: Double, forceConfirm: Boolean = false) {
        if (currentUserId == null) return

        viewModelScope.launch {
            _isLoading.value = true
            try {
                val currentTime = System.currentTimeMillis()

                // Obtener todas las entradas del usuario
                val snapshot = db.collection("weight_entries")
                    .whereEqualTo("userId", currentUserId)
                    .get()
                    .await()

                val allEntries = snapshot.documents.mapNotNull { doc ->
                    val entry = doc.toObject(WeightEntry::class.java)
                    entry?.copy(id = doc.id)
                }.sortedBy { it.timestamp }

                // 1. Buscar entradas en las últimas 24 horas
                val entriesLast24h = allEntries.filter {
                    (currentTime - it.timestamp) <= HOURS_24_IN_MILLIS
                }

                // 2. Obtener la última entrada anterior a las 24h
                val previousEntry = allEntries.filter {
                    (currentTime - it.timestamp) > HOURS_24_IN_MILLIS
                }.lastOrNull()

                // 3. Validar si el cambio es brusco (solo si NO hay entradas en 24h)
                if (!forceConfirm && entriesLast24h.isEmpty() && previousEntry != null) {
                    val changePercent = abs((weightKg - previousEntry.weightKg) / previousEntry.weightKg)

                    if (changePercent > ABRUPT_CHANGE_THRESHOLD) {
                        // Solicitar confirmación
                        val data = WeightConfirmationData(
                            newWeight = weightKg,
                            previousWeight = previousEntry.weightKg,
                            changePercent = changePercent * 100
                        )
                        _requiresConfirmation.postValue(data)
                        _isLoading.value = false
                        return@launch
                    }
                }

                // 4. Eliminar todas las entradas de las últimas 24h
                for (entry in entriesLast24h) {
                    if (entry.id.isNotEmpty()) {
                        db.collection("weight_entries")
                            .document(entry.id)
                            .delete()
                            .await()
                        Log.d("ProgressViewModel", "Entrada eliminada (duplicado 24h): ${entry.id}")
                    }
                }

                // 5. Guardar la nueva entrada
                val newEntryMap = hashMapOf(
                    "userId" to currentUserId,
                    "weightKg" to weightKg,
                    "timestamp" to currentTime
                )

                db.collection("weight_entries")
                    .add(newEntryMap)
                    .await()

                Log.d("ProgressViewModel", "Nueva entrada guardada: $weightKg kg")

                loadWeightData()
                _saveSuccess.postValue(true)

            } catch (e: Exception) {
                _errorMessage.postValue("Error al guardar peso: ${e.message}")
                Log.e("ProgressViewModel", "Error saving weight", e)
            } finally {
                _isLoading.value = false
            }
        }
    }

    /**
     * Confirma y guarda un peso que previamente requirió confirmación
     */
    fun confirmAndSaveWeight(weightKg: Double) {
        _requiresConfirmation.value = null
        saveNewWeight(weightKg, forceConfirm = true)
    }

    /**
     * Cancela la solicitud de confirmación
     */
    fun cancelWeightConfirmation() {
        _requiresConfirmation.value = null
    }

    private fun calculateBmi(heightCm: Double?, weightKg: Double?) {
        if (heightCm == null || weightKg == null || heightCm == 0.0) {
            _bmiValue.postValue(null)
            _bmiStatus.postValue(null)
            _idealWeightRange.postValue(null)
            return
        }

        val heightM = heightCm / 100.0
        val bmi = weightKg / (heightM * heightM)

        _bmiValue.postValue(bmi)

        val status = when {
            bmi < 18.5 -> "Bajo Peso"
            bmi < 24.9 -> "Peso Normal"
            bmi < 29.9 -> "Sobrepeso"
            else -> "Obesidad"
        }
        _bmiStatus.postValue(status)

        val minIdealWeight = 18.5 * (heightM * heightM)
        val maxIdealWeight = 24.9 * (heightM * heightM)

        val minStr = round(minIdealWeight * 10) / 10
        val maxStr = round(maxIdealWeight * 10) / 10

        _idealWeightRange.postValue("$minStr - $maxStr kg")
    }

    fun clearMessages() {
        _errorMessage.value = null
        _saveSuccess.value = false
    }
}

/**
 * Data class para almacenar información de confirmación de peso
 */
data class WeightConfirmationData(
    val newWeight: Double,
    val previousWeight: Double,
    val changePercent: Double
)