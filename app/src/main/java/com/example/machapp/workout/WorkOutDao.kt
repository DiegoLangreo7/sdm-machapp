package com.example.machapp.workout

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update

@Dao
interface WorkOutDao {
    @Query("SELECT * FROM workOuts")
    suspend fun findAll(): List<WorkOut>

    @Query("SELECT * FROM workOuts WHERE id = :id LIMIT 1")
    suspend fun findById(id: Long): WorkOut?

    @Insert
    suspend fun insert(workOut: WorkOut): Long

    @Update
    suspend fun update(workOut: WorkOut): Int

    @Delete
    suspend fun delete(workOut: WorkOut): Int
}
