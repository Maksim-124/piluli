package ru.piluli.app.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.onLongClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import ru.piluli.app.R
import ru.piluli.app.domain.IntakeIcon

@Composable
fun CourseRing(
    progress: Float,
    modifier: Modifier = Modifier,
    intakeIcon: IntakeIcon = IntakeIcon.PILL,
    customIconName: String? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    val animatedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 700),
        label = "course-progress",
    )
    val trackColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
    val progressColor = MaterialTheme.colorScheme.primary
    val strokeWidth = 9.dp

    Box(
        modifier = modifier.size(164.dp),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.size(164.dp)) {
            val stroke = strokeWidth.toPx()
            val inset = stroke / 2f
            val arcSize = Size(size.width - stroke, size.height - stroke)
            val topLeft = Offset(inset, inset)

            drawArc(
                color = trackColor,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Round),
            )
            drawArc(
                color = progressColor,
                startAngle = -90f,
                sweepAngle = 360f * animatedProgress,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Round),
            )
        }
        Surface(
            modifier = Modifier.size(112.dp),
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
        ) {
            Box(contentAlignment = Alignment.Center) {
                IntakeIconMark(
                    icon = intakeIcon,
                    customImage = customIconName,
                    modifier = Modifier.size(74.dp),
                )
            }
        }
        content()
    }
}

@Composable
fun CourseProgressBar(
    progress: Float,
    modifier: Modifier = Modifier,
) {
    LinearProgressIndicator(
        progress = { progress.coerceIn(0f, 1f) },
        modifier = modifier,
        color = MaterialTheme.colorScheme.primary,
        trackColor = MaterialTheme.colorScheme.surfaceVariant,
        strokeCap = StrokeCap.Round,
    )
}


data class RingSegment(
    val color: androidx.compose.ui.graphics.Color,
    val progress: Float,
)

/**
 * Несколько концентрических прогресс-колец: по одному на курс.
 * Цвет и заполнение каждого кольца берутся из курса.
 */
@Composable
fun MultiCourseRing(
    rings: List<RingSegment>,
    modifier: Modifier = Modifier,
    diameter: Dp = 190.dp,
    intakeIcon: IntakeIcon = IntakeIcon.PILL,
    customIconName: String? = null,
    onIconLongPress: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit = {},
) {
    val iconHint = stringResource(R.string.courses2_cd_intake_icon)
    val longPressModifier = if (onIconLongPress != null) {
        Modifier
            .pointerInput(onIconLongPress) {
                detectTapGestures(onLongPress = { onIconLongPress() })
            }
            .semantics {
                onLongClick(label = iconHint) {
                    onIconLongPress()
                    true
                }
            }
    } else {
        Modifier
    }
    Box(
        modifier = modifier.size(diameter),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.size(diameter)) {
            if (rings.isEmpty()) return@Canvas
            val center = Offset(size.width / 2f, size.height / 2f)
            val maxRadius = size.minDimension / 2f - 8.dp.toPx()
            val minRadius = 62.dp.toPx()
            val count = rings.size
            val spacing = if (count > 1) (maxRadius - minRadius) / (count - 1) else 0f
            val strokeWidth = when {
                count > 8 -> 2.dp.toPx()
                count > 4 -> 3.dp.toPx()
                else -> 5.dp.toPx()
            }
            rings.forEachIndexed { index, ring ->
                val radius = maxRadius - index * spacing
                val topLeft = Offset(center.x - radius, center.y - radius)
                val arcSize = Size(radius * 2f, radius * 2f)
                drawArc(
                    color = ring.color.copy(alpha = 0.16f),
                    startAngle = -90f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                )
                drawArc(
                    color = ring.color,
                    startAngle = -90f,
                    sweepAngle = 360f * ring.progress.coerceIn(0f, 1f),
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                )
            }
        }
        Surface(
            modifier = Modifier
                .size(112.dp)
                .then(longPressModifier),
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.82f),
        ) {
            Box(contentAlignment = Alignment.Center) {
                IntakeIconMark(
                    icon = intakeIcon,
                    customImage = customIconName,
                    modifier = Modifier.size(74.dp),
                    contentDescription = if (onIconLongPress != null) iconHint else null,
                )
            }
        }
        content()
    }
}
