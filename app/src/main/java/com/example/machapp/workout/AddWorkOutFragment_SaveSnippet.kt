package com.example.machapp.workout

import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await

/**
 * Función helper para guardar una rutina y sus ejercicios en una transacción batch.
 * Centraliza la lógica para no duplicarla en AddWorkOutFragment.
 */
suspend fun insertWorkoutFirebase(
    db: FirebaseFirestore,
    userId: String,
    tempExercises: List<TempExerciseItem>,
    name: String,
    minutes: Double,
    hardnessCode: String,
    typeCode: String,
    imageUrl: String,
    workoutIdToUpdate: String? = null // Si es null, crea nuevo. Si no, actualiza.
) {
    try {
        val workoutData = WorkOut(
            // Si actualizamos, mantenemos el ID, si no, Firestore generará uno
            id = workoutIdToUpdate ?: "",
            workOutName = name.trim(),
            timeInMinutes = minutes,
            hardnessLevelCode = hardnessCode,
            workoutTypeCode = typeCode,
            imagenUrl = imageUrl.trim(),
            userId = userId
        )

        // Referencia al documento de la rutina
        val workoutRef = if (workoutIdToUpdate != null) {
            db.collection("workOuts").document(workoutIdToUpdate)
        } else {
            db.collection("workOuts").document() // Genera ID nuevo
        }

        // Asignamos el ID generado al objeto (importante para nuevo)
        workoutData.id = workoutRef.id

        val batch = db.batch()

        // 1. Guardar/Actualizar la Rutina
        batch.set(workoutRef, workoutData)

        // 2. Gestionar Ejercicios
        // Estrategia: Si es actualización, primero deberíamos haber borrado los viejos.
        // Como este snippet es "insert", asumimos que la limpieza previa (si era update)
        // se hizo fuera o la incluimos aquí si quisiéramos ser más estrictos.
        // Para simplificar y reutilizar, en caso de update, quien llame a esta función
        // debe encargarse de borrar los ejercicios viejos antes, o podemos hacerlo aquí si es update.

        // NOTA: Para no complicar el batch con lecturas (que no se permiten en batch write puro),
        // simplemente escribimos los nuevos.

        tempExercises.forEach { tmp ->
            val exRef = db.collection("exercises").document()
            val exercise = Exercise(
                title = tmp.name,
                exerciseType = tmp.exerciseType,
                sets = tmp.sets,
                repsPerSet = tmp.repsPerSet,
                restSeconds = tmp.restSeconds,
                durationMinutes = tmp.durationMinutes,
                imagenUrl = tmp.photoUri.orEmpty(),
                workoutId = workoutRef.id, // Usamos el ID de la rutina
                dayCode = tmp.dayCode
            )
            batch.set(exRef, exercise)
        }

        batch.commit().await()

    } catch (e: Exception) {
        throw e // Relanzamos para que la UI sepa si falló
    }
}
