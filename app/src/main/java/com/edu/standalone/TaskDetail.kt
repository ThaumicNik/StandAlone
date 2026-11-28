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
import androidx.compose.material3.ButtonDefaults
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
import com.edu.standalone.ui.theme.DetailGreen
import com.edu.standalone.ui.theme.DetailInk
import com.edu.standalone.ui.theme.DetailMuted
import com.edu.standalone.ui.theme.TaskGroupBackground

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
    var confirmingDelete by rememberSaveable(task.id) { mutableStateOf(false) }
    Column(
        modifier = Modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        TextButton(onClick = onBack, enabled = !saving) {
            Text(stringResource(backLabel), color = DetailGreen)
        }
        Text(
            task.title,
            fontSize = 28.sp,
            lineHeight = 34.sp,
            fontWeight = FontWeight.Bold,
            color = DetailInk
        )
        Text(stringResource(R.string.task_number, task.id), color = DetailMuted)
        Surface(
            color = TaskGroupBackground,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(stringResource(R.string.task_information), fontWeight = FontWeight.SemiBold)
                Text(stringResource(R.string.address), color = DetailMuted)
                Text(task.address, color = DetailInk)
                Text(stringResource(R.string.time), color = DetailMuted)
                Text(task.time, color = DetailInk)
            }
        }
        Button(
            onClick = onEdit,
            enabled = !saving,
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = DetailGreen)
        ) {
            Text(stringResource(R.string.edit_task))
        }
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(R.string.task_status_heading), fontWeight = FontWeight.SemiBold)
            Text(stringResource(R.string.task_status, statusLabel(task.status)), color = DetailInk)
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
            Text(stringResource(R.string.pending_changes), color = DetailGreen)
        }
        task.deliveryError?.let {
            Text(stringResource(R.string.server_rejected, it), color = MaterialTheme.colorScheme.error)
        }
        TextButton(
            onClick = { confirmingDelete = true },
            enabled = !saving,
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 16.dp)
        ) {
            Text(stringResource(R.string.delete_task), color = MaterialTheme.colorScheme.error)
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
                    Text(stringResource(R.string.delete), color = MaterialTheme.colorScheme.error)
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
