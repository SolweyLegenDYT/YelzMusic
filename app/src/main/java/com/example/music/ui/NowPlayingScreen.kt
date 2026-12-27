package com.example.music.ui

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.PlaylistPlay
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.music.model.LoopMode
import com.example.music.model.PlaybackState
import com.example.music.model.YelzDesignCatalog
import com.example.music.model.formatTimeMs
import com.example.music.util.BitmapEffects
import com.example.ui.theme.YelzNeonTitle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun NowPlayingScreen(
    state: PlaybackState,
    onPrev: () -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onStop: () -> Unit,
    onLoop: () -> Unit,
    onLike: () -> Unit,
    onShuffle: () -> Unit,
    onSkip3: () -> Unit,
    onSkip5: () -> Unit,
    onSeekDelta: (Long) -> Unit,
    onNextPlaylist: () -> Unit,
    onSeek: (Long) -> Unit,
    onOpenWidgets: () -> Unit,
    onOpenAudioFx: () -> Unit,
    onOpenLyrics: () -> Unit,
    onShare: () -> Unit,
    onAddToPlaylist: (() -> Unit)? = null,
    onClose: (() -> Unit)? = null,
) {
    if (onClose != null) BackHandler(onBack = onClose)

    val context = LocalContext.current
    val track = state.currentTrack
    val appCfg = state.appearance
    var blurredBg by remember { mutableStateOf<Bitmap?>(null) }

    LaunchedEffect(track?.id) {
        blurredBg = withContext(Dispatchers.Default) {
            val cover = BitmapEffects.loadTrackCover(context, track, 220)
            BitmapEffects.renderBlurredCoverBackground(cover, 360, 640, 0f)
        }
    }

    var dragging by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableFloatStateOf(0f) }
    val displayFraction = if (dragging) dragFraction else state.progressFraction
    var swipeAccum by remember { mutableFloatStateOf(0f) }

    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val glowScale by animateFloatAsState(if (state.isPlaying) 1.0f else 0.94f, label = "cover_scale")
    val shape = RoundedCornerShape(appCfg.shapeStyle.cornerDp.dp.coerceAtLeast(16.dp))

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        blurredBg?.let {
            Image(
                bitmap = it.asImageBitmap(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color.Black.copy(alpha = 0.50f),
                            MaterialTheme.colorScheme.background.copy(alpha = 0.80f),
                            MaterialTheme.colorScheme.background.copy(alpha = 0.94f),
                        )
                    )
                ),
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp)
                .widthIn(max = 540.dp)
                .align(Alignment.TopCenter),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Header row: Back/Close + active playlist + widgets/share
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                if (onClose != null) {
                    IconButton(onClick = onClose, modifier = Modifier.testTag("player_close_button")) {
                        Icon(Icons.Rounded.Close, "Cerrar reproductor", tint = Color.White)
                    }
                }
                Surface(
                    shape = shape,
                    color = Color.White.copy(alpha = 0.14f),
                    modifier = Modifier.weight(1f, fill = false).clickable(onClick = onNextPlaylist),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.PlaylistPlay, stringResource(R.string.cd_next_playlist), tint = primary, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = state.activePlaylist?.name ?: "Todas",
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onShare) {
                        Icon(Icons.Rounded.Share, "Compartir", tint = Color.White)
                    }
                    IconButton(onClick = onOpenWidgets, modifier = Modifier.testTag("player_open_widgets_button")) {
                        Icon(Icons.Rounded.Widgets, stringResource(R.string.cd_change_widget_bg), tint = Color.White)
                    }
                }
            }

            if (state.sleepRemainingSec > 0) {
                Spacer(Modifier.height(6.dp))
                Surface(shape = RoundedCornerShape(12.dp), color = primary.copy(0.28f)) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Rounded.Timer, null, tint = Color.White, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(
                            "Dormir en ${state.sleepRemainingSec / 60}:${"%02d".format(state.sleepRemainingSec % 60)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                        )
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            // Giant neon-shadowed cover with gestures: swipe prev/next, double-tap Like, long-press Add to Playlist
            val borderBrush = if (appCfg.rainbowEnabled) {
                Brush.linearGradient(YelzDesignCatalog.rainbowColors.map { Color(it) })
            } else {
                Brush.linearGradient(listOf(primary, secondary))
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.82f * glowScale)
                    .aspectRatio(1f)
                    .then(
                        if (appCfg.neonEnabled && appCfg.glowEnabled && !appCfg.batterySaver) {
                            Modifier.shadow(26.dp, RoundedCornerShape(30.dp), ambientColor = primary, spotColor = primary)
                        } else Modifier
                    )
                    .clip(RoundedCornerShape(30.dp))
                    .border(2.dp, borderBrush, RoundedCornerShape(30.dp))
                    .pointerInput(Unit) {
                        detectHorizontalDragGestures(
                            onDragStart = { swipeAccum = 0f },
                            onDragEnd = {
                                if (swipeAccum > 120f) onPrev()
                                else if (swipeAccum < -120f) onNext()
                                swipeAccum = 0f
                            },
                            onHorizontalDrag = { _, dragAmount -> swipeAccum += dragAmount },
                        )
                    }
                    .combinedClickable(
                        onClick = {},
                        onDoubleClick = onLike,
                        onLongClick = { onAddToPlaylist?.invoke() },
                    ),
            ) {
                TrackCoverImage(
                    artUri = track?.albumArtUri,
                    modifier = Modifier.fillMaxSize(),
                )
            }
            Spacer(Modifier.height(8.dp))
            Text(
                "Desliza: cambiar · Doble toque: Me Gusta · Mantén: Playlist",
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(0.62f),
                textAlign = TextAlign.Center,
            )

            Spacer(Modifier.height(16.dp))

            // Title / Artist / Album + Like + Add to playlist
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    YelzNeonTitle(
                        text = track?.title ?: stringResource(R.string.widget_no_track),
                        style = MaterialTheme.typography.headlineMedium,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = if (track != null) "${track.artist} · ${track.album}" else stringResource(R.string.widget_tap_open),
                        style = MaterialTheme.typography.bodyLarge,
                        color = Color.White.copy(0.75f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (track != null && onAddToPlaylist != null) {
                    IconButton(onClick = onAddToPlaylist) {
                        Icon(Icons.AutoMirrored.Rounded.PlaylistAdd, "Añadir a playlist", tint = secondary)
                    }
                }
                IconButton(onClick = onLike, modifier = Modifier.testTag("player_like_button")) {
                    Icon(
                        if (state.isCurrentLiked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = stringResource(R.string.cd_like),
                        tint = if (state.isCurrentLiked) primary else Color.White,
                        modifier = Modifier.size(28.dp),
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            // Seekbar
            Slider(
                value = displayFraction,
                onValueChange = {
                    dragging = true
                    dragFraction = it
                },
                onValueChangeFinished = {
                    dragging = false
                    onSeek((dragFraction * state.durationMs).toLong())
                },
                colors = SliderDefaults.colors(
                    thumbColor = Color.White,
                    activeTrackColor = primary,
                    inactiveTrackColor = Color.White.copy(alpha = 0.25f),
                ),
                modifier = Modifier.fillMaxWidth().testTag("player_seek_slider"),
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(formatTimeMs(if (dragging) (dragFraction * state.durationMs).toLong() else state.positionMs), style = MaterialTheme.typography.labelMedium, color = Color.White.copy(0.78f))
                Text(formatTimeMs(state.durationMs), style = MaterialTheme.typography.labelMedium, color = Color.White.copy(0.78f))
            }

            Spacer(Modifier.height(12.dp))

            // Main Transport Controls
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onShuffle, modifier = Modifier.testTag("player_shuffle_button")) {
                    Icon(
                        Icons.Rounded.Shuffle,
                        stringResource(R.string.cd_shuffle),
                        tint = if (state.isShuffle) secondary else Color.White.copy(0.70f),
                        modifier = Modifier.size(26.dp),
                    )
                }
                IconButton(onClick = onPrev, modifier = Modifier.testTag("player_prev_button")) {
                    Icon(Icons.Rounded.SkipPrevious, stringResource(R.string.cd_prev), tint = Color.White, modifier = Modifier.size(40.dp))
                }
                Box(
                    modifier = Modifier
                        .size(76.dp)
                        .clip(CircleShape)
                        .background(Brush.linearGradient(listOf(primary, secondary)))
                        .clickable(onClick = onPlayPause)
                        .testTag("player_play_pause_button"),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        if (state.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = stringResource(R.string.cd_play_pause),
                        tint = Color.White,
                        modifier = Modifier.size(42.dp),
                    )
                }
                IconButton(onClick = onNext, modifier = Modifier.testTag("player_next_button")) {
                    Icon(Icons.Rounded.SkipNext, stringResource(R.string.cd_next), tint = Color.White, modifier = Modifier.size(40.dp))
                }
                IconButton(onClick = onLoop, modifier = Modifier.testTag("player_loop_button")) {
                    Icon(
                        if (state.loopMode == LoopMode.ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                        contentDescription = stringResource(R.string.cd_loop),
                        tint = when (state.loopMode) {
                            LoopMode.OFF -> Color.White.copy(0.70f)
                            LoopMode.ALL -> primary
                            LoopMode.ONE -> secondary
                        },
                        modifier = Modifier.size(26.dp),
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            // Secondary row: -10s / Stop / +10s / +3 / +5
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                PlayerChipButton(Modifier.weight(1f), "-10s", Icons.Rounded.Replay10) { onSeekDelta(-10_000L) }
                PlayerChipButton(Modifier.weight(1f), "Stop", Icons.Rounded.Stop, onStop)
                PlayerChipButton(Modifier.weight(1f), "+10s", Icons.Rounded.Forward10) { onSeekDelta(10_000L) }
            }
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                PlayerChipButton(Modifier.weight(1f).testTag("player_skip3_button"), "Saltar +3", Icons.Rounded.FastForward, onSkip3)
                PlayerChipButton(Modifier.weight(1f).testTag("player_skip5_button"), "Saltar +5", Icons.Rounded.FastForward, onSkip5)
            }
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                PlayerChipButton(Modifier.weight(1f), "EQ / FX", Icons.Rounded.Equalizer, onOpenAudioFx)
                PlayerChipButton(Modifier.weight(1f), "Letras", Icons.Rounded.Lyrics, onOpenLyrics)
                PlayerChipButton(Modifier.weight(1f).testTag("player_next_playlist_button"), "Sig. lista", Icons.AutoMirrored.Rounded.PlaylistPlay, onNextPlaylist)
            }

            state.statusMessage?.let { msg ->
                Spacer(Modifier.height(10.dp))
                Text(msg, style = MaterialTheme.typography.labelMedium, color = Color.White.copy(0.75f), textAlign = TextAlign.Center)
            }
            Spacer(Modifier.height(18.dp))
        }
    }
}

@Composable
private fun PlayerChipButton(
    modifier: Modifier,
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = Color.White.copy(alpha = 0.14f),
        modifier = modifier
            .height(48.dp)
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier.fillMaxSize().padding(horizontal = 6.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(icon, label, tint = Color.White, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(4.dp))
            Text(label, style = MaterialTheme.typography.labelMedium, color = Color.White, maxLines = 1, fontWeight = FontWeight.Medium)
        }
    }
}
