package com.taskflow.app.widget

import android.content.Context
import com.taskflow.app.domain.model.TaskCategory
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

sealed class WidgetBinding {
    data class TaskBinding(val taskId: Long) : WidgetBinding()
    data class CategoryBinding(val category: TaskCategory) : WidgetBinding()
}

@Singleton
class WidgetBindingStore @Inject constructor(
    @ApplicationContext context: Context
) {
    private val prefs = context.getSharedPreferences("taskflow_widget_bindings", Context.MODE_PRIVATE)

    fun saveTaskBinding(appWidgetId: Int, taskId: Long) {
        prefs.edit()
            .putString(keyType(appWidgetId), TYPE_TASK)
            .putLong(keyTaskId(appWidgetId), taskId)
            .remove(keyCategory(appWidgetId))
            .apply()
    }

    fun saveCategoryBinding(appWidgetId: Int, category: TaskCategory) {
        prefs.edit()
            .putString(keyType(appWidgetId), TYPE_CATEGORY)
            .putString(keyCategory(appWidgetId), category.name)
            .remove(keyTaskId(appWidgetId))
            .apply()
    }

    fun getBinding(appWidgetId: Int): WidgetBinding? {
        return when (prefs.getString(keyType(appWidgetId), null)) {
            TYPE_TASK -> {
                val id = prefs.getLong(keyTaskId(appWidgetId), -1L)
                if (id > 0L) WidgetBinding.TaskBinding(id) else null
            }
            TYPE_CATEGORY -> {
                val catName = prefs.getString(keyCategory(appWidgetId), null)
                val category = catName?.let {
                    runCatching { TaskCategory.valueOf(it) }.getOrNull()
                } ?: TaskCategory.PERSONAL
                WidgetBinding.CategoryBinding(category)
            }
            else -> null
        }
    }

    fun deleteBinding(appWidgetId: Int) {
        prefs.edit()
            .remove(keyType(appWidgetId))
            .remove(keyTaskId(appWidgetId))
            .remove(keyCategory(appWidgetId))
            .apply()
    }

    private fun keyType(id: Int) = "widget_${id}_type"
    private fun keyTaskId(id: Int) = "widget_${id}_task_id"
    private fun keyCategory(id: Int) = "widget_${id}_category"

    companion object {
        private const val TYPE_TASK = "task"
        private const val TYPE_CATEGORY = "category"
    }
}
