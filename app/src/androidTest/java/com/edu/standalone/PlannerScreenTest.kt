package com.edu.standalone

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class PlannerScreenTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun agendaFiltersUndatedTasksAndOpensSelectedTask() {
        val resources = InstrumentationRegistry.getInstrumentation().targetContext.resources
        val tasks = listOf(
            Task("1", """{"title":"Сегодняшняя","time":"Сегодня, 09:00"}""", true, null, resources),
            Task("2", """{"title":"Готовая","time":"Сегодня, 10:00","status":"done"}""", false, null, resources),
            Task("3", """{"title":"Без расписания","time":"12:00"}""", false, null, resources)
        )
        var selected = ""
        compose.setContent {
            MaterialTheme {
                PlannerScreen(TaskUiState(tasks = tasks), onTask = { selected = it }, onCreate = {})
            }
        }
        compose.onNodeWithText("Сегодняшняя").assertIsDisplayed()
        compose.onNodeWithText("Без расписания").assertDoesNotExist()
        compose.onNodeWithText("Только активные").performClick()
        compose.onNodeWithText("Готовая").assertDoesNotExist()
        compose.onNodeWithText("Сегодняшняя").performClick()
        compose.runOnIdle { assertEquals("1", selected) }
        compose.onNodeWithText("Без даты").performClick()
        compose.onNodeWithText("Без расписания").assertIsDisplayed()
        compose.onNodeWithText("Сегодняшняя").assertDoesNotExist()
    }

    @Test
    fun plannerNavigationIsEnabledAndSelected() {
        var page = ""
        compose.setContent {
            MaterialTheme { TaskNavigation(page = "planner", onPage = { page = it }) }
        }
        compose.onNodeWithText("Планировщик").assertIsSelected().performClick()
        compose.runOnIdle { assertEquals("planner", page) }
    }
}
