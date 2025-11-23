package com.example.machapp.i18n

import android.content.Context
import com.example.machapp.R

object I18nMaps {
    private fun buildMap(codes: Array<String>, labels: Array<String>): Map<String, String> =
        codes.zip(labels).toMap()

    fun hardnessLabel(context: Context, code: String): String {
        val map = buildMap(
            context.resources.getStringArray(R.array.hardness_level_codes),
            context.resources.getStringArray(R.array.hardness_level_labels)
        )
        return map[code] ?: code
    }

    fun typeLabel(context: Context, code: String): String {
        val map = buildMap(
            context.resources.getStringArray(R.array.workout_type_codes),
            context.resources.getStringArray(R.array.workout_type_labels)
        )
        return map[code] ?: code
    }

    fun dayLabel(context: Context, code: String): String {
        val map = buildMap(
            context.resources.getStringArray(R.array.day_codes),
            context.resources.getStringArray(R.array.day_labels)
        )
        return map[code] ?: code
    }

    // ---- Reverse lookups ----
    fun hardnessCodeFromLabel(context: Context, label: String): String {
        val codes = context.resources.getStringArray(R.array.hardness_level_codes)
        val labels = context.resources.getStringArray(R.array.hardness_level_labels)
        val idx = labels.indexOfFirst { it.equals(label, ignoreCase = true) }
        return codes.getOrNull(idx) ?: label.uppercase().replace(" ", "_")
    }

    fun typeCodeFromLabel(context: Context, label: String): String {
        val codes = context.resources.getStringArray(R.array.workout_type_codes)
        val labels = context.resources.getStringArray(R.array.workout_type_labels)
        val idx = labels.indexOfFirst { it.equals(label, ignoreCase = true) }
        return codes.getOrNull(idx) ?: label.uppercase().replace(" ", "_")
    }

    fun dayCodeFromLabel(context: Context, label: String): String {
        val codes = context.resources.getStringArray(R.array.day_codes)
        val labels = context.resources.getStringArray(R.array.day_labels)
        val idx = labels.indexOfFirst { it.equals(label, ignoreCase = true) }
        return codes.getOrNull(idx) ?: label.take(3).uppercase()
    }
}
