package ru.piluli.app.ui.components

import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import ru.piluli.app.R
import ru.piluli.app.data.ThemeBackgroundStore
import ru.piluli.app.ui.theme.LocalCustomBackground
import ru.piluli.app.ui.theme.LocalCustomBackgroundBlur
import ru.piluli.app.ui.theme.LocalCustomBackgroundDim
import ru.piluli.app.ui.theme.LocalCustomBackgroundWhite
import ru.piluli.app.ui.theme.LocalPhotoBackground
import ru.piluli.app.util.BackgroundBlur

private val LocalBackgroundPainted = staticCompositionLocalOf { false }

/**
 * Фон приложения. У «Шалфея» и «Бургунди» — мягкие ботанические линии.
 * У «Лаванды» — размытое фото поля с затемняющим градиентом для читаемости.
 */
@Composable
fun BotanicalBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    if (LocalBackgroundPainted.current) {
        Box(modifier = modifier.fillMaxSize()) { content() }
        return
    }
    val context = LocalContext.current
    val background = MaterialTheme.colorScheme.background
    val primary = MaterialTheme.colorScheme.primary
    val tertiary = MaterialTheme.colorScheme.tertiary
    val photoBackground = LocalPhotoBackground.current
    val customBackground = LocalCustomBackground.current
    val customBackgroundBlur = LocalCustomBackgroundBlur.current
    val customBackgroundDim = LocalCustomBackgroundDim.current.coerceIn(0f, 1f)
    val customBackgroundWhite = LocalCustomBackgroundWhite.current.coerceIn(0f, 1f)
    val blurStep = BackgroundBlur.quantize(customBackgroundBlur)
    val customBitmap by produceState<Bitmap?>(
        initialValue = null,
        key1 = customBackground,
        key2 = blurStep,
    ) {
        val name = customBackground
        value = if (name == null) {
            null
        } else {
            withContext(Dispatchers.IO) {
                ThemeBackgroundStore.loadBlurredBitmap(context, name, blurStep)
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(background),
    ) {
        val bitmap = customBitmap
        if (bitmap != null) {
            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            if (customBackgroundWhite > 0f) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.White.copy(alpha = customBackgroundWhite)),
                )
            }
            if (customBackgroundDim > 0f) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = customBackgroundDim)),
                )
            }
        } else if (photoBackground) {
            Image(
                painter = painterResource(R.drawable.lavender_background),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                alpha = 0.90f,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = 1.06f
                        scaleY = 1.06f
                    },
            )
            BackgroundScrim(background)
        } else {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawCircle(
                    color = primary.copy(alpha = 0.045f),
                    radius = size.width * 0.62f,
                    center = Offset(size.width * 1.08f, -size.width * 0.08f),
                )
                drawCircle(
                    color = tertiary.copy(alpha = 0.035f),
                    radius = size.width * 0.45f,
                    center = Offset(-size.width * 0.18f, size.height * 0.92f),
                )

                val stroke = 1.2.dp.toPx()
                val stem = Path().apply {
                    moveTo(size.width * 0.86f, size.height * 0.02f)
                    cubicTo(
                        size.width * 0.72f,
                        size.height * 0.12f,
                        size.width * 0.95f,
                        size.height * 0.22f,
                        size.width * 0.80f,
                        size.height * 0.34f,
                    )
                }
                drawPath(
                    path = stem,
                    color = primary.copy(alpha = 0.10f),
                    style = Stroke(width = stroke),
                )

                leaf(
                    center = Offset(size.width * 0.81f, size.height * 0.17f),
                    width = size.width * 0.16f,
                    height = size.width * 0.075f,
                    angle = -28f,
                    color = primary.copy(alpha = 0.08f),
                )
                leaf(
                    center = Offset(size.width * 0.93f, size.height * 0.10f),
                    width = size.width * 0.13f,
                    height = size.width * 0.06f,
                    angle = 24f,
                    color = primary.copy(alpha = 0.06f),
                )
            }
        }
        CompositionLocalProvider(LocalBackgroundPainted provides true) {
            content()
        }
    }
}

@Composable
private fun BackgroundScrim(background: Color, intensity: Float = 1f) {
    val dark = background.luminance() < 0.4f
    val factor = intensity.coerceIn(0f, 1f)
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        background.copy(alpha = (if (dark) 0.58f else 0.28f) * factor),
                        background.copy(alpha = (if (dark) 0.78f else 0.52f) * factor),
                    ),
                ),
            ),
    )
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.leaf(
    center: Offset,
    width: Float,
    height: Float,
    angle: Float,
    color: Color,
) {
    rotate(degrees = angle, pivot = center) {
        val path = Path().apply {
            moveTo(center.x - width / 2f, center.y)
            cubicTo(
                center.x - width / 4f,
                center.y - height,
                center.x + width / 4f,
                center.y - height,
                center.x + width / 2f,
                center.y,
            )
            cubicTo(
                center.x + width / 4f,
                center.y + height,
                center.x - width / 4f,
                center.y + height,
                center.x - width / 2f,
                center.y,
            )
            close()
        }
        drawPath(path = path, color = color)
    }
}
