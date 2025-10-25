package com.example.machapp.workout

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider

class WorkOutModelFactory(private val workOutDao: WorkOutDao) : ViewModelProvider.Factory {

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        //Fíjate que aquí que indicamos la clase del ViewModel y le pasamos los parámetros
        if (modelClass.isAssignableFrom(WorkOutViewModel::class.java)) {
            return WorkOutViewModel(workOutDao) as T
        }
        throw IllegalArgumentException("Clase desconocida")
    }
}