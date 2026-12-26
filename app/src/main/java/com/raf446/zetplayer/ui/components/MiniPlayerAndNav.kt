package com.raf446.zetplayer.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.DraggableState
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.raf446.zetplayer.data.model.MediaItemLocal
import com.raf446.zetplayer.theme.DynamicAlbumColors

enum class MainTab { Library, Folders }

/**
 * Metrolist Expressive Capsule Mini-Player featuring Cover-Gradient Horizontal Surface,
 * Circular Artwork wrapped in a Circular Progress Ring Arc, and 3 Circular Tactile Controls.
 */
@Composable
fun MiniPlayerBar(
    currentTrack: MediaItemLocal,
    positionMs: Long,
    durationMs: Long,
    isPlaying: Boolean,
    expansionProgress: Float,
    accent: DynamicAlbumColors,
    dragState: DraggableState,
    onDragStopped: (Float) -> Unit,
    onExpand: () -> Unit,
    onPrevious: () -> Unit,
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
            .padding(horizontal = 12.dp)
            .height(66.dp)
            .graphicsLayer {
                alpha = miniAlpha
                translationY = -expansionProgress * 36.dp.toPx()
            }
            .draggable(
                state = dragState,
                orientation = Orientation.Vertical,
                onDragStopped = { velocity -> onDragStopped(velocity) }
            ),
        shape = CircleShape,
        color = scheme.surfaceContainerHigh,
        contentColor = scheme.onSurface,
        shadowElevation = 12.dp,
        border = BorderStroke(1.dp, scheme.outlineVariant.copy(alpha = 0.72f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(accent.miniGradStart, accent.miniGradEnd)
                    )
                )
                .padding(start = 8.dp, end = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Circular Thumbnail + SVG-style Circular Progress Ring
            Box(
                modifier = Modifier.size(52.dp),
                contentAlignment = Alignment.Center
            ) {
                val ringTrackColor = scheme.outlineVariant.copy(alpha = 0.65f)
                val ringActiveColor = scheme.primary
                Canvas(modifier = Modifier.size(50.dp)) {
                    val stroke = 2.8.dp.toPx()
                    drawArc(
                        color = ringTrackColor,
                        startAngle = -90f,
                        sweepAngle = 360f,
                        useCenter = false,
                        style = Stroke(width = stroke, cap = StrokeCap.Round)
                    )
                    if (trackProgress > 0.005f) {
                        drawArc(
                            color = ringActiveColor,
                            startAngle = -90f,
                            sweepAngle = 360f * trackProgress,
                            useCenter = false,
                            style = Stroke(width = stroke, cap = StrokeCap.Round)
                        )
                    }
                }
                MediaThumbnail(
                    item = currentTrack,
                    size = 41.dp,
                    shape = CircleShape,
                    showBorder = false
                )
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 10.dp)
            ) {
                Text(
                    text = currentTrack.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = scheme.onSurface,
                    maxLines = 1,
                    modifier = Modifier.basicMarquee()
                )
                Text(
                    text = currentTrack.artist ?: "Audio lokal",
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // 3 Circular Tactile Buttons (All 44x44dp minimum hit targets)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .clickable(role = Role.Button, onClick = onPrevious),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(scheme.surfaceContainerHighest.copy(alpha = 0.85f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SkipPrevious,
                            contentDescription = "Lagu sebelumnya",
                            tint = scheme.onSurface,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .clickable(role = Role.Button, onClick = onTogglePlayPause),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(scheme.primary),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (isPlaying) "Jeda" else "Putar",
                            tint = scheme.onPrimary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .clickable(role = Role.Button, onClick = onNext),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(scheme.surfaceContainerHighest.copy(alpha = 0.85f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SkipNext,
                            contentDescription = "Lagu berikutnya",
                            tint = scheme.onSurface,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Metrolist Floating Capsule Navigation Bar (Pustaka | Folder) + Detached Circular Search Button.
 */
@Composable
fun ZetBottomNavigationBar(
    selectedTab: MainTab,
    searchActive: Boolean,
    expansionProgress: Float,
    onSelectTab: (MainTab) -> Unit,
    onToggleSearch: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    val navAlpha = (1f - expansionProgress * 2.2f).coerceIn(0f, 1f)
    if (navAlpha <= 0.001f) return

    Row(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                alpha = navAlpha
                translationY = expansionProgress * 92.dp.toPx()
            }
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Floating Capsule Pill
        Surface(
            modifier = Modifier
                .wrapContentWidth()
                .height(60.dp),
            shape = CircleShape,
            color = scheme.surfaceContainerHigh,
            contentColor = scheme.onSurface,
            shadowElevation = 10.dp,
            border = BorderStroke(1.dp, scheme.outlineVariant.copy(alpha = 0.72f))
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FloatingCapsuleTabItem(
                    label = "Pustaka",
                    selected = selectedTab == MainTab.Library,
                    enabled = expansionProgress < 0.25f,
                    icon = Icons.Rounded.LibraryMusic,
                    onClick = { onSelectTab(MainTab.Library) }
                )
                FloatingCapsuleTabItem(
                    label = "Folder",
                    selected = selectedTab == MainTab.Folders,
                    enabled = expansionProgress < 0.25f,
                    icon = if (selectedTab == MainTab.Folders) Icons.Rounded.Folder else Icons.Rounded.FolderOpen,
                    onClick = { onSelectTab(MainTab.Folders) }
                )
            }
        }

        // Detached Circular Search FAB
        val searchContainer by animateColorAsState(
            targetValue = if (searchActive) scheme.primary else scheme.surfaceContainerHigh,
            animationSpec = tween(220),
            label = "searchFabContainer"
        )
        val searchContent by animateColorAsState(
            targetValue = if (searchActive) scheme.onPrimary else scheme.onSurface,
            animationSpec = tween(220),
            label = "searchFabContent"
        )

        Surface(
            onClick = onToggleSearch,
            enabled = expansionProgress < 0.25f,
            modifier = Modifier.size(60.dp),
            shape = CircleShape,
            color = searchContainer,
            contentColor = searchContent,
            shadowElevation = 10.dp,
            border = if (searchActive) null else BorderStroke(1.dp, scheme.outlineVariant.copy(alpha = 0.72f))
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = if (searchActive) Icons.Rounded.Close else Icons.Rounded.Search,
                    contentDescription = if (searchActive) "Tutup pencarian" else "Cari lagu atau folder",
                    modifier = Modifier.size(23.dp)
                )
            }
        }
    }
}

@Composable
private fun FloatingCapsuleTabItem(
    label: String,
    selected: Boolean,
    enabled: Boolean,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val bg by animateColorAsState(
        targetValue = if (selected) scheme.secondaryContainer else scheme.surfaceContainerHigh.copy(alpha = 0f),
        animationSpec = tween(220),
        label = "navPillBg"
    )
    val fg by animateColorAsState(
        targetValue = if (selected) scheme.onSecondaryContainer else scheme.onSurfaceVariant,
        animationSpec = tween(220),
        label = "navPillFg"
    )

    Row(
        modifier = Modifier
            .height(48.dp)
            .defaultMinSize(minWidth = 110.dp)
            .clip(CircleShape)
            .background(bg)
            .clickable(enabled = enabled, role = Role.Tab, onClick = onClick)
            .padding(horizontal = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = fg,
            modifier = Modifier.size(20.dp)
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
            color = fg,
            maxLines = 1
        )
    }
}
