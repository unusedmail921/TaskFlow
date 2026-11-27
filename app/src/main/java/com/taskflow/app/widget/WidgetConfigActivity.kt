package com.taskflow.app.widget

import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.glance.appwidget.updateAll
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.taskflow.app.R
import com.taskflow.app.data.local.SettingsDataStore
import com.taskflow.app.data.local.UserSettings
import com.taskflow.app.domain.model.TaskCategory
import com.taskflow.app.domain.repository.TaskRepository
import com.taskflow.app.ui.components.icon
import com.taskflow.app.ui.components.labelRes
import com.taskflow.app.ui.theme.TaskFlowTheme
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class WidgetConfigActivity : ComponentActivity() {

    @Inject
    lateinit var taskRepository: TaskRepository

    @Inject
    lateinit var bindingStore: WidgetBindingStore

    @Inject
    lateinit var settingsDataStore: SettingsDataStore

    @OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setResult(RESULT_CANCELED)

        val appWidgetId = intent?.extras?.getInt(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID
        ) ?: AppWidgetManager.INVALID_APPWIDGET_ID

        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            finish()
            return
        }

        setContent {
            val settings by settingsDataStore.settings.collectAsStateWithLifecycle(UserSettings())
            val tasks by taskRepository.observeAllTasks().collectAsStateWithLifecycle(emptyList())
            val scope = rememberCoroutineScope()

            var bindToCategory by remember { mutableStateOf(false) }
            var selectedTaskId by remember { mutableStateOf<Long?>(null) }
            var selectedCategory by remember { mutableStateOf(TaskCategory.PERSONAL) }

            TaskFlowTheme(themeMode = settings.themeMode) {
                Scaffold(
                    topBar = {
                        TopAppBar(title = { Text(stringResource(R.string.widget_config_title)) })
                    }
                ) { padding ->
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(padding)
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                            SegmentedButton(
                                selected = !bindToCategory,
                                onClick = { bindToCategory = false },
                                shape = SegmentedButtonDefaults.itemShape(0, 2)
                            ) {
                                Text(stringResource(R.string.widget_config_bind_task))
                            }
                            SegmentedButton(
                                selected = bindToCategory,
                                onClick = { bindToCategory = true },
                                shape = SegmentedButtonDefaults.itemShape(1, 2)
                            ) {
                                Text(stringResource(R.string.widget_config_bind_category))
                            }
                        }

                        if (bindToCategory) {
                            FlowRow(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                TaskCategory.entries.forEach { category ->
                                    FilterChip(
                                        selected = selectedCategory == category,
                                        onClick = { selectedCategory = category },
                                        leadingIcon = { Icon(category.icon(), contentDescription = null) },
                                        label = { Text(stringResource(category.labelRes())) }
                                    )
                                }
                            }
                        } else {
                            if (tasks.isEmpty()) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .weight(1f),
                                    verticalArrangement = Arrangement.Center,
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = stringResource(R.string.empty_all_title),
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                }
                            } else {
                                LazyColumn(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    items(tasks, key = { it.id }) { task ->
                                        val isSelected = selectedTaskId == task.id
                                        Card(
                                            onClick = { selectedTaskId = task.id },
                                            colors = CardDefaults.cardColors(
                                                containerColor = if (isSelected) {
                                                    MaterialTheme.colorScheme.primaryContainer
                                                } else {
                                                    MaterialTheme.colorScheme.surfaceContainerLow
                                                }
                                            )
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(12.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                RadioButton(
                                                    selected = isSelected,
                                                    onClick = { selectedTaskId = task.id }
                                                )
                                                Text(
                                                    text = task.title,
                                                    style = MaterialTheme.typography.bodyLarge
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        Button(
                            onClick = {
                                if (bindToCategory) {
                                    bindingStore.saveCategoryBinding(appWidgetId, selectedCategory)
                                } else {
                                    val chosenId = selectedTaskId ?: tasks.firstOrNull()?.id
                                    if (chosenId != null) {
                                        bindingStore.saveTaskBinding(appWidgetId, chosenId)
                                    } else {
                                        bindingStore.saveCategoryBinding(appWidgetId, TaskCategory.PERSONAL)
                                    }
                                }
                                scope.launch {
                                    TaskFlowWidget().updateAll(this@WidgetConfigActivity)
                                    val resultIntent = Intent().apply {
                                        putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
                                    }
                                    setResult(RESULT_OK, resultIntent)
                                    finish()
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Text(stringResource(R.string.widget_config_save))
                        }
                    }
                }
            }
        }
    }
}
