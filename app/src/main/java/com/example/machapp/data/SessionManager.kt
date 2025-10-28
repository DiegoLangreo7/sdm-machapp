package com.example.machapp.data

import android.content.Context
import android.content.SharedPreferences

class SessionManager(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("machapp_prefs", Context.MODE_PRIVATE)

    companion object {
        private const val KEY_USER_ID = "key_user_id"
        private const val PREFIX_IMAGE_URI = "image_uri_"
    }

    fun saveUserId(id: Long) {
        prefs.edit().putLong(KEY_USER_ID, id).apply()
    }

    fun getUserId(): Long = prefs.getLong(KEY_USER_ID, 0L)

    fun saveProfileImageUri(uri: String, userId: Long) {
        // Crea una clave única para cada usuario, ej: "key_image_uri_1"
        val key = "$PREFIX_IMAGE_URI$userId"
        prefs.edit().putString(key, uri).apply()
    }

    fun getProfileImageUri(userId: Long): String? {
        // Lee la clave única de ese usuario
        val key = "$PREFIX_IMAGE_URI$userId"
        return prefs.getString(key, null)
    }

    fun clear() {
        prefs.edit()
            .remove(KEY_USER_ID)
            .apply()
    }
}
