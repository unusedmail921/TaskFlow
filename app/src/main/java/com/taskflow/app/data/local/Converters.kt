package com.taskflow.app.data.local

import androidx.room.TypeConverter
import com.taskflow.app.domain.model.RepeatOption
import com.taskflow.app.domain.model.TaskCategory
import com.taskflow.app.domain.model.TaskPriority
import com.taskflow.app.domain.model.TaskStatus

class Converters {
    @TypeConverter
    fun fromTaskStatus(value: TaskStatus): String = value.name

    @TypeConverter
    fun toTaskStatus(value: String): TaskStatus =
        runCatching { TaskStatus.valueOf(value) }.getOrDefault(TaskStatus.PENDING)

    @TypeConverter
    fun fromTaskStatusNullable(value: TaskStatus?): String? = value?.name

    @TypeConverter
    fun toTaskStatusNullable(value: String?): TaskStatus? =
        value?.let { runCatching { TaskStatus.valueOf(it) }.getOrNull() }

    @TypeConverter
    fun fromTaskPriority(value: TaskPriority): String = value.name

    @TypeConverter
    fun toTaskPriority(value: String): TaskPriority =
        runCatching { TaskPriority.valueOf(value) }.getOrDefault(TaskPriority.MEDIUM)

    @TypeConverter
    fun fromTaskCategory(value: TaskCategory): String = value.name

    @TypeConverter
    fun toTaskCategory(value: String): TaskCategory =
        runCatching { TaskCategory.valueOf(value) }.getOrDefault(TaskCategory.OTHER)

    @TypeConverter
    fun fromRepeatOption(value: RepeatOption): String = value.name

    @TypeConverter
    fun toRepeatOption(value: String): RepeatOption =
        runCatching { RepeatOption.valueOf(value) }.getOrDefault(RepeatOption.NONE)
}
