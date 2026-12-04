package ru.piluli.app.ui.courses

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Divider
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
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import ru.piluli.app.domain.Course
import ru.piluli.app.domain.CourseDayCalculator
import ru.piluli.app.domain.CourseDayState
import ru.piluli.app.domain.CourseDayStatus
import ru.piluli.app.domain.CourseHistory
import ru.piluli.app.domain.CourseScheduleType
import ru.piluli.app.domain.EventColor
import ru.piluli.app.ui.AppViewModelProvider
import ru.piluli.app.ui.components.BotanicalBackground
import ru.piluli.app.ui.components.CourseRing
import ru.piluli.app.ui.components.OutlinedPillButton
import ru.piluli.app.ui.components.PillButton
import ru.piluli.app.ui.components.SectionCard
import ru.piluli.app.ui.components.Wordmark
import ru.piluli.app.ui.theme.Lora
import ru.piluli.app.ui.theme.appCardColor
import ru.piluli.app.ui.theme.color
import ru.piluli.app.ui.theme.contrastColor
import ru.piluli.app.util.formatFullDate
import ru.piluli.app.util.formatMonthYear
import ru.piluli.app.util.formatTime

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CoursesScreen(
    onOpenSettings: () -> Unit,
    onAddCourse: () -> Unit,
    onEditCourse: (Long) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: CoursesViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val expandedIds = remember { mutableStateListOf<Long>() }
    var defaultsApplied by remember { mutableStateOf(false) }
    var selectedDay by remember { mutableStateOf<SelectedCourseDay?>(null) }
    var fullGridCourse by remember { mutableStateOf<CourseUi?>(null) }
    var compactMonth by remember { mutableStateOf(YearMonth.now()) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        viewModel.refresh()
        viewModel.archiveFinishedCourses()
    }

    LaunchedEffect(state.courses) {
        if (!defaultsApplied && state.courses.isNotEmpty()) {
            val active = state.courses.firstOrNull { it.course.isActive(state.today) }
                ?: state.courses.firstOrNull()
            if (active != null) expandedIds.add(active.course.id)
            defaultsApplied = true
        }
        viewModel.archiveFinishedCourses()
    }

    BotanicalBackground(modifier = modifier) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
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
                            text = "Курсы",
                            style = MaterialTheme.typography.headlineLarge.copy(fontFamily = Lora),
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                    }
                    IconButton(onClick = onOpenSettings) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = "Настройки",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            if (state.isLoading) {
                item { Text("Загружаем курсы…", color = MaterialTheme.colorScheme.onSurfaceVariant) }
            } else if (state.courses.isEmpty()) {
                item {
                    EmptyCoursesCard()
                }
            } else {
                items(state.courses.size) { index ->
                    val item = state.courses[index]
                    val expanded = item.course.id in expandedIds
                    CourseCard(
                        item = item,
                        today = state.today,
                        expanded = expanded,
                        onToggle = {
                            if (expanded) expandedIds.remove(item.course.id)
                            else expandedIds.add(item.course.id)
                        },
                        onEdit = { onEditCourse(item.course.id) },
                        onDayClick = { date -> selectedDay = SelectedCourseDay(item.course.id, date) },
                        onShowAllDays = { fullGridCourse = item },
                        onDoseToggle = { doseIndex, taken ->
                            if (taken) viewModel.unmarkDose(item.course, state.today, doseIndex)
                            else viewModel.markDose(item.course, state.today, doseIndex)
                        },
                    )
                }
            }

            item {
                CourseMonthCard(
                    month = compactMonth,
                    courses = state.courses.map { it.course },
                    history = state.history,
                    onMonthChange = { compactMonth = it },
                )
            }

            item {
                PillButton(
                    text = "Добавить курс",
                    onClick = onAddCourse,
                    icon = Icons.Rounded.Add,
                )
            }

            item { Spacer(Modifier.height(4.dp)) }
        }
    }

    selectedDay?.let { selected ->
        val course = state.courses.firstOrNull { it.course.id == selected.courseId }?.course
        if (course != null) {
            ModalBottomSheet(
                onDismissRequest = { selectedDay = null },
                sheetState = sheetState,
            ) {
                CourseDaySheet(
                    date = selected.date,
                    courses = state.courses.map { it.course },
                    history = state.history,
                    today = state.today,
                    onToggle = { target, date, doseIndex, taken ->
                        if (taken) viewModel.unmarkDose(target, date, doseIndex)
                        else viewModel.markDose(target, date, doseIndex)
                    },
                )
            }
        }
    }

    fullGridCourse?.let { item ->
        FullCourseGridDialog(
            item = item,
            today = state.today,
            onDismiss = { fullGridCourse = null },
            onDayClick = { date ->
                fullGridCourse = null
                selectedDay = SelectedCourseDay(item.course.id, date)
            },
        )
    }

}

