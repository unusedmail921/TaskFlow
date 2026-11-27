package com.taskflow.app.widget

import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Backspace
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Snooze
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.taskflow.app.MainActivity
import com.taskflow.app.R
import com.taskflow.app.data.local.SettingsDataStore
import com.taskflow.app.data.local.UserSettings
import com.taskflow.app.domain.model.Task
import com.taskflow.app.domain.model.TaskStatus
import com.taskflow.app.domain.repository.TaskRepository
import com.taskflow.app.domain.security.PinHasher
import com.taskflow.app.ui.components.DeleteConfirmDialog
import com.taskflow.app.ui.components.color
import com.taskflow.app.ui.components.formatDateTime
import com.taskflow.app.ui.components.icon
import com.taskflow.app.ui.components.labelRes
import com.taskflow.app.ui.components.statusColor
import com.taskflow.app.ui.theme.TaskFlowTheme
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import java.util.Calendar
import javax.inject.Inject

@AndroidEntryPoint
class TaskPopupActivity : FragmentActivity() {

    companion object {
        const val EXTRA_EDIT_TASK_ID = "extra_edit_task_id"
        const val EXTRA_TASK_ID = "extra_task_id"
    }

    @Inject
    lateinit var taskRepository: TaskRepository

    @Inject
    lateinit var bindingStore: WidgetBindingStore

    @Inject
    lateinit var settingsDataStore: SettingsDataStore

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val directTaskId = intent?.getLongExtra(EXTRA_TASK_ID, -1L) ?: -1L
        val appWidgetId = intent?.getIntExtra(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID
        ) ?: AppWidgetManager.INVALID_APPWIDGET_ID

        val binding = if (appWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
            bindingStore.getBinding(appWidgetId)
        } else {
            null
        }

