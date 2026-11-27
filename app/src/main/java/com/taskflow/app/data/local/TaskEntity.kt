package com.taskflow.app.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.taskflow.app.domain.model.RepeatOption
import com.taskflow.app.domain.model.Task
import com.taskflow.app.domain.model.TaskCategory
import com.taskflow.app.domain.model.TaskPriority
import com.taskflow.app.domain.model.TaskStatus

@Entity(tableName = "tasks")
data class TaskEntity(
    @PrimaryKey(autoGenerate = true)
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
    fun toDomain(): Task = Task(
        id = id,
        title = title,
        description = description,
        category = category,
        dueDateTime = dueDateTime,
        priority = priority,
        repeatOption = repeatOption,
        reminderTime = reminderTime,
        status = status,
        orderIndex = orderIndex,
        createdAt = createdAt,
        updatedAt = updatedAt,
        completedAt = completedAt
    )

    companion object {
        fun fromDomain(task: Task): TaskEntity = TaskEntity(
            id = task.id,
            title = task.title,
            description = task.description,
            category = task.category,
            dueDateTime = task.dueDateTime,
            priority = task.priority,
            repeatOption = task.repeatOption,
            reminderTime = task.reminderTime,
            status = task.status,
            orderIndex = task.orderIndex,
            createdAt = task.createdAt,
            updatedAt = task.updatedAt,
            completedAt = task.completedAt
        )
    }
}
