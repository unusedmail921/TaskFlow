package com.taskflow.app.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.taskflow.app.data.local.TaskDao
import com.taskflow.app.domain.model.Task
import com.taskflow.app.domain.model.TaskStatus
import com.taskflow.app.domain.scheduler.ReminderScheduler
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AlarmReminderScheduler @Inject constructor(
    @ApplicationContext private val context: Context,
    private val taskDao: TaskDao
) : ReminderScheduler {

    private val alarmManager: AlarmManager
        get() = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    override fun schedule(task: Task) {
        val triggerAt = task.reminderTime ?: return
        if (task.status == TaskStatus.COMPLETED || triggerAt <= System.currentTimeMillis()) {
            cancel(task.id)
            return
        }

        val pendingIntent = buildPendingIntent(task.id)
        val canExact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }

        if (canExact) {
            alarmManager.setExactAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerAt,
                pendingIntent
            )
        } else {
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerAt,
                pendingIntent
            )
        }
    }

    override fun cancel(taskId: Long) {
        alarmManager.cancel(buildPendingIntent(taskId))
    }

    override suspend fun rescheduleAll() {
        val now = System.currentTimeMillis()
        val tasks = taskDao.getTasksWithActiveReminders(now).map { it.toDomain() }
        tasks.forEach { schedule(it) }
    }

    private fun buildPendingIntent(taskId: Long): PendingIntent {
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            putExtra(NotificationHelper.EXTRA_TASK_ID, taskId)
        }
        return PendingIntent.getBroadcast(
            context,
            taskId.toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
