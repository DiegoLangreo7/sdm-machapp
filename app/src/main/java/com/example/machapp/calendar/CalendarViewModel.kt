package com.example.machapp.calendar

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.machapp.workout.WorkOut
import com.example.machapp.workout.Exercise
import com.google.firebase.firestore.FirebaseFirestore
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class CalendarViewModel : ViewModel() {
    //prueba de notificacion
    private var alreadyNotifiedToday = false
    private val _dayCompletedEvent = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val dayCompletedEvent: SharedFlow<Unit> = _dayCompletedEvent.asSharedFlow()

    private var lastNotifiedDateKey: String? = null

    private val firestore = FirebaseFirestore.getInstance()


    private val _exercises = MutableStateFlow<List<Exercise>>(emptyList())
    val exercises: StateFlow<List<Exercise>> = _exercises.asStateFlow()

    private val _activeWorkout = MutableStateFlow<WorkOut?>(null)
    val activeWorkout: StateFlow<WorkOut?> = _activeWorkout.asStateFlow()

    private val _doneMap = MutableStateFlow<Map<String, Boolean>>(emptyMap())
    val doneMap: StateFlow<Map<String, Boolean>> = _doneMap.asStateFlow()

    private val _progressData = MutableStateFlow(ProgressData(0, 0, 0, false))
    val progressData: StateFlow<ProgressData> = _progressData.asStateFlow()

    private var currentDayCode: String = ""
    private var currentDateKey: String = ""


    fun loadForUser(userId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                firestore.collection("users")
                    .document(userId)
                    .get()
                    .addOnSuccessListener { userDoc ->
                        val workoutId = userDoc.getString("activeWorkOutId")
                        if (workoutId.isNullOrEmpty()) {
                            viewModelScope.launch {
                                _activeWorkout.emit(null)
                                _exercises.emit(emptyList())
                            }
                            return@addOnSuccessListener
                        }

                        firestore.collection("workOuts")
                            .document(workoutId)
                            .get()
                            .addOnSuccessListener {
                                viewModelScope.launch {
                                    _activeWorkout.emit(it.toObject(WorkOut::class.java))
                                }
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
                                viewModelScope.launch {
                                    _exercises.emit(list)
                                }
                            }
                    }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }
    fun loadForWorkout(workOut: WorkOut) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                // Emitimos el workout seleccionado
                _activeWorkout.emit(workOut)

                // Cargamos ejercicios por workoutId (sin mirar user)
                firestore.collection("exercises")
                    .whereEqualTo("workoutId", workOut.id)
                    .get()
                    .addOnSuccessListener { query ->
                        val list = query.documents.mapNotNull { doc ->
                            doc.toObject(Exercise::class.java)?.apply {
                                id = doc.id
                            }
                        }
                        viewModelScope.launch {
                            _exercises.emit(list)
                        }
                    }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }


    fun loadDoneStatus(userId: String, dateKey: String) {
        val previousDateKey = currentDateKey
        currentDateKey = dateKey
        if (previousDateKey != dateKey) {
            alreadyNotifiedToday = false
            if (lastNotifiedDateKey != dateKey) {
            }
        }

        viewModelScope.launch(Dispatchers.IO) {
            try {
                firestore.collection("users")
                    .document(userId)
                    .collection("exerciseStatus")
                    .whereEqualTo("date", dateKey)
                    .get()
                    .addOnSuccessListener { query ->
                        val map = query.documents.associate {
                            it.id to (it.getBoolean("done") == true)
                        }
                        viewModelScope.launch {
                            _doneMap.emit(map)
                            calculateProgress()
                        }
                    }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    fun saveDoneStatus(
        userId: String,
        dateKey: String,
        exerciseId: String,
        done: Boolean
    ) {
        val docId = "${dateKey}_${exerciseId}"

        viewModelScope.launch(Dispatchers.IO) {
            try {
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

                val current = _doneMap.value.toMutableMap()
                current[docId] = done
                _doneMap.emit(current)
                calculateProgress()
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    fun setCurrentDayCode(dayCode: String) {
        currentDayCode = dayCode
        viewModelScope.launch {
            calculateProgress()
        }
    }

    private suspend fun calculateProgress() {
        val allExercises = _exercises.value
        val doneMap = _doneMap.value

        val todayExercises = allExercises.filter {
            it.dayCode.equals(currentDayCode, ignoreCase = true)
        }

        val totalExercises = todayExercises.size
        if (totalExercises == 0) {
            _progressData.emit(ProgressData(0, 0, 0, false))
            return
        }

        val completedExercises = todayExercises.count { exercise ->
            val key = "${currentDateKey}_${exercise.id}"
            doneMap[key] == true
        }

        val progressPercentage = ((completedExercises.toFloat() / totalExercises) * 100).toInt()
        val isCompleted = completedExercises == totalExercises

        _progressData.emit(
            ProgressData(
                completedExercises = completedExercises,
                totalExercises = totalExercises,
                progressPercentage = progressPercentage,
                isCompleted = isCompleted
            )
        )

        val todayKey = SimpleDateFormat("yyyyMMdd", Locale.US).format(Date())
        val isCalendarShowingToday = currentDateKey == todayKey

        if (isCalendarShowingToday && isCompleted && totalExercises > 0) {
            if (!alreadyNotifiedToday && lastNotifiedDateKey != currentDateKey) {
                alreadyNotifiedToday = true
                lastNotifiedDateKey = currentDateKey
                _dayCompletedEvent.tryEmit(Unit)
            }
        }
    }
}
