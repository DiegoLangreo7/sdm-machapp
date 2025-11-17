package com.example.machapp.auth

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "users",
    indices = [Index(value = ["email"], unique = true)]
)
data class User(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val fullName: String,
    val username: String,
    val email: String,
    val password: String,
    val heightCm: Double? = null,
    val activeWorkOutId : Long? = null
)
