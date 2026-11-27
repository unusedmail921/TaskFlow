package com.taskflow.app.domain.model

data class Task(
    val id: Long = 0L,
    val title: String,
    val description: String = "",
    val category: TaskCategory = TaskCategory.PERSONAL,
    val dueDateTime: Long? = null,
    val priority: TaskPriority = TaskPriority.MEDIUM,
    val repeatOption: RepeatOption = RepeatOption.NONE,
    val reminderTime: Long? = null,
    val status: TaskStatus = TaskStatus.PENDING,
    val orderIndex: Int = 0,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val completedAt: Long? = null
) {
    fun isOverdue(now: Long = System.currentTimeMillis()): Boolean {
        return status != TaskStatus.COMPLETED && dueDateTime != null && dueDateTime < now
    }
}
