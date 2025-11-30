package com.example.machapp.workout

import android.os.Parcelable
import kotlinx.parcelize.Parcelize

@Parcelize
data class Exercise(
    var id: String = "",
    val title: String = "",            // NO normalizado (nombre libre)
    val sets: Int = 0,
    val repsPerSet: Int = 0,
    val restSeconds: Int = 0,
    val imagenUrl: String = "",
    val workoutId: String = "",
    val dayCode: String = ""           // p.ej. "MON","TUE","WED","THU","FRI","SAT","SUN"
) : Parcelable
