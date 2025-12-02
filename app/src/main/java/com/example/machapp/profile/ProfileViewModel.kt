package com.example.machapp.profile

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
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

    private val _currentUser = MutableLiveData<User?>()
    val currentUser: LiveData<User?> = _currentUser

    private val _profileImageUri = MutableLiveData<String?>()
    val profileImageUri: LiveData<String?> = _profileImageUri

    private val _updateResult = MutableLiveData<UpdateResult?>()
    val updateResult: LiveData<UpdateResult?> = _updateResult

    private var userCache: User? = null

    // Variable para controlar el estado de carga (útil para bloquear botones)
    private val _isLoading = MutableLiveData(false)
    val isLoading: LiveData<Boolean> = _isLoading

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
        if (!userId.isNullOrEmpty()) {
            sessionManager.saveProfileImageUri(uri, userId)
            _profileImageUri.postValue(uri)
        }
    }

    fun updateUserProfile(fullName: String, username: String) {
        val userId = sessionManager.getUserId() ?: return

        _isLoading.postValue(true)
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val updates = mapOf(
                    "fullName" to fullName,
                    "username" to username
                )
                db.collection("users").document(userId).update(updates).await()

                val updatedUser = userCache?.copy(fullName = fullName, username = username)
                userCache = updatedUser
                _currentUser.postValue(updatedUser)
                _updateResult.postValue(UpdateResult.SUCCESS)
            } catch (e: Exception) {
                e.printStackTrace()
                _updateResult.postValue(UpdateResult.FAIL_UNKNOWN)
            } finally {
                _isLoading.postValue(false)
            }
        }
    }

    fun updateEmail(newEmail: String, password: String) {
        val firebaseUser = auth.currentUser
        val userId = sessionManager.getUserId()

        if (firebaseUser == null || userId == null) return

        _isLoading.postValue(true)
        viewModelScope.launch(Dispatchers.IO) {
            try {
                // 1. Re-autenticar al usuario
                val credential = EmailAuthProvider.getCredential(firebaseUser.email!!, password)
                firebaseUser.reauthenticate(credential).await()

                // 2. Enviar verificación al nuevo correo
                firebaseUser.verifyBeforeUpdateEmail(newEmail).await()

                // 3. Actualizar Firestore inmediatamente
                db.collection("users").document(userId).update("email", newEmail).await()

                // Actualizar caché
                val updatedUser = userCache?.copy(email = newEmail)
                userCache = updatedUser
                _currentUser.postValue(updatedUser)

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
            } finally {
                _isLoading.postValue(false)
            }
        }
    }

    fun updatePassword(oldPassword: String, newPassword: String) {
        val firebaseUser = auth.currentUser
        if (firebaseUser == null) return

        if (oldPassword == newPassword) {
            _updateResult.postValue(UpdateResult.FAIL_PASSWORD_IS_SAME)
            return
        }

        _isLoading.postValue(true)
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val credential = EmailAuthProvider.getCredential(firebaseUser.email!!, oldPassword)
                firebaseUser.reauthenticate(credential).await()

                firebaseUser.updatePassword(newPassword).await()

                _updateResult.postValue(UpdateResult.SUCCESS)

            } catch (e: FirebaseAuthInvalidCredentialsException) {
                _updateResult.postValue(UpdateResult.FAIL_WRONG_PASSWORD)
            } catch (e: FirebaseAuthRecentLoginRequiredException) {
                _updateResult.postValue(UpdateResult.FAIL_RECENT_LOGIN_REQUIRED)
            } catch (e: Exception) {
                e.printStackTrace()
                _updateResult.postValue(UpdateResult.FAIL_UNKNOWN)
            } finally {
                _isLoading.postValue(false)
            }
        }
    }

    fun clearUpdateResult() {
        _updateResult.postValue(null)
    }
}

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