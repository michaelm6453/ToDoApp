package com.example.todo

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.todo.database.Task
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class TaskViewModel(private val repository: TaskRepository) : ViewModel() {

    private val searchQuery = MutableStateFlow("") // Mirrors whatever the search box currently says

    val tasks: StateFlow<List<Task>> = searchQuery
        .debounce(300) // Gives the user a beat before re-querying Room
        .flatMapLatest { query ->
            if (query.isBlank()) {
                repository.getAllTasks()
            } else {
                repository.searchTasks("%${query.trim()}%")
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    fun setSearchQuery(query: String) {
        searchQuery.value = query // Called straight from the search EditText listener
    }

    fun getTaskById(id: Int): Flow<Task?> = repository.getTaskById(id) // Editor screen observer

    fun addTask(task: Task) {
        viewModelScope.launch {
            repository.insertTask(task) // Launch insert off the main thread
        }
    }

    fun updateTask(task: Task) {
        viewModelScope.launch {
            repository.updateTask(task) // Replace existing row
        }
    }

    fun deleteTask(task: Task) {
        viewModelScope.launch {
            repository.deleteTask(task) // Remove row and notify flows
        }
    }
}
