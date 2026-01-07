package com.example.machapp.util

import android.util.Patterns

/**
 * Objeto Singleton para centralizar las funciones de validación de la app.
 */
object ValidationUtils {

    /**
     * Valida el formato del email usando el patrón estándar de Android.
     */
    fun isValidEmail(email: String): Boolean {
        return email.isNotEmpty() && Patterns.EMAIL_ADDRESS.matcher(email).matches()
    }

    /**
     * Comprueba la fortaleza de la contraseña y devuelve una lista de errores.
     * Si la lista está vacía, la contraseña es válida.
     */
    fun getPasswordErrors(password: String): List<String> {
        val errors = mutableListOf<String>()

        if (password.length < 8) {
            errors.add("La contraseña debe tener al menos 8 caracteres.")
        }
        if (!password.any { it.isUpperCase() }) {
            errors.add("La contraseña debe contener al menos una mayúscula.")
        }
        if (!password.any { it.isLowerCase() }) {
            errors.add("La contraseña debe contener al menos una minúscula.")
        }
        if (!password.any { it.isDigit() }) {
            errors.add("La contraseña debe contener al menos un número.")
        }
        // Expresión regular simple para buscar caracteres que NO sean letras o números
        val specialCharRegex = Regex("[^a-zA-Z0-9]")
        if (!specialCharRegex.containsMatchIn(password)) {
            errors.add("La contraseña debe contener al menos un carácter especial (ej: @, $, !, %, ?).")
        }

        return errors
    }
}