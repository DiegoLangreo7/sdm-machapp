package com.example.machapp.progress

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.machapp.R
import com.example.machapp.data.SessionManager
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.util.Calendar
import kotlin.math.abs
import kotlin.math.round
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.asSharedFlow

class ProgressViewModel(
    private val sessionManager: SessionManager,
    private val context: Context
) : ViewModel() {

    private val db = FirebaseFirestore.getInstance()
    private val currentUserId = sessionManager.getUserId()

    private val _userHeightCm = MutableStateFlow<Double?>(null)
    val userHeightCm: StateFlow<Double?> = _userHeightCm.asStateFlow()

    private val _latestWeight = MutableStateFlow<WeightEntry?>(null)
    val latestWeight: StateFlow<WeightEntry?> = _latestWeight.asStateFlow()

    private val _weightChangePercent = MutableStateFlow(0.0)
    val weightChangePercent: StateFlow<Double> = _weightChangePercent.asStateFlow()

    private val _weightHistory = MutableStateFlow<List<WeightEntry>>(emptyList())
    val weightHistory: StateFlow<List<WeightEntry>> = _weightHistory.asStateFlow()

    private val _totalWeightChange = MutableStateFlow<Double?>(null)
    val totalWeightChange: StateFlow<Double?> = _totalWeightChange.asStateFlow()

    private val _idealWeightRange = MutableStateFlow<String?>(null)
    val idealWeightRange: StateFlow<String?> = _idealWeightRange.asStateFlow()

    private val _bmiValue = MutableStateFlow<Double?>(null)
    val bmiValue: StateFlow<Double?> = _bmiValue.asStateFlow()

    private val _bmiStatus = MutableStateFlow<Int?>(null)
    val bmiStatus: StateFlow<Int?> = _bmiStatus.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _errorMessage = MutableSharedFlow<String>()
    val errorMessage: SharedFlow<String> = _errorMessage.asSharedFlow()

    private val _saveSuccess = MutableSharedFlow<Boolean>()
    val saveSuccess: SharedFlow<Boolean> = _saveSuccess.asSharedFlow()

    private val _stepCount = MutableStateFlow(0)
    val stepCount: StateFlow<Int> = _stepCount.asStateFlow()

    private val _requiresConfirmation = MutableStateFlow<WeightConfirmationData?>(null)
    val requiresConfirmation: StateFlow<WeightConfirmationData?> = _requiresConfirmation.asStateFlow()

    companion object {
        private const val HOURS_24_IN_MILLIS = 24 * 60 * 60 * 1000L
        private const val ABRUPT_CHANGE_THRESHOLD = 0.05
    }

    init {
        loadAllData()
    }

    fun updateStepCount(steps: Int) {
        viewModelScope.launch {
            _stepCount.emit(steps)
        }
    }

    fun loadAllData() {
        viewModelScope.launch {
            _isLoading.emit(true)
            loadUserData()
            loadWeightData()
            _isLoading.emit(false)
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
                _userHeightCm.emit(height)
            }
        } catch (e: Exception) {
            _errorMessage.emit(context.getString(R.string.error_loading_user, e.message ?: ""))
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
                entry?.copy(id = doc.id)
            }

            val allHistory = allHistoryRaw.sortedBy { it.timestamp }

            val calendar = Calendar.getInstance()
            calendar.add(Calendar.DAY_OF_YEAR, -30)
            val thirtyDaysAgo = calendar.timeInMillis

            val historySince30Days = allHistory.filter { it.timestamp >= thirtyDaysAgo }
            val latest = allHistory.lastOrNull()

            _weightHistory.emit(historySince30Days)
            _latestWeight.emit(latest)

            if (historySince30Days.size > 1) {
                val firstMonth = historySince30Days.first().weightKg
                val last = latest?.weightKg ?: 0.0
                val change = ((last - firstMonth) / firstMonth) * 100
                _weightChangePercent.emit(change)
            } else {
                _weightChangePercent.emit(0.0)
            }

            if (allHistory.size > 1) {
                val firstEver = allHistory.first().weightKg
                val last = latest?.weightKg ?: 0.0
                _totalWeightChange.emit(last - firstEver)
            } else {
                _totalWeightChange.emit(0.0)
            }

            calculateBmi(_userHeightCm.value, latest?.weightKg)

        } catch (e: Exception) {
            _errorMessage.emit(context.getString(R.string.error_loading_history, e.message ?: ""))
            Log.e("ProgressViewModel", "Error loading weight", e)
        }
    }

    fun saveHeight(heightCm: Double) {
        if (currentUserId == null) return
        viewModelScope.launch {
            _isLoading.emit(true)
            try {
                val updateMap = hashMapOf<String, Any>("heightCm" to heightCm)
                db.collection("users").document(currentUserId)
                    .set(updateMap, com.google.firebase.firestore.SetOptions.merge())
                    .await()

                _userHeightCm.emit(heightCm)
                calculateBmi(heightCm, _latestWeight.value?.weightKg)
                _saveSuccess.emit(true)
            } catch (e: Exception) {
                _errorMessage.emit(context.getString(R.string.error_saving_height, e.message ?: ""))
            } finally {
                _isLoading.emit(false)
            }
        }
    }

    fun saveNewWeight(weightKg: Double, forceConfirm: Boolean = false) {
        if (currentUserId == null) return

        viewModelScope.launch {
            _isLoading.emit(true)
            try {
                val currentTime = System.currentTimeMillis()

                val snapshot = db.collection("weight_entries")
                    .whereEqualTo("userId", currentUserId)
                    .get()
                    .await()

                val allEntries = snapshot.documents.mapNotNull { doc ->
                    val entry = doc.toObject(WeightEntry::class.java)
                    entry?.copy(id = doc.id)
                }.sortedBy { it.timestamp }

                val entriesLast24h = allEntries.filter {
                    (currentTime - it.timestamp) <= HOURS_24_IN_MILLIS
                }

                val previousEntry = allEntries.filter {
                    (currentTime - it.timestamp) > HOURS_24_IN_MILLIS
                }.lastOrNull()

                if (!forceConfirm && entriesLast24h.isEmpty() && previousEntry != null) {
                    val changePercent = abs((weightKg - previousEntry.weightKg) / previousEntry.weightKg)

                    if (changePercent > ABRUPT_CHANGE_THRESHOLD) {
                        val data = WeightConfirmationData(
                            newWeight = weightKg,
                            previousWeight = previousEntry.weightKg,
                            changePercent = changePercent * 100
                        )
                        _requiresConfirmation.emit(data)
                        _isLoading.emit(false)
                        return@launch
                    }
                }

                for (entry in entriesLast24h) {
                    if (entry.id.isNotEmpty()) {
                        db.collection("weight_entries")
                            .document(entry.id)
                            .delete()
                            .await()
                        Log.d("ProgressViewModel", "Entrada eliminada (duplicado 24h): ${entry.id}")
                    }
                }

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
                _saveSuccess.emit(true)

            } catch (e: Exception) {
                _errorMessage.emit(context.getString(R.string.error_saving_weight, e.message ?: ""))
                Log.e("ProgressViewModel", "Error saving weight", e)
            } finally {
                _isLoading.emit(false)
            }
        }
    }

    fun confirmAndSaveWeight(weightKg: Double) {
        viewModelScope.launch {
            _requiresConfirmation.emit(null)
        }
        saveNewWeight(weightKg, forceConfirm = true)
    }

    fun cancelWeightConfirmation() {
        viewModelScope.launch {
            _requiresConfirmation.emit(null)
        }
    }

    private suspend fun calculateBmi(heightCm: Double?, weightKg: Double?) {
        if (heightCm == null || weightKg == null || heightCm == 0.0) {
            _bmiValue.emit(null)
            _bmiStatus.emit(null)
            _idealWeightRange.emit(null)
            return
        }

        val heightM = heightCm / 100.0
        val bmi = weightKg / (heightM * heightM)

        _bmiValue.emit(bmi)

        val status = when {
            bmi < 18.5 -> R.string.bmi_status_underweight
            bmi < 24.9 -> R.string.bmi_status_normal
            bmi < 29.9 -> R.string.bmi_status_overweight
            else -> R.string.bmi_status_obesity
        }
        _bmiStatus.emit(status)

        val minIdealWeight = 18.5 * (heightM * heightM)
        val maxIdealWeight = 24.9 * (heightM * heightM)

        val minStr = round(minIdealWeight * 10) / 10
        val maxStr = round(maxIdealWeight * 10) / 10

        _idealWeightRange.emit(
            context.getString(R.string.ideal_weight_range_format, minStr, maxStr)
        )
    }
}

data class WeightConfirmationData(
    val newWeight: Double,
    val previousWeight: Double,
    val changePercent: Double
)