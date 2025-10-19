package com.example.machapp

import androidx.room.Embedded
import androidx.room.Relation

data class WorkOutSectionWithWorkOuts(
    @Embedded val section: WorkOutSection,
    @Relation(
        parentColumn = "id",
        entityColumn = "sectionId"
    )
    val workouts: List<WorkOut>
)