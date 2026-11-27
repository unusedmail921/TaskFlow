package com.taskflow.app.domain.widget

interface WidgetUpdater {
    suspend fun refreshAll()
}
