package com.example.machapp

import android.app.Application
import androidx.room.Room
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
            // Eliminamos createFromAsset porque el asset puede no coincidir con el nuevo esquema.
            //.createFromAsset("machapp.db")
            .fallbackToDestructiveMigration() // Recrea la BBDD si la versión cambia sin migración
            .build()
    }

}