package ru.piluli.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset

/**
 * Отдельный фон календаря. Не использует фото или пользовательский фон темы,
 * чтобы цифры и точки всегда оставались читаемыми.
 */
@Composable
fun CalendarBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val background = MaterialTheme.colorScheme.background
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(background),
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                color = primary.copy(alpha = 0.045f),
                radius = size.width * 0.62f,
                center = Offset(size.width * 1.05f, size.height * 0.02f),
            )
            drawCircle(
                color = secondary.copy(alpha = 0.04f),
                radius = size.width * 0.48f,
                center = Offset(-size.width * 0.12f, size.height * 0.86f),
            )
        }
        content()
    }
}
