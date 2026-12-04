package ru.piluli.app.ui.tasks

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import ru.piluli.app.domain.Task
import ru.piluli.app.ui.AppViewModelProvider
import ru.piluli.app.ui.components.BotanicalBackground
import ru.piluli.app.ui.components.PillButton
import ru.piluli.app.ui.components.SectionCard
import ru.piluli.app.ui.components.Wordmark
import ru.piluli.app.ui.theme.Lora
import ru.piluli.app.ui.theme.appCardColor
import ru.piluli.app.ui.theme.color
import ru.piluli.app.ui.theme.contrastColor
import ru.piluli.app.util.formatDayMonth
import ru.piluli.app.util.formatTime

@Composable
fun TasksScreen(
    onAddTask: () -> Unit,
    onEditTask: (Long) -> Unit,
    onOpenArchive: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: TasksViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var expandedTaskId by remember { mutableStateOf<Long?>(null) }
    var pendingCompleteTask by remember { mutableStateOf<Task?>(null) }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.refresh() }

    BotanicalBackground(modifier = modifier) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Wordmark()
                        Text(
                            text = "Задачи",
                            style = MaterialTheme.typography.headlineLarge.copy(fontFamily = Lora),
                        )
                    }
                    IconButton(onClick = onOpenArchive) {
                        Icon(
                            imageVector = Icons.Rounded.Archive,
                            contentDescription = "Архив",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            if (state.isLoading) {
                item { Text("Загружаем задачи…", color = MaterialTheme.colorScheme.onSurfaceVariant) }
            } else if (state.tasks.isEmpty()) {
                item {
                    SectionCard {
                        Text(
                            text = "Задач пока нет",
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Spacer(Modifier.height(5.dp))
                        Text(
                            text = "Добавь напоминание о чём-то важном на конкретный день.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            } else {
                items(state.tasks.size) { index ->
                    val task = state.tasks[index]
                    TaskCard(
                        task = task,
                        expanded = expandedTaskId == task.id,
                        onToggle = {
                            expandedTaskId = if (expandedTaskId == task.id) null else task.id
                        },
                        onEdit = { onEditTask(task.id) },
                        onComplete = { pendingCompleteTask = task },
                    )
                }
            }

            item {
                PillButton(
                    text = "Добавить задачу",
                    onClick = onAddTask,
                    icon = Icons.Rounded.Add,
                )
            }
            item { Spacer(Modifier.height(4.dp)) }
        }
    }

    pendingCompleteTask?.let { task ->
        AlertDialog(
            onDismissRequest = { pendingCompleteTask = null },
            title = { Text("Выполнить задачу?") },
            text = { Text(task.title) },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.complete(task)
                        pendingCompleteTask = null
                    },
                ) { Text("Выполнить") }
            },
            dismissButton = {
                TextButton(onClick = { pendingCompleteTask = null }) { Text("Отмена") }
            },
        )
    }
}

@Composable
private fun TaskCard(
    task: Task,
    expanded: Boolean,
    onToggle: () -> Unit,
    onEdit: () -> Unit,
    onComplete: () -> Unit,
) {
    val accent = task.color.color()
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onToggle)
            .animateContentSize(),
        shape = RoundedCornerShape(22.dp),
        color = appCardColor(),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
    ) {
        Column {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 13.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(11.dp),
            ) {
                Surface(
                    modifier = Modifier
                        .size(32.dp)
                        .clickable(onClick = onComplete),
                    shape = CircleShape,
                    color = accent.copy(alpha = 0.14f),
                    border = BorderStroke(1.3.dp, accent),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = "Выполнено",
                            tint = accent,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(accent),
                        )
                        Text(
                            text = task.title,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = task.date.formatDayMonth(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = if (task.isAllDay) "весь день" else task.time?.formatTime().orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = accent,
                        )
                        if (task.hasReminders()) {
                            Icon(
                                imageVector = Icons.Rounded.Notifications,
                                contentDescription = "С напоминанием",
                                tint = accent,
                                modifier = Modifier.size(14.dp),
                            )
                        }
                    }
                }
                IconButton(onClick = onEdit) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = "Изменить задачу",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(19.dp),
                    )
                }
            }

            if (expanded) {
                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 14.dp),
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                )
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(7.dp),
                ) {
                    Text(
                        text = task.description.ifBlank { "Без описания" },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = reminderDescription(task),
                        style = MaterialTheme.typography.bodySmall,
                        color = accent,
                    )
                }
            }
        }
    }
}

private fun reminderDescription(task: Task): String {
    if (task.timeMinutes == null) return "Без времени · напоминаний нет"
    val parts = buildList {
        task.reminderDaysBefore?.let { add("за $it дн.") }
        task.reminderHoursBefore?.let { add("за $it ч.") }
        if (task.reminderAtTime) add("в момент времени")
    }
    return if (parts.isEmpty()) "Без напоминаний" else "Напомнить: " + parts.joinToString(", ")
}
