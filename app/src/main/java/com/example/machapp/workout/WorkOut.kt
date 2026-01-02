package com.example.machapp.workout

import android.os.Parcelable
import com.google.firebase.firestore.PropertyName
import kotlinx.parcelize.Parcelize

@Parcelize
data class WorkOut(
    var id: String = "",
    val workOutName: String = "",               // NO normalizado (queda tal cual)
    val timeInMinutes: Double = 0.0,
    val hardnessLevelCode: String = "",         // p.ej. "BEGINNER","INTERMEDIATE","ADVANCED"
    val workoutTypeCode: String = "",           // p.ej. "LOSE_WEIGHT","GAIN_MUSCLE", etc.
    val imagenUrl: String = "",
    val userId: String = "",
    @get:PropertyName("isPublic")
    val isPublic: Boolean = false
) : Parcelable
