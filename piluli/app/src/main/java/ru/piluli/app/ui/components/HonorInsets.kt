package ru.piluli.app.ui.components

import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import ru.piluli.app.util.isHonorDevice

/**
 * Дополнительный нижний запас только для Honor/MagicOS, где жестовая
 * навигация может не отдавать нижний инсет. На остальных устройствах — no-op.
 */
@Composable
fun Modifier.honorBottomInset(extraBottom: Dp = 32.dp): Modifier =
    if (isHonorDevice()) {
        this
            .navigationBarsPadding()
            .padding(bottom = extraBottom)
    } else {
        this
    }

/** Нижний contentPadding для LazyColumn только на Honor; иначе 0.dp. */
fun honorLazyColumnBottomPadding(extraBottom: Dp = 32.dp): Dp =
    if (isHonorDevice()) extraBottom else 0.dp
