package com.example.machapp.util

import android.content.Context
import com.example.machapp.R

/**
 * Extension functions para traducir códigos a etiquetas localizadas.
 * Estos códigos se almacenan en la base de datos de forma neutral al idioma.
 */

fun String.toHardnessLabel(context: Context): String {
    val codes = context.resources.getStringArray(R.array.hardness_level_codes)
    val labels = context.resources.getStringArray(R.array.hardness_level_labels)
    val index = codes.indexOf(this)
    return if (index >= 0) labels[index] else this
}

fun String.toTypeLabel(context: Context): String {
    val codes = context.resources.getStringArray(R.array.workout_type_codes)
    val labels = context.resources.getStringArray(R.array.workout_type_labels)
    val index = codes.indexOf(this)
    return if (index >= 0) labels[index] else this
}

fun String.toDayLabel(context: Context): String {
    val codes = context.resources.getStringArray(R.array.day_codes)
    val labels = context.resources.getStringArray(R.array.day_labels)
    val index = codes.indexOf(this)
    return if (index >= 0) labels[index] else this
}

/**
 * Extension functions para convertir etiquetas localizadas de vuelta a códigos.
 * Útil cuando el usuario selecciona una opción en un Spinner.
 */

fun String.toHardnessCode(context: Context): String {
    val codes = context.resources.getStringArray(R.array.hardness_level_codes)
    val labels = context.resources.getStringArray(R.array.hardness_level_labels)
    val index = labels.indexOfFirst { it.equals(this, ignoreCase = true) }
    return if (index >= 0) codes[index] else this.uppercase().replace(" ", "_")
}

fun String.toTypeCode(context: Context): String {
    val codes = context.resources.getStringArray(R.array.workout_type_codes)
    val labels = context.resources.getStringArray(R.array.workout_type_labels)
    val index = labels.indexOfFirst { it.equals(this, ignoreCase = true) }
    return if (index >= 0) codes[index] else this.uppercase().replace(" ", "_")
}

fun String.toDayCode(context: Context): String {
    val codes = context.resources.getStringArray(R.array.day_codes)
    val labels = context.resources.getStringArray(R.array.day_labels)
    val index = labels.indexOfFirst { it.equals(this, ignoreCase = true) }
    return if (index >= 0) codes[index] else this.take(3).uppercase()
}

