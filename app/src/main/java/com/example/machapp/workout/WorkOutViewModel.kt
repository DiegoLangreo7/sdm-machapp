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
        const val USER_GROUP_KEY: String = "Tus rutinas"
        const val WORKSHOP_GROUP_KEY: String = "Rutinas de otros usuarios"
        private const val ADMIN_USER: Long = 1L
    }

    private val _grupos = MutableLiveData<Map<String, List<WorkOut>>>()
    val groups: LiveData<Map<String, List<WorkOut>>> = _grupos

    fun loadFromDb() {
        viewModelScope.launch(Dispatchers.IO) {
            val todos = workOutDao.findAll()
            val agrupado = groupByUserFirst(todos)
            _grupos.postValue(agrupado)
        }
    }

    private fun groupByUserFirst(todos: List<WorkOut>): Map<String, List<WorkOut>> {
        val currentUserId = sessionManager.getUserId()

        // 1) Tus rutinas (solo del usuario logado; si es 1, aquí también aparecerán)
        val misRutinas = todos.filter { currentUserId != 0L && it.userId == currentUserId }

        // 2) Rutinas del usuario 1, agrupadas por tipo (si el logado es 1, se duplicarán a propósito)
        val usuario1 = todos.filter { it.userId == ADMIN_USER }
        val usuario1PorTipo = LinkedHashMap<String, MutableList<WorkOut>>()
        for (w in usuario1) {
            val grupo = usuario1PorTipo.getOrPut(w.workOutType) { mutableListOf() }
            grupo.add(w)
        }

        // 3) Resto de usuarios (excluye usuario actual y usuario 1)
        val restoUsuarios = todos.filter { it.userId != currentUserId && it.userId != ADMIN_USER }

        // Mantener orden: Tus rutinas -> tipos de usuario 1 -> Rutinas de otros usuarios
        val resultado = LinkedHashMap<String, List<WorkOut>>()
        resultado[USER_GROUP_KEY] = misRutinas
        for ((tipo, lista) in usuario1PorTipo) {
            resultado[tipo] = lista
        }
        resultado[WORKSHOP_GROUP_KEY] = restoUsuarios
        return resultado
    }
}