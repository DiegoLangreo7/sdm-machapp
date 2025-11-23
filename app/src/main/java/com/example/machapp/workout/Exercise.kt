package com.example.machapp.workout

import android.os.Parcelable
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import kotlinx.parcelize.Parcelize

@Parcelize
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
data class Exercise(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val title: String,            // NO normalizado (nombre libre)
    val sets: Int,
    val repsPerSet: Int,
    val restSeconds: Int,
    val imagenUrl: String,
    val workoutId: Long = 0L,
    val dayCode: String           // p.ej. "MON","TUE","WED","THU","FRI","SAT","SUN"
) : Parcelable
