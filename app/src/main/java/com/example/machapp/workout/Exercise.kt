package com.example.machapp.workout

import android.os.Parcelable
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import kotlinx.parcelize.Parcelize

@Entity(
    tableName = "exercises",
    foreignKeys = [
        ForeignKey(
            entity = WorkOut::class,
            parentColumns = ["id"],
            childColumns = ["workoutId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("workoutId")]
)
@Parcelize
data class Exercise(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val title: String,
    val description: String,
    val imagenUrl: String,
    val workoutId: Long = 0L,
    val day : String
) : Parcelable
