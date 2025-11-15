package com.example.machapp

import androidx.room.Database
import androidx.room.RoomDatabase
import com.example.machapp.workout.WorkOut
import com.example.machapp.workout.WorkOutDao
import com.example.machapp.progress.WeightEntry
import com.example.machapp.progress.WeightEntryDao

@Database(
    // Anadir aqui las clases de la bbdd
    entities = [WorkOut::class, com.example.machapp.workout.Exercise::class, com.example.machapp.auth.User::class, WeightEntry::class],
    version = 2,
    exportSchema = false
)
abstract class MachappDatabase : RoomDatabase() {
    abstract fun workOutDao(): WorkOutDao
    abstract fun userDao(): com.example.machapp.auth.UserDao
    abstract fun exerciseDao(): com.example.machapp.workout.ExerciseDao
    abstract fun weightEntryDao(): WeightEntryDao
}