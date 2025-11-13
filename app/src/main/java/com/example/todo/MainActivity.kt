package com.example.todo

import android.content.Intent
import android.os.Bundle
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.widget.doOnTextChanged
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.ItemTouchHelper
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.todo.databinding.ActivityMainBinding
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private val taskViewModel: TaskViewModel by viewModels { TaskViewModelFactory(applicationContext) }
    private lateinit var taskAdapter: TaskAdapter

    // Sets up view binding, RecyclerView, search, and FAB listeners
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupRecyclerView()
        setupSearch()
        observeTasks()
        attachSwipeToDelete()

        binding.addTaskButton.setOnClickListener {
            openTaskEditor()
        }
    }

    // Prepares the list so tapping any row jumps into the editor
    private fun setupRecyclerView() {
        taskAdapter = TaskAdapter { task ->
            openTaskEditor(task.id) // Click navigates into the editor for updates
        }
        binding.taskRecyclerView.apply {
            layoutManager = LinearLayoutManager(this@MainActivity)
            adapter = taskAdapter
        }
    }

    // Pipes text changes into the ViewModel so Room filters results for us
    private fun setupSearch() {
        binding.searchBox.doOnTextChanged { text, _, _, _ ->
            taskViewModel.setSearchQuery(text?.toString().orEmpty()) // Push text to the ViewModel flow
        }
    }

    // Collects the Flow<List<Task>> so the list always reflects the DB state
    private fun observeTasks() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                taskViewModel.tasks.collect { tasks ->
                    taskAdapter.updateTasks(tasks) // Re-render list whenever Room emits a change
                }
            }
        }
    }

    // Adds swipe-to-delete with a Snackbar undo for quick fixes
    private fun attachSwipeToDelete() {
        val itemTouchHelper = ItemTouchHelper(object :
                ItemTouchHelper.SimpleCallback(0, ItemTouchHelper.LEFT or ItemTouchHelper.RIGHT) {
            override fun onMove(
                recyclerView: RecyclerView,
                viewHolder: RecyclerView.ViewHolder,
                target: RecyclerView.ViewHolder
            ): Boolean = false

            override fun onSwiped(viewHolder: RecyclerView.ViewHolder, direction: Int) {
                val task = taskAdapter.getTaskAt(viewHolder.bindingAdapterPosition)
                taskViewModel.deleteTask(task) // Immediately delete but offer undo via Snackbar
                Snackbar.make(binding.root, R.string.task_deleted, Snackbar.LENGTH_LONG)
                    .setAction(R.string.action_undo) {
                        taskViewModel.addTask(task) // Reinsert if the user taps undo
                    }
                    .show()
            }
        })
        itemTouchHelper.attachToRecyclerView(binding.taskRecyclerView)
    }

    // Launches TaskEditorActivity, optionally passing along the ID we’re editing
    private fun openTaskEditor(taskId: Int? = null) {
        val intent = Intent(this, TaskEditorActivity::class.java)
        taskId?.let { intent.putExtra(TaskEditorActivity.EXTRA_TASK_ID, it) }
        startActivity(intent) // Launch create/edit flow
    }
}
