package com.example.machapp.progress

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
// ¡IMPORTANTE! Importar R para acceder a los IDs
import com.example.machapp.R
import com.example.machapp.auth.UserDao
import com.example.machapp.data.SessionManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.TimeUnit
import kotlin.math.pow
import kotlin.math.round

// --- CLASE CORREGIDA ---
// Ahora pasamos un ID de recurso de String, no un String fijo
data class BmiStatus(
    val bmi: Double?,
    val labelResId: Int, // <-- CAMBIADO DE 'label: String'
    val progress: Int // 0-100
)

class ProgressViewModel(
    private val userDao: UserDao,
    private val weightEntryDao: WeightEntryDao,
    private val sessionManager: SessionManager
) : ViewModel() {

    private val currentUserId: Long = sessionManager.getUserId()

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
        if (currentUserId == 0L) return // No hay usuario logueado
        viewModelScope.launch {
            loadUserData()
            loadWeightData()
        }
    }

    private suspend fun loadUserData() {
        val user = withContext(Dispatchers.IO) { userDao.findById(currentUserId) }
        _userHeightCm.postValue(user?.heightCm)
        calculateBmi(user?.heightCm, _latestWeight.value?.weightKg)
    }

    private suspend fun loadWeightData() {
        val thirtyDaysAgo = System.currentTimeMillis() - TimeUnit.DAYS.toMillis(30)
        val history = withContext(Dispatchers.IO) {
            weightEntryDao.getWeightEntriesSince(currentUserId, thirtyDaysAgo)
        }
        val latest = history.lastOrNull() ?: withContext(Dispatchers.IO) {
            // Si no hay en 30 días, busca el último que haya
            weightEntryDao.getLatestWeightEntry(currentUserId)
        }

        _weightHistory.postValue(history)
        _latestWeight.postValue(latest)

        // Calcular cambio
        if (history.size > 1) {
            val first = history.first().weightKg
            val last = history.last().weightKg
            val change = ((last - first) / first) * 100
            _weightChangePercent.postValue(change)
        } else {
            _weightChangePercent.postValue(0.0)
        }

        // Recalcular IMC con el peso más reciente
        calculateBmi(_userHeightCm.value, latest?.weightKg)
    }


    fun saveHeight(heightStr: String) {
        val height = heightStr.toDoubleOrNull()
        if (height == null || height <= 0 || currentUserId == 0L) return

        viewModelScope.launch(Dispatchers.IO) {
            val user = userDao.findById(currentUserId) ?: return@launch
            val updatedUser = user.copy(heightCm = height)
            userDao.update(updatedUser)
            // Refrescar datos
            withContext(Dispatchers.Main) {
                _userHeightCm.value = height
                calculateBmi(height, _latestWeight.value?.weightKg)
            }
        }
    }

    fun saveNewWeight(weightStr: String) {
        val weight = weightStr.toDoubleOrNull()
        if (weight == null || weight <= 0 || currentUserId == 0L) return

        val newEntry = WeightEntry(
            userId = currentUserId,
            weightKg = weight,
            timestamp = System.currentTimeMillis()
        )
        viewModelScope.launch(Dispatchers.IO) {
            weightEntryDao.insert(newEntry)
            // Recargar todos los datos de peso
            loadWeightData()
        }
    }

    private fun calculateBmi(heightCm: Double?, weightKg: Double?) {
        if (heightCm == null || weightKg == null || heightCm <= 0 || weightKg <= 0) {
            // Ahora pasamos el R.string ID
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
    private val userDao: UserDao,
    private val weightEntryDao: WeightEntryDao,
    private val sessionManager: SessionManager
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(ProgressViewModel::class.java)) {
            return ProgressViewModel(userDao, weightEntryDao, sessionManager) as T
        }
        // Este texto está bien en inglés, es una excepción para desarrolladores,
        // no para usuarios.
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}