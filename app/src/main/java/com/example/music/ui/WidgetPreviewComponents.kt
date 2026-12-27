package com.example.music.ui

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistPlay
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.music.model.LoopMode
import com.example.music.model.PlaybackState
import com.example.music.model.WidgetConfig
import com.example.music.model.formatTimeMs
import com.example.music.util.BitmapEffects
import com.example.ui.theme.LzCrimson
import com.example.ui.theme.LzIceBlue
import com.example.ui.theme.LzOutline
import com.example.ui.theme.LzTextPrimary
import com.example.ui.theme.LzTextSecondary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun rememberWidgetBgBitmap(config: WidgetConfig, widthPx: Int = 520, heightPx: Int = 260): Bitmap? {
    val context = LocalContext.current
    var bitmap by remember { mutableStateOf<Bitmap?>(null) }
    val key = "${config.bgType}|${config.presetId}|${config.gradientId}|${config.solidColorHex}|${config.customImagePath}|${config.blurAmount}|${config.overlayOpacity}|${config.cornerRadiusDp}|$widthPx|$heightPx"
    LaunchedEffect(key) {
        bitmap = withContext(Dispatchers.Default) {
            runCatching {
                BitmapEffects.renderWidgetBackground(
                    context = context,
                    config = config,
                    widthPx = widthPx,
                    heightPx = heightPx,
                    cornerRadiusPx = config.cornerRadiusDp * 2.2f,
                )
            }.getOrNull()
        }
    }
    return bitmap
}

@Composable
fun TrackCoverImage(
    artUri: String?,
    modifier: Modifier = Modifier,
) {
    if (!artUri.isNullOrBlank()) {
        AsyncImage(
            model = artUri,
            contentDescription = stringResource(R.string.cd_album_cover),
            contentScale = ContentScale.Crop,
            error = painterResource(R.drawable.img_bg_user_custom),
            placeholder = painterResource(R.drawable.img_bg_user_custom),
            modifier = modifier,
        )
    } else {
        Image(
            painter = painterResource(R.drawable.img_bg_user_custom),
            contentDescription = stringResource(R.string.cd_album_cover),
            contentScale = ContentScale.Crop,
            modifier = modifier,
        )
    }
}

@Composable
fun WidgetPreviewCard4x1(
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
    val bgBitmap = rememberWidgetBgBitmap(state.widgetConfig, 520, 148)
    val track = state.currentTrack
    val corner = RoundedCornerShape(state.widgetConfig.cornerRadiusDp.dp)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(92.dp)
            .clip(corner)
            .background(Color(0xFF141826)),
    ) {
        bgBitmap?.let {
            Image(
                bitmap = it.asImageBitmap(),
                contentDescription = null,
                contentScale = ContentScale.FillBounds,
                modifier = Modifier.fillMaxSize(),
            )
        }
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TrackCoverImage(
                artUri = track?.albumArtUri,
                modifier = Modifier
                    .size(58.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable(onClick = onOpenPlayer),
            )
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onOpenPlayer),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = track?.title ?: stringResource(R.string.widget_no_track),
                            style = MaterialTheme.typography.titleMedium,
                            color = LzTextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = if (track != null && state.widgetConfig.showAlbumName) {
                                "${track.artist} · ${track.album}"
                            } else {
                                track?.artist ?: stringResource(R.string.widget_tap_open)
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = LzTextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Text(
                        text = formatTimeMs(state.positionMs),
                        style = MaterialTheme.typography.labelSmall,
                        color = LzTextSecondary,
                    )
                }
                Spacer(Modifier.height(4.dp))
                GradientProgressBar(progress = state.progressFraction, heightDp = 3)
                Spacer(Modifier.height(2.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    CompactWidgetIcon(onClick = onShuffle, cd = R.string.cd_shuffle) {
                        Icon(
                            Icons.Rounded.Shuffle, null,
                            tint = if (state.isShuffle) LzIceBlue else Color.White.copy(0.65f),
                            modifier = Modifier.size(16.dp),
                        )
                    }
                    CompactWidgetIcon(onClick = onPrev, cd = R.string.cd_prev) {
                        Icon(Icons.Rounded.SkipPrevious, null, tint = Color.White, modifier = Modifier.size(18.dp))
                    }
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(Brush.linearGradient(listOf(LzCrimson, Color(0xFFD61F45))))
                            .clickable(onClick = onPlayPause),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            if (state.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = stringResource(R.string.cd_play_pause),
                            tint = Color.White,
                            modifier = Modifier.size(17.dp),
                        )
                    }
                    CompactWidgetIcon(onClick = onNext, cd = R.string.cd_next) {
                        Icon(Icons.Rounded.SkipNext, null, tint = Color.White, modifier = Modifier.size(18.dp))
                    }
                    CompactWidgetIcon(onClick = onLoop, cd = R.string.cd_loop) {
                        Icon(
                            if (state.loopMode == LoopMode.ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                            null,
                            tint = when (state.loopMode) {
                                LoopMode.OFF -> Color.White.copy(0.65f)
                                LoopMode.ALL -> LzCrimson
                                LoopMode.ONE -> LzIceBlue
                            },
                            modifier = Modifier.size(16.dp),
                        )
                    }
                    CompactWidgetIcon(onClick = onLike, cd = R.string.cd_like) {
                        Icon(
                            if (state.isCurrentLiked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            null,
                            tint = if (state.isCurrentLiked) LzCrimson else Color.White.copy(0.85f),
                            modifier = Modifier.size(16.dp),
                        )
                    }
                    CompactWidgetIcon(onClick = onSkip3, cd = R.string.cd_skip_3) {
                        Icon(Icons.Rounded.FastForward, null, tint = Color.White, modifier = Modifier.size(16.dp))
                    }
                    CompactWidgetIcon(onClick = onNextPlaylist, cd = R.string.cd_next_playlist) {
                        Icon(Icons.AutoMirrored.Rounded.PlaylistPlay, null, tint = Color.White, modifier = Modifier.size(17.dp))
                    }
                }
            }
        }
    }
}

