package com.taskflow.app.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import androidx.annotation.DrawableRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.action.actionParametersOf
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.lazy.LazyColumn
import androidx.glance.appwidget.lazy.items
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.taskflow.app.MainActivity
import com.taskflow.app.R
import com.taskflow.app.data.local.SettingsDataStore
import com.taskflow.app.data.local.TaskDao
import com.taskflow.app.domain.model.Task
import com.taskflow.app.domain.model.TaskCategory
import com.taskflow.app.domain.model.TaskPriority
import com.taskflow.app.domain.model.TaskStatus
import com.taskflow.app.ui.components.formatDateTime
import com.taskflow.app.ui.theme.PriorityHighColor
import com.taskflow.app.ui.theme.PriorityLowColor
import com.taskflow.app.ui.theme.PriorityMediumColor
import com.taskflow.app.ui.theme.StatusCompletedColor
import com.taskflow.app.ui.theme.StatusInProgressColor
import com.taskflow.app.ui.theme.StatusOverdueColor
import com.taskflow.app.ui.theme.StatusPendingColor
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.flow.first

class TaskFlowWidget : GlanceAppWidget() {

    @EntryPoint
    @InstallIn(SingletonComponent::class)
    interface WidgetEntryPoint {
        fun taskDao(): TaskDao
        fun settingsDataStore(): SettingsDataStore
    }

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val entryPoint = EntryPointAccessors.fromApplication(
            context.applicationContext,
            WidgetEntryPoint::class.java
        )
        val appWidgetId = GlanceAppWidgetManager(context).getAppWidgetId(id)
        val settings = entryPoint.settingsDataStore().settings.first()
        val taskDao = entryPoint.taskDao()

        val isPinConfigured = settings.pinLockEnabled && !settings.pinHash.isNullOrBlank()
        val isUnlocked = !isPinConfigured || WidgetUnlockSession.isWidgetUnlocked(context, appWidgetId)

        val taskEntities = if (isUnlocked) {
            taskDao.getWidgetTasks()
        } else {
            emptyList()
        }
        val tasks = taskEntities.map { it.toDomain() }

