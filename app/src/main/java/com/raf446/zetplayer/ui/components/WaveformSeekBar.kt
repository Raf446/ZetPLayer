package com.raf446.zetplayer.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.ui.text.font.FontWeight
import kotlin.math.abs
import kotlin.math.sin

@Composable
fun WaveformSeekBar(
    positionMs: Long,
    durationMs: Long,
    accent: Color,
    onSeek: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val progress = if (durationMs > 0) (positionMs.toFloat() / durationMs).coerceIn(0f, 1f) else 0f
    val seekAt: (Float, Float) -> Unit = { x, width ->
        if (durationMs > 0 && width > 0) onSeek((durationMs * (x / width).coerceIn(0f, 1f)).toLong())
    }

    Column(modifier) {
        Canvas(
            Modifier.fillMaxWidth().height(54.dp)
                .pointerInput(durationMs) {
                    detectTapGestures { offset -> seekAt(offset.x, size.width.toFloat()) }
                }
                .pointerInput(durationMs) {
                    detectDragGestures(
                        onDragStart = { offset -> seekAt(offset.x, size.width.toFloat()) },
                        onDrag = { change, _ ->
                            seekAt(change.position.x, size.width.toFloat())
                            change.consume()
                        }
                    )
                }
        ) {
            val gap = 4.dp.toPx()
            val barWidth = 2.5.dp.toPx()
            val count = ((size.width + gap) / (barWidth + gap)).toInt().coerceAtLeast(1)
            val centerY = size.height / 2f
            val playedCount = (count * progress).toInt()
            repeat(count) { index ->
                val wave = abs(sin(index * 1.91) * sin(index * 0.27 + 0.4)).toFloat()
                val height = size.height * (0.19f + wave * 0.61f)
                val x = index * (barWidth + gap)
                drawLine(
                    color = if (index < playedCount) accent else Color(0xFF48515E),
                    start = Offset(x, centerY - height / 2f),
                    end = Offset(x, centerY + height / 2f),
                    strokeWidth = barWidth,
                    cap = androidx.compose.ui.graphics.StrokeCap.Round
                )
            }
        }
        Row(Modifier.fillMaxWidth().padding(top = 1.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(formatClock(positionMs), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = FontWeight.Medium)
            Text(formatClock(durationMs), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

private fun formatClock(timeMs: Long): String {
    if (timeMs <= 0L) return "0:00"
    val seconds = timeMs / 1_000
    return "%d:%02d".format(seconds / 60, seconds % 60)
}
