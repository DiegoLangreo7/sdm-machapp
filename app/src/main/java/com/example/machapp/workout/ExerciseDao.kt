package com.example.machapp.workout

import androidx.room.Dao
import androidx.room.Query

@Dao
interface ExerciseDao {

    @Query("SELECT * FROM exercises")
    suspend fun findAll(): List<Exercise>

    @Query("SELECT * FROM exercises WHERE workoutId = :workoutId")
    suspend fun findExercisesByWorkOutId(workoutId: Long): List<Exercise>
}