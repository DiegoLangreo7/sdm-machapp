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

    init {
        loadAllData()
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
                doc.toObject(WeightEntry::class.java)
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

    fun saveNewWeight(weightKg: Double) {
        if (currentUserId == null) return
        viewModelScope.launch {
            _isLoading.value = true
            try {
                val newEntryMap = hashMapOf(
                    "userId" to currentUserId,
                    "weightKg" to weightKg,
                    "timestamp" to System.currentTimeMillis()
                )

                db.collection("weight_entries")
                    .add(newEntryMap)
                    .await()

                loadWeightData()
                _saveSuccess.postValue(true)

            } catch (e: Exception) {
                _errorMessage.postValue("Error al guardar peso: ${e.message}")
            } finally {
                _isLoading.value = false
            }
        }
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