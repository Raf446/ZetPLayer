package com.raf446.zetplayer.widget

import android.content.Intent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.action.Action
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.appWidgetBackground
import androidx.glance.currentState
import androidx.glance.state.GlanceStateDefinition
import androidx.glance.state.PreferencesGlanceStateDefinition
import androidx.glance.LocalSize
import androidx.glance.layout.ContentScale
import androidx.datastore.preferences.core.Preferences
import androidx.glance.unit.ColorProvider
import com.raf446.zetplayer.ui.main.MainActivity

@OptIn(androidx.media3.common.util.UnstableApi::class)
class MediaPlayerWidget : GlanceAppWidget() {
    override val stateDefinition: GlanceStateDefinition<*> = PreferencesGlanceStateDefinition
    override val sizeMode = SizeMode.Responsive(setOf(DpSize(180.dp, 70.dp), DpSize(180.dp, 140.dp), DpSize(250.dp, 190.dp)))

    override suspend fun provideGlance(context: android.content.Context, id: GlanceId) {
        provideContent {
            val state = readWidgetSnapshot(currentState<Preferences>())
            val size = LocalSize.current
            val expanded = size.height >= 170.dp
            val intent = Intent(context, MainActivity::class.java).apply {
                putExtra(MainActivity.EXTRA_OPEN_NOW_PLAYING, state.title.isNotBlank())
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val card = GlanceModifier.fillMaxSize()
                .appWidgetBackground()
                .background(ColorProvider(Color(state.backgroundColor)))
                .cornerRadius(20.dp)
                .clickable(actionStartActivity(intent))
                .padding(12.dp)

            if (state.title.isBlank()) {
                Box(card, contentAlignment = Alignment.Center) {
                    Text("Ketuk untuk buka Pustaka", style = TextStyle(color = ColorProvider(Color(0xFFF1F3F7.toInt())), fontWeight = FontWeight.Medium))
                }
            } else if (expanded) {
                ExpandedLayout(state, card)
            } else {
                CompactLayout(state, card)
            }
        }
    }
}

@androidx.compose.runtime.Composable
private fun CompactLayout(state: MediaWidgetSnapshot, modifier: GlanceModifier) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Artwork(state.artworkPath, 48.dp)
        Column(GlanceModifier.defaultWeight().padding(horizontal = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(state.title, maxLines = 1, style = TextStyle(color = ColorProvider(Color(0xFFF1F3F7.toInt())), fontWeight = FontWeight.Bold))
            Text(state.subtitle.ifBlank { "Media lokal" }, maxLines = 1, style = TextStyle(color = ColorProvider(Color(0xFFB6BEC9.toInt()))))
        }
        TransportControls(state)
    }
}

@androidx.compose.runtime.Composable
private fun ExpandedLayout(state: MediaWidgetSnapshot, modifier: GlanceModifier) {
    Column(modifier, verticalAlignment = Alignment.CenterVertically) {
        Row(GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Artwork(state.artworkPath, 66.dp)
            Column(GlanceModifier.defaultWeight().padding(start = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(state.title, maxLines = 2, style = TextStyle(color = ColorProvider(Color(0xFFF1F3F7.toInt())), fontWeight = FontWeight.Bold))
                Spacer(GlanceModifier.height(4.dp))
                Text(state.subtitle.ifBlank { "Media lokal" }, maxLines = 1, style = TextStyle(color = ColorProvider(Color(0xFFB6BEC9.toInt()))))
            }
        }
        if (state.lyricLine.isNotBlank()) {
            Text(state.lyricLine, maxLines = 2, style = TextStyle(color = ColorProvider(Color(0xFFE4E7EC.toInt()))), modifier = GlanceModifier.fillMaxWidth().padding(top = 9.dp))
        }
        Row(GlanceModifier.fillMaxWidth().padding(top = 7.dp), verticalAlignment = Alignment.CenterVertically, horizontalAlignment = Alignment.CenterHorizontally) {
            TransportControls(state)
        }
    }
}

@androidx.compose.runtime.Composable
private fun Artwork(path: String, size: androidx.compose.ui.unit.Dp) {
    val bitmap = loadWidgetBitmap(path)
    if (bitmap != null) {
        Image(ImageProvider(bitmap), contentDescription = "Sampul album", contentScale = ContentScale.Crop, modifier = GlanceModifier.size(size))
    } else {
        Box(GlanceModifier.size(size).background(ColorProvider(Color(0xFF242A34.toInt()))).cornerRadius(12.dp), contentAlignment = Alignment.Center) {
            Text("♫", style = TextStyle(color = ColorProvider(Color(0xFFE8835C.toInt()))) )
        }
    }
}

@androidx.compose.runtime.Composable
private fun TransportControls(state: MediaWidgetSnapshot) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        WidgetControl("◀", actionRunCallback<WidgetPreviousAction>())
        WidgetControl(if (state.isPlaying) "Ⅱ" else "▶", actionRunCallback<WidgetPlayPauseAction>(), highlighted = true, accent = state.accentColor)
        WidgetControl("▶|", actionRunCallback<WidgetNextAction>())
    }
}

@androidx.compose.runtime.Composable
private fun WidgetControl(label: String, action: Action, highlighted: Boolean = false, accent: Int = 0xFFE8835C.toInt()) {
    Box(
        GlanceModifier.size(if (highlighted) 38.dp else 32.dp)
            .background(if (highlighted) ColorProvider(Color(accent)) else ColorProvider(Color(0x00222222)))
            .cornerRadius(13.dp)
            .clickable(action),
        contentAlignment = Alignment.Center
    ) {
        Text(label, style = TextStyle(color = ColorProvider(Color(if (highlighted) 0xFF111318.toInt() else 0xFFF1F3F7.toInt())), fontWeight = FontWeight.Bold))
    }
}
