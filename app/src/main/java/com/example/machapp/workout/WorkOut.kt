package com.example.machapp.workout

import android.os.Parcelable
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import kotlinx.parcelize.Parcelize
import com.example.machapp.auth.User

@Parcelize
@Entity(
    tableName = "workOuts",
    foreignKeys = [
        ForeignKey(
            entity = User::class,
            parentColumns = ["id"],
            childColumns = ["userId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("userId")]
)
data class WorkOut(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val workOutName: String,               // NO normalizado (queda tal cual)
    val timeInMinutes: Double,
    val hardnessLevelCode: String,         // p.ej. "BEGINNER","INTERMEDIATE","ADVANCED"
    val workoutTypeCode: String,           // p.ej. "LOSE_WEIGHT","GAIN_MUSCLE", etc.
    val imagenUrl: String,
    val userId: Long = 1L
) : Parcelable
