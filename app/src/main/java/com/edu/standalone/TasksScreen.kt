package com.edu.standalone

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.edu.standalone.ui.theme.TaskAssignedBackground
import com.edu.standalone.ui.theme.TaskAssignedInk
import com.edu.standalone.ui.theme.TaskCanvas
import com.edu.standalone.ui.theme.TaskDoneBackground
import com.edu.standalone.ui.theme.TaskGreen
import com.edu.standalone.ui.theme.TaskGroupBackground
import com.edu.standalone.ui.theme.TaskInk
import com.edu.standalone.ui.theme.TaskOutline
import com.edu.standalone.ui.theme.TaskProgressBackground
import com.edu.standalone.ui.theme.TaskProgressInk
import com.edu.standalone.ui.theme.TaskRejectedBackground
import com.edu.standalone.ui.theme.TaskRejectedInk
import java.text.DateFormat
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Date
import java.util.Locale

@Composable
private fun DesignIcon(resource: Int, size: Dp, description: String? = null, tint: Color? = null) {
    Image(
        painterResource(resource),
        description,
        Modifier.size(size),
        colorFilter = tint?.let { ColorFilter.tint(it) }
    )
}

/** Uses explicit dates only: a time without a date must not be advertised as today's task. */
internal fun taskDay(time: String, today: LocalDate = LocalDate.now()): String {
    val value = time.trim()
    if (value.startsWith("Сегодня", true)) return "Сегодня"
    if (value.startsWith("Завтра", true)) return "Завтра"
    val token =
        Regex("^(\\d{4}-\\d{2}-\\d{2}|\\d{2}\\.\\d{2}\\.\\d{4})(?:\\b|T)")
            .find(value)
            ?.groupValues
            ?.get(1)
    val date =
        token?.let {
            runCatching {
                    LocalDate.parse(
                        it,
                        if (it.contains('.')) DateTimeFormatter.ofPattern("dd.MM.uuuu")
                        else DateTimeFormatter.ISO_LOCAL_DATE
                    )
                }
                .getOrNull()
        } ?: return "Без даты"
    return when (date) {
        today -> "Сегодня"
        today.plusDays(1) -> "Завтра"
        else -> date.format(DateTimeFormatter.ofPattern("d MMMM", Locale.forLanguageTag("ru")))
    }
}

@Composable
internal fun TasksScreen(
    state: TaskUiState,
    onTask: (String) -> Unit,
    onCreate: () -> Unit,
    onSync: () -> Unit
) {
    var searching by rememberSaveable { mutableStateOf(false) }
    var query by rememberSaveable { mutableStateOf("") }
    var showSync by rememberSaveable { mutableStateOf(false) }
    val visible =
        state.tasks.filter {
            it.title.contains(query, true) ||
                it.address.contains(query, true) ||
                it.id.contains(query, true)
        }
    val groups = visible.groupBy { taskDay(it.time) }

    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(start = 29.dp, end = 29.dp, top = 16.dp, bottom = 16.dp)
                .heightIn(min = 67.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                stringResource(R.string.tasks),
                Modifier.weight(1f),
                color = Color.Black,
                fontSize = 36.sp,
                fontWeight = FontWeight.Bold
            )
            Surface(
                onClick = { showSync = true },
                modifier = Modifier.size(48.dp),
                shape = RoundedCornerShape(15.dp),
                color = TaskCanvas,
                border = BorderStroke(1.dp, TaskOutline)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    DesignIcon(
                        if (state.syncError != null) R.drawable.figma_sync_error
                        else R.drawable.figma_sync_good,
                        33.dp,
                        if (state.syncError != null) stringResource(R.string.sync_error_description)
                        else stringResource(R.string.sync_state_description),
                        if (state.syncError == null && state.lastSync == 0L) TaskOutline else null
                    )
                }
            }
            Surface(
                onClick = {
                    searching = !searching
                    if (!searching) query = ""
                },
                modifier = Modifier.size(48.dp),
                shape = RoundedCornerShape(15.dp),
                color = TaskCanvas,
                border = BorderStroke(1.dp, TaskOutline)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    DesignIcon(
                        R.drawable.figma_search,
                        33.dp,
                        stringResource(R.string.search_tasks)
                    )
                }
            }
        }
        if (searching)
            OutlinedTextField(
                query,
                { query = it },
                Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 16.dp),
                label = { Text(stringResource(R.string.search_tasks)) },
                singleLine = true
            )
        LazyColumn(
            Modifier.weight(1f),
            contentPadding = PaddingValues(start = 12.dp, end = 12.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (visible.isEmpty())
                item {
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .background(TaskGroupBackground, RoundedCornerShape(13.dp))
                            .padding(20.dp)
                    ) {
                        Text(
                            if (query.isBlank()) stringResource(R.string.no_tasks)
                            else stringResource(R.string.no_results),
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(12.dp))
                        Text(
                            if (query.isBlank()) stringResource(R.string.no_tasks_hint)
                            else stringResource(R.string.search_hint),
                            color = TaskOutline
                        )
                        TextButton(onClick = onSync) {
                            Text(stringResource(R.string.synchronize), color = TaskGreen)
                        }
                    }
                }
            groups.forEach { (day, tasks) ->
                item(key = day) {
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .background(TaskGroupBackground, RoundedCornerShape(13.dp))
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            when (day) {
                                "Сегодня" -> stringResource(R.string.today)
                                "Завтра" -> stringResource(R.string.tomorrow)
                                "Без даты" -> stringResource(R.string.no_date)
                                else -> day
                            },
                            Modifier.padding(horizontal = 7.dp),
                            fontSize = 32.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.Black
                        )
                        tasks.forEach { task ->
                            key(task.id) { TaskPanel(task) { onTask(task.id) } }
                        }
                    }
                }
            }
            item {
                TextButton(onClick = onCreate, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.new_task_action), color = TaskGreen)
                }
            }
        }
    }
    if (showSync) SyncStatusDialog(state, onSync, onDismiss = { showSync = false })
}

