package com.example.music.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.PlaylistPlay
import androidx.compose.material.icons.rounded.AddToHomeScreen
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.music.model.LoopMode
import com.example.music.model.PlaybackState
import com.example.music.model.YelzDesignCatalog
import com.example.music.model.formatTimeMs
import com.example.ui.theme.YelzNeonTitle

private enum class YelzWidgetPreviewTab(val label: String) {
    W2X2("2x2"),
    W4X1("4x1"),
    W4X2("4x2"),
    W5X2("5x2"),
    W4X4("4x4"),
    PANEL("Panel"),
    LOCK("Bloqueo"),
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun YelzWidgetsStudioScreen(
    state: PlaybackState,
    onOpenBackgroundSheet: () -> Unit,
    onOpenPlayer: () -> Unit,
    onPinWidget: (WidgetSize) -> Unit,
    onActivateNotification: () -> Unit,
    onPrev: () -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onLoop: () -> Unit,
    onLike: () -> Unit,
    onShuffle: () -> Unit,
    onSkip3: () -> Unit,
    onNextPlaylist: () -> Unit,
    onPreviewClose: () -> Unit,
    onClose: () -> Unit,
) {
    BackHandler(onBack = onClose)
    var selectedTab by remember { mutableStateOf(YelzWidgetPreviewTab.W4X2) }
    val shape = RoundedCornerShape(state.appearance.shapeStyle.cornerDp.dp)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background.copy(alpha = 0.94f))
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 12.dp)
            .widthIn(max = 640.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onClose, modifier = Modifier.testTag("widgets_back_button")) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Volver", tint = MaterialTheme.colorScheme.onBackground)
            }
            Column(modifier = Modifier.weight(1f)) {
                YelzNeonTitle("Widgets Yelz", style = MaterialTheme.typography.headlineMedium)
                Text(
                    "5 tamaños + Panel Rápido + Pantalla de Bloqueo",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            IconButton(onClick = onClose) {
                Icon(Icons.Rounded.Close, "Cerrar", tint = MaterialTheme.colorScheme.onBackground)
            }
        }

        Button(
            onClick = onOpenBackgroundSheet,
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
            shape = shape,
            modifier = Modifier.fillMaxWidth().height(52.dp).testTag("change_widget_bg_button"),
        ) {
            Icon(Icons.Rounded.Wallpaper, null)
            Spacer(Modifier.width(8.dp))
            Text("Personalizar fondo, colores y botones", fontWeight = FontWeight.SemiBold)
        }

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(YelzWidgetPreviewTab.entries) { tab ->
                FilterChip(
                    selected = tab == selectedTab,
                    onClick = { selectedTab = tab },
                    label = { Text(tab.label) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.secondary,
                        selectedLabelColor = Color.White,
                    ),
                )
            }
        }

        Surface(
            shape = shape,
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
            modifier = Modifier.fillMaxWidth().border(1.dp, MaterialTheme.colorScheme.outline.copy(0.45f), shape),
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "Vista previa en vivo (${selectedTab.label}) · Fondo: ${state.widgetConfig.bgType.labelEs()}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                when (selectedTab) {
                    YelzWidgetPreviewTab.W2X2 -> WidgetPreviewCard2x2(state, onOpenPlayer, onPrev, onPlayPause, onNext, onLike)
                    YelzWidgetPreviewTab.W4X1 -> WidgetPreviewCard4x1(state, onOpenPlayer, onPrev, onPlayPause, onNext, onLoop, onLike, onShuffle, onSkip3, onNextPlaylist)
                    YelzWidgetPreviewTab.W4X2 -> WidgetPreviewCard4x2(state, onOpenPlayer, onPrev, onPlayPause, onNext, onLoop, onLike, onShuffle, onSkip3, onNextPlaylist)
                    YelzWidgetPreviewTab.W5X2 -> WidgetPreviewCard5x2(state, onOpenPlayer, onPrev, onPlayPause, onNext, onLoop, onLike, onShuffle, onSkip3, onNextPlaylist)
                    YelzWidgetPreviewTab.W4X4 -> WidgetPreviewCard4x4(state, onOpenPlayer, onPrev, onPlayPause, onNext, onLoop, onLike, onShuffle, onSkip3, onNextPlaylist)
                    YelzWidgetPreviewTab.PANEL -> QuickPanelNotificationPreview(state, onOpenPlayer, onPrev, onPlayPause, onNext, onLoop, onSkip3, onPreviewClose)
                    YelzWidgetPreviewTab.LOCK -> LockScreenWidgetPreview(state, onPrev, onPlayPause, onNext, onLoop, onLike, onSkip3)
                }
            }
        }

        Text("Añadir widget al inicio", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            WidgetSize.entries.forEach { size ->
                Surface(
                    shape = shape,
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier
                        .border(1.dp, MaterialTheme.colorScheme.outline.copy(0.45f), shape)
                        .clickable { onPinWidget(size) }
                        .testTag("pin_${size.name.lowercase()}"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(Icons.Rounded.AddToHomeScreen, null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(18.dp))
                        Text(size.label, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }

        Button(
            onClick = onActivateNotification,
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
            shape = shape,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .border(1.dp, MaterialTheme.colorScheme.secondary, shape)
                .testTag("activate_notif_widget_button"),
        ) {
            Icon(Icons.Rounded.NotificationsActive, null, tint = MaterialTheme.colorScheme.secondary)
            Spacer(Modifier.width(8.dp))
            Text("Activar en Panel Rápido y Bloqueo", color = MaterialTheme.colorScheme.onSurface)
        }
        Spacer(Modifier.height(20.dp))
    }
}

@Composable
fun WidgetPreviewCard2x2(
    state: PlaybackState,
    onOpenPlayer: () -> Unit,
    onPrev: () -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onLike: () -> Unit,
) {
    val bgBitmap = rememberWidgetBgBitmap(state.widgetConfig, 260, 260)
    val track = state.currentTrack
    val corner = RoundedCornerShape(state.widgetConfig.cornerRadiusDp.dp)
    val btnColor = Color(state.widgetConfig.buttonColorHex)
    val textColor = Color(state.widgetConfig.textColorHex)
    val borderBrush = if (state.widgetConfig.rainbowEnabled) {
        Brush.linearGradient(YelzDesignCatalog.rainbowColors.map { Color(it) })
    } else Brush.linearGradient(listOf(btnColor, btnColor.copy(alpha = 0.5f)))

    Box(
        modifier = Modifier
            .size(190.dp)
            .clip(corner)
            .background(Color(0xFF141826))
            .then(if (state.widgetConfig.borderEnabled) Modifier.border(1.5.dp, borderBrush, corner) else Modifier),
    ) {
        bgBitmap?.let {
            Image(it.asImageBitmap(), null, contentScale = ContentScale.FillBounds, modifier = Modifier.fillMaxSize())
        }
        Column(
            modifier = Modifier.fillMaxSize().padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                TrackCoverImage(
                    artUri = track?.albumArtUri,
                    modifier = Modifier.size(54.dp).clip(RoundedCornerShape(14.dp)).clickable(onClick = onOpenPlayer),
                )
                Spacer(Modifier.weight(1f))
                if (state.widgetConfig.showLike) {
                    IconButton(onClick = onLike) {
                        Icon(
                            if (state.isCurrentLiked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            stringResource(R.string.cd_like),
                            tint = if (state.isCurrentLiked) btnColor else textColor,
                        )
                    }
                }
            }
            Column(modifier = Modifier.fillMaxWidth().clickable(onClick = onOpenPlayer)) {
                Text(
                    track?.title ?: "Yelz Music",
                    style = MaterialTheme.typography.titleMedium,
                    color = textColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    track?.artist ?: "Toca para abrir",
                    style = MaterialTheme.typography.labelSmall,
                    color = textColor.copy(0.75f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (state.widgetConfig.showPrevNext) {
                    IconButton(onClick = onPrev) { Icon(Icons.Rounded.SkipPrevious, stringResource(R.string.cd_prev), tint = textColor) }
                }
                Box(
                    modifier = Modifier.size(44.dp).clip(CircleShape).background(btnColor).clickable(onClick = onPlayPause),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(if (state.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, stringResource(R.string.cd_play_pause), tint = Color.White)
                }
                if (state.widgetConfig.showPrevNext) {
                    IconButton(onClick = onNext) { Icon(Icons.Rounded.SkipNext, stringResource(R.string.cd_next), tint = textColor) }
                }
            }
        }
    }
}

@Composable
fun WidgetPreviewCard5x2(
    state: PlaybackState,
    onOpenPlayer: () -> Unit,
    onPrev: () -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onLoop: () -> Unit,
    onLike: () -> Unit,
    onShuffle: () -> Unit,
    onSkip3: () -> Unit,
    onNextPlaylist: () -> Unit,
) {
    val bgBitmap = rememberWidgetBgBitmap(state.widgetConfig, 640, 240)
    val track = state.currentTrack
    val corner = RoundedCornerShape(state.widgetConfig.cornerRadiusDp.dp)
    val btnColor = Color(state.widgetConfig.buttonColorHex)
    val textColor = Color(state.widgetConfig.textColorHex)
    val borderBrush = if (state.widgetConfig.rainbowEnabled) {
        Brush.linearGradient(YelzDesignCatalog.rainbowColors.map { Color(it) })
    } else Brush.linearGradient(listOf(btnColor, btnColor.copy(alpha = 0.45f)))

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(166.dp)
            .clip(corner)
            .background(Color(0xFF141826))
            .then(if (state.widgetConfig.borderEnabled) Modifier.border(1.5.dp, borderBrush, corner) else Modifier),
    ) {
        bgBitmap?.let {
            Image(it.asImageBitmap(), null, contentScale = ContentScale.FillBounds, modifier = Modifier.fillMaxSize())
        }
        Column(modifier = Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.SpaceBetween) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                TrackCoverImage(
                    artUri = track?.albumArtUri,
                    modifier = Modifier.size(68.dp).clip(RoundedCornerShape(16.dp)).clickable(onClick = onOpenPlayer),
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f).clickable(onClick = onOpenPlayer)) {
                    Text(track?.title ?: "Yelz Music", style = MaterialTheme.typography.titleLarge, color = textColor, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        if (track != null && state.widgetConfig.showAlbumName) "${track.artist} · ${track.album}" else track?.artist ?: "Toca para abrir",
                        style = MaterialTheme.typography.bodyMedium,
                        color = textColor.copy(0.75f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(6.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(formatTimeMs(state.positionMs), style = MaterialTheme.typography.labelSmall, color = textColor.copy(0.7f))
                        Spacer(Modifier.width(6.dp))
                        GradientProgressBar(state.progressFraction, modifier = Modifier.weight(1f), heightDp = 4)
                        Spacer(Modifier.width(6.dp))
                        Text(formatTimeMs(state.durationMs), style = MaterialTheme.typography.labelSmall, color = textColor.copy(0.7f))
                    }
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                if (state.widgetConfig.showShuffle) {
                    IconButton(onClick = onShuffle) { Icon(Icons.Rounded.Shuffle, stringResource(R.string.cd_shuffle), tint = if (state.isShuffle) btnColor else textColor.copy(0.7f)) }
                }
                if (state.widgetConfig.showLoop) {
                    IconButton(onClick = onLoop) {
                        Icon(if (state.loopMode == LoopMode.ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat, stringResource(R.string.cd_loop), tint = if (state.loopMode == LoopMode.OFF) textColor.copy(0.7f) else btnColor)
                    }
                }
                if (state.widgetConfig.showPrevNext) {
                    IconButton(onClick = onPrev) { Icon(Icons.Rounded.SkipPrevious, stringResource(R.string.cd_prev), tint = textColor) }
                }
                Box(
                    modifier = Modifier.size(46.dp).clip(CircleShape).background(btnColor).clickable(onClick = onPlayPause),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(if (state.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, stringResource(R.string.cd_play_pause), tint = Color.White)
                }
                if (state.widgetConfig.showPrevNext) {
                    IconButton(onClick = onNext) { Icon(Icons.Rounded.SkipNext, stringResource(R.string.cd_next), tint = textColor) }
                }
                if (state.widgetConfig.showSkip3) {
                    IconButton(onClick = onSkip3) { Icon(Icons.Rounded.FastForward, stringResource(R.string.cd_skip_3), tint = textColor) }
                }
                if (state.widgetConfig.showLike) {
                    IconButton(onClick = onLike) {
                        Icon(if (state.isCurrentLiked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder, stringResource(R.string.cd_like), tint = if (state.isCurrentLiked) btnColor else textColor)
                    }
                }
                if (state.widgetConfig.showNextPlaylist) {
                    IconButton(onClick = onNextPlaylist) { Icon(Icons.AutoMirrored.Rounded.PlaylistPlay, stringResource(R.string.cd_next_playlist), tint = textColor) }
                }
            }
        }
    }
}
