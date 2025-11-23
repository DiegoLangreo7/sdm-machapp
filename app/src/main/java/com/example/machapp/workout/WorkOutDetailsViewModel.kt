package com.example.machapp.workout

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class WorkOutDetailsViewModel(private val exerciseDao: ExerciseDao) : ViewModel() {
    private val _grouped = MutableLiveData<List<DayExerciseItem>>(emptyList())
    val grouped: LiveData<List<DayExerciseItem>> = _grouped

    fun loadForWorkout(workoutId: Long, orderedDayCodes: Array<String>) {
        viewModelScope.launch(Dispatchers.IO) {
            val list = exerciseDao.findExercisesByWorkOutId(workoutId)
            val result = mutableListOf<DayExerciseItem>()
            for (code in orderedDayCodes) {
                val dayItems = list.filter { it.dayCode.equals(code, ignoreCase = true) }
                if (dayItems.isNotEmpty()) {
                    result += DayExerciseItem.Header(code) // Se traduce en el adapter o en la vista si se desea
                    dayItems.forEach { result += DayExerciseItem.ExerciseRow(it) }
                }
            }
            _grouped.postValue(result)
        }
    }
}