        val unlockIntent = Intent(context, WidgetUnlockActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
        }

        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }

        provideContent {
            WidgetRootContent(
                context = context,
                appWidgetId = appWidgetId,
                isLocked = !isUnlocked,
                isPinConfigured = isPinConfigured,
                tasks = tasks,
                unlockIntent = unlockIntent,
                openAppIntent = openAppIntent
            )
        }
    }

    @Composable
    private fun WidgetRootContent(
        context: Context,
        appWidgetId: Int,
        isLocked: Boolean,
        isPinConfigured: Boolean,
        tasks: List<Task>,
        unlockIntent: Intent,
        openAppIntent: Intent
    ) {
        Column(
            modifier = GlanceModifier
                .fillMaxSize()
                .cornerRadius(22.dp)
                .background(ColorProvider(Color(0xFF1E1B4B)))
                .padding(12.dp)
        ) {
            // Widget Header: App Title, Task count or Lock button, Add button
            Row(
                modifier = GlanceModifier.fillMaxWidth().padding(bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Header Title
                Row(
                    modifier = GlanceModifier.defaultWeight().clickable(actionStartActivity(openAppIntent)),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = GlanceModifier
                            .size(28.dp)
                            .cornerRadius(8.dp)
                            .background(ColorProvider(Color(0xFF4F46E5))),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            provider = ImageProvider(R.drawable.ic_launcher_foreground),
                            contentDescription = null,
                            modifier = GlanceModifier.size(18.dp)
                        )
                    }
                    Spacer(modifier = GlanceModifier.width(8.dp))
                    Text(
                        text = context.getString(R.string.app_name),
                        style = TextStyle(
                            color = ColorProvider(Color.White),
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                    )
                }

                // If Pin configured and unlocked: allow quick lock action
                if (isPinConfigured && !isLocked) {
                    Box(
                        modifier = GlanceModifier
                            .size(32.dp)
                            .cornerRadius(8.dp)
                            .background(ColorProvider(Color(0x33FFFFFF)))
                            .clickable(
                                actionRunCallback<LockWidgetAction>(
                                    actionParametersOf(WidgetKeys.APP_WIDGET_ID to appWidgetId)
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            provider = ImageProvider(R.drawable.ic_widget_lock),
                            contentDescription = "Lock",
                            modifier = GlanceModifier.size(18.dp)
                        )
                    }
                    Spacer(modifier = GlanceModifier.width(6.dp))
                }

                // New Task Button (opens app directly)
                Box(
                    modifier = GlanceModifier
                        .size(32.dp)
                        .cornerRadius(8.dp)
                        .background(ColorProvider(Color(0xFF4F46E5)))
                        .clickable(actionStartActivity(openAppIntent)),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        provider = ImageProvider(R.drawable.ic_widget_add),
                        contentDescription = context.getString(R.string.action_add_task),
                        modifier = GlanceModifier.size(18.dp)
                    )
                }
            }

            if (isLocked) {
                // Locked State UI: Third party cannot see any task titles or content!
                Box(
                    modifier = GlanceModifier
                        .fillMaxSize()
                        .cornerRadius(16.dp)
                        .background(ColorProvider(Color(0x22FFFFFF)))
                        .clickable(actionStartActivity(unlockIntent))
                        .padding(16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = GlanceModifier
                                .size(50.dp)
                                .cornerRadius(25.dp)
                                .background(ColorProvider(Color(0xFF4F46E5))),
                            contentAlignment = Alignment.Center
                        ) {
                            Image(
                                provider = ImageProvider(R.drawable.ic_widget_lock),
                                contentDescription = null,
                                modifier = GlanceModifier.size(26.dp)
                            )
                        }
                        Spacer(modifier = GlanceModifier.height(10.dp))
                        Text(
                            text = context.getString(R.string.widget_locked_title),
                            style = TextStyle(
                                color = ColorProvider(Color.White),
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold
                            )
                        )
                        Spacer(modifier = GlanceModifier.height(4.dp))
                        Text(
                            text = context.getString(R.string.widget_locked_tap_to_unlock),
                            style = TextStyle(
                                color = ColorProvider(Color(0xFFA5B4FC)),
                                fontSize = 12.sp
                            )
                        )
                    }
                }
            } else if (tasks.isEmpty()) {
                // Empty state when unlocked
                Box(
                    modifier = GlanceModifier
                        .fillMaxSize()
                        .cornerRadius(16.dp)
                        .background(ColorProvider(Color(0x1AFFFFFF)))
                        .clickable(actionStartActivity(openAppIntent))
                        .padding(16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = context.getString(R.string.empty_all_title),
                            style = TextStyle(
                                color = ColorProvider(Color.White),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                        )
                        Spacer(modifier = GlanceModifier.height(4.dp))
                        Text(
                            text = context.getString(R.string.empty_all_subtitle),
                            style = TextStyle(
                                color = ColorProvider(Color(0xFFCBD5E1)),
                                fontSize = 12.sp
                            )
                        )
                    }
                }
            } else {
                // Unlocked state: Interactive Task List directly inside widget!
                LazyColumn(
                    modifier = GlanceModifier.fillMaxSize()
                ) {
                    items(tasks) { task ->
                        WidgetTaskItem(context = context, task = task)
                        Spacer(modifier = GlanceModifier.height(6.dp))
                    }
                }
            }
        }
    }

    @Composable
    private fun WidgetTaskItem(context: Context, task: Task) {
        val isCompleted = task.status == TaskStatus.COMPLETED
        val statusColor = when {
            isCompleted -> StatusCompletedColor
            task.isOverdue() -> StatusOverdueColor
            task.status == TaskStatus.IN_PROGRESS -> StatusInProgressColor
            else -> StatusPendingColor
        }

        val popupIntent = Intent(context, TaskPopupActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(TaskPopupActivity.EXTRA_TASK_ID, task.id)
        }

        Row(
            modifier = GlanceModifier
                .fillMaxWidth()
                .cornerRadius(14.dp)
                .background(ColorProvider(Color(0xFF2E2A72)))
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Category Icon Badge
            Box(
                modifier = GlanceModifier
                    .size(34.dp)
                    .cornerRadius(10.dp)
                    .background(ColorProvider(Color(0x33FFFFFF)))
                    .clickable(actionStartActivity(popupIntent)),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    provider = ImageProvider(task.category.widgetIconRes()),
                    contentDescription = null,
                    modifier = GlanceModifier.size(20.dp)
                )
            }

            Spacer(modifier = GlanceModifier.width(10.dp))

            // Task Title & Due Info (Tapping opens quick action popup)
            Column(
                modifier = GlanceModifier
                    .defaultWeight()
                    .clickable(actionStartActivity(popupIntent))
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = GlanceModifier
                            .size(7.dp)
                            .cornerRadius(4.dp)
                            .background(ColorProvider(statusColor))
                    ) {}
                    Spacer(modifier = GlanceModifier.width(6.dp))
                    Text(
                        text = task.title,
                        maxLines = 1,
                        style = TextStyle(
                            color = ColorProvider(if (isCompleted) Color(0xFF94A3B8) else Color.White),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                    )
                }
                task.dueDateTime?.let { due ->
                    Spacer(modifier = GlanceModifier.height(2.dp))
                    Text(
                        text = formatDateTime(due),
                        maxLines = 1,
                        style = TextStyle(
                            color = ColorProvider(Color(0xFFA5B4FC)),
                            fontSize = 11.sp
                        )
                    )
                }
            }

            Spacer(modifier = GlanceModifier.width(6.dp))

            // Direct in-widget operation buttons!
            when (task.status) {
                TaskStatus.PENDING -> {
                    // Start Button
                    Box(
                        modifier = GlanceModifier
                            .size(30.dp)
                            .cornerRadius(8.dp)
                            .background(ColorProvider(Color(0x33F59E0B)))
                            .clickable(
                                actionRunCallback<StartTaskAction>(
                                    actionParametersOf(WidgetKeys.TASK_ID to task.id)
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            provider = ImageProvider(R.drawable.ic_widget_play),
                            contentDescription = context.getString(R.string.action_start),
                            modifier = GlanceModifier.size(16.dp)
                        )
                    }
                    Spacer(modifier = GlanceModifier.width(6.dp))
                    // Complete Button
                    Box(
                        modifier = GlanceModifier
                            .size(30.dp)
                            .cornerRadius(8.dp)
                            .background(ColorProvider(Color(0x3310B981)))
                            .clickable(
                                actionRunCallback<CompleteTaskAction>(
                                    actionParametersOf(WidgetKeys.TASK_ID to task.id)
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            provider = ImageProvider(R.drawable.ic_widget_check),
                            contentDescription = context.getString(R.string.action_complete),
                            modifier = GlanceModifier.size(16.dp)
                        )
                    }
                }
                TaskStatus.IN_PROGRESS -> {
                    // Complete Button
                    Box(
                        modifier = GlanceModifier
                            .size(30.dp)
                            .cornerRadius(8.dp)
                            .background(ColorProvider(Color(0xFF10B981)))
                            .clickable(
                                actionRunCallback<CompleteTaskAction>(
                                    actionParametersOf(WidgetKeys.TASK_ID to task.id)
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            provider = ImageProvider(R.drawable.ic_widget_check),
                            contentDescription = context.getString(R.string.action_complete),
                            modifier = GlanceModifier.size(16.dp)
                        )
                    }
                }
                TaskStatus.COMPLETED -> {
                    // Reopen Button
                    Box(
                        modifier = GlanceModifier
                            .size(30.dp)
                            .cornerRadius(8.dp)
                            .background(ColorProvider(Color(0x336366F1)))
                            .clickable(
                                actionRunCallback<ReopenTaskAction>(
                                    actionParametersOf(WidgetKeys.TASK_ID to task.id)
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            provider = ImageProvider(R.drawable.ic_widget_reopen),
                            contentDescription = context.getString(R.string.action_reopen),
                            modifier = GlanceModifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}

@DrawableRes
fun TaskCategory.widgetIconRes(): Int = when (this) {
    TaskCategory.PHONE -> R.drawable.ic_cat_phone
    TaskCategory.FORM -> R.drawable.ic_cat_form
    TaskCategory.BILL -> R.drawable.ic_cat_bill
    TaskCategory.SHOPPING -> R.drawable.ic_cat_shopping
    TaskCategory.HEALTH -> R.drawable.ic_cat_health
    TaskCategory.WORK -> R.drawable.ic_cat_work
    TaskCategory.PERSONAL -> R.drawable.ic_cat_personal
    TaskCategory.OTHER -> R.drawable.ic_cat_other
}

@DrawableRes
fun TaskCategory.widgetBgRes(): Int = when (this) {
    TaskCategory.PHONE -> R.drawable.widget_bg_phone
    TaskCategory.FORM -> R.drawable.widget_bg_form
    TaskCategory.BILL -> R.drawable.widget_bg_bill
    TaskCategory.SHOPPING -> R.drawable.widget_bg_shopping
    TaskCategory.HEALTH -> R.drawable.widget_bg_health
    TaskCategory.WORK -> R.drawable.widget_bg_work
    TaskCategory.PERSONAL -> R.drawable.widget_bg_personal
    TaskCategory.OTHER -> R.drawable.widget_bg_other
}
