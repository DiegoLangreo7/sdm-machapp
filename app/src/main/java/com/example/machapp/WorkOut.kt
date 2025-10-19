package com.example.machapp

import android.os.Parcelable
import kotlinx.parcelize.Parcelize

@Parcelize
data class WorkOut(
    val id: Int,
    val workOutName: String,
    val timeInMinutes: Double,
    val hardnessLevel: String,
    val workOutType: String,
    val imagenUrl: String
) : Parcelable