        setContent {
            val settings by settingsDataStore.settings.collectAsStateWithLifecycle(UserSettings())
            val scope = rememberCoroutineScope()

            var task by remember { mutableStateOf<Task?>(null) }
            var loaded by remember { mutableStateOf(false) }
            var unlocked by remember { mutableStateOf(false) }
            var showDeleteConfirm by remember { mutableStateOf(false) }
            var showSnoozeOptions by remember { mutableStateOf(false) }

            val needsPin = settings.pinLockEnabled &&
                settings.pinHash != null &&
                settings.pinSalt != null &&
                !unlocked

            LaunchedEffect(directTaskId, binding) {
                task = when {
                    directTaskId > 0L -> taskRepository.getTaskById(directTaskId)
                    binding is WidgetBinding.TaskBinding -> taskRepository.getTaskById(binding.taskId)
                    binding is WidgetBinding.CategoryBinding -> taskRepository.getTopTaskForCategory(binding.category)
                    else -> null
                }
                loaded = true
            }

            TaskFlowTheme(themeMode = settings.themeMode) {
                if (showDeleteConfirm && task != null) {
                    DeleteConfirmDialog(
                        taskTitle = task!!.title,
                        onConfirm = {
                            val idToDelete = task!!.id
                            showDeleteConfirm = false
                            scope.launch {
                                taskRepository.deleteTask(idToDelete)
                                finish()
                            }
                        },
                        onDismiss = { showDeleteConfirm = false }
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = { finish() }
                        )
                        .padding(16.dp),
                    contentAlignment = Alignment.BottomCenter
                ) {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = {}
                            ),
                        shape = RoundedCornerShape(28.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surface
                        ),
                        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
                    ) {
                        if (needsPin) {
                            PinGateContent(
                                settings = settings,
                                onUnlocked = { unlocked = true },
                                onBiometricClick = {
                                    launchBiometricPrompt(
                                        onSuccess = { unlocked = true }
                                    )
                                },
                                onClose = { finish() }
                            )
                        } else if (!loaded) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(32.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(stringResource(R.string.app_name))
                            }
                        } else if (task == null) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text(
                                    text = stringResource(
                                        if (binding is WidgetBinding.CategoryBinding) {
                                            R.string.widget_no_tasks
                                        } else {
                                            R.string.widget_task_missing
                                        }
                                    ),
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Button(onClick = {
                                    startActivity(Intent(this@TaskPopupActivity, MainActivity::class.java))
                                    finish()
                                }) {
                                    Text(stringResource(R.string.action_add_task))
                                }
                            }
                        } else {
                            val currentTask = task!!
                            PopupTaskContent(
                                task = currentTask,
                                showSnoozeOptions = showSnoozeOptions,
                                onToggleSnooze = { showSnoozeOptions = !showSnoozeOptions },
                                onStart = {
                                    scope.launch {
                                        taskRepository.startTask(currentTask.id)
                                        task = taskRepository.getTaskById(currentTask.id)
                                    }
                                },
                                onComplete = {
                                    scope.launch {
                                        taskRepository.completeTask(currentTask.id)
                                        finish()
                                    }
                                },
                                onReopen = {
                                    scope.launch {
                                        taskRepository.reopenTask(currentTask.id)
                                        task = taskRepository.getTaskById(currentTask.id)
                                    }
                                },
                                onEdit = {
                                    val editIntent = Intent(this@TaskPopupActivity, MainActivity::class.java).apply {
                                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                                        putExtra(EXTRA_EDIT_TASK_ID, currentTask.id)
                                    }
                                    startActivity(editIntent)
                                    finish()
                                },
                                onDelete = { showDeleteConfirm = true },
                                onSnooze = { newReminder ->
                                    scope.launch {
                                        taskRepository.updateReminderTime(currentTask.id, newReminder)
                                        finish()
                                    }
                                },
                                onClose = { finish() }
                            )
                        }
                    }
                }
            }
        }
    }

    private fun launchBiometricPrompt(onSuccess: () -> Unit) {
        val biometricManager = BiometricManager.from(this)
        val canAuth = biometricManager.canAuthenticate(
            BiometricManager.Authenticators.BIOMETRIC_STRONG or
                BiometricManager.Authenticators.BIOMETRIC_WEAK
        )
        if (canAuth != BiometricManager.BIOMETRIC_SUCCESS) return

        val executor = ContextCompat.getMainExecutor(this)
        val prompt = BiometricPrompt(
            this,
            executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    super.onAuthenticationSucceeded(result)
                    onSuccess()
                }
            }
        )
        val info = BiometricPrompt.PromptInfo.Builder()
            .setTitle(getString(R.string.biometric_prompt_title))
            .setSubtitle(getString(R.string.biometric_prompt_subtitle))
            .setNegativeButtonText(getString(R.string.action_cancel))
            .build()
        prompt.authenticate(info)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PopupTaskContent(
    task: Task,
    showSnoozeOptions: Boolean,
    onToggleSnooze: () -> Unit,
    onStart: () -> Unit,
    onComplete: () -> Unit,
    onReopen: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onSnooze: (Long) -> Unit,
    onClose: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val catColor = task.category.color()
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(catColor.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = task.category.icon(),
                    contentDescription = null,
                    tint = catColor
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = task.title,
                    style = MaterialTheme.typography.titleLarge
                )
                val sColor = task.statusColor()
                Surface(
                    color = sColor.copy(alpha = 0.15f),
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Text(
                        text = stringResource(
                            if (task.isOverdue()) R.string.status_overdue else task.status.labelRes()
                        ),
                        color = sColor,
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            }
            IconButton(onClick = onClose) {
                Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.action_close))
            }
        }

        if (task.description.isNotBlank()) {
            Text(
                text = task.description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        task.dueDateTime?.let { due ->
            Text(
                text = "${stringResource(R.string.field_due_date)}: ${formatDateTime(due)}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (task.status == TaskStatus.PENDING) {
                FilledTonalButton(onClick = onStart) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(stringResource(R.string.action_start))
                }
            }
            if (task.status != TaskStatus.COMPLETED) {
                Button(onClick = onComplete) {
                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(stringResource(R.string.action_complete))
                }
            } else {
                FilledTonalButton(onClick = onReopen) {
                    Icon(Icons.Rounded.Replay, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(stringResource(R.string.action_reopen))
                }
            }

            OutlinedButton(onClick = onEdit) {
                Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text(stringResource(R.string.action_edit))
            }

            OutlinedButton(onClick = onToggleSnooze) {
                Icon(Icons.Rounded.Snooze, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text(stringResource(R.string.action_snooze))
            }

            OutlinedButton(
                onClick = onDelete,
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = MaterialTheme.colorScheme.error
                )
            ) {
                Icon(Icons.Rounded.Delete, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text(stringResource(R.string.action_delete))
            }
        }

        if (showSnoozeOptions) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilledTonalButton(
                    onClick = { onSnooze(System.currentTimeMillis() + 10 * 60_000L) },
                    modifier = Modifier.weight(1f)
                ) {
                    Text(stringResource(R.string.notification_action_snooze_10m))
                }
                FilledTonalButton(
                    onClick = { onSnooze(System.currentTimeMillis() + 60 * 60_000L) },
                    modifier = Modifier.weight(1f)
                ) {
                    Text(stringResource(R.string.notification_action_snooze_1h))
                }
                FilledTonalButton(
                    onClick = {
                        val cal = Calendar.getInstance().apply {
                            add(Calendar.DAY_OF_YEAR, 1)
                            set(Calendar.HOUR_OF_DAY, 9)
                            set(Calendar.MINUTE, 0)
                            set(Calendar.SECOND, 0)
                            set(Calendar.MILLISECOND, 0)
                        }
                        onSnooze(cal.timeInMillis)
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Text(stringResource(R.string.notification_action_snooze_tomorrow))
                }
            }
        }
    }
}

