package com.raf446.zetplayer.theme

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.util.LruCache
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.palette.graphics.Palette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object ZetColors {
    val Background = Color(0xFF0B0D11)
    val Card = Color(0xFF141820)
    val Elevated = Color(0xFF1C212C)
    val Border = Color(0xFF262C3A)
    val TextPrimary = Color(0xFFF4F6FA)
    val TextSecondary = Color(0xFF949EAE)
    val Accent = Color(0xFF7C9CFF)
    val OnAccent = Color(0xFF0B0D11)
}

private val MatteDarkColorScheme = darkColorScheme(
    primary = ZetColors.Accent,
    onPrimary = ZetColors.OnAccent,
    secondary = ZetColors.Accent,
    onSecondary = ZetColors.OnAccent,
    background = ZetColors.Background,
    onBackground = ZetColors.TextPrimary,
    surface = ZetColors.Card,
    onSurface = ZetColors.TextPrimary,
    surfaceVariant = ZetColors.Elevated,
    onSurfaceVariant = ZetColors.TextSecondary,
    outline = ZetColors.Border,
    outlineVariant = ZetColors.Border
)

data class DynamicAlbumColors(
    val accent: Color = ZetColors.Accent,
    val onAccent: Color = ZetColors.OnAccent,
    val ambientGlow: Color = ZetColors.Accent
)

@Composable
fun DynamicAlbumTheme(
    mediaUri: Uri?,
    content: @Composable (DynamicAlbumColors) -> Unit
) {
    val context = LocalContext.current
    var targetAmbient by remember(mediaUri) { mutableStateOf(ZetColors.Accent) }

    LaunchedEffect(mediaUri) {
        targetAmbient = if (mediaUri == null) {
            ZetColors.Accent
        } else {
            withContext(Dispatchers.IO) {
                runCatching { extractClampedAmbientColor(context, mediaUri) }
                    .getOrDefault(ZetColors.Accent)
            }
        }
    }

    val animatedAmbient by animateColorAsState(
        targetValue = targetAmbient,
        animationSpec = tween(450),
        label = "AmbientSampul"
    )
    val colors = remember(animatedAmbient) {
        DynamicAlbumColors(
            accent = ZetColors.Accent,
            onAccent = ZetColors.OnAccent,
            ambientGlow = animatedAmbient
        )
    }

    MaterialTheme(colorScheme = MatteDarkColorScheme) {
        Box(Modifier.fillMaxSize().background(ZetColors.Background)) {
            content(colors)
        }
    }
}

private val artworkCache = object : LruCache<String, Bitmap>(24) {}
private val missingArtworkUris = java.util.Collections.synchronizedSet(mutableSetOf<String>())

fun extractArtworkBitmap(context: Context, uri: Uri, maxDimension: Int = 512): Bitmap? {
    val uriKey = uri.toString()
    if (uriKey in missingArtworkUris) return null
    val cacheKey = "$uriKey@$maxDimension"
    artworkCache.get(cacheKey)?.takeIf { !it.isRecycled }?.let { return it }

    val retriever = MediaMetadataRetriever()
    return try {
        retriever.setDataSource(context, uri)
        val bytes = retriever.embeddedPicture
        if (bytes == null) {
            missingArtworkUris += uriKey
            return null
        }
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
            missingArtworkUris += uriKey
            return null
        }

        var sampleSize = 1
        while (bounds.outWidth / sampleSize > maxDimension * 2 || bounds.outHeight / sampleSize > maxDimension * 2) {
            sampleSize *= 2
        }
        val decodeOpts = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, decodeOpts)?.also { decoded ->
            artworkCache.put(cacheKey, decoded)
        }
    } catch (_: Exception) {
        missingArtworkUris += uriKey
        null
    } catch (_: OutOfMemoryError) {
        null
    } finally {
        runCatching { retriever.release() }
    }
}

private fun extractClampedAmbientColor(context: Context, uri: Uri): Color {
    val bitmap = extractArtworkBitmap(context, uri, maxDimension = 192) ?: return ZetColors.Accent
    val palette = Palette.from(bitmap).maximumColorCount(12).generate()
    val rawRgb = palette.mutedSwatch?.rgb
        ?: palette.dominantSwatch?.rgb
        ?: palette.vibrantSwatch?.rgb
        ?: return ZetColors.Accent

    val hsv = FloatArray(3)
    android.graphics.Color.colorToHSV(rawRgb, hsv)
    // Clamp saturation and brightness so ambient glow stays understated and matte
    hsv[1] = hsv[1].coerceAtMost(0.45f)
    hsv[2] = hsv[2].coerceIn(0.28f, 0.58f)
    return Color(android.graphics.Color.HSVToColor(hsv))
}
