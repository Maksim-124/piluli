package ru.piluli.app.ui.appearance

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import ru.piluli.app.R
import ru.piluli.app.domain.AppTheme
import ru.piluli.app.domain.CalendarAnimation
import ru.piluli.app.domain.CustomTheme
import ru.piluli.app.domain.IntakeIcon
import ru.piluli.app.domain.ThemeMode
import ru.piluli.app.ui.AppViewModelProvider
import ru.piluli.app.ui.components.BotanicalBackground
import ru.piluli.app.ui.components.honorBottomInset
import ru.piluli.app.ui.components.IntakeIconMark
import ru.piluli.app.ui.components.IntakeIconPickerDialog
import ru.piluli.app.ui.components.OutlinedPillButton
import ru.piluli.app.ui.components.SectionCard
import ru.piluli.app.ui.components.SectionHeader
import ru.piluli.app.ui.theme.appCardColor
import ru.piluli.app.ui.theme.colorsFor
import ru.piluli.app.ui.theme.previewColors
import ru.piluli.app.ui.theme.toThemeColor

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AppearanceScreen(
    onBack: () -> Unit,
    onCreateTheme: () -> Unit,
    onEditPreset: (AppTheme) -> Unit,
    onEditCustomTheme: (String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: AppearanceViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val iconImporting by viewModel.iconImporting.collectAsStateWithLifecycle()
    val iconError by viewModel.iconError.collectAsStateWithLifecycle()
    var deleteTheme by remember { mutableStateOf<CustomTheme?>(null) }
    var showIconPicker by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        viewModel.iconImported.collect { showIconPicker = false }
    }
    val customThemes = settings.customThemes.filterNot { it.id.startsWith("preset_") }
    val presetOverrides = settings.customThemes
        .filter { it.id.startsWith("preset_") }
        .associateBy { it.id }

    BotanicalBackground(modifier = modifier) {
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
                Text(
                    text = stringResource(R.string.appearance_title),
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionHeader(
                    text = stringResource(R.string.appearance_intake_icon_section),
                    modifier = Modifier.padding(horizontal = 4.dp),
                )
                SectionCard(contentPadding = PaddingValues(8.dp)) {
                    Surface(
                        onClick = {
                            viewModel.clearIconError()
                            showIconPicker = true
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.medium,
                        color = appCardColor(),
                        border = BorderStroke(
                            1.dp,
                            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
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
                                    icon = settings.intakeIcon,
                                    customImage = settings.intakeIconImage,
                                    modifier = Modifier.size(44.dp),
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = intakeIconLabel(settings.intakeIcon),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = stringResource(R.string.appearance_intake_icon_desc),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Icon(
                                imageVector = Icons.Rounded.ChevronRight,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionHeader(
                    text = stringResource(R.string.appearance_theme_section),
                    modifier = Modifier.padding(horizontal = 4.dp),
                )
                SectionCard(contentPadding = PaddingValues(8.dp)) {
                    AppTheme.entries.forEachIndexed { index, theme ->
                        val presetId = "preset_${theme.name}"
                        ThemeOption(
                            theme = theme,
                            customized = presetOverrides[presetId],
                            selected = settings.activeThemeId == theme.name ||
                                settings.activeThemeId == presetId,
                            onClick = {
                                viewModel.setTheme(presetOverrides[presetId]?.id ?: theme.name)
                            },
                            onEdit = { onEditPreset(theme) },
                        )
                        if (index != AppTheme.entries.lastIndex) {
                            Spacer(Modifier.size(4.dp))
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionHeader(
                    text = stringResource(R.string.appearance_my_themes),
                    modifier = Modifier.padding(horizontal = 4.dp),
                )
                if (customThemes.isEmpty()) {
                    SectionCard {
                        Text(
                            text = stringResource(R.string.appearance2_no_themes_title),
                            style = MaterialTheme.typography.titleSmall,
                        )
                        Spacer(Modifier.size(4.dp))
                        Text(
                            text = stringResource(R.string.appearance2_no_themes_body),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                } else {
                    SectionCard(contentPadding = PaddingValues(8.dp)) {
                        customThemes.forEachIndexed { index, theme ->
                            CustomThemeOption(
                                theme = theme,
                                selected = settings.activeThemeId == theme.id,
                                onClick = { viewModel.setTheme(theme.id) },
                                onEdit = { onEditCustomTheme(theme.id) },
                                onDelete = { deleteTheme = theme },
                            )
                            if (index != customThemes.lastIndex) {
                                Spacer(Modifier.size(4.dp))
                            }
                        }
                    }
                }
                OutlinedPillButton(
                    text = stringResource(R.string.appearance_create_theme),
                    onClick = onCreateTheme,
                    modifier = Modifier.padding(horizontal = 4.dp),
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionHeader(
                    text = stringResource(R.string.appearance_mode_section),
                    modifier = Modifier.padding(horizontal = 4.dp),
                )
                SectionCard(contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp)) {
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        ThemeMode.entries.forEach { mode ->
                            FilterChip(
                                selected = settings.themeMode == mode,
                                onClick = { viewModel.setThemeMode(mode) },
                                label = {
                                    Text(
                                        text = modeLabel(mode),
                                        style = MaterialTheme.typography.labelMedium,
                                    )
                                },
                                leadingIcon = if (settings.themeMode == mode) {
                                    {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    }
                                } else {
                                    null
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                    selectedLeadingIconColor = MaterialTheme.colorScheme.primary,
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = settings.themeMode == mode,
                                    borderColor = MaterialTheme.colorScheme.outlineVariant,
                                    selectedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f),
                                ),
                            )
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionHeader(
                    text = stringResource(R.string.appearance_calendar_section),
                    modifier = Modifier.padding(horizontal = 4.dp),
                )
                SectionCard(contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp)) {
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        CalendarAnimation.entries.forEach { mode ->
                            FilterChip(
                                selected = settings.calendarAnimation == mode,
                                onClick = { viewModel.setCalendarAnimation(mode) },
                                label = {
                                    Text(
                                        text = calendarAnimationLabel(mode),
                                        style = MaterialTheme.typography.labelMedium,
                                    )
                                },
                                leadingIcon = if (settings.calendarAnimation == mode) {
                                    {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    }
                                } else {
                                    null
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                    selectedLeadingIconColor = MaterialTheme.colorScheme.primary,
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = settings.calendarAnimation == mode,
                                    borderColor = MaterialTheme.colorScheme.outlineVariant,
                                    selectedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f),
                                ),
                            )
                        }
                    }
                }
                Text(
                    text = stringResource(R.string.calendar_animation_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 4.dp),
                )
            }

            Text(
                text = stringResource(R.string.appearance_note),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 4.dp),
            )
            Spacer(Modifier.size(8.dp))
        }
    }

    if (showIconPicker) {
        IntakeIconPickerDialog(
            current = settings.intakeIcon,
            customImage = settings.intakeIconImage,
            importing = iconImporting,
            hasError = iconError,
            onDismiss = {
                viewModel.clearIconError()
                showIconPicker = false
            },
            onSelect = { icon ->
                viewModel.clearIconError()
                viewModel.setIntakeIcon(icon)
                showIconPicker = false
            },
            onPickImage = viewModel::importIntakeIcon,
        )
    }

    deleteTheme?.let { theme ->
        AlertDialog(
            onDismissRequest = { deleteTheme = null },
            title = { Text(stringResource(R.string.appearance_delete_theme_title)) },
            text = { Text(stringResource(R.string.appearance_delete_theme_body, theme.name)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.deleteCustomTheme(theme.id)
                        deleteTheme = null
                    },
                ) { Text(stringResource(R.string.common_delete)) }
            },
            dismissButton = {
                TextButton(onClick = { deleteTheme = null }) {
                    Text(stringResource(R.string.common_cancel))
                }
            },
        )
    }
}

@Composable
private fun ThemeOption(
    theme: AppTheme,
    customized: CustomTheme?,
    selected: Boolean,
    onClick: () -> Unit,
    onEdit: () -> Unit,
) {
    val colors = customized?.let {
        listOf(
            it.light.primary.toThemeColor(),
            it.light.secondary.toThemeColor(),
            it.light.tertiary.toThemeColor(),
            it.light.background.toThemeColor(),
        )
    } ?: theme.previewColors()
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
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
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                colors.forEach { color ->
                    Box(
                        modifier = Modifier
                            .size(18.dp)
                            .clip(CircleShape)
                            .background(color),
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = themeTitle(theme),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = if (customized != null) {
                        stringResource(R.string.appearance2_desc_modified, themeDescription(theme))
                    } else {
                        themeDescription(theme)
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (selected) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
            IconButton(onClick = onEdit) {
                Icon(
                    imageVector = Icons.Rounded.Edit,
                    contentDescription = stringResource(R.string.theme2_edit),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

@Composable
private fun CustomThemeOption(
    theme: CustomTheme,
    selected: Boolean,
    onClick: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    val colors = theme.colorsFor(false)
    val swatches = listOf(
        colors.primary.toThemeColor(),
        colors.secondary.toThemeColor(),
        colors.tertiary.toThemeColor(),
        colors.background.toThemeColor(),
    )
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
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
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                swatches.forEach { color ->
                    Box(
                        modifier = Modifier
                            .size(16.dp)
                            .clip(CircleShape)
                            .background(color)
                            .border(
                                1.dp,
                                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                                CircleShape,
                            ),
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = theme.name,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                )
                Text(
                    text = stringResource(R.string.appearance_custom_theme),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                )
            }
            if (selected) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp),
                )
            }
            IconButton(
                onClick = onEdit,
                modifier = Modifier.size(34.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Edit,
                    contentDescription = stringResource(R.string.theme2_edit),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(17.dp),
                )
            }
            IconButton(
                onClick = onDelete,
                modifier = Modifier.size(34.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Delete,
                    contentDescription = stringResource(R.string.theme2_delete),
                    tint = MaterialTheme.colorScheme.tertiary,
                    modifier = Modifier.size(17.dp),
                )
            }
        }
    }
}

@Composable
private fun themeTitle(theme: AppTheme): String = stringResource(
    when (theme) {
        AppTheme.SAGE -> R.string.theme_sage
        AppTheme.BURGUNDY -> R.string.theme_burgundy
        AppTheme.LAVENDER -> R.string.theme_lavender
    },
)

@Composable
private fun themeDescription(theme: AppTheme): String = stringResource(
    when (theme) {
        AppTheme.SAGE -> R.string.theme_sage_desc
        AppTheme.BURGUNDY -> R.string.theme_burgundy_desc
        AppTheme.LAVENDER -> R.string.theme_lavender_desc
    },
)

@Composable
private fun modeLabel(mode: ThemeMode): String = stringResource(
    when (mode) {
        ThemeMode.SYSTEM -> R.string.theme_mode_system
        ThemeMode.LIGHT -> R.string.theme_mode_light
        ThemeMode.DARK -> R.string.theme_mode_dark
    },
)

@Composable
private fun intakeIconLabel(icon: IntakeIcon): String = stringResource(
    when (icon) {
        IntakeIcon.APP_ICON -> R.string.intake_icon_app
        IntakeIcon.LEGACY -> R.string.intake_icon_legacy
        IntakeIcon.PILL -> R.string.intake_icon_pill
        IntakeIcon.CUSTOM -> R.string.intake_icon_custom
    },
)

@Composable
private fun calendarAnimationLabel(mode: CalendarAnimation): String = stringResource(
    when (mode) {
        CalendarAnimation.AUTO -> R.string.calendar_animation_auto
        CalendarAnimation.PAGER -> R.string.calendar_animation_pager
        CalendarAnimation.ECONOMY -> R.string.calendar_animation_economy
    },
)
