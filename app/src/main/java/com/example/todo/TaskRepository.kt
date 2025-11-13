package com.example.todo

import com.example.todo.database.Task
import com.example.todo.database.TaskDao
import kotlinx.coroutines.flow.Flow

class TaskRepository(private val taskDao: TaskDao) {
    fun getAllTasks(): Flow<List<Task>> = taskDao.getAll() // Home screen list lives off this stream

    fun searchTasks(query: String): Flow<List<Task>> = taskDao.findByTitle(query) // Quick LIKE query for search box

    fun getTaskById(id: Int): Flow<Task?> = taskDao.getById(id) // Editor listens to this when loading an item

    suspend fun insertTask(task: Task) = taskDao.insert(task) // Adds a brand-new row

    suspend fun updateTask(task: Task) = taskDao.update(task) // Saves edits in place

    suspend fun deleteTask(task: Task) = taskDao.delete(task) // Permanently removes a row
}
