package com.example.machapp.calendar

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import com.example.machapp.workout.Exercise
import com.example.machapp.workout.WorkOut
import com.google.firebase.firestore.FirebaseFirestore

class CalendarViewModel : ViewModel() {

    private val firestore = FirebaseFirestore.getInstance()

    private val _exercises = MutableLiveData<List<Exercise>>(emptyList())
    val exercises: LiveData<List<Exercise>> = _exercises

    private val _activeWorkout = MutableLiveData<WorkOut?>()
    val activeWorkout: LiveData<WorkOut?> = _activeWorkout

    private val _doneMap = MutableLiveData<Map<String, Boolean>>(emptyMap())
    val doneMap: LiveData<Map<String, Boolean>> = _doneMap

    private val _progressData = MutableLiveData<ProgressData>()
    val progressData: LiveData<ProgressData> = _progressData

    private var currentDayCode: String = ""
    private var currentDateKey: String = ""

    fun loadForUser(userId: String) {
        firestore.collection("users")
            .document(userId)
            .get()
            .addOnSuccessListener { userDoc ->
                val workoutId = userDoc.getString("activeWorkOutId")
                if (workoutId.isNullOrEmpty()) {
                    _activeWorkout.value = null
                    _exercises.value = emptyList()
                    return@addOnSuccessListener
                }

                firestore.collection("workOuts")
                    .document(workoutId)
                    .get()
                    .addOnSuccessListener {
                        _activeWorkout.value =
                            it.toObject(WorkOut::class.java)
                    }

                firestore.collection("exercises")
                    .whereEqualTo("workoutId", workoutId)
                    .get()
                    .addOnSuccessListener { query ->
                        val list = query.documents.mapNotNull { doc ->
                            doc.toObject(Exercise::class.java)?.apply {
                                id = doc.id
                            }
                        }
                        _exercises.value = list
                    }
            }
    }

    fun loadDoneStatus(userId: String, dateKey: String) {
        currentDateKey = dateKey
        firestore.collection("users")
            .document(userId)
            .collection("exerciseStatus")
            .whereEqualTo("date", dateKey)
            .get()
            .addOnSuccessListener { query ->
                val map = query.documents.associate {
                    it.id to (it.getBoolean("done") == true)
                }
                _doneMap.value = map
                calculateProgress()
            }
    }

    fun saveDoneStatus(
        userId: String,
        dateKey: String,
        exerciseId: String,
        done: Boolean
    ) {
        val docId = "${dateKey}_${exerciseId}"

        firestore.collection("users")
            .document(userId)
            .collection("exerciseStatus")
            .document(docId)
            .set(
                mapOf(
                    "exerciseId" to exerciseId,
                    "date" to dateKey,
                    "done" to done
                )
            )

        val current = _doneMap.value?.toMutableMap() ?: mutableMapOf()
        current[docId] = done
        _doneMap.value = current
        calculateProgress()
    }

    fun setCurrentDayCode(dayCode: String) {
        currentDayCode = dayCode
        calculateProgress()
    }

    private fun calculateProgress() {
        val allExercises = _exercises.value ?: emptyList()
        val doneMap = _doneMap.value ?: emptyMap()

        // Filtrar solo los ejercicios del día actual
        val todayExercises = allExercises.filter {
            it.dayCode.equals(currentDayCode, ignoreCase = true)
        }

        val totalExercises = todayExercises.size
        if (totalExercises == 0) {
            _progressData.value = ProgressData(0, 0, 0, false)
            return
        }

        val completedExercises = todayExercises.count { exercise ->
            val key = "${currentDateKey}_${exercise.id}"
            doneMap[key] == true
        }

        val progressPercentage = ((completedExercises.toFloat() / totalExercises) * 100).toInt()
        val isCompleted = completedExercises == totalExercises

        _progressData.value = ProgressData(
            completedExercises = completedExercises,
            totalExercises = totalExercises,
            progressPercentage = progressPercentage,
            isCompleted = isCompleted
        )
    }
}
