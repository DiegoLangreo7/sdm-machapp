package com.example.machapp

import android.app.Application
import android.util.Log
import androidx.room.Room
import com.example.machapp.data.SessionManager

class MachApp : Application(){

    val sessionManager: SessionManager by lazy {
        SessionManager(this)
    }

    val database: MachappDatabase by lazy {
        //Log.d("MachApp", "Iniciando inicialización de BBDD...")
        /*val db = */Room.databaseBuilder(
            this,
            MachappDatabase::class.java,
            "machapp.db"
        )
            .createFromAsset("machapp.db")
            //.fallbackToDestructiveMigration(true)
            .build()
        //Log.d("MachApp", "BBDD inicializada correctamente.")
        //db
    }

    /*override fun onCreate() {
        super.onCreate()
        Log.d("MachApp", "onCreate de Application")
        // Forzamos que la BBDD se inicialice al arrancar para ver los logs
        try {
            database.openHelper.readableDatabase
        } catch (e: Exception) {
            Log.e("MachApp", "FALLO AL INICIALIZAR LA BBDD", e)
        }
    }*/

}