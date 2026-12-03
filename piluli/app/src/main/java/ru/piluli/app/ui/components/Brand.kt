package ru.piluli.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import ru.piluli.app.R

@Composable
fun PillMark(
    modifier: Modifier = Modifier,
    contentDescription: String? = null,
) {
    val colors = MaterialTheme.colorScheme
    val semanticsModifier = if (contentDescription != null) {
        Modifier.semantics { this.contentDescription = contentDescription }
    } else {
        Modifier
    }

    Canvas(modifier = modifier.then(semanticsModifier)) {
        val minSize = size.minDimension
        val center = Offset(size.width / 2f, size.height / 2f)
        val capsuleWidth = minSize * 0.56f
        val capsuleHeight = minSize * 0.30f
        val left = center.x - capsuleWidth / 2f
        val top = center.y - capsuleHeight / 2f
        val radius = capsuleHeight / 2f

        val capsule = Path().apply {
            addRoundRect(
                RoundRect(
                    left = left,
                    top = top,
                    right = left + capsuleWidth,
                    bottom = top + capsuleHeight,
                    cornerRadius = CornerRadius(radius),
                ),
            )
        }

        rotate(degrees = -35f, pivot = center) {
            clipPath(capsule) {
                drawRect(
                    color = colors.primary,
                    topLeft = Offset(left, top),
                    size = Size(capsuleWidth / 2f, capsuleHeight),
                )
                drawRect(
                    color = colors.surface,
                    topLeft = Offset(left + capsuleWidth / 2f, top),
                    size = Size(capsuleWidth / 2f, capsuleHeight),
                )
            }
            drawPath(
                path = capsule,
                color = colors.onPrimaryContainer.copy(alpha = 0.82f),
                style = Stroke(width = minSize * 0.022f),
            )
            drawLine(
                color = colors.onPrimaryContainer.copy(alpha = 0.45f),
                start = Offset(center.x, top + capsuleHeight * 0.08f),
                end = Offset(center.x, top + capsuleHeight * 0.92f),
                strokeWidth = minSize * 0.012f,
            )
            drawLine(
                color = colors.onPrimary.copy(alpha = 0.35f),
                start = Offset(left + capsuleWidth * 0.10f, top + capsuleHeight * 0.30f),
                end = Offset(left + capsuleWidth * 0.28f, top + capsuleHeight * 0.30f),
                strokeWidth = minSize * 0.018f,
                cap = StrokeCap.Round,
            )
        }

        val leaf = Path().apply {
            moveTo(center.x + minSize * 0.14f, center.y - minSize * 0.20f)
            cubicTo(
                center.x + minSize * 0.21f,
                center.y - minSize * 0.33f,
                center.x + minSize * 0.36f,
                center.y - minSize * 0.35f,
                center.x + minSize * 0.43f,
                center.y - minSize * 0.30f,
            )
            cubicTo(
                center.x + minSize * 0.35f,
                center.y - minSize * 0.17f,
                center.x + minSize * 0.23f,
                center.y - minSize * 0.15f,
                center.x + minSize * 0.14f,
                center.y - minSize * 0.20f,
            )
            close()
        }
        drawPath(path = leaf, color = colors.tertiary)
        drawLine(
            color = colors.onPrimaryContainer.copy(alpha = 0.55f),
            start = Offset(center.x + minSize * 0.15f, center.y - minSize * 0.20f),
            end = Offset(center.x + minSize * 0.31f, center.y - minSize * 0.32f),
            strokeWidth = minSize * 0.014f,
            cap = StrokeCap.Round,
        )
    }
}

@Composable
fun BrandBadge(
    modifier: Modifier = Modifier,
    size: Int = 88,
) {
    Surface(
        modifier = modifier.size(size.dp),
        shape = CircleShape,
        color = MaterialTheme.colorScheme.primaryContainer,
    ) {
        Box(contentAlignment = Alignment.Center) {
            PillMark(
                modifier = Modifier.size((size * 0.68f).dp),
                contentDescription = stringResource(R.string.cd_logo),
            )
        }
    }
}

@Composable
fun Wordmark(
    modifier: Modifier = Modifier,
    color: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.onBackground,
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.Start,
    ) {
        Text(
            text = stringResource(R.string.brand_name),
            style = MaterialTheme.typography.headlineMedium,
            color = color,
        )
        Text(
            text = stringResource(R.string.brand_dot),
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.tertiary,
        )
    }
}
