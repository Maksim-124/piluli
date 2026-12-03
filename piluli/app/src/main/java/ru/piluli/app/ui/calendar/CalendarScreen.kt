package ru.piluli.app.ui.calendar

import android.app.ActivityManager
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit
import kotlin.math.abs
import ru.piluli.app.R
import ru.piluli.app.domain.CalendarAnimation
import ru.piluli.app.domain.CourseCalendar
import ru.piluli.app.domain.DayStatus
import ru.piluli.app.ui.AppViewModelProvider
import ru.piluli.app.ui.components.BotanicalBackground
import ru.piluli.app.ui.components.CalendarDayCell
import ru.piluli.app.ui.components.CourseProgressBar
import ru.piluli.app.ui.components.LegendChip
import ru.piluli.app.ui.components.OutlinedPillButton
import ru.piluli.app.ui.components.PillButton
import ru.piluli.app.ui.components.SectionCard
import ru.piluli.app.ui.components.SoftTag
import ru.piluli.app.ui.model.CalendarDayUi
import ru.piluli.app.ui.theme.Lora
import ru.piluli.app.util.formatFullDate
import ru.piluli.app.util.formatMonthYear
import ru.piluli.app.util.formatTime
import ru.piluli.app.util.toLocalTime
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.flow.collectLatest

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CalendarScreen(
    modifier: Modifier = Modifier,
    viewModel: CalendarViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val lowRam = remember {
        val memoryInfo = ActivityManager.MemoryInfo()
        context.getSystemService(ActivityManager::class.java).getMemoryInfo(memoryInfo)
        memoryInfo.totalMem < 4L * 1024 * 1024 * 1024
    }
    val effectiveAnimation = state.calendarAnimation.resolve(lowRam)
    val pagerState = rememberPagerState(initialPage = pageForMonth(state.month)) {
        PAGER_MONTH_COUNT
    }
    var pendingRetroDate by remember { mutableStateOf<LocalDate?>(null) }
    var pendingRemoveDate by remember { mutableStateOf<LocalDate?>(null) }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        viewModel.refresh()
    }

    if (effectiveAnimation == CalendarAnimation.PAGER) {
        LaunchedEffect(state.month) {
            val target = pageForMonth(state.month)
            if (pagerState.currentPage != target) {
                pagerState.animateScrollToPage(target)
            }
        }
        LaunchedEffect(pagerState) {
            snapshotFlow { pagerState.settledPage }.collectLatest { page ->
                viewModel.setMonth(monthForPage(page))
            }
        }
    }

    BotanicalBackground(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = stringResource(R.string.calendar_title),
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                if (state.month != YearMonth.now() || state.selectedDate != state.today) {
                    TextButton(onClick = viewModel::goToToday) {
                        Text(stringResource(R.string.common_today))
                    }
                }
            }

            MonthSelector(
                month = state.month,
                onPrevious = viewModel::previousMonth,
                onNext = viewModel::nextMonth,
            )

            SectionCard(
                contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = stringResource(
                            R.string.calendar_summary_course,
                            state.courseNumber,
                            state.dayInCourse,
                        ),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = stringResource(
                            R.string.calendar_summary_counts,
                            state.takenCount,
                            state.missedCount,
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.height(14.dp))
                CourseProgressBar(progress = state.courseProgress)
            }

            WeekHeader()

            if (effectiveAnimation == CalendarAnimation.PAGER) {
                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                    val cellHeight = (maxWidth - 12.dp) / 7
                    HorizontalPager(
                        state = pagerState,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(cellHeight * 6 + 10.dp),
                        beyondViewportPageCount = 1,
                    ) { page ->
                        MonthPage(
                            month = monthForPage(page),
                            state = state,
                            onSelect = viewModel::selectDate,
                        )
                    }
                }
            } else {
                EconomyMonthBlock(
                    state = state,
                    onSelect = viewModel::selectDate,
                    onPrevious = viewModel::previousMonth,
                    onNext = viewModel::nextMonth,
                )
            }

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                LegendChip(
                    label = stringResource(R.string.calendar_legend_taken),
                    color = MaterialTheme.colorScheme.primary,
                )
                LegendChip(
                    label = stringResource(R.string.calendar_legend_missed),
                    color = MaterialTheme.colorScheme.tertiary,
                    filled = false,
                )
                LegendChip(
                    label = stringResource(R.string.calendar_legend_today),
                    color = MaterialTheme.colorScheme.primary,
                    filled = false,
                )
                LegendChip(
                    label = stringResource(R.string.calendar_legend_upcoming),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                )
            }

            SelectedDayCard(
                state = state,
                onMark = {
                    if (state.selectedDate == state.today) {
                        viewModel.markSelected()
                    } else {
                        pendingRetroDate = state.selectedDate
                    }
                },
                onRemove = { pendingRemoveDate = state.selectedDate },
            )

            Spacer(Modifier.height(8.dp))
        }
    }

    val retroDate = pendingRetroDate
    if (retroDate != null) {
        AlertDialog(
            onDismissRequest = { pendingRetroDate = null },
            title = { Text(stringResource(R.string.calendar_confirm_retro_title)) },
            text = { Text(stringResource(R.string.calendar_confirm_retro_body)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.markSelected()
                        pendingRetroDate = null
                    },
                ) {
                    Text(stringResource(R.string.calendar_confirm_yes))
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingRetroDate = null }) {
                    Text(stringResource(R.string.common_cancel))
                }
            },
        )
    }

    val removeDate = pendingRemoveDate
    if (removeDate != null) {
        AlertDialog(
            onDismissRequest = { pendingRemoveDate = null },
            title = { Text(stringResource(R.string.calendar_confirm_remove_title)) },
            text = { Text(stringResource(R.string.calendar_confirm_remove_body)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.undoSelected()
                        pendingRemoveDate = null
                    },
                ) {
                    Text(stringResource(R.string.calendar_confirm_remove_yes))
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingRemoveDate = null }) {
                    Text(stringResource(R.string.common_cancel))
                }
            },
        )
    }
}