@Composable
private fun PinGateContent(
    settings: UserSettings,
    onUnlocked: () -> Unit,
    onBiometricClick: () -> Unit,
    onClose: () -> Unit
) {
    var enteredPin by remember { mutableStateOf("") }
    var showError by remember { mutableStateOf(false) }

    LaunchedEffect(enteredPin) {
        if (enteredPin.length == 4) {
            val hash = settings.pinHash ?: ""
            val salt = settings.pinSalt ?: ""
            if (PinHasher.verifyPin(enteredPin, hash, salt)) {
                onUnlocked()
            } else {
                showError = true
                enteredPin = ""
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Rounded.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Text(
                text = stringResource(R.string.pin_unlock_title),
                style = MaterialTheme.typography.titleLarge
            )
            IconButton(onClick = onClose) {
                Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.action_close))
            }
        }

        Text(
            text = if (showError) stringResource(R.string.pin_wrong) else stringResource(R.string.pin_unlock_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = if (showError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
        )

        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            repeat(4) { idx ->
                val filled = idx < enteredPin.length
                Box(
                    modifier = Modifier
                        .size(16.dp)
                        .clip(CircleShape)
                        .background(
                            if (filled) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.surfaceVariant
                        )
                )
            }
        }

        Spacer(Modifier.height(4.dp))

        val rows = listOf(
            listOf("1", "2", "3"),
            listOf("4", "5", "6"),
            listOf("7", "8", "9")
        )
        rows.forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                row.forEach { digit ->
                    FilledTonalButton(
                        onClick = {
                            showError = false
                            if (enteredPin.length < 4) enteredPin += digit
                        },
                        modifier = Modifier.size(60.dp),
                        shape = CircleShape
                    ) {
                        Text(digit, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            if (settings.biometricEnabled) {
                IconButton(
                    onClick = onBiometricClick,
                    modifier = Modifier.size(60.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Fingerprint,
                        contentDescription = stringResource(R.string.pin_use_biometric),
                        modifier = Modifier.size(30.dp)
                    )
                }
            } else {
                Spacer(Modifier.size(60.dp))
            }

            FilledTonalButton(
                onClick = {
                    showError = false
                    if (enteredPin.length < 4) enteredPin += "0"
                },
                modifier = Modifier.size(60.dp),
                shape = CircleShape
            ) {
                Text("0", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }

            IconButton(
                onClick = {
                    if (enteredPin.isNotEmpty()) enteredPin = enteredPin.dropLast(1)
                },
                modifier = Modifier.size(60.dp)
            ) {
                Icon(Icons.Rounded.Backspace, contentDescription = stringResource(R.string.clear))
            }
        }
    }
}
