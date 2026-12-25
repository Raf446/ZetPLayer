package com.raf446.zetplayer.widget

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.datastore.preferences.core.Preferences
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalSize
import androidx.glance.action.Action
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.appWidgetBackground
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.currentState
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.ContentScale
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.state.GlanceStateDefinition
import androidx.glance.state.PreferencesGlanceStateDefinition
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.raf446.zetplayer.ui.main.MainActivity

private val WidgetCardColor = Color(0xFF141820)
private val WidgetElevatedColor = Color(0xFF1C212C)
private val WidgetBorderColor = Color(0xFF262C3A)
private val WidgetWhiteText = Color(0xFFF4F6FA)
private val WidgetSecondaryText = Color(0xFF949EAE)

@androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
class MediaPlayerWidget : GlanceAppWidget() {
    override val stateDefinition: GlanceStateDefinition<*> = PreferencesGlanceStateDefinition
    override val sizeMode = SizeMode.Responsive(
        setOf(DpSize(180.dp, 70.dp), DpSize(180.dp, 140.dp), DpSize(250.dp, 190.dp))
    )

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        provideContent {
            val state = readWidgetSnapshot(currentState<Preferences>())
            val size = LocalSize.current
            val expanded = size.height >= 170.dp
            val intent = Intent(context, MainActivity::class.java).apply {
                putExtra(MainActivity.EXTRA_OPEN_NOW_PLAYING, state.title.isNotBlank())
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val outer = GlanceModifier.fillMaxSize()
                .appWidgetBackground()
                .background(ColorProvider(WidgetBorderColor))
                .cornerRadius(20.dp)
                .padding(1.dp)

            val card = GlanceModifier.fillMaxSize()
                .background(ColorProvider(WidgetCardColor))
                .cornerRadius(19.dp)
                .clickable(actionStartActivity(intent))
                .padding(12.dp)

            Box(outer) {
                if (state.title.isBlank()) {
                    Box(card, contentAlignment = Alignment.Center) {
                        Text(
                            text = "ZetPlayer • Ketuk untuk buka Pustaka",
                            style = TextStyle(
                                color = ColorProvider(WidgetWhiteText),
                                fontWeight = FontWeight.Medium
                            )
                        )
                    }
                } else if (expanded) {
                    ExpandedLayout(state, card)
                } else {
                    CompactLayout(state, card)
                }
            }
        }
    }
}

@Composable
private fun CompactLayout(state: MediaWidgetSnapshot, modifier: GlanceModifier) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Artwork(state.artworkPath, 48.dp)
        Column(
            GlanceModifier.defaultWeight().padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = state.title,
                maxLines = 1,
                style = TextStyle(color = ColorProvider(WidgetWhiteText), fontWeight = FontWeight.Bold)
            )
            Text(
                text = state.subtitle.ifBlank { "Audio lokal" },
                maxLines = 1,
                style = TextStyle(color = ColorProvider(WidgetSecondaryText))
            )
        }
        TransportControls(state)
    }
}

@Composable
private fun ExpandedLayout(state: MediaWidgetSnapshot, modifier: GlanceModifier) {
    Column(modifier, verticalAlignment = Alignment.CenterVertically) {
        Row(GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Artwork(state.artworkPath, 64.dp)
            Column(
                GlanceModifier.defaultWeight().padding(start = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = state.title,
                    maxLines = 2,
                    style = TextStyle(color = ColorProvider(WidgetWhiteText), fontWeight = FontWeight.Bold)
                )
                Spacer(GlanceModifier.height(4.dp))
                Text(
                    text = state.subtitle.ifBlank { "Audio lokal" },
                    maxLines = 1,
                    style = TextStyle(color = ColorProvider(WidgetSecondaryText))
                )
            }
        }
        if (state.lyricLine.isNotBlank()) {
            Text(
                text = state.lyricLine,
                maxLines = 2,
                style = TextStyle(color = ColorProvider(WidgetWhiteText)),
                modifier = GlanceModifier.fillMaxWidth().padding(top = 9.dp)
            )
        }
        Row(
            GlanceModifier.fillMaxWidth().padding(top = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            TransportControls(state)
        }
    }
}

@Composable
private fun Artwork(path: String, size: Dp) {
    val bitmap = loadWidgetBitmap(path)
    if (bitmap != null) {
        Image(
            provider = ImageProvider(bitmap),
            contentDescription = "Sampul album",
            contentScale = ContentScale.Crop,
            modifier = GlanceModifier.size(size).cornerRadius(12.dp)
        )
    } else {
        Box(
            GlanceModifier
                .size(size)
                .background(ColorProvider(WidgetElevatedColor))
                .cornerRadius(12.dp),
            contentAlignment = Alignment.Center
        ) {
            Text("♫", style = TextStyle(color = ColorProvider(WidgetWhiteText), fontWeight = FontWeight.Bold))
        }
    }
}

@Composable
private fun TransportControls(state: MediaWidgetSnapshot) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        WidgetControl("⏮", actionRunCallback<WidgetPreviousAction>())
        Spacer(GlanceModifier.width(4.dp))
        WidgetControl(
            label = if (state.isPlaying) "⏸" else "▶",
            action = actionRunCallback<WidgetPlayPauseAction>(),
            highlighted = true
        )
        Spacer(GlanceModifier.width(4.dp))
        WidgetControl("⏭", actionRunCallback<WidgetNextAction>())
    }
}

@Composable
private fun WidgetControl(label: String, action: Action, highlighted: Boolean = false) {
    Box(
        GlanceModifier
            .size(if (highlighted) 38.dp else 32.dp)
            .background(ColorProvider(if (highlighted) WidgetElevatedColor else WidgetCardColor))
            .cornerRadius(12.dp)
            .clickable(action),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = TextStyle(
                color = ColorProvider(WidgetWhiteText),
                fontWeight = FontWeight.Bold
            )
        )
    }
}
