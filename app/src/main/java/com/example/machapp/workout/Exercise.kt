package com.example.machapp.workout

import android.os.Parcelable
import kotlinx.parcelize.Parcelize

enum class ExerciseType {
    REPS,  // Basado en repeticiones (actual)
    TIME   // Basado en tiempo (cardio/clases)
}

@Parcelize
data class Exercise(
    var id: String = "",
    val title: String = "",            // NO normalizado (nombre libre)
    val exerciseType: String = "REPS", // "REPS" o "TIME"
    val sets: Int = 0,
    val repsPerSet: Int = 0,
    val restSeconds: Int = 0,
    val durationMinutes: Int = 0,      // Solo para tipo TIME
    val imagenUrl: String = "",
    val workoutId: String = "",
    val dayCode: String = ""           // p.ej. "MON","TUE","WED","THU","FRI","SAT","SUN"
) : Parcelable
