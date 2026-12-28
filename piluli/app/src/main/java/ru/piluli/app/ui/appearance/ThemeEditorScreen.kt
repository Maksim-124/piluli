package ru.piluli.app.ui.appearance

import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import ru.piluli.app.PiluliApplication
import ru.piluli.app.R
import ru.piluli.app.data.ThemeBackgroundStore
import ru.piluli.app.domain.AppTheme
import ru.piluli.app.domain.CustomTheme
import ru.piluli.app.domain.ThemeColors
import ru.piluli.app.ui.components.BotanicalBackground
import ru.piluli.app.ui.components.honorLazyColumnBottomPadding
import ru.piluli.app.ui.components.PillButton
import ru.piluli.app.ui.components.SectionCard
import ru.piluli.app.ui.components.SectionHeader
import ru.piluli.app.ui.theme.LocalCardAlpha
import ru.piluli.app.ui.theme.Lora
import ru.piluli.app.ui.theme.presetThemeColors
import ru.piluli.app.ui.theme.toHexString
import ru.piluli.app.ui.theme.toThemeColor
import ru.piluli.app.util.BackgroundBlur

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ThemeEditorScreen(
    themeId: String,
    onBack: () -> Unit,
) {
    val app = LocalContext.current.applicationContext as PiluliApplication
    val repository = app.container.settingsRepository
    val scope = rememberCoroutineScope()
    var draft by remember { mutableStateOf<CustomTheme?>(null) }
    var isNew by remember { mutableStateOf(true) }
    var hadPresetOverride by remember { mutableStateOf(false) }
    var darkMode by remember { mutableStateOf(false) }
    var pickerRole by remember { mutableStateOf<ThemeRole?>(null) }
    var showDelete by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("") }
    var pendingBackgroundUri by remember { mutableStateOf<Uri?>(null) }
    var importingBackground by remember { mutableStateOf(false) }
    var backgroundError by remember { mutableStateOf<String?>(null) }
    var paletteColors by remember { mutableStateOf<List<String>>(emptyList()) }
    val pickBackground = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent(),
    ) { uri ->
        if (uri != null) {
            pendingBackgroundUri = uri
            backgroundError = null
        }
    }
    val preset = if (themeId.startsWith("preset_")) {
        runCatching { AppTheme.valueOf(themeId.removePrefix("preset_")) }
            .getOrDefault(AppTheme.SAGE)
    } else {
        null
    }

    LaunchedEffect(themeId) {
        val settings = repository.current()
        val existing = settings.customThemes.firstOrNull { it.id == themeId }
        val activeCustom = settings.customThemes
            .firstOrNull { it.id == settings.activeThemeId }
        val activePreset = AppTheme.entries.firstOrNull {
            it.name == settings.activeThemeId ||
                "preset_${it.name}" == settings.activeThemeId
        } ?: AppTheme.SAGE
        fun freshTheme(
            base: CustomTheme? = null,
            themeName: String = app.getString(R.string.theme2_default_name),
        ): CustomTheme =
            (base ?: CustomTheme(
                id = "",
                name = themeName,
                light = activePreset.presetThemeColors(false),
                dark = activePreset.presetThemeColors(true),
                cardAlpha = if (activePreset == AppTheme.LAVENDER) 0.84f else 1f,
            )).copy(
                id = "custom_${System.currentTimeMillis()}",
                name = themeName,
                backgroundImage = null,
                backgroundBlur = 0f,
                backgroundDim = 0f,
                backgroundWhite = 0f,
            )
        val created = when {
            existing != null -> {
                isNew = false
                hadPresetOverride = preset != null
                existing
            }
            preset != null -> {
                isNew = true
                hadPresetOverride = false
                CustomTheme(
                    id = "preset_${preset.name}",
                    name = app.getString(preset.titleRes()),
                    light = preset.presetThemeColors(false),
                    dark = preset.presetThemeColors(true),
                    cardAlpha = if (preset == AppTheme.LAVENDER) 0.84f else 1f,
                )
            }
            themeId == "new" -> {
                isNew = true
                freshTheme(activeCustom)
            }
            else -> {
                isNew = true
                freshTheme(activeCustom)
            }
        }
        paletteColors = settings.customPalette
        draft = created
        name = created.name
    }

    val current = draft
    if (current == null) {
        BotanicalBackground(modifier = Modifier.fillMaxSize()) {
            Text(stringResource(R.string.theme2_loading), modifier = Modifier.padding(24.dp))
        }
        return
    }
    val colors = if (darkMode) current.dark else current.light

    fun updateColors(transform: (ThemeColors) -> ThemeColors) {
        draft = if (darkMode) {
            current.copy(dark = transform(current.dark))
        } else {
            current.copy(light = transform(current.light))
        }
    }

    val honorBottomPadding = honorLazyColumnBottomPadding()
    CompositionLocalProvider(LocalCardAlpha provides current.cardAlpha) {
        BotanicalBackground(modifier = Modifier.fillMaxSize()) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 20.dp,
                    end = 20.dp,
                    top = 14.dp,
                    bottom = 30.dp + honorBottomPadding,
                ),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                item {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onBack) {
                            Icon(
                                Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = stringResource(R.string.common_back),
                            )
                        }
                        Text(
                            text = when {
                                preset != null -> stringResource(
                                    R.string.theme2_edit_preset_title,
                                    stringResource(preset.titleRes()),
                                )
                                isNew -> stringResource(R.string.theme2_new_title)
                                else -> stringResource(R.string.theme2_edit)
                            },
                            style = MaterialTheme.typography.headlineLarge.copy(fontFamily = Lora),
                        )
                    }
                }

                item {
                    SectionCard {
                        if (preset != null) {
                            Text(
                                text = stringResource(
                                    R.string.theme2_preset_card_title,
                                    stringResource(preset.titleRes()),
                                ),
                                style = MaterialTheme.typography.titleSmall,
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = stringResource(R.string.theme2_preset_card_body),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        } else {
                            OutlinedTextField(
                                value = name,
                                onValueChange = { name = it },
                                label = { Text(stringResource(R.string.theme2_name_label)) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Spacer(Modifier.height(10.dp))
                            Text(
                                text = stringResource(R.string.theme2_colors_hint),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                item {
                    SectionHeader(
                        text = stringResource(R.string.theme2_preview),
                        modifier = Modifier.padding(horizontal = 4.dp),
                    )
                    ThemePreview(colors, current.cardAlpha)
                }

                item {
                    SectionHeader(
                        text = stringResource(R.string.theme2_version),
                        modifier = Modifier.padding(horizontal = 4.dp),
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = !darkMode,
                            onClick = { darkMode = false },
                            label = { Text(stringResource(R.string.theme_mode_light)) },
                        )
                        FilterChip(
                            selected = darkMode,
                            onClick = { darkMode = true },
                            label = { Text(stringResource(R.string.theme_mode_dark)) },
                        )
                    }
                }

                item {
                    SectionHeader(
                        text = stringResource(R.string.theme2_elements),
                        modifier = Modifier.padding(horizontal = 4.dp),
                    )
                    SectionCard(contentPadding = PaddingValues(vertical = 4.dp)) {
                        ThemeRole.entries.forEach { role ->
                            ThemeColorRow(
                                role = role,
                                color = role.value(colors).toThemeColor(),
                                onClick = { pickerRole = role },
                            )
                        }
                    }
                }

                item {
                    SectionHeader(
                        text = stringResource(R.string.theme2_opacity),
                        modifier = Modifier.padding(horizontal = 4.dp),
                    )
                    SectionCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.theme2_cards),
                                    style = MaterialTheme.typography.titleSmall,
                                )
                                Text(
                                    text = stringResource(R.string.theme2_opacity_desc),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Text(
                                text = "${(current.cardAlpha * 100).roundToInt()}%",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                        Slider(
                            value = current.cardAlpha,
                            onValueChange = { value ->
                                draft = current.copy(cardAlpha = value)
                            },
                            valueRange = 0.4f..1f,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Text(
                            text = stringResource(R.string.theme2_opacity_note),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                item {
                    SectionHeader(
                        text = stringResource(R.string.theme2_section_background),
                        modifier = Modifier.padding(horizontal = 4.dp),
                    )
                    SectionCard {
                        val hasCustomBackground =
                        pendingBackgroundUri != null || current.backgroundImage != null
                        val blurValue =
                            BackgroundBlur.quantize(current.backgroundBlur.coerceIn(0f, 1f))
                        val dimValue =
                            BackgroundBlur.quantize(current.backgroundDim.coerceIn(0f, 1f))
                        val whiteValue =
                            BackgroundBlur.quantize(current.backgroundWhite.coerceIn(0f, 1f))
                        Text(
                            text = stringResource(R.string.theme2_custom_image),
                            style = MaterialTheme.typography.titleSmall,
                        )
                        Spacer(Modifier.height(3.dp))
                        Text(
                            text = stringResource(R.string.theme2_image_hint),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(10.dp))
                        BackgroundPreview(
                            uri = pendingBackgroundUri,
                            fileName = current.backgroundImage,
                            onPick = { pickBackground.launch("image/*") },
                            onRemove = {
                                pendingBackgroundUri = null
                                draft = current.copy(
                                    backgroundImage = null,
                                    backgroundBlur = 0f,
                                    backgroundDim = 0f,
                                    backgroundWhite = 0f,
                                )
                                backgroundError = null
                            },
                            blur = blurValue,
                            dim = dimValue,
                            white = whiteValue,
                        )
                        backgroundError?.let { error ->
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = error,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error,
                            )
                        }
                        if (hasCustomBackground) {
                            Spacer(Modifier.height(14.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stringResource(R.string.theme2_blur),
                                        style = MaterialTheme.typography.titleSmall,
                                    )
                                    Text(
                                        text = stringResource(R.string.theme2_blur_desc),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Text(
                                    text = "${(blurValue * 100).roundToInt()}%",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                            Slider(
                                value = blurValue,
                                onValueChange = { value ->
                                    draft = current.copy(
                                        backgroundBlur = BackgroundBlur.quantize(
                                            value.coerceIn(0f, 1f),
                                        ),
                                    )
                                },
                                valueRange = 0f..1f,
                                steps = 19,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Text(
                                text = stringResource(R.string.theme2_blur_note),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Spacer(Modifier.height(14.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stringResource(R.string.theme2_dim),
                                        style = MaterialTheme.typography.titleSmall,
                                    )
                                    Text(
                                        text = stringResource(R.string.theme2_dim_desc),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Text(
                                    text = "${(dimValue * 100).roundToInt()}%",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                            Slider(
                                value = dimValue,
                                onValueChange = { value ->
                                    draft = current.copy(
                                        backgroundDim = BackgroundBlur.quantize(
                                            value.coerceIn(0f, 1f),
                                        ),
                                    )
                                },
                                valueRange = 0f..1f,
                                steps = 19,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Text(
                                text = stringResource(R.string.theme2_dim_note),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Spacer(Modifier.height(14.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stringResource(R.string.theme2_white),
                                        style = MaterialTheme.typography.titleSmall,
                                    )
                                    Text(
                                        text = stringResource(R.string.theme2_white_desc),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Text(
                                    text = "${(whiteValue * 100).roundToInt()}%",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                            Slider(
                                value = whiteValue,
                                onValueChange = { value ->
                                    draft = current.copy(
                                        backgroundWhite = BackgroundBlur.quantize(
                                            value.coerceIn(0f, 1f),
                                        ),
                                    )
                                },
                                valueRange = 0f..1f,
                                steps = 19,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Text(
                                text = stringResource(R.string.theme2_white_note),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                item {
                    PillButton(
                        text = when {
                            importingBackground -> stringResource(R.string.theme2_saving_image)
                            preset != null -> stringResource(R.string.theme2_save_changes)
                            else -> stringResource(R.string.theme2_save_theme)
                        },
                        enabled = !importingBackground,
                        onClick = {
                            scope.launch {
                                var imageName = current.backgroundImage
                                val picked = pendingBackgroundUri
                                if (picked != null) {
                                    importingBackground = true
                                    val imported = runCatching {
                                        repository.importThemeBackground(current.id, picked)
                                    }.getOrNull()
                                    importingBackground = false
                                    if (imported == null) {
                                        backgroundError =
                                            app.getString(R.string.theme2_image_error)
                                        return@launch
                                    }
                                    imageName = imported
                                }
                                repository.saveCustomTheme(
                                    current.copy(
                                        name = preset?.let { app.getString(it.titleRes()) }
                                            ?: name.trim().ifBlank {
                                                app.getString(R.string.theme2_default_name)
                                            },
                                        backgroundImage = imageName,
                                        backgroundBlur = if (imageName == null) {
                                            0f
                                        } else {
                                            BackgroundBlur.quantize(
                                                current.backgroundBlur.coerceIn(0f, 1f),
                                            )
                                        },
                                        backgroundDim = if (imageName == null) {
                                            0f
                                        } else {
                                            BackgroundBlur.quantize(
                                                current.backgroundDim.coerceIn(0f, 1f),
                                            )
                                        },
                                        backgroundWhite = if (imageName == null) {
                                            0f
                                        } else {
                                            BackgroundBlur.quantize(
                                                current.backgroundWhite.coerceIn(0f, 1f),
                                            )
                                        },
                                    ),
                                )
                                onBack()
                            }
                        },
                    )
                }

                if (preset != null && hadPresetOverride) {
                    item {
                        TextButton(onClick = { showDelete = true }) {
                            Icon(
                                Icons.Rounded.Delete,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.size(6.dp))
                            Text(
                                text = stringResource(R.string.theme2_reset_to_default),
                                color = MaterialTheme.colorScheme.tertiary,
                            )
                        }
                    }
                } else if (preset == null && !isNew) {
                    item {
                        TextButton(onClick = { showDelete = true }) {
                            Icon(
                                Icons.Rounded.Delete,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.size(6.dp))
                            Text(
                                text = stringResource(R.string.theme2_delete),
                                color = MaterialTheme.colorScheme.tertiary,
                            )
                        }
                    }
                }
            }
        }
    }

    pickerRole?.let { role ->
        key(role) {
            ColorPickerDialog(
                initial = role.value(colors).toThemeColor(),
                titleRes = role.titleRes,
                savedColors = paletteColors,
                onAddColor = { color ->
                    scope.launch {
                        repository.addPaletteColor(color)
                        paletteColors = (listOf(color.uppercase()) + paletteColors)
                            .distinct()
                            .take(16)
                    }
                },
                onDismiss = { pickerRole = null },
                onConfirm = { color ->
                    updateColors { it.withRole(role, color.toHexString()) }
                    pickerRole = null
                },
            )
        }
    }

    if (showDelete) {
        AlertDialog(
            onDismissRequest = { showDelete = false },
            title = {
                Text(
                    if (preset != null) {
                        stringResource(R.string.theme2_reset_title)
                    } else {
                        stringResource(R.string.theme2_delete_title)
                    },
                )
            },
            text = {
                Text(
                    if (preset != null) {
                        stringResource(R.string.theme2_reset_body, stringResource(preset.titleRes()))
                    } else {
                        stringResource(R.string.theme2_delete_body, current.name)
                    },
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    scope.launch {
                        if (preset != null) {
                            repository.resetPreset(preset)
                        } else {
                            repository.deleteCustomTheme(current.id)
                        }
                        showDelete = false
                        onBack()
                    }
                }) {
                    Text(
                        if (preset != null) {
                            stringResource(R.string.settings_reset_yes)
                        } else {
                            stringResource(R.string.common_delete)
                        },
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showDelete = false }) {
                    Text(stringResource(R.string.common_cancel))
                }
            },
        )
    }
}

private enum class ThemeRole(@StringRes val titleRes: Int) {
    BACKGROUND(R.string.theme2_role_background),
    SURFACE(R.string.theme2_role_surface),
    PRIMARY(R.string.theme2_role_primary),
    SECONDARY(R.string.theme2_role_secondary),
    TERTIARY(R.string.theme2_role_tertiary),
    TEXT(R.string.theme2_role_text),
    OUTLINE(R.string.theme2_role_outline),
    ;

    fun value(colors: ThemeColors): String = when (this) {
        BACKGROUND -> colors.background
        SURFACE -> colors.surface
        PRIMARY -> colors.primary
        SECONDARY -> colors.secondary
        TERTIARY -> colors.tertiary
        TEXT -> colors.text
        OUTLINE -> colors.outline
    }
}

private fun ThemeColors.withRole(role: ThemeRole, value: String): ThemeColors = when (role) {
    ThemeRole.BACKGROUND -> copy(background = value)
    ThemeRole.SURFACE -> copy(surface = value)
    ThemeRole.PRIMARY -> copy(primary = value)
    ThemeRole.SECONDARY -> copy(secondary = value)
    ThemeRole.TERTIARY -> copy(tertiary = value)
    ThemeRole.TEXT -> copy(text = value)
    ThemeRole.OUTLINE -> copy(outline = value)
}

@Composable
private fun BackgroundPreview(
    uri: Uri?,
    fileName: String?,
    blur: Float,
    dim: Float,
    white: Float,
    onPick: () -> Unit,
    onRemove: () -> Unit,
) {
    val context = LocalContext.current
    val baseBitmap by produceState<Bitmap?>(
        initialValue = null,
        key1 = uri,
        key2 = fileName,
    ) {
        value = withContext(Dispatchers.IO) {
            when {
                uri != null -> ThemeBackgroundStore.loadBitmap(context, uri, 480)
                fileName != null -> ThemeBackgroundStore.loadBitmap(context, fileName, 480)
                else -> null
            }
        }
    }
    val blurStep = BackgroundBlur.quantize(blur)
    val bitmap by produceState<Bitmap?>(
        initialValue = null,
        key1 = baseBitmap,
        key2 = blurStep,
    ) {
        val base = baseBitmap
        value = when {
            base == null -> null
            blurStep <= 0f -> base
            else -> withContext(Dispatchers.Default) {
                val blurContext = currentCoroutineContext()
                ThemeBackgroundStore.blurBitmap(base, blurStep) {
                    blurContext.ensureActive()
                }
            }
        }
    }
    val hasImage = uri != null || fileName != null

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(150.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant),
        contentAlignment = Alignment.Center,
    ) {
        val image = bitmap
        if (image != null) {
            Image(
                bitmap = image.asImageBitmap(),
                contentDescription = stringResource(R.string.theme2_bg_cd),
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            if (white > 0f) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.White.copy(alpha = white.coerceIn(0f, 1f))),
                )
            }
            if (dim > 0f) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = dim.coerceIn(0f, 1f))),
                )
            }
        } else {
            Text(
                text = if (hasImage) {
                    stringResource(R.string.theme2_loading)
                } else {
                    stringResource(R.string.theme2_no_image)
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
    Spacer(Modifier.height(8.dp))
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        OutlinedButton(onClick = onPick) {
            Text(
                if (hasImage) {
                    stringResource(R.string.theme2_replace)
                } else {
                    stringResource(R.string.theme2_choose_image)
                },
            )
        }
        if (hasImage) {
            TextButton(onClick = onRemove) {
                Text(stringResource(R.string.theme2_remove))
            }
        }
    }
}

@Composable
private fun ThemePreview(colors: ThemeColors, cardAlpha: Float) {
    val bg = colors.background.toThemeColor()
    val surface = colors.surface.toThemeColor()
    val primary = colors.primary.toThemeColor()
    val secondary = colors.secondary.toThemeColor()
    val tertiary = colors.tertiary.toThemeColor()
    val text = colors.text.toThemeColor()
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = bg,
        border = androidx.compose.foundation.BorderStroke(1.dp, colors.outline.toThemeColor().copy(alpha = 0.4f)),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(stringResource(R.string.theme2_preview_brand), style = MaterialTheme.typography.titleLarge.copy(fontFamily = Lora), color = text)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(primary, secondary, tertiary).forEach { color ->
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .clip(CircleShape)
                            .background(color),
                    )
                }
            }
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = surface.copy(alpha = cardAlpha.coerceIn(0.4f, 1f)),
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(stringResource(R.string.theme2_preview_pending), style = MaterialTheme.typography.titleSmall, color = text)
                    Text(stringResource(R.string.theme2_preview_sample_time), style = MaterialTheme.typography.bodySmall, color = text.copy(alpha = 0.65f))
                }
            }
        }
    }
}

@Composable
private fun ThemeColorRow(role: ThemeRole, color: Color, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(color)
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape),
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(stringResource(role.titleRes), style = MaterialTheme.typography.titleSmall)
            Text(color.toHexString(), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Icon(Icons.Rounded.Edit, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f), modifier = Modifier.size(17.dp))
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ColorPickerDialog(
    initial: Color,
    @StringRes titleRes: Int,
    savedColors: List<String>,
    onAddColor: (String) -> Unit,
    onDismiss: () -> Unit,
    onConfirm: (Color) -> Unit,
) {
    val initialHsv = remember(initial) { colorToHsv(initial) }
    var hue by remember { mutableFloatStateOf(initialHsv[0]) }
    var saturation by remember { mutableFloatStateOf(initialHsv[1]) }
    var value by remember { mutableFloatStateOf(initialHsv[2]) }
    var hex by remember { mutableStateOf(initial.toHexString()) }
    var redText by remember { mutableStateOf((initial.red * 255).roundToInt().toString()) }
    var greenText by remember { mutableStateOf((initial.green * 255).roundToInt().toString()) }
    var blueText by remember { mutableStateOf((initial.blue * 255).roundToInt().toString()) }

    val color = hsvColor(hue, saturation, value)

    fun syncTexts(source: Color) {
        hex = source.toHexString()
        redText = (source.red * 255).roundToInt().toString()
        greenText = (source.green * 255).roundToInt().toString()
        blueText = (source.blue * 255).roundToInt().toString()
    }

    fun updateHsv(source: Color) {
        val hsv = colorToHsv(source)
        hue = hsv[0]
        saturation = hsv[1]
        value = hsv[2]
    }

    fun applyHsv() {
        syncTexts(hsvColor(hue, saturation, value))
    }

    fun applyRgb() {
        val red = redText.toIntOrNull()
        val green = greenText.toIntOrNull()
        val blue = blueText.toIntOrNull()
        if (red != null && green != null && blue != null &&
            red in 0..255 && green in 0..255 && blue in 0..255
        ) {
            val source = Color(red / 255f, green / 255f, blue / 255f)
            updateHsv(source)
            hex = source.toHexString()
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 8.dp, end = 16.dp, top = 8.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.theme2_close),
                        )
                    }
                    Text(
                        text = stringResource(titleRes),
                        style = MaterialTheme.typography.titleLarge.copy(fontFamily = Lora),
                        modifier = Modifier.weight(1f),
                    )
                }

                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.72f))
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(58.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(color)
                                    .border(
                                        1.dp,
                                        MaterialTheme.colorScheme.outlineVariant,
                                        RoundedCornerShape(16.dp),
                                    ),
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.theme2_selected_color),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Text(
                                    text = hex,
                                    style = MaterialTheme.typography.titleMedium,
                                )
                                Text(
                                    text = "H ${hue.roundToInt()}° · S ${(saturation * 100).roundToInt()}% · V ${(value * 100).roundToInt()}%",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }

                    item {
                        Text(
                            text = stringResource(R.string.theme2_saturation_value),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(6.dp))
                        Canvas(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(210.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .pointerInput(Unit) {
                                    awaitEachGesture {
                                        val down = awaitFirstDown(requireUnconsumed = false)
                                        fun update(position: Offset) {
                                            saturation = (position.x / size.width.toFloat())
                                                .coerceIn(0f, 1f)
                                            value = (1f - position.y / size.height.toFloat())
                                                .coerceIn(0f, 1f)
                                            applyHsv()
                                        }
                                        update(down.position)
                                        do {
                                            val event = awaitPointerEvent()
                                            event.changes.forEach { change ->
                                                if (change.pressed) {
                                                    change.consume()
                                                    update(change.position)
                                                }
                                            }
                                        } while (event.changes.any { it.pressed })
                                    }
                                },
                        ) {
                            drawRect(hsvColor(hue, 1f, 1f))
                            drawRect(
                                brush = Brush.horizontalGradient(
                                    listOf(Color.White, Color.White.copy(alpha = 0f)),
                                ),
                            )
                            drawRect(
                                brush = Brush.verticalGradient(
                                    listOf(Color.Transparent, Color.Black),
                                ),
                            )
                            val thumb = Offset(
                                x = saturation * size.width,
                                y = (1f - value) * size.height,
                            )
                            drawCircle(
                                color = Color.White,
                                radius = 10.dp.toPx(),
                                center = thumb,
                                style = Stroke(width = 3.dp.toPx()),
                            )
                            drawCircle(
                                color = Color.Black.copy(alpha = 0.35f),
                                radius = 12.dp.toPx(),
                                center = thumb,
                                style = Stroke(width = 1.dp.toPx()),
                            )
                        }
                    }

                    item {
                        Text(
                            text = stringResource(R.string.theme2_hue),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(6.dp))
                        Canvas(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(30.dp)
                                .clip(CircleShape)
                                .pointerInput(Unit) {
                                    awaitEachGesture {
                                        val down = awaitFirstDown(requireUnconsumed = false)
                                        fun update(position: Offset) {
                                            hue = (position.x / size.width.toFloat())
                                                .coerceIn(0f, 1f) * 360f
                                            applyHsv()
                                        }
                                        update(down.position)
                                        do {
                                            val event = awaitPointerEvent()
                                            event.changes.forEach { change ->
                                                if (change.pressed) {
                                                    change.consume()
                                                    update(change.position)
                                                }
                                            }
                                        } while (event.changes.any { it.pressed })
                                    }
                                },
                        ) {
                            drawRect(
                                brush = Brush.horizontalGradient(
                                    listOf(
                                        Color.Red,
                                        Color.Yellow,
                                        Color.Green,
                                        Color.Cyan,
                                        Color.Blue,
                                        Color.Magenta,
                                        Color.Red,
                                    ),
                                ),
                            )
                            drawCircle(
                                color = Color.White,
                                radius = 9.dp.toPx(),
                                center = Offset((hue / 360f) * size.width, size.height / 2f),
                                style = Stroke(width = 3.dp.toPx()),
                            )
                        }
                    }

                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            OutlinedTextField(
                                value = hex,
                                onValueChange = { text ->
                                    hex = text
                                    if (text.matches(Regex("#[0-9a-fA-F]{6}"))) {
                                        val source = text.toThemeColor(initial)
                                        updateHsv(source)
                                        redText = (source.red * 255).roundToInt().toString()
                                        greenText = (source.green * 255).roundToInt().toString()
                                        blueText = (source.blue * 255).roundToInt().toString()
                                    }
                                },
                                label = { Text("HEX") },
                                singleLine = true,
                                modifier = Modifier.weight(1.4f),
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Ascii,
                                ),
                            )
                            RgbField("R", redText, Modifier.weight(1f)) {
                                redText = it.filter(Char::isDigit).take(3)
                                applyRgb()
                            }
                            RgbField("G", greenText, Modifier.weight(1f)) {
                                greenText = it.filter(Char::isDigit).take(3)
                                applyRgb()
                            }
                            RgbField("B", blueText, Modifier.weight(1f)) {
                                blueText = it.filter(Char::isDigit).take(3)
                                applyRgb()
                            }
                        }
                    }

                    item {
                        Text(
                            text = stringResource(R.string.theme2_basic_colors),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(8.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            BASIC_PALETTE.forEach { value ->
                                ColorSwatch(
                                    color = value.toThemeColor(),
                                    selected = value.equals(hex, ignoreCase = true),
                                    onClick = {
                                        val source = value.toThemeColor(initial)
                                        updateHsv(source)
                                        syncTexts(source)
                                    },
                                )
                            }
                        }
                    }

                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = stringResource(R.string.theme2_extra_colors),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            TextButton(onClick = { onAddColor(hex) }) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = null,
                                    modifier = Modifier.size(17.dp),
                                )
                                Spacer(Modifier.size(4.dp))
                                Text(stringResource(R.string.theme2_add_to_set))
                            }
                        }
                        if (savedColors.isEmpty()) {
                            Text(
                                text = stringResource(R.string.theme2_saved_colors_empty),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        } else {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                savedColors.forEach { value ->
                                    ColorSwatch(
                                        color = value.toThemeColor(initial),
                                        selected = value.equals(hex, ignoreCase = true),
                                        onClick = {
                                            val source = value.toThemeColor(initial)
                                            updateHsv(source)
                                            syncTexts(source)
                                        },
                                    )
                                }
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(onClick = onDismiss) { Text(stringResource(R.string.common_cancel)) }
                    Spacer(Modifier.size(8.dp))
                    Button(onClick = { onConfirm(color) }) { Text(stringResource(R.string.theme2_done)) }
                }
            }
        }
    }
}

@Composable
private fun RgbField(
    label: String,
    value: String,
    modifier: Modifier,
    onValueChange: (String) -> Unit,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        singleLine = true,
        modifier = modifier,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
    )
}

