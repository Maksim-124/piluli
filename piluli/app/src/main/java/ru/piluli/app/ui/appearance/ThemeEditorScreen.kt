package ru.piluli.app.ui.appearance

import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import ru.piluli.app.PiluliApplication
import ru.piluli.app.data.ThemeBackgroundStore
import ru.piluli.app.domain.AppTheme
import ru.piluli.app.domain.CustomTheme
import ru.piluli.app.domain.ThemeColors
import ru.piluli.app.ui.components.BotanicalBackground
import ru.piluli.app.ui.components.PillButton
import ru.piluli.app.ui.components.SectionCard
import ru.piluli.app.ui.components.SectionHeader
import ru.piluli.app.ui.theme.LocalCardAlpha
import ru.piluli.app.ui.theme.Lora
import ru.piluli.app.ui.theme.presetThemeColors
import ru.piluli.app.ui.theme.toHexString
import ru.piluli.app.ui.theme.toThemeColor

@OptIn(ExperimentalMaterial3Api::class)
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
        fun freshTheme(base: CustomTheme? = null, themeName: String = "Моя тема"): CustomTheme =
            (base ?: CustomTheme(
                id = "",
                name = themeName,
                light = activePreset.presetThemeColors(false),
                dark = activePreset.presetThemeColors(true),
                photoBackground = activePreset == AppTheme.LAVENDER,
                cardAlpha = if (activePreset == AppTheme.LAVENDER) 0.84f else 1f,
            )).copy(
                id = "custom_${System.currentTimeMillis()}",
                name = themeName,
                backgroundImage = null,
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
                    name = preset.title(),
                    light = preset.presetThemeColors(false),
                    dark = preset.presetThemeColors(true),
                    photoBackground = preset == AppTheme.LAVENDER,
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
        draft = created
        name = created.name
    }

    val current = draft
    if (current == null) {
        BotanicalBackground(modifier = Modifier.fillMaxSize()) {
            Text("Загрузка…", modifier = Modifier.padding(24.dp))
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

    CompositionLocalProvider(LocalCardAlpha provides current.cardAlpha) {
        BotanicalBackground(modifier = Modifier.fillMaxSize()) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 30.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                item {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Назад")
                        }
                        Text(
                            text = when {
                                preset != null -> "Настроить «${preset.title()}»"
                                isNew -> "Новая тема"
                                else -> "Изменить тему"
                            },
                            style = MaterialTheme.typography.headlineLarge.copy(fontFamily = Lora),
                        )
                    }
                }

                item {
                    SectionCard {
                        if (preset != null) {
                            Text(
                                text = "Предустановленная тема «${preset.title()}»",
                                style = MaterialTheme.typography.titleSmall,
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "Изменённые цвета сохранятся для этой темы. Исходную палитру можно вернуть кнопкой сброса.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        } else {
                            OutlinedTextField(
                                value = name,
                                onValueChange = { name = it },
                                label = { Text("Название темы") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Spacer(Modifier.height(10.dp))
                            Text(
                                text = "Цвета сохраняются отдельно для светлой и тёмной версии.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                item {
                    SectionHeader(text = "Предпросмотр", modifier = Modifier.padding(horizontal = 4.dp))
                    ThemePreview(colors, current.cardAlpha)
                }

                item {
                    SectionHeader(text = "Версия", modifier = Modifier.padding(horizontal = 4.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = !darkMode,
                            onClick = { darkMode = false },
                            label = { Text("Светлая") },
                        )
                        FilterChip(
                            selected = darkMode,
                            onClick = { darkMode = true },
                            label = { Text("Тёмная") },
                        )
                    }
                }

                item {
                    SectionHeader(text = "Элементы", modifier = Modifier.padding(horizontal = 4.dp))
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
                        text = "Прозрачность",
                        modifier = Modifier.padding(horizontal = 4.dp),
                    )
                    SectionCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Карточки", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = "Насколько фон просвечивает через карточки",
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
                            text = "Карточки меняются сразу. Меньше — прозрачнее; на фото-фоне 75–90% обычно читается лучше. Сохранение закрепит результат.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                item {
                    SectionHeader(
                        text = "Фон",
                        modifier = Modifier.padding(horizontal = 4.dp),
                    )
                    SectionCard {
                        val hasCustomBackground =
                        pendingBackgroundUri != null || current.backgroundImage != null
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Фото-фон «Лаванда»", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = if (hasCustomBackground) {
                                        "Своё изображение используется вместо встроенного фона"
                                    } else {
                                        "Использовать размытое фото с чашкой"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Switch(
                                checked = current.photoBackground,
                                enabled = !hasCustomBackground,
                                onCheckedChange = { enabled ->
                                    draft = current.copy(photoBackground = enabled)
                                },
                            )
                        }
                        Spacer(Modifier.height(14.dp))
                        Text("Своё изображение", style = MaterialTheme.typography.titleSmall)
                        Spacer(Modifier.height(3.dp))
                        Text(
                            text = "JPG или PNG. Приложение уменьшит изображение и сохранит копию внутри приложения.",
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
                                draft = current.copy(backgroundImage = null)
                                backgroundError = null
                            },
                        )
                        backgroundError?.let { error ->
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = error,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error,
                            )
                        }
                    }
                }

                item {
                    PillButton(
                        text = when {
                            importingBackground -> "Сохраняем изображение…"
                            preset != null -> "Сохранить изменения"
                            else -> "Сохранить тему"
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
                                        "Не удалось загрузить изображение. Попробуй другое."
                                        return@launch
                                    }
                                    imageName = imported
                                }
                                repository.saveCustomTheme(
                                    current.copy(
                                        name = preset?.title()
                                        ?: name.trim().ifBlank { "Моя тема" },
                                        backgroundImage = imageName,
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
                            Text("Сбросить к исходной", color = MaterialTheme.colorScheme.tertiary)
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
                            Text("Удалить тему", color = MaterialTheme.colorScheme.tertiary)
                        }
                    }
                }
            }
        }
    }

    pickerRole?.let { role ->
        ColorPickerDialog(
            initial = role.value(colors).toThemeColor(),
            title = role.title,
            onDismiss = { pickerRole = null },
            onConfirm = { color ->
                updateColors { it.withRole(role, color.toHexString()) }
                pickerRole = null
            },
        )
    }

    if (showDelete) {
        AlertDialog(
            onDismissRequest = { showDelete = false },
            title = {
                Text(if (preset != null) "Сбросить тему?" else "Удалить тему?")
            },
            text = {
                Text(
                    if (preset != null) {
                        "«${preset.title()}» вернётся к исходным цветам."
                    } else {
                        "Тема «${current.name}» будет удалена."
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
                    Text(if (preset != null) "Сбросить" else "Удалить")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDelete = false }) { Text("Отмена") }
            },
        )
    }
}

private enum class ThemeRole(val title: String) {
    BACKGROUND("Фон"),
    SURFACE("Карточки"),
    PRIMARY("Основной акцент"),
    SECONDARY("Второй акцент"),
    TERTIARY("Третий акцент"),
    TEXT("Текст"),
    OUTLINE("Контуры"),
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
    onPick: () -> Unit,
    onRemove: () -> Unit,
) {
    val context = LocalContext.current
    val bitmap by produceState<Bitmap?>(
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
                contentDescription = "Фон темы",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Text(
                text = if (hasImage) "Загрузка…" else "Изображение не выбрано",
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
            Text(if (hasImage) "Заменить" else "Выбрать изображение")
        }
        if (hasImage) {
            TextButton(onClick = onRemove) {
                Text("Убрать")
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
            Text("Пилюли", style = MaterialTheme.typography.titleLarge.copy(fontFamily = Lora), color = text)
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
                    Text("Таблетка ждёт", style = MaterialTheme.typography.titleSmall, color = text)
                    Text("20:05 · 1 таблетка", style = MaterialTheme.typography.bodySmall, color = text.copy(alpha = 0.65f))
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
            Text(role.title, style = MaterialTheme.typography.titleSmall)
            Text(color.toHexString(), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Icon(Icons.Rounded.Edit, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f), modifier = Modifier.size(17.dp))
    }
}

@Composable
private fun ColorPickerDialog(
    initial: Color,
    title: String,
    onDismiss: () -> Unit,
    onConfirm: (Color) -> Unit,
) {
    var red by remember { mutableStateOf(initial.red) }
    var green by remember { mutableStateOf(initial.green) }
    var blue by remember { mutableStateOf(initial.blue) }
    var hex by remember { mutableStateOf(initial.toHexString()) }
    val color = Color(red, green, blue)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(color),
                )
                OutlinedTextField(
                    value = hex,
                    onValueChange = { value ->
                        hex = value
                        if (value.matches(Regex("#[0-9a-fA-F]{6}"))) {
                            val parsed = value.toThemeColor(initial)
                            red = parsed.red
                            green = parsed.green
                            blue = parsed.blue
                        }
                    },
                    label = { Text("HEX") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii),
                )
                ColorSlider("R", red) { red = it; hex = Color(red, green, blue).toHexString() }
                ColorSlider("G", green) { green = it; hex = Color(red, green, blue).toHexString() }
                ColorSlider("B", blue) { blue = it; hex = Color(red, green, blue).toHexString() }
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(color) }) { Text("Готово") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Отмена") }
        },
    )
}

@Composable
private fun ColorSlider(label: String, value: Float, onValueChange: (Float) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(label, modifier = Modifier.size(18.dp), style = MaterialTheme.typography.labelMedium)
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = 0f..1f,
            modifier = Modifier.weight(1f),
        )
        Text((value * 255).toInt().toString(), style = MaterialTheme.typography.labelSmall)
    }
}

private fun AppTheme.title(): String = when (this) {
    AppTheme.SAGE -> "Шалфей"
    AppTheme.BURGUNDY -> "Бургундия"
    AppTheme.LAVENDER -> "Лаванда"
}
