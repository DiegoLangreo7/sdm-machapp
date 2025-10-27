package com.example.machapp.workout

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.machapp.data.SessionManager

class WorkOutModelFactory(
    private val workOutDao: WorkOutDao,
    private val sessionManager: SessionManager
) : ViewModelProvider.Factory {

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(WorkOutViewModel::class.java)) {
            return WorkOutViewModel(workOutDao, sessionManager) as T
        }
        throw IllegalArgumentException("Clase desconocida")
    }
}
