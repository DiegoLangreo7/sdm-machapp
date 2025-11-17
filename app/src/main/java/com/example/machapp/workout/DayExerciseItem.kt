package com.example.machapp.workout

sealed class DayExerciseItem {
    data class Header(val day: String) : DayExerciseItem()
    data class ExerciseRow(val exercise: Exercise) : DayExerciseItem()
}
