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
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@Composable
fun WaveformSeekBar(
    positionMs: Long,
    durationMs: Long,
    accent: Color = MaterialTheme.colorScheme.primary,
    onSeek: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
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
        targetValue = if (isScrubbing) 7.dp else 4.5.dp,
        animationSpec = tween(150),
        label = "seekTrackHeight"
    )
    val thumbRadius by animateDpAsState(
        targetValue = if (isScrubbing) 8.5.dp else 6.5.dp,
        animationSpec = tween(150),
        label = "seekThumbRadius"
    )

    val inactiveColor = scheme.surfaceContainerHighest
    val thumbHaloColor = accent.copy(alpha = 0.22f)

    Column(modifier) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(32.dp)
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
            val strokePx = trackHeight.toPx()
            val radiusPx = thumbRadius.toPx()
            val usableWidth = (size.width - radiusPx * 2f).coerceAtLeast(1f)
            val startX = radiusPx
            val centerY = size.height / 2f
            val activeEndX = startX + usableWidth * displayedProgress
            val corner = CornerRadius(strokePx / 2f, strokePx / 2f)

            // Inactive background track
            drawRoundRect(
                color = inactiveColor,
                topLeft = Offset(startX, centerY - strokePx / 2f),
                size = Size(usableWidth, strokePx),
                cornerRadius = corner
            )

            // Active progress track
            val activeWidth = (activeEndX - startX).coerceAtLeast(0f)
            if (activeWidth > 0f) {
                drawRoundRect(
                    color = accent,
                    topLeft = Offset(startX, centerY - strokePx / 2f),
                    size = Size(activeWidth, strokePx),
                    cornerRadius = corner
                )
            }

            // Subtle thumb halo while scrubbing
            if (isScrubbing) {
                drawCircle(
                    color = thumbHaloColor,
                    radius = radiusPx * 1.85f,
                    center = Offset(activeEndX, centerY)
                )
            }

            // Thumb
            drawCircle(
                color = accent,
                radius = radiusPx,
                center = Offset(activeEndX, centerY)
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
                style = MaterialTheme.typography.labelSmall,
                color = if (isScrubbing) scheme.primary else scheme.onSurfaceVariant,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = formatClock(durationMs),
                style = MaterialTheme.typography.labelSmall,
                color = scheme.onSurfaceVariant
            )
        }
    }
}

private fun formatClock(timeMs: Long): String {
    if (timeMs <= 0L) return "0:00"
    val seconds = timeMs / 1_000
    return "%d:%02d".format(seconds / 60, seconds % 60)
}
