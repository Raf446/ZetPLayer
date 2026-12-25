package com.raf446.zetplayer.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.DraggableState
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.raf446.zetplayer.data.model.MediaItemLocal

enum class MainTab { Library, Folders }

@Composable
fun MiniPlayerBar(
    currentTrack: MediaItemLocal,
    positionMs: Long,
    durationMs: Long,
    isPlaying: Boolean,
    expansionProgress: Float,
    dragState: DraggableState,
    onDragStopped: (Float) -> Unit,
    onExpand: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    val miniAlpha = (1f - expansionProgress * 2.8f).coerceIn(0f, 1f)
    if (miniAlpha <= 0.001f) return

    val trackProgress = if (durationMs > 0L) (positionMs.toFloat() / durationMs).coerceIn(0f, 1f) else 0f

    Surface(
        onClick = onExpand,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .graphicsLayer {
                alpha = miniAlpha
                translationY = -expansionProgress * 36.dp.toPx()
            }
            .draggable(
                state = dragState,
                orientation = Orientation.Vertical,
                onDragStopped = { velocity -> onDragStopped(velocity) }
            ),
        shape = RoundedCornerShape(22.dp),
        color = scheme.surfaceContainerHigh,
        contentColor = scheme.onSurface,
        tonalElevation = 4.dp,
        shadowElevation = 8.dp,
        border = BorderStroke(1.dp, scheme.outlineVariant.copy(alpha = 0.65f))
    ) {
        Column(Modifier.fillMaxWidth()) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(start = 10.dp, end = 6.dp, top = 8.dp, bottom = 7.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                MediaThumbnail(currentTrack, size = 46.dp)
                Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                    Text(
                        text = currentTrack.title,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = scheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = currentTrack.artist ?: "Audio lokal",
                        style = MaterialTheme.typography.labelSmall,
                        color = scheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.width(4.dp))
                FilledTonalIconButton(
                    onClick = onTogglePlayPause,
                    modifier = Modifier.size(38.dp),
                    shape = RoundedCornerShape(13.dp),
                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                        containerColor = scheme.primaryContainer,
                        contentColor = scheme.onPrimaryContainer
                    )
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (isPlaying) "Jeda" else "Putar",
                        modifier = Modifier.size(21.dp)
                    )
                }
                IconButton(onClick = onNext, modifier = Modifier.size(38.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.SkipNext,
                        contentDescription = "Berikutnya",
                        tint = scheme.onSurface
                    )
                }
            }

            // Thin subtle progress hairline along bottom of floating mini-player
            Box(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .height(2.dp)
                    .clip(CircleShape)
                    .background(scheme.surfaceContainerHighest)
            ) {
                Box(
                    Modifier
                        .fillMaxWidth(trackProgress)
                        .height(2.dp)
                        .background(scheme.primary)
                )
            }
        }
    }
}

@Composable
fun ZetBottomNavigationBar(
    selectedTab: MainTab,
    expansionProgress: Float,
    onSelectTab: (MainTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    val navAlpha = (1f - expansionProgress * 2.2f).coerceIn(0f, 1f)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                alpha = navAlpha
                translationY = expansionProgress * 84.dp.toPx()
            }
            .background(scheme.surfaceContainer)
            .navigationBarsPadding()
    ) {
        HorizontalDivider(thickness = 1.dp, color = scheme.outlineVariant.copy(alpha = 0.5f))
        NavigationBar(
            modifier = Modifier.fillMaxWidth().height(64.dp),
            containerColor = scheme.surfaceContainer,
            contentColor = scheme.onSurface,
            tonalElevation = 0.dp
        ) {
            NavigationBarItem(
                selected = selectedTab == MainTab.Library,
                onClick = { onSelectTab(MainTab.Library) },
                enabled = expansionProgress < 0.25f,
                icon = { Icon(Icons.Rounded.LibraryMusic, contentDescription = null, modifier = Modifier.size(21.dp)) },
                label = { Text("Pustaka") },
                colors = dynamicNavColors()
            )
            NavigationBarItem(
                selected = selectedTab == MainTab.Folders,
                onClick = { onSelectTab(MainTab.Folders) },
                enabled = expansionProgress < 0.25f,
                icon = { Icon(Icons.Rounded.FolderOpen, contentDescription = null, modifier = Modifier.size(21.dp)) },
                label = { Text("Folder") },
                colors = dynamicNavColors()
            )
        }
    }
}

@Composable
private fun dynamicNavColors() = NavigationBarItemDefaults.colors(
    selectedIconColor = MaterialTheme.colorScheme.onSecondaryContainer,
    selectedTextColor = MaterialTheme.colorScheme.onSurface,
    indicatorColor = MaterialTheme.colorScheme.secondaryContainer,
    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
)
