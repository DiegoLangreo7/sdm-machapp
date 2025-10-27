package com.example.machapp

import android.app.Application
import com.example.machapp.data.MachappDatabase
import com.example.machapp.data.SessionManager

class MachApp : Application() {

    val sessionManager: SessionManager by lazy {
        SessionManager(this)
    }

    val database: MachappDatabase by lazy {
        MachappDatabase.getInstance(this)
    }
}
