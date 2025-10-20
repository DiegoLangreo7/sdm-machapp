package com.example.machapp.workout

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class WorkOutViewModel(private val workOutDao: WorkOutDao) : ViewModel() {

    private val _groups = MutableLiveData<Map<String, List<WorkOut>>>()
    val groups: LiveData<Map<String, List<WorkOut>>> = _groups

    fun loadFromDb() {
        viewModelScope.launch(Dispatchers.IO) {
            val all = workOutDao.findAll()
            val grouped = groupByUserPolicy(all)
            withContext(Dispatchers.Main) {
                _groups.value = grouped
            }
        }
    }

    private fun groupByUserPolicy(all: List<WorkOut>): Map<String, List<WorkOut>> {
        val (machappList, othersList) = all.partition { it.user.equals("machapp", ignoreCase = true) }
        val machappGrouped = machappList.groupBy { it.workOutType }
        return if (othersList.isEmpty()) {
            machappGrouped
        } else {
            machappGrouped + mapOf("Mis rutinas" to othersList)
        }
    }
}