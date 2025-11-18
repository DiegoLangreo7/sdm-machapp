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

    // Ahora recibimos los días como parámetro para soportar idiomas
    fun loadForWorkout(workoutId: Long, daysOfWeek: Array<String>) {
        viewModelScope.launch(Dispatchers.IO) {
            val list = exerciseDao.findExercisesByWorkOutId(workoutId)
            _exercises.postValue(list)

            // Normalizamos usando la lista de días proporcionada si es posible,
            // o el valor crudo si no coincide.
            val byDay = list.groupBy { it.day.trim() } // Simplificamos la agrupación

            val result = mutableListOf<DayExerciseItem>()

            // Iteramos sobre el orden de días del idioma actual
            for (day in daysOfWeek) {
                // Buscamos coincidencias ignorando mayúsculas/tildes si es necesario
                // Para simplificar, buscamos coincidencia directa o normalizada
                val dayList = list.filter { normalizeDay(it.day, daysOfWeek) == day }

                if (dayList.isNotEmpty()) {
                    result += DayExerciseItem.Header(day)
                    dayList.forEach { result += DayExerciseItem.ExerciseRow(it) }
                }
            }

            // Opcional: Añadir ejercicios que no coincidan con ningún día al final (Otros)
            val assignedExercises = result.filterIsInstance<DayExerciseItem.ExerciseRow>().map { it.exercise }
            val unassigned = list - assignedExercises.toSet()
            if (unassigned.isNotEmpty()) {
                result += DayExerciseItem.Header("Other") // O un string resource pasado
                unassigned.forEach { result += DayExerciseItem.ExerciseRow(it) }
            }

            _grouped.postValue(result)
        }
    }

    // Intenta mapear lo que hay en la DB (ej: "lun") al nombre completo del idioma actual
    private fun normalizeDay(raw: String, daysOfWeek: Array<String>): String {
        val r = raw.trim().lowercase()
        // Asumimos que daysOfWeek tiene 7 elementos en orden: Lun, Mar, Mie...
        if (daysOfWeek.size < 7) return raw.trim()

        return when {
            r.startsWith("lun") || r.startsWith("mon") -> daysOfWeek[0]
            r.startsWith("mar") || r.startsWith("tue") -> daysOfWeek[1]
            r.startsWith("mié") || r.startsWith("mie") || r.startsWith("wed") -> daysOfWeek[2]
            r.startsWith("jue") || r.startsWith("thu") -> daysOfWeek[3]
            r.startsWith("vie") || r.startsWith("fri") -> daysOfWeek[4]
            r.startsWith("sáb") || r.startsWith("sab") || r.startsWith("sat") -> daysOfWeek[5]
            r.startsWith("dom") || r.startsWith("sun") -> daysOfWeek[6]
            else -> raw.trim()
        }
    }
}