package com.taskflow.app.ui.screens.tasklist

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.taskflow.app.domain.model.SortOption
import com.taskflow.app.domain.model.Task
import com.taskflow.app.domain.model.TaskFilter
import com.taskflow.app.domain.model.TaskHistory
import com.taskflow.app.domain.model.TaskStatus
import com.taskflow.app.domain.repository.TaskRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class TaskListUiState(
    val tasks: List<Task> = emptyList(),
    val selectedFilter: TaskFilter = TaskFilter.ALL,
    val searchQuery: String = "",
    val sortOption: SortOption = SortOption.DUE_DATE,
    val totalTaskCount: Int = 0
)

private data class DeletedTaskBackup(
    val task: Task,
    val history: List<TaskHistory>
)

@HiltViewModel
class TaskListViewModel @Inject constructor(
    private val repository: TaskRepository
) : ViewModel() {

    private val selectedFilter = MutableStateFlow(TaskFilter.ALL)
    private val searchQuery = MutableStateFlow("")
    private val sortOption = MutableStateFlow(SortOption.DUE_DATE)
    private var lastDeleted: DeletedTaskBackup? = null

    val uiState: StateFlow<TaskListUiState> = combine(
        repository.observeAllTasks(),
        selectedFilter,
        searchQuery,
        sortOption
    ) { allTasks, filter, query, sort ->
        val now = System.currentTimeMillis()
        val filtered = allTasks.filter { task ->
            val matchesFilter = when (filter) {
                TaskFilter.ALL -> true
                TaskFilter.PENDING -> task.status == TaskStatus.PENDING && !task.isOverdue(now)
                TaskFilter.IN_PROGRESS -> task.status == TaskStatus.IN_PROGRESS && !task.isOverdue(now)
                TaskFilter.COMPLETED -> task.status == TaskStatus.COMPLETED
                TaskFilter.OVERDUE -> task.isOverdue(now)
            }
            val matchesQuery = query.isBlank() ||
                task.title.contains(query.trim(), ignoreCase = true)
            matchesFilter && matchesQuery
        }

        val sorted = when (sort) {
            SortOption.CUSTOM -> filtered.sortedWith(
                compareBy<Task> { it.orderIndex }
                    .thenByDescending { it.createdAt }
                    .thenBy { it.id }
            )
            SortOption.DUE_DATE -> filtered.sortedWith(
                compareBy<Task> { it.dueDateTime == null }
                    .thenBy { it.dueDateTime ?: Long.MAX_VALUE }
                    .thenByDescending { it.priority.weight }
            )
            SortOption.PRIORITY -> filtered.sortedWith(
                compareByDescending<Task> { it.priority.weight }
                    .thenBy { it.dueDateTime ?: Long.MAX_VALUE }
            )
            SortOption.CREATED_DATE -> filtered.sortedByDescending { it.createdAt }
        }

        TaskListUiState(
            tasks = sorted,
            selectedFilter = filter,
            searchQuery = query,
            sortOption = sort,
            totalTaskCount = allTasks.size
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = TaskListUiState()
    )

    fun setFilter(filter: TaskFilter) {
        selectedFilter.value = filter
    }

    fun setSearchQuery(query: String) {
        searchQuery.value = query
    }

    fun setSortOption(option: SortOption) {
        sortOption.value = option
    }

    fun moveTask(fromIndex: Int, toIndex: Int) {
        val currentTasks = uiState.value.tasks
        if (fromIndex !in currentTasks.indices || toIndex !in currentTasks.indices || fromIndex == toIndex) return
        val mutable = currentTasks.toMutableList()
        val moved = mutable.removeAt(fromIndex)
        mutable.add(toIndex, moved)
        if (sortOption.value != SortOption.CUSTOM) {
            sortOption.value = SortOption.CUSTOM
        }
        viewModelScope.launch {
            repository.reorderTasks(mutable.map { it.id })
        }
    }

    fun moveTaskUp(taskId: Long) {
        val list = uiState.value.tasks
        val index = list.indexOfFirst { it.id == taskId }
        if (index > 0) {
            moveTask(index, index - 1)
        }
    }

    fun moveTaskDown(taskId: Long) {
        val list = uiState.value.tasks
        val index = list.indexOfFirst { it.id == taskId }
        if (index >= 0 && index < list.size - 1) {
            moveTask(index, index + 1)
        }
    }

    fun startTask(taskId: Long) {
        viewModelScope.launch { repository.startTask(taskId) }
    }

    fun completeTask(taskId: Long) {
        viewModelScope.launch { repository.completeTask(taskId) }
    }

    fun reopenTask(taskId: Long) {
        viewModelScope.launch { repository.reopenTask(taskId) }
    }

    fun deleteTask(task: Task) {
        viewModelScope.launch {
            val history = repository.getHistoryForTaskOnce(task.id)
            lastDeleted = DeletedTaskBackup(task, history)
            repository.deleteTask(task.id)
        }
    }

    fun undoDelete() {
        val backup = lastDeleted ?: return
        lastDeleted = null
        viewModelScope.launch {
            repository.restoreTask(backup.task, backup.history)
        }
    }
}
