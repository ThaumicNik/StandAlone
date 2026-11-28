package com.edu.standalone

import androidx.compose.foundation.layout.Column
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class TaskActionsScreenTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun deleteRequiresConfirmationAndCancelLeavesTaskAlone() {
        var edits = 0
        var deletes = 0
        compose.setContent {
            TaskPreviewTheme {
                Column {
                    TaskDetail(
                        task = TaskPreviewData.task(),
                        saving = false,
                        onBack = {},
                        onStatus = {},
                        onEdit = { edits++ },
                        onDelete = { deletes++ }
                    )
                }
            }
        }
        compose.onNodeWithText("Редактировать заявку").performScrollTo().performClick()
        compose.runOnIdle { assertEquals(1, edits) }
        compose.onNodeWithText("Удалить заявку").performScrollTo().performClick()
        compose.runOnIdle { assertEquals(0, deletes) }
        compose.onNodeWithText("Отмена").performClick()
        compose.onNodeWithText("Удалить заявку?").assertDoesNotExist()
        compose.onNodeWithText("Удалить заявку").performClick()
        compose.onNodeWithText("Удалить").performClick()
        compose.runOnIdle { assertEquals(1, deletes) }
    }
}