@Composable
private fun ColorSwatch(
    color: Color,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(34.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(color)
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) MaterialTheme.colorScheme.onSurface
                else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
                shape = RoundedCornerShape(10.dp),
            )
            .clickable(onClick = onClick),
    )
}

private fun colorToHsv(color: Color): FloatArray {
    val hsv = FloatArray(3)
    android.graphics.Color.colorToHSV(color.toArgb(), hsv)
    return hsv
}

private fun hsvColor(hue: Float, saturation: Float, value: Float): Color =
    Color(
        android.graphics.Color.HSVToColor(
            floatArrayOf(
                hue.coerceIn(0f, 360f),
                saturation.coerceIn(0f, 1f),
                value.coerceIn(0f, 1f),
            ),
        ),
    )

private val BASIC_PALETTE = listOf(
    "#FFFFFF", "#F7F2E7", "#EFE7D6", "#DCE8D9", "#A8C6A9", "#5E7A62", "#3C5240", "#1F2A22",
    "#FFF9F5", "#F7ECE4", "#EAD9D0", "#D9B7B3", "#A35D4E", "#722223", "#3A0C10", "#2B1618",
    "#F7F0F5", "#E1C5D8", "#93709E", "#56574D", "#AFA781", "#FFFAFD", "#2C2430", "#A99AA8",
    "#FDE2E4", "#FAD2E1", "#C5D1EB", "#BEE1E6", "#D0F4DE", "#FFF1E6", "#F0EFEF", "#DDBEA9",
    "#FFB703", "#FB8500", "#E63946", "#9B5DE5", "#00BBF9", "#00F5D4", "#90BE6D", "#F9C74F",
)

@StringRes
private fun AppTheme.titleRes(): Int = when (this) {
    AppTheme.SAGE -> R.string.theme_sage
    AppTheme.BURGUNDY -> R.string.theme_burgundy
    AppTheme.LAVENDER -> R.string.theme_lavender
}
