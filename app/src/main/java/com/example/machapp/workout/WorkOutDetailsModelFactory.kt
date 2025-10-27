package com.example.machapp.workout

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider

class WorkOutDetailsModelFactory(private val exerciseDao: ExerciseDao) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(WorkOutDetailsViewModel::class.java)) {
            return WorkOutDetailsViewModel(exerciseDao) as T
        }
        throw IllegalArgumentException("Clase desconocida")
    }
}
