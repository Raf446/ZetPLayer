package com.raf446.zetplayer.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.raf446.zetplayer.data.model.MediaItemLocal
import com.raf446.zetplayer.theme.ZetColors

enum class MainTab { Library, Folders, Player }

@Composable
fun MiniPlayerAndNav(
    currentTrack: MediaItemLocal?,
    showMiniPlayer: Boolean,
    isPlaying: Boolean,
    selectedTab: MainTab,
    onTogglePlayPause: () -> Unit,
    onNext: () -> Unit,
    onLibrary: () -> Unit,
    onFolders: () -> Unit,
    onPlayer: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier.fillMaxWidth().background(ZetColors.Background)) {
        if (currentTrack != null && showMiniPlayer) {
            Surface(
                onClick = onPlayer,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
                shape = RoundedCornerShape(18.dp),
                color = ZetColors.Card,
                border = BorderStroke(1.dp, ZetColors.Border)
            ) {
                Row(
                    Modifier.fillMaxWidth().padding(start = 10.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    MediaThumbnail(currentTrack, size = 44.dp)
                    Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                        Text(
                            text = currentTrack.title,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = ZetColors.TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = currentTrack.artist ?: "Audio lokal",
                            style = MaterialTheme.typography.labelSmall,
                            color = ZetColors.TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    WaveformMark(isPlaying)
                    IconButton(onClick = onTogglePlayPause) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (isPlaying) "Jeda" else "Putar",
                            tint = ZetColors.Accent
                        )
                    }
                    IconButton(onClick = onNext, modifier = Modifier.size(38.dp)) {
                        Icon(
                            imageVector = Icons.Rounded.SkipNext,
                            contentDescription = "Berikutnya",
                            tint = ZetColors.TextPrimary
                        )
                    }
                }
            }
        }

        HorizontalDivider(thickness = 1.dp, color = ZetColors.Border)
        NavigationBar(
            modifier = Modifier.fillMaxWidth().height(64.dp),
            containerColor = ZetColors.Background,
            tonalElevation = 0.dp
        ) {
            NavigationBarItem(
                selected = selectedTab == MainTab.Library,
                onClick = onLibrary,
                icon = { Icon(Icons.Rounded.LibraryMusic, contentDescription = null, modifier = Modifier.size(20.dp)) },
                label = { Text("Pustaka") },
                colors = matteNavColors()
            )
            NavigationBarItem(
                selected = selectedTab == MainTab.Folders,
                onClick = onFolders,
                icon = { Icon(Icons.Rounded.FolderOpen, contentDescription = null, modifier = Modifier.size(20.dp)) },
                label = { Text("Folder") },
                colors = matteNavColors()
            )
            NavigationBarItem(
                selected = selectedTab == MainTab.Player,
                onClick = onPlayer,
                icon = {
                    Icon(
                        imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                },
                label = { Text("Putar") },
                colors = matteNavColors()
            )
        }
    }
}

@Composable
private fun matteNavColors() = NavigationBarItemDefaults.colors(
    selectedIconColor = ZetColors.Accent,
    selectedTextColor = ZetColors.Accent,
    indicatorColor = ZetColors.Elevated,
    unselectedIconColor = ZetColors.TextSecondary,
    unselectedTextColor = ZetColors.TextSecondary
)

@Composable
private fun WaveformMark(active: Boolean) {
    val bars = if (active) listOf(8.dp, 15.dp, 10.dp, 18.dp, 7.dp) else listOf(7.dp, 9.dp, 8.dp, 10.dp, 7.dp)
    Row(
        Modifier.padding(horizontal = 4.dp).height(20.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        bars.forEach { height ->
            Box(
                Modifier.size(width = 2.dp, height = height)
                    .clip(CircleShape)
                    .background(if (active) ZetColors.Accent else ZetColors.TextSecondary.copy(alpha = 0.45f))
            )
        }
    }
}
