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
        // Claves internas para identificar secciones especiales
        const val KEY_SECTION_USER = "KEY_USER_SECTION"
        const val KEY_SECTION_COMMUNITY = "KEY_COMMUNITY_SECTION"

        private const val ADMIN_USER: Long = 1L
    }

    // Definimos el ORDEN EXACTO de las categorías del Admin (usando las claves en Inglés)
    private val orderedAdminTypes = listOf(
        "Lose weight",
        "Gain muscle",
        "Welfare",
        "Endurance",
        "Strength"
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

        // 1. SECCIÓN: TUS RUTINAS (Usuario actual)
        // Siempre va primero. Si está vacío, el Adapter se encarga de mostrar el botón "+"
        val misRutinas = if (currentUserId > 0) {
            todos.filter { it.userId == currentUserId }
        } else {
            emptyList()
        }
        resultado[KEY_SECTION_USER] = misRutinas

        // 2. SECCIONES: RUTINAS DEL ADMIN (Agrupadas por tipo ordenado)
        val rutinasAdmin = todos.filter { it.userId == ADMIN_USER }

        // Iteramos por nuestra lista de prioridades ("Lose weight", "Gain muscle"...)
        for (targetType in orderedAdminTypes) {
            val matches = rutinasAdmin.filter {
                // Normalizamos el tipo que viene de la BBDD para ver si coincide
                normalizeType(it.workOutType) == targetType
            }

            if (matches.isNotEmpty()) {
                resultado[targetType] = matches
            }
        }

        // 2b. RUTINAS DEL ADMIN QUE NO ENCAJAN (Ej: "Bienestar")
        // Las agrupamos por su nombre original y las ponemos después de las ordenadas
        val otrosAdmin = rutinasAdmin.filter {
            !orderedAdminTypes.contains(normalizeType(it.workOutType))
        }
        if (otrosAdmin.isNotEmpty()) {
            // Agrupamos por el nombre tal cual viene (ej: "Bienestar")
            val otrosMap = otrosAdmin.groupBy { it.workOutType }
            resultado.putAll(otrosMap)
        }

        // 3. SECCIÓN: OTROS USUARIOS (Comunidad)
        val restoUsuarios = todos.filter {
            it.userId != currentUserId && it.userId != ADMIN_USER
        }

        if (restoUsuarios.isNotEmpty()) {
            resultado[KEY_SECTION_COMMUNITY] = restoUsuarios
        }

        return resultado
    }

    /**
     * Convierte nombres en Español a la clave estándar en Inglés.
     */
    private fun normalizeType(rawType: String): String {
        return when (rawType.trim()) {
            "Perder peso", "Lose weight" -> "Lose weight"
            "Ganar músculo", "Gain muscle" -> "Gain muscle"
            "Bienestar", "Welfare" -> "Welfare"
            "Resistencia", "Endurance" -> "Endurance"
            "Fuerza", "Strength" -> "Strength"
            else -> rawType
        }
    }
}