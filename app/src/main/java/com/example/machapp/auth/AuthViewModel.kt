package com.example.machapp.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.machapp.data.SessionManager
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow

// Enum para comunicar resultados
enum class AuthResult {
    SUCCESS,
    FAIL_EMAIL_EXISTS,
    FAIL_INVALID_CREDENTIALS,
    FAIL_UNKNOWN,
    SUCCESS_VERIFICATION_SENT,
    FAIL_EMAIL_NOT_VERIFIED,
    SUCCESS_PASSWORD_RESET_SENT,
    FAIL_USER_NOT_FOUND
}

class AuthViewModel(
    private val sessionManager: SessionManager
) : ViewModel() {

    private val auth: FirebaseAuth = FirebaseAuth.getInstance()
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance()

    private val _authResult = MutableSharedFlow<AuthResult>()
    val authResult: SharedFlow<AuthResult> = _authResult.asSharedFlow()

    fun login(email: String, pass: String) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                // Iniciar sesión en Firebase Auth
                val authResultTask = auth.signInWithEmailAndPassword(email, pass).await()
                val firebaseUser = authResultTask.user

                if (firebaseUser != null) {
                    // Verificar si el email está confirmado
                    if (!firebaseUser.isEmailVerified) {
                        auth.signOut()  // Cerrar sesión si no está verificado
                        _authResult.emit(AuthResult.FAIL_EMAIL_NOT_VERIFIED)
                        return@launch
                    }

                    // Guardar el UID en el SessionManager
                    sessionManager.saveUserId(firebaseUser.uid)
                    _authResult.emit(AuthResult.SUCCESS)
                } else {
                    _authResult.emit(AuthResult.FAIL_UNKNOWN)
                }
            } catch (e: FirebaseAuthInvalidCredentialsException){
                _authResult.emit(AuthResult.FAIL_INVALID_CREDENTIALS)
            } catch (e: Exception) {
                e.printStackTrace()
                _authResult.emit(AuthResult.FAIL_UNKNOWN)
            }
        }
    }

    fun signup(fullName: String, username: String, email: String, pass: String) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                // 1. Crear usuario en Firebase Auth
                val authResultTask = auth.createUserWithEmailAndPassword(email, pass).await()
                val firebaseUser = authResultTask.user

                if (firebaseUser != null) {
                    val uid = firebaseUser.uid

                    // 2. Enviar email de verificación
                    firebaseUser.sendEmailVerification().await()

                    // 3. Crear objeto User con el mismo ID que Auth
                    val newUser = User(
                        id = uid,
                        fullName = fullName,
                        username = username,
                        email = email,
                        heightCm = null,
                        activeWorkOutId = null
                    )

                    // 4. Guardar datos adicionales en Firestore
                    db.collection("users").document(uid).set(newUser).await()

                    // 5. Cerrar sesión - el usuario debe verificar su email primero
                    auth.signOut()

                    _authResult.emit(AuthResult.SUCCESS_VERIFICATION_SENT)
                } else {
                    _authResult.emit(AuthResult.FAIL_UNKNOWN)
                }
            } catch (e: FirebaseAuthUserCollisionException) {
                _authResult.emit(AuthResult.FAIL_EMAIL_EXISTS)
            } catch (e: Exception) {
                e.printStackTrace()
                _authResult.emit(AuthResult.FAIL_UNKNOWN)
            }
        }
    }

    fun resendVerificationEmail(email: String, pass: String) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val authResultTask = auth.signInWithEmailAndPassword(email, pass).await()
                val firebaseUser = authResultTask.user

                if (firebaseUser != null && !firebaseUser.isEmailVerified) {
                    firebaseUser.sendEmailVerification().await()
                    auth.signOut()
                    _authResult.emit(AuthResult.SUCCESS_VERIFICATION_SENT)
                }
            } catch (e: Exception) {
                e.printStackTrace()
                _authResult.emit(AuthResult.FAIL_UNKNOWN)
            }
        }
    }

    fun sendPasswordResetEmail(email: String) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                auth.sendPasswordResetEmail(email).await()
                _authResult.emit(AuthResult.SUCCESS_PASSWORD_RESET_SENT)
            } catch (e: FirebaseAuthInvalidUserException) {
                _authResult.emit(AuthResult.FAIL_USER_NOT_FOUND)
            } catch (e: Exception) {
                e.printStackTrace()
                _authResult.emit(AuthResult.FAIL_UNKNOWN)
            }
        }
    }
}

// Factory para el AuthViewModel
class AuthViewModelFactory(
    private val sessionManager: SessionManager
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(AuthViewModel::class.java)) {
            return AuthViewModel(sessionManager) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}