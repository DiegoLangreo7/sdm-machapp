package com.example.machapp

import androidx.room.Database
import androidx.room.RoomDatabase
import com.example.machapp.workout.WorkOut
import com.example.machapp.workout.WorkOutDao

@Database(
    // Anadir aqui las clases de la bbdd
    entities = [WorkOut::class],
    version = 1,
    exportSchema = false
)
abstract class MachappDatabase : RoomDatabase() {
    abstract fun workOutDao(): WorkOutDao
}