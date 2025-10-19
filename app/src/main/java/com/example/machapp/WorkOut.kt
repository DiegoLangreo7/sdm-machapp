package com.example.machapp

import android.os.Parcelable
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import kotlinx.parcelize.Parcelize

@Entity(tableName = "workOuts",
    foreignKeys = [
        ForeignKey(
            entity = WorkOutSection::class,
            parentColumns = ["id"],
            childColumns = ["sectionId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("sectionId")])
@Parcelize
data class WorkOut(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val workOutName: String,
    val timeInMinutes: Double,
    val hardnessLevel: String,
    val workOutType: String,
    val imagenUrl: String,
    val section: WorkOutSection? = null
) : Parcelable