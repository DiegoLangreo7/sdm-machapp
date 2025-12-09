package com.example.machapp.workout

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

class WorkOutDetailsViewModel : ViewModel() {

    private val db = FirebaseFirestore.getInstance()

    private val _grouped = MutableLiveData<List<DayExerciseItem>>(emptyList())
    val grouped: LiveData<List<DayExerciseItem>> = _grouped

    fun loadForWorkout(workoutId: String, orderedDayCodes: Array<String>) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                // Consulta a Firestore: Ejercicios donde workoutId coincide
                val snapshot = db.collection("exercises")
                    .whereEqualTo("workoutId", workoutId)
                    .get()
                    .await()

                val list = snapshot.documents.mapNotNull { doc ->
                    val ex = doc.toObject(Exercise::class.java)
                    ex?.id = doc.id
                    ex
                }

                val result = mutableListOf<DayExerciseItem>()
                for (code in orderedDayCodes) {
                    val dayItems = list.filter { it.dayCode.equals(code, ignoreCase = true) }
                    if (dayItems.isNotEmpty()) {
                        result += DayExerciseItem.Header(code)
                        dayItems.forEach { result += DayExerciseItem.ExerciseRow(it) }
                    }
                }
                _grouped.postValue(result)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }
}
