package com.edu.standalone

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.text.format.DateFormat
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import java.time.LocalDate
import java.time.LocalTime

@Composable
internal fun SchedulePicker(value: String, enabled: Boolean, onChange: (String) -> Unit) {
    val context = LocalContext.current
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        TextButton(
            enabled = enabled,
            onClick = {
                val date = scheduledDate(value) ?: LocalDate.now()
                DatePickerDialog(
                    context,
                    { _, year, month, day ->
                        onChange(
                            scheduleValue(
                                date = LocalDate.of(year, month + 1, day),
                                time = scheduledTime(value)
                            )
                        )
                    },
                    date.year,
                    date.monthValue - 1,
                    date.dayOfMonth
                ).show()
            }
        ) {
            Text(stringResource(R.string.choose_date))
        }
        TextButton(
            enabled = enabled,
            onClick = {
                val time = scheduledTime(value) ?: LocalTime.of(9, 0)
                TimePickerDialog(
                    context,
                    { _, hour, minute ->
                        onChange(
                            scheduleValue(
                                date = scheduledDate(value),
                                time = LocalTime.of(hour, minute)
                            )
                        )
                    },
                    time.hour,
                    time.minute,
                    DateFormat.is24HourFormat(context)
                ).show()
            }
        ) {
            Text(stringResource(R.string.choose_time))
        }
        if (value.isNotBlank()) {
            TextButton(enabled = enabled, onClick = { onChange("") }) {
                Text(stringResource(R.string.clear_schedule))
            }
        }
    }
}
