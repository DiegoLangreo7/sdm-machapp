package com.example.machapp.workout

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.machapp.data.SessionManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class WorkOutViewModel(
    private val workOutDao: WorkOutDao,
    private val sessionManager: SessionManager
) : ViewModel() {

    companion object {
        const val KEY_SECTION_USER = "KEY_USER_SECTION"
        const val KEY_SECTION_COMMUNITY = "KEY_COMMUNITY_SECTION"
        private const val ADMIN_USER: Long = 1L
    }

    // Orden de tipos basado en códigos
    private val orderedAdminTypeCodes = listOf(
        "LOSE_WEIGHT", "GAIN_MUSCLE", "WELFARE", "ENDURANCE", "STRENGTH"
    )

    private val _grupos = MutableLiveData<Map<String, List<WorkOut>>>()
    val groups: LiveData<Map<String, List<WorkOut>>> = _grupos

    fun loadFromDb() {
        viewModelScope.launch(Dispatchers.IO) {
            val todos = workOutDao.findAll()
            val agrupado = groupWorkouts(todos)
            _grupos.postValue(agrupado)
        }
    }

    private fun groupWorkouts(todos: List<WorkOut>): Map<String, List<WorkOut>> {
        val currentUserId = sessionManager.getUserId()
        val resultado = LinkedHashMap<String, List<WorkOut>>()

        // Mis rutinas (usuario actual), ordenadas por id descendente (más reciente primero)
        val misRutinas = if (currentUserId > 0) todos.filter { it.userId == currentUserId } else emptyList()
        resultado[KEY_SECTION_USER] = misRutinas.sortedByDescending { it.id }

        // Rutinas del admin por tipo predefinido
        val rutinasAdmin = todos.filter { it.userId == ADMIN_USER }
        for (code in orderedAdminTypeCodes) {
            val matches = rutinasAdmin.filter { it.workoutTypeCode.equals(code, true) }
            if (matches.isNotEmpty()) resultado[code] = matches.sortedByDescending { it.id }
        }
        // Otros tipos del admin no contemplados explícitamente
        val otrosAdmin = rutinasAdmin.filter { !orderedAdminTypeCodes.contains(it.workoutTypeCode) }
        if (otrosAdmin.isNotEmpty()) {
            val otrosMap = otrosAdmin.groupBy { it.workoutTypeCode }
            for ((k, v) in otrosMap) {
                resultado[k] = v.sortedByDescending { it.id }
            }
        }

        // Rutinas de otros usuarios (comunidad)
        val restoUsuarios = todos.filter { it.userId != currentUserId && it.userId != ADMIN_USER }
        if (restoUsuarios.isNotEmpty()) resultado[KEY_SECTION_COMMUNITY] = restoUsuarios.sortedByDescending { it.id }

        return resultado
    }
}