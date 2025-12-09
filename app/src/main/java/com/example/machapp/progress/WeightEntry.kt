package com.example.machapp.progress


data class WeightEntry(
    val id: String = "",
    val userId: String = "",
    val weightKg: Double = 0.0,
    val timestamp: Long = 0L // System.currentTimeMillis()
)