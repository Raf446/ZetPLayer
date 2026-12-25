package com.raf446.zetplayer.ui.components

import android.graphics.Bitmap
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayArrow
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import com.raf446.zetplayer.data.model.MediaItemLocal
import com.raf446.zetplayer.theme.extractArtworkBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun MediaThumbnail(
    item: MediaItemLocal,
    modifier: Modifier = Modifier,
    size: Dp = 52.dp
) {
    val context = LocalContext.current
    var artwork by remember(item.uri, item.isVideo) { mutableStateOf<Bitmap?>(null) }

    LaunchedEffect(item.uri, item.isVideo) {
        artwork = if (item.isVideo) null else withContext(Dispatchers.IO) {
            runCatching { extractArtworkBitmap(context, item.uri, isVideo = false) }.getOrNull()
        }
    }

    val shape = RoundedCornerShape(14.dp)
    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(Color(0xFF202630))
            .border(1.dp, Color.White.copy(alpha = 0.07f), shape),
        contentAlignment = Alignment.Center
    ) {
        when {
            item.isVideo -> {
                Icon(Icons.Rounded.PlayArrow, null, tint = MaterialTheme.colorScheme.primary)
                AsyncImage(
                    model = ImageRequest.Builder(context).data(item.uri).build(),
                    contentDescription = null,
                    modifier = Modifier.matchParentSize(),
                    contentScale = ContentScale.Crop
                )
            }
            artwork != null -> Image(
                bitmap = artwork!!.asImageBitmap(),
                contentDescription = null,
                modifier = Modifier.matchParentSize(),
                contentScale = ContentScale.Crop
            )
            else -> Icon(
                imageVector = if (item.isVideo) Icons.Rounded.PlayArrow else Icons.Rounded.MusicNote,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.9f),
                modifier = Modifier.size(size * 0.38f)
            )
        }
    }
}
