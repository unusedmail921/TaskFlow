package com.taskflow.app.ui.screens.taskdetail

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.taskflow.app.domain.model.Task
import com.taskflow.app.domain.model.TaskHistory
import com.taskflow.app.domain.repository.TaskRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class TaskDetailUiState(
    val task: Task? = null,
    val history: List<TaskHistory> = emptyList(),
    val isLoading: Boolean = true
)

@HiltViewModel
class TaskDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repository: TaskRepository
) : ViewModel() {

    private val taskId: Long = checkNotNull(savedStateHandle["taskId"])

    val uiState: StateFlow<TaskDetailUiState> = combine(
        repository.observeTaskById(taskId),
        repository.observeTaskHistory(taskId)
    ) { task, history ->
        TaskDetailUiState(
            task = task,
            history = history,
            isLoading = false
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = TaskDetailUiState()
    )

    fun startTask() {
        viewModelScope.launch { repository.startTask(taskId) }
    }

    fun completeTask() {
        viewModelScope.launch { repository.completeTask(taskId) }
    }

    fun reopenTask() {
        viewModelScope.launch { repository.reopenTask(taskId) }
    }

    fun deleteTask(onDeleted: () -> Unit) {
        viewModelScope.launch {
            repository.deleteTask(taskId)
            onDeleted()
        }
    }
}
