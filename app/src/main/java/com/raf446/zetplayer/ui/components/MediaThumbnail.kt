package com.raf446.zetplayer.ui.components

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.raf446.zetplayer.data.model.MediaItemLocal
import com.raf446.zetplayer.theme.extractArtworkBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun MediaThumbnail(
    item: MediaItemLocal,
    modifier: Modifier = Modifier,
    size: Dp = 52.dp,
    shape: Shape? = null,
    showBorder: Boolean = true
) {
    val context = LocalContext.current
    val targetPx = if (size >= 180.dp) 768 else 256
    var artwork by remember(item.uri, targetPx) { mutableStateOf<Bitmap?>(null) }

    LaunchedEffect(item.uri, targetPx) {
        artwork = withContext(Dispatchers.IO) {
            extractArtworkBitmap(context, item.uri, maxDimension = targetPx)
        }
    }

    val resolvedShape = shape ?: RoundedCornerShape(if (size >= 180.dp) 24.dp else 14.dp)
    val scheme = MaterialTheme.colorScheme

    Box(
        modifier = modifier
            .size(size)
            .clip(resolvedShape)
            .background(scheme.surfaceContainerHigh)
            .then(
                if (showBorder) Modifier.border(1.dp, scheme.outlineVariant.copy(alpha = 0.65f), resolvedShape)
                else Modifier
            ),
        contentAlignment = Alignment.Center
    ) {
        val bitmap = artwork
        if (bitmap != null && !bitmap.isRecycled) {
            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = null,
                modifier = Modifier.matchParentSize(),
                contentScale = ContentScale.Crop
            )
        } else {
            Icon(
                imageVector = Icons.Rounded.MusicNote,
                contentDescription = null,
                tint = scheme.primary.copy(alpha = 0.9f),
                modifier = Modifier.size(size * 0.38f)
            )
        }
    }
}
