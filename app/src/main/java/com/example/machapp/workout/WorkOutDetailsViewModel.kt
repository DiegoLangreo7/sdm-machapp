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

    fun loadForWorkout(workoutId: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            val list = exerciseDao.findExercisesByWorkOutId(workoutId)
            _exercises.postValue(list)
        }
    }
}
