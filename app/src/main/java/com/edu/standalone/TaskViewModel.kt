package com.edu.standalone

import android.app.Application
import android.content.res.Resources
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.edu.standalone.sync.DeliveryStatus
import com.edu.standalone.sync.local.LocalStore
import com.edu.standalone.sync.local.SyncClient
import java.util.UUID
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject

internal data class Task(
    val id: String,
    val json: String,
    val pending: Boolean,
    val deliveryError: String?,
    private val resources: Resources
) {
    private val data = JSONObject(json)
    val title = data.optString("title").ifBlank { resources.getString(R.string.untitled) }
    val address =
        data.optString("address").ifBlank { resources.getString(R.string.missing_address) }
    val time = data.optString("time").ifBlank { resources.getString(R.string.missing_time) }
    val status = data.optString("status", "open")
}

internal data class TaskUiState(
    val tasks: List<Task> = emptyList(),
    val error: String? = null,
    val lastSync: Long = 0,
    val syncError: String? = null,
    val saving: Boolean = false,
    val creating: Boolean = false,
    val editingId: String? = null,
    val title: String = "",
    val address: String = "",
    val time: String = ""
)

/** Owns asynchronous operations; drafts survive recreation and saved-state restoration. */
class TaskViewModel(application: Application, private val saved: SavedStateHandle) :
    AndroidViewModel(application) {
    private var activeEndpoint =
        runCatching {
                EndpointIdentity.normalize(
                    application
                        .getSharedPreferences("sync", Application.MODE_PRIVATE)
                        .getString("endpoint", EndpointIdentity.DEFAULT)!!
                )
            }
            .getOrDefault(EndpointIdentity.DEFAULT)

    private fun endpointKey(field: String) = "draft:${EndpointIdentity.key(activeEndpoint)}:$field"

    private fun draftKey(field: String): String {
        val editingId = saved.get<String>(endpointKey("editingId"))
        return if (editingId == null) endpointKey(field) else endpointKey("edit:$editingId:$field")
    }

    private fun restoredDraft() = TaskUiState(
        creating = saved[endpointKey("creating")] ?: false,
        editingId = saved[endpointKey("editingId")],
        title = saved[draftKey("title")] ?: "",
        address = saved[draftKey("address")] ?: "",
        time = saved[draftKey("time")] ?: ""
    )

    private val mutableState =
        MutableStateFlow(restoredDraft())
    internal val state = mutableState.asStateFlow()
    private val context
        get() = getApplication<Application>()

    private var refreshJob: Job? = null

    internal fun editDraft(title: String, address: String, time: String) {
        saved[draftKey("title")] = title
        saved[draftKey("address")] = address
        saved[draftKey("time")] = time
        mutableState.update { it.copy(title = title, address = address, time = time) }
    }

    internal fun createTask() {
        if (state.value.saving) return
        saved.remove<String>(endpointKey("editingId"))
        saved[endpointKey("creating")] = true
        val draft = restoredDraft()
        mutableState.update {
            it.copy(
                creating = true,
                editingId = null,
                title = draft.title,
                address = draft.address,
                time = draft.time,
                error = null
            )
        }
    }

    internal fun editTask(task: Task) {
        if (state.value.saving) return
        saved[endpointKey("creating")] = false
        saved[endpointKey("editingId")] = task.id
        // An unfinished edit is separate from the new-task draft and other task edits.
        if (saved.get<String>(draftKey("base")) == null) {
            val data = JSONObject(task.json)
            saved[draftKey("base")] = task.json
            editDraft(data.optString("title"), data.optString("address"), data.optString("time"))
        }
        val draft = restoredDraft()
        mutableState.update {
            it.copy(
                creating = false,
                editingId = task.id,
                title = draft.title,
                address = draft.address,
                time = draft.time,
                error = null
            )
        }
    }

    internal fun closeEditor() {
        if (state.value.saving) return
        saved[endpointKey("creating")] = false
        saved.remove<String>(endpointKey("editingId"))
        mutableState.update { it.copy(creating = false, editingId = null, error = null) }
    }

    internal fun refresh() {
        if (refreshJob?.isActive == true) return
        val endpoint = activeEndpoint
        refreshJob =
            viewModelScope.launch {
                try {
                    val snapshot =
                        withContext(Dispatchers.IO) {
                            val session = SyncRepository.session(context)
                            val tasks = session.access(::readTasks)
                            val prefs =
                                context.getSharedPreferences("sync", Application.MODE_PRIVATE)
                            Triple(
                                tasks,
                                prefs.getLong("lastSync:${session.key}", 0),
                                prefs.getString("syncError:${session.key}", null)
                            )
                        }
                    if (endpoint == activeEndpoint)
                        mutableState.update {
                            it.copy(
                                tasks = snapshot.first,
                                lastSync = snapshot.second,
                                syncError = snapshot.third
                            )
                        }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    mutableState.update {
                        it.copy(error = context.getString(R.string.read_failed, e.message))
                    }
                }
            }
    }

    internal fun saveDraft() {
        val draft = state.value
        if (draft.saving || draft.title.isBlank()) return
        // Persist the ID before the write. Retrying after an interrupted callback
        // replaces this task rather than creating a second task.
        val id = draft.editingId
            ?: saved.get<String>(draftKey("id"))
                ?: UUID.randomUUID().toString().also { saved[draftKey("id")] = it }
        val original = draft.editingId?.let { saved.get<String>(draftKey("base")) }
        save {
            SyncRepository.session(context).access { _, client ->
                if (draft.editingId == null) {
                    client.set(
                        "task:$id",
                        JSONObject()
                            .put("title", draft.title.trim())
                            .put("address", draft.address.trim())
                            .put("time", draft.time.trim())
                            .put("status", "open")
                            .toString()
                    )
                } else {
                    updateTask(
                        client = client,
                        id = id,
                        original = requireNotNull(original),
                        title = draft.title,
                        address = draft.address,
                        time = draft.time,
                        missingTaskMessage = context.getString(R.string.task_deleted)
                    )
                }
            }
        }
    }

    internal fun setStatus(id: String, status: String) =
        save(closeDraft = false) {
            SyncRepository.session(context).access { _, client ->
                val latest =
                    requireNotNull(client.get("task:$id")) {
                        context.getString(R.string.task_deleted)
                    }
                client.set("task:$id", JSONObject(latest).put("status", status).toString())
            }
        }

    internal fun deleteTask(id: String, onDeleted: () -> Unit) {
        save(closeDraft = false, onSuccess = onDeleted) {
            SyncRepository.session(context).access { _, client -> client.del("task:$id") }
        }
    }

    private fun save(
        closeDraft: Boolean = true,
        onSuccess: () -> Unit = {},
        action: () -> Unit
    ) {
        if (state.value.saving) return
        mutableState.update { it.copy(saving = true, error = null) }
        viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) { action() }
                // Wait out any older refresh before publishing the post-write snapshot.
                refreshJob?.join()
                val tasks = withContext(Dispatchers.IO) {
                    SyncRepository.session(context).access(::readTasks)
                }
                if (closeDraft) clearDraft()
                mutableState.update {
                    it.copy(
                        tasks = tasks,
                        saving = false,
                        error = null,
                        creating = if (closeDraft) false else it.creating,
                        editingId = if (closeDraft) null else it.editingId
                    )
                }
                onSuccess()
                SyncRepository.schedule(context)
                refresh()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                mutableState.update {
                    it.copy(
                        saving = false,
                        error = context.getString(R.string.save_failed, e.message)
                    )
                }
            }
        }
    }

    private fun clearDraft() {
        listOf("title", "address", "time", "base", "id").forEach { field ->
            saved.remove<String>(draftKey(field))
        }
        saved[endpointKey("creating")] = false
        saved.remove<String>(endpointKey("editingId"))
        mutableState.update { it.copy(title = "", address = "", time = "") }
    }

    internal fun selectEndpoint(value: String) {
        if (state.value.saving) return
        mutableState.update { it.copy(saving = true) }
        viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) { SyncRepository.selectEndpoint(context, value) }
                activeEndpoint = EndpointIdentity.normalize(value)
                mutableState.update {
                    restoredDraft()
                }
                refreshJob?.join()
                refresh()
                SyncRepository.syncNow(context)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                mutableState.update {
                    it.copy(
                        saving = false,
                        error =
                            if (e is EndpointValidationException)
                                context.getString(e.messageResource)
                            else e.message ?: context.getString(R.string.invalid_endpoint)
                    )
                }
            }
        }
    }

    private fun readTasks(local: LocalStore, client: SyncClient): List<Task> {
        val operations = local.getOperations()
        val last = operations.associateBy { it.entityId }
        val pending = local.getPendingOperations(client.clientId).map { it.entityId }.toSet()
        return local
            .getEntityIds()
            .filter { it.startsWith("task:") }
            .mapNotNull { id ->
                val delivery = last[id]?.let { local.getDelivery(it.operationId) }
                val rejected = delivery?.takeIf { it.status == DeliveryStatus.REJECTED }?.lastError
                local.get(id)?.let { payload ->
                    runCatching {
                            Task(
                                id.removePrefix("task:"),
                                payload,
                                id in pending,
                                rejected,
                                context.resources
                            )
                        }
                        .getOrNull()
                }
            }
            .sortedBy { it.id }
    }
}
