package com.example.machapp.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.machapp.auth.User
import com.example.machapp.data.SessionManager
import com.google.firebase.auth.EmailAuthProvider
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthRecentLoginRequiredException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import android.content.Context
import android.content.Intent
import android.util.Log
import com.example.machapp.services.StepCounterService
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.asSharedFlow

enum class UpdateResult {
    SUCCESS,
    FAIL_WRONG_PASSWORD,
    FAIL_EMAIL_TAKEN,
    FAIL_PASSWORD_IS_SAME,
    FAIL_UNKNOWN,
    FAIL_RECENT_LOGIN_REQUIRED,
    SUCCESS_EMAIL_VERIFICATION_SENT
}

class ProfileViewModel(
    private val sessionManager: SessionManager,
    private val appContext: Context
) : ViewModel() {

    private val auth: FirebaseAuth = FirebaseAuth.getInstance()
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance()

    private val _currentUser = MutableStateFlow<User?>(null)
    val currentUser: StateFlow<User?> = _currentUser.asStateFlow()

    private val _updateResult = MutableSharedFlow<UpdateResult>()
    val updateResult: SharedFlow<UpdateResult> = _updateResult.asSharedFlow()

    private var userCache: User? = null

    // Variable para controlar el estado de carga (útil para bloquear botones)
    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    fun loadCurrentUser() {
        val userId = sessionManager.getUserId()
        if (userId.isNullOrEmpty()) {
            viewModelScope.launch {
                _currentUser.emit(null)
            }
            userCache = null
            return
        }

        viewModelScope.launch(Dispatchers.IO) {
            try {
                val document = db.collection("users").document(userId).get().await()
                val user = document.toObject(User::class.java)
                user?.id = document.id

                userCache = user
                _currentUser.emit(user)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    fun logout() {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                Log.d("ProfileViewModel", "═══════════════════════════════════")
                Log.d("ProfileViewModel", "Iniciando logout...")

                // PASO 1: Detener el servicio de pasos
                Log.d("ProfileViewModel", "Paso 1: Deteniendo servicio de pasos")
                stopStepCounterService()

                // PASO 2: Esperar un poco para que el servicio se detenga
                delay(500)

                // PASO 3: Limpiar sesión (esto hará que validateSession detecte null)
                Log.d("ProfileViewModel", "Paso 2: Limpiando sesión")
                sessionManager.clear()

                // PASO 4: Cerrar sesión de Firebase Auth
                Log.d("ProfileViewModel", "Paso 3: Cerrando sesión de Firebase")
                auth.signOut()

                // PASO 5: Limpiar datos locales
                userCache = null
                _currentUser.emit(null)

                Log.d("ProfileViewModel", "Logout completado")
                Log.d("ProfileViewModel", "═══════════════════════════════════")
            } catch (e: Exception) {
                Log.e("ProfileViewModel", "Error durante logout", e)
            }
        }
    }

    private fun stopStepCounterService() {
        try {
            val intent = Intent(appContext, StepCounterService::class.java)
            intent.action = StepCounterService.ACTION_STOP
            appContext.stopService(intent)
            Log.d("ProfileViewModel", "Servicio de pasos detenido")
        } catch (e: Exception) {
            Log.e("ProfileViewModel", "Error al detener servicio de pasos", e)
        }
    }


    fun updateUserProfile(fullName: String, username: String) {
        val userId = sessionManager.getUserId() ?: return

        viewModelScope.launch(Dispatchers.IO) {
            _isLoading.emit(true)
            try {
                val updates = mapOf(
                    "fullName" to fullName,
                    "username" to username
                )
                db.collection("users").document(userId).update(updates).await()

                val updatedUser = userCache?.copy(fullName = fullName, username = username)
                userCache = updatedUser
                _currentUser.emit(updatedUser)
                _updateResult.emit(UpdateResult.SUCCESS)
            } catch (e: Exception) {
                e.printStackTrace()
                _updateResult.emit(UpdateResult.FAIL_UNKNOWN)
            } finally {
                _isLoading.emit(false)
            }
        }
    }

    fun updateEmail(newEmail: String, password: String) {
        val firebaseUser = auth.currentUser
        val userId = sessionManager.getUserId()

        if (firebaseUser == null || userId == null) return

        viewModelScope.launch(Dispatchers.IO) {
            _isLoading.emit(true)
            try {
                // 1. Re-autenticar al usuario
                val credential = EmailAuthProvider.getCredential(firebaseUser.email!!, password)
                firebaseUser.reauthenticate(credential).await()

                // 2. Enviar verificación al nuevo correo
                firebaseUser.verifyBeforeUpdateEmail(newEmail).await()

                // 3. Actualizar Firestore inmediatamente
                db.collection("users").document(userId).update("email", newEmail).await()

                val updatedUser = userCache?.copy(email = newEmail)
                userCache = updatedUser
                _currentUser.emit(updatedUser)

                _updateResult.emit(UpdateResult.SUCCESS_EMAIL_VERIFICATION_SENT)

            } catch (e: FirebaseAuthInvalidCredentialsException) {
                _updateResult.emit(UpdateResult.FAIL_WRONG_PASSWORD)
            } catch (e: FirebaseAuthUserCollisionException) {
                _updateResult.emit(UpdateResult.FAIL_EMAIL_TAKEN)
            } catch (e: FirebaseAuthRecentLoginRequiredException) {
                _updateResult.emit(UpdateResult.FAIL_RECENT_LOGIN_REQUIRED)
            } catch (e: Exception) {
                e.printStackTrace()
                _updateResult.emit(UpdateResult.FAIL_UNKNOWN)
            } finally {
                _isLoading.emit(false)
            }
        }
    }

    fun updatePassword(oldPassword: String, newPassword: String) {
        val firebaseUser = auth.currentUser
        if (firebaseUser == null) return

        if (oldPassword == newPassword) {
            viewModelScope.launch {
                _updateResult.emit(UpdateResult.FAIL_PASSWORD_IS_SAME)
            }
            return
        }

        viewModelScope.launch(Dispatchers.IO) {
            _isLoading.emit(true)
            try {
                val credential = EmailAuthProvider.getCredential(firebaseUser.email!!, oldPassword)
                firebaseUser.reauthenticate(credential).await()

                firebaseUser.updatePassword(newPassword).await()

                _updateResult.emit(UpdateResult.SUCCESS)

            } catch (e: FirebaseAuthInvalidCredentialsException) {
                _updateResult.emit(UpdateResult.FAIL_WRONG_PASSWORD)
            } catch (e: FirebaseAuthRecentLoginRequiredException) {
                _updateResult.emit(UpdateResult.FAIL_RECENT_LOGIN_REQUIRED)
            } catch (e: Exception) {
                e.printStackTrace()
                _updateResult.emit(UpdateResult.FAIL_UNKNOWN)
            } finally {
                _isLoading.emit(false)
            }
        }
    }
}

class ProfileViewModelFactory(
    private val sessionManager: SessionManager,
    private val appContext: Context
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(ProfileViewModel::class.java)) {
            return ProfileViewModel(sessionManager, appContext) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}