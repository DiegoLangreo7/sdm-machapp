package com.example.machapp.workout

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.machapp.data.SessionManager
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

class WorkOutViewModel(
    private val sessionManager: SessionManager
) : ViewModel() {

    private val db = FirebaseFirestore.getInstance()

    companion object {
        const val KEY_SECTION_USER = "KEY_USER_SECTION"
        const val KEY_SECTION_COMMUNITY = "KEY_COMMUNITY_SECTION"
        private const val ADMIN_USER = "XcdFkJB1XfYoPyw4FaMqfK2rlp63"
        private const val COMMUNITY_PREVIEW_LIMIT = 4 // Solo 4 rutinas, la 5ta será el botón
    }

    // Orden de tipos basado en códigos
    private val orderedAdminTypeCodes = listOf(
        "LOSE_WEIGHT", "GAIN_MUSCLE", "WELFARE", "ENDURANCE", "STRENGTH"
    )

    private val _grupos = MutableLiveData<Map<String, List<WorkOut>>>()
    val groups: LiveData<Map<String, List<WorkOut>>> = _grupos

    fun loadWorkouts() {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                // Obtener todas las rutinas de Firestore
                val snapshot = db.collection("workOuts").get().await()

                val todos = snapshot.documents.mapNotNull { doc ->
                    val workout = doc.toObject(WorkOut::class.java)
                    workout?.id = doc.id // Asegurar que el ID del objeto es el del documento
                    workout
                }

                val agrupado = groupWorkouts(todos)
                _grupos.postValue(agrupado)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    private fun groupWorkouts(todos: List<WorkOut>): Map<String, List<WorkOut>> {
        val currentUserId = sessionManager.getUserId()
        val resultado = LinkedHashMap<String, List<WorkOut>>()

        // Mis rutinas (usuario actual), ordenadas por id descendente (más reciente primero)
        val misRutinas = if (currentUserId != null) todos.filter { it.userId == currentUserId } else emptyList()
        resultado[KEY_SECTION_USER] = misRutinas.sortedByDescending { it.id }

        // Rutinas del admin por tipo predefinido
        val rutinasAdmin = todos.filter { it.userId == ADMIN_USER }
        for (code in orderedAdminTypeCodes) {
            val matches = rutinasAdmin.filter { it.workoutTypeCode.equals(code, true) }
            if (matches.isNotEmpty()) resultado[code] = matches
        }
        // Otros tipos del admin no contemplados explícitamente
        val otrosAdmin = rutinasAdmin.filter { !orderedAdminTypeCodes.contains(it.workoutTypeCode) }
        if (otrosAdmin.isNotEmpty()) {
            val otrosMap = otrosAdmin.groupBy { it.workoutTypeCode }
            for ((k, v) in otrosMap) {
                resultado[k] = v
            }
        }

        // Rutinas de otros usuarios (comunidad) - limitadas a las últimas 4
        val restoUsuarios = todos.filter { it.userId != currentUserId && it.userId != ADMIN_USER }
            .sortedByDescending { it.id } // Más recientes primero
        if (restoUsuarios.isNotEmpty()) {
            resultado[KEY_SECTION_COMMUNITY] = restoUsuarios.take(COMMUNITY_PREVIEW_LIMIT)
        }

        return resultado
    }
}