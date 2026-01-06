package com.example.machapp.calendar

data class ProgressData(
    val completedExercises: Int,
    val totalExercises: Int,
    val progressPercentage: Int,
    val isCompleted: Boolean
)