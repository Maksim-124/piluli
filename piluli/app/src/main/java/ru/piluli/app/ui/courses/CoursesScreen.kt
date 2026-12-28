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
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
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
import ru.piluli.app.R
import ru.piluli.app.domain.CalendarMarks
import ru.piluli.app.domain.Course
import ru.piluli.app.domain.CourseDayCalculator
import ru.piluli.app.domain.CourseDayState
import ru.piluli.app.domain.CourseDayStatus
import ru.piluli.app.domain.CourseHistory
import ru.piluli.app.domain.CourseScheduleType
import ru.piluli.app.domain.EventColor
import ru.piluli.app.domain.IntakeIcon
import ru.piluli.app.ui.AppViewModelProvider
import ru.piluli.app.ui.components.BotanicalBackground
import ru.piluli.app.ui.components.CalendarDayMarksRow
import ru.piluli.app.ui.components.IntakeIconPickerDialog
import ru.piluli.app.ui.components.MultiCourseRing
import ru.piluli.app.ui.components.RingSegment
import ru.piluli.app.ui.components.OutlinedPillButton
import ru.piluli.app.ui.components.PillButton
import ru.piluli.app.ui.components.SectionCard
import ru.piluli.app.ui.components.Wordmark
import ru.piluli.app.ui.theme.LocalCardAlpha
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
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val iconImporting by viewModel.iconImporting.collectAsStateWithLifecycle()
    val iconError by viewModel.iconError.collectAsStateWithLifecycle()
    val context = androidx.compose.ui.platform.LocalContext.current
    val notifications = (context.applicationContext as ru.piluli.app.PiluliApplication).container.notificationHelper
    var accessCheck by remember { mutableStateOf(0) }
    val warning = remember(accessCheck, state.courses) {
        val active = state.courses.filter { it.course.shouldScheduleReminders }
        when {
            active.isEmpty() -> null
            !notifications.canPostNotifications() -> R.string.warning_notifications
            active.any { notifications.blocked(notifications.courseChannelId(it.course.id)) } ->
                R.string.channel_disabled
            android.os.Build.VERSION.SDK_INT >= 31 &&
                !context.getSystemService(android.app.AlarmManager::class.java).canScheduleExactAlarms() ->
                R.string.edit_exact_hint
            notifications.backgroundRestricted() -> R.string.background_limited
            else -> null
        }
    }
    val expandedIds = remember { mutableStateListOf<Long>() }
    var defaultsApplied by remember { mutableStateOf(false) }
    var selectedDay by remember { mutableStateOf<SelectedCourseDay?>(null) }
    var fullGridCourse by remember { mutableStateOf<CourseUi?>(null) }
    var compactMonth by remember { mutableStateOf(YearMonth.now()) }
    var showDosePicker by remember { mutableStateOf(false) }
    var showIconPicker by remember { mutableStateOf(false) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val doseSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val pendingDoses = state.courses.flatMap { course ->
        if (course.todayScheduled) {
            course.todayDoses.filter { !it.taken }.map { PendingDose(course, it) }
        } else {
            emptyList()
        }
    }
    fun markPending(pending: PendingDose) {
        viewModel.markDose(pending.course.course, state.today, pending.dose.index)
    }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        accessCheck++
        viewModel.refresh()
        viewModel.archiveFinishedCourses()
    }

    LaunchedEffect(Unit) {
        viewModel.iconImported.collect { showIconPicker = false }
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
                            text = stringResource(R.string.nav2_courses),
                            style = MaterialTheme.typography.headlineLarge.copy(fontFamily = Lora),
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                    }
                    IconButton(onClick = onOpenSettings) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = stringResource(R.string.settings_title),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            if (warning != null) {
                item {
                    SectionCard {
                        Text(stringResource(warning), style = MaterialTheme.typography.bodyMedium)
                        androidx.compose.material3.TextButton(onClick = onOpenSettings) {
                            Text(stringResource(R.string.settings_reliability))
                        }
                    }
                }
            }

            if (!state.isLoading && state.courses.isNotEmpty()) {
                item {
                    MainDoseCard(
                        courses = state.courses,
                        pendingDoses = pendingDoses,
                        allDone = pendingDoses.isEmpty() &&
                            state.courses.any { it.todayScheduled },
                        hasScheduledToday = state.courses.any { it.todayScheduled },
                        onMark = {
                            if (pendingDoses.size == 1) markPending(pendingDoses.first())
                            else showDosePicker = true
                        },
                        onChoose = { showDosePicker = true },
                        intakeIcon = settings.intakeIcon,
                        customIconName = settings.intakeIconImage,
                        onIconLongPress = {
                            viewModel.clearIconError()
                            showIconPicker = true
                        },
                    )
                }
            }

            if (state.isLoading) {
                item { Text(stringResource(R.string.courses2_loading), color = MaterialTheme.colorScheme.onSurfaceVariant) }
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
                PillButton(
                    text = stringResource(R.string.courses2_add),
                    onClick = onAddCourse,
                    icon = Icons.Rounded.Add,
                )
            }

            item {
                CourseMonthCard(
                    month = compactMonth,
                    courses = state.courses.map { it.course }
                        .filter { it.isShownInMiniCalendar(state.today) },
                    history = state.history,
                    today = state.today,
                    onMonthChange = { compactMonth = it },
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

    if (showIconPicker) {
        IntakeIconPickerDialog(
            current = settings.intakeIcon,
            customImage = settings.intakeIconImage,
            importing = iconImporting,
            hasError = iconError,
            onDismiss = {
                viewModel.clearIconError()
                showIconPicker = false
            },
            onSelect = { icon ->
                viewModel.clearIconError()
                viewModel.setIntakeIcon(icon)
                showIconPicker = false
            },
            onPickImage = viewModel::importIntakeIcon,
        )
    }

    if (showDosePicker) {
        ModalBottomSheet(
            onDismissRequest = { showDosePicker = false },
            sheetState = doseSheetState,
        ) {
            DosePickerSheet(
                pendingDoses = pendingDoses,
                onPick = { pending ->
                    markPending(pending)
                    showDosePicker = false
                },
            )
        }
    }
}

private data class SelectedCourseDay(val courseId: Long, val date: LocalDate)

@Composable
private fun EmptyCoursesCard() {
    SectionCard {
        Text(
            text = stringResource(R.string.courses2_empty_title),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = stringResource(R.string.courses2_empty_body),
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
                            finished -> stringResource(R.string.courses2_finished)
                            item.course.indefinite -> stringResource(R.string.courses2_indefinite)
                            else -> stringResource(
                                R.string.courses2_day_of,
                                item.course.dayNumber(today)
                                    .coerceIn(1, item.course.durationDays),
                                item.course.durationDays,
                            )
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (finished) Color(0xFF4F8B62) else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(onClick = onEdit) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = stringResource(R.string.courses2_cd_edit),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(19.dp),
                    )
                }
                Icon(
                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = if (expanded) {
                        stringResource(R.string.courses2_cd_collapse)
                    } else {
                        stringResource(R.string.courses2_cd_expand)
                    },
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
                    if (item.todayScheduled && !finished && item.todayDoses.size > 1) {
                        TodayDoses(item = item, onToggle = onDoseToggle)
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


private data class PendingDose(
    val course: CourseUi,
    val dose: DoseUi,
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MainDoseCard(
    courses: List<CourseUi>,
    pendingDoses: List<PendingDose>,
    allDone: Boolean,
    hasScheduledToday: Boolean,
    onMark: (PendingDose) -> Unit,
    onChoose: () -> Unit,
    intakeIcon: IntakeIcon,
    customIconName: String?,
    onIconLongPress: () -> Unit,
) {
    val scheduled = courses.filter { it.todayScheduled }
    val title = when {
        pendingDoses.isNotEmpty() -> stringResource(R.string.courses2_waiting_title)
        allDone -> stringResource(R.string.courses2_done_today_title)
        !hasScheduledToday -> stringResource(R.string.courses2_no_intake_today)
        else -> stringResource(R.string.courses2_waiting_title)
    }
    val body = when {
        pendingDoses.size == 1 -> {
            val pending = pendingDoses.first()
            stringResource(
                R.string.courses2_main_body_one,
                pending.course.course.name,
                pending.dose.index + 1,
                pending.dose.time.formatTime(),
            )
        }
        pendingDoses.size > 1 -> stringResource(
            R.string.courses2_main_body_many,
            pendingDoses.size,
            scheduled.count { it.todayDoses.any { dose -> !dose.taken } },
        )
        allDone -> stringResource(R.string.courses2_all_doses_done)
        else -> stringResource(R.string.courses2_nothing_today)
    }
    val rings = courses.map { item ->
        RingSegment(
            color = item.course.color.color(),
            progress = item.ringProgress(),
        )
    }
    val cardAlpha = LocalCardAlpha.current.coerceIn(0.4f, 1f)
    val brush = Brush.linearGradient(
        listOf(
            MaterialTheme.colorScheme.primaryContainer.copy(
                alpha = (cardAlpha * 1.05f).coerceAtMost(1f),
            ),
            MaterialTheme.colorScheme.surface.copy(alpha = cardAlpha * 0.65f),
        ),
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(26.dp))
            .background(brush)
            .border(
                1.dp,
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
                RoundedCornerShape(26.dp),
            )
            .padding(horizontal = 16.dp, vertical = 14.dp),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            MultiCourseRing(
                rings = rings,
                diameter = 190.dp,
                intakeIcon = intakeIcon,
                customIconName = customIconName,
                onIconLongPress = onIconLongPress,
                content = {
                    if (allDone) {
                        Surface(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .size(34.dp),
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.tertiary,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = stringResource(R.string.courses2_cd_all_taken),
                                tint = MaterialTheme.colorScheme.onTertiary,
                                modifier = Modifier.padding(7.dp),
                            )
                        }
                    }
                },
            )
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall.copy(fontFamily = Lora),
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                textAlign = TextAlign.Center,
            )
            Text(
                text = body,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.72f),
                textAlign = TextAlign.Center,
            )
            if (pendingDoses.isNotEmpty()) {
                Spacer(Modifier.height(3.dp))
                PillButton(
                    text = stringResource(R.string.courses2_mark_taken),
                    onClick = {
                        if (pendingDoses.size == 1) onMark(pendingDoses.first())
                        else onChoose()
                    },
                )
            }
            if (courses.isNotEmpty()) {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    courses.forEach { item ->
                        CourseRingLegend(item)
                    }
                }
            }
        }
    }
}

