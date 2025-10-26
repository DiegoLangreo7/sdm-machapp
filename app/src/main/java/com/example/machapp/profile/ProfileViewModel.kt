package com.example.machapp.profile

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.machapp.auth.User
import com.example.machapp.auth.UserDao
import com.example.machapp.data.SessionManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

// Enum para resultados de actualización
enum class UpdateResult {
    SUCCESS,
    FAIL_WRONG_PASSWORD,
    FAIL_EMAIL_TAKEN,
    FAIL_UNKNOWN
}

class ProfileViewModel(private val userDao: UserDao, private val sessionManager: SessionManager) : ViewModel() {

    // LiveData para el usuario actual
    private val _currentUser = MutableLiveData<User?>()
    val currentUser: LiveData<User?> = _currentUser

    // LiveData para resultados de operaciones
    private val _updateResult = MutableLiveData<UpdateResult?>()
    val updateResult: MutableLiveData<UpdateResult?> = _updateResult

    private var userCache: User? = null // Caché simple del usuario

    fun loadCurrentUser() {
        val userId = sessionManager.getUserId()
        if (userId == null) {
            _currentUser.postValue(null)
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            val user = userDao.findById(userId)
            userCache = user // Almacena en caché
            _currentUser.postValue(user)
        }
    }

    fun logout() {
        sessionManager.clearSession()
    }

    fun updateUserProfile(fullName: String, username: String) {
        val user = userCache ?: return // Usar usuario cacheado

        viewModelScope.launch(Dispatchers.IO) {
            try {
                val updatedUser = user.copy(fullName = fullName, username = username)
                userDao.update(updatedUser)
                userCache = updatedUser // Actualizar caché
                _currentUser.postValue(updatedUser) // Notificar a la UI
                _updateResult.postValue(UpdateResult.SUCCESS)
            } catch (e: Exception) {
                _updateResult.postValue(UpdateResult.FAIL_UNKNOWN)
            }
        }
    }

    fun updateEmail(newEmail: String, password: String) {
        val user = userCache ?: return

        if (user.password != password) {
            _updateResult.postValue(UpdateResult.FAIL_WRONG_PASSWORD)
            return
        }

        viewModelScope.launch(Dispatchers.IO) {
            try {
                // Verificar si el nuevo email ya está en uso
                if (userDao.findByEmail(newEmail) != null) {
                    _updateResult.postValue(UpdateResult.FAIL_EMAIL_TAKEN)
                    return@launch
                }

                val updatedUser = user.copy(email = newEmail)
                userDao.update(updatedUser)
                userCache = updatedUser
                _currentUser.postValue(updatedUser)
                _updateResult.postValue(UpdateResult.SUCCESS)
            } catch (e: Exception) {
                _updateResult.postValue(UpdateResult.FAIL_UNKNOWN) // Podría ser por la constraint 'unique'
            }
        }
    }

    fun updatePassword(oldPassword: String, newPassword: String) {
        val user = userCache ?: return

        if (user.password != oldPassword) {
            _updateResult.postValue(UpdateResult.FAIL_WRONG_PASSWORD)
            return
        }

        viewModelScope.launch(Dispatchers.IO) {
            try {
                val updatedUser = user.copy(password = newPassword)
                userDao.update(updatedUser)
                userCache = updatedUser
                _updateResult.postValue(UpdateResult.SUCCESS)
            } catch (e: Exception) {
                _updateResult.postValue(UpdateResult.FAIL_UNKNOWN)
            }
        }
    }

    // Resetea el estado del resultado para no re-trigger en la UI
    fun clearUpdateResult() {
        _updateResult.value = null
    }
}

// Factory para el ProfileViewModel
class ProfileViewModelFactory(
    private val userDao: UserDao,
    private val sessionManager: SessionManager
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(ProfileViewModel::class.java)) {
            return ProfileViewModel(userDao, sessionManager) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}