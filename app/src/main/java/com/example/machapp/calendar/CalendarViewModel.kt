package com.example.machapp.calendar

import androidx.lifecycle.*
import com.example.machapp.auth.User
import com.example.machapp.workout.Exercise
import com.example.machapp.workout.WorkOut
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

class CalendarViewModel : ViewModel() {

    private val db = FirebaseFirestore.getInstance()

    private val _exercises = MutableLiveData<List<Exercise>>(emptyList())
    val exercises: LiveData<List<Exercise>> = _exercises

    private val _activeRoutine = MutableLiveData<WorkOut?>()
    val activeRoutine: LiveData<WorkOut?> = _activeRoutine

    private val _errorMessage = MutableLiveData<String?>()
    val errorMessage: LiveData<String?> = _errorMessage

    fun loadForUser(userId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                // 1. Obtener usuario para ver qué rutina tiene activa
                val userDoc = db.collection("users").document(userId).get().await()
                val user = userDoc.toObject(User::class.java)

                if (user == null) {
                    postError("Usuario no encontrado.")
                    return@launch
                }

                val activeId = user.activeWorkOutId
                if (activeId.isNullOrEmpty()) {
                    // No hay rutina activa
                    _activeRoutine.postValue(null)
                    _exercises.postValue(emptyList())
                    return@launch
                }

                // 2. Cargar la rutina activa
                val workOutDoc = db.collection("workOuts").document(activeId).get().await()
                val workout = workOutDoc.toObject(WorkOut::class.java)

                if (workout == null) {
                    postError("La rutina seleccionada ya no existe.")
                    // Podríamos limpiar el campo activeWorkOutId aquí si quisiéramos ser proactivos
                    return@launch
                }
                // Asignar ID
                workout.id = workOutDoc.id

                // 3. Cargar ejercicios de esa rutina
                val exSnapshot = db.collection("exercises")
                    .whereEqualTo("workoutId", activeId)
                    .get()
                    .await()

                val exs = exSnapshot.documents.mapNotNull { doc ->
                    val e = doc.toObject(Exercise::class.java)
                    e?.id = doc.id
                    e
                }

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

class CalendarViewModelFactory : ViewModelProvider.Factory {

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(CalendarViewModel::class.java)) {
            return CalendarViewModel() as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
