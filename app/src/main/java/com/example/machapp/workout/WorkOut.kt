// kotlin
package com.example.machapp.workout

import android.os.Parcelable
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import kotlinx.parcelize.Parcelize
import com.example.machapp.auth.User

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
@Parcelize
data class WorkOut(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val workOutName: String,
    val timeInMinutes: Double,
    val hardnessLevel: String,
    val workOutType: String,
    val imagenUrl: String,
    val userId: Long = 1L
) : Parcelable
