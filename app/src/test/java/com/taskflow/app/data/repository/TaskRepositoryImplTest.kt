package com.taskflow.app.data.repository

import androidx.room.withTransaction
import com.taskflow.app.data.local.TaskDao
import com.taskflow.app.data.local.TaskEntity
import com.taskflow.app.data.local.TaskFlowDatabase
import com.taskflow.app.data.local.TaskHistoryDao
import com.taskflow.app.data.local.TaskHistoryEntity
import com.taskflow.app.domain.model.Task
import com.taskflow.app.domain.model.TaskCategory
import com.taskflow.app.domain.model.TaskPriority
import com.taskflow.app.domain.model.TaskStatus
import com.taskflow.app.domain.scheduler.ReminderScheduler
import com.taskflow.app.domain.widget.WidgetUpdater
import io.mockk.Runs
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.just
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.slot
import io.mockk.unmockkStatic
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class TaskRepositoryImplTest {

    private lateinit var database: TaskFlowDatabase
    private lateinit var taskDao: TaskDao
    private lateinit var historyDao: TaskHistoryDao
    private lateinit var reminderScheduler: ReminderScheduler
    private lateinit var widgetUpdater: WidgetUpdater
    private lateinit var repository: TaskRepositoryImpl

    @Before
    fun setup() {
        mockkStatic("androidx.room.RoomDatabaseKt")
        database = mockk()
        taskDao = mockk(relaxed = true)
        historyDao = mockk(relaxed = true)
        reminderScheduler = mockk(relaxed = true)
        widgetUpdater = mockk(relaxed = true)

        coEvery { database.withTransaction(any<suspend () -> Any?>()) } coAnswers {
            val block = secondArg<suspend () -> Any?>()
            block.invoke()
        }

        repository = TaskRepositoryImpl(
            database = database,
            taskDao = taskDao,
            taskHistoryDao = historyDao,
            reminderScheduler = reminderScheduler,
            widgetUpdater = widgetUpdater
        )
    }

    @After
    fun tearDown() {
        unmockkStatic("androidx.room.RoomDatabaseKt")
    }

    @Test
    fun `createTask inserts task, records history, schedules reminder and refreshes widgets`() = runTest {
        coEvery { taskDao.insert(any()) } returns 42L
        coEvery { historyDao.insert(any()) } returns 1L

        val id = repository.createTask(
            Task(title = "Recharge phone", category = TaskCategory.PHONE, reminderTime = 9999999999999L)
        )

        assertEquals(42L, id)
        coVerify { taskDao.insert(match { it.title == "Recharge phone" }) }
        coVerify { historyDao.insert(match { it.taskId == 42L && it.fromStatus == null && it.toStatus == TaskStatus.PENDING }) }
        coVerify { reminderScheduler.schedule(match { it.id == 42L }) }
        coVerify { widgetUpdater.refreshAll() }
    }

    @Test
    fun `completeTask sets completedAt, records history and cancels reminder`() = runTest {
        val existing = TaskEntity(id = 7L, title = "Fill form", status = TaskStatus.IN_PROGRESS)
        coEvery { taskDao.getById(7L) } returns existing
        val updatedSlot = slot<TaskEntity>()
        coEvery { taskDao.update(capture(updatedSlot)) } just Runs

        repository.completeTask(7L)

        assertEquals(TaskStatus.COMPLETED, updatedSlot.captured.status)
        assertNotNull(updatedSlot.captured.completedAt)
        coVerify {
            historyDao.insert(
                match { it.taskId == 7L && it.fromStatus == TaskStatus.IN_PROGRESS && it.toStatus == TaskStatus.COMPLETED }
            )
        }
        coVerify { reminderScheduler.cancel(7L) }
        coVerify { widgetUpdater.refreshAll() }
    }

    @Test
    fun `reopenTask transitions completed task back to pending and clears completedAt`() = runTest {
        val existing = TaskEntity(
            id = 8L,
            title = "Pay bill",
            status = TaskStatus.COMPLETED,
            completedAt = 1000L
        )
        coEvery { taskDao.getById(8L) } returns existing
        val updatedSlot = slot<TaskEntity>()
        coEvery { taskDao.update(capture(updatedSlot)) } just Runs

        repository.reopenTask(8L)

        assertEquals(TaskStatus.PENDING, updatedSlot.captured.status)
        assertNull(updatedSlot.captured.completedAt)
        coVerify {
            historyDao.insert(
                match { it.taskId == 8L && it.fromStatus == TaskStatus.COMPLETED && it.toStatus == TaskStatus.PENDING }
            )
        }
    }

    @Test
    fun `exportToJson and importFromJson roundtrip tasks`() = runTest {
        val entity = TaskEntity(
            id = 1L,
            title = "Buy groceries",
            description = "Milk and bread",
            category = TaskCategory.SHOPPING,
            priority = TaskPriority.HIGH,
            status = TaskStatus.PENDING,
            createdAt = 12345L,
            updatedAt = 12345L
        )
        coEvery { taskDao.getAllOnce() } returns listOf(entity)
        coEvery { historyDao.getForTaskOnce(1L) } returns listOf(
            TaskHistoryEntity(id = 1L, taskId = 1L, fromStatus = null, toStatus = TaskStatus.PENDING, changedAt = 12345L)
        )
        coEvery { taskDao.insert(any()) } returns 10L

        val json = repository.exportToJson()
        assertTrue(json.contains("Buy groceries"))

        val imported = repository.importFromJson(json)
        assertEquals(1, imported)
        coVerify { taskDao.insert(match { it.title == "Buy groceries" && it.priority == TaskPriority.HIGH }) }
        coVerify { reminderScheduler.rescheduleAll() }
    }
}
