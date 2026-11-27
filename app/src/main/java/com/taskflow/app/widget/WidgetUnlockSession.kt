package com.taskflow.app.widget

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.glance.state.PreferencesGlanceStateDefinition

object WidgetUnlockSession {
    private const val PREFS_NAME = "taskflow_widget_unlock_sessions"
    private const val KEY_UNLOCK_EXPIRY_PREFIX = "unlock_expiry_"
    const val UNLOCK_DURATION_MS = 5 * 60 * 1000L // Keep unlocked for 5 minutes of active widget usage

    fun isWidgetUnlocked(context: Context, appWidgetId: Int): Boolean {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val expiry = prefs.getLong("$KEY_UNLOCK_EXPIRY_PREFIX$appWidgetId", 0L)
        return expiry > System.currentTimeMillis()
    }

    fun unlockWidget(context: Context, appWidgetId: Int, durationMs: Long = UNLOCK_DURATION_MS) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putLong("$KEY_UNLOCK_EXPIRY_PREFIX$appWidgetId", System.currentTimeMillis() + durationMs)
            .apply()
    }

    fun lockWidget(context: Context, appWidgetId: Int) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .remove("$KEY_UNLOCK_EXPIRY_PREFIX$appWidgetId")
            .apply()
    }
}
