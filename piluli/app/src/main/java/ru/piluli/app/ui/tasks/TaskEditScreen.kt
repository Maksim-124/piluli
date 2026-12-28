package ru.piluli.app.ui.tasks

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import java.time.LocalDate
import java.time.LocalTime
import kotlinx.coroutines.launch
import ru.piluli.app.PiluliApplication
import ru.piluli.app.R
import ru.piluli.app.domain.EventColor
import ru.piluli.app.domain.Task
import ru.piluli.app.domain.TaskReminder
import ru.piluli.app.ui.components.BotanicalBackground
import ru.piluli.app.ui.components.honorLazyColumnBottomPadding
import ru.piluli.app.ui.components.OutlinedPillButton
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
fun TaskEditScreen(
    taskId: Long,
    onBack: () -> Unit,
) {
    val app = LocalContext.current.applicationContext as PiluliApplication
    val repository = app.container.taskRepository
    val scope = rememberCoroutineScope()
    var task by remember { mutableStateOf<Task?>(null) }
    var loading by remember { mutableStateOf(true) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }
    var reminderDateIndex by remember { mutableStateOf<Int?>(null) }
    var reminderTimeIndex by remember { mutableStateOf<Int?>(null) }
    var showDeleteDialog by remember { mutableStateOf(false) }

    LaunchedEffect(taskId) {
        val loaded = if (taskId > 0) repository.get(taskId) else Task(
            title = "",
            dateEpochDay = LocalDate.now().toEpochDay(),
            color = EventColor.BURGUNDY,
        )
        task = loaded
        loading = false
    }

    val current = task
    if (loading || current == null) {
        BotanicalBackground(modifier = Modifier.fillMaxSize()) {
            Text(stringResource(R.string.task_edit2_loading), modifier = Modifier.padding(24.dp))
        }
        return
    }

    fun update(transform: (Task) -> Task) {
        task = transform(current)
    }

    fun updateReminder(index: Int, transform: (TaskReminder) -> TaskReminder) {
        update { value ->
            value.copy(
                reminders = value.reminders.mapIndexed { reminderIndex, reminder ->
                    if (reminderIndex == index) transform(reminder) else reminder
                },
            )
        }
    }

    val honorBottomPadding = honorLazyColumnBottomPadding()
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
                        text = if (taskId > 0) {
                            stringResource(R.string.task_edit2_title_edit)
                        } else {
                            stringResource(R.string.task_edit2_title_new)
                        },
                        style = MaterialTheme.typography.headlineLarge.copy(fontFamily = Lora),
                    )
                }
            }

            item {
                SectionCard {
                    OutlinedTextField(
                        value = current.title,
                        onValueChange = { value -> update { it.copy(title = value) } },
                        label = { Text(stringResource(R.string.task_edit2_title_label)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = current.description,
                        onValueChange = { value -> update { it.copy(description = value) } },
                        label = { Text(stringResource(R.string.task_edit2_desc_label)) },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            item {
                SectionHeader(
                    text = stringResource(R.string.task_edit2_when),
                    modifier = Modifier.padding(horizontal = 4.dp),
                )
                SectionCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column {
                            Text(
                                stringResource(R.string.task_edit2_date),
                                style = MaterialTheme.typography.titleSmall,
                            )
                            Text(
                                current.date.formatDayMonth(),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        TextButton(onClick = { showDatePicker = true }) {
                            Text(stringResource(R.string.task_edit2_change))
                        }
                    }
                    HorizontalDivider(Modifier.padding(vertical = 6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column {
                            Text(
                                stringResource(R.string.task_edit2_time),
                                style = MaterialTheme.typography.titleSmall,
                            )
                            Text(
                                current.time?.formatTime() ?: stringResource(R.string.tasks2_all_day),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Switch(
                                checked = current.timeMinutes != null,
                                onCheckedChange = { enabled ->
                                    update {
                                        if (enabled) {
                                            it.copy(timeMinutes = 9 * 60)
                                        } else {
                                            it.copy(timeMinutes = null)
                                        }
                                    }
                                },
                            )
                            if (current.timeMinutes != null) {
                                TextButton(onClick = { showTimePicker = true }) {
                                    Text(stringResource(R.string.task_edit2_time))
                                }
                            }
                        }
                    }
                }
            }

            item {
                SectionHeader(
                    text = stringResource(R.string.task_edit2_reminders),
                    modifier = Modifier.padding(horizontal = 4.dp),
                )
                SectionCard {
                    if (current.reminders.isEmpty()) {
                        Text(
                            text = stringResource(R.string.task_edit2_reminders_empty),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else {
                        current.reminders.forEachIndexed { index, reminder ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = reminder.date.formatDayMonth(),
                                        style = MaterialTheme.typography.titleSmall,
                                    )
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Text(
                                            text = reminder.time.formatTime(),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                        if (reminder.dateTime.isBefore(java.time.LocalDateTime.now())) {
                                            Text(
                                                text = stringResource(R.string.task_edit2_past),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.error,
                                            )
                                        }
                                    }
                                }
                                TextButton(onClick = { reminderDateIndex = index }) {
                                    Text(stringResource(R.string.task_edit2_date))
                                }
                                TextButton(onClick = { reminderTimeIndex = index }) {
                                    Text(stringResource(R.string.task_edit2_time))
                                }
                                IconButton(onClick = {
                                    update {
                                        it.copy(
                                            reminders = it.reminders.filterIndexed { i, _ ->
                                                i != index
                                            },
                                        )
                                    }
                                }) {
                                    Icon(
                                        imageVector = Icons.Rounded.Delete,
                                        contentDescription = stringResource(R.string.task_edit2_cd_delete_reminder),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                            if (index != current.reminders.lastIndex) {
                                HorizontalDivider(
                                    Modifier.padding(vertical = 4.dp),
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    OutlinedPillButton(
                        text = stringResource(R.string.task_edit2_add_reminder),
                        onClick = {
                            update {
                                it.copy(
                                    reminders = it.reminders + TaskReminder(
                                        dateEpochDay = it.dateEpochDay,
                                        timeMinutes = it.timeMinutes ?: 9 * 60,
                                    ),
                                )
                            }
                        },
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = stringResource(R.string.task_edit2_reminders_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            item {
                SectionHeader(
                    text = stringResource(R.string.task_edit2_color),
                    modifier = Modifier.padding(horizontal = 4.dp),
                )
                SectionCard {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        EventColor.entries.forEach { color ->
                            Surface(
                                modifier = Modifier
                                    .size(38.dp)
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
                                        modifier = Modifier.padding(9.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item {
                PillButton(text = stringResource(R.string.task_edit2_save), onClick = {
                    if (current.title.isBlank()) return@PillButton
                    scope.launch {
                        val toSave = current.copy(
                            title = current.title.trim(),
                            description = current.description.trim(),
                        )
                        // Отменяем и те напоминания, которые пользователь удалил
                        // из списка: иначе их старые alarm-clock останутся.
                        val oldTask = if (toSave.id > 0) repository.get(toSave.id) else null
                        if (oldTask != null) {
                            app.container.scheduleEngine.cancelTask(oldTask)
                        } else if (toSave.id > 0) {
                            app.container.scheduleEngine.cancelTask(toSave)
                        }
                        repository.save(toSave)
                        app.container.scheduleEngine.rescheduleAll()
                        onBack()
                    }
                })
            }

            if (taskId > 0) {
                item {
                    SectionCard {
                        TextButton(onClick = { showDeleteDialog = true }) {
                            Text(
                                stringResource(R.string.task_edit2_delete),
                                color = MaterialTheme.colorScheme.tertiary,
                            )
                        }
                    }
                }
            }
        }
    }

    if (showDatePicker) {
        val state = rememberDatePickerState(initialSelectedDateMillis = current.date.toUtcMillis())
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { millis ->
                        update { it.copy(dateEpochDay = millis.utcMillisToLocalDate().toEpochDay()) }
                    }
                    showDatePicker = false
                }) { Text(stringResource(R.string.common_save)) }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text(stringResource(R.string.common_cancel))
                }
            },
        ) { DatePicker(state = state) }
    }

    if (showTimePicker) {
        val time = current.time ?: LocalTime.of(9, 0)
        val state = rememberTimePickerState(initialHour = time.hour, initialMinute = time.minute, is24Hour = true)
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            title = { Text(stringResource(R.string.task_edit2_time_title)) },
            text = { TimePicker(state = state) },
            confirmButton = {
                TextButton(onClick = {
                    update { it.copy(timeMinutes = state.hour * 60 + state.minute) }
                    showTimePicker = false
                }) { Text(stringResource(R.string.common_save)) }
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) {
                    Text(stringResource(R.string.common_cancel))
                }
            },
        )
    }

    reminderDateIndex?.let { index ->
        current.reminders.getOrNull(index)?.let { reminder ->
            key(reminder.id, index) {
                ReminderDatePickerDialog(
                    initialDate = reminder.date,
                    onDismiss = { reminderDateIndex = null },
                    onConfirm = { date ->
                        updateReminder(index) { it.copy(dateEpochDay = date.toEpochDay()) }
                        reminderDateIndex = null
                    },
                )
            }
        }
    }

    reminderTimeIndex?.let { index ->
        current.reminders.getOrNull(index)?.let { reminder ->
            key(reminder.id, index) {
                ReminderTimePickerDialog(
                    initialTime = reminder.time,
                    onDismiss = { reminderTimeIndex = null },
                    onConfirm = { time ->
                        updateReminder(index) {
                            it.copy(timeMinutes = time.hour * 60 + time.minute)
                        }
                        reminderTimeIndex = null
                    },
                )
            }
        }
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text(stringResource(R.string.task_edit2_delete_title)) },
            text = { Text(stringResource(R.string.task_edit2_delete_body)) },
            confirmButton = {
                TextButton(onClick = {
                    scope.launch {
                        app.container.scheduleEngine.cancelTask(current)
                        repository.delete(current.id)
                        showDeleteDialog = false
                        onBack()
                    }
                }) { Text(stringResource(R.string.common_delete)) }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) {
                    Text(stringResource(R.string.common_cancel))
                }
            },
        )
    }
}


@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ReminderDatePickerDialog(
    initialDate: LocalDate,
    onDismiss: () -> Unit,
    onConfirm: (LocalDate) -> Unit,
) {
    val state = rememberDatePickerState(initialSelectedDateMillis = initialDate.toUtcMillis())
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = {
                state.selectedDateMillis?.let { millis ->
                    onConfirm(millis.utcMillisToLocalDate())
                }
            }) { Text(stringResource(R.string.common_save)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.common_cancel)) }
        },
    ) { DatePicker(state = state) }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ReminderTimePickerDialog(
    initialTime: LocalTime,
    onDismiss: () -> Unit,
    onConfirm: (LocalTime) -> Unit,
) {
    val state = rememberTimePickerState(
        initialHour = initialTime.hour,
        initialMinute = initialTime.minute,
        is24Hour = true,
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.task_edit2_reminder_time_title)) },
        text = { TimePicker(state = state) },
        confirmButton = {
            TextButton(onClick = {
                onConfirm(LocalTime.of(state.hour, state.minute))
            }) { Text(stringResource(R.string.common_save)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.common_cancel)) }
        },
    )
}
