package com.example.machapp.workout

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.machapp.data.SessionManager
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class CommunityWorkoutsViewModel(
    private val sessionManager: SessionManager
) : ViewModel() {

    private val db = FirebaseFirestore.getInstance()
    private val ADMIN_USER = "cjGedfQ0RdPd0DKqPlx3VY71hbi1"

    private val _allWorkouts = MutableStateFlow<List<WorkOut>>(emptyList())
    private val _filteredWorkouts = MutableStateFlow<List<WorkOut>>(emptyList())
    val filteredWorkouts: StateFlow<List<WorkOut>> = _filteredWorkouts.asStateFlow()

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

                _allWorkouts.emit(communityWorkouts)
                _filteredWorkouts.emit(communityWorkouts)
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
        viewModelScope.launch {
            val workouts = _allWorkouts.value

            var filtered = workouts

            typeFilter?.let { type ->
                filtered = filtered.filter { it.workoutTypeCode.equals(type, ignoreCase = true) }
            }

            difficultyFilter?.let { difficulty ->
                filtered = filtered.filter { it.hardnessLevelCode.equals(difficulty, ignoreCase = true) }
            }

            _filteredWorkouts.emit(filtered)
        }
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
