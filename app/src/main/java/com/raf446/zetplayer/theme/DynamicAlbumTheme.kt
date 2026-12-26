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
import androidx.compose.material3.lightColorScheme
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
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import androidx.palette.graphics.Palette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.util.Collections

private const val THEME_TRANSITION_MS = 550
private val Context.uiThemeDataStore by preferencesDataStore(name = "zetplayer_ui_theme")
private val KEY_THEME_MODE = stringPreferencesKey("theme_mode")

enum class ZetThemeMode(val storageKey: String, val label: String) {
    CoverGradientDark("dark", "Gradien Sampul Gelap"),
    AmoledBlack("amoled", "Hitam Pekat AMOLED"),
    CoverTonalLight("light", "Tonal Sampul Terang");

    fun next(): ZetThemeMode = when (this) {
        CoverGradientDark -> AmoledBlack
        AmoledBlack -> CoverTonalLight
        CoverTonalLight -> CoverGradientDark
    }

    companion object {
        fun fromKey(key: String?): ZetThemeMode =
            entries.firstOrNull { it.storageKey == key } ?: CoverGradientDark
    }
}

fun observeThemeMode(context: Context): Flow<ZetThemeMode> =
    context.uiThemeDataStore.data.map { prefs -> ZetThemeMode.fromKey(prefs[KEY_THEME_MODE]) }

suspend fun saveThemeMode(context: Context, mode: ZetThemeMode) {
    context.uiThemeDataStore.edit { prefs ->
        prefs[KEY_THEME_MODE] = mode.storageKey
    }
}

@Stable
data class DynamicAlbumColors(
    val accent: Color,
    val onAccent: Color,
    val dominant: Color,
    val vibrant: Color,
    val muted: Color,
    val ambientGlow: Color,
    val coverGradTop: Color,
    val coverGradMid: Color,
    val coverGradDeep: Color,
    val appTopWash: Color,
    val miniGradStart: Color,
    val miniGradEnd: Color,
    val playerSnippetText: Color,
    val playerSnippetAccent: Color,
    val playerLyricsDim: Color,
    val isLightTheme: Boolean
)

@Stable
internal data class ExtractedCoverSeed(
    val primaryHue: Float,
    val secondaryHue: Float,
    val rawSat: Float,
    val isAchromatic: Boolean,
    val darkPalette: AlbumTonalPalette,
    val lightPalette: AlbumTonalPalette,
    val coverGradTopDark: Color,
    val coverGradMidDark: Color,
    val coverGradDeepDark: Color,
    val playerSnippetText: Color,
    val playerSnippetAccent: Color,
    val playerLyricsDim: Color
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
    val mutedSwatch: Color,
    val appTopWash: Color,
    val miniGradStart: Color,
    val miniGradEnd: Color
)

/** Warm charcoal & taupe fallback seed used when no track or embedded album art is present. */
internal val WarmNeutralFallbackSeed: ExtractedCoverSeed = buildSeedFromHues(
    primaryHue = 28f,
    secondaryHue = 24f,
    seedSat = 0.36f,
    secSat = 0.24f,
    isAchromatic = false
)

internal val WarmNeutralFallbackPalette: AlbumTonalPalette
    get() = WarmNeutralFallbackSeed.darkPalette

private val artworkCache = object : LruCache<String, Bitmap>(32) {}
private val coverSeedCache = object : LruCache<String, ExtractedCoverSeed>(44) {}
private val missingArtworkUris = Collections.synchronizedSet(mutableSetOf<String>())

@Composable
fun DynamicAlbumTheme(
    mediaUri: Uri?,
    themeMode: ZetThemeMode = ZetThemeMode.CoverGradientDark,
    content: @Composable (DynamicAlbumColors) -> Unit
) {
    val context = LocalContext.current
    val initialSeed = remember(mediaUri) {
        mediaUri?.toString()?.let { coverSeedCache.get(it) } ?: WarmNeutralFallbackSeed
    }
    var targetSeed by remember { mutableStateOf(initialSeed) }

    LaunchedEffect(mediaUri) {
        if (mediaUri == null) {
            targetSeed = WarmNeutralFallbackSeed
            return@LaunchedEffect
        }
        val key = mediaUri.toString()
        val cached = coverSeedCache.get(key)
        if (cached != null) {
            targetSeed = cached
            return@LaunchedEffect
        }
        val bitmap = withContext(Dispatchers.IO) {
            extractArtworkBitmap(context, mediaUri, maxDimension = 192)
        }
        val resolved = if (bitmap == null) {
            WarmNeutralFallbackSeed
        } else {
            withContext(Dispatchers.Default) {
                runCatching { buildDynamicCoverSeed(bitmap) }
                    .getOrDefault(WarmNeutralFallbackSeed)
                    .also { coverSeedCache.put(key, it) }
            }
        }
        targetSeed = resolved
    }

    val targetPalette = remember(targetSeed, themeMode) {
        when (themeMode) {
            ZetThemeMode.CoverGradientDark -> targetSeed.darkPalette
            ZetThemeMode.CoverTonalLight -> targetSeed.lightPalette
            ZetThemeMode.AmoledBlack -> targetSeed.darkPalette.copy(
                background = Color(0xFF000000),
                surface = Color(0xFF050507),
                surfaceContainerLowest = Color(0xFF000000),
                surfaceContainerLow = Color(0xFF0D0D11),
                surfaceContainer = Color(0xFF131318),
                surfaceContainerHigh = Color(0xFF1B1B22),
                miniGradEnd = Color(0xFF09090C)
            )
        }
    }

    val targetCoverGradTop = targetSeed.coverGradTopDark
    val targetCoverGradMid = if (themeMode == ZetThemeMode.AmoledBlack) Color(0xFF141418) else targetSeed.coverGradMidDark
    val targetCoverGradDeep = if (themeMode == ZetThemeMode.AmoledBlack) Color(0xFF000000) else targetSeed.coverGradDeepDark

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
    val coverGradTop by animateThemeColor(targetCoverGradTop, "coverGradTop")
    val coverGradMid by animateThemeColor(targetCoverGradMid, "coverGradMid")
    val coverGradDeep by animateThemeColor(targetCoverGradDeep, "coverGradDeep")
    val appTopWash by animateThemeColor(targetPalette.appTopWash, "appTopWash")
    val miniGradStart by animateThemeColor(targetPalette.miniGradStart, "miniGradStart")
    val miniGradEnd by animateThemeColor(targetPalette.miniGradEnd, "miniGradEnd")
    val playerSnippetText by animateThemeColor(targetSeed.playerSnippetText, "playerSnippetText")
    val playerSnippetAccent by animateThemeColor(targetSeed.playerSnippetAccent, "playerSnippetAccent")
    val playerLyricsDim by animateThemeColor(targetSeed.playerLyricsDim, "playerLyricsDim")

    val isLight = themeMode == ZetThemeMode.CoverTonalLight

    val colorScheme: ColorScheme = remember(
        isLight,
        background, onBackground, surface, onSurface, surfaceVariant, onSurfaceVariant,
        surfaceContainerLowest, surfaceContainerLow, surfaceContainer, surfaceContainerHigh, surfaceContainerHighest,
        primary, onPrimary, primaryContainer, onPrimaryContainer,
        secondary, onSecondary, secondaryContainer, onSecondaryContainer,
        tertiary, onTertiary, tertiaryContainer, onTertiaryContainer,
        outline, outlineVariant
    ) {
        if (isLight) {
            lightColorScheme(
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
        } else {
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
    }

    val albumColors = remember(
        primary, onPrimary, dominant, vibrant, muted,
        coverGradTop, coverGradMid, coverGradDeep,
        appTopWash, miniGradStart, miniGradEnd,
        playerSnippetText, playerSnippetAccent, playerLyricsDim, isLight
    ) {
        DynamicAlbumColors(
            accent = primary,
            onAccent = onPrimary,
            dominant = dominant,
            vibrant = vibrant,
            muted = muted,
            ambientGlow = vibrant,
            coverGradTop = coverGradTop,
            coverGradMid = coverGradMid,
            coverGradDeep = coverGradDeep,
            appTopWash = appTopWash,
            miniGradStart = miniGradStart,
            miniGradEnd = miniGradEnd,
            playerSnippetText = playerSnippetText,
            playerSnippetAccent = playerSnippetAccent,
            playerLyricsDim = playerLyricsDim,
            isLightTheme = isLight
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

/** Extracts cohesive dark surface & accent colors for locked Glance widgets. */
suspend fun resolveWidgetAlbumColors(context: Context, uri: Uri?): Pair<Int, Int> {
    if (uri == null) {
        return WarmNeutralFallbackPalette.surfaceContainerHigh.toArgb() to WarmNeutralFallbackPalette.primary.toArgb()
    }
    val key = uri.toString()
    coverSeedCache.get(key)?.let { cached ->
        return cached.darkPalette.surfaceContainerHigh.toArgb() to cached.darkPalette.primary.toArgb()
    }
    val bitmap = withContext(Dispatchers.IO) { extractArtworkBitmap(context, uri, maxDimension = 192) }
        ?: return WarmNeutralFallbackPalette.surfaceContainerHigh.toArgb() to WarmNeutralFallbackPalette.primary.toArgb()

    val generated = withContext(Dispatchers.Default) {
        runCatching { buildDynamicCoverSeed(bitmap) }
            .getOrDefault(WarmNeutralFallbackSeed)
            .also { coverSeedCache.put(key, it) }
    }
    return generated.darkPalette.surfaceContainerHigh.toArgb() to generated.darkPalette.primary.toArgb()
}

internal fun buildDynamicCoverSeed(bitmap: Bitmap): ExtractedCoverSeed {
    val palette = Palette.from(bitmap).maximumColorCount(24).generate()

    // Also sample lower half of cover so full-bleed bottom melt seamlessly matches the cover's lower hues
    val bottomPalette = runCatching {
        Palette.from(bitmap)
            .setRegion(0, (bitmap.height * 0.52f).toInt(), bitmap.width, bitmap.height)
            .maximumColorCount(16)
            .generate()
    }.getOrNull()

    val dominantRgb = palette.dominantSwatch?.rgb
    val vibrantRgb = palette.vibrantSwatch?.rgb
        ?: palette.lightVibrantSwatch?.rgb
        ?: palette.darkVibrantSwatch?.rgb
    val mutedRgb = palette.mutedSwatch?.rgb
        ?: palette.darkMutedSwatch?.rgb
        ?: palette.lightMutedSwatch?.rgb
    val bottomDominantRgb = bottomPalette?.dominantSwatch?.rgb
        ?: bottomPalette?.darkVibrantSwatch?.rgb
        ?: bottomPalette?.darkMutedSwatch?.rgb

    val seedRgb = vibrantRgb ?: dominantRgb ?: mutedRgb ?: return WarmNeutralFallbackSeed
    val secondarySeedRgb = bottomDominantRgb ?: mutedRgb ?: dominantRgb ?: seedRgb

    val seedHsl = FloatArray(3)
    ColorUtils.colorToHSL(seedRgb, seedHsl)
    val secHsl = FloatArray(3)
    ColorUtils.colorToHSL(secondarySeedRgb, secHsl)

    val rawSat = maxOf(seedHsl[1], secHsl[1])
    val isAchromatic = rawSat < 0.08f
    val primaryHue = if (isAchromatic) 240f else seedHsl[0]
    val secondaryHue = if (isAchromatic) 240f else blendHue(primaryHue, secHsl[0], 0.42f)

    return buildSeedFromHues(
        primaryHue = primaryHue,
        secondaryHue = secondaryHue,
        seedSat = seedHsl[1],
        secSat = secHsl[1],
        isAchromatic = isAchromatic,
        dominantRgb = dominantRgb,
        vibrantRgb = vibrantRgb,
        mutedRgb = mutedRgb
    )
}

private fun buildSeedFromHues(
    primaryHue: Float,
    secondaryHue: Float,
    seedSat: Float,
    secSat: Float,
    isAchromatic: Boolean,
    dominantRgb: Int? = null,
    vibrantRgb: Int? = null,
    mutedRgb: Int? = null
): ExtractedCoverSeed {
    val rawSat = maxOf(seedSat, secSat)
    val tertiaryHue = (primaryHue + 28f) % 360f

    // 1. DARK COVER-GRADIENT PALETTE
    val darkSurfSat = if (isAchromatic) 0.06f else (0.14f + rawSat * 0.14f).coerceIn(0.14f, 0.28f)
    val darkBg = hslColor(primaryHue, darkSurfSat, 0.065f)
    val darkSurface = hslColor(primaryHue, darkSurfSat, 0.072f)
    val darkLowest = hslColor(primaryHue, (darkSurfSat * 0.85f).coerceIn(0.05f, 0.22f), 0.048f)
    val darkLow = hslColor(primaryHue, darkSurfSat, 0.100f)
    val darkContainer = hslColor(primaryHue, (darkSurfSat * 1.08f).coerceIn(0.06f, 0.30f), 0.128f)
    val darkHigh = hslColor(primaryHue, (darkSurfSat * 1.15f).coerceIn(0.07f, 0.32f), 0.162f)
    val darkHighest = hslColor(primaryHue, (darkSurfSat * 1.22f).coerceIn(0.08f, 0.35f), 0.205f)
    val darkVariant = hslColor(secondaryHue, (darkSurfSat * 1.15f).coerceIn(0.08f, 0.30f), 0.175f)

    val darkPrimarySat = if (isAchromatic) 0.14f else (seedSat * 0.86f).coerceIn(0.46f, 0.78f)
    val darkPrimary = hslColor(primaryHue, darkPrimarySat, 0.80f)
    val darkOnPrimary = contrastOn(
        background = darkPrimary,
        darkTone = hslColor(primaryHue, (darkPrimarySat * 0.70f).coerceIn(0.12f, 0.48f), 0.10f),
        lightTone = hslColor(primaryHue, 0.18f, 0.96f)
    )
    val darkPrimaryContainerSat = if (isAchromatic) 0.12f else (seedSat * 0.68f).coerceIn(0.32f, 0.56f)
    val darkPrimaryContainer = hslColor(primaryHue, darkPrimaryContainerSat, 0.24f)
    val darkOnPrimaryContainer = hslColor(primaryHue, (darkPrimarySat * 0.95f).coerceIn(0.18f, 0.82f), 0.92f)

    val darkSecondarySat = if (isAchromatic) 0.10f else (secSat * 0.60f).coerceIn(0.26f, 0.48f)
    val darkSecondary = hslColor(secondaryHue, darkSecondarySat, 0.76f)
    val darkOnSecondary = hslColor(secondaryHue, 0.24f, 0.11f)
    val darkSecondaryContainer = hslColor(secondaryHue, (darkSecondarySat * 0.85f).coerceIn(0.10f, 0.42f), 0.21f)
    val darkOnSecondaryContainer = hslColor(secondaryHue, (darkSecondarySat * 1.05f).coerceIn(0.14f, 0.62f), 0.91f)

    val darkTertiarySat = if (isAchromatic) 0.12f else (darkPrimarySat * 0.75f).coerceIn(0.28f, 0.56f)
    val darkTertiary = hslColor(tertiaryHue, darkTertiarySat, 0.78f)
    val darkOnTertiary = hslColor(tertiaryHue, 0.26f, 0.11f)
    val darkTertiaryContainer = hslColor(tertiaryHue, (darkTertiarySat * 0.75f).coerceIn(0.12f, 0.44f), 0.22f)
    val darkOnTertiaryContainer = hslColor(tertiaryHue, darkTertiarySat, 0.91f)

    val darkOnBg = hslColor(primaryHue, if (isAchromatic) 0.05f else 0.16f, 0.95f)
    val darkOnSurfaceVariant = hslColor(secondaryHue, if (isAchromatic) 0.06f else 0.18f, 0.78f)
    val darkOutline = hslColor(secondaryHue, if (isAchromatic) 0.07f else 0.20f, 0.34f)
    val darkOutlineVariant = hslColor(secondaryHue, if (isAchromatic) 0.06f else 0.16f, 0.23f)

    val darkAppTopWash = hslColor(primaryHue, if (isAchromatic) 0.10f else (darkPrimarySat * 0.85f).coerceIn(0.35f, 0.68f), 0.32f)
        .copy(alpha = 0.34f)
    val darkMiniStart = hslColor(primaryHue, if (isAchromatic) 0.10f else (darkPrimaryContainerSat * 1.05f).coerceIn(0.28f, 0.54f), 0.19f)
    val darkMiniEnd = hslColor(secondaryHue, if (isAchromatic) 0.08f else (darkSurfSat * 1.25f).coerceIn(0.18f, 0.38f), 0.11f)

    val dominantSwatch = dominantRgb?.let { clampSwatchForAmbient(it) } ?: darkPrimaryContainer
    val vibrantSwatch = vibrantRgb?.let { clampSwatchForAmbient(it) } ?: darkPrimary
    val mutedSwatch = mutedRgb?.let { clampSwatchForAmbient(it) } ?: darkSecondaryContainer

    val darkPalette = AlbumTonalPalette(
        background = darkBg,
        onBackground = darkOnBg,
        surface = darkSurface,
        onSurface = darkOnBg,
        surfaceVariant = darkVariant,
        onSurfaceVariant = darkOnSurfaceVariant,
        surfaceContainerLowest = darkLowest,
        surfaceContainerLow = darkLow,
        surfaceContainer = darkContainer,
        surfaceContainerHigh = darkHigh,
        surfaceContainerHighest = darkHighest,
        primary = darkPrimary,
        onPrimary = darkOnPrimary,
        primaryContainer = darkPrimaryContainer,
        onPrimaryContainer = darkOnPrimaryContainer,
        secondary = darkSecondary,
        onSecondary = darkOnSecondary,
        secondaryContainer = darkSecondaryContainer,
        onSecondaryContainer = darkOnSecondaryContainer,
        tertiary = darkTertiary,
        onTertiary = darkOnTertiary,
        tertiaryContainer = darkTertiaryContainer,
        onTertiaryContainer = darkOnTertiaryContainer,
        outline = darkOutline,
        outlineVariant = darkOutlineVariant,
        dominantSwatch = dominantSwatch,
        vibrantSwatch = vibrantSwatch,
        mutedSwatch = mutedSwatch,
        appTopWash = darkAppTopWash,
        miniGradStart = darkMiniStart,
        miniGradEnd = darkMiniEnd
    )

    // 2. LIGHT COVER-TONAL PALETTE (WCAG AA contrast >= 7:1 primary text, >= 4.8:1 secondary text)
    val lightSurfSat = if (isAchromatic) 0.06f else (0.22f + rawSat * 0.20f).coerceIn(0.20f, 0.42f)
    val lightBg = hslColor(primaryHue, lightSurfSat, 0.975f)
    val lightSurface = hslColor(primaryHue, lightSurfSat, 0.955f)
    val lightLowest = Color(0xFFFFFFFF)
    val lightLow = hslColor(primaryHue, lightSurfSat, 0.930f)
    val lightContainer = hslColor(primaryHue, lightSurfSat, 0.900f)
    val lightHigh = hslColor(primaryHue, lightSurfSat, 0.865f)
    val lightHighest = hslColor(primaryHue, lightSurfSat, 0.820f)
    val lightVariant = hslColor(secondaryHue, lightSurfSat, 0.880f)

    val lightPrimarySat = if (isAchromatic) 0.12f else (seedSat * 0.82f).coerceIn(0.45f, 0.74f)
    val lightPrimary = hslColor(primaryHue, lightPrimarySat, 0.28f)
    val lightOnPrimary = Color(0xFFFFFFFF)
    val lightPrimaryContainer = hslColor(primaryHue, (lightPrimarySat * 0.90f).coerceIn(0.16f, 0.72f), 0.86f)
    val lightOnPrimaryContainer = hslColor(primaryHue, lightPrimarySat, 0.12f)

    val lightSecondary = hslColor(secondaryHue, (lightPrimarySat * 0.75f).coerceIn(0.12f, 0.56f), 0.32f)
    val lightSecondaryContainer = hslColor(secondaryHue, (lightPrimarySat * 0.80f).coerceIn(0.14f, 0.62f), 0.84f)
    val lightOnSecondaryContainer = hslColor(secondaryHue, lightPrimarySat, 0.13f)

    val lightTertiary = hslColor(tertiaryHue, (lightPrimarySat * 0.75f).coerceIn(0.12f, 0.56f), 0.30f)
    val lightTertiaryContainer = hslColor(tertiaryHue, (lightPrimarySat * 0.80f).coerceIn(0.14f, 0.62f), 0.86f)
    val lightOnTertiaryContainer = hslColor(tertiaryHue, lightPrimarySat, 0.13f)

    val lightOnBg = hslColor(primaryHue, if (isAchromatic) 0.08f else 0.38f, 0.09f)
    val lightOnSurfaceVariant = hslColor(secondaryHue, if (isAchromatic) 0.08f else 0.28f, 0.27f)
    val lightOutline = hslColor(secondaryHue, if (isAchromatic) 0.08f else 0.28f, 0.58f)
    val lightOutlineVariant = hslColor(secondaryHue, if (isAchromatic) 0.06f else 0.24f, 0.76f)

    val lightAppTopWash = hslColor(primaryHue, if (isAchromatic) 0.10f else (lightPrimarySat * 0.85f).coerceIn(0.32f, 0.66f), 0.60f)
        .copy(alpha = 0.22f)
    val lightMiniStart = hslColor(primaryHue, if (isAchromatic) 0.10f else (lightSurfSat * 1.15f).coerceIn(0.24f, 0.52f), 0.86f)
    val lightMiniEnd = hslColor(secondaryHue, lightSurfSat, 0.92f)

    val lightPalette = AlbumTonalPalette(
        background = lightBg,
        onBackground = lightOnBg,
        surface = lightSurface,
        onSurface = lightOnBg,
        surfaceVariant = lightVariant,
        onSurfaceVariant = lightOnSurfaceVariant,
        surfaceContainerLowest = lightLowest,
        surfaceContainerLow = lightLow,
        surfaceContainer = lightContainer,
        surfaceContainerHigh = lightHigh,
        surfaceContainerHighest = lightHighest,
        primary = lightPrimary,
        onPrimary = lightOnPrimary,
        primaryContainer = lightPrimaryContainer,
        onPrimaryContainer = lightOnPrimaryContainer,
        secondary = lightSecondary,
        onSecondary = Color(0xFFFFFFFF),
        secondaryContainer = lightSecondaryContainer,
        onSecondaryContainer = lightOnSecondaryContainer,
        tertiary = lightTertiary,
        onTertiary = Color(0xFFFFFFFF),
        tertiaryContainer = lightTertiaryContainer,
        onTertiaryContainer = lightOnTertiaryContainer,
        outline = lightOutline,
        outlineVariant = lightOutlineVariant,
        dominantSwatch = dominantSwatch,
        vibrantSwatch = vibrantSwatch,
        mutedSwatch = mutedSwatch,
        appTopWash = lightAppTopWash,
        miniGradStart = lightMiniStart,
        miniGradEnd = lightMiniEnd
    )

    // 3. FULL-BLEED PLAYER MELT GRADIENT TOKENS (Rich cover-derived dark melt for crisp white icons & vertical thumb)
    val gradSat = if (isAchromatic) 0.08f else (0.36f + rawSat * 0.34f).coerceIn(0.34f, 0.68f)
    val coverGradTopDark = hslColor(primaryHue, gradSat, 0.27f)
    val coverGradMidDark = hslColor(secondaryHue, (gradSat * 0.92f).coerceIn(0.07f, 0.62f), 0.15f)
    val coverGradDeepDark = hslColor(secondaryHue, (gradSat * 0.78f).coerceIn(0.05f, 0.48f), 0.055f)
    val playerSnippetText = hslColor(primaryHue, if (isAchromatic) 0.08f else 0.75f, 0.92f)
    val playerSnippetAccent = darkPrimary
    val playerLyricsDim = hslColor(secondaryHue, if (isAchromatic) 0.07f else 0.26f, 0.76f)

    return ExtractedCoverSeed(
        primaryHue = primaryHue,
        secondaryHue = secondaryHue,
        rawSat = rawSat,
        isAchromatic = isAchromatic,
        darkPalette = darkPalette,
        lightPalette = lightPalette,
        coverGradTopDark = coverGradTopDark,
        coverGradMidDark = coverGradMidDark,
        coverGradDeepDark = coverGradDeepDark,
        playerSnippetText = playerSnippetText,
        playerSnippetAccent = playerSnippetAccent,
        playerLyricsDim = playerLyricsDim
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
