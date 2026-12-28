package ru.piluli.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ru.piluli.app.domain.CalendarDayMarks
import ru.piluli.app.domain.DoseMark
import ru.piluli.app.domain.EventColor
import ru.piluli.app.ui.theme.color

private const val MAX_SLOTS = 8
private const val COLLAPSED_SLOTS = 7

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CalendarDayMarksRow(
    marks: CalendarDayMarks,
    modifier: Modifier = Modifier,
) {
    val slots = buildList<Any> {
        addAll(marks.doses)
        addAll(marks.taskColors)
    }
    if (slots.isEmpty()) return
    val visible = if (slots.size > MAX_SLOTS) slots.take(COLLAPSED_SLOTS) else slots
    val overflow = slots.size - visible.size

    FlowRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(1.5.dp),
        verticalArrangement = Arrangement.spacedBy(1.5.dp),
        maxItemsInEachRow = 4,
    ) {
        visible.forEach { slot ->
            when (slot) {
                is DoseMark -> DoseDot(color = slot.color, taken = slot.taken)
                is EventColor -> TaskMark(color = slot)
            }
        }
        if (overflow > 0) {
            Text(
                text = "+$overflow",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 9.sp,
                    lineHeight = 9.sp,
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                softWrap = false,
            )
        }
    }
}

@Composable
private fun DoseDot(
    color: EventColor,
    taken: Boolean,
) {
    val base = color.color()
    if (taken) {
        Surface(
            modifier = Modifier.size(5.dp),
            shape = CircleShape,
            color = base,
        ) {}
    } else {
        Surface(
            modifier = Modifier.size(5.dp),
            shape = CircleShape,
            color = Color.Transparent,
            border = BorderStroke(1.dp, base),
        ) {}
    }
}

@Composable
private fun TaskMark(color: EventColor) {
    Box(
        modifier = Modifier.size(5.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            modifier = Modifier.size(4.dp),
            shape = RoundedCornerShape(1.dp),
            color = color.color(),
        ) {}
    }
}
