package com.taskflow.app.ui.screens.taskedit

import androidx.lifecycle.SavedStateHandle
import com.taskflow.app.data.local.SettingsDataStore
import com.taskflow.app.data.local.UserSettings
import com.taskflow.app.domain.model.TaskPriority
import com.taskflow.app.domain.repository.TaskRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class TaskEditViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var repository: TaskRepository
    private lateinit var settingsDataStore: SettingsDataStore

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        repository = mockk(relaxed = true)
        settingsDataStore = mockk()
        every { settingsDataStore.settings } returns flowOf(UserSettings())
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `saveTask with blank title sets titleError`() = runTest {
        val viewModel = TaskEditViewModel(SavedStateHandle(), repository, settingsDataStore)
        var savedCalled = false

        viewModel.saveTask { savedCalled = true }

        assertTrue(viewModel.uiState.value.titleError)
        assertEquals(false, savedCalled)
    }

    @Test
    fun `saveTask with valid title creates task and invokes callback`() = runTest {
        coEvery { repository.createTask(any()) } returns 55L
        val viewModel = TaskEditViewModel(SavedStateHandle(), repository, settingsDataStore)
        var createdId = -1L

        viewModel.onTitleChange("Recharge phone")
        viewModel.onPriorityChange(TaskPriority.HIGH)
        viewModel.saveTask { createdId = it }
        advanceUntilIdle()

        assertEquals(55L, createdId)
        coVerify { repository.createTask(match { it.title == "Recharge phone" && it.priority == TaskPriority.HIGH }) }
    }
}
