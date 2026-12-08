package com.edu.standalone

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
internal fun TaskDetail(
    task: Task,
    saving: Boolean,
    onBack: () -> Unit,
    onStatus: (String) -> Unit,
    onEdit: () -> Unit = {},
    onDelete: () -> Unit = {},
    backLabel: Int = R.string.all_tasks
) {
    val colors = MaterialTheme.colorScheme
    var confirmingDelete by rememberSaveable(task.id) { mutableStateOf(false) }
    Column(
        modifier = Modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        TextButton(onClick = onBack, enabled = !saving) {
            Text(stringResource(backLabel))
        }
        Text(
            task.title,
            fontSize = 28.sp,
            lineHeight = 34.sp,
            fontWeight = FontWeight.Bold
        )
        Text(stringResource(R.string.task_number, task.id), color = colors.onSurfaceVariant)
        Surface(
            color = colors.surfaceContainer,
            contentColor = colors.onSurface,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(stringResource(R.string.task_information), fontWeight = FontWeight.SemiBold)
                Text(stringResource(R.string.address), color = colors.onSurfaceVariant)
                Text(task.address)
                Text(stringResource(R.string.time), color = colors.onSurfaceVariant)
                Text(task.time)
            }
        }
        Button(
            onClick = onEdit,
            enabled = !saving,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(stringResource(R.string.edit_task))
        }
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(R.string.task_status_heading), fontWeight = FontWeight.SemiBold)
            Text(stringResource(R.string.task_status, statusLabel(task.status)))
            listOf("open", "in_progress", "done").forEach { status ->
                val alreadySelected = task.status == status || (status == "open" && task.status == "assigned")
                OutlinedButton(
                    onClick = { onStatus(status) },
                    enabled = !saving && !alreadySelected,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(statusLabel(status))
                }
            }
        }
        if (task.pending) {
            Text(stringResource(R.string.pending_changes), color = colors.primary)
        }
        task.deliveryError?.let {
            Text(stringResource(R.string.server_rejected, it), color = colors.error)
        }
        TextButton(
            onClick = { confirmingDelete = true },
            enabled = !saving,
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 16.dp)
        ) {
            Text(stringResource(R.string.delete_task), color = colors.error)
        }
    }
    if (confirmingDelete) {
        AlertDialog(
            onDismissRequest = { confirmingDelete = false },
            title = { Text(stringResource(R.string.delete_task_title)) },
            text = { Text(stringResource(R.string.delete_task_message, task.title)) },
            confirmButton = {
                TextButton(
                    enabled = !saving,
                    onClick = {
                        confirmingDelete = false
                        onDelete()
                    }
                ) {
                    Text(stringResource(R.string.delete), color = colors.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmingDelete = false }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }
}