@Composable
private fun TaskPanel(task: Task, onClick: () -> Unit) {
    val (pill, ink) =
        when {
            task.deliveryError != null -> TaskRejectedBackground to TaskRejectedInk
            task.status == "done" -> TaskDoneBackground to TaskGreen
            task.status == "in_progress" -> TaskProgressBackground to TaskProgressInk
            else -> TaskAssignedBackground to TaskAssignedInk
        }
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(13.dp),
        color = TaskCanvas,
        border = BorderStroke(1.dp, TaskOutline)
    ) {
        Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    stringResource(R.string.task_number, task.id),
                    Modifier.weight(1f),
                    fontSize = 14.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = Color.Black
                )
                Surface(
                    shape = RoundedCornerShape(100),
                    color = pill,
                    modifier = Modifier.widthIn(min = 140.dp)
                ) {
                    Text(
                        if (task.deliveryError != null) stringResource(R.string.rejected)
                        else statusLabel(task.status),
                        Modifier.padding(horizontal = 18.dp, vertical = 6.dp),
                        color = ink,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        task.title,
                        fontSize = 20.sp,
                        lineHeight = 24.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.Black
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        DesignIcon(R.drawable.figma_location, 24.dp)
                        Text(task.address, fontSize = 14.sp, color = Color.Black)
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        DesignIcon(R.drawable.figma_clock, 24.dp)
                        Text(task.time, fontSize = 14.sp, color = Color.Black)
                    }
                }
                DesignIcon(R.drawable.figma_chevron, 40.dp)
            }
            if (task.pending)
                Text(stringResource(R.string.pending_sync), color = TaskGreen, fontSize = 12.sp)
            task.deliveryError?.let { Text(it, color = TaskRejectedInk, fontSize = 12.sp) }
        }
    }
}

@Composable
internal fun TaskNavigation(page: String, onPage: (String) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .background(TaskCanvas)
            .navigationBarsPadding()
            .height(64.dp)
    ) {
        listOf(
                Triple("tasks", stringResource(R.string.tasks), R.drawable.figma_tasks),
                Triple("planner", stringResource(R.string.planner), R.drawable.figma_location),
                Triple("profile", stringResource(R.string.profile), R.drawable.figma_account)
            )
            .forEach { (key, label, icon) ->
                // Planner is a future screen; keep its design slot without routing to a fake page.
                Column(
                    Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clickable(enabled = key != "planner") { onPage(key) }
                        .padding(vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Box(Modifier.height(32.dp), contentAlignment = Alignment.Center) {
                        DesignIcon(icon, 24.dp)
                    }
                    Text(
                        label,
                        fontSize = 12.sp,
                        lineHeight = 16.sp,
                        color = if (page == key) TaskGreen else TaskInk,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
    }
}

@Composable
private fun SyncStatusDialog(state: TaskUiState, onSync: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.synchronization)) },
        text = {
            Text(
                state.syncError
                    ?: if (state.lastSync == 0L) stringResource(R.string.sync_not_completed)
                    else
                        stringResource(
                            R.string.synced_at,
                            DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT)
                                .format(Date(state.lastSync))
                        )
            )
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onSync()
                    onDismiss()
                }
            ) {
                Text(stringResource(R.string.synchronize))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.close)) } }
    )
}