@Composable
private fun CourseRingLegend(item: CourseUi) {
    Row(
        modifier = Modifier
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.55f))
            .padding(horizontal = 8.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Surface(
            modifier = Modifier.size(8.dp),
            shape = CircleShape,
            color = item.course.color.color(),
        ) {}
        Text(
            text = item.course.name,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = "${item.stats.takenDays}/${item.stats.totalDays ?: 28}",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
        )
    }
}

private fun CourseUi.ringProgress(): Float {
    val total = stats.totalDays?.toFloat() ?: 28f
    return (stats.takenDays / total.coerceAtLeast(1f)).coerceIn(0f, 1f)
}

@Composable
private fun DosePickerSheet(
    pendingDoses: List<PendingDose>,
    onPick: (PendingDose) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            text = stringResource(R.string.courses2_dose_picker_title),
            style = MaterialTheme.typography.titleLarge.copy(fontFamily = Lora),
        )
        pendingDoses.forEach { pending ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.7f))
                    .clickable { onPick(pending) }
                    .padding(horizontal = 12.dp, vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Surface(
                    modifier = Modifier.size(11.dp),
                    shape = CircleShape,
                    color = pending.course.course.color.color(),
                ) {}
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = pending.course.course.name,
                        style = MaterialTheme.typography.titleSmall,
                    )
                    Text(
                        text = stringResource(
                            R.string.courses2_dose_short,
                            pending.dose.index + 1,
                            pending.dose.time.formatTime(),
                            pending.course.course.forDate(LocalDate.now()).doseLabelSuffix,
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Text(
                    text = stringResource(R.string.calendar_mark),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
        Spacer(Modifier.height(8.dp))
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
                    stringResource(R.string.courses2_summary_done_of, stats.takenDays, stats.totalDays)
                } else {
                    stringResource(R.string.courses2_summary_done_block, stats.takenDays)
                },
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = when {
                    stats.partialDays > 0 -> stringResource(
                        R.string.courses2_summary_partial,
                        stats.partialDays,
                        stats.missedDays,
                    )
                    stats.missedDays > 0 -> stringResource(
                        R.string.courses2_summary_missed,
                        stats.missedDays,
                    )
                    else -> stringResource(R.string.courses2_summary_no_missed)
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
            text = stringResource(R.string.common_today),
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
                            text = "${dose.time.formatTime()}${item.course.forDate(LocalDate.now()).doseLabelSuffix}",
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
                        text = pluralStringResource(
                            R.plurals.courses2_show_all_days,
                            item.days.size,
                            item.days.size,
                        ),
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
        CourseDayStatus.UNKNOWN, CourseDayStatus.UPCOMING ->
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
                        Icon(
                            Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.courses2_cd_close),
                        )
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
                text = stringResource(R.string.courses2_day_empty),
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
                        text = when {
                            state.status == CourseDayStatus.UNKNOWN -> stringResource(R.string.course_unknown)
                            date == today -> stringResource(R.string.calendar2_ui_status_today)
                            date < today -> stringResource(R.string.courses2_when_past)
                            else -> stringResource(R.string.calendar2_ui_status_upcoming)
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                course.forDate(date).normalizedDoseTimes().forEachIndexed { index, time ->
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
                                text = stringResource(
                                    R.string.courses2_dose_line,
                                    index + 1,
                                    time.formatTime(),
                                ),
                                style = MaterialTheme.typography.bodyMedium,
                            )
                            Text(
                                text = if (taken) {
                                    stringResource(R.string.courses2_dose_taken)
                                } else {
                                    stringResource(R.string.courses2_dose_not_taken)
                                },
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
    today: LocalDate,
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
                    Icon(Icons.Rounded.ChevronLeft, contentDescription = stringResource(R.string.calendar_prev_month))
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
                    Icon(Icons.Rounded.ChevronRight, contentDescription = stringResource(R.string.calendar_next_month))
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
                        today = today,
                    )
                }
            }
            Text(
                text = stringResource(R.string.calendar2_ui_legend_doses),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
            )
        }
    }
}

