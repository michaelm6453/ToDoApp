
package com.example.todo

import android.graphics.Color
import android.net.Uri
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.view.isVisible
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.RecyclerView
import com.example.todo.database.Task

class TaskAdapter(
    private val onTaskClick: (Task) -> Unit
) : RecyclerView.Adapter<TaskAdapter.TaskViewHolder>() {

    private var tasks: List<Task> = emptyList() // RecyclerView data source

    // Creates each card layout that the RecyclerView will recycle
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): TaskViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.task_item, parent, false)
        return TaskViewHolder(view)
    }

    // Binds a Task to its card (text, background color, optional thumbnail, click listener)
    override fun onBindViewHolder(holder: TaskViewHolder, position: Int) {
        val task = tasks[position]
        holder.title.text = task.title
        holder.description.text = task.description
        val backgroundColor = runCatching { Color.parseColor(task.color) }
            .getOrElse { Color.LTGRAY }
        holder.container.setBackgroundColor(backgroundColor)
        if (task.imageUri.isNullOrEmpty()) {
            holder.previewImage.setImageDrawable(null)
            holder.previewImage.isVisible = false
        } else {
            try {
                holder.previewImage.isVisible = true
                holder.previewImage.setImageURI(Uri.parse(task.imageUri))
            } catch (_: Exception) {
                holder.previewImage.isVisible = false
                holder.previewImage.setImageDrawable(null)
            }
        }
        holder.itemView.setOnClickListener { onTaskClick(task) } // Navigate to editor on tap
    }

    override fun getItemCount(): Int = tasks.size // RecyclerView needs to know how many cards to show

    // Swaps in a new list using DiffUtil so animations stay buttery
    fun updateTasks(newTasks: List<Task>) {
        val diffCallback = TaskDiffCallback(tasks, newTasks)
        val diffResult = DiffUtil.calculateDiff(diffCallback)
        tasks = newTasks
        diffResult.dispatchUpdatesTo(this)
    }

    fun getTaskAt(position: Int): Task = tasks[position] // Helper for swipe-to-delete

    // Simple holder that exposes the views we need to tweak for each task
    class TaskViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val title: TextView = view.findViewById(R.id.task_title)
        val description: TextView = view.findViewById(R.id.task_description)
        val container: LinearLayout = view.findViewById(R.id.task_container)
        val previewImage: ImageView = view.findViewById(R.id.task_image_preview)
    }
}
