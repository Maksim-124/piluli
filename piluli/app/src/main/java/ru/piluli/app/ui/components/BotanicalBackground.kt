package ru.piluli.app.ui.components

import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.statusBars
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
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
import ru.piluli.app.ui.theme.LocalPhotoBackground

/**
 * Фон приложения. У «Шалфея» и «Бургунди» — мягкие ботанические линии.
 * У «Лаванды» — размытое фото поля с затемняющим градиентом для читаемости.
 */
@Composable
fun BotanicalBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val context = LocalContext.current
    val background = MaterialTheme.colorScheme.background
    val primary = MaterialTheme.colorScheme.primary
    val tertiary = MaterialTheme.colorScheme.tertiary
    val photoBackground = LocalPhotoBackground.current
    val customBackground = LocalCustomBackground.current
    val customBitmap by produceState<Bitmap?>(
        initialValue = null,
        key1 = customBackground,
    ) {
        val name = customBackground
        value = if (name == null) {
            null
        } else {
            withContext(Dispatchers.IO) {
                ThemeBackgroundStore.loadBitmap(context, name)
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
                alpha = 0.94f,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = 1.02f
                        scaleY = 1.02f
                    },
            )
            BackgroundScrim(background)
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
        val hasPhoto = photoBackground || customBitmap != null
        if (hasPhoto) {
            val statusBarTop = WindowInsets.statusBars
                .asPaddingValues()
                .calculateTopPadding()
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .offset(y = statusBarTop)
                    .height(164.dp)
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                background.copy(alpha = 0.96f),
                                background.copy(alpha = 0f),
                            ),
                        ),
                    ),
            )
        }
        content()
    }
}

@Composable
private fun BackgroundScrim(background: Color) {
    val dark = background.luminance() < 0.4f
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        background.copy(alpha = if (dark) 0.58f else 0.28f),
                        background.copy(alpha = if (dark) 0.78f else 0.52f),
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
