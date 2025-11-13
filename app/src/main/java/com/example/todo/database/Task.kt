
package com.example.todo.database

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "tasks") // Room entity backing the to-do table
data class Task(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val title: String, // Short description shown on the list
    val description: String, // Longer optional notes
    val color: String, // Hex value used to shade the card
    val imageUri: String? = null // Persisted URI for gallery/camera images
)
