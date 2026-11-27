package com.taskflow.app.ui.screens.taskedit

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.taskflow.app.data.local.SettingsDataStore
import com.taskflow.app.domain.model.RepeatOption
import com.taskflow.app.domain.model.Task
import com.taskflow.app.domain.model.TaskCategory
import com.taskflow.app.domain.model.TaskPriority
import com.taskflow.app.domain.model.TaskStatus
import com.taskflow.app.domain.repository.TaskRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class TaskEditUiState(
    val isEditMode: Boolean = false,
    val title: String = "",
    val titleError: Boolean = false,
    val description: String = "",
    val category: TaskCategory = TaskCategory.PERSONAL,
    val dueDateTime: Long? = null,
    val priority: TaskPriority = TaskPriority.MEDIUM,
    val repeatOption: RepeatOption = RepeatOption.NONE,
    val reminderTime: Long? = null,
    val existingTask: Task? = null,
    val isSaving: Boolean = false
)

@HiltViewModel
class TaskEditViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repository: TaskRepository,
    private val settingsDataStore: SettingsDataStore
) : ViewModel() {

    private val taskId: Long = savedStateHandle.get<Long>("taskId") ?: -1L
    private val _uiState = MutableStateFlow(TaskEditUiState(isEditMode = taskId > 0L))
    val uiState: StateFlow<TaskEditUiState> = _uiState.asStateFlow()

    init {
        if (taskId > 0L) {
            viewModelScope.launch {
                val task = repository.getTaskById(taskId)
                if (task != null) {
                    _uiState.update {
                        it.copy(
                            isEditMode = true,
                            title = task.title,
                            description = task.description,
                            category = task.category,
                            dueDateTime = task.dueDateTime,
                            priority = task.priority,
                            repeatOption = task.repeatOption,
                            reminderTime = task.reminderTime,
                            existingTask = task
                        )
                    }
                }
            }
        }
    }

    fun onTitleChange(value: String) {
        _uiState.update { it.copy(title = value, titleError = false) }
    }

    fun onDescriptionChange(value: String) {
        _uiState.update { it.copy(description = value) }
    }

    fun onCategoryChange(category: TaskCategory) {
        _uiState.update { it.copy(category = category) }
    }

    fun onPriorityChange(priority: TaskPriority) {
        _uiState.update { it.copy(priority = priority) }
    }

    fun onRepeatChange(repeatOption: RepeatOption) {
        _uiState.update { it.copy(repeatOption = repeatOption) }
    }

    fun onDueDateTimeChange(epochMillis: Long?) {
        viewModelScope.launch {
            val currentReminder = _uiState.value.reminderTime
            val offsetMinutes = settingsDataStore.settings.first().defaultReminderOffsetMinutes
            val autoReminder = if (epochMillis != null && currentReminder == null) {
                (epochMillis - offsetMinutes * 60_000L).takeIf { it > System.currentTimeMillis() }
            } else {
                currentReminder
            }
            _uiState.update {
                it.copy(dueDateTime = epochMillis, reminderTime = autoReminder)
            }
        }
    }

    fun onReminderTimeChange(epochMillis: Long?) {
        _uiState.update { it.copy(reminderTime = epochMillis) }
    }

    fun saveTask(onSaved: (Long) -> Unit) {
        val current = _uiState.value
        val trimmedTitle = current.title.trim()
        if (trimmedTitle.isEmpty()) {
            _uiState.update { it.copy(titleError = true) }
            return
        }
        _uiState.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            val existing = current.existingTask
            val savedId = if (existing != null) {
                val updated = existing.copy(
                    title = trimmedTitle,
                    description = current.description.trim(),
                    category = current.category,
                    dueDateTime = current.dueDateTime,
                    priority = current.priority,
                    repeatOption = current.repeatOption,
                    reminderTime = current.reminderTime
                )
                repository.updateTask(updated)
                updated.id
            } else {
                val newTask = Task(
                    title = trimmedTitle,
                    description = current.description.trim(),
                    category = current.category,
                    dueDateTime = current.dueDateTime,
                    priority = current.priority,
                    repeatOption = current.repeatOption,
                    reminderTime = current.reminderTime,
                    status = TaskStatus.PENDING
                )
                repository.createTask(newTask)
            }
            _uiState.update { it.copy(isSaving = false) }
            onSaved(savedId)
        }
    }
}
