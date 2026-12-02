package ru.piluli.app.ui.today

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.Lifecycle
import kotlinx.coroutines.delay
import ru.piluli.app.R
import ru.piluli.app.domain.DayStatus
import ru.piluli.app.ui.AppViewModelProvider
import ru.piluli.app.ui.components.BotanicalBackground
import ru.piluli.app.ui.components.CourseRing
import ru.piluli.app.ui.components.PackGrid
import ru.piluli.app.ui.components.PermissionBanner
import ru.piluli.app.ui.components.PillButton
import ru.piluli.app.ui.components.SectionCard
import ru.piluli.app.ui.components.SectionHeader
import ru.piluli.app.ui.components.SoftTag
import ru.piluli.app.ui.components.Wordmark
import ru.piluli.app.ui.theme.Lora
import ru.piluli.app.util.formatFullDate
import ru.piluli.app.util.formatTime
import ru.piluli.app.util.openNotificationSettings

@Composable
fun TodayScreen(
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: TodayViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        viewModel.refresh()
    }
    androidx.compose.runtime.LaunchedEffect(Unit) {
        while (true) {
            delay(60_000)
            viewModel.refresh()
        }
    }

    BotanicalBackground(modifier = modifier) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(
                start = 20.dp,
                end = 20.dp,
                top = 18.dp,
                bottom = 28.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item {
                TodayHeader(
                    date = state.today.formatFullDate(),
                    onOpenSettings = onOpenSettings,
                )
            }

            item {
                HeroCard(
                    state = state,
                    onMarkTaken = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        viewModel.markTaken()
                    },
                    onUndo = viewModel::undo,
                )
            }

            if (!state.isLoading && !state.notificationsEnabled) {
                item {
                    PermissionBanner(
                        onEnable = { openNotificationSettings(context) },
                    )
                }
            }

            item {
                PackCard(state = state)
            }

            if (state.streak > 0) {
                item { StreakCard(streak = state.streak) }
            }

            item { TipCard(dayInCourse = state.dayInCourse) }

            item { Spacer(Modifier.height(4.dp)) }
        }
    }
}

@Composable
private fun TodayHeader(
    date: String,
    onOpenSettings: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Wordmark()
            Text(
                text = date,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        IconButton(onClick = onOpenSettings) {
            Icon(
                imageVector = Icons.Rounded.Settings,
                contentDescription = stringResource(R.string.today_settings),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun HeroCard(
    state: TodayUiState,
    onMarkTaken: () -> Unit,
    onUndo: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val brush = Brush.linearGradient(
        colors = listOf(
            colors.primaryContainer,
            colors.surface,
        ),
    )
    val isCourseDone = state.dayInCourse == 28 && state.isTaken
    val title = when {
        isCourseDone -> stringResource(R.string.today_course_done_title)
        state.isTaken -> stringResource(R.string.today_taken_title)
        state.reminderPassed -> stringResource(R.string.today_overdue_title)
        else -> stringResource(R.string.today_pending_title)
    }
    val body = when {
        isCourseDone -> stringResource(R.string.today_course_done_body)
        state.isTaken -> stringResource(
            R.string.today_taken_at,
            state.takenAt?.formatTime().orEmpty(),
        )
        state.reminderPassed -> stringResource(
            R.string.today_reminder_passed,
            state.reminderTime.formatTime(),
        )
        else -> stringResource(
            R.string.today_reminder_at,
            state.reminderTime.formatTime(),
        )
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .background(brush),
    ) {
        Column(
            modifier = Modifier.padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                SoftTag(
                    text = stringResource(R.string.today_course, state.courseNumber),
                )
                Text(
                    text = stringResource(R.string.today_day_short, state.dayInCourse)
                        .uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.onPrimaryContainer.copy(alpha = 0.7f),
                )
            }

            Spacer(Modifier.height(10.dp))

            CourseRing(
                progress = state.progress.passedDays / 28f,
                content = {
                    if (state.isTaken) {
                        Surface(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .size(34.dp),
                            shape = CircleShape,
                            color = colors.tertiary,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = stringResource(R.string.cd_day_taken, state.dayInCourse),
                                tint = colors.onTertiary,
                                modifier = Modifier.padding(7.dp),
                            )
                        }
                    }
                },
            )

            Spacer(Modifier.height(6.dp))

            Text(
                text = title,
                style = MaterialTheme.typography.headlineMedium.copy(fontFamily = Lora),
                color = colors.onPrimaryContainer,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = body,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onPrimaryContainer.copy(alpha = 0.72f),
                textAlign = TextAlign.Center,
            )

            Spacer(Modifier.height(18.dp))

            if (state.isTaken) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = CircleShape,
                    color = colors.primaryContainer.copy(alpha = 0.75f),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            tint = colors.primary,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(Modifier.size(8.dp))
                        Text(
                            text = stringResource(R.string.today_saved),
                            style = MaterialTheme.typography.titleSmall,
                            color = colors.onPrimaryContainer,
                        )
                    }
                }
                TextButton(onClick = onUndo) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Undo,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.size(6.dp))
                    Text(stringResource(R.string.today_undo))
                }
            } else {
                PillButton(
                    text = stringResource(R.string.today_mark),
                    onClick = onMarkTaken,
                    icon = Icons.Rounded.Check,
                    containerColor = colors.primary,
                    contentColor = colors.onPrimary,
                )
            }
        }
    }
}

@Composable
private fun PackCard(state: TodayUiState) {
    SectionCard {
        SectionHeader(
            text = stringResource(R.string.today_pack_title),
            trailing = {
                Text(
                    text = stringResource(R.string.today_pack_taken, state.progress.taken),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            },
        )
        Spacer(Modifier.height(14.dp))
        PackGrid(days = state.packDays)
    }
}

@Composable
private fun StreakCard(streak: Int) {
    SectionCard {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.secondaryContainer,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Spa,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.padding(11.dp).size(22.dp),
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = pluralStringResource(R.plurals.days_in_a_row, streak, streak),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = stringResource(R.string.today_streak_body),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun TipCard(dayInCourse: Int) {
    val tips = stringArrayResource(R.array.today_tips)
    if (tips.isEmpty()) return
    val tip = tips[(dayInCourse - 1).coerceAtLeast(0) % tips.size]
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = stringResource(R.string.today_tip_label).uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.65f),
            )
            Text(
                text = tip,
                style = MaterialTheme.typography.bodyMedium.copy(fontFamily = Lora),
                color = MaterialTheme.colorScheme.onSecondaryContainer,
            )
        }
    }
}