@Composable
fun WidgetPreviewCard4x2(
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
    val bgBitmap = rememberWidgetBgBitmap(state.widgetConfig, 520, 260)
    val track = state.currentTrack
    val corner = RoundedCornerShape(state.widgetConfig.cornerRadiusDp.dp)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(176.dp)
            .clip(corner)
            .background(Color(0xFF141826)),
    ) {
        bgBitmap?.let {
            Image(
                bitmap = it.asImageBitmap(),
                contentDescription = null,
                contentScale = ContentScale.FillBounds,
                modifier = Modifier.fillMaxSize(),
            )
        }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                TrackCoverImage(
                    artUri = track?.albumArtUri,
                    modifier = Modifier
                        .size(66.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .clickable(onClick = onOpenPlayer),
                )
                Spacer(Modifier.width(12.dp))
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clickable(onClick = onOpenPlayer),
                ) {
                    if (state.widgetConfig.showAlbumName) {
                        Text(
                            text = track?.album ?: state.activePlaylist?.name ?: "LZ MUSIC",
                            style = MaterialTheme.typography.labelSmall,
                            color = LzCrimson,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    Text(
                        text = track?.title ?: stringResource(R.string.widget_no_track),
                        style = MaterialTheme.typography.titleMedium,
                        color = LzTextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = track?.artist ?: stringResource(R.string.widget_tap_open),
                        style = MaterialTheme.typography.bodyMedium,
                        color = LzTextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                IconButton(onClick = onLike) {
                    Icon(
                        if (state.isCurrentLiked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = stringResource(R.string.cd_like),
                        tint = if (state.isCurrentLiked) LzCrimson else Color.White,
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(formatTimeMs(state.positionMs), style = MaterialTheme.typography.labelSmall, color = LzTextSecondary)
                Spacer(Modifier.width(8.dp))
                GradientProgressBar(state.progressFraction, modifier = Modifier.weight(1f), heightDp = 5)
                Spacer(Modifier.width(8.dp))
                Text(formatTimeMs(state.durationMs), style = MaterialTheme.typography.labelSmall, color = LzTextSecondary)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onShuffle) {
                    Icon(
                        Icons.Rounded.Shuffle,
                        contentDescription = stringResource(R.string.cd_shuffle),
                        tint = if (state.isShuffle) LzIceBlue else Color.White.copy(0.7f),
                        modifier = Modifier.size(20.dp),
                    )
                }
                IconButton(onClick = onLoop) {
                    Icon(
                        if (state.loopMode == LoopMode.ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                        contentDescription = stringResource(R.string.cd_loop),
                        tint = when (state.loopMode) {
                            LoopMode.OFF -> Color.White.copy(0.7f)
                            LoopMode.ALL -> LzCrimson
                            LoopMode.ONE -> LzIceBlue
                        },
                        modifier = Modifier.size(20.dp),
                    )
                }
                IconButton(onClick = onPrev) {
                    Icon(Icons.Rounded.SkipPrevious, stringResource(R.string.cd_prev), tint = Color.White, modifier = Modifier.size(26.dp))
                }
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(Brush.linearGradient(listOf(LzCrimson, Color(0xFFD61F45))))
                        .clickable(onClick = onPlayPause),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        if (state.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = stringResource(R.string.cd_play_pause),
                        tint = Color.White,
                        modifier = Modifier.size(26.dp),
                    )
                }
                IconButton(onClick = onNext) {
                    Icon(Icons.Rounded.SkipNext, stringResource(R.string.cd_next), tint = Color.White, modifier = Modifier.size(26.dp))
                }
                IconButton(onClick = onSkip3) {
                    Icon(Icons.Rounded.FastForward, stringResource(R.string.cd_skip_3), tint = Color.White, modifier = Modifier.size(21.dp))
                }
                IconButton(onClick = onNextPlaylist) {
                    Icon(Icons.AutoMirrored.Rounded.PlaylistPlay, stringResource(R.string.cd_next_playlist), tint = Color.White, modifier = Modifier.size(22.dp))
                }
            }
        }
    }
}

@Composable
fun WidgetPreviewCard4x4(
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
    val bgBitmap = rememberWidgetBgBitmap(state.widgetConfig, 460, 460)
    val track = state.currentTrack
    val corner = RoundedCornerShape(state.widgetConfig.cornerRadiusDp.dp)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(340.dp)
            .clip(corner)
            .background(Color(0xFF141826)),
    ) {
        bgBitmap?.let {
            Image(
                bitmap = it.asImageBitmap(),
                contentDescription = null,
                contentScale = ContentScale.FillBounds,
                modifier = Modifier.fillMaxSize(),
            )
        }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color.White.copy(alpha = 0.14f),
                ) {
                    Text(
                        text = state.activePlaylist?.name?.uppercase() ?: "LZ MUSIC",
                        style = MaterialTheme.typography.labelSmall,
                        color = LzCrimson,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
                Spacer(Modifier.weight(1f))
                IconButton(onClick = onNextPlaylist) {
                    Icon(Icons.AutoMirrored.Rounded.PlaylistPlay, stringResource(R.string.cd_next_playlist), tint = Color.White)
                }
            }

            TrackCoverImage(
                artUri = track?.albumArtUri,
                modifier = Modifier
                    .size(128.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .border(1.dp, LzOutline, RoundedCornerShape(22.dp))
                    .clickable(onClick = onOpenPlayer),
            )

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = track?.title ?: stringResource(R.string.widget_no_track),
                    style = MaterialTheme.typography.titleLarge,
                    color = LzTextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = track?.artist ?: stringResource(R.string.widget_tap_open),
                    style = MaterialTheme.typography.bodyMedium,
                    color = LzTextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (state.widgetConfig.showAlbumName && track != null) {
                    Text(
                        text = track.album,
                        style = MaterialTheme.typography.labelSmall,
                        color = LzTextSecondary.copy(alpha = 0.8f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(formatTimeMs(state.positionMs), style = MaterialTheme.typography.labelSmall, color = LzTextSecondary)
                Spacer(Modifier.width(8.dp))
                GradientProgressBar(state.progressFraction, modifier = Modifier.weight(1f), heightDp = 5)
                Spacer(Modifier.width(8.dp))
                Text(formatTimeMs(state.durationMs), style = MaterialTheme.typography.labelSmall, color = LzTextSecondary)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onShuffle) {
                    Icon(
                        Icons.Rounded.Shuffle,
                        stringResource(R.string.cd_shuffle),
                        tint = if (state.isShuffle) LzIceBlue else Color.White.copy(0.7f),
                    )
                }
                IconButton(onClick = onPrev) {
                    Icon(Icons.Rounded.SkipPrevious, stringResource(R.string.cd_prev), tint = Color.White, modifier = Modifier.size(28.dp))
                }
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(CircleShape)
                        .background(Brush.linearGradient(listOf(LzCrimson, Color(0xFFD61F45))))
                        .clickable(onClick = onPlayPause),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        if (state.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = stringResource(R.string.cd_play_pause),
                        tint = Color.White,
                        modifier = Modifier.size(28.dp),
                    )
                }
                IconButton(onClick = onNext) {
                    Icon(Icons.Rounded.SkipNext, stringResource(R.string.cd_next), tint = Color.White, modifier = Modifier.size(28.dp))
                }
                IconButton(onClick = onLoop) {
                    Icon(
                        if (state.loopMode == LoopMode.ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                        contentDescription = stringResource(R.string.cd_loop),
                        tint = when (state.loopMode) {
                            LoopMode.OFF -> Color.White.copy(0.7f)
                            LoopMode.ALL -> LzCrimson
                            LoopMode.ONE -> LzIceBlue
                        },
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color.White.copy(0.14f),
                    modifier = Modifier.clickable(onClick = onLike),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            if (state.isCurrentLiked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            contentDescription = stringResource(R.string.cd_like),
                            tint = if (state.isCurrentLiked) LzCrimson else Color.White,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Me gusta", style = MaterialTheme.typography.labelMedium, color = Color.White)
                    }
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color.White.copy(0.14f),
                    modifier = Modifier.clickable(onClick = onSkip3),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Rounded.FastForward, stringResource(R.string.cd_skip_3), tint = Color.White, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Saltar +3", style = MaterialTheme.typography.labelMedium, color = Color.White)
                    }
                }
            }
        }
    }
}

@Composable
fun QuickPanelNotificationPreview(
    state: PlaybackState,
    onOpenPlayer: () -> Unit,
    onPrev: () -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onLoop: () -> Unit,
    onSkip3: () -> Unit,
    onClose: () -> Unit = {},
) {
    val bgBitmap = rememberWidgetBgBitmap(state.widgetConfig.copy(cornerRadiusDp = 18), 520, 140)
    val track = state.currentTrack
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(82.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(Color(0xFF131622)),
    ) {
        bgBitmap?.let {
            Image(
                bitmap = it.asImageBitmap(),
                contentDescription = null,
                contentScale = ContentScale.FillBounds,
                modifier = Modifier.fillMaxSize(),
            )
        }
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TrackCoverImage(
                artUri = track?.albumArtUri,
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = onOpenPlayer),
            )
            Spacer(Modifier.width(10.dp))
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clickable(onClick = onOpenPlayer),
            ) {
                Text(
                    track?.title ?: stringResource(R.string.widget_no_track),
                    style = MaterialTheme.typography.labelLarge,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    track?.artist ?: "Panel rápido",
                    style = MaterialTheme.typography.labelSmall,
                    color = LzTextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(5.dp))
                GradientProgressBar(state.progressFraction, heightDp = 3)
            }
            CompactWidgetIcon(onPrev, R.string.cd_prev) {
                Icon(Icons.Rounded.SkipPrevious, null, tint = Color.White, modifier = Modifier.size(18.dp))
            }
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(Brush.linearGradient(listOf(LzCrimson, Color(0xFFD61F45))))
                    .clickable(onClick = onPlayPause),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    if (state.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = stringResource(R.string.cd_play_pause),
                    tint = Color.White,
                    modifier = Modifier.size(19.dp),
                )
            }
            CompactWidgetIcon(onNext, R.string.cd_next) {
                Icon(Icons.Rounded.SkipNext, null, tint = Color.White, modifier = Modifier.size(18.dp))
            }
            CompactWidgetIcon(onLoop, R.string.cd_loop) {
                Icon(
                    if (state.loopMode == LoopMode.ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                    null,
                    tint = if (state.loopMode == LoopMode.OFF) Color.White.copy(0.65f) else LzCrimson,
                    modifier = Modifier.size(16.dp),
                )
            }
            CompactWidgetIcon(onSkip3, R.string.cd_skip_3) {
                Icon(Icons.Rounded.FastForward, null, tint = Color.White, modifier = Modifier.size(16.dp))
            }
            CompactWidgetIcon(onClose, R.string.cd_close) {
                Icon(
                    Icons.Rounded.Close,
                    contentDescription = null,
                    tint = Color.White.copy(0.75f),
                    modifier = Modifier.size(16.dp),
                )
            }
        }
    }
}

