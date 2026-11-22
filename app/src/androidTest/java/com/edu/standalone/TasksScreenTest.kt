package com.edu.standalone

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class TasksScreenTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun cachedSearchAndCardNavigationWork() {
        var selected = ""
        val tasks =
            listOf(
                Task(
                    "10245",
                    """{"title":"Обслуживание кондиционера","address":"пр. Мира, 34","time":"Сегодня, 10:00","status":"open"}""",
                    true,
                    null,
                    InstrumentationRegistry.getInstrumentation().targetContext.resources
                ),
                Task(
                    "10246",
                    """{"title":"Проверка насоса","time":"Завтра, 14:00","status":"done"}""",
                    false,
                    null,
                    InstrumentationRegistry.getInstrumentation().targetContext.resources
                )
            )
        compose.setContent {
            MaterialTheme { TasksScreen(TaskUiState(tasks = tasks), { selected = it }, {}, {}) }
        }
        compose.onNodeWithText("Сегодня").assertIsDisplayed()
        compose.onNodeWithText("Ожидает синхронизации").assertIsDisplayed()
        compose.onNodeWithContentDescription("Поиск задач").performClick()
        compose.onNodeWithText("Поиск задач").performTextInput("10245")
        compose.onNodeWithText("Проверка насоса").assertDoesNotExist()
        compose.onNodeWithText("Обслуживание кондиционера").performClick()
        compose.runOnIdle { assertEquals("10245", selected) }
        compose.onNodeWithContentDescription("Состояние синхронизации").performClick()
        compose.onNodeWithText("Синхронизация ещё не завершена").assertIsDisplayed()
    }
}
