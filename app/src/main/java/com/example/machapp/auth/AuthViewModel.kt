package com.example.machapp.auth

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.machapp.data.SessionManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

// Enum para comunicar resultados
enum class AuthResult {
    SUCCESS,
    FAIL_EMAIL_EXISTS,
    FAIL_INVALID_CREDENTIALS,
    FAIL_UNKNOWN
}

class AuthViewModel(
    private val userDao: UserDao,
    private val sessionManager: SessionManager
) : ViewModel() {

    private val _authResult = MutableLiveData<AuthResult>()
    val authResult: LiveData<AuthResult> = _authResult

    fun login(email: String, pass: String) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val user = userDao.findByEmail(email)
                if (user == null || user.password != pass) {
                    _authResult.postValue(AuthResult.FAIL_INVALID_CREDENTIALS)
                } else {
                    sessionManager.saveUserId(user.id) // id es Long
                    _authResult.postValue(AuthResult.SUCCESS)
                }
            } catch (e: Exception) {
                _authResult.postValue(AuthResult.FAIL_UNKNOWN)
            }
        }
    }

    fun signup(fullName: String, username: String, email: String, pass: String) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                if (userDao.findByEmail(email) != null) {
                    _authResult.postValue(AuthResult.FAIL_EMAIL_EXISTS)
                    return@launch
                }

                val newUser = User(
                    fullName = fullName,
                    username = username,
                    email = email,
                    password = pass
                )
                val newId = userDao.insert(newUser) // devuelve Long
                sessionManager.saveUserId(newId) // guardar como Long
                _authResult.postValue(AuthResult.SUCCESS)
            } catch (e: Exception) {
                _authResult.postValue(AuthResult.FAIL_UNKNOWN)
            }
        }
    }
}

// Factory para el AuthViewModel
class AuthViewModelFactory(
    private val userDao: UserDao,
    private val sessionManager: SessionManager
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(AuthViewModel::class.java)) {
            return AuthViewModel(userDao, sessionManager) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
