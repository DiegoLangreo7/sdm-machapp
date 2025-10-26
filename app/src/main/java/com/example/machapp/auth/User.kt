package com.example.machapp.auth

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "users",
    indices = [Index(value = ["email"], unique = true)] // El email debe ser único
)
data class User(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val fullName: String,
    val username: String, // El @nickname
    val email: String,
    val password: String // NOTA: En producción, esto debería ser un hash
)