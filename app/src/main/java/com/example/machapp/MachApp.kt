package com.example.machapp

import android.app.Application
import androidx.room.Room

class MachApp : Application(){

    val database: MachappDatabase by lazy {
        Room.databaseBuilder(
            this,
            MachappDatabase::class.java,
            "machapp.db"
        ).createFromAsset("machapp.db").build()
    }
}