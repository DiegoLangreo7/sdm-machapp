package com.example.machapp.progress

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
// ¡IMPORTANTE! Importar R para acceder a los IDs
import com.example.machapp.R
import com.example.machapp.auth.User
import com.example.machapp.data.SessionManager
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.util.concurrent.TimeUnit
import kotlin.math.pow
import kotlin.math.round


data class BmiStatus(
    val bmi: Double?,
    val labelResId: Int,
    val progress: Int
)

class ProgressViewModel(
    private val sessionManager: SessionManager
) : ViewModel() {

    private val db = FirebaseFirestore.getInstance()
    private val currentUserId: String? = sessionManager.getUserId()

    private val _userHeightCm = MutableLiveData<Double?>()
    val userHeightCm: LiveData<Double?> = _userHeightCm

    private val _latestWeight = MutableLiveData<WeightEntry?>()
    val latestWeight: LiveData<WeightEntry?> = _latestWeight

    private val _weightHistory = MutableLiveData<List<WeightEntry>>()
    val weightHistory: LiveData<List<WeightEntry>> = _weightHistory

    private val _weightChangePercent = MutableLiveData<Double?>()
    val weightChangePercent: LiveData<Double?> = _weightChangePercent

    private val _bmiStatus = MutableLiveData<BmiStatus>()
    val bmiStatus: LiveData<BmiStatus> = _bmiStatus

    init {
        loadAllData()
    }

    fun loadAllData() {
        if (currentUserId == null) return // No hay usuario logueado
        viewModelScope.launch {
            loadUserData()
            loadWeightData()
        }
    }

    private suspend fun loadUserData() {
        if (currentUserId == null) return
        try {
            val doc = withContext(Dispatchers.IO) {
                db.collection("users").document(currentUserId).get().await()
            }
            val user = doc.toObject(User::class.java)
            _userHeightCm.postValue(user?.heightCm)
            calculateBmi(user?.heightCm, _latestWeight.value?.weightKg)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private suspend fun loadWeightData() {
        if (currentUserId == null) return
        try {
            val thirtyDaysAgo = System.currentTimeMillis() - TimeUnit.DAYS.toMillis(30)

            // Consulta: Entradas del usuario
            val snapshot = withContext(Dispatchers.IO) {
                db.collection("weight_entries")
                    .whereEqualTo("userId", currentUserId)
                    .get()
                    .await()
            }

            val allHistoryRaw = snapshot.documents.mapNotNull { it.toObject(WeightEntry::class.java) }

            // Ordenamos en memoria
            val allHistory = allHistoryRaw.sortedBy { it.timestamp }

            // Filtramos en memoria por fecha (aunque también se podría hacer en la query combinada)
            val historySince30Days = allHistory.filter { it.timestamp >= thirtyDaysAgo }

            val latest = allHistory.lastOrNull()

            _weightHistory.postValue(historySince30Days)
            _latestWeight.postValue(latest)

            // Calcular cambio
            if (historySince30Days.size > 1) {
                val first = historySince30Days.first().weightKg
                val last = historySince30Days.last().weightKg
                val change = ((last - first) / first) * 100
                _weightChangePercent.postValue(change)
            } else {
                _weightChangePercent.postValue(0.0)
            }

            // Recalcular IMC con el peso más reciente
            calculateBmi(_userHeightCm.value, latest?.weightKg)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }


    fun saveHeight(heightStr: String) {
        val height = heightStr.toDoubleOrNull()
        if (height == null || height <= 0 || currentUserId == null) return

        viewModelScope.launch(Dispatchers.IO) {
            try {
                db.collection("users").document(currentUserId)
                    .update("heightCm", height)
                    .await()

                withContext(Dispatchers.Main) {
                    _userHeightCm.value = height
                    calculateBmi(height, _latestWeight.value?.weightKg)
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    fun saveNewWeight(weightStr: String) {
        val weight = weightStr.toDoubleOrNull()
        if (weight == null || weight <= 0 || currentUserId == null) return

        val newEntry = WeightEntry(
            userId = currentUserId,
            weightKg = weight,
            timestamp = System.currentTimeMillis()
        )
        viewModelScope.launch(Dispatchers.IO) {
            try {
                db.collection("weight_entries").add(newEntry).await()
                loadWeightData() // Recargar
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    private fun calculateBmi(heightCm: Double?, weightKg: Double?) {
        if (heightCm == null || weightKg == null || heightCm <= 0 || weightKg <= 0) {
            _bmiStatus.postValue(BmiStatus(null, R.string.progress_bmi_label_add_data, 0))
            return
        }

        val heightM = heightCm / 100.0
        val bmi = weightKg / (heightM * heightM)

        // Ahora asignamos IDs de R.string, no texto fijo
        val (labelResId, progress) = when {
            bmi < 18.5 -> R.string.progress_bmi_label_underweight to 20
            bmi < 25.0 -> R.string.progress_bmi_label_normal to 50
            bmi < 30.0 -> R.string.progress_bmi_label_overweight to 75
            else -> R.string.progress_bmi_label_obese to 95
        }
        _bmiStatus.postValue(BmiStatus(bmi, labelResId, progress))
    }
}


// --- Factory para el ViewModel ---

class ProgressViewModelFactory(
    private val sessionManager: SessionManager
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(ProgressViewModel::class.java)) {
            return ProgressViewModel(sessionManager) as T
        }
        // Este texto está bien en inglés, es una excepción para desarrolladores,
        // no para usuarios.
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}