package com.raf446.zetplayer.ui.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

/**
 * Android 16 / Metrolist Material 3 Expressive Thick Split-Gap Slider
 * with tall vertical rounded bar thumb and right end-stop dot.
 */
@Composable
fun ExpressivePlayerSeekBar(
    positionMs: Long,
    durationMs: Long,
    onSeek: (Long) -> Unit,
    modifier: Modifier = Modifier,
    activeColor: Color = Color.White,
    inactiveColor: Color = Color.White.copy(alpha = 0.24f),
    timeColor: Color = Color.White.copy(alpha = 0.82f)
) {
    val liveProgress = if (durationMs > 0L) (positionMs.toFloat() / durationMs).coerceIn(0f, 1f) else 0f

    var isScrubbing by remember { mutableStateOf(false) }
    var scrubProgress by remember { mutableFloatStateOf(liveProgress) }

    val displayedProgress = if (isScrubbing) scrubProgress else liveProgress
    val displayedPositionMs = if (isScrubbing && durationMs > 0L) {
        (durationMs * scrubProgress).toLong()
    } else {
        positionMs
    }

    val trackHeight by animateDpAsState(
        targetValue = if (isScrubbing) 16.dp else 14.dp,
        animationSpec = tween(140),
        label = "expressiveTrackHeight"
    )
    val thumbHeight by animateDpAsState(
        targetValue = if (isScrubbing) 36.dp else 32.dp,
        animationSpec = tween(140),
        label = "expressiveThumbHeight"
    )

    val tabularLabelStyle: TextStyle = MaterialTheme.typography.labelMedium.copy(
        fontFeatureSettings = "tnum"
    )

    Column(modifier) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp)
                .pointerInput(durationMs) {
                    detectTapGestures { offset ->
                        if (durationMs > 0L && size.width > 0) {
                            val fraction = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                            onSeek((durationMs * fraction).toLong())
                        }
                    }
                }
                .pointerInput(durationMs) {
                    detectDragGestures(
                        onDragStart = { offset ->
                            if (durationMs > 0L && size.width > 0) {
                                isScrubbing = true
                                scrubProgress = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                            }
                        },
                        onDrag = { change, _ ->
                            if (durationMs > 0L && size.width > 0) {
                                scrubProgress = (change.position.x / size.width.toFloat()).coerceIn(0f, 1f)
                                change.consume()
                            }
                        },
                        onDragEnd = {
                            if (isScrubbing && durationMs > 0L) {
                                onSeek((durationMs * scrubProgress).toLong())
                            }
                            isScrubbing = false
                        },
                        onDragCancel = {
                            isScrubbing = false
                        }
                    )
                }
        ) {
            val tHeightPx = trackHeight.toPx()
            val outerR = CornerRadius(tHeightPx / 2f, tHeightPx / 2f)
            val innerR = CornerRadius(4.dp.toPx(), 4.dp.toPx())
            val thumbW = 4.5.dp.toPx()
            val thumbH = thumbHeight.toPx()
            val gapPx = 6.5.dp.toPx()

            val padX = thumbW / 2f + 1.dp.toPx()
            val usableWidth = (size.width - padX * 2f).coerceAtLeast(1f)
            val centerY = size.height / 2f
            val trackTop = centerY - tHeightPx / 2f
            val thumbX = padX + usableWidth * displayedProgress

            // 1. Left active track segment (stops gapPx before vertical bar thumb)
            val leftEnd = (thumbX - gapPx).coerceAtLeast(padX)
            val leftWidth = leftEnd - padX
            if (leftWidth > 1.5f) {
                val path = Path().apply {
                    addRoundRect(
                        RoundRect(
                            left = padX,
                            top = trackTop,
                            right = leftEnd,
                            bottom = trackTop + tHeightPx,
                            topLeftCornerRadius = outerR,
                            bottomLeftCornerRadius = outerR,
                            topRightCornerRadius = innerR,
                            bottomRightCornerRadius = innerR
                        )
                    )
                }
                drawPath(path, color = activeColor)
            }

            // 2. Right inactive track segment (starts gapPx after vertical bar thumb)
            val rightStart = (thumbX + gapPx).coerceAtMost(size.width - padX)
            val rightEnd = size.width - padX
            val rightWidth = rightEnd - rightStart
            if (rightWidth > 1.5f) {
                val path = Path().apply {
                    addRoundRect(
                        RoundRect(
                            left = rightStart,
                            top = trackTop,
                            right = rightEnd,
                            bottom = trackTop + tHeightPx,
                            topLeftCornerRadius = innerR,
                            bottomLeftCornerRadius = innerR,
                            topRightCornerRadius = outerR,
                            bottomRightCornerRadius = outerR
                        )
                    )
                }
                drawPath(path, color = inactiveColor)

                // End-stop white dot inside right end of inactive track
                val dotRadius = 2.dp.toPx()
                val dotX = rightEnd - 7.dp.toPx()
                if (dotX > rightStart + dotRadius * 2f) {
                    drawCircle(
                        color = activeColor.copy(alpha = 0.88f),
                        radius = dotRadius,
                        center = Offset(dotX, centerY)
                    )
                }
            }

            // 3. Tall vertical white pill thumb
            drawRoundRect(
                color = activeColor,
                topLeft = Offset(thumbX - thumbW / 2f, centerY - thumbH / 2f),
                size = Size(thumbW, thumbH),
                cornerRadius = CornerRadius(thumbW / 2f, thumbW / 2f)
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 2.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = formatClock(displayedPositionMs),
                style = tabularLabelStyle,
                color = if (isScrubbing) activeColor else timeColor,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = formatClock(durationMs),
                style = tabularLabelStyle,
                color = timeColor,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
fun WaveformSeekBar(
    positionMs: Long,
    durationMs: Long,
    accent: Color = MaterialTheme.colorScheme.primary,
    onSeek: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    ExpressivePlayerSeekBar(
        positionMs = positionMs,
        durationMs = durationMs,
        onSeek = onSeek,
        modifier = modifier,
        activeColor = accent,
        inactiveColor = accent.copy(alpha = 0.24f),
        timeColor = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

private fun formatClock(timeMs: Long): String {
    if (timeMs <= 0L) return "0:00"
    val seconds = timeMs / 1_000
    return "%d:%02d".format(seconds / 60, seconds % 60)
}
