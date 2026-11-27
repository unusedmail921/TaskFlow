package com.taskflow.app.ui.screens.settings

import android.content.ContentResolver
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.taskflow.app.data.local.SettingsDataStore
import com.taskflow.app.data.local.UserSettings
import com.taskflow.app.data.updater.AppUpdateManager
import com.taskflow.app.data.updater.UpdateInfo
import com.taskflow.app.domain.model.ThemeMode
import com.taskflow.app.domain.repository.TaskRepository
import com.taskflow.app.domain.security.PinHasher
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

sealed class SettingsEvent {
    data class ExportSuccess(val count: Int) : SettingsEvent()
    data class ImportSuccess(val count: Int) : SettingsEvent()
    data class Error(val message: String) : SettingsEvent()
    data class InfoMessage(val message: String) : SettingsEvent()
}

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val settingsDataStore: SettingsDataStore,
    private val taskRepository: TaskRepository,
    private val appUpdateManager: AppUpdateManager
) : ViewModel() {

    val settings: StateFlow<UserSettings> = settingsDataStore.settings.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = UserSettings()
    )

    private val _events = MutableSharedFlow<SettingsEvent>()
    val events = _events.asSharedFlow()

    private val _isCheckingUpdate = MutableStateFlow(false)
    val isCheckingUpdate: StateFlow<Boolean> = _isCheckingUpdate.asStateFlow()

    private val _pendingUpdate = MutableStateFlow<UpdateInfo?>(null)
    val pendingUpdate: StateFlow<UpdateInfo?> = _pendingUpdate.asStateFlow()

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { settingsDataStore.setThemeMode(mode) }
    }

    fun setBiometricEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsDataStore.setBiometricEnabled(enabled) }
    }

    fun setPin(pin: String) {
        viewModelScope.launch {
            val salt = PinHasher.generateSalt()
            val hash = PinHasher.hashPin(pin, salt)
            settingsDataStore.setPinCredentials(hash, salt)
        }
    }

    fun disablePinLock() {
        viewModelScope.launch { settingsDataStore.clearPinCredentials() }
    }

    fun setDefaultReminderOffset(minutes: Int) {
        viewModelScope.launch { settingsDataStore.setDefaultReminderOffset(minutes) }
    }

    fun checkForUpdate(onNoUpdate: (String) -> Unit) {
        viewModelScope.launch {
            _isCheckingUpdate.value = true
            val info = appUpdateManager.checkForUpdates()
            _isCheckingUpdate.value = false
            if (info.hasUpdate) {
                _pendingUpdate.value = info
            } else {
                onNoUpdate(info.currentVersion)
            }
        }
    }

    fun dismissUpdateDialog() {
        _pendingUpdate.value = null
    }

    fun startDownloadAndInstall(url: String) {
        _pendingUpdate.value = null
        appUpdateManager.downloadAndInstallApk(url)
    }

    fun exportTasks(contentResolver: ContentResolver, uri: Uri) {
        viewModelScope.launch {
            runCatching {
                val json = taskRepository.exportToJson()
                val count = Regex("\"title\"").findAll(json).count()
                withContext(Dispatchers.IO) {
                    contentResolver.openOutputStream(uri)?.use { stream ->
                        stream.write(json.toByteArray(Charsets.UTF_8))
                    } ?: error("Unable to open output stream")
                }
                count
            }.onSuccess { count ->
                _events.emit(SettingsEvent.ExportSuccess(count))
            }.onFailure { err ->
                _events.emit(SettingsEvent.Error(err.message ?: "Unknown error"))
            }
        }
    }

    fun importTasks(contentResolver: ContentResolver, uri: Uri) {
        viewModelScope.launch {
            runCatching {
                val json = withContext(Dispatchers.IO) {
                    contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                        ?: error("Unable to open input stream")
                }
                taskRepository.importFromJson(json)
            }.onSuccess { count ->
                _events.emit(SettingsEvent.ImportSuccess(count))
            }.onFailure { err ->
                _events.emit(SettingsEvent.Error(err.message ?: "Invalid JSON"))
            }
        }
    }
}
