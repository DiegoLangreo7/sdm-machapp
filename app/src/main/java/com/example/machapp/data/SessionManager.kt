package com.example.machapp.data

import android.content.Context
import android.content.SharedPreferences

class SessionManager(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences("MachAppPrefs", Context.MODE_PRIVATE)

    companion object {
        private const val USER_ID_KEY = "user_id"
    }

    fun saveUserId(id: Int) {
        val editor = prefs.edit()
        editor.putInt(USER_ID_KEY, id)
        editor.apply()
    }

    fun getUserId(): Int? {
        val id = prefs.getInt(USER_ID_KEY, -1)
        return if (id == -1) null else id
    }

    fun clearSession() {
        val editor = prefs.edit()
        editor.remove(USER_ID_KEY)
        editor.apply()
    }
}