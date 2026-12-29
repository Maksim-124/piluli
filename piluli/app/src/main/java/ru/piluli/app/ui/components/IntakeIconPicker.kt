package ru.piluli.app.ui.components

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import ru.piluli.app.R
import ru.piluli.app.domain.IntakeIcon
import ru.piluli.app.ui.theme.appCardColor

@Composable
fun IntakeIconPickerDialog(
    current: IntakeIcon,
    customImage: String?,
    importing: Boolean,
    hasError: Boolean,
    onDismiss: () -> Unit,
    onSelect: (IntakeIcon) -> Unit,
    onPickImage: (Uri) -> Unit,
) {
    val pickImage = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent(),
    ) { uri ->
        if (uri != null) onPickImage(uri)
    }

    Dialog(onDismissRequest = { if (!importing) onDismiss() }) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(26.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = stringResource(R.string.intake_icon_picker_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
                )
                IconOptionRow(
                    icon = IntakeIcon.APP_ICON,
                    title = stringResource(R.string.intake_icon_app),
                    subtitle = stringResource(R.string.intake_icon_app_desc),
                    selected = current == IntakeIcon.APP_ICON,
                    customImage = customImage,
                    enabled = !importing,
                    onClick = { onSelect(IntakeIcon.APP_ICON) },
                )
                IconOptionRow(
                    icon = IntakeIcon.LEGACY,
                    title = stringResource(R.string.intake_icon_legacy),
                    subtitle = stringResource(R.string.intake_icon_legacy_desc),
                    selected = current == IntakeIcon.LEGACY,
                    customImage = customImage,
                    enabled = !importing,
                    onClick = { onSelect(IntakeIcon.LEGACY) },
                )
                IconOptionRow(
                    icon = IntakeIcon.PILL,
                    title = stringResource(R.string.intake_icon_pill),
                    subtitle = stringResource(R.string.intake_icon_pill_desc),
                    selected = current == IntakeIcon.PILL,
                    customImage = customImage,
                    enabled = !importing,
                    onClick = { onSelect(IntakeIcon.PILL) },
                )
                IconOptionRow(
                    icon = IntakeIcon.CUSTOM,
                    title = stringResource(R.string.intake_icon_custom),
                    subtitle = stringResource(
                        if (customImage != null) {
                            R.string.intake_icon_custom_replace
                        } else {
                            R.string.intake_icon_custom_choose
                        },
                    ),
                    selected = current == IntakeIcon.CUSTOM,
                    customImage = customImage,
                    enabled = !importing,
                    trailing = when {
                        importing -> {
                            {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(22.dp),
                                    strokeWidth = 2.dp,
                                )
                            }
                        }
                        customImage != null -> {
                            {
                                IconButton(onClick = { pickImage.launch("image/*") }) {
                                    Icon(
                                        imageVector = Icons.Rounded.Edit,
                                        contentDescription = stringResource(
                                            R.string.intake_icon_custom_replace,
                                        ),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                        else -> null
                    },
                    onClick = {
                        if (customImage == null) {
                            pickImage.launch("image/*")
                        } else {
                            onSelect(IntakeIcon.CUSTOM)
                        }
                    },
                )
                if (importing) {
                    Text(
                        text = stringResource(R.string.intake_icon_importing),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 4.dp),
                    )
                }
                if (hasError) {
                    Text(
                        text = stringResource(R.string.intake_icon_error),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(horizontal = 4.dp),
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                ) {
                    TextButton(onClick = onDismiss, enabled = !importing) {
                        Text(stringResource(R.string.common_cancel))
                    }
                }
            }
        }
    }
}

@Composable
private fun IconOptionRow(
    icon: IntakeIcon,
    title: String,
    subtitle: String,
    selected: Boolean,
    customImage: String?,
    enabled: Boolean,
    onClick: () -> Unit,
    trailing: (@Composable () -> Unit)? = null,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = enabled, onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        color = if (selected) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
        } else {
            appCardColor()
        },
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
            },
        ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(modifier = Modifier.size(44.dp), contentAlignment = Alignment.Center) {
                IntakeIconMark(
                    icon = icon,
                    customImage = customImage,
                    modifier = Modifier.size(44.dp),
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (trailing != null) {
                trailing()
            } else if (selected) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = stringResource(R.string.intake_icon_selected),
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}
