package com.edu.standalone

import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import com.edu.standalone.ui.theme.StandAloneTheme
import com.edu.standalone.ui.theme.TaskCanvas
import org.json.JSONObject

/** Local fixtures shared by previews; no repository or background work is started. */
internal object TaskPreviewData {
    const val title = "Замена счётчика электроэнергии"
    const val address = "ул. Ленина, д. 10, кв. 24"
    const val time = "Сегодня, 10:00–12:00"
    const val syncError = "Сервер недоступен. Проверьте подключение к сети."
    const val deliveryError = "Изменение отклонено сервером."
    const val lastSync = 1_795_420_800_000L

    @Composable
    fun task(
        id: String = "1024",
        status: String = "open",
        pending: Boolean = false,
        deliveryError: String? = null,
        time: String = TaskPreviewData.time
    ): Task = Task(
        id = id,
        json = JSONObject()
            .put("title", title)
            .put("address", address)
            .put("time", time)
            .put("status", status)
            .toString(),
        pending = pending,
        deliveryError = deliveryError,
        resources = LocalContext.current.resources
    )

    @Composable
    fun state(): TaskUiState = TaskUiState(
        tasks = listOf(
            task(),
            task(id = "1025", status = "in_progress", pending = true),
            task(id = "1026", status = "done", time = "Завтра, 14:00–16:00")
        ),
        lastSync = lastSync
    )
}

@Composable
internal fun TaskPreviewTheme(content: @Composable () -> Unit) {
    StandAloneTheme(darkTheme = false, dynamicColor = false) {
        Surface(color = TaskCanvas, content = content)
    }
}
