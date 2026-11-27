package com.taskflow.app.domain.model

enum class TaskStatus {
    PENDING,
    IN_PROGRESS,
    COMPLETED
}

enum class TaskFilter {
    ALL,
    PENDING,
    IN_PROGRESS,
    COMPLETED,
    OVERDUE
}

enum class TaskPriority(val weight: Int) {
    LOW(1),
    MEDIUM(2),
    HIGH(3)
}

enum class TaskCategory {
    PHONE,
    FORM,
    BILL,
    SHOPPING,
    HEALTH,
    WORK,
    PERSONAL,
    OTHER
}

enum class RepeatOption {
    NONE,
    DAILY,
    WEEKLY,
    MONTHLY
}

enum class SortOption {
    CUSTOM,
    DUE_DATE,
    PRIORITY,
    CREATED_DATE
}

enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK
}
