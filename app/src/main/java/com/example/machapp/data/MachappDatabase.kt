package com.example.machapp.data

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration // Importa esto
import androidx.sqlite.db.SupportSQLiteDatabase // Importa esto
import com.example.machapp.auth.User
import com.example.machapp.auth.UserDao
import com.example.machapp.workout.WorkOut
import com.example.machapp.workout.WorkOutDao

@Database(
    entities = [WorkOut::class, User::class],
    version = 2,
    exportSchema = false
)
abstract class MachappDatabase : RoomDatabase() {
    abstract fun workOutDao(): WorkOutDao
    abstract fun userDao(): UserDao

    companion object {
        /**
         * Migración de la Versión 1 (solo WorkOuts) a la Versión 2 (añade Users).
         */
        val MIGRATION_1_2: Migration = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // 1. Crear la nueva tabla de Usuarios
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `users` (" +
                            "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                            "`fullName` TEXT NOT NULL, " +
                            "`username` TEXT NOT NULL, " +
                            "`email` TEXT NOT NULL, " +
                            "`password` TEXT NOT NULL)"
                )

                // 2. Crear el índice único para el email
                db.execSQL(
                    "CREATE UNIQUE INDEX IF NOT EXISTS `index_users_email` ON `users` (`email`)"
                )
            }
        }
    }
}