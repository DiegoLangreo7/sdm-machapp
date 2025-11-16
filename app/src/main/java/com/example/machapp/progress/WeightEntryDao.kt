package com.example.machapp.progress

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

@Dao
interface WeightEntryDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entry: WeightEntry): Long

    /**
     * Obtiene el registro de peso más reciente de un usuario.
     */
    @Query("SELECT * FROM weight_entries WHERE userId = :userId ORDER BY timestamp DESC LIMIT 1")
    suspend fun getLatestWeightEntry(userId: Long): WeightEntry?

    /**
     * Obtiene todos los registros de peso de un usuario desde una fecha (timestamp).
     */
    @Query("SELECT * FROM weight_entries WHERE userId = :userId AND timestamp >= :sinceTimestamp ORDER BY timestamp ASC")
    suspend fun getWeightEntriesSince(userId: Long, sinceTimestamp: Long): List<WeightEntry>

}