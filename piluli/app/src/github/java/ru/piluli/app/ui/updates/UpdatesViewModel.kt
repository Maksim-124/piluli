package ru.piluli.app.ui.updates

import android.app.Application
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import java.io.File
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import ru.piluli.app.BuildConfig
import ru.piluli.app.R
import ru.piluli.app.data.UpdateRepository
import ru.piluli.app.domain.UpdateInfo
import ru.piluli.app.util.canInstallUnknownApps
import ru.piluli.app.util.installApk
import ru.piluli.app.util.openInstallPermissionSettings

enum class UpdateFailureStage {
    CHECK,
    DOWNLOAD,
}

sealed interface UpdateStatus {
    data object Idle : UpdateStatus
    data object Checking : UpdateStatus
    data object UpToDate : UpdateStatus
    data class Available(val info: UpdateInfo) : UpdateStatus
    data class Downloading(val info: UpdateInfo, val progress: Float) : UpdateStatus
    data class Ready(val info: UpdateInfo, val file: File) : UpdateStatus
    data class Failed(
        val message: String?,
        val stage: UpdateFailureStage,
    ) : UpdateStatus
}

data class UpdatesUiState(
    val currentVersion: String = BuildConfig.VERSION_NAME,
    val status: UpdateStatus = UpdateStatus.Idle,
    val canInstallPackages: Boolean = false,
)

class UpdatesViewModel(
    application: Application,
    private val repository: UpdateRepository,
) : ViewModel() {

    private val app = application
    private val _uiState = MutableStateFlow(
        UpdatesUiState(canInstallPackages = app.canInstallUnknownApps()),
    )
    val uiState: StateFlow<UpdatesUiState> = _uiState.asStateFlow()

    private val _messages = MutableSharedFlow<Int>(extraBufferCapacity = 2)
    val messages: SharedFlow<Int> = _messages

    private var downloadJob: Job? = null

    fun refreshInstallPermission() {
        _uiState.update { it.copy(canInstallPackages = app.canInstallUnknownApps()) }
    }

    fun checkForUpdates() {
        val status = _uiState.value.status
        if (status is UpdateStatus.Checking || status is UpdateStatus.Downloading) return

        _uiState.update { it.copy(status = UpdateStatus.Checking) }
        viewModelScope.launch {
            repository.fetchManifest(BuildConfig.UPDATE_MANIFEST_URL)
                .onSuccess { info ->
                    val status = if (info.versionCode > BuildConfig.VERSION_CODE) {
                        UpdateStatus.Available(info)
                    } else {
                        UpdateStatus.UpToDate
                    }
                    _uiState.update { it.copy(status = status) }
                }
                .onFailure { error ->
                    _uiState.update {
                        it.copy(
                            status = UpdateStatus.Failed(
                                message = error.userMessage(),
                                stage = UpdateFailureStage.CHECK,
                            ),
                        )
                    }
                }
        }
    }

    fun downloadUpdate() {
        val info = (_uiState.value.status as? UpdateStatus.Available)?.info ?: return
        if (downloadJob?.isActive == true) return

        downloadJob = viewModelScope.launch {
            _uiState.update { it.copy(status = UpdateStatus.Downloading(info, 0f)) }
            val target = File(app.cacheDir, "updates/piluli-${info.versionCode}.apk")
            repository.download(info, target) { progress ->
                _uiState.update { current ->
                    val downloading = current.status as? UpdateStatus.Downloading
                    if (downloading == null) {
                        current
                    } else {
                        current.copy(status = downloading.copy(progress = progress))
                    }
                }
            }.onSuccess { file ->
                _uiState.update { it.copy(status = UpdateStatus.Ready(info, file)) }
            }.onFailure { error ->
                target.delete()
                _uiState.update {
                    it.copy(
                        status = UpdateStatus.Failed(
                            message = error.userMessage(),
                            stage = UpdateFailureStage.DOWNLOAD,
                        ),
                    )
                }
            }
        }
    }

    fun installDownloadedUpdate() {
        val ready = _uiState.value.status as? UpdateStatus.Ready ?: return
        if (!app.canInstallUnknownApps()) {
            openInstallPermissionSettings(app)
            return
        }
        if (!installApk(app, ready.file)) {
            _messages.tryEmit(R.string.updates_install_failed)
        }
    }

    fun openInstallPermissionSettings() {
        openInstallPermissionSettings(app)
    }

    private fun Throwable.userMessage(): String = when (this) {
        is UnknownHostException -> app.getString(R.string.updates2_error_no_internet)
        is SocketTimeoutException -> app.getString(R.string.updates2_error_timeout)
        else -> message ?: app.getString(R.string.updates2_error_unknown)
    }
}
