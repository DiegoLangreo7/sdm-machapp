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

        val listaUsuario = mutableListOf<WorkOut>()
        val listaOtros = mutableListOf<WorkOut>()

        for (w in todos) {
            if (currentUserId != 0L && w.userId == currentUserId) {
                listaUsuario.add(w)
            } else {
                listaOtros.add(w)
            }
        }

        val resultado = LinkedHashMap<String, List<WorkOut>>()
        resultado[USER_GROUP_KEY] = listaUsuario

        val porTipo = LinkedHashMap<String, MutableList<WorkOut>>()
        for (w in listaOtros) {
            val claveTipo = w.workOutType
            val grupo = porTipo.getOrPut(claveTipo) { mutableListOf() }
            grupo.add(w)
        }
        for ((tipo, lista) in porTipo) {
            resultado[tipo] = lista
        }
        return resultado
    }
}
