package com.example.machapp.profile

import android.net.Uri
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.machapp.auth.User
import com.example.machapp.data.SessionManager
import com.google.firebase.auth.EmailAuthProvider
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthRecentLoginRequiredException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

// Enum para resultados de actualización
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
    private val sessionManager: SessionManager
) : ViewModel() {

    private val auth: FirebaseAuth = FirebaseAuth.getInstance()
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance()

    // LiveData para el usuario actual
    private val _currentUser = MutableLiveData<User?>()
    val currentUser: LiveData<User?> = _currentUser

    // LiveData para la imagen de perfil
    private val _profileImageUri = MutableLiveData<String?>()
    val profileImageUri: LiveData<String?> = _profileImageUri

    // LiveData para resultados de operaciones
    private val _updateResult = MutableLiveData<UpdateResult?>()
    val updateResult: LiveData<UpdateResult?> = _updateResult

    private var userCache: User? = null // Caché simple del usuario

    fun loadCurrentUser() {

        val userId = sessionManager.getUserId()
        if (userId.isNullOrEmpty()) {
            _currentUser.postValue(null)
            userCache = null
            return
        }

        val imageUri = sessionManager.getProfileImageUri(userId)
        _profileImageUri.postValue(imageUri)

        viewModelScope.launch(Dispatchers.IO) {
            try {
                val document = db.collection("users").document(userId).get().await()
                val user = document.toObject(User::class.java)
                // Aseguramos que el ID esté seteado (Firestore no lo pone automáticamente dentro del objeto al deserializar si no es un campo)
                user?.id = document.id

                userCache = user
                _currentUser.postValue(user)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    fun logout() {
        auth.signOut()
        sessionManager.clear()
        userCache = null
        _currentUser.postValue(null)
        _profileImageUri.postValue(null)
    }

    fun updateProfileImage(uri: String) {
        val userId = sessionManager.getUserId()
        // Asegúrate de que tenemos un usuario en caché antes de guardar
        if (!userId.isNullOrEmpty()) {
            sessionManager.saveProfileImageUri(uri, userId)
            _profileImageUri.postValue(uri)
        }
    }

    fun updateUserProfile(fullName: String, username: String) {
        val userId = sessionManager.getUserId() ?: return
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val updates = mapOf(
                    "fullName" to fullName,
                    "username" to username
                )
                db.collection("users").document(userId).update(updates).await()

                // Actualizar caché local y UI
                val updatedUser = userCache?.copy(fullName = fullName, username = username)
                userCache = updatedUser
                _currentUser.postValue(updatedUser)
                _updateResult.postValue(UpdateResult.SUCCESS)
            } catch (e: Exception) {
                e.printStackTrace()
                _updateResult.postValue(UpdateResult.FAIL_UNKNOWN)
            }
        }
    }

    fun updateEmail(newEmail: String, password: String) {
        val firebaseUser = auth.currentUser
        val userId = sessionManager.getUserId()

        if (firebaseUser == null || userId == null) return

        viewModelScope.launch(Dispatchers.IO) {
            try {
                // 1. Re-autenticar al usuario para operaciones sensibles
                val credential = EmailAuthProvider.getCredential(firebaseUser.email!!, password)
                firebaseUser.reauthenticate(credential).await()

                // 2. Actualizar email en Auth
                firebaseUser.verifyBeforeUpdateEmail(newEmail).await()

                // NOTA: No actualizamos Firestore aquí todavía porque el email
                // no cambia realmente hasta que el usuario hace clic en el enlace.
                // Sin embargo, para efectos visuales en la app, notificamos éxito.
                _updateResult.postValue(UpdateResult.SUCCESS_EMAIL_VERIFICATION_SENT)

            } catch (e: FirebaseAuthInvalidCredentialsException) {
                _updateResult.postValue(UpdateResult.FAIL_WRONG_PASSWORD)
            } catch (e: FirebaseAuthUserCollisionException) {
                _updateResult.postValue(UpdateResult.FAIL_EMAIL_TAKEN)
            } catch (e: FirebaseAuthRecentLoginRequiredException) {
                _updateResult.postValue(UpdateResult.FAIL_RECENT_LOGIN_REQUIRED)
            } catch (e: Exception) {
                e.printStackTrace()
                _updateResult.postValue(UpdateResult.FAIL_UNKNOWN)
            }
        }
    }

    fun updatePassword(oldPassword: String, newPassword: String) {
        val firebaseUser = auth.currentUser ?: return

        if (oldPassword == newPassword) {
            _updateResult.postValue(UpdateResult.FAIL_PASSWORD_IS_SAME)
            return
        }

        viewModelScope.launch(Dispatchers.IO) {
            try {
                // 1. Re-autenticar
                val credential = EmailAuthProvider.getCredential(firebaseUser.email!!, oldPassword)
                firebaseUser.reauthenticate(credential).await()

                // 2. Actualizar contraseña
                firebaseUser.updatePassword(newPassword).await()

                _updateResult.postValue(UpdateResult.SUCCESS)

            } catch (e: FirebaseAuthInvalidCredentialsException) {
                _updateResult.postValue(UpdateResult.FAIL_WRONG_PASSWORD)
            } catch (e: FirebaseAuthRecentLoginRequiredException) {
                _updateResult.postValue(UpdateResult.FAIL_RECENT_LOGIN_REQUIRED)
            } catch (e: Exception) {
                e.printStackTrace()
                _updateResult.postValue(UpdateResult.FAIL_UNKNOWN)
            }
        }
    }

    // Resetea el estado del resultado para no re-trigger en la UI
    fun clearUpdateResult() {
        _updateResult.postValue(null)
    }
}

// Factory para el ProfileViewModel
class ProfileViewModelFactory(
    private val sessionManager: SessionManager
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(ProfileViewModel::class.java)) {
            return ProfileViewModel(sessionManager) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
