package ru.piluli.app.ui.updates

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import ru.piluli.app.R
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import ru.piluli.app.data.UpdateRepository
import ru.piluli.app.ui.components.BotanicalBackground
import ru.piluli.app.ui.components.honorBottomInset
import ru.piluli.app.ui.components.OutlinedPillButton
import ru.piluli.app.ui.components.PillButton
import ru.piluli.app.ui.components.SectionCard
import ru.piluli.app.ui.components.SectionHeader
import ru.piluli.app.util.formatBytes

@Composable
fun UpdatesScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: UpdatesViewModel = viewModel {
        UpdatesViewModel(checkNotNull(this[APPLICATION_KEY]), UpdateRepository())
    },
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        viewModel.refreshInstallPermission()
    }
    LaunchedEffect(Unit) {
        viewModel.messages.collect { message ->
            snackbarHostState.showSnackbar(context.getString(message))
        }
    }

    BotanicalBackground(modifier = modifier) {
        Box(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 14.dp)
                    .honorBottomInset(),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.common_back),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Column {
                        Text(
                            text = stringResource(R.string.updates_title),
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        Text(
                            text = stringResource(R.string.updates_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SectionHeader(
                        text = stringResource(R.string.updates_version_section),
                        modifier = Modifier.padding(horizontal = 4.dp),
                    )
                    SectionCard(contentPadding = PaddingValues(vertical = 4.dp)) {
                        UpdateInfoRow(
                            icon = { UpdateIcon(Icons.Rounded.SystemUpdate) },
                            title = stringResource(R.string.updates_current_version),
                            value = state.currentVersion,
                        )
                        Divider()
                        Text(
                            text = stringResource(R.string.updates_manual_note),
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SectionHeader(
                        text = stringResource(R.string.updates_section),
                        modifier = Modifier.padding(horizontal = 4.dp),
                    )
                    SectionCard {
                        when (val status = state.status) {
                            UpdateStatus.Idle -> IdleContent()
                            UpdateStatus.Checking -> MessageContent(
                                icon = Icons.Rounded.CloudDownload,
                                title = stringResource(R.string.updates_checking),
                                body = stringResource(R.string.updates_checking_body),
                            )
                            UpdateStatus.UpToDate -> MessageContent(
                                icon = Icons.Rounded.CheckCircle,
                                title = stringResource(R.string.updates_up_to_date),
                                body = stringResource(R.string.updates_up_to_date_body),
                            )
                            is UpdateStatus.Available -> AvailableContent(
                                version = status.info.versionName,
                                size = status.info.sizeBytes,
                                notes = status.info.notes,
                            )
                            is UpdateStatus.Downloading -> DownloadingContent(
                                version = status.info.versionName,
                                progress = status.progress,
                            )
                            is UpdateStatus.Ready -> ReadyContent(
                                version = status.info.versionName,
                                canInstall = state.canInstallPackages,
                            )
                            is UpdateStatus.Failed -> FailedContent(
                                message = status.message,
                                stage = status.stage,
                            )
                        }

                        Spacer(Modifier.height(16.dp))
                        when (val status = state.status) {
                            UpdateStatus.Idle,
                            UpdateStatus.UpToDate,
                            is UpdateStatus.Failed,
                            -> PillButton(
                                text = stringResource(R.string.updates_check),
                                onClick = viewModel::checkForUpdates,
                            )
                            UpdateStatus.Checking,
                            is UpdateStatus.Downloading,
                            -> PillButton(
                                text = stringResource(R.string.updates_check),
                                onClick = {},
                                enabled = false,
                            )
                            is UpdateStatus.Available -> PillButton(
                                text = stringResource(R.string.updates_download),
                                onClick = viewModel::downloadUpdate,
                                icon = Icons.Rounded.CloudDownload,
                            )
                            is UpdateStatus.Ready -> {
                                if (state.canInstallPackages) {
                                    PillButton(
                                        text = stringResource(R.string.updates_install),
                                        onClick = viewModel::installDownloadedUpdate,
                                        icon = Icons.Rounded.SystemUpdate,
                                    )
                                } else {
                                    OutlinedPillButton(
                                        text = stringResource(R.string.updates_allow_install),
                                        onClick = viewModel::openInstallPermissionSettings,
                                    )
                                    Spacer(Modifier.height(8.dp))
                                    Text(
                                        text = stringResource(R.string.updates_allow_install_note),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }

                Text(
                    text = stringResource(R.string.updates_signature_note),
                    modifier = Modifier.padding(horizontal = 4.dp),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(8.dp))
            }

            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(16.dp),
            )
        }
    }
}

@Composable
private fun IdleContent() {
    MessageContent(
        icon = Icons.Rounded.CloudDownload,
        title = stringResource(R.string.updates_idle_title),
        body = stringResource(R.string.updates_idle_body),
    )
}

@Composable
private fun MessageContent(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    body: String,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        UpdateIcon(icon)
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = body,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun AvailableContent(version: String, size: Long, notes: String) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            UpdateIcon(Icons.Rounded.SystemUpdate)
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = stringResource(R.string.updates_available, version),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                if (size > 0) {
                    Text(
                        text = stringResource(R.string.updates_size, formatBytes(size)),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        if (notes.isNotBlank()) {
            Text(
                text = notes,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun DownloadingContent(version: String, progress: Float) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = stringResource(R.string.updates_downloading, version),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        LinearProgressIndicator(
            progress = { progress.coerceIn(0f, 1f) },
            modifier = Modifier.fillMaxWidth(),
            color = MaterialTheme.colorScheme.primary,
            trackColor = MaterialTheme.colorScheme.surfaceVariant,
        )
        Text(
            text = stringResource(R.string.updates_downloading_progress, (progress * 100).toInt()),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun ReadyContent(version: String, canInstall: Boolean) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            UpdateIcon(Icons.Rounded.CheckCircle)
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = stringResource(R.string.updates_ready, version),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = if (canInstall) {
                        stringResource(R.string.updates_ready_body)
                    } else {
                        stringResource(R.string.updates_ready_permission_body)
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun FailedContent(message: String?, stage: UpdateFailureStage) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            UpdateIcon(Icons.Rounded.ErrorOutline)
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = stringResource(
                        if (stage == UpdateFailureStage.DOWNLOAD) {
                            R.string.updates_download_failed
                        } else {
                            R.string.updates_failed
                        },
                    ),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = stringResource(R.string.updates_failed_body),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (!message.isNullOrBlank()) {
                    Text(
                        text = message,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Start,
                    )
                }
            }
        }
    }
}

@Composable
private fun UpdateInfoRow(
    icon: @Composable () -> Unit,
    title: String,
    value: String,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        icon()
        Text(
            text = title,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun UpdateIcon(icon: androidx.compose.ui.graphics.vector.ImageVector) {
    androidx.compose.material3.Surface(
        shape = androidx.compose.foundation.shape.CircleShape,
        color = MaterialTheme.colorScheme.primaryContainer,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier
                .padding(8.dp)
                .size(20.dp),
            tint = MaterialTheme.colorScheme.primary,
        )
    }
}

@Composable
private fun Divider() {
    HorizontalDivider(
        modifier = Modifier.padding(horizontal = 16.dp),
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
    )
}
