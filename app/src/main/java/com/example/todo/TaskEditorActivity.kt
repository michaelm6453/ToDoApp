package com.example.todo

import android.Manifest
import android.app.DatePickerDialog
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.widget.ImageView
import android.widget.Toast
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.core.view.isVisible
import androidx.lifecycle.lifecycleScope
import com.example.todo.database.Task
import com.example.todo.databinding.ActivityTaskEditorBinding
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

private const val DEFAULT_TASK_COLOR = "#E0E0E0"
private const val COLOR_RED = "#FF8A80"
private const val COLOR_YELLOW = "#FFD180"
private const val COLOR_BLUE = "#80D8FF"

class TaskEditorActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_TASK_ID = "extra_task_id"
    }

    private lateinit var binding: ActivityTaskEditorBinding
    private val taskViewModel: TaskViewModel by viewModels { TaskViewModelFactory(applicationContext) }
    private val calendar = Calendar.getInstance()
    private var selectedColor: String = DEFAULT_TASK_COLOR
    private var currentTask: Task? = null
    private var currentImageUri: Uri? = null
    private var tempCameraUri: Uri? = null
    private lateinit var colorViewMap: Map<String, ImageView>
    private lateinit var defaultColorView: ImageView

    // Handles gallery/photo picker responses so we can stash the chosen URI
    private val pickImageLauncher = registerForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        uri?.let {
            val cachedUri = cacheGalleryImage(it)
            if (cachedUri != null) {
                setTaskImage(cachedUri)
            } else {
                Toast.makeText(this, R.string.image_load_error, Toast.LENGTH_SHORT).show()
            }
        }
    }

    // Handles the camera capture callback
    private val takePictureLauncher = registerForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { success ->
        if (success) {
            tempCameraUri?.let { setTaskImage(it) }
        } else {
            tempCameraUri = null
        }
    }

    // Keeps the runtime permission flow tidy for camera access
    private val cameraPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            launchCamera()
        } else {
            Toast.makeText(
                this,
                R.string.camera_permission_denied,
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityTaskEditorBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val taskId = intent.getIntExtra(EXTRA_TASK_ID, -1).takeIf { it != -1 }

        binding.screenTitle.text = if (taskId == null) {
            getString(R.string.create_task_title) // Title when creating new task
        } else {
            getString(R.string.edit_task_title) // Title when editing existing task
        }
        binding.doneButton.text = if (taskId == null) {
            getString(R.string.action_save)
        } else {
            getString(R.string.action_update)
        }

        binding.backButton.setOnClickListener { finish() }
        binding.cancelButton.setOnClickListener { finish() }
        binding.doneButton.setOnClickListener { saveTask() } // Save or update task
        binding.deleteButton.isVisible = taskId != null
        binding.deleteButton.setOnClickListener { deleteCurrentTask() } // Trash the task

        binding.deadlineInput.setOnClickListener { showDatePickerDialog() }
        binding.pickImageButton.setOnClickListener { openGallery() } // Choose from library
        binding.captureImageButton.setOnClickListener { captureImage() } // Launch camera intent
        binding.removeImageButton.setOnClickListener { clearImage() } // Drop existing photo

        setupColorSelection()

        taskId?.let { loadTask(it) }
    }

    // Wires up each color swatch and picks the default state for new tasks
    private fun setupColorSelection() {
        // Map each hex color to its ImageView for quick lookup
        colorViewMap = mapOf(
            DEFAULT_TASK_COLOR to binding.defaultColor,
            COLOR_RED to binding.redColor,
            COLOR_YELLOW to binding.yellowColor,
            COLOR_BLUE to binding.blueColor
        )
        defaultColorView = binding.defaultColor

        // Allow tapping a swatch to update the selection
        colorViewMap.forEach { (colorHex, view) ->
            view.setOnClickListener {
                selectedColor = colorHex
                updateColorSelection(view, colorViewMap.values.filter { it != view })
            }
        }

        selectedColor = DEFAULT_TASK_COLOR // Default for fresh tasks
        updateColorSelection(defaultColorView, colorViewMap.values.filter { it != defaultColorView })
    }

    // Highlights whichever color the user most recently tapped
    private fun updateColorSelection(selectedView: ImageView, otherViews: Collection<ImageView>) {
        selectedView.alpha = 1f // Highlight the active color
        otherViews.forEach { it.alpha = 0.5f } // Dim the rest
    }

    // Pulls a task from Room and fills every UI field with its data
    private fun loadTask(taskId: Int) {
        lifecycleScope.launch {
            taskViewModel.getTaskById(taskId).firstOrNull()?.let { task ->
                currentTask = task
                binding.titleInput.setText(task.title)
                binding.descriptionInput.setText(task.description)
                updateColorSelectionForColor(task.color)
                task.imageUri?.let { setTaskImage(Uri.parse(it)) } ?: clearImage() // Preload stored image
            }
        }
    }

    // Finds the matching swatch for whatever color was saved in Room
    private fun updateColorSelectionForColor(colorHex: String) {
        val selectedView = colorViewMap[colorHex]
        if (selectedView != null) {
            selectedColor = colorHex
            updateColorSelection(selectedView, colorViewMap.values.filter { it != selectedView })
        } else {
            selectedColor = DEFAULT_TASK_COLOR
            updateColorSelection(defaultColorView, colorViewMap.values.filter { it != defaultColorView })
        }
    }

    // Validates inputs and decides whether we’re inserting or updating
    private fun saveTask() {
        val title = binding.titleInput.text.toString().trim()
        val description = binding.descriptionInput.text.toString().trim()

        if (title.isEmpty()) {
            Toast.makeText(this, R.string.task_title_required, Toast.LENGTH_SHORT).show()
            return
        }

        val taskToSave = currentTask?.copy(
            title = title,
            description = description,
            color = selectedColor,
            imageUri = currentImageUri?.toString()
        ) ?: Task(
            title = title,
            description = description,
            color = selectedColor,
            imageUri = currentImageUri?.toString()
        )

        if (currentTask == null) {
            taskViewModel.addTask(taskToSave)
        } else {
            taskViewModel.updateTask(taskToSave)
        }
        finish()
    }

    // Deletes the current task and closes the screen
    private fun deleteCurrentTask() {
        currentTask?.let {
            taskViewModel.deleteTask(it)
            Toast.makeText(this, R.string.task_deleted, Toast.LENGTH_SHORT).show()
            finish()
        }
    }

    // Fires off the system picker so the user can grab an existing photo
    private fun openGallery() {
        // Photo Picker delivers a temporary URI, so we copy the file into app storage in the callback
        pickImageLauncher.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
        )
    }

    // Either asks for camera permission or moves straight into capture mode
    private fun captureImage() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
            == PackageManager.PERMISSION_GRANTED
        ) {
            launchCamera() // Permission already granted
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    // Builds the destination file/URI that the camera will write into
    private fun launchCamera() {
        val imageFile = createImageFile()
        val photoURI = FileProvider.getUriForFile(
            this,
            "${applicationContext.packageName}.fileprovider",
            imageFile
        )
        tempCameraUri = photoURI // Cache URI to reuse after capture returns
        takePictureLauncher.launch(photoURI)
    }

    // Creates (and if needed, mkdirs) our internal “task_images” stash
    private fun createImageFile(): File {
        val baseDir = getExternalFilesDir(null) ?: filesDir
        val imageDir = File(baseDir, "task_images")
        if (!imageDir.exists()) {
            imageDir.mkdirs()
        }
        return File.createTempFile("task_", ".jpg", imageDir) // Unique file each capture
    }

    // Copies a gallery URI into app-owned storage so it won’t expire on us
    private fun cacheGalleryImage(sourceUri: Uri): Uri? {
        return runCatching {
            val imageFile = createImageFile()
            contentResolver.openInputStream(sourceUri)?.use { inputStream ->
                FileOutputStream(imageFile).use { outputStream ->
                    inputStream.copyTo(outputStream)
                }
            } ?: throw IOException("Unable to open gallery image")
            FileProvider.getUriForFile(
                this,
                "${applicationContext.packageName}.fileprovider",
                imageFile
            )
        }.getOrElse {
            null
        }
    }

    // Updates the preview image and keeps the latest URI handy for saving
    private fun setTaskImage(uri: Uri) {
        try {
            currentImageUri = uri
            binding.taskImage.setImageURI(uri)
            binding.taskImage.isVisible = true
            binding.removeImageButton.isVisible = true
            tempCameraUri = null
        } catch (securityException: SecurityException) {
            Toast.makeText(this, R.string.image_permission_error, Toast.LENGTH_SHORT).show()
        }
    }

    // Clears out the preview and forgets whichever URI we were using
    private fun clearImage() {
        currentImageUri = null
        binding.taskImage.setImageDrawable(null)
        binding.taskImage.isVisible = false
        binding.removeImageButton.isVisible = false
        tempCameraUri = null
    }

    // Brings up the date picker dialog whenever the deadline row is tapped
    private fun showDatePickerDialog() {
        val datePickerDialog = DatePickerDialog(
            this,
            { _, year, month, dayOfMonth ->
                calendar.set(Calendar.YEAR, year)
                calendar.set(Calendar.MONTH, month)
                calendar.set(Calendar.DAY_OF_MONTH, dayOfMonth)
                updateDateLabel()
            },
            calendar.get(Calendar.YEAR),
            calendar.get(Calendar.MONTH),
            calendar.get(Calendar.DAY_OF_MONTH)
        )
        datePickerDialog.show()
    }

    // Formats the selected day and drops it into the read-only label
    private fun updateDateLabel() {
        val dateFormat = "yyyy-MM-dd"
        val sdf = SimpleDateFormat(dateFormat, Locale.US)
        binding.deadlineInput.text = sdf.format(calendar.time)
    }
}
