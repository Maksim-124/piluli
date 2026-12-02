package ru.piluli.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import ru.piluli.app.R
import ru.piluli.app.domain.DayStatus
import ru.piluli.app.ui.model.PackDayUi

@Composable
fun PackGrid(
    days: List<PackDayUi>,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        days.chunked(7).forEach { week ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(7.dp),
            ) {
                week.forEach { day ->
                    PackCell(
                        day = day,
                        modifier = Modifier
                            .weight(1f)
                            .aspectRatio(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun PackCell(
    day: PackDayUi,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(12.dp)

    val background = when (day.status) {
        DayStatus.TAKEN, DayStatus.TODAY_TAKEN -> colors.primary
        DayStatus.MISSED -> colors.tertiaryContainer
        DayStatus.TODAY_PENDING -> colors.surface
        DayStatus.UPCOMING, DayStatus.BEFORE_START -> colors.surfaceVariant
    }
    val content = when (day.status) {
        DayStatus.TAKEN, DayStatus.TODAY_TAKEN -> colors.onPrimary
        DayStatus.MISSED -> colors.onTertiaryContainer
        DayStatus.TODAY_PENDING -> colors.primary
        DayStatus.UPCOMING -> colors.onSurfaceVariant.copy(alpha = 0.65f)
        DayStatus.BEFORE_START -> colors.onSurfaceVariant.copy(alpha = 0.35f)
    }
    val borderColor = when (day.status) {
        DayStatus.TODAY_PENDING -> colors.primary
        DayStatus.MISSED -> colors.tertiary
        DayStatus.TODAY_TAKEN -> colors.tertiary
        else -> Color.Transparent
    }
    val borderWidth = when (day.status) {
        DayStatus.TODAY_PENDING -> 2.dp
        DayStatus.MISSED -> 1.dp
        DayStatus.TODAY_TAKEN -> 2.dp
        else -> 0.dp
    }

    val description = when (day.status) {
        DayStatus.TAKEN, DayStatus.TODAY_TAKEN ->
            stringResource(R.string.cd_day_taken, day.day)
        DayStatus.MISSED -> stringResource(R.string.cd_day_missed, day.day)
        DayStatus.TODAY_PENDING -> stringResource(R.string.cd_day_today, day.day)
        DayStatus.UPCOMING -> stringResource(R.string.cd_day_upcoming, day.day)
        DayStatus.BEFORE_START -> stringResource(R.string.cd_day_before, day.day)
    }

    Box(
        modifier = modifier
            .semantics { contentDescription = description }
            .clip(shape)
            .background(background)
            .then(
                if (borderWidth > 0.dp) Modifier.border(borderWidth, borderColor, shape)
                else Modifier,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = day.day.toString(),
                style = MaterialTheme.typography.labelMedium,
                color = content,
                textAlign = TextAlign.Center,
            )
            if (day.status == DayStatus.MISSED) {
                Box(
                    modifier = Modifier
                        .padding(top = 2.dp)
                        .background(colors.tertiary, RoundedCornerShape(2.dp))
                        .padding(horizontal = 4.dp, vertical = 1.dp),
                )
            }
        }
    }
}

@Composable
fun CalendarDayCell(
    day: ru.piluli.app.ui.model.CalendarDayUi,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(14.dp)
    val date = day.date

    if (date == null) {
        Box(modifier = modifier.aspectRatio(1f))
        return
    }

    val background = when (day.status) {
        DayStatus.TAKEN, DayStatus.TODAY_TAKEN -> colors.primary
        DayStatus.MISSED -> colors.tertiaryContainer.copy(alpha = 0.55f)
        DayStatus.TODAY_PENDING -> colors.surface
        DayStatus.UPCOMING -> Color.Transparent
        DayStatus.BEFORE_START -> Color.Transparent
    }
    val contentColor = when (day.status) {
        DayStatus.TAKEN, DayStatus.TODAY_TAKEN -> colors.onPrimary
        DayStatus.MISSED -> colors.onTertiaryContainer
        DayStatus.TODAY_PENDING -> colors.primary
        DayStatus.UPCOMING -> colors.onSurfaceVariant
        DayStatus.BEFORE_START -> colors.onSurfaceVariant.copy(alpha = 0.32f)
    }
    val borderColor = when {
        day.isToday && day.status != DayStatus.TODAY_PENDING -> colors.tertiary
        day.status == DayStatus.TODAY_PENDING -> colors.primary
        day.status == DayStatus.MISSED -> colors.tertiary
        else -> Color.Transparent
    }
    val borderWidth = when {
        day.isToday -> 2.dp
        day.status == DayStatus.TODAY_PENDING -> 1.5.dp
        day.status == DayStatus.MISSED -> 1.dp
        else -> 0.dp
    }
    val description = when (day.status) {
        DayStatus.TAKEN, DayStatus.TODAY_TAKEN ->
            stringResource(R.string.cd_day_taken, date.dayOfMonth)
        DayStatus.MISSED -> stringResource(R.string.cd_day_missed, date.dayOfMonth)
        DayStatus.TODAY_PENDING -> stringResource(R.string.cd_day_today, date.dayOfMonth)
        DayStatus.UPCOMING -> stringResource(R.string.cd_day_upcoming, date.dayOfMonth)
        DayStatus.BEFORE_START -> stringResource(R.string.cd_day_before, date.dayOfMonth)
    }

    Box(
        modifier = modifier
            .aspectRatio(1f)
            .padding(2.dp),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(shape)
                .background(background)
                .then(
                    if (borderWidth > 0.dp) Modifier.border(borderWidth, borderColor, shape)
                    else Modifier,
                )
                .then(
                    if (day.isSelected) Modifier.border(2.dp, colors.tertiary, shape)
                    else Modifier,
                )
                .clip(shape)
                .clickable(onClick = onClick)
                .semantics { contentDescription = description },
            contentAlignment = Alignment.Center,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = date.dayOfMonth.toString(),
                    style = MaterialTheme.typography.bodyMedium,
                    color = contentColor,
                )
                if (day.status == DayStatus.MISSED) {
                    Box(
                        modifier = Modifier
                            .padding(top = 1.dp)
                            .background(colors.tertiary)
                            .padding(horizontal = 2.dp, vertical = 1.dp),
                    )
                }
            }
        }
    }
}
