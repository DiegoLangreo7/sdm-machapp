package com.example.machapp.workout

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider

class WorkOutDetailsModelFactory : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(WorkOutDetailsViewModel::class.java)) {
            return WorkOutDetailsViewModel() as T
        }
        throw IllegalArgumentException("Clase desconocida")
    }
}