@Composable
fun LockScreenWidgetPreview(
    state: PlaybackState,
    onPrev: () -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onLoop: () -> Unit,
    onLike: () -> Unit,
    onSkip3: () -> Unit,
) {
    val context = LocalContext.current
    var blurBg by remember { mutableStateOf<Bitmap?>(null) }
    val track = state.currentTrack
    LaunchedEffect(track?.id) {
        blurBg = withContext(Dispatchers.Default) {
            val cover = BitmapEffects.loadTrackCover(context, track, 220)
            BitmapEffects.renderBlurredCoverBackground(cover, 480, 220, 38f)
        }
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(176.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(Color(0xFF100E1B)),
    ) {
        blurBg?.let {
            Image(
                bitmap = it.asImageBitmap(),
                contentDescription = null,
                contentScale = ContentScale.FillBounds,
                modifier = Modifier.fillMaxSize(),
            )
        }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                TrackCoverImage(
                    artUri = track?.albumArtUri,
                    modifier = Modifier.size(62.dp).clip(RoundedCornerShape(14.dp)),
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "PANTALLA DE BLOQUEO",
                        style = MaterialTheme.typography.labelSmall,
                        color = LzCrimson,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        track?.title ?: stringResource(R.string.widget_no_track),
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        track?.artist ?: stringResource(R.string.widget_tap_open),
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(0.82f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                IconButton(onClick = onLike) {
                    Icon(
                        if (state.isCurrentLiked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        stringResource(R.string.cd_like),
                        tint = if (state.isCurrentLiked) LzCrimson else Color.White,
                    )
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(formatTimeMs(state.positionMs), style = MaterialTheme.typography.labelSmall, color = Color.White.copy(0.85f))
                Spacer(Modifier.width(8.dp))
                GradientProgressBar(state.progressFraction, modifier = Modifier.weight(1f), heightDp = 4)
                Spacer(Modifier.width(8.dp))
                Text(formatTimeMs(state.durationMs), style = MaterialTheme.typography.labelSmall, color = Color.White.copy(0.85f))
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onLoop) {
                    Icon(
                        if (state.loopMode == LoopMode.ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                        stringResource(R.string.cd_loop),
                        tint = if (state.loopMode == LoopMode.OFF) Color.White.copy(0.75f) else LzCrimson,
                    )
                }
                IconButton(onClick = onPrev) {
                    Icon(Icons.Rounded.SkipPrevious, stringResource(R.string.cd_prev), tint = Color.White, modifier = Modifier.size(26.dp))
                }
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(Brush.linearGradient(listOf(LzCrimson, Color(0xFFD61F45))))
                        .clickable(onClick = onPlayPause),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        if (state.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        stringResource(R.string.cd_play_pause),
                        tint = Color.White,
                        modifier = Modifier.size(25.dp),
                    )
                }
                IconButton(onClick = onNext) {
                    Icon(Icons.Rounded.SkipNext, stringResource(R.string.cd_next), tint = Color.White, modifier = Modifier.size(26.dp))
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color.White.copy(0.16f),
                    modifier = Modifier.clickable(onClick = onSkip3),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Rounded.FastForward, stringResource(R.string.cd_skip_3), tint = Color.White, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(3.dp))
                        Text("+3", style = MaterialTheme.typography.labelSmall, color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun CompactWidgetIcon(
    onClick: () -> Unit,
    cd: Int,
    content: @Composable () -> Unit,
) {
    val label = stringResource(cd)
    Box(
        modifier = Modifier
            .size(26.dp)
            .clip(CircleShape)
            .clickable(onClickLabel = label, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}

@Composable
fun GradientProgressBar(
    progress: Float,
    modifier: Modifier = Modifier,
    heightDp: Int = 4,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(heightDp.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(Color.White.copy(alpha = 0.24f)),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(progress.coerceIn(0f, 1f))
                .height(heightDp.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(Brush.horizontalGradient(listOf(LzCrimson, LzIceBlue))),
        )
    }
}
