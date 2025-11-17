package com.example.machapp.calendar

import androidx.lifecycle.*
import com.example.machapp.MachappDatabase
import com.example.machapp.workout.Exercise
import com.example.machapp.workout.WorkOut
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class CalendarViewModel(
    private val db: MachappDatabase
) : ViewModel() {

    private val _exercises = MutableLiveData<List<Exercise>>(emptyList())
    val exercises: LiveData<List<Exercise>> = _exercises

    private val _activeRoutine = MutableLiveData<WorkOut?>()
    val activeRoutine: LiveData<WorkOut?> = _activeRoutine

    private val _errorMessage = MutableLiveData<String?>()
    val errorMessage: LiveData<String?> = _errorMessage

    fun loadForUser(userId: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val userDao = db.userDao()
                val workOutDao = db.workOutDao()
                val exerciseDao = db.exerciseDao()

                val user = userDao.findById(userId)
                if (user == null) {
                    postError("Usuario no encontrado.")
                    return@launch
                }

                val activeId = user.activeWorkOutId
                if (activeId == null) {
                    postError("No tienes ninguna rutina seleccionada.")
                    return@launch
                }

                val workout = workOutDao.findById(activeId)
                if (workout == null) {
                    postError("La rutina seleccionada ya no existe.")
                    return@launch
                }

                val exs = exerciseDao.findExercisesByWorkOutId(activeId)

                _exercises.postValue(exs)
                _activeRoutine.postValue(workout)
                _errorMessage.postValue(null)
            } catch (e: Exception) {
                e.printStackTrace()
                postError("Error cargando la rutina.")
            }
        }
    }

    private fun postError(msg: String) {
        _exercises.postValue(emptyList())
        _activeRoutine.postValue(null)
        _errorMessage.postValue(msg)
    }
}

class CalendarViewModelFactory(
    private val db: MachappDatabase
) : ViewModelProvider.Factory {

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(CalendarViewModel::class.java)) {
            return CalendarViewModel(db) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
