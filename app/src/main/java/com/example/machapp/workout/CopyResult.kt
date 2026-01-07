package com.example.machapp.workout

/**
 * Sealed class que representa los posibles resultados
 * de intentar copiar una rutina desde un código QR.
 */
sealed class CopyResult {
    /** La rutina se copió exitosamente */
    data object Success : CopyResult()

    /** El usuario intentó copiar su propia rutina */
    data object AlreadyOwned : CopyResult()

    /** No se encontró la rutina en Firestore */
    data object NotFound : CopyResult()

    /** Ocurrió un error durante la copia */
    data class Error(val message: String) : CopyResult()
}