private data class SelectedCourseDay(val courseId: Long, val date: LocalDate)

@Composable
private fun EmptyCoursesCard() {
    SectionCard {
        Text(
            text = "Пока нет ни одного курса",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = "Добавь первый курс: название, даты и удобное расписание. Кнопка добавления — под календарём.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun CourseCard(
    item: CourseUi,
    today: LocalDate,
    expanded: Boolean,
    onToggle: () -> Unit,
    onEdit: () -> Unit,
    onDayClick: (LocalDate) -> Unit,
    onShowAllDays: () -> Unit,
    onDoseToggle: (Int, Boolean) -> Unit,
) {
    val color = item.course.color.color()
    val finished = item.course.isFinished(today)
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = appCardColor(),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggle)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Surface(modifier = Modifier.size(13.dp), shape = CircleShape, color = color) {}
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = item.course.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = when {
                            finished -> "Завершён"
                            item.course.indefinite -> "Бессрочный курс"
                            else -> "День ${item.course.dayNumber(today).coerceIn(1, item.course.durationDays)} из ${item.course.durationDays}"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (finished) Color(0xFF4F8B62) else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(onClick = onEdit) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = "Изменить курс",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(19.dp),
                    )
                }
                Icon(
                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = if (expanded) "Свернуть" else "Развернуть",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            if (expanded) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    CourseSummary(item = item)
                    if (item.todayScheduled && !finished) {
                        CourseHeroCard(item = item, onToggleDose = onDoseToggle)
                        if (item.course.dosesPerDay > 1) {
                            TodayDoses(item = item, onToggle = onDoseToggle)
                        }
                    }
                    CourseDayGrid(
                        item = item,
                        today = today,
                        onDayClick = onDayClick,
                        onShowAllDays = onShowAllDays,
                    )
                }
            }
        }
    }
}

@Composable
private fun CourseHeroCard(
    item: CourseUi,
    onToggleDose: (Int, Boolean) -> Unit,
) {
    val doses = item.todayDoses
    if (doses.isEmpty()) return
    val takenCount = doses.count { it.taken }
    val allTaken = takenCount == doses.size
    val nextDose = doses.firstOrNull { !it.taken }
    val progress = takenCount.toFloat() / doses.size.toFloat()
    val colors = MaterialTheme.colorScheme
    val brush = Brush.linearGradient(
        colors = listOf(
            colors.primaryContainer.copy(alpha = 0.88f),
            colors.surface.copy(alpha = 0.55f),
        ),
    )
    val title = when {
        allTaken -> "Готово на сегодня"
        takenCount > 0 -> "Продолжаем приём"
        else -> "Таблетка ждёт"
    }
    val body = when {
        allTaken -> "Все дозы на сегодня отмечены."
        nextDose != null && doses.size > 1 -> {
            "Следующая доза в ${nextDose.time.formatTime()} · ${item.course.doseLabel}"
        }
        nextDose != null -> "Напоминание в ${nextDose.time.formatTime()} · ${item.course.doseLabel}"
        else -> ""
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(brush),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            CourseRing(
                progress = progress,
                content = {
                    if (allTaken) {
                        Surface(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .size(34.dp),
                            shape = CircleShape,
                            color = colors.tertiary,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = "Все дозы приняты",
                                tint = colors.onTertiary,
                                modifier = Modifier.padding(7.dp),
                            )
                        }
                    }
                },
            )
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall.copy(fontFamily = Lora),
                color = colors.onPrimaryContainer,
                textAlign = TextAlign.Center,
            )
            if (body.isNotEmpty()) {
                Text(
                    text = body,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onPrimaryContainer.copy(alpha = 0.72f),
                    textAlign = TextAlign.Center,
                )
            }
            Spacer(Modifier.height(4.dp))
            if (!allTaken && nextDose != null) {
                PillButton(
                    text = if (doses.size == 1) {
                        "Я выпила таблетку"
                    } else {
                        "Отметить дозу ${nextDose.index + 1} · ${nextDose.time.formatTime()}"
                    },
                    onClick = { onToggleDose(nextDose.index, nextDose.taken) },
                )
            } else if (allTaken && doses.size == 1) {
                TextButton(onClick = { onToggleDose(0, true) }) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Undo,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.size(6.dp))
                    Text("Отменить отметку")
                }
            }
        }
    }
}

