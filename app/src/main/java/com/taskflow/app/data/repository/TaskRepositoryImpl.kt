package com.taskflow.app.data.repository

import androidx.room.withTransaction
import com.taskflow.app.data.local.TaskDao
import com.taskflow.app.data.local.TaskEntity
import com.taskflow.app.data.local.TaskFlowDatabase
import com.taskflow.app.data.local.TaskHistoryDao
import com.taskflow.app.data.local.TaskHistoryEntity
import com.taskflow.app.domain.model.RepeatOption
import com.taskflow.app.domain.model.Task
import com.taskflow.app.domain.model.TaskBackupItem
import com.taskflow.app.domain.model.TaskBackupPayload
import com.taskflow.app.domain.model.TaskCategory
import com.taskflow.app.domain.model.TaskHistory
import com.taskflow.app.domain.model.TaskHistoryBackupItem
import com.taskflow.app.domain.model.TaskPriority
import com.taskflow.app.domain.model.TaskStatus
import com.taskflow.app.domain.repository.TaskRepository
import com.taskflow.app.domain.scheduler.ReminderScheduler
import com.taskflow.app.domain.widget.WidgetUpdater
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TaskRepositoryImpl @Inject constructor(
    private val database: TaskFlowDatabase,
    private val taskDao: TaskDao,
    private val taskHistoryDao: TaskHistoryDao,
    private val reminderScheduler: ReminderScheduler,
    private val widgetUpdater: WidgetUpdater
) : TaskRepository {

    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
    }

    override fun observeAllTasks(): Flow<List<Task>> =
        taskDao.observeAll().map { entities -> entities.map { it.toDomain() } }

    override fun observeTaskById(taskId: Long): Flow<Task?> =
        taskDao.observeById(taskId).map { it?.toDomain() }

    override fun observeTaskHistory(taskId: Long): Flow<List<TaskHistory>> =
        taskHistoryDao.observeForTask(taskId).map { entities -> entities.map { it.toDomain() } }

    override fun observeTasksByCategory(category: TaskCategory): Flow<List<Task>> =
        taskDao.observeByCategory(category).map { entities -> entities.map { it.toDomain() } }

    override suspend fun getTaskById(taskId: Long): Task? =
        taskDao.getById(taskId)?.toDomain()

    override suspend fun getTasksWithActiveReminders(now: Long): List<Task> =
        taskDao.getTasksWithActiveReminders(now).map { it.toDomain() }

    override suspend fun getTopTaskForCategory(category: TaskCategory): Task? =
        taskDao.getTopActiveTaskForCategory(category)?.toDomain()

    override suspend fun createTask(task: Task): Long {
        val now = System.currentTimeMillis()
        val toInsert = task.copy(
            createdAt = if (task.createdAt > 0L) task.createdAt else now,
            updatedAt = now
        )
        val newId = database.withTransaction {
            val id = taskDao.insert(TaskEntity.fromDomain(toInsert))
            taskHistoryDao.insert(
                TaskHistoryEntity(
                    taskId = id,
                    fromStatus = null,
                    toStatus = toInsert.status,
                    changedAt = now,
                    note = "Task created"
                )
            )
            id
        }
        val created = toInsert.copy(id = newId)
        reminderScheduler.schedule(created)
        widgetUpdater.refreshAll()
        return newId
    }

    override suspend fun updateTask(task: Task) {
        val now = System.currentTimeMillis()
        val existing = taskDao.getById(task.id)
        val updated = task.copy(updatedAt = now)
        database.withTransaction {
            taskDao.update(TaskEntity.fromDomain(updated))
            if (existing != null && existing.status != updated.status) {
                taskHistoryDao.insert(
                    TaskHistoryEntity(
                        taskId = updated.id,
                        fromStatus = existing.status,
                        toStatus = updated.status,
                        changedAt = now
                    )
                )
            }
        }
        if (updated.status == TaskStatus.COMPLETED) {
            reminderScheduler.cancel(updated.id)
        } else {
            reminderScheduler.schedule(updated)
        }
        widgetUpdater.refreshAll()
    }

    override suspend fun reorderTasks(taskIdsInOrder: List<Long>) {
        database.withTransaction {
            taskIdsInOrder.forEachIndexed { index, id ->
                taskDao.updateOrderIndex(id, index)
            }
        }
        widgetUpdater.refreshAll()
    }

    override suspend fun restoreTask(task: Task, history: List<TaskHistory>): Long {
        val restoredId = database.withTransaction {
            val id = taskDao.insert(TaskEntity.fromDomain(task))
            if (history.isNotEmpty()) {
                taskHistoryDao.insertAll(
                    history.map { TaskHistoryEntity.fromDomain(it.copy(id = 0L, taskId = id)) }
                )
            }
            id
        }
        val restored = task.copy(id = restoredId)
        if (restored.status != TaskStatus.COMPLETED) {
            reminderScheduler.schedule(restored)
        }
        widgetUpdater.refreshAll()
        return restoredId
    }

    override suspend fun deleteTask(taskId: Long) {
        reminderScheduler.cancel(taskId)
        taskDao.deleteById(taskId)
        widgetUpdater.refreshAll()
    }

    override suspend fun startTask(taskId: Long) {
        transitionStatus(taskId, TaskStatus.IN_PROGRESS, completedAt = null)
    }

    override suspend fun completeTask(taskId: Long) {
        val now = System.currentTimeMillis()
        transitionStatus(taskId, TaskStatus.COMPLETED, completedAt = now)
        reminderScheduler.cancel(taskId)
    }

    override suspend fun reopenTask(taskId: Long) {
        transitionStatus(taskId, TaskStatus.PENDING, completedAt = null)
    }

    override suspend fun updateReminderTime(taskId: Long, newReminderTime: Long?) {
        val entity = taskDao.getById(taskId) ?: return
        val updated = entity.copy(
            reminderTime = newReminderTime,
            updatedAt = System.currentTimeMillis()
        )
        taskDao.update(updated)
        val domain = updated.toDomain()
        if (newReminderTime != null && domain.status != TaskStatus.COMPLETED) {
            reminderScheduler.schedule(domain)
        } else {
            reminderScheduler.cancel(taskId)
        }
        widgetUpdater.refreshAll()
    }

    override suspend fun getHistoryForTaskOnce(taskId: Long): List<TaskHistory> =
        taskHistoryDao.getForTaskOnce(taskId).map { it.toDomain() }

    override suspend fun exportToJson(): String {
        val allTasks = taskDao.getAllOnce()
        val items = allTasks.map { entity ->
            val history = taskHistoryDao.getForTaskOnce(entity.id)
            TaskBackupItem(
                title = entity.title,
                description = entity.description,
                category = entity.category.name,
                dueDateTime = entity.dueDateTime,
                priority = entity.priority.name,
                repeatOption = entity.repeatOption.name,
                reminderTime = entity.reminderTime,
                status = entity.status.name,
                createdAt = entity.createdAt,
                updatedAt = entity.updatedAt,
                completedAt = entity.completedAt,
                history = history.map { h ->
                    TaskHistoryBackupItem(
                        fromStatus = h.fromStatus?.name,
                        toStatus = h.toStatus.name,
                        changedAt = h.changedAt,
                        note = h.note
                    )
                }
            )
        }
        val payload = TaskBackupPayload(
            version = 1,
            exportedAt = System.currentTimeMillis(),
            tasks = items
        )
        return json.encodeToString(payload)
    }

    override suspend fun importFromJson(jsonString: String): Int {
        val payload = json.decodeFromString<TaskBackupPayload>(jsonString)
        var importedCount = 0
        database.withTransaction {
            for (item in payload.tasks) {
                val entity = TaskEntity(
                    title = item.title,
                    description = item.description,
                    category = runCatching { TaskCategory.valueOf(item.category) }.getOrDefault(TaskCategory.OTHER),
                    dueDateTime = item.dueDateTime,
                    priority = runCatching { TaskPriority.valueOf(item.priority) }.getOrDefault(TaskPriority.MEDIUM),
                    repeatOption = runCatching { RepeatOption.valueOf(item.repeatOption) }.getOrDefault(RepeatOption.NONE),
                    reminderTime = item.reminderTime,
                    status = runCatching { TaskStatus.valueOf(item.status) }.getOrDefault(TaskStatus.PENDING),
                    createdAt = item.createdAt,
                    updatedAt = item.updatedAt,
                    completedAt = item.completedAt
                )
                val newId = taskDao.insert(entity)
                if (item.history.isNotEmpty()) {
                    taskHistoryDao.insertAll(
                        item.history.map { h ->
                            TaskHistoryEntity(
                                taskId = newId,
                                fromStatus = h.fromStatus?.let { s ->
                                    runCatching { TaskStatus.valueOf(s) }.getOrNull()
                                },
                                toStatus = runCatching { TaskStatus.valueOf(h.toStatus) }.getOrDefault(TaskStatus.PENDING),
                                changedAt = h.changedAt,
                                note = h.note
                            )
                        }
                    )
                }
                importedCount++
            }
        }
        reminderScheduler.rescheduleAll()
        widgetUpdater.refreshAll()
        return importedCount
    }

    private suspend fun transitionStatus(taskId: Long, targetStatus: TaskStatus, completedAt: Long?) {
        val existing = taskDao.getById(taskId) ?: return
        if (existing.status == targetStatus) return
        val now = System.currentTimeMillis()
        val updated = existing.copy(
            status = targetStatus,
            completedAt = completedAt,
            updatedAt = now
        )
        database.withTransaction {
            taskDao.update(updated)
            taskHistoryDao.insert(
                TaskHistoryEntity(
                    taskId = taskId,
                    fromStatus = existing.status,
                    toStatus = targetStatus,
                    changedAt = now
                )
            )
        }
        val domain = updated.toDomain()
        if (targetStatus != TaskStatus.COMPLETED && domain.reminderTime != null && domain.reminderTime > now) {
            reminderScheduler.schedule(domain)
        }
        widgetUpdater.refreshAll()
    }
}
