package com.example.machapp.workout

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class WorkOutDetailsViewModel(private val exerciseDao: ExerciseDao) : ViewModel() {

    private val _exercises = MutableLiveData<List<Exercise>>(emptyList())
    val exercises: LiveData<List<Exercise>> = _exercises

    private val _grouped = MutableLiveData<List<DayExerciseItem>>(emptyList())
    val grouped: LiveData<List<DayExerciseItem>> = _grouped

    private val dayOrder = listOf(
        "Lunes", "Martes", "Miércoles", "Jueves", "Viernes", "Sábado", "Domingo"
    )

    fun loadForWorkout(workoutId: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            val list = exerciseDao.findExercisesByWorkOutId(workoutId)
            _exercises.postValue(list)

            val byDay = list.groupBy { normalizeDay(it.day) }
            val result = mutableListOf<DayExerciseItem>()
            for (day in dayOrder) {
                val dayList = byDay[day]
                if (!dayList.isNullOrEmpty()) {
                    result += DayExerciseItem.Header(day)
                    dayList.forEach { result += DayExerciseItem.ExerciseRow(it) }
                }
            }
            _grouped.postValue(result)
        }
    }

    private fun normalizeDay(raw: String): String {
        val r = raw.trim().lowercase()
        return when {
            r.startsWith("lun") -> "Lunes"
            r.startsWith("mar") -> "Martes"
            r.startsWith("mié") || r.startsWith("mie") -> "Miércoles"
            r.startsWith("jue") -> "Jueves"
            r.startsWith("vie") -> "Viernes"
            r.startsWith("sáb") || r.startsWith("sab") -> "Sábado"
            r.startsWith("dom") -> "Domingo"
            else -> raw.trim()
        }
    }
}