@Composable
private fun CourseSummary(item: CourseUi) {
    val stats = item.stats
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = if (stats.totalDays != null) {
                    "Выполнено ${stats.takenDays} из ${stats.totalDays}"
                } else {
                    "Выполнено ${stats.takenDays} в текущем блоке"
                },
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = when {
                    stats.partialDays > 0 -> "Частично: ${stats.partialDays} · пропуск: ${stats.missedDays}"
                    stats.missedDays > 0 -> "Пропуск: ${stats.missedDays}"
                    else -> "Пока без пропусков"
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Text(
            text = item.course.scheduleLabel(),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.End,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TodayDoses(item: CourseUi, onToggle: (Int, Boolean) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = "Сегодня",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item.todayDoses.forEach { dose ->
                val color = item.course.color.color()
                Surface(
                    shape = CircleShape,
                    color = if (dose.taken) color else Color.Transparent,
                    border = BorderStroke(1.dp, color.copy(alpha = 0.65f)),
                    modifier = Modifier.clickable { onToggle(dose.index, dose.taken) },
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        if (dose.taken) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                tint = item.course.color.contrastColor(),
                                modifier = Modifier.size(15.dp),
                            )
                        }
                        Text(
                            text = "${dose.time.formatTime()} · ${item.course.doseLabel}",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (dose.taken) item.course.color.contrastColor() else color,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CourseDayGrid(
    item: CourseUi,
    today: LocalDate,
    onDayClick: (LocalDate) -> Unit,
    onShowAllDays: () -> Unit,
) {
    val visible = if (item.hasMoreDays) 27 else 28
    val days = item.days.take(visible)
    val overflow = item.days.size - visible
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        days.chunked(7).forEach { week ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                week.forEach { day ->
                    CourseDayCell(
                        state = day,
                        color = item.course.color,
                        today = today,
                        modifier = Modifier.weight(1f),
                        onClick = { if (day.isScheduled) onDayClick(day.date) },
                    )
                }
                repeat(7 - week.size) { Spacer(Modifier.weight(1f)) }
            }
        }
        if (item.hasMoreDays && overflow > 0) {
            Row(modifier = Modifier.fillMaxWidth()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(onClick = onShowAllDays)
                        .background(item.course.color.color().copy(alpha = 0.12f))
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "Показать все ${item.days.size} дней",
                        style = MaterialTheme.typography.labelMedium,
                        color = item.course.color.color(),
                    )
                }
            }
        }
    }
}

@Composable
private fun CourseDayCell(
    state: CourseDayState,
    color: EventColor,
    today: LocalDate,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val eventColor = color.color()
    val (background, content, border) = when (state.status) {
        CourseDayStatus.TAKEN, CourseDayStatus.TODAY_TAKEN ->
            Triple(eventColor, color.contrastColor(), Color.Transparent)
        CourseDayStatus.PARTIAL, CourseDayStatus.TODAY_PARTIAL ->
            Triple(eventColor.copy(alpha = 0.38f), MaterialTheme.colorScheme.onSurface, eventColor)
        CourseDayStatus.MISSED ->
            Triple(Color.Transparent, eventColor, eventColor)
        CourseDayStatus.TODAY_PENDING ->
            Triple(eventColor.copy(alpha = 0.12f), eventColor, eventColor)
        CourseDayStatus.UPCOMING ->
            Triple(eventColor.copy(alpha = 0.07f), MaterialTheme.colorScheme.onSurfaceVariant, Color.Transparent)
        CourseDayStatus.REST ->
            Triple(Color.Transparent, MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.32f), Color.Transparent)
        CourseDayStatus.BEFORE_START ->
            Triple(Color.Transparent, MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.2f), Color.Transparent)
    }
    Box(
        modifier = modifier
            .aspectRatio(1f)
            .padding(2.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(background)
            .then(
                if (border != Color.Transparent) Modifier.border(1.5.dp, border, RoundedCornerShape(12.dp))
                else Modifier,
            )
            .clickable(enabled = state.isScheduled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = state.dayNumber.toString(),
                style = MaterialTheme.typography.labelMedium,
                color = content,
            )
            if (state.totalDoses > 1) {
                Text(
                    text = "${state.takenDoses}/${state.totalDoses}",
                    style = MaterialTheme.typography.labelSmall,
                    color = content.copy(alpha = 0.82f),
                )
            }
        }
    }
}

