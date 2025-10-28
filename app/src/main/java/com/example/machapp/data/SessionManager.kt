package com.example.machapp.data

import android.content.Context
import android.content.SharedPreferences

class SessionManager(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("machapp_prefs", Context.MODE_PRIVATE)

    companion object {
        private const val KEY_USER_ID = "key_user_id"
        private const val USER_IMAGE_URI = "user_image_uri"
    }

    fun saveUserId(id: Long) {
        prefs.edit().putLong(KEY_USER_ID, id).apply()
    }

    fun getUserId(): Long = prefs.getLong(KEY_USER_ID, 0L)

    fun saveProfileImageUri(uri: String) {
        prefs.edit().putString(USER_IMAGE_URI, uri).apply()
    }

    fun getProfileImageUri(): String? = prefs.getString(USER_IMAGE_URI, null)

    fun clear() {
        prefs.edit()
            .remove(KEY_USER_ID)
            .remove(USER_IMAGE_URI)
            .apply()
    }
}
