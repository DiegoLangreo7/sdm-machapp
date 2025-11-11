package com.example.machapp.workout

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query

@Dao
interface ExerciseDao {
    @Query("SELECT * FROM exercises")
    suspend fun findAll(): List<Exercise>

    @Query("SELECT * FROM exercises WHERE workoutId = :workoutId")
    suspend fun findExercisesByWorkOutId(workoutId: Long): List<Exercise>

    @Insert
    suspend fun insert(exercise: Exercise): Long

    @Query("DELETE FROM exercises WHERE workoutId = :workoutId")
    suspend fun deleteByWorkoutId(workoutId: Long): Int
}
