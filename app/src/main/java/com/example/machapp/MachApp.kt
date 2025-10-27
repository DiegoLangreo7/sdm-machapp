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
        ).createFromAsset("machapp.db").build()
    }
}