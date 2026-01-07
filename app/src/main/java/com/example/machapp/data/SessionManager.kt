package com.example.machapp.data

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit

class SessionManager(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("machapp_prefs", Context.MODE_PRIVATE)

    companion object {
        private const val KEY_USER_ID = "key_user_id"
    }

    fun saveUserId(id: String) {
        prefs.edit { putString(KEY_USER_ID, id) }
    }

    fun getUserId(): String? = prefs.getString(KEY_USER_ID, "")

    fun clear() {
        prefs.edit {
            remove(KEY_USER_ID)
        }
    }
}