@Composable
private fun CourseMonthGrid(
    month: YearMonth,
    courses: List<Course>,
    history: CourseHistory,
    today: LocalDate,
) {
    val first = month.atDay(1)
    val leading = first.dayOfWeek.value - DayOfWeek.MONDAY.value
    val days = month.lengthOfMonth()
    val cellCount = ((leading + days + 6) / 7) * 7
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(modifier = Modifier.fillMaxWidth()) {
            weekdayShortResIds.forEach { labelRes ->
                Text(
                    text = stringResource(labelRes),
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
                        val marks = CalendarMarks.forDay(
                            date = date,
                            courses = courses,
                            today = today,
                            history = history,
                        )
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
                                    color = if (date == today) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                if (!marks.isEmpty) {
                                    CalendarDayMarksRow(marks = marks)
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

@Composable
private fun Course.scheduleLabel(): String = when (scheduleType) {
    CourseScheduleType.DAILY -> stringResource(R.string.courses2_schedule_daily)
    CourseScheduleType.WEEKDAYS -> weekdays.sortedBy { it.value }
        .map { stringResource(it.shortLabelRes()) }
        .joinToString(", ")
    CourseScheduleType.EVERY_N_DAYS ->
        stringResource(R.string.courses2_schedule_every_n, intervalDays)
    CourseScheduleType.CYCLE ->
        stringResource(R.string.courses2_schedule_cycle, intervalDays, restDays)
}

internal val weekdayShortResIds: List<Int> = listOf(
    R.string.calendar2_ui_weekday_mon,
    R.string.calendar2_ui_weekday_tue,
    R.string.calendar2_ui_weekday_wed,
    R.string.calendar2_ui_weekday_thu,
    R.string.calendar2_ui_weekday_fri,
    R.string.calendar2_ui_weekday_sat,
    R.string.calendar2_ui_weekday_sun,
)

internal fun DayOfWeek.shortLabelRes(): Int = when (this) {
    DayOfWeek.MONDAY -> R.string.calendar2_ui_weekday_mon
    DayOfWeek.TUESDAY -> R.string.calendar2_ui_weekday_tue
    DayOfWeek.WEDNESDAY -> R.string.calendar2_ui_weekday_wed
    DayOfWeek.THURSDAY -> R.string.calendar2_ui_weekday_thu
    DayOfWeek.FRIDAY -> R.string.calendar2_ui_weekday_fri
    DayOfWeek.SATURDAY -> R.string.calendar2_ui_weekday_sat
    DayOfWeek.SUNDAY -> R.string.calendar2_ui_weekday_sun
}

private const val PAGER_MONTH_COUNT = 1200
private val PAGER_START_MONTH = YearMonth.of(2000, 1)

private fun pageForMonth(month: YearMonth): Int =
    java.time.temporal.ChronoUnit.MONTHS.between(PAGER_START_MONTH, month)
        .toInt()
        .coerceIn(0, PAGER_MONTH_COUNT - 1)

private fun monthForPage(page: Int): YearMonth =
    PAGER_START_MONTH.plusMonths(page.toLong())
