package com.taskflow.app

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class TaskFlowE2ETest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun createCompleteAndDeleteTaskFlow() {
        val taskTitle = "Recharge phone E2E"

        // 1. Tap "+" FAB to create a new task
        composeRule.onNodeWithContentDescription(
            composeRule.activity.getString(R.string.action_add_task)
        ).performClick()

        // 2. Enter title and save
        composeRule.onNodeWithText(
            composeRule.activity.getString(R.string.field_title)
        ).performTextInput(taskTitle)

        composeRule.onNodeWithText(
            composeRule.activity.getString(R.string.action_save)
        ).performClick()

        // 3. Verify task appears on list, tap to open detail
        composeRule.onNodeWithText(taskTitle).assertIsDisplayed()
        composeRule.onNodeWithText(taskTitle).performClick()

        // 4. Complete the task
        composeRule.onNodeWithText(
            composeRule.activity.getString(R.string.action_complete)
        ).performClick()

        composeRule.onNodeWithText(
            composeRule.activity.getString(R.string.status_completed)
        ).assertIsDisplayed()

        // 5. Delete the task and confirm
        composeRule.onNodeWithContentDescription(
            composeRule.activity.getString(R.string.action_delete)
        ).performClick()

        composeRule.onNodeWithText(
            composeRule.activity.getString(R.string.action_delete)
        ).performClick()
    }
}
