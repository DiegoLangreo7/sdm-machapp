package com.example.machapp.auth


data class User(
    var id: String = "",
    val fullName: String = "",
    val username: String = "",
    val email: String = "",
    val heightCm: Double? = null,
    val activeWorkOutId : String? = null,
    val stepsToday: Int = 0,
    val lastStepDate: String = ""
)
