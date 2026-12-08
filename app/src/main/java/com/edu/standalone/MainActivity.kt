package com.edu.standalone

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.repeatOnLifecycle
import com.edu.standalone.ui.theme.StandAloneTheme
import kotlinx.coroutines.delay

@Composable
internal fun statusLabel(value: String) =
    when (value) {
        "open",
        "assigned" -> stringResource(R.string.assigned)
        "in_progress" -> stringResource(R.string.in_a_progress)
        "done" -> stringResource(R.string.done)
        else -> value
    }

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val prefs = getSharedPreferences("sync", MODE_PRIVATE)
        val model = ViewModelProvider(this)[TaskViewModel::class.java]
        SyncRepository.schedule(applicationContext)
        setContent {
            val darkTheme = isSystemInDarkTheme()
            SideEffect {
                WindowCompat.getInsetsController(window, window.decorView).apply {
                    isAppearanceLightStatusBars = !darkTheme
                    isAppearanceLightNavigationBars = !darkTheme
                }
            }
            StandAloneTheme(darkTheme = darkTheme) {
                val colors = MaterialTheme.colorScheme
                val state by model.state.collectAsState()
                val tasks = state.tasks
                val error = state.error
                var selected by rememberSaveable { mutableStateOf<String?>(null) }
                var page by rememberSaveable { mutableStateOf("tasks") }
                val pageState = rememberSaveableStateHolder()
                var endpoint by rememberSaveable {
                    mutableStateOf(prefs.getString("endpoint", EndpointIdentity.DEFAULT)!!)
                }
                val editorOpen = state.creating || state.editingId != null
                LaunchedEffect(model) {
                    lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
                        while (true) {
                            model.refresh()
                            delay(3000)
                        }
                    }
                }
                val current = tasks.firstOrNull { it.id == selected }
                val showingTasks = page != "profile" && selected == null && !editorOpen
                val pageColor = if (showingTasks) colors.background else colors.surface
                BackHandler(enabled = selected != null || editorOpen || page != "tasks") {
                    when {
                        editorOpen -> model.closeEditor()
                        selected != null -> selected = null
                        else -> page = "tasks"
                    }
                }
                Scaffold(
                    containerColor = pageColor,
                    contentColor = if (showingTasks) colors.onBackground else colors.onSurface,
                    bottomBar = {
                        if (selected == null && !editorOpen) TaskNavigation(page) { page = it }
                    }
                ) { padding ->
                    Column(
                        Modifier
                            .fillMaxSize()
                            .padding(padding)
                            .padding(horizontal = if (showingTasks) 0.dp else 20.dp)
                    ) {
                        when {
                            editorOpen ->
                                TaskEditor(
                                    state,
                                    model::closeEditor,
                                    model::editDraft,
                                    model::saveDraft
                                )
                            current != null ->
                                TaskDetail(
                                    current,
                                    state.saving,
                                    onBack = { selected = null },
                                    onStatus = { status -> model.setStatus(current.id, status) },
                                    onEdit = { model.editTask(current) },
                                    onDelete = { model.deleteTask(current.id) { selected = null } },
                                    backLabel = if (page == "planner") {
                                        R.string.back_to_planner
                                    } else {
                                        R.string.all_tasks
                                    }
                                )
                            page == "planner" ->
                                pageState.SaveableStateProvider("planner") {
                                    PlannerScreen(
                                        state = state,
                                        onTask = { selected = it },
                                        onCreate = model::createTask
                                    )
                                }
                            page == "profile" -> {
                                ProfileScreen(
                                    endpoint = endpoint,
                                    saving = state.saving,
                                    onEndpoint = { endpoint = it },
                                    onSave = {
                                        selected = null
                                        model.selectEndpoint(endpoint)
                                    }
                                )
                            }
                            else ->
                                TasksScreen(
                                    state = state,
                                    onTask = { selected = it },
                                    onCreate = model::createTask,
                                    onSync = { SyncRepository.syncNow(applicationContext) }
                                )
                        }
                        error?.takeIf { !editorOpen }?.let {
                            Text(
                                it,
                                color = colors.error,
                                modifier = Modifier.padding(vertical = 8.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun TaskEditor(
    state: TaskUiState,
    onBack: () -> Unit,
    onEdit: (String, String, String) -> Unit,
    onSave: () -> Unit
) {
    Column(Modifier.verticalScroll(rememberScrollState())) {
        TextButton(onClick = onBack, enabled = !state.saving) {
            Text(stringResource(R.string.back))
        }
        Text(
            stringResource(if (state.editingId == null) R.string.new_request else R.string.edit_task),
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.height(16.dp))
        OutlinedTextField(
            state.title,
            { onEdit(it, state.address, state.time) },
            Modifier.fillMaxWidth(),
            enabled = !state.saving,
            label = { Text(stringResource(R.string.title)) }
        )
        OutlinedTextField(
            state.address,
            { onEdit(state.title, it, state.time) },
            Modifier.fillMaxWidth(),
            enabled = !state.saving,
            label = { Text(stringResource(R.string.address)) }
        )
        OutlinedTextField(
            state.time,
            { onEdit(state.title, state.address, it) },
            Modifier.fillMaxWidth(),
            enabled = !state.saving,
            label = { Text(stringResource(R.string.time)) }
        )
        SchedulePicker(
            value = state.time,
            enabled = !state.saving,
            onChange = { onEdit(state.title, state.address, it) }
        )
        state.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        Spacer(Modifier.height(16.dp))
        Button(
            onClick = onSave,
            enabled = !state.saving && state.title.isNotBlank()
        ) {
            Text(
                if (state.saving) stringResource(R.string.saving) else stringResource(R.string.save)
            )
        }
    }
}

@Composable
private fun ProfileScreen(
    endpoint: String,
    saving: Boolean,
    onEndpoint: (String) -> Unit,
    onSave: () -> Unit
) {
    Spacer(Modifier.height(24.dp))
    Text(
        stringResource(R.string.profile),
        fontSize = 32.sp,
        fontWeight = FontWeight.Bold
    )
    Spacer(Modifier.height(24.dp))
    Text(stringResource(R.string.server_connection), fontWeight = FontWeight.SemiBold)
    Spacer(Modifier.height(12.dp))
    OutlinedTextField(
        endpoint,
        onEndpoint,
        Modifier.fillMaxWidth(),
        label = { Text(stringResource(R.string.server_address)) },
        singleLine = true
    )
    Spacer(Modifier.height(12.dp))
    Button(
        enabled = !saving,
        onClick = onSave
    ) {
        Text(stringResource(R.string.save_and_sync))
    }
    Spacer(Modifier.height(16.dp))
    Text(stringResource(R.string.emulator_hint), color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Preview(name = "Task details", locale = "ru", widthDp = 412, heightDp = 917)
@Composable
private fun TaskDetailPreview() {
    TaskPreviewTheme {
        Column(
            Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.surface)
                .padding(horizontal = 20.dp)
        ) {
            TaskDetail(
                task = TaskPreviewData.task(),
                saving = false,
                onBack = {},
                onStatus = {}
            )
        }
    }
}

@Preview(name = "Task details - rejected", locale = "ru", widthDp = 412, heightDp = 917)
@Composable
private fun RejectedTaskDetailPreview() {
    TaskPreviewTheme {
        Column(
            Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.surface)
                .padding(horizontal = 20.dp)
        ) {
            TaskDetail(
                task = TaskPreviewData.task(deliveryError = TaskPreviewData.deliveryError),
                saving = false,
                onBack = {},
                onStatus = {}
            )
        }
    }
}

@Preview(name = "New task - empty", locale = "ru", widthDp = 412, heightDp = 917)
@Composable
private fun EmptyTaskEditorPreview() {
    TaskPreviewTheme {
        Column(
            Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.surface)
                .padding(horizontal = 20.dp)
        ) {
            TaskEditor(
                state = TaskUiState(creating = true),
                onBack = {},
                onEdit = { _, _, _ -> },
                onSave = {}
            )
        }
    }
}

@Preview(name = "New task - draft", locale = "ru", widthDp = 412, heightDp = 917)
@Composable
private fun TaskEditorPreview() {
    TaskPreviewTheme {
        Column(
            Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.surface)
                .padding(horizontal = 20.dp)
        ) {
            TaskEditor(
                state = TaskUiState(
                    creating = true,
                    title = TaskPreviewData.title,
                    address = TaskPreviewData.address,
                    time = TaskPreviewData.time
                ),
                onBack = {},
                onEdit = { _, _, _ -> },
                onSave = {}
            )
        }
    }
}

@Preview(name = "Edit task", locale = "ru", widthDp = 412, heightDp = 917)
@Composable
private fun EditTaskPreview() {
    TaskPreviewTheme {
        Column(
            Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.surface)
                .padding(horizontal = 20.dp)
        ) {
            TaskEditor(
                state = TaskUiState(
                    editingId = "1024",
                    title = TaskPreviewData.title,
                    address = TaskPreviewData.address,
                    time = "2026-11-26 10:00"
                ),
                onBack = {},
                onEdit = { _, _, _ -> },
                onSave = {}
            )
        }
    }
}

@Preview(name = "Profile", locale = "ru", widthDp = 412, heightDp = 917)
@Composable
private fun ProfileScreenPreview() {
    TaskPreviewTheme {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.surface,
            bottomBar = { TaskNavigation(page = "profile", onPage = {}) }
        ) { padding ->
            Column(
                Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(horizontal = 20.dp)
            ) {
                ProfileScreen(
                    endpoint = EndpointIdentity.DEFAULT,
                    saving = false,
                    onEndpoint = {},
                    onSave = {}
                )
            }
        }
    }
}
