package com.example.machapp.calendar

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(
    name = "notification_prefs"
)

class NotificationPreferences(context: Context) {

    private val dataStore = context.dataStore

    companion object {
        val MORNING_HOUR = intPreferencesKey("morning_hour")
        val MORNING_MINUTE = intPreferencesKey("morning_minute")
        val EVENING_HOUR = intPreferencesKey("evening_hour")
        val EVENING_MINUTE = intPreferencesKey("evening_minute")
    }

    val morningTime: Flow<Pair<Int, Int>> =
        dataStore.data.map { prefs ->
            Pair(
                prefs[MORNING_HOUR] ?: 8,
                prefs[MORNING_MINUTE] ?: 0
            )
        }

    val eveningTime: Flow<Pair<Int, Int>> =
        dataStore.data.map { prefs ->
            Pair(
                prefs[EVENING_HOUR] ?: 20,
                prefs[EVENING_MINUTE] ?: 0
            )
        }

    suspend fun setMorningTime(hour: Int, minute: Int) {
        dataStore.edit { prefs ->
            prefs[MORNING_HOUR] = hour
            prefs[MORNING_MINUTE] = minute
        }
    }

    suspend fun setEveningTime(hour: Int, minute: Int) {
        dataStore.edit { prefs ->
            prefs[EVENING_HOUR] = hour
            prefs[EVENING_MINUTE] = minute
        }
    }
}
