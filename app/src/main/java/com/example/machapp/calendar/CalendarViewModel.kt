package com.example.machapp.calendar

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import com.example.machapp.workout.Exercise
import com.example.machapp.workout.WorkOut
import com.google.firebase.firestore.FirebaseFirestore

class CalendarViewModel : ViewModel() {

    private val firestore = FirebaseFirestore.getInstance()

    // Rutina activa
    private val _activeWorkoutId = MutableLiveData<String?>(null)
    val activeWorkoutId: LiveData<String?> = _activeWorkoutId

    private val _activeWorkoutName = MutableLiveData<String?>(null)
    val activeWorkoutName: LiveData<String?> = _activeWorkoutName

    private val _activeWorkout = MutableLiveData<WorkOut?>()
    val activeWorkout: LiveData<WorkOut?> = _activeWorkout

    // Ejercicios de la rutina activa
    private val _exercises = MutableLiveData<List<Exercise>>(emptyList())
    val exercises: LiveData<List<Exercise>> = _exercises

    // Estado done (fecha + ejercicio)
    private val _doneMap = MutableLiveData<Map<String, Boolean>>(emptyMap())
    val doneMap: LiveData<Map<String, Boolean>> = _doneMap

    private var lastRequestedDoneDateKey: String? = null

    fun loadForUser(userId: String) {
        firestore.collection("users")
            .document(userId)
            .get()
            .addOnSuccessListener { userDoc ->
                val activeId = userDoc.getString("activeWorkOutId")
                _activeWorkoutId.value = activeId

                if (activeId.isNullOrBlank()) {
                    _activeWorkoutName.value = null
                    _activeWorkout.value = null
                    _exercises.value = emptyList()
                    return@addOnSuccessListener
                }

                // 🔹 Cargar WorkOut completo (PARCELABLE)
                firestore.collection("workOuts")
                    .document(activeId)
                    .get()
                    .addOnSuccessListener { woDoc ->
                        val workout = woDoc.toObject(WorkOut::class.java)
                        _activeWorkout.value = workout
                        _activeWorkoutName.value = workout?.workOutName
                    }

                // Ejercicios de la rutina
                firestore.collection("exercises")
                    .whereEqualTo("workoutId", activeId)
                    .get()
                    .addOnSuccessListener { query ->
                        val list = query.documents.mapNotNull { doc ->
                            doc.toObject(Exercise::class.java)?.apply {
                                id = doc.id
                            }
                        }
                        _exercises.value = list
                    }
                    .addOnFailureListener {
                        _exercises.value = emptyList()
                    }
            }
            .addOnFailureListener {
                _activeWorkoutId.value = null
                _activeWorkoutName.value = null
                _activeWorkout.value = null
                _exercises.value = emptyList()
            }
    }

    fun loadDoneStatus(userId: String, dateKey: String, exercises: List<Exercise>) {
        lastRequestedDoneDateKey = dateKey
        val base = (_doneMap.value ?: emptyMap()).toMutableMap()

        exercises.forEach { ex ->
            val docId = "${dateKey}_${ex.id}"
            firestore.collection("users")
                .document(userId)
                .collection("exerciseStatus")
                .document(docId)
                .get()
                .addOnSuccessListener { doc ->
                    if (lastRequestedDoneDateKey != dateKey) return@addOnSuccessListener
                    base[docId] = doc.getBoolean("done") == true
                    _doneMap.value = base
                }
        }
    }

    fun saveDoneStatus(
        userId: String,
        dateKey: String,
        exercise: Exercise,
        done: Boolean
    ) {
        val docId = "${dateKey}_${exercise.id}"
        val data = mapOf(
            "exerciseId" to exercise.id,
            "date" to dateKey,
            "done" to done
        )

        firestore.collection("users")
            .document(userId)
            .collection("exerciseStatus")
            .document(docId)
            .set(data)

        val base = (_doneMap.value ?: emptyMap()).toMutableMap()
        base[docId] = done
        _doneMap.value = base
    }
}
