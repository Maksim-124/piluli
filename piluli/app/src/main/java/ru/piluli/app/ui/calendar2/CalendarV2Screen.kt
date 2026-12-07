package ru.piluli.app.ui.calendar2

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit
import kotlinx.coroutines.flow.collectLatest
import ru.piluli.app.R
import ru.piluli.app.domain.Course
import ru.piluli.app.domain.CourseDayCalculator
import ru.piluli.app.domain.CourseDayStatus
import ru.piluli.app.domain.CourseHistory
import ru.piluli.app.domain.Task
import ru.piluli.app.ui.AppViewModelProvider
import ru.piluli.app.ui.components.BotanicalBackground
import ru.piluli.app.ui.components.SectionCard
import ru.piluli.app.ui.components.Wordmark
import ru.piluli.app.ui.theme.Lora
import ru.piluli.app.ui.theme.color
import ru.piluli.app.ui.theme.contrastColor
import ru.piluli.app.util.formatFullDate
import ru.piluli.app.util.formatMonthYear
import ru.piluli.app.util.formatTime

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalendarV2Screen(
    onOpenTask: (Long) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: CalendarV2ViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val pagerState = rememberPagerState(initialPage = pageForMonth(state.month)) {
        PAGER_MONTH_COUNT
    }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var pendingCompleteTask by remember { mutableStateOf<ru.piluli.app.domain.Task?>(null) }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.refresh() }

    LaunchedEffect(state.month) {
        val target = pageForMonth(state.month)
        if (pagerState.currentPage != target) pagerState.animateScrollToPage(target)
    }
    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.settledPage }.collectLatest { page ->
            viewModel.setMonth(monthForPage(page))
        }
    }

    BotanicalBackground(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Wordmark()
                    Text(
                        text = "Календарь",
                        style = MaterialTheme.typography.headlineLarge.copy(fontFamily = Lora),
                    )
                }
                if (state.month != YearMonth.now()) {
                    TextButton(onClick = viewModel::goToToday) {
                        Text("Сегодня")
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = { viewModel.setMonth(state.month.minusMonths(1)) }) {
                    Icon(Icons.Rounded.ChevronLeft, contentDescription = "Предыдущий месяц")
                }
                Text(
                    text = state.month.formatMonthYear(),
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.titleLarge.copy(fontFamily = Lora),
                )
                IconButton(onClick = { viewModel.setMonth(state.month.plusMonths(1)) }) {
                    Icon(Icons.Rounded.ChevronRight, contentDescription = "Следующий месяц")
                }
            }

            SectionCard(
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    WeekHeader()
                    HorizontalPager(
                        state = pagerState,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(62.dp * 6 + 4.dp),
                        beyondViewportPageCount = 1,
                    ) { page ->
                        CalendarMonthPage(
                            month = monthForPage(page),
                            courses = state.courses,
                            tasks = state.tasks,
                            history = state.history,
                            today = state.today,
                            onDateClick = viewModel::selectDate,
                        )
                    }
                }
            }

            Text(
                text = "Точки — курсы и задачи. Заливка — принято, контур — пропуск.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }

    state.selectedDate?.let { date ->
        ModalBottomSheet(
            onDismissRequest = { viewModel.selectDate(null) },
            sheetState = sheetState,
        ) {
            DayEventsSheet(
                date = date,
                state = state,
                onToggleDose = { course, doseIndex, taken ->
                    viewModel.toggleDose(course, date, doseIndex, taken)
                },
                onCompleteTask = { pendingCompleteTask = it },
                onOpenTask = onOpenTask,
            )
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
                        viewModel.completeTask(task)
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
private fun CalendarMonthPage(
    month: YearMonth,
    courses: List<Course>,
    tasks: List<Task>,
    history: CourseHistory,
    today: LocalDate,
    onDateClick: (LocalDate) -> Unit,
) {
    val first = month.atDay(1)
    val leading = first.dayOfWeek.value - DayOfWeek.MONDAY.value
    val days = month.lengthOfMonth()
    val cellCount = ((leading + days + 6) / 7) * 7
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        repeat(cellCount / 7) { week ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                repeat(7) { weekday ->
                    val index = week * 7 + weekday
                    val day = index - leading + 1
                    if (day in 1..days) {
                        val date = month.atDay(day)
                        DayCell(
                            date = date,
                            markers = markersFor(date, courses, tasks, history, today),
                            today = today,
                            onClick = { onDateClick(date) },
                            modifier = Modifier.weight(1f),
                        )
                    } else {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun DayCell(
    date: LocalDate,
    markers: List<CalendarMarker>,
    today: LocalDate,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .height(62.dp)
            .padding(1.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp)) {
            val isToday = date == today
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .then(
                        if (isToday) {
                            Modifier
                                .background(MaterialTheme.colorScheme.primaryContainer)
                                .border(
                                    1.dp,
                                    MaterialTheme.colorScheme.primary,
                                    CircleShape,
                                )
                        } else {
                            Modifier
                        },
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = date.dayOfMonth.toString(),
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontSize = 17.sp,
                        lineHeight = 20.sp,
                        fontWeight = if (isToday) FontWeight.Bold else FontWeight.SemiBold,
                        // Ореол цвета карточки держит цифры читаемыми на фото-фоне,
                        // когда карточка полупрозрачная.
                        shadow = if (isToday) {
                            null
                        } else {
                            Shadow(
                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
                                blurRadius = 2.5f,
                            )
                        },
                    ),
                    color = if (isToday) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                )
            }
            MarkerDots(markers)
        }
    }
}

@Composable
private fun MarkerDots(markers: List<CalendarMarker>) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        markers.take(3).forEach { marker ->
            val color = marker.color.color()
            val filled = when (marker.courseStatus) {
                CourseDayStatus.MISSED -> false
                CourseDayStatus.UPCOMING -> true
                else -> true
            }
            val alpha = when (marker.courseStatus) {
                CourseDayStatus.UPCOMING, CourseDayStatus.TODAY_PENDING -> 0.55f
                CourseDayStatus.PARTIAL, CourseDayStatus.TODAY_PARTIAL -> 0.72f
                else -> 1f
            }
            Surface(
                modifier = Modifier.size(5.dp),
                shape = CircleShape,
                color = if (filled) color.copy(alpha = alpha) else Color.Transparent,
                border = if (!filled) BorderStroke(1.dp, color) else null,
            ) {}
        }
        if (markers.size > 3) {
            Surface(
                shape = RoundedCornerShape(4.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
            ) {
                Text(
                    text = "+${markers.size - 3}",
                    modifier = Modifier.padding(horizontal = 2.dp, vertical = 1.dp),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

private fun markersFor(
    date: LocalDate,
    courses: List<Course>,
    tasks: List<Task>,
    history: CourseHistory,
    today: LocalDate,
): List<CalendarMarker> {
    val result = mutableListOf<CalendarMarker>()
    courses.forEach { course ->
        if (course.isScheduled(date)) {
            result += CalendarMarker(
                color = course.color,
                courseStatus = CourseDayCalculator.dayState(course, date, today, history).status,
                title = course.name,
            )
        }
    }
    tasks.filter { it.dateEpochDay == date.toEpochDay() }.forEach { task ->
        result += CalendarMarker(
            color = task.color,
            isTask = true,
            title = task.title,
        )
    }
    return result
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DayEventsSheet(
    date: LocalDate,
    state: CalendarV2UiState,
    onToggleDose: (Course, Int, Boolean) -> Unit,
    onCompleteTask: (Task) -> Unit,
    onOpenTask: (Long) -> Unit,
) {
    val courses = state.courses.filter { it.isScheduled(date) }
    val tasks = state.tasks.filter { it.dateEpochDay == date.toEpochDay() }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text(
            text = date.formatFullDate(),
            style = MaterialTheme.typography.titleLarge.copy(fontFamily = Lora),
        )
        if (courses.isEmpty() && tasks.isEmpty()) {
            Text(
                text = "На этот день ничего не запланировано.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        courses.forEach { course ->
            val dayState = CourseDayCalculator.dayState(course, date, state.today, state.history)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(modifier = Modifier.size(10.dp), shape = CircleShape, color = course.color.color()) {}
                    Text(course.name, style = MaterialTheme.typography.titleSmall)
                    Text(
                        text = statusLabel(dayState.status),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                course.normalizedDoseTimes().forEachIndexed { index, time ->
                    val taken = dayState.doseStates.getOrElse(index) { false }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable(enabled = date <= state.today) {
                                onToggleDose(course, index, taken)
                            }
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(9.dp),
                    ) {
                        Surface(
                            modifier = Modifier.size(25.dp),
                            shape = CircleShape,
                            color = if (taken) course.color.color() else Color.Transparent,
                            border = BorderStroke(1.3.dp, course.color.color()),
                        ) {
                            if (taken) {
                                Icon(
                                    Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = course.color.contrastColor(),
                                    modifier = Modifier.padding(5.dp),
                                )
                            }
                        }
                        Text(
                            text = "Доза ${index + 1} · ${time.formatTime()} · ${course.doseLabel}",
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
            }
        }
        if (tasks.isNotEmpty()) {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            tasks.forEach { task ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Surface(modifier = Modifier.size(10.dp), shape = CircleShape, color = task.color.color()) {}
                    Column(modifier = Modifier.weight(1f)) {
                        Text(task.title, style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = if (task.isAllDay) "весь день" else task.time?.formatTime().orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    TextButton(onClick = { onOpenTask(task.id) }) { Text("Открыть") }
                    TextButton(onClick = { onCompleteTask(task) }) { Text("Готово") }
                }
            }
        }
        Spacer(Modifier.height(10.dp))
    }
}

private fun statusLabel(status: CourseDayStatus): String = when (status) {
    CourseDayStatus.TAKEN, CourseDayStatus.TODAY_TAKEN -> "принято"
    CourseDayStatus.PARTIAL, CourseDayStatus.TODAY_PARTIAL -> "частично"
    CourseDayStatus.MISSED -> "пропуск"
    CourseDayStatus.TODAY_PENDING -> "сегодня"
    CourseDayStatus.UPCOMING -> "впереди"
    CourseDayStatus.REST -> "отдых"
    CourseDayStatus.BEFORE_START -> "до начала"
}

private const val PAGER_MONTH_COUNT = 1200
private val PAGER_START_MONTH = YearMonth.of(2000, 1)

private fun pageForMonth(month: YearMonth): Int =
    ChronoUnit.MONTHS.between(PAGER_START_MONTH, month)
        .toInt()
        .coerceIn(0, PAGER_MONTH_COUNT - 1)

private fun monthForPage(page: Int): YearMonth = PAGER_START_MONTH.plusMonths(page.toLong())

@Composable
private fun WeekHeader() {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        listOf("Пн", "Вт", "Ср", "Чт", "Пт", "Сб", "Вс").forEach { label ->
            Text(
                text = label,
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}
