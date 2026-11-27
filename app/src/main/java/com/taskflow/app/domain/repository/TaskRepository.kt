package com.taskflow.app.domain.repository

import com.taskflow.app.domain.model.Task
import com.taskflow.app.domain.model.TaskCategory
import com.taskflow.app.domain.model.TaskHistory
import com.taskflow.app.domain.model.TaskStatus
import kotlinx.coroutines.flow.Flow

interface TaskRepository {
    fun observeAllTasks(): Flow<List<Task>>
    fun observeTaskById(taskId: Long): Flow<Task?>
    fun observeTaskHistory(taskId: Long): Flow<List<TaskHistory>>
    fun observeTasksByCategory(category: TaskCategory): Flow<List<Task>>

    suspend fun getTaskById(taskId: Long): Task?
    suspend fun getTasksWithActiveReminders(now: Long): List<Task>
    suspend fun getTopTaskForCategory(category: TaskCategory): Task?

    suspend fun createTask(task: Task): Long
    suspend fun updateTask(task: Task)
    suspend fun reorderTasks(taskIdsInOrder: List<Long>)
    suspend fun restoreTask(task: Task, history: List<TaskHistory>): Long
    suspend fun deleteTask(taskId: Long)

    suspend fun startTask(taskId: Long)
    suspend fun completeTask(taskId: Long)
    suspend fun reopenTask(taskId: Long)
    suspend fun updateReminderTime(taskId: Long, newReminderTime: Long?)

    suspend fun getHistoryForTaskOnce(taskId: Long): List<TaskHistory>
    suspend fun exportToJson(): String
    suspend fun importFromJson(json: String): Int
}
