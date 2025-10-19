package com.example.machapp

import androidx.room.Database
import androidx.room.RoomDatabase


@Database(
    //Poner separado por comas cada nueva tabla de la base de datos.
    entities = [WorkOut::class],
    version = 1,
    exportSchema = false
)
abstract class MachappDatabase : RoomDatabase() {

}