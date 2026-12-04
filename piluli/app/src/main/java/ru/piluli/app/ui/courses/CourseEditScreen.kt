package ru.piluli.app.ui.courses

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import kotlinx.coroutines.launch
import ru.piluli.app.PiluliApplication
import ru.piluli.app.domain.Course
import ru.piluli.app.domain.CourseScheduleType
import ru.piluli.app.domain.EventColor
import ru.piluli.app.domain.Task
import ru.piluli.app.ui.components.BotanicalBackground
import ru.piluli.app.ui.components.PillButton
import ru.piluli.app.ui.components.SectionCard
import ru.piluli.app.ui.components.SectionHeader
import ru.piluli.app.ui.theme.Lora
import ru.piluli.app.ui.theme.color
import ru.piluli.app.ui.theme.contrastColor
import ru.piluli.app.util.formatDayMonth
import ru.piluli.app.util.formatTime
import ru.piluli.app.util.toUtcMillis
import ru.piluli.app.util.utcMillisToLocalDate

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CourseEditScreen(
    courseId: Long,
    onBack: () -> Unit,
) {
    val app = LocalContext.current.applicationContext as PiluliApplication
    val repository = app.container.courseRepository
    val scope = rememberCoroutineScope()
    var course by remember { mutableStateOf<Course?>(null) }
    var loading by remember { mutableStateOf(true) }
    var showStartPicker by remember { mutableStateOf(false) }
    var doseTimeIndex by remember { mutableStateOf<Int?>(null) }
    var showFinishDialog by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var showArchiveDialog by remember { mutableStateOf(false) }
    var hasHistory by remember { mutableStateOf(false) }

    LaunchedEffect(courseId) {
        val loaded = if (courseId > 0) repository.get(courseId) else Course(
            name = "Мой курс",
            startEpochDay = LocalDate.now().toEpochDay(),
            durationDays = 28,
            doseTimes = listOf(LocalTime.of(21, 0)),
            color = EventColor.TERRACOTTA,
        )
        course = loaded
        hasHistory = loaded != null && repository.hasHistory(courseId)
        loading = false
    }

    val current = course
    if (loading || current == null) {
        BotanicalBackground(modifier = Modifier.fillMaxSize()) {
            Text("Загрузка…", modifier = Modifier.padding(24.dp))
        }
        return
    }

    fun update(transform: (Course) -> Course) {
        course = transform(current)
    }

    BotanicalBackground(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 30.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Назад")
                    }
                    Text(
                        text = if (courseId > 0) "Курс" else "Новый курс",
                        style = MaterialTheme.typography.headlineLarge.copy(fontFamily = Lora),
                    )
                }
            }

            item {
                SectionCard {
                    OutlinedTextField(
                        value = current.name,
                        onValueChange = { value -> update { it.copy(name = value) } },
                        label = { Text("Название курса") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column {
                            Text("Дата начала", style = MaterialTheme.typography.titleSmall)
                            Text(
                                current.startDate.formatDayMonth(),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        TextButton(onClick = { showStartPicker = true }) { Text("Изменить") }
                    }
                    HorizontalDivider(Modifier.padding(vertical = 8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column {
                            Text("Бессрочный курс", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "Например, постоянный приём",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(
                            checked = current.indefinite,
                            onCheckedChange = { value -> update { it.copy(indefinite = value) } },
                        )
                    }
                    if (!current.indefinite) {
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(
                            value = current.durationDays.toString(),
                            onValueChange = { value ->
                                value.toIntOrNull()?.let { days ->
                                    if (days in 1..3650) update { it.copy(durationDays = days) }
                                }
                            },
                            label = { Text("Количество дней") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }

            item {
                SectionHeader(text = "Расписание приёма", modifier = Modifier.padding(horizontal = 4.dp))
                SectionCard {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        CourseScheduleType.entries.forEach { type ->
                            FilterChip(
                                selected = current.scheduleType == type,
                                onClick = { update { it.copy(scheduleType = type) } },
                                label = { Text(type.label()) },
                            )
                        }
                    }
                    when (current.scheduleType) {
                        CourseScheduleType.WEEKDAYS -> {
                            Spacer(Modifier.height(10.dp))
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                DayOfWeek.entries.forEach { day ->
                                    FilterChip(
                                        selected = day in current.weekdays,
                                        onClick = {
                                            val next = current.weekdays.toMutableSet()
                                            if (day in next) next.remove(day) else next.add(day)
                                            update { it.copy(weekdays = next) }
                                        },
                                        label = { Text(day.shortRu()) },
                                    )
                                }
                            }
                        }
                        CourseScheduleType.EVERY_N_DAYS -> {
                            Spacer(Modifier.height(10.dp))
                            OutlinedTextField(
                                value = current.intervalDays.toString(),
                                onValueChange = { value ->
                                    value.toIntOrNull()?.let { n ->
                                        if (n in 1..30) update { it.copy(intervalDays = n) }
                                    }
                                },
                                label = { Text("Каждые N дней") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                        CourseScheduleType.CYCLE -> {
                            Spacer(Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                OutlinedTextField(
                                    value = current.intervalDays.toString(),
                                    onValueChange = { value ->
                                        value.toIntOrNull()?.let { n ->
                                            if (n in 1..90) update { it.copy(intervalDays = n) }
                                        }
                                    },
                                    label = { Text("Дней приёма") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    modifier = Modifier.weight(1f),
                                )
                                OutlinedTextField(
                                    value = current.restDays.toString(),
                                    onValueChange = { value ->
                                        value.toIntOrNull()?.let { n ->
                                            if (n in 0..90) update { it.copy(restDays = n) }
                                        }
                                    },
                                    label = { Text("Дней отдыха") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                        CourseScheduleType.DAILY -> Unit
                    }
                }
            }

            item {
                SectionHeader(text = "Дозы и напоминания", modifier = Modifier.padding(horizontal = 4.dp))
                SectionCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column {
                            Text("Сколько приёмов в день", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "Каждую дозу можно отметить отдельно",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = {
                                if (current.dosesPerDay > 1) {
                                    update {
                                        it.copy(
                                            dosesPerDay = it.dosesPerDay - 1,
                                            doseTimes = it.doseTimes.dropLast(1),
                                        )
                                    }
                                }
                            }) { Icon(Icons.Rounded.Remove, contentDescription = "Меньше доз") }
                            Text(current.dosesPerDay.toString(), style = MaterialTheme.typography.titleMedium)
                            IconButton(onClick = {
                                if (current.dosesPerDay < 4) {
                                    val nextTime = when (current.dosesPerDay) {
                                        1 -> LocalTime.of(9, 0)
                                        2 -> LocalTime.of(21, 0)
                                        else -> LocalTime.NOON
                                    }
                                    update {
                                        it.copy(
                                            dosesPerDay = it.dosesPerDay + 1,
                                            doseTimes = it.doseTimes + nextTime,
                                        )
                                    }
                                }
                            }) { Icon(Icons.Rounded.Add, contentDescription = "Больше доз") }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    current.doseTimes.take(current.dosesPerDay).forEachIndexed { index, time ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { doseTimeIndex = index }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text("Доза ${index + 1}", modifier = Modifier.weight(1f))
                            Text(time.formatTime(), style = MaterialTheme.typography.titleSmall)
                            Text("изменить", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                    OutlinedTextField(
                        value = current.doseLabel,
                        onValueChange = { value -> update { it.copy(doseLabel = value) } },
                        label = { Text("Что принимать (например, 1 таблетка)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(8.dp))
                    SwitchRow(
                        title = "Напоминать",
                        checked = current.remindersEnabled,
                        onCheckedChange = { value -> update { it.copy(remindersEnabled = value) } },
                    )
                    SwitchRow(
                        title = "Повторять каждые 15 минут",
                        checked = current.repeatsEnabled,
                        onCheckedChange = { value -> update { it.copy(repeatsEnabled = value) } },
                    )
                }
            }

            item {
                SectionHeader(text = "Цвет", modifier = Modifier.padding(horizontal = 4.dp))
                SectionCard {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        EventColor.entries.forEach { color ->
                            Surface(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clickable { update { it.copy(color = color) } },
                                shape = CircleShape,
                                color = color.color(),
                                border = if (current.color == color) BorderStroke(3.dp, MaterialTheme.colorScheme.onSurface) else null,
                            ) {
                                if (current.color == color) {
                                    Icon(
                                        Icons.Rounded.Check,
                                        contentDescription = null,
                                        tint = color.contrastColor(),
                                        modifier = Modifier.padding(10.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item {
                PillButton(text = "Сохранить курс", onClick = {
                    scope.launch {
                        val toSave = current.copy(
                            name = current.name.trim().ifBlank { "Мой курс" },
                            doseTimes = current.doseTimes.take(current.dosesPerDay),
                        )
                        if (toSave.id > 0) {
                            app.container.scheduleEngine.cancelCourse(toSave.id)
                        }
                        repository.save(toSave)
                        app.container.scheduleEngine.rescheduleAll()
                        onBack()
                    }
                })
            }

            if (courseId > 0) {
                item {
                    SectionCard {
                        TextButton(onClick = { showFinishDialog = true }) {
                            Text("Завершить курс сегодня", color = MaterialTheme.colorScheme.tertiary)
                        }
                        HorizontalDivider(Modifier.padding(vertical = 4.dp))
                        TextButton(onClick = { showArchiveDialog = true }) {
                            Text("Перенести в архив")
                        }
                        HorizontalDivider(Modifier.padding(vertical = 4.dp))
                        TextButton(onClick = { showDeleteDialog = true }) {
                            Text("Удалить курс", color = MaterialTheme.colorScheme.tertiary)
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(10.dp)) }
        }
    }

    if (showStartPicker) {
        val state = rememberDatePickerState(initialSelectedDateMillis = current.startDate.toUtcMillis())
        DatePickerDialog(
            onDismissRequest = { showStartPicker = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { millis ->
                        update { it.copy(startEpochDay = millis.utcMillisToLocalDate().toEpochDay()) }
                    }
                    showStartPicker = false
                }) { Text("Сохранить") }
            },
            dismissButton = { TextButton(onClick = { showStartPicker = false }) { Text("Отмена") } },
        ) { DatePicker(state = state) }
    }

    doseTimeIndex?.let { index ->
        val time = current.doseTimes.getOrElse(index) { LocalTime.of(9, 0) }
        val state = rememberTimePickerState(initialHour = time.hour, initialMinute = time.minute, is24Hour = true)
        AlertDialog(
            onDismissRequest = { doseTimeIndex = null },
            title = { Text("Время дозы ${index + 1}") },
            text = { TimePicker(state = state) },
            confirmButton = {
                TextButton(onClick = {
                    val next = current.doseTimes.toMutableList()
                    while (next.size <= index) next.add(time)
                    next[index] = LocalTime.of(state.hour, state.minute)
                    update { it.copy(doseTimes = next) }
                    doseTimeIndex = null
                }) { Text("Сохранить") }
            },
            dismissButton = { TextButton(onClick = { doseTimeIndex = null }) { Text("Отмена") } },
        )
    }

    if (showFinishDialog) {
        AlertDialog(
            onDismissRequest = { showFinishDialog = false },
            title = { Text("Завершить курс?") },
            text = { Text("Курс уйдёт в архив с сегодняшним днём. История сохранится.") },
            confirmButton = {
                TextButton(onClick = {
                    scope.launch {
                        app.container.scheduleEngine.cancelCourse(current.id)
                        repository.finishEarly(current.id)
                        showFinishDialog = false
                        onBack()
                    }
                }) { Text("Завершить") }
            },
            dismissButton = { TextButton(onClick = { showFinishDialog = false }) { Text("Отмена") } },
        )
    }

    if (showArchiveDialog) {
        AlertDialog(
            onDismissRequest = { showArchiveDialog = false },
            title = { Text("В архив?") },
            text = { Text("Курс скроется с первого экрана. Его можно вернуть из архива.") },
            confirmButton = {
                TextButton(onClick = {
                    scope.launch {
                        app.container.scheduleEngine.cancelCourse(current.id)
                        repository.archive(current.id)
                        showArchiveDialog = false
                        onBack()
                    }
                }) { Text("В архив") }
            },
            dismissButton = { TextButton(onClick = { showArchiveDialog = false }) { Text("Отмена") } },
        )
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("Удалить курс?") },
            text = {
                Text(
                    if (hasHistory) {
                        "В курсе есть история. Удалить её вместе с курсом или перенести курс в архив?"
                    } else {
                        "В курсе нет отметок. Удалить его без сохранения истории?"
                    },
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    scope.launch {
                        app.container.scheduleEngine.cancelCourse(current.id)
                        repository.delete(current.id)
                        showDeleteDialog = false
                        onBack()
                    }
                }) { Text("Удалить") }
            },
            dismissButton = {
                if (hasHistory) {
                    TextButton(onClick = {
                        scope.launch {
                            app.container.scheduleEngine.cancelCourse(current.id)
                            repository.archive(current.id)
                            showDeleteDialog = false
                            onBack()
                        }
                    }) { Text("В архив") }
                } else {
                    TextButton(onClick = { showDeleteDialog = false }) { Text("Отмена") }
                }
            },
        )
    }
}

@Composable
private fun SwitchRow(title: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(title, style = MaterialTheme.typography.bodyMedium)
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

private fun CourseScheduleType.label(): String = when (this) {
    CourseScheduleType.DAILY -> "Каждый день"
    CourseScheduleType.WEEKDAYS -> "Дни недели"
    CourseScheduleType.EVERY_N_DAYS -> "Каждые N дней"
    CourseScheduleType.CYCLE -> "Цикл"
}

private fun DayOfWeek.shortRu(): String = when (this) {
    DayOfWeek.MONDAY -> "Пн"
    DayOfWeek.TUESDAY -> "Вт"
    DayOfWeek.WEDNESDAY -> "Ср"
    DayOfWeek.THURSDAY -> "Чт"
    DayOfWeek.FRIDAY -> "Пт"
    DayOfWeek.SATURDAY -> "Сб"
    DayOfWeek.SUNDAY -> "Вс"
}
