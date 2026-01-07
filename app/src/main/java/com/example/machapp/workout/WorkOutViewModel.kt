package com.example.machapp.workout

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.machapp.data.SessionManager
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.asSharedFlow

class WorkOutViewModel(
    private val sessionManager: SessionManager
) : ViewModel() {

    private val db = FirebaseFirestore.getInstance()

    companion object {
        const val KEY_SECTION_USER = "KEY_USER_SECTION"
        const val KEY_SECTION_COMMUNITY = "KEY_COMMUNITY_SECTION"
        private const val ADMIN_USER = "XcdFkJB1XfYoPyw4FaMqfK2rlp63"
        private const val COMMUNITY_PREVIEW_LIMIT = 4
    }

    // Orden de tipos basado en códigos
    private val orderedAdminTypeCodes = listOf(
        "LOSE_WEIGHT", "GAIN_MUSCLE", "WELFARE", "ENDURANCE", "STRENGTH"
    )

    private val _groups = MutableStateFlow<Map<String, List<WorkOut>>>(emptyMap())
    val groups: StateFlow<Map<String, List<WorkOut>>> = _groups.asStateFlow()

    private val _copyResult = MutableSharedFlow<CopyResult>()
    val copyResult: SharedFlow<CopyResult> = _copyResult.asSharedFlow()

    fun loadWorkouts() {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                // Obtener todas las rutinas de Firestore
                val snapshot = db.collection("workOuts").get().await()

                val todos = snapshot.documents.mapNotNull { doc ->
                    val workout = doc.toObject(WorkOut::class.java)
                    workout?.id = doc.id
                    workout
                }

                val agrupado = groupWorkouts(todos)
                _groups.emit(agrupado)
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

        // Rutinas de otros usuarios (comunidad)
        val restoUsuarios = todos.filter { it.userId != currentUserId && it.userId != ADMIN_USER && it.isPublic }
            .sortedByDescending { it.id }
        if (restoUsuarios.isNotEmpty()) {
            resultado[KEY_SECTION_COMMUNITY] = restoUsuarios.take(COMMUNITY_PREVIEW_LIMIT)
        }

        return resultado
    }

    /**
     * Copia una rutina desde Firestore usando su ID (obtenido del QR).
     * Crea una copia de la rutina y todos sus ejercicios asociados,
     * asignándolos al usuario actual.
     */
    fun copyWorkoutFromQr(workoutId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val currentUserId = sessionManager.getUserId()
                if (currentUserId.isNullOrEmpty()) {
                    _copyResult.emit(CopyResult.Error("Usuario no autenticado"))
                    return@launch
                }

                // 1. Obtener el workout original
                val workoutDoc = db.collection("workOuts").document(workoutId).get().await()
                if (!workoutDoc.exists()) {
                    _copyResult.emit(CopyResult.NotFound)
                    return@launch
                }

                val originalWorkout = workoutDoc.toObject(WorkOut::class.java)
                if (originalWorkout == null) {
                    _copyResult.emit(CopyResult.NotFound)
                    return@launch
                }

                // 2. Verificar que no sea del mismo usuario
                if (originalWorkout.userId == currentUserId) {
                    _copyResult.emit(CopyResult.AlreadyOwned)
                    return@launch
                }

                // 3. Crear copia del workout con nuevo ID y asignar al usuario actual
                val newWorkoutData = hashMapOf(
                    "workOutName" to originalWorkout.workOutName,
                    "timeInMinutes" to originalWorkout.timeInMinutes,
                    "hardnessLevelCode" to originalWorkout.hardnessLevelCode,
                    "workoutTypeCode" to originalWorkout.workoutTypeCode,
                    "imagenUrl" to originalWorkout.imagenUrl,
                    "userId" to currentUserId,
                    "isPublic" to false  // La copia es privada por defecto
                )

                val newWorkoutRef = db.collection("workOuts").add(newWorkoutData).await()
                val newWorkoutId = newWorkoutRef.id

                // 4. Obtener y copiar todos los ejercicios asociados
                val exercisesSnapshot = db.collection("exercises")
                    .whereEqualTo("workoutId", workoutId)
                    .get()
                    .await()

                for (exerciseDoc in exercisesSnapshot.documents) {
                    val exercise = exerciseDoc.toObject(Exercise::class.java)
                    exercise?.let {
                        val newExerciseData = hashMapOf(
                            "title" to it.title,
                            "exerciseType" to it.exerciseType,
                            "sets" to it.sets,
                            "repsPerSet" to it.repsPerSet,
                            "restSeconds" to it.restSeconds,
                            "durationMinutes" to it.durationMinutes,
                            "imagenUrl" to it.imagenUrl,
                            "workoutId" to newWorkoutId,  // Asociar al nuevo workout
                            "dayCode" to it.dayCode
                        )
                        db.collection("exercises").add(newExerciseData).await()
                    }
                }

                _copyResult.emit(CopyResult.Success)

                // Recargar las rutinas para mostrar la nueva
                loadWorkouts()

            } catch (e: Exception) {
                e.printStackTrace()
                _copyResult.emit(CopyResult.Error(e.message ?: "Error desconocido"))
            }
        }
    }
}