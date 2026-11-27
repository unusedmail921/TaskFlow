package com.taskflow.app.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.taskflow.app.domain.model.RepeatOption
import com.taskflow.app.domain.model.TaskStatus
import com.taskflow.app.domain.repository.TaskRepository
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.util.Calendar
import javax.inject.Inject

@AndroidEntryPoint
class ReminderReceiver : BroadcastReceiver() {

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
                val task = taskRepository.getTaskById(taskId)
                if (task != null && task.status != TaskStatus.COMPLETED) {
                    notificationHelper.showTaskReminder(task)
                    if (task.repeatOption != RepeatOption.NONE && task.reminderTime != null) {
                        val nextTime = computeNextOccurrence(task.reminderTime, task.repeatOption)
                        taskRepository.updateReminderTime(task.id, nextTime)
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    private fun computeNextOccurrence(currentMillis: Long, repeat: RepeatOption): Long {
        val cal = Calendar.getInstance().apply { timeInMillis = currentMillis }
        when (repeat) {
            RepeatOption.DAILY -> cal.add(Calendar.DAY_OF_YEAR, 1)
            RepeatOption.WEEKLY -> cal.add(Calendar.WEEK_OF_YEAR, 1)
            RepeatOption.MONTHLY -> cal.add(Calendar.MONTH, 1)
            RepeatOption.NONE -> Unit
        }
        return cal.timeInMillis
    }
}
