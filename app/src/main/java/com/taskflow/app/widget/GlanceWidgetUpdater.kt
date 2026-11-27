package com.taskflow.app.widget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.updateAll
import com.taskflow.app.domain.widget.WidgetUpdater
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class GlanceWidgetUpdater @Inject constructor(
    @ApplicationContext private val context: Context
) : WidgetUpdater {
    override suspend fun refreshAll() {
        withContext(Dispatchers.Main.immediate) {
            runCatching {
                TaskFlowWidget().updateAll(context)
            }
            runCatching {
                val glanceManager = GlanceAppWidgetManager(context)
                val glanceIds = glanceManager.getGlanceIds(TaskFlowWidget::class.java)
                for (glanceId in glanceIds) {
                    TaskFlowWidget().update(context, glanceId)
                }
            }
            runCatching {
                val appWidgetManager = AppWidgetManager.getInstance(context)
                val component = ComponentName(context, TaskFlowWidgetReceiver::class.java)
                val appWidgetIds = appWidgetManager.getAppWidgetIds(component)
                if (appWidgetIds.isNotEmpty()) {
                    val updateIntent = Intent(AppWidgetManager.ACTION_APPWIDGET_UPDATE).apply {
                        setComponent(component)
                        putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, appWidgetIds)
                    }
                    context.sendBroadcast(updateIntent)
                }
            }
        }
    }
}
