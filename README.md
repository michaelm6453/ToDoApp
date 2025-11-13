## ToDoApp

This project is the Lab 4 continuation of our Android to‑do app. We took the Room-based Lab 3 code and layered on full CRUD plus image attachments so it runs cleanly on newer SDKs.

### What it contains

- Home screen with RecyclerView list, live search, swipe-to-delete, and undo.
- Unified Task Editor for creating or updating a task with title, description, color swatches, optional deadline label, and an image preview.
- Room database + DAO + repository + ViewModel powered by Kotlin coroutines/Flow.
- Gallery picker and camera capture that store URIs in app-private storage via FileProvider, so edited tasks can reopen their images later.

### Tech stack

- Kotlin, Coroutines, Flow, ViewModel + Lifecycle
- Room, RecyclerView, CardView, Material Components
- Android Gradle Plugin 8.x, Kotlin 2.x, JDK 17 targets

### Project layout

```
app/
 ├─ src/main/java/com/example/todo/
 │   ├─ database/     // Task entity, DAO, Room database
 │   ├─ TaskRepository.kt, TaskViewModel.kt, TaskViewModelFactory.kt
 │   ├─ MainActivity.kt         // Home list + search + swipe delete
 │   └─ TaskEditorActivity.kt   // Create/edit screen with gallery + camera logic
 ├─ src/main/res/
 │   ├─ layout/ (activity_main, activity_task_editor, task_item, etc.)
 │   ├─ drawable/ + font/
 │   └─ xml/file_paths.xml      // FileProvider paths for captured images
 └─ build.gradle(.kts) + gradle/libs.versions.toml
```

### Running the app

1. Open the project in Android Studio.
2. Let Gradle sync; it pulls AGP 8.13.1, Kotlin 2.0.21, Room 2.6.1, etc.
3. Use an emulator or real device (API 30+). Grant camera permission when prompted.
4. Add tasks via the floating action button, tap any card to edit, swipe to delete, or tap undo.
5. To test camera capture on the emulator, open Extended Controls → Camera to feed a virtual scene. For gallery tests, drag any JPG/PNG onto the emulator so it appears in the picker.

### Notes

- Gallery images are copied into `files/task_images/` so the app keeps read access; camera captures already land there. You can inspect the database via Android Studio’s App Inspection tool.
