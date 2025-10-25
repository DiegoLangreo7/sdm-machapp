package com.example.machapp.workout

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * ViewModel que prepara los grupos de entrenamientos para la vista.
 *
 * - Publica datos en [groups] (piensa en LiveData como un "buzón" que
 *   avisa a la pantalla cuando hay datos nuevos).
 * - Asegura que el grupo del usuario salga siempre primero.
 */
class WorkOutViewModel(private val workOutDao: WorkOutDao) : ViewModel() {

    companion object {
        // Título fijo del grupo de rutinas del usuario. NO SE TOCA.
        const val USER_GROUP_KEY: String = "Tus rutinas" // NO SE TOCA.
    }

    // Interno: donde escribimos los datos
    private val _grupos = MutableLiveData<Map<String, List<WorkOut>>>()
    // Externo (solo lectura): la UI se suscribe aquí
    val groups: LiveData<Map<String, List<WorkOut>>> = _grupos

    /**
     * Carga desde BD en un hilo de IO y publica en LiveData.
     * Se usa postValue (no hace falta cambiar a hilo principal).
     */
    fun loadFromDb() {
        viewModelScope.launch(Dispatchers.IO) {
            val todos = workOutDao.findAll()
            val agrupado = groupByUserFirst(todos)
            _grupos.postValue(agrupado)
        }
    }

    /**
     * Algoritmo fácil de leer:
     * 1) Separa entrenamientos del usuario vs. de machapp.
     * 2) Inserta primero el grupo del usuario.
     * 3) Agrupa los de machapp por tipo y los añade después.
     */
    private fun groupByUserFirst(todos: List<WorkOut>): Map<String, List<WorkOut>> {
        val listaUsuario = mutableListOf<WorkOut>()
        val listaMachapp = mutableListOf<WorkOut>()
        // AQUI IRIA LA WORKSHOP
        // val listaOtros = mutableListOf<WorkOut>()

        // 1) Separar por origen
        for (w in todos) {
            if (w.user.equals("machapp", ignoreCase = true)) {
                listaMachapp.add(w)
            } else {
                listaUsuario.add(w)
            }
        }

        // 2) Mapa ordenado final
        val resultado = LinkedHashMap<String, List<WorkOut>>()

        // Siempre primero el grupo del usuario (puede estar vacío)
        resultado[USER_GROUP_KEY] = listaUsuario

        // 3) Agrupar machapp por tipo de entrenamiento y añadirlos en orden de aparición
        val porTipo = LinkedHashMap<String, MutableList<WorkOut>>()
        for (w in listaMachapp) {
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