package com.example.machapp.workout

import com.example.machapp.MachApp

// Utilidad adaptada al nuevo esquema (opcional)
suspend fun insertWorkout(
    app: MachApp,
    userId: Long,
    tempExercises: List<TempExerciseItem>,
    name: String,
    minutes: Double,
    hardnessLabel: String,
    typeLabel: String,
    imageUrl: String
) {
    val hardnessCode = com.example.machapp.i18n.I18nMaps.hardnessCodeFromLabel(app, hardnessLabel)
    val typeCode = com.example.machapp.i18n.I18nMaps.typeCodeFromLabel(app, typeLabel)
    val wId = app.database.workOutDao().insert(
        WorkOut(
            workOutName = name.trim(),
            timeInMinutes = minutes,
            hardnessLevelCode = hardnessCode,
            workoutTypeCode = typeCode,
            imagenUrl = imageUrl.trim(),
            userId = userId
        )
    )
    val exDao = app.database.exerciseDao()
    tempExercises.forEach { tmp ->
        exDao.insert(
            Exercise(
                title = tmp.name,
                sets = tmp.sets,
                repsPerSet = tmp.repsPerSet,
                restSeconds = tmp.restSeconds,
                imagenUrl = tmp.photoUri.orEmpty(),
                workoutId = wId,
                dayCode = tmp.dayCode
            )
        )
    }
}
