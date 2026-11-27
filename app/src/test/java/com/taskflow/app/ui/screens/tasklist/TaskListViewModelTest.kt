package com.taskflow.app.ui.screens.tasklist

import app.cash.turbine.test
import com.taskflow.app.domain.model.SortOption
import com.taskflow.app.domain.model.Task
import com.taskflow.app.domain.model.TaskFilter
import com.taskflow.app.domain.model.TaskPriority
import com.taskflow.app.domain.model.TaskStatus
import com.taskflow.app.domain.repository.TaskRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class TaskListViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var repository: TaskRepository
    private lateinit var tasksFlow: MutableStateFlow<List<Task>>
    private lateinit var viewModel: TaskListViewModel

    private val now = System.currentTimeMillis()
    private val sampleTasks = listOf(
        Task(id = 1L, title = "Recharge phone", status = TaskStatus.PENDING, priority = TaskPriority.HIGH, dueDateTime = now + 100_000L, createdAt = 100L),
        Task(id = 2L, title = "Fill form", status = TaskStatus.IN_PROGRESS, priority = TaskPriority.MEDIUM, dueDateTime = now + 200_000L, createdAt = 200L),
        Task(id = 3L, title = "Pay electric bill", status = TaskStatus.COMPLETED, priority = TaskPriority.LOW, dueDateTime = now - 100_000L, createdAt = 300L),
        Task(id = 4L, title = "Overdue tax", status = TaskStatus.PENDING, priority = TaskPriority.HIGH, dueDateTime = now - 50_000L, createdAt = 400L)
    )

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        tasksFlow = MutableStateFlow(sampleTasks)
        repository = mockk(relaxed = true)
        every { repository.observeAllTasks() } returns tasksFlow
        viewModel = TaskListViewModel(repository)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `filters tasks by status and overdue correctly`() = runTest {
        viewModel.uiState.test {
            skipItems(1) // initial empty state
            val allState = awaitItem()
            assertEquals(4, allState.tasks.size)

            viewModel.setFilter(TaskFilter.OVERDUE)
            val overdueState = awaitItem()
            assertEquals(listOf("Overdue tax"), overdueState.tasks.map { it.title })

            viewModel.setFilter(TaskFilter.COMPLETED)
            val completedState = awaitItem()
            assertEquals(listOf("Pay electric bill"), completedState.tasks.map { it.title })

            viewModel.setFilter(TaskFilter.IN_PROGRESS)
            val inProgressState = awaitItem()
            assertEquals(listOf("Fill form"), inProgressState.tasks.map { it.title })
        }
    }

    @Test
    fun `search query and sort option update task list`() = runTest {
        viewModel.uiState.test {
            skipItems(1)
            awaitItem()

            viewModel.setSearchQuery("phone")
            val searched = awaitItem()
            assertEquals(1, searched.tasks.size)
            assertEquals("Recharge phone", searched.tasks.first().title)

            viewModel.setSearchQuery("")
            awaitItem()

            viewModel.setSortOption(SortOption.CREATED_DATE)
            val sorted = awaitItem()
            assertEquals(listOf(4L, 3L, 2L, 1L), sorted.tasks.map { it.id })
        }
    }

    @Test
    fun `deleteTask and undoDelete call repository delete and restore`() = runTest {
        coEvery { repository.getHistoryForTaskOnce(1L) } returns emptyList()
        val task = sampleTasks.first()

        viewModel.deleteTask(task)
        advanceUntilIdle()
        coVerify { repository.deleteTask(1L) }

        viewModel.undoDelete()
        advanceUntilIdle()
        coVerify { repository.restoreTask(task, emptyList()) }
    }

    @Test
    fun `moveTaskUp and moveTaskDown call repository reorderTasks`() = runTest {
        viewModel.uiState.test {
            skipItems(1)
            awaitItem()

            viewModel.moveTaskDown(1L)
            advanceUntilIdle()
            coVerify { repository.reorderTasks(any()) }

            viewModel.moveTaskUp(2L)
            advanceUntilIdle()
            coVerify { repository.reorderTasks(any()) }

            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `custom sort orders tasks by orderIndex`() = runTest {
        val reorderedTasks = listOf(
            Task(id = 1L, title = "Task 1", orderIndex = 2),
            Task(id = 2L, title = "Task 2", orderIndex = 0),
            Task(id = 3L, title = "Task 3", orderIndex = 1)
        )
        tasksFlow.value = reorderedTasks
        viewModel.setSortOption(SortOption.CUSTOM)
        viewModel.uiState.test {
            skipItems(1)
            val state = awaitItem()
            assertEquals(listOf(2L, 3L, 1L), state.tasks.map { it.id })
            cancelAndIgnoreRemainingEvents()
        }
    }
}
