package com.example.machapp

import android.os.Parcelable
import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.parcelize.Parcelize

@Entity(tableName = "work_out_sections")
@Parcelize
data class WorkOutSection(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val title: String
) : Parcelable