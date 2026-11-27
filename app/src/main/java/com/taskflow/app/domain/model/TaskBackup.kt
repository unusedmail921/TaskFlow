package com.taskflow.app.domain.model

import kotlinx.serialization.Serializable

@Serializable
data class TaskBackupPayload(
    val version: Int = 1,
    val exportedAt: Long,
    val tasks: List<TaskBackupItem>
)

@Serializable
data class TaskBackupItem(
    val title: String,
    val description: String = "",
    val category: String = TaskCategory.PERSONAL.name,
    val dueDateTime: Long? = null,
    val priority: String = TaskPriority.MEDIUM.name,
    val repeatOption: String = RepeatOption.NONE.name,
    val reminderTime: Long? = null,
    val status: String = TaskStatus.PENDING.name,
    val createdAt: Long,
    val updatedAt: Long,
    val completedAt: Long? = null,
    val history: List<TaskHistoryBackupItem> = emptyList()
)

@Serializable
data class TaskHistoryBackupItem(
    val fromStatus: String? = null,
    val toStatus: String,
    val changedAt: Long,
    val note: String? = null
)
