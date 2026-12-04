package ru.piluli.app.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import ru.piluli.app.domain.EventColor

@Composable
fun EventColor.color(): Color = when (this) {
    EventColor.SAGE -> Color(0xFF6F8F6A)
    EventColor.TERRACOTTA -> Color(0xFFC26A4A)
    EventColor.BURGUNDY -> Color(0xFF8E2F3C)
    EventColor.GOLD -> Color(0xFFC29A45)
    EventColor.TEAL -> Color(0xFF3F7F7A)
    EventColor.LAVENDER -> Color(0xFF8B7AA8)
    EventColor.SKY -> Color(0xFF5B84B1)
    EventColor.ROSE -> Color(0xFFC47A8A)
}

fun EventColor.contrastColor(): Color = Color.White
