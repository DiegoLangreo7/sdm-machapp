package com.example.machapp.workout

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.machapp.data.SessionManager
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

class CommunityWorkoutsViewModel(
    private val sessionManager: SessionManager
) : ViewModel() {

    private val db = FirebaseFirestore.getInstance()
    private val ADMIN_USER = "XcdFkJB1XfYoPyw4FaMqfK2rlp63"

    private val _allWorkouts = MutableLiveData<List<WorkOut>>()
    private val _filteredWorkouts = MutableLiveData<List<WorkOut>>()
    val filteredWorkouts: LiveData<List<WorkOut>> = _filteredWorkouts

    private var typeFilter: String? = null
    private var difficultyFilter: String? = null

    fun loadCommunityWorkouts() {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val snapshot = db.collection("workOuts").get().await()
                val currentUserId = sessionManager.getUserId()

                val communityWorkouts = snapshot.documents.mapNotNull { doc ->
                    val workout = doc.toObject(WorkOut::class.java)
                    workout?.id = doc.id
                    workout
                }.filter {
                    it.userId != currentUserId && it.userId != ADMIN_USER && it.isPublic
                }.sortedByDescending { it.id }

                _allWorkouts.postValue(communityWorkouts)
                // Aplicar filtros Y mostrar todos por defecto si no hay filtros
                _filteredWorkouts.postValue(communityWorkouts)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    fun setTypeFilter(type: String?) {
        typeFilter = type
        applyFilters()
    }

    fun setDifficultyFilter(difficulty: String?) {
        difficultyFilter = difficulty
        applyFilters()
    }

    private fun applyFilters() {
        val workouts = _allWorkouts.value ?: return

        var filtered = workouts

        typeFilter?.let { type ->
            filtered = filtered.filter { it.workoutTypeCode.equals(type, ignoreCase = true) }
        }

        difficultyFilter?.let { difficulty ->
            filtered = filtered.filter { it.hardnessLevelCode.equals(difficulty, ignoreCase = true) }
        }

        _filteredWorkouts.postValue(filtered)
    }
}

class CommunityWorkoutsViewModelFactory(
    private val sessionManager: SessionManager
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(CommunityWorkoutsViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return CommunityWorkoutsViewModel(sessionManager) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