@Composable
private fun MonthSelector(
    month: YearMonth,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        IconButton(onClick = onPrevious) {
            Icon(
                imageVector = Icons.Rounded.ChevronLeft,
                contentDescription = stringResource(R.string.calendar_prev_month),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Text(
            text = month.formatMonthYear(),
            style = MaterialTheme.typography.titleLarge.copy(fontFamily = Lora),
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center,
        )
        IconButton(onClick = onNext) {
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = stringResource(R.string.calendar_next_month),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun WeekHeader() {
    val labels = listOf("Пн", "Вт", "Ср", "Чт", "Пт", "Сб", "Вс")
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        labels.forEach { label ->
            Text(
                text = label,
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun SelectedDayCard(
    state: CalendarUiState,
    onMark: () -> Unit,
    onRemove: () -> Unit,
) {
    val selected = state.selectedDate
    val intake = state.selectedIntake
    val takenTime = intake?.takenAtMillis?.toLocalTime()?.formatTime().orEmpty()
    val statusText = when {
        state.selectedStatus == DayStatus.TAKEN || state.selectedStatus == DayStatus.TODAY_TAKEN -> {
            when {
                intake == null -> stringResource(R.string.calendar_selected_taken_default)
                intake.retroactive -> stringResource(R.string.calendar_selected_retroactive)
                else -> stringResource(R.string.calendar_selected_taken, takenTime)
            }
        }
        state.selectedStatus == DayStatus.MISSED -> stringResource(R.string.calendar_selected_missed)
        state.selectedStatus == DayStatus.TODAY_PENDING ->
            stringResource(R.string.calendar_selected_pending)
        state.selectedStatus == DayStatus.UPCOMING -> stringResource(R.string.calendar_selected_upcoming)
        else -> stringResource(R.string.calendar_selected_before_start)
    }

    SectionCard(
        contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Text(
                    text = selected.formatFullDate(),
                    style = MaterialTheme.typography.titleLarge.copy(fontFamily = Lora),
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = if (state.selectedDayInCourse == 0) {
                        stringResource(R.string.calendar_selected_before_start)
                    } else {
                        stringResource(R.string.calendar_selected_day, state.selectedDayInCourse)
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (selected == state.today) {
                SoftTag(text = stringResource(R.string.common_today))
            }
        }

        Spacer(Modifier.height(12.dp))
        Text(
            text = statusText,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(Modifier.height(16.dp))

        when {
            !state.canEditSelected -> {
                Text(
                    text = if (state.selectedStatus == DayStatus.UPCOMING) {
                        stringResource(R.string.calendar_selected_upcoming)
                    } else {
                        stringResource(R.string.calendar_selected_before_start)
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            state.selectedStatus == DayStatus.TAKEN ||
                state.selectedStatus == DayStatus.TODAY_TAKEN -> {
                OutlinedPillButton(
                    text = stringResource(R.string.calendar_remove),
                    onClick = onRemove,
                    icon = Icons.AutoMirrored.Rounded.Undo,
                )
            }
            else -> {
                PillButton(
                    text = stringResource(R.string.calendar_mark),
                    onClick = onMark,
                    icon = Icons.Rounded.Check,
                )
            }
        }
    }
}

@Composable
private fun MonthPage(
    month: YearMonth,
    state: CalendarUiState,
    onSelect: (LocalDate) -> Unit,
) {
    val days = remember(
        month,
        state.takenDays,
        state.today,
        state.startDate,
        state.selectedDate,
    ) {
        monthDays(month, state)
    }
    MonthGrid(days = days, onSelect = onSelect)
}

@Composable
private fun EconomyMonthBlock(
    state: CalendarUiState,
    onSelect: (LocalDate) -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
) {
    val density = LocalDensity.current
    val threshold = with(density) { 36.dp.toPx() }
    val offset = remember { mutableFloatStateOf(0f) }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                translationX = offset.floatValue
                clip = true
            }
            .pointerInput(state.month, state.takenDays, state.selectedDate) {
                var drag = 0f
                detectHorizontalDragGestures(
                    onHorizontalDrag = { change, amount ->
                        change.consume()
                        drag += amount
                        offset.floatValue = drag
                    },
                    onDragEnd = {
                        if (abs(drag) > threshold) {
                            if (drag < 0f) onNext() else onPrevious()
                        }
                        drag = 0f
                        offset.floatValue = 0f
                    },
                    onDragCancel = {
                        drag = 0f
                        offset.floatValue = 0f
                    },
                )
            },
    ) {
        MonthPage(
            month = state.month,
            state = state,
            onSelect = onSelect,
        )
    }
}

private const val PAGER_MONTH_COUNT = 1200
private val PAGER_START_MONTH = YearMonth.of(2000, 1)

private fun pageForMonth(month: YearMonth): Int =
    ChronoUnit.MONTHS.between(PAGER_START_MONTH, month)
        .toInt()
        .coerceIn(0, PAGER_MONTH_COUNT - 1)

private fun monthForPage(page: Int): YearMonth =
    PAGER_START_MONTH.plusMonths(page.toLong())


private fun monthDays(
    month: YearMonth,
    state: CalendarUiState,
): List<CalendarDayUi> = CourseCalendar.monthGrid(month).map { date ->
    if (date == null) {
        CalendarDayUi(date = null)
    } else {
        CalendarDayUi(
            date = date,
            status = CourseCalendar.status(
                date = date,
                today = state.today,
                start = state.startDate,
                takenDays = state.takenDays,
            ),
            isToday = date == state.today,
            isSelected = date == state.selectedDate,
        )
    }
}

@Composable
private fun MonthGrid(
    days: List<CalendarDayUi>,
    onSelect: (LocalDate) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        days.chunked(7).forEach { week ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                week.forEach { day ->
                    CalendarDayCell(
                        day = day,
                        onClick = { day.date?.let(onSelect) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}
