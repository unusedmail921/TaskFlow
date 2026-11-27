package com.taskflow.app.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.taskflow.app.domain.repository.TaskRepository
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.util.Calendar
import javax.inject.Inject

@AndroidEntryPoint
class ReminderActionReceiver : BroadcastReceiver() {

    companion object {
        const val ACTION_MARK_DONE = "com.taskflow.app.ACTION_MARK_DONE"
        const val ACTION_SNOOZE_10M = "com.taskflow.app.ACTION_SNOOZE_10M"
        const val ACTION_SNOOZE_1H = "com.taskflow.app.ACTION_SNOOZE_1H"
        const val ACTION_SNOOZE_TOMORROW = "com.taskflow.app.ACTION_SNOOZE_TOMORROW"
    }

    @Inject
    lateinit var taskRepository: TaskRepository

    @Inject
    lateinit var notificationHelper: NotificationHelper

    override fun onReceive(context: Context, intent: Intent) {
        val taskId = intent.getLongExtra(NotificationHelper.EXTRA_TASK_ID, -1L)
        if (taskId <= 0L) return

        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                when (intent.action) {
                    ACTION_MARK_DONE -> {
                        taskRepository.completeTask(taskId)
                    }
                    ACTION_SNOOZE_10M -> {
                        val next = System.currentTimeMillis() + 10 * 60_000L
                        taskRepository.updateReminderTime(taskId, next)
                    }
                    ACTION_SNOOZE_1H -> {
                        val next = System.currentTimeMillis() + 60 * 60_000L
                        taskRepository.updateReminderTime(taskId, next)
                    }
                    ACTION_SNOOZE_TOMORROW -> {
                        val cal = Calendar.getInstance().apply {
                            add(Calendar.DAY_OF_YEAR, 1)
                            set(Calendar.HOUR_OF_DAY, 9)
                            set(Calendar.MINUTE, 0)
                            set(Calendar.SECOND, 0)
                            set(Calendar.MILLISECOND, 0)
                        }
                        taskRepository.updateReminderTime(taskId, cal.timeInMillis)
                    }
                }
                notificationHelper.cancelNotification(taskId)
            } finally {
                pendingResult.finish()
            }
        }
    }
}
