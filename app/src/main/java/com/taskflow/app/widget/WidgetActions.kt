package com.taskflow.app.widget

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.glance.GlanceId
import androidx.glance.action.ActionParameters
import androidx.glance.appwidget.action.ActionCallback
import com.taskflow.app.domain.repository.TaskRepository
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent

object WidgetKeys {
    val TASK_ID = ActionParameters.Key<Long>("task_id")
    val APP_WIDGET_ID = ActionParameters.Key<Int>("app_widget_id")
}

class CompleteTaskAction : ActionCallback {
    @EntryPoint
    @InstallIn(SingletonComponent::class)
    interface ActionEntryPoint {
        fun repository(): TaskRepository
    }

    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val taskId = parameters[WidgetKeys.TASK_ID] ?: return
        val entryPoint = EntryPointAccessors.fromApplication(
            context.applicationContext,
            ActionEntryPoint::class.java
        )
        entryPoint.repository().completeTask(taskId)
        TaskFlowWidget().update(context, glanceId)
    }
}

class StartTaskAction : ActionCallback {
    @EntryPoint
    @InstallIn(SingletonComponent::class)
    interface ActionEntryPoint {
        fun repository(): TaskRepository
    }

    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val taskId = parameters[WidgetKeys.TASK_ID] ?: return
        val entryPoint = EntryPointAccessors.fromApplication(
            context.applicationContext,
            ActionEntryPoint::class.java
        )
        entryPoint.repository().startTask(taskId)
        TaskFlowWidget().update(context, glanceId)
    }
}

class ReopenTaskAction : ActionCallback {
    @EntryPoint
    @InstallIn(SingletonComponent::class)
    interface ActionEntryPoint {
        fun repository(): TaskRepository
    }

    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val taskId = parameters[WidgetKeys.TASK_ID] ?: return
        val entryPoint = EntryPointAccessors.fromApplication(
            context.applicationContext,
            ActionEntryPoint::class.java
        )
        entryPoint.repository().reopenTask(taskId)
        TaskFlowWidget().update(context, glanceId)
    }
}

class LockWidgetAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val appWidgetId = parameters[WidgetKeys.APP_WIDGET_ID] ?: return
        WidgetUnlockSession.lockWidget(context, appWidgetId)
        TaskFlowWidget().update(context, glanceId)
    }
}
