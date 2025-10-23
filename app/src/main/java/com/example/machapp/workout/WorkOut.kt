package com.example.machapp.workout

import android.os.Parcelable
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import kotlinx.parcelize.Parcelize
 //foreignKeys = [
 //        ForeignKey(
 //            entity = WorkOutSection::class,
 //            parentColumns = ["id"],
 //            childColumns = ["sectionId"],
 //            onDelete = ForeignKey.CASCADE
 //        )
 //    ],
//indices = [Index("sectionId")])
@Entity(tableName = "workOuts")
@Parcelize
data class WorkOut(
    @PrimaryKey(autoGenerate = true)
    val id:Long = 0,
    val workOutName: String,
    val timeInMinutes: Double,
    val hardnessLevel: String,
    val workOutType: String,
    val imagenUrl: String,
    val user : String
    //val section: WorkOutSection? = null
) : Parcelable