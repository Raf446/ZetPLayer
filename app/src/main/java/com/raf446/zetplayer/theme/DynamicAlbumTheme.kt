package com.raf446.zetplayer.theme

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp
import androidx.palette.graphics.Palette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private val Obsidian = Color(0xFF0E1116)
private val CardSurface = Color(0xFF161A22)
private val CoralFallback = Color(0xFFE8835C)

data class DynamicAlbumColors(
    val accent: Color,
    val onAccent: Color,
    val dominant: Color,
    val muted: Color
)

@Composable
fun DynamicAlbumTheme(
    mediaUri: Uri?,
    isVideo: Boolean,
    content: @Composable (DynamicAlbumColors) -> Unit
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    var extracted by remember(mediaUri, isVideo) { mutableStateOf(PaletteColors(CoralFallback, CoralFallback, CoralFallback)) }

    LaunchedEffect(mediaUri, isVideo) {
        extracted = if (mediaUri == null) {
            PaletteColors(CoralFallback, CoralFallback, CoralFallback)
        } else {
            withContext(Dispatchers.IO) {
                runCatching { extractPaletteColors(context, mediaUri, isVideo) }
                    .getOrDefault(PaletteColors(CoralFallback, CoralFallback, CoralFallback))
            }
        }
    }

    val accent by animateColorAsState(extracted.accent, tween(450), label = "Warna aksen sampul")
    val dominant by animateColorAsState(extracted.dominant, tween(450), label = "Warna dominan sampul")
    val muted by animateColorAsState(extracted.muted, tween(450), label = "Warna redup sampul")
    val onAccent = if (accent.luminance() > 0.45f) Color(0xFF121318) else Color.White
    val colors = remember(accent, onAccent, dominant, muted) {
        DynamicAlbumColors(accent, onAccent, dominant, muted)
    }

    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = accent,
            onPrimary = onAccent,
            secondary = muted,
            background = Obsidian,
            onBackground = Color(0xFFF1F3F7),
            surface = CardSurface,
            onSurface = Color(0xFFF1F3F7),
            surfaceVariant = Color(0xFF1D222C),
            onSurfaceVariant = Color(0xFFADB4C1),
            outline = Color(0xFF29303B)
        )
    ) {
        Box(Modifier.fillMaxSize().background(Obsidian)) {
            AmbientAlbumGlow(dominant = dominant, muted = muted)
            content(colors)
        }
    }
}

@Composable
private fun BoxScope.AmbientAlbumGlow(dominant: Color, muted: Color) {
    Box(
        Modifier
            .align(androidx.compose.ui.Alignment.TopEnd)
            .offset(x = 90.dp, y = (-120).dp)
            .size(330.dp)
            .blur(90.dp)
            .clip(CircleShape)
            .background(Brush.radialGradient(listOf(dominant.copy(alpha = 0.22f), Color.Transparent)))
    )
    Box(
        Modifier
            .align(androidx.compose.ui.Alignment.BottomStart)
            .offset(x = (-120).dp, y = 90.dp)
            .size(310.dp)
            .blur(100.dp)
            .clip(CircleShape)
            .background(Brush.radialGradient(listOf(muted.copy(alpha = 0.15f), Color.Transparent)))
    )
}

data class PaletteColors(val accent: Color, val dominant: Color, val muted: Color)

fun extractArtworkBitmap(context: Context, uri: Uri, isVideo: Boolean): Bitmap? {
    val retriever = MediaMetadataRetriever()
    return try {
        retriever.setDataSource(context, uri)
        if (isVideo) {
            retriever.getFrameAtTime(1_000_000, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                ?: retriever.getFrameAtTime(0, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
        } else {
            retriever.embeddedPicture?.let { bytes -> BitmapFactory.decodeByteArray(bytes, 0, bytes.size) }
        }
    } catch (_: RuntimeException) {
        null
    } finally {
        runCatching { retriever.release() }
    }
}

private fun extractPaletteColors(context: Context, uri: Uri, isVideo: Boolean): PaletteColors {
    val bitmap = extractArtworkBitmap(context, uri, isVideo)
        ?: return PaletteColors(CoralFallback, CoralFallback, CoralFallback)
    return try {
        val palette = Palette.from(bitmap).maximumColorCount(16).generate()
        val accent = palette.vibrantSwatch?.rgb?.let { Color(it) }
            ?: palette.lightVibrantSwatch?.rgb?.let { Color(it) }
            ?: palette.dominantSwatch?.rgb?.let { Color(it) }
            ?: CoralFallback
        val dominant = palette.dominantSwatch?.rgb?.let { Color(it) } ?: accent
        val muted = palette.mutedSwatch?.rgb?.let { Color(it) }
            ?: palette.darkMutedSwatch?.rgb?.let { Color(it) }
            ?: dominant
        PaletteColors(accent, dominant, muted)
    } finally {
        if (!bitmap.isRecycled) bitmap.recycle()
    }
}
