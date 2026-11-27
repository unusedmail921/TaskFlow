package com.taskflow.app.ui.navigation

sealed class Screen(val route: String) {
    data object TaskList : Screen("task_list")
    data object TaskDetail : Screen("task_detail/{taskId}") {
        fun createRoute(taskId: Long) = "task_detail/$taskId"
    }
    data object TaskEdit : Screen("task_edit?taskId={taskId}") {
        fun createRoute(taskId: Long = -1L) = "task_edit?taskId=$taskId"
    }
    data object Settings : Screen("settings")
}
