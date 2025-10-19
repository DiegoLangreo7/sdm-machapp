package com.example.machapp

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class WorkOutViewModel(private val workOutDao: WorkOutDao) : ViewModel() {

    private val _groups = MutableLiveData<Map<String, List<WorkOut>>>()
    val groups: LiveData<Map<String, List<WorkOut>>> = _groups

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch(Dispatchers.IO) {
            val all = workOutDao.findAll()
            _groups.postValue(groupByUserPolicy(all))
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

    suspend fun insert(workOut: WorkOut): Long {
        val id = workOutDao.insert(workOut)
        refresh()
        return id
    }

    suspend fun update(workOut: WorkOut): Int {
        val rows = workOutDao.update(workOut)
        refresh()
        return rows
    }

    suspend fun delete(workOut: WorkOut): Int {
        val rows = workOutDao.delete(workOut)
        refresh()
        return rows
    }
}