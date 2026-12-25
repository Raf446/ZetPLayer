package com.raf446.zetplayer.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.raf446.zetplayer.data.model.MediaItemLocal
import com.raf446.zetplayer.theme.DynamicAlbumColors

enum class MainTab { Library, Folders, Player }

@Composable
fun MiniPlayerAndNav(
    currentTrack: MediaItemLocal?,
    isPlaying: Boolean,
    selectedTab: MainTab,
    accent: DynamicAlbumColors,
    onTogglePlayPause: () -> Unit,
    onNext: () -> Unit,
    onLibrary: () -> Unit,
    onFolders: () -> Unit,
    onPlayer: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier.fillMaxWidth()) {
        if (currentTrack != null) {
            Surface(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
                shape = RoundedCornerShape(25.dp),
                color = Color(0xE91A1F28),
                border = BorderStroke(1.dp, accent.accent.copy(alpha = 0.26f)),
                shadowElevation = 12.dp
            ) {
                Row(
                    Modifier.fillMaxWidth().padding(start = 9.dp, end = 5.dp, top = 7.dp, bottom = 7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    MediaThumbnail(currentTrack, size = 43.dp)
                    Column(Modifier.weight(1f).padding(horizontal = 10.dp)) {
                        Text(currentTrack.title, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold,
                            maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(currentTrack.artist ?: if (currentTrack.isVideo) "Video lokal" else "Audio lokal",
                            style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    WaveformMark(accent.accent, isPlaying)
                    IconButton(onClick = onTogglePlayPause) {
                        Icon(if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (isPlaying) "Jeda" else "Putar", tint = accent.accent)
                    }
                    IconButton(onClick = onNext, modifier = Modifier.size(38.dp)) {
                        Icon(Icons.Rounded.SkipNext, contentDescription = "Berikutnya", tint = MaterialTheme.colorScheme.onSurface)
                    }
                }
            }
        }

        NavigationBar(
            modifier = Modifier.fillMaxWidth().height(64.dp),
            containerColor = Color(0xF20E1116),
            tonalElevation = 0.dp
        ) {
            NavigationBarItem(
                selected = selectedTab == MainTab.Library,
                onClick = onLibrary,
                icon = { Icon(Icons.Rounded.LibraryMusic, contentDescription = null, modifier = Modifier.size(20.dp)) },
                label = { Text("Pustaka") },
                colors = navColors(accent)
            )
            NavigationBarItem(
                selected = selectedTab == MainTab.Folders,
                onClick = onFolders,
                icon = { Icon(Icons.Rounded.FolderOpen, contentDescription = null, modifier = Modifier.size(20.dp)) },
                label = { Text("Folder") },
                colors = navColors(accent)
            )
            NavigationBarItem(
                selected = selectedTab == MainTab.Player,
                onClick = onPlayer,
                icon = { Icon(if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = null, modifier = Modifier.size(20.dp)) },
                label = { Text("Putar") },
                colors = navColors(accent)
            )
        }
    }
}

@Composable
private fun navColors(accent: DynamicAlbumColors) = NavigationBarItemDefaults.colors(
    selectedIconColor = accent.accent,
    selectedTextColor = accent.accent,
    indicatorColor = accent.accent.copy(alpha = 0.14f),
    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
)

@Composable
private fun WaveformMark(color: Color, active: Boolean) {
    val bars = if (active) listOf(8.dp, 15.dp, 10.dp, 18.dp, 7.dp) else listOf(7.dp, 9.dp, 8.dp, 10.dp, 7.dp)
    Row(
        Modifier.padding(horizontal = 4.dp).height(20.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        bars.forEachIndexed { index, height ->
            Box(
                Modifier.size(width = 2.dp, height = height)
                    .clip(CircleShape)
                    .background(color.copy(alpha = if (active) 0.86f else 0.42f))
            )
        }
    }
}
