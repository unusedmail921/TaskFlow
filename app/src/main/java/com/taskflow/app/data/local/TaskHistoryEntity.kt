package com.taskflow.app.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.taskflow.app.domain.model.TaskHistory
import com.taskflow.app.domain.model.TaskStatus

@Entity(
    tableName = "task_history",
    foreignKeys = [
        ForeignKey(
            entity = TaskEntity::class,
            parentColumns = ["id"],
            childColumns = ["taskId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["taskId"])]
)
data class TaskHistoryEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val taskId: Long,
    val fromStatus: TaskStatus?,
    val toStatus: TaskStatus,
    val changedAt: Long = System.currentTimeMillis(),
    val note: String? = null
) {
    fun toDomain(): TaskHistory = TaskHistory(
        id = id,
        taskId = taskId,
        fromStatus = fromStatus,
        toStatus = toStatus,
        changedAt = changedAt,
        note = note
    )

    companion object {
        fun fromDomain(history: TaskHistory): TaskHistoryEntity = TaskHistoryEntity(
            id = history.id,
            taskId = history.taskId,
            fromStatus = history.fromStatus,
            toStatus = history.toStatus,
            changedAt = history.changedAt,
            note = history.note
        )
    }
}
