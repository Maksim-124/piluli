package ru.piluli.app.ui.archive

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material3.AlertDialog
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import ru.piluli.app.R
import ru.piluli.app.domain.Course
import ru.piluli.app.domain.Task
import ru.piluli.app.ui.AppViewModelProvider
import ru.piluli.app.ui.components.BotanicalBackground
import ru.piluli.app.ui.components.honorLazyColumnBottomPadding
import ru.piluli.app.ui.components.SectionCard
import ru.piluli.app.ui.components.SectionHeader
import ru.piluli.app.ui.theme.Lora
import ru.piluli.app.ui.theme.color
import ru.piluli.app.util.formatDayMonth
import ru.piluli.app.util.formatTime

@Composable
fun ArchiveScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ArchiveViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var deleteCourse by remember { mutableStateOf<Course?>(null) }
    var deleteTask by remember { mutableStateOf<Task?>(null) }

    val honorBottomPadding = honorLazyColumnBottomPadding()
    BotanicalBackground(modifier = modifier) {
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
                        text = stringResource(R.string.archive2_title),
                        style = MaterialTheme.typography.headlineLarge.copy(fontFamily = Lora),
                    )
                }
            }

            if (state.courses.isNotEmpty()) {
                item {
                    SectionHeader(
                        text = stringResource(R.string.archive2_courses_section),
                        modifier = Modifier.padding(horizontal = 4.dp),
                    )
                }
                items(state.courses.size) { index ->
                    val course = state.courses[index]
                    SectionCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Surface(modifier = Modifier.size(11.dp), shape = CircleShape, color = course.color.color()) {}
                            Column(modifier = Modifier.weight(1f)) {
                                Text(course.name, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = stringResource(
                                        R.string.archive2_course_meta,
                                        course.startDate.formatDayMonth(),
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFF4F8B62),
                                )
                            }
                            IconButton(onClick = { viewModel.restoreCourse(course) }) {
                                Icon(
                                    Icons.Rounded.Restore,
                                    contentDescription = stringResource(R.string.archive2_cd_restore),
                                )
                            }
                            IconButton(onClick = { deleteCourse = course }) {
                                Icon(
                                    Icons.Rounded.Delete,
                                    contentDescription = stringResource(R.string.common_delete),
                                    tint = MaterialTheme.colorScheme.tertiary,
                                )
                            }
                        }
                    }
                }
            }

            if (state.tasks.isNotEmpty()) {
                item {
                    SectionHeader(
                        text = stringResource(R.string.archive2_tasks_section),
                        modifier = Modifier.padding(horizontal = 4.dp),
                    )
                }
                items(state.tasks.size) { index ->
                    val task = state.tasks[index]
                    SectionCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Surface(modifier = Modifier.size(11.dp), shape = CircleShape, color = task.color.color()) {}
                            Column(modifier = Modifier.weight(1f)) {
                                Text(task.title, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = "${task.date.formatDayMonth()}${task.time?.let { ", " + it.formatTime() }.orEmpty()}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            IconButton(onClick = { viewModel.restoreTask(task) }) {
                                Icon(
                                    Icons.Rounded.Restore,
                                    contentDescription = stringResource(R.string.archive2_cd_restore),
                                )
                            }
                            IconButton(onClick = { deleteTask = task }) {
                                Icon(
                                    Icons.Rounded.Delete,
                                    contentDescription = stringResource(R.string.common_delete),
                                    tint = MaterialTheme.colorScheme.tertiary,
                                )
                            }
                        }
                    }
                }
            }

            if (!state.isLoading && state.courses.isEmpty() && state.tasks.isEmpty()) {
                item {
                    SectionCard {
                        Text(
                            stringResource(R.string.archive2_empty_title),
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            stringResource(R.string.archive2_empty_body),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            item { Spacer(Modifier.height(4.dp)) }
        }
    }

    deleteCourse?.let { course ->
        AlertDialog(
            onDismissRequest = { deleteCourse = null },
            title = { Text(stringResource(R.string.course_edit2_delete_title)) },
            text = {
                Text(stringResource(R.string.archive2_delete_course_body, course.name))
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.deleteCourse(course)
                    deleteCourse = null
                }) { Text(stringResource(R.string.common_delete)) }
            },
            dismissButton = {
                TextButton(onClick = { deleteCourse = null }) {
                    Text(stringResource(R.string.common_cancel))
                }
            },
        )
    }

    deleteTask?.let { task ->
        AlertDialog(
            onDismissRequest = { deleteTask = null },
            title = { Text(stringResource(R.string.task_edit2_delete_title)) },
            text = {
                Text(stringResource(R.string.archive2_delete_task_body, task.title))
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.deleteTask(task)
                    deleteTask = null
                }) { Text(stringResource(R.string.common_delete)) }
            },
            dismissButton = {
                TextButton(onClick = { deleteTask = null }) {
                    Text(stringResource(R.string.common_cancel))
                }
            },
        )
    }
}