@Composable
private fun FullCourseGridDialog(
    item: CourseUi,
    today: LocalDate,
    onDismiss: () -> Unit,
    onDayClick: (LocalDate) -> Unit,
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            shape = RoundedCornerShape(26.dp),
            color = MaterialTheme.colorScheme.surface,
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = item.course.name,
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.titleLarge.copy(fontFamily = Lora),
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Закрыть")
                    }
                }
                item.days.chunked(7).forEach { week ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        week.forEach { day ->
                            CourseDayCell(
                                state = day,
                                color = item.course.color,
                                today = today,
                                modifier = Modifier.weight(1f),
                                onClick = { if (day.isScheduled) onDayClick(day.date) },
                            )
                        }
                        repeat(7 - week.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CourseDaySheet(
    date: LocalDate,
    courses: List<Course>,
    history: CourseHistory,
    today: LocalDate,
    onToggle: (Course, LocalDate, Int, Boolean) -> Unit,
) {
    val relevant = courses.filter { it.isScheduled(date) }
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
        if (relevant.isEmpty()) {
            Text(
                text = "На этот день приёмов нет.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        relevant.forEach { course ->
            val state = CourseDayCalculator.dayState(course, date, today, history)
            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Surface(modifier = Modifier.size(10.dp), shape = CircleShape, color = course.color.color()) {}
                    Text(course.name, style = MaterialTheme.typography.titleSmall)
                    Text(
                        text = if (date == today) "сегодня" else if (date < today) "прошлый день" else "впереди",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                course.normalizedDoseTimes().forEachIndexed { index, time ->
                    val taken = state.doseStates.getOrElse(index) { false }
                    val enabled = date <= today
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable(enabled = enabled) {
                                onToggle(course, date, index, taken)
                            }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Surface(
                            modifier = Modifier.size(26.dp),
                            shape = CircleShape,
                            color = if (taken) course.color.color() else Color.Transparent,
                            border = BorderStroke(1.3.dp, course.color.color()),
                        ) {
                            if (taken) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = course.color.contrastColor(),
                                    modifier = Modifier.padding(5.dp),
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Доза ${index + 1} · ${time.formatTime()}",
                                style = MaterialTheme.typography.bodyMedium,
                            )
                            Text(
                                text = if (taken) "Принято" else "Не отмечено",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun CourseMonthCard(
    month: YearMonth,
    courses: List<Course>,
    history: CourseHistory,
    onMonthChange: (YearMonth) -> Unit,
) {
    val scope = rememberCoroutineScope()
    val pagerState = rememberPagerState(initialPage = pageForMonth(month)) {
        PAGER_MONTH_COUNT
    }
    LaunchedEffect(month) {
        val target = pageForMonth(month)
        if (pagerState.currentPage != target) {
            pagerState.animateScrollToPage(target)
        }
    }
    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.settledPage }.collectLatest { page ->
            onMonthChange(monthForPage(page))
        }
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = appCardColor(),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(
                    onClick = {
                        scope.launch {
                            pagerState.animateScrollToPage(
                                (pagerState.currentPage - 1).coerceAtLeast(0),
                            )
                        }
                    },
                    modifier = Modifier.size(32.dp),
                ) {
                    Icon(Icons.Rounded.ChevronLeft, contentDescription = "Предыдущий месяц")
                }
                Text(
                    text = month.formatMonthYear(),
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = Lora),
                )
                IconButton(
                    onClick = {
                        scope.launch {
                            pagerState.animateScrollToPage(
                                (pagerState.currentPage + 1).coerceAtMost(PAGER_MONTH_COUNT - 1),
                            )
                        }
                    },
                    modifier = Modifier.size(32.dp),
                ) {
                    Icon(Icons.Rounded.ChevronRight, contentDescription = "Следующий месяц")
                }
            }
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val cellHeight = (maxWidth - 12.dp) / 7
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(cellHeight * 6 + 10.dp),
                    beyondViewportPageCount = 1,
                ) { page ->
                    CourseMonthGrid(
                        month = monthForPage(page),
                        courses = courses,
                        history = history,
                    )
                }
            }
        }
    }
}

@Composable
private fun CourseMonthGrid(
    month: YearMonth,
    courses: List<Course>,
    history: CourseHistory,
) {
    val first = month.atDay(1)
    val leading = first.dayOfWeek.value - DayOfWeek.MONDAY.value
    val days = month.lengthOfMonth()
    val cellCount = ((leading + days + 6) / 7) * 7
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(modifier = Modifier.fillMaxWidth()) {
            listOf("Пн", "Вт", "Ср", "Чт", "Пт", "Сб", "Вс").forEach { label ->
                Text(
                    text = label,
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                )
            }
        }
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
                        val markers = markersFor(date, courses, history)
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(1f)
                                .padding(1.dp)
                                .clip(RoundedCornerShape(10.dp)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = day.toString(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (date == LocalDate.now()) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                if (markers.isNotEmpty()) {
                                    MarkerDots(markers = markers)
                                }
                            }
                        }
                    } else {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

private data class CourseMarker(val color: EventColor, val status: CourseDayStatus)

private fun markersFor(date: LocalDate, courses: List<Course>, history: CourseHistory): List<CourseMarker> =
    courses.filter { it.isScheduled(date) }.map { course ->
        CourseMarker(
            color = course.color,
            status = CourseDayCalculator.dayState(course, date, LocalDate.now(), history).status,
        )
    }

@Composable
private fun MarkerDots(markers: List<CourseMarker>) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        markers.take(3).forEach { marker ->
            val color = marker.color.color()
            val filled = marker.status != CourseDayStatus.MISSED &&
                marker.status != CourseDayStatus.REST &&
                marker.status != CourseDayStatus.BEFORE_START
            Surface(
                modifier = Modifier.size(5.dp),
                shape = CircleShape,
                color = if (filled) color else Color.Transparent,
                border = if (!filled) BorderStroke(1.dp, color) else null,
            ) {}
        }
        if (markers.size > 3) {
            Text(
                text = "+${markers.size - 3}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}


private fun Course.scheduleLabel(): String = when (scheduleType) {
    CourseScheduleType.DAILY -> "каждый день"
    CourseScheduleType.WEEKDAYS -> weekdays.sortedBy { it.value }.joinToString(", ") {
        it.name.take(2).lowercase().replaceFirstChar(Char::uppercase)
    }
    CourseScheduleType.EVERY_N_DAYS -> "каждые $intervalDays дн."
    CourseScheduleType.CYCLE -> "$intervalDays дн. / $restDays дн. отдыха"
}

private const val PAGER_MONTH_COUNT = 1200
private val PAGER_START_MONTH = YearMonth.of(2000, 1)

private fun pageForMonth(month: YearMonth): Int =
    java.time.temporal.ChronoUnit.MONTHS.between(PAGER_START_MONTH, month)
        .toInt()
        .coerceIn(0, PAGER_MONTH_COUNT - 1)

private fun monthForPage(page: Int): YearMonth =
    PAGER_START_MONTH.plusMonths(page.toLong())
