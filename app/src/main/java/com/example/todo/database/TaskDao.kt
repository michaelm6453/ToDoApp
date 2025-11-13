
package com.example.todo.database

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao // Defines the CRUD entry points Room will implement
interface TaskDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(task: Task)

    @Update // Update a task when the editor resaves it
    suspend fun update(task: Task)

    @Delete // Remove a task, used for delete + swipe to remove
    suspend fun delete(task: Task)

    @Query("SELECT * FROM tasks ORDER BY id DESC")
    fun getAll(): Flow<List<Task>>

    @Query("SELECT * FROM tasks WHERE id = :taskId LIMIT 1")
    fun getById(taskId: Int): Flow<Task?>

    @Query("SELECT * FROM tasks WHERE title LIKE :searchQuery ORDER BY id DESC")
    fun findByTitle(searchQuery: String): Flow<List<Task>>
}
