package com.taskflow.app.domain.model

data class TaskHistory(
    val id: Long = 0L,
    val taskId: Long,
    val fromStatus: TaskStatus?,
    val toStatus: TaskStatus,
    val changedAt: Long = System.currentTimeMillis(),
    val note: String? = null
)
