package com.example.machapp.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.machapp.auth.User
import com.example.machapp.auth.UserDao
import com.example.machapp.workout.Exercise
import com.example.machapp.workout.ExerciseDao
import com.example.machapp.workout.WorkOut
import com.example.machapp.workout.WorkOutDao

@Database(
    entities = [WorkOut::class, User::class, Exercise::class],
    version = 1,
    exportSchema = false
)
abstract class MachappDatabase : RoomDatabase() {
    abstract fun workOutDao(): WorkOutDao
    abstract fun userDao(): UserDao
    abstract fun exerciseDao(): ExerciseDao

    companion object {
        @Volatile
        private var INSTANCE: MachappDatabase? = null

        fun getInstance(context: Context): MachappDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    MachappDatabase::class.java,
                    "machapp.db"
                )
                    .fallbackToDestructiveMigration()
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
