package com.edu.standalone

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.edu.standalone.ui.theme.DetailGreen
import com.edu.standalone.ui.theme.TaskCanvas
import com.edu.standalone.ui.theme.TaskGroupBackground
import com.edu.standalone.ui.theme.TaskInk
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters
import java.util.Locale

@Composable
internal fun PlannerScreen(state: TaskUiState, onTask: (String) -> Unit, onCreate: () -> Unit) {
    val today = LocalDate.now()
    var selectedDay by rememberSaveable { mutableStateOf(today.toString()) }
    var undated by rememberSaveable { mutableStateOf(false) }
    var activeOnly by rememberSaveable { mutableStateOf(false) }
    val date = LocalDate.parse(selectedDay)
    val weekStart = date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
    val locale = Locale.getDefault()
    val dayFormat = DateTimeFormatter.ofPattern("EEE", locale)
    val dateFormat = DateTimeFormatter.ofPattern("d MMMM yyyy", locale)
    val eligible = state.tasks.filter { !activeOnly || it.status != "done" }
    val scheduled = eligible.groupBy { scheduledDate(it.time, today) }
    val agenda = scheduled[if (undated) null else date].orEmpty().sortedWith(
        compareBy<Task> { scheduledTime(it.time) ?: LocalTime.MAX }.thenBy { it.id }
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                text = stringResource(R.string.planner),
                fontSize = 32.sp,
                fontWeight = FontWeight.Bold,
                color = TaskInk
            )
            Text(stringResource(R.string.planner_hint), color = TaskInk)
        }
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                TextButton(onClick = {
                    selectedDay = date.minusWeeks(1).toString()
                    undated = false
                }) {
                    Text(stringResource(R.string.previous_week))
                }
                TextButton(onClick = {
                    selectedDay = today.toString()
                    undated = false
                }) {
                    Text(stringResource(R.string.today))
                }
                TextButton(onClick = {
                    selectedDay = date.plusWeeks(1).toString()
                    undated = false
                }) {
                    Text(stringResource(R.string.next_week))
                }
            }
            Text(
                text = date.format(DateTimeFormatter.ofPattern("LLLL yyyy", locale)),
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(bottom = 12.dp)
            )
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                repeat(7) { index ->
                    val day = weekStart.plusDays(index.toLong())
                    val selected = !undated && day == date
                    val count = scheduled[day].orEmpty().size
                    val description = stringResource(
                        R.string.planner_day_description,
                        day.format(dateFormat),
                        count
                    )
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .background(
                                if (selected) DetailGreen else TaskGroupBackground,
                                RoundedCornerShape(14.dp)
                            )
                            .selectable(selected = selected, role = Role.Tab) {
                                selectedDay = day.toString()
                                undated = false
                            }
                            .semantics { contentDescription = description }
                            .padding(vertical = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val ink = if (selected) TaskCanvas else TaskInk
                        Text(day.format(dayFormat), color = ink, fontSize = 12.sp)
                        Text(
                            day.dayOfMonth.toString(),
                            color = ink,
                            fontWeight = FontWeight.Bold,
                            fontSize = 20.sp
                        )
                        Text(count.toString(), color = ink, fontSize = 12.sp)
                    }
                }
            }
        }
        item {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = undated,
                    onClick = { undated = !undated },
                    label = { Text(stringResource(R.string.no_date)) }
                )
                FilterChip(
                    selected = activeOnly,
                    onClick = { activeOnly = !activeOnly },
                    label = { Text(stringResource(R.string.active_only)) }
                )
            }
            Text(
                text = if (undated) stringResource(R.string.no_date) else date.format(dateFormat),
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = TaskInk
            )
            Text(
                pluralStringResource(R.plurals.planner_task_count, agenda.size, agenda.size),
                color = TaskInk
            )
        }
        if (agenda.isEmpty()) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(TaskGroupBackground, RoundedCornerShape(16.dp))
                        .padding(20.dp)
                ) {
                    Text(stringResource(R.string.planner_empty), fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(8.dp))
                    Text(stringResource(R.string.planner_empty_hint))
                }
            }
        }
        items(agenda, key = { it.id }) { task ->
            TaskPanel(task = task, onClick = { onTask(task.id) })
        }
        item {
            Button(
                onClick = onCreate,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = DetailGreen)
            ) {
                Text(stringResource(R.string.new_task_action))
            }
        }
    }
}

@Preview(name = "Planner", locale = "ru", widthDp = 412, heightDp = 917)
@Composable
private fun PlannerScreenPreview() {
    TaskPreviewTheme {
        Scaffold(bottomBar = { TaskNavigation(page = "planner", onPage = {}) }) { padding ->
            Box(Modifier.padding(padding)) {
                PlannerScreen(state = TaskPreviewData.state(), onTask = {}, onCreate = {})
            }
        }
    }
}
