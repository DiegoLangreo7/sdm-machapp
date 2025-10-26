package com.example.machapp

import android.app.Application
import androidx.room.Room
import com.example.machapp.data.MachappDatabase
import com.example.machapp.data.MachappDatabase.Companion.MIGRATION_1_2 // <-- Importa la migración
import com.example.machapp.data.SessionManager

class MachApp : Application(){

    val sessionManager: SessionManager by lazy {
        SessionManager(this)
    }

    val database: MachappDatabase by lazy {
        Room.databaseBuilder(
            this,
            MachappDatabase::class.java,
            "machapp.db"
        )
            .createFromAsset("machapp.db") // Sigue copiando el .db (que solo tiene WorkOuts)
            .addMigrations(MIGRATION_1_2) // PERO APLICA LA MIGRACIÓN 1_2
            .build()
    }
}