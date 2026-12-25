package com.raf446.zetplayer.theme

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.util.LruCache
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.core.graphics.ColorUtils
import androidx.palette.graphics.Palette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Collections

private const val THEME_TRANSITION_MS = 550

@Stable
data class DynamicAlbumColors(
    val accent: Color,
    val onAccent: Color,
    val dominant: Color,
    val vibrant: Color,
    val muted: Color,
    val ambientGlow: Color
)

@Stable
internal data class AlbumTonalPalette(
    val background: Color,
    val onBackground: Color,
    val surface: Color,
    val onSurface: Color,
    val surfaceVariant: Color,
    val onSurfaceVariant: Color,
    val surfaceContainerLowest: Color,
    val surfaceContainerLow: Color,
    val surfaceContainer: Color,
    val surfaceContainerHigh: Color,
    val surfaceContainerHighest: Color,
    val primary: Color,
    val onPrimary: Color,
    val primaryContainer: Color,
    val onPrimaryContainer: Color,
    val secondary: Color,
    val onSecondary: Color,
    val secondaryContainer: Color,
    val onSecondaryContainer: Color,
    val tertiary: Color,
    val onTertiary: Color,
    val tertiaryContainer: Color,
    val onTertiaryContainer: Color,
    val outline: Color,
    val outlineVariant: Color,
    val dominantSwatch: Color,
    val vibrantSwatch: Color,
    val mutedSwatch: Color
)

/** Warm charcoal & taupe fallback scheme used when no track or embedded album art is present. */
internal val WarmNeutralFallbackPalette: AlbumTonalPalette = run {
    val primary = Color(0xFFE2C9B0)
    val primaryContainer = Color(0xFF3F3226)
    val secondary = Color(0xFFCFC3B8)
    val secondaryContainer = Color(0xFF352F2A)
    val tertiary = Color(0xFFD7C4B8)
    val tertiaryContainer = Color(0xFF3B302A)

    AlbumTonalPalette(
        background = Color(0xFF121110),
        onBackground = Color(0xFFF3EFEA),
        surface = Color(0xFF121110),
        onSurface = Color(0xFFF3EFEA),
        surfaceVariant = Color(0xFF2A2724),
        onSurfaceVariant = Color(0xFFB8AFA7),
        surfaceContainerLowest = Color(0xFF0D0C0B),
        surfaceContainerLow = Color(0xFF191716),
        surfaceContainer = Color(0xFF201E1C),
        surfaceContainerHigh = Color(0xFF282523),
        surfaceContainerHighest = Color(0xFF322E2B),
        primary = primary,
        onPrimary = contrastOn(primary, darkTone = Color(0xFF241A11), lightTone = Color(0xFFF9F4EE)),
        primaryContainer = primaryContainer,
        onPrimaryContainer = contrastOn(primaryContainer, darkTone = Color(0xFF20170F), lightTone = Color(0xFFF6E3CF)),
        secondary = secondary,
        onSecondary = contrastOn(secondary, darkTone = Color(0xFF231D18), lightTone = Color(0xFFF7F3EE)),
        secondaryContainer = secondaryContainer,
        onSecondaryContainer = contrastOn(secondaryContainer, darkTone = Color(0xFF1F1A16), lightTone = Color(0xFFEDE2D8)),
        tertiary = tertiary,
        onTertiary = contrastOn(tertiary, darkTone = Color(0xFF251B16), lightTone = Color(0xFFF8F2EE)),
        tertiaryContainer = tertiaryContainer,
        onTertiaryContainer = contrastOn(tertiaryContainer, darkTone = Color(0xFF211813), lightTone = Color(0xFFF2E1D7)),
        outline = Color(0xFF4A443E),
        outlineVariant = Color(0xFF332F2B),
        dominantSwatch = Color(0xFF3A332D),
        vibrantSwatch = primary,
        mutedSwatch = Color(0xFF5C5249)
    )
}

private val artworkCache = object : LruCache<String, Bitmap>(28) {}
private val tonalPaletteCache = object : LruCache<String, AlbumTonalPalette>(40) {}
private val missingArtworkUris = Collections.synchronizedSet(mutableSetOf<String>())

@Composable
fun DynamicAlbumTheme(
    mediaUri: Uri?,
    content: @Composable (DynamicAlbumColors) -> Unit
) {
    val context = LocalContext.current
    val initialPalette = remember(mediaUri) {
        mediaUri?.toString()?.let { tonalPaletteCache.get(it) } ?: WarmNeutralFallbackPalette
    }
    var targetPalette by remember { mutableStateOf(initialPalette) }

    LaunchedEffect(mediaUri) {
        if (mediaUri == null) {
            targetPalette = WarmNeutralFallbackPalette
            return@LaunchedEffect
        }
        val key = mediaUri.toString()
        val cached = tonalPaletteCache.get(key)
        if (cached != null) {
            targetPalette = cached
            return@LaunchedEffect
        }
        val bitmap = withContext(Dispatchers.IO) {
            extractArtworkBitmap(context, mediaUri, maxDimension = 192)
        }
        val resolved = if (bitmap == null) {
            WarmNeutralFallbackPalette
        } else {
            withContext(Dispatchers.Default) {
                runCatching { buildDynamicTonalPalette(bitmap) }
                    .getOrDefault(WarmNeutralFallbackPalette)
                    .also { tonalPaletteCache.put(key, it) }
            }
        }
        targetPalette = resolved
    }

    val background by animateThemeColor(targetPalette.background, "bg")
    val onBackground by animateThemeColor(targetPalette.onBackground, "onBg")
    val surface by animateThemeColor(targetPalette.surface, "surface")
    val onSurface by animateThemeColor(targetPalette.onSurface, "onSurface")
    val surfaceVariant by animateThemeColor(targetPalette.surfaceVariant, "surfaceVariant")
    val onSurfaceVariant by animateThemeColor(targetPalette.onSurfaceVariant, "onSurfaceVariant")
    val surfaceContainerLowest by animateThemeColor(targetPalette.surfaceContainerLowest, "surfLowest")
    val surfaceContainerLow by animateThemeColor(targetPalette.surfaceContainerLow, "surfLow")
    val surfaceContainer by animateThemeColor(targetPalette.surfaceContainer, "surfContainer")
    val surfaceContainerHigh by animateThemeColor(targetPalette.surfaceContainerHigh, "surfHigh")
    val surfaceContainerHighest by animateThemeColor(targetPalette.surfaceContainerHighest, "surfHighest")
    val primary by animateThemeColor(targetPalette.primary, "primary")
    val onPrimary by animateThemeColor(targetPalette.onPrimary, "onPrimary")
    val primaryContainer by animateThemeColor(targetPalette.primaryContainer, "primaryContainer")
    val onPrimaryContainer by animateThemeColor(targetPalette.onPrimaryContainer, "onPrimaryContainer")
    val secondary by animateThemeColor(targetPalette.secondary, "secondary")
    val onSecondary by animateThemeColor(targetPalette.onSecondary, "onSecondary")
    val secondaryContainer by animateThemeColor(targetPalette.secondaryContainer, "secondaryContainer")
    val onSecondaryContainer by animateThemeColor(targetPalette.onSecondaryContainer, "onSecondaryContainer")
    val tertiary by animateThemeColor(targetPalette.tertiary, "tertiary")
    val onTertiary by animateThemeColor(targetPalette.onTertiary, "onTertiary")
    val tertiaryContainer by animateThemeColor(targetPalette.tertiaryContainer, "tertiaryContainer")
    val onTertiaryContainer by animateThemeColor(targetPalette.onTertiaryContainer, "onTertiaryContainer")
    val outline by animateThemeColor(targetPalette.outline, "outline")
    val outlineVariant by animateThemeColor(targetPalette.outlineVariant, "outlineVariant")

    val dominant by animateThemeColor(targetPalette.dominantSwatch, "dominant")
    val vibrant by animateThemeColor(targetPalette.vibrantSwatch, "vibrant")
    val muted by animateThemeColor(targetPalette.mutedSwatch, "muted")

    val colorScheme: ColorScheme = remember(
        background, onBackground, surface, onSurface, surfaceVariant, onSurfaceVariant,
        surfaceContainerLowest, surfaceContainerLow, surfaceContainer, surfaceContainerHigh, surfaceContainerHighest,
        primary, onPrimary, primaryContainer, onPrimaryContainer,
        secondary, onSecondary, secondaryContainer, onSecondaryContainer,
        tertiary, onTertiary, tertiaryContainer, onTertiaryContainer,
        outline, outlineVariant
    ) {
        darkColorScheme(
            primary = primary,
            onPrimary = onPrimary,
            primaryContainer = primaryContainer,
            onPrimaryContainer = onPrimaryContainer,
            secondary = secondary,
            onSecondary = onSecondary,
            secondaryContainer = secondaryContainer,
            onSecondaryContainer = onSecondaryContainer,
            tertiary = tertiary,
            onTertiary = onTertiary,
            tertiaryContainer = tertiaryContainer,
            onTertiaryContainer = onTertiaryContainer,
            background = background,
            onBackground = onBackground,
            surface = surface,
            onSurface = onSurface,
            surfaceVariant = surfaceVariant,
            onSurfaceVariant = onSurfaceVariant,
            surfaceTint = primary,
            outline = outline,
            outlineVariant = outlineVariant,
            surfaceContainerLowest = surfaceContainerLowest,
            surfaceContainerLow = surfaceContainerLow,
            surfaceContainer = surfaceContainer,
            surfaceContainerHigh = surfaceContainerHigh,
            surfaceContainerHighest = surfaceContainerHighest
        )
    }

    val albumColors = remember(primary, onPrimary, dominant, vibrant, muted) {
        DynamicAlbumColors(
            accent = primary,
            onAccent = onPrimary,
            dominant = dominant,
            vibrant = vibrant,
            muted = muted,
            ambientGlow = vibrant
        )
    }

    MaterialTheme(colorScheme = colorScheme) {
        Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
            content(albumColors)
        }
    }
}

@Composable
private fun animateThemeColor(target: Color, label: String) = animateColorAsState(
    targetValue = target,
    animationSpec = tween(durationMillis = THEME_TRANSITION_MS, easing = FastOutSlowInEasing),
    label = label
)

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

/** Extracts cohesive dark surface & accent colors for widgets or non-Compose surfaces. */
suspend fun resolveWidgetAlbumColors(context: Context, uri: Uri?): Pair<Int, Int> {
    if (uri == null) {
        return WarmNeutralFallbackPalette.surfaceContainerHigh.toArgb() to WarmNeutralFallbackPalette.primary.toArgb()
    }
    val key = uri.toString()
    tonalPaletteCache.get(key)?.let { cached ->
        return cached.surfaceContainerHigh.toArgb() to cached.primary.toArgb()
    }
    val bitmap = withContext(Dispatchers.IO) { extractArtworkBitmap(context, uri, maxDimension = 192) }
        ?: return WarmNeutralFallbackPalette.surfaceContainerHigh.toArgb() to WarmNeutralFallbackPalette.primary.toArgb()

    val generated = withContext(Dispatchers.Default) {
        runCatching { buildDynamicTonalPalette(bitmap) }
            .getOrDefault(WarmNeutralFallbackPalette)
            .also { tonalPaletteCache.put(key, it) }
    }
    return generated.surfaceContainerHigh.toArgb() to generated.primary.toArgb()
}

internal fun buildDynamicTonalPalette(bitmap: Bitmap): AlbumTonalPalette {
    val palette = Palette.from(bitmap).maximumColorCount(24).generate()

    val dominantRgb = palette.dominantSwatch?.rgb
    val vibrantRgb = palette.vibrantSwatch?.rgb
        ?: palette.lightVibrantSwatch?.rgb
        ?: palette.darkVibrantSwatch?.rgb
    val mutedRgb = palette.mutedSwatch?.rgb
        ?: palette.darkMutedSwatch?.rgb
        ?: palette.lightMutedSwatch?.rgb

    val seedRgb = vibrantRgb ?: dominantRgb ?: mutedRgb ?: return WarmNeutralFallbackPalette
    val secondarySeedRgb = mutedRgb ?: dominantRgb ?: seedRgb

    val seedHsl = FloatArray(3)
    ColorUtils.colorToHSL(seedRgb, seedHsl)
    val secHsl = FloatArray(3)
    ColorUtils.colorToHSL(secondarySeedRgb, secHsl)

    val rawSat = maxOf(seedHsl[1], secHsl[1])
    val isAchromatic = rawSat < 0.08f

    val primaryHue = if (isAchromatic) 30f else seedHsl[0]
    val secondaryHue = if (isAchromatic) 30f else blendHue(primaryHue, secHsl[0], 0.35f)
    val tertiaryHue = (primaryHue + 28f) % 360f

    // Base dark surface saturation ~12-22% (or 5-8% for monochrome covers)
    val baseSurfSat = if (isAchromatic) {
        0.06f
    } else {
        (0.12f + rawSat * 0.10f).coerceIn(0.12f, 0.22f)
    }

    // Background & surface lightness ~7.5% (strictly within 6-9%)
    val background = hslColor(primaryHue, baseSurfSat, 0.074f)
    val surface = hslColor(primaryHue, baseSurfSat, 0.076f)

    // Stepped dark tinted elevation containers
    val surfaceContainerLowest = hslColor(primaryHue, (baseSurfSat * 0.85f).coerceIn(0.05f, 0.18f), 0.055f)
    val surfaceContainerLow = hslColor(primaryHue, baseSurfSat, 0.102f)
    val surfaceContainer = hslColor(primaryHue, (baseSurfSat * 1.06f).coerceIn(0.06f, 0.23f), 0.128f)
    val surfaceContainerHigh = hslColor(primaryHue, (baseSurfSat * 1.12f).coerceIn(0.07f, 0.25f), 0.160f)
    val surfaceContainerHighest = hslColor(primaryHue, (baseSurfSat * 1.18f).coerceIn(0.08f, 0.26f), 0.195f)
    val surfaceVariant = hslColor(secondaryHue, (baseSurfSat * 1.15f).coerceIn(0.08f, 0.25f), 0.175f)

    // Tasteful pastel primary & rich tonal primaryContainer
    val primarySat = if (isAchromatic) 0.18f else (seedHsl[1] * 0.82f).coerceIn(0.42f, 0.72f)
    val primary = hslColor(primaryHue, primarySat, 0.77f)
    val onPrimary = contrastOn(
        background = primary,
        darkTone = hslColor(primaryHue, (primarySat * 0.65f).coerceIn(0.15f, 0.45f), 0.11f),
        lightTone = hslColor(primaryHue, 0.20f, 0.96f)
    )

    val primaryContainerSat = if (isAchromatic) 0.14f else (seedHsl[1] * 0.65f).coerceIn(0.28f, 0.50f)
    val primaryContainer = hslColor(primaryHue, primaryContainerSat, 0.24f)
    val onPrimaryContainer = contrastOn(
        background = primaryContainer,
        darkTone = hslColor(primaryHue, 0.30f, 0.10f),
        lightTone = hslColor(primaryHue, (primarySat * 0.95f).coerceIn(0.22f, 0.76f), 0.90f)
    )

    // Soft tinted secondary & secondaryContainer for nav pills and active chips
    val secondarySat = if (isAchromatic) 0.12f else (secHsl[1] * 0.58f).coerceIn(0.24f, 0.44f)
    val secondary = hslColor(secondaryHue, secondarySat, 0.74f)
    val onSecondary = contrastOn(
        background = secondary,
        darkTone = hslColor(secondaryHue, 0.25f, 0.12f),
        lightTone = hslColor(secondaryHue, 0.15f, 0.95f)
    )

    val secondaryContainerSat = if (isAchromatic) 0.10f else (secHsl[1] * 0.52f).coerceIn(0.20f, 0.38f)
    val secondaryContainer = hslColor(secondaryHue, secondaryContainerSat, 0.22f)
    val onSecondaryContainer = contrastOn(
        background = secondaryContainer,
        darkTone = hslColor(secondaryHue, 0.25f, 0.11f),
        lightTone = hslColor(secondaryHue, (secondarySat * 1.1f).coerceIn(0.18f, 0.56f), 0.89f)
    )

    val tertiarySat = if (isAchromatic) 0.14f else (primarySat * 0.75f).coerceIn(0.28f, 0.55f)
    val tertiary = hslColor(tertiaryHue, tertiarySat, 0.76f)
    val onTertiary = contrastOn(
        background = tertiary,
        darkTone = hslColor(tertiaryHue, 0.28f, 0.12f),
        lightTone = hslColor(tertiaryHue, 0.15f, 0.95f)
    )
    val tertiaryContainer = hslColor(tertiaryHue, (tertiarySat * 0.75f).coerceIn(0.14f, 0.42f), 0.23f)
    val onTertiaryContainer = contrastOn(
        background = tertiaryContainer,
        darkTone = hslColor(tertiaryHue, 0.25f, 0.11f),
        lightTone = hslColor(tertiaryHue, tertiarySat, 0.90f)
    )

    val onBackground = hslColor(primaryHue, if (isAchromatic) 0.05f else 0.14f, 0.94f)
    val onSurface = onBackground
    val onSurfaceVariant = hslColor(secondaryHue, if (isAchromatic) 0.06f else 0.13f, 0.71f)
    val outline = hslColor(secondaryHue, if (isAchromatic) 0.07f else 0.16f, 0.29f)
    val outlineVariant = hslColor(secondaryHue, if (isAchromatic) 0.06f else 0.14f, 0.21f)

    val dominantSwatch = dominantRgb?.let { clampSwatchForAmbient(it) } ?: primaryContainer
    val vibrantSwatch = vibrantRgb?.let { clampSwatchForAmbient(it) } ?: primary
    val mutedSwatch = mutedRgb?.let { clampSwatchForAmbient(it) } ?: secondaryContainer

    return AlbumTonalPalette(
        background = background,
        onBackground = onBackground,
        surface = surface,
        onSurface = onSurface,
        surfaceVariant = surfaceVariant,
        onSurfaceVariant = onSurfaceVariant,
        surfaceContainerLowest = surfaceContainerLowest,
        surfaceContainerLow = surfaceContainerLow,
        surfaceContainer = surfaceContainer,
        surfaceContainerHigh = surfaceContainerHigh,
        surfaceContainerHighest = surfaceContainerHighest,
        primary = primary,
        onPrimary = onPrimary,
        primaryContainer = primaryContainer,
        onPrimaryContainer = onPrimaryContainer,
        secondary = secondary,
        onSecondary = onSecondary,
        secondaryContainer = secondaryContainer,
        onSecondaryContainer = onSecondaryContainer,
        tertiary = tertiary,
        onTertiary = onTertiary,
        tertiaryContainer = tertiaryContainer,
        onTertiaryContainer = onTertiaryContainer,
        outline = outline,
        outlineVariant = outlineVariant,
        dominantSwatch = dominantSwatch,
        vibrantSwatch = vibrantSwatch,
        mutedSwatch = mutedSwatch
    )
}

private fun hslColor(hue: Float, saturation: Float, lightness: Float): Color {
    val hsl = floatArrayOf(
        ((hue % 360f) + 360f) % 360f,
        saturation.coerceIn(0f, 1f),
        lightness.coerceIn(0f, 1f)
    )
    return Color(ColorUtils.HSLToColor(hsl))
}

private fun contrastOn(background: Color, darkTone: Color, lightTone: Color): Color =
    if (background.luminance() > 0.36f) darkTone else lightTone

private fun blendHue(h1: Float, h2: Float, fraction: Float): Float {
    var diff = ((h2 - h1 + 540f) % 360f) - 180f
    // Avoid muddy hue jumps across opposite sides of the wheel
    if (kotlin.math.abs(diff) > 75f) diff = diff.coerceIn(-45f, 45f)
    return ((h1 + diff * fraction) + 360f) % 360f
}

private fun clampSwatchForAmbient(rgb: Int): Color {
    val hsl = FloatArray(3)
    ColorUtils.colorToHSL(rgb, hsl)
    hsl[1] = hsl[1].coerceIn(0.12f, 0.58f)
    hsl[2] = hsl[2].coerceIn(0.28f, 0.56f)
    return Color(ColorUtils.HSLToColor(hsl))
}
