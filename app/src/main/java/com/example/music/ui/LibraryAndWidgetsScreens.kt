package com.example.music.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddToHomeScreen
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.music.model.PlaybackState
import com.example.music.model.Track
import com.example.music.model.formatTimeMs
import com.example.ui.theme.LzCrimson
import com.example.ui.theme.LzIceBlue
import com.example.ui.theme.LzObsidian
import com.example.ui.theme.LzOutline
import com.example.ui.theme.LzSurfaceDark
import com.example.ui.theme.LzSurfaceVariant
import com.example.ui.theme.LzTextPrimary
import com.example.ui.theme.LzTextSecondary

@Composable
fun LibraryScreen(
    state: PlaybackState,
    hasAudioPermission: Boolean,
    onRequestPermissionAndScan: () -> Unit,
    onImportFiles: () -> Unit,
    onSelectPlaylist: (Int) -> Unit,
    onCreatePlaylistClick: () -> Unit,
    onAddTrackToPlaylist: (Track) -> Unit,
    onPlayTrack: (Int) -> Unit,
    onToggleLike: (String) -> Unit,
    onOpenNowPlaying: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onNext: () -> Unit,
) {
    var query by remember { mutableStateOf("") }
    val queue = state.queueTracks
    val filtered = remember(queue, query) {
        if (query.isBlank()) queue.mapIndexed { idx, t -> idx to t }
        else queue.mapIndexedNotNull { idx, t ->
            if (t.title.contains(query, ignoreCase = true) ||
                t.artist.contains(query, ignoreCase = true) ||
                t.album.contains(query, ignoreCase = true)
            ) idx to t else null
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF190C18), LzObsidian, LzObsidian)
                )
            ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp)
                .align(Alignment.TopCenter),
        ) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "Lz Music",
                        style = MaterialTheme.typography.displaySmall,
                        color = LzTextPrimary,
                    )
                    Text(
                        "${state.allTracks.size} canciones en tu dispositivo",
                        style = MaterialTheme.typography.bodyMedium,
                        color = LzTextSecondary,
                    )
                }
                IconButton(
                    onClick = onImportFiles,
                    modifier = Modifier.testTag("library_import_button"),
                ) {
                    Icon(
                        Icons.Rounded.FolderOpen,
                        contentDescription = stringResource(R.string.cd_import_audio),
                        tint = LzIceBlue,
                    )
                }
                IconButton(
                    onClick = onRequestPermissionAndScan,
                    modifier = Modifier.testTag("library_scan_button"),
                ) {
                    if (state.isScanning) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color = LzCrimson,
                            strokeWidth = 2.dp,
                        )
                    } else {
                        Icon(
                            Icons.Rounded.Refresh,
                            contentDescription = stringResource(R.string.cd_scan_music),
                            tint = LzCrimson,
                        )
                    }
                }
            }

            // Search bar
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Buscar canción, artista o álbum...") },
                leadingIcon = { Icon(Icons.Rounded.Search, null, tint = LzTextSecondary) },
                singleLine = true,
                shape = RoundedCornerShape(18.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = LzSurfaceVariant,
                    unfocusedContainerColor = LzSurfaceDark,
                    focusedBorderColor = LzCrimson,
                    unfocusedBorderColor = LzOutline,
                    focusedTextColor = LzTextPrimary,
                    unfocusedTextColor = LzTextPrimary,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .testTag("library_search_input"),
            )

            Spacer(Modifier.height(10.dp))

            // Playlist Chips + Create new playlist
            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                itemsIndexed(state.playlists) { idx, pl ->
                    val selected = idx == state.currentPlaylistIndex
                    FilterChip(
                        selected = selected,
                        onClick = { onSelectPlaylist(idx) },
                        label = { Text("${pl.name} (${pl.trackIds.size})") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = LzCrimson,
                            selectedLabelColor = Color.White,
                            containerColor = LzSurfaceVariant,
                            labelColor = LzTextSecondary,
                        ),
                        border = null,
                    )
                }
                item {
                    FilterChip(
                        selected = false,
                        onClick = onCreatePlaylistClick,
                        label = { Text("Playlist") },
                        leadingIcon = {
                            Icon(
                                Icons.Rounded.Add,
                                contentDescription = "Crear nueva playlist",
                                tint = LzIceBlue,
                                modifier = Modifier.size(18.dp),
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = LzSurfaceDark,
                            labelColor = LzIceBlue,
                        ),
                        border = null,
                    )
                }
            }

            Spacer(Modifier.height(6.dp))

            // Track list or empty permission banner
            if (state.allTracks.isEmpty()) {
                EmptyLibraryState(
                    hasPermission = hasAudioPermission,
                    onScan = onRequestPermissionAndScan,
                    onImport = onImportFiles,
                    modifier = Modifier.weight(1f),
                )
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = 6.dp,
                        bottom = if (state.currentTrack != null) 92.dp else 16.dp,
                    ),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    itemsIndexed(filtered, key = { _, pair -> pair.second.id }) { _, (origIdx, track) ->
                        val isCurrent = state.currentTrack?.id == track.id
                        TrackRowItem(
                            track = track,
                            isCurrent = isCurrent,
                            isPlaying = isCurrent && state.isPlaying,
                            isLiked = track.id in state.likedIds,
                            onClick = {
                                onPlayTrack(origIdx)
                                onOpenNowPlaying()
                            },
                            onToggleLike = { onToggleLike(track.id) },
                            onAddToPlaylist = { onAddTrackToPlaylist(track) },
                        )
                    }
                }
            }
        }

        // Mini player bar
        if (state.currentTrack != null) {
            MiniPlayerBar(
                state = state,
                onClick = onOpenNowPlaying,
                onTogglePlayPause = onTogglePlayPause,
                onNext = onNext,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = 14.dp, vertical = 10.dp)
                    .widthIn(max = 620.dp),
            )
        }
    }
}

@Composable
private fun EmptyLibraryState(
    hasPermission: Boolean,
    onScan: () -> Unit,
    onImport: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            modifier = Modifier
                .size(84.dp)
                .clip(RoundedCornerShape(26.dp))
                .background(LzSurfaceVariant)
                .border(1.dp, LzOutline, RoundedCornerShape(26.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Rounded.MusicNote, null, tint = LzCrimson, modifier = Modifier.size(42.dp))
        }
        Spacer(Modifier.height(18.dp))
        Text(
            if (hasPermission) "No se encontraron canciones aún" else "Escanea la música de tu celular",
            style = MaterialTheme.typography.titleLarge,
            color = LzTextPrimary,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            if (hasPermission) {
                "Toca volver a escanear o importa archivos MP3, M4A, WAV o FLAC manualmente."
            } else {
                "Concede permiso de audio para cargar tus canciones reales y controlarlas desde tus widgets."
            },
            style = MaterialTheme.typography.bodyMedium,
            color = LzTextSecondary,
        )
        Spacer(Modifier.height(22.dp))
        Button(
            onClick = onScan,
            colors = ButtonDefaults.buttonColors(containerColor = LzCrimson),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("empty_scan_button"),
        ) {
            Icon(Icons.Rounded.Refresh, null, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
            Text(if (hasPermission) "Volver a escanear" else "Escanear música del celular")
        }
        Spacer(Modifier.height(10.dp))
        OutlinedButton(
            onClick = onImport,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("empty_import_button"),
        ) {
            Icon(Icons.Rounded.AudioFile, null, tint = LzIceBlue, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
            Text("Importar archivos de audio", color = LzTextPrimary)
        }
    }
}

@Composable
private fun TrackRowItem(
    track: Track,
    isCurrent: Boolean,
    isPlaying: Boolean,
    isLiked: Boolean,
    onClick: () -> Unit,
    onToggleLike: () -> Unit,
    onAddToPlaylist: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (isCurrent) LzCrimson.copy(alpha = 0.16f) else LzSurfaceDark,
        modifier = Modifier
            .fillMaxWidth()
            .border(
                1.dp,
                if (isCurrent) LzCrimson.copy(alpha = 0.65f) else LzOutline.copy(alpha = 0.25f),
                RoundedCornerShape(16.dp),
            )
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TrackCoverImage(
                artUri = track.albumArtUri,
                modifier = Modifier.size(50.dp).clip(RoundedCornerShape(12.dp)),
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    track.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = if (isCurrent) LzCrimson else LzTextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    "${track.artist} · ${formatTimeMs(track.durationMs)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = LzTextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (isPlaying) {
                Icon(Icons.Rounded.PlayArrow, null, tint = LzCrimson, modifier = Modifier.size(20.dp))
            }
            IconButton(onClick = onAddToPlaylist) {
                Icon(
                    Icons.AutoMirrored.Rounded.PlaylistAdd,
                    contentDescription = "Añadir a playlist",
                    tint = LzTextSecondary,
                )
            }
            IconButton(onClick = onToggleLike) {
                Icon(
                    if (isLiked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                    contentDescription = stringResource(R.string.cd_like),
                    tint = if (isLiked) LzCrimson else LzTextSecondary,
                )
            }
        }
    }
}

@Composable
private fun MiniPlayerBar(
    state: PlaybackState,
    onClick: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val track = state.currentTrack ?: return
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = Color(0xEE181B2A),
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, LzOutline, RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .testTag("mini_player_bar"),
    ) {
        Column {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TrackCoverImage(
                    artUri = track.albumArtUri,
                    modifier = Modifier.size(44.dp).clip(RoundedCornerShape(12.dp)),
                )
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        track.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = LzTextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        track.artist,
                        style = MaterialTheme.typography.labelSmall,
                        color = LzTextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                IconButton(onClick = onTogglePlayPause) {
                    Icon(
                        if (state.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = stringResource(R.string.cd_play_pause),
                        tint = Color.White,
                    )
                }
                IconButton(onClick = onNext) {
                    Icon(
                        Icons.Rounded.SkipNext,
                        contentDescription = stringResource(R.string.cd_next),
                        tint = Color.White,
                    )
                }
            }
            GradientProgressBar(state.progressFraction, heightDp = 3)
        }
    }
}

private enum class PreviewTab(val label: String) {
    W4X1("4x1"),
    W4X2("4x2"),
    W4X4("4x4"),
    PANEL("Panel"),
    LOCK("Bloqueo"),
}

@Composable
fun WidgetsCustomizerScreen(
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
    onPreviewClose: () -> Unit = {},
) {
    var selectedTab by remember { mutableStateOf(PreviewTab.W4X2) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(listOf(Color(0xFF0E182B), LzObsidian, LzObsidian))
            )
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 14.dp)
            .widthIn(max = 620.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text("Widgets Lz Music", style = MaterialTheme.typography.displaySmall, color = LzTextPrimary)
        Text(
            "Personaliza el fondo y prueba todos los botones reales para pantalla principal, panel rápido y bloqueo.",
            style = MaterialTheme.typography.bodyMedium,
            color = LzTextSecondary,
        )

        // Prominent background button
        Button(
            onClick = onOpenBackgroundSheet,
            colors = ButtonDefaults.buttonColors(containerColor = LzCrimson),
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .testTag("change_widget_bg_button"),
        ) {
            Icon(Icons.Rounded.Wallpaper, null, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(10.dp))
            Text(
                "Cambiar fondo del widget",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
        }

        // Size & Surface selector chips
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            itemsIndexed(PreviewTab.entries) { _, tab ->
                val selected = tab == selectedTab
                FilterChip(
                    selected = selected,
                    onClick = { selectedTab = tab },
                    label = { Text(tab.label) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = LzIceBlue,
                        selectedLabelColor = Color.White,
                        containerColor = LzSurfaceVariant,
                        labelColor = LzTextSecondary,
                    ),
                    border = null,
                )
            }
        }

        // Live preview area
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = LzSurfaceDark.copy(alpha = 0.7f),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, LzOutline, RoundedCornerShape(24.dp)),
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "Vista previa en vivo (${selectedTab.label}) — Fondo: ${state.widgetConfig.bgType.labelEs()}",
                    style = MaterialTheme.typography.labelMedium,
                    color = LzTextSecondary,
                )
                when (selectedTab) {
                    PreviewTab.W4X1 -> WidgetPreviewCard4x1(
                        state, onOpenPlayer, onPrev, onPlayPause, onNext, onLoop, onLike, onShuffle, onSkip3, onNextPlaylist
                    )
                    PreviewTab.W4X2 -> WidgetPreviewCard4x2(
                        state, onOpenPlayer, onPrev, onPlayPause, onNext, onLoop, onLike, onShuffle, onSkip3, onNextPlaylist
                    )
                    PreviewTab.W4X4 -> WidgetPreviewCard4x4(
                        state, onOpenPlayer, onPrev, onPlayPause, onNext, onLoop, onLike, onShuffle, onSkip3, onNextPlaylist
                    )
                    PreviewTab.PANEL -> QuickPanelNotificationPreview(
                        state, onOpenPlayer, onPrev, onPlayPause, onNext, onLoop, onSkip3, onPreviewClose
                    )
                    PreviewTab.LOCK -> LockScreenWidgetPreview(
                        state, onPrev, onPlayPause, onNext, onLoop, onLike, onSkip3
                    )
                }
            }
        }

        // Add to Home Screen section
        Text("Añadir a tu celular", style = MaterialTheme.typography.titleLarge, color = LzTextPrimary)

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            WidgetSize.entries.forEach { size ->
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = LzSurfaceVariant,
                    modifier = Modifier
                        .weight(1f)
                        .border(1.dp, LzOutline, RoundedCornerShape(16.dp))
                        .clickable { onPinWidget(size) }
                        .testTag("pin_${size.name.lowercase()}"),
                ) {
                    Column(
                        modifier = Modifier.padding(vertical = 14.dp, horizontal = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(Icons.Rounded.AddToHomeScreen, null, tint = LzIceBlue, modifier = Modifier.size(22.dp))
                        Text(
                            size.label.removePrefix("Lz Music "),
                            style = MaterialTheme.typography.titleMedium,
                            color = LzTextPrimary,
                        )
                        Text("Añadir", style = MaterialTheme.typography.labelSmall, color = LzTextSecondary)
                    }
                }
            }
        }

        // Quick Panel & Lock Screen Notification activation
        Button(
            onClick = onActivateNotification,
            colors = ButtonDefaults.buttonColors(containerColor = LzSurfaceVariant),
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .border(1.dp, LzIceBlue.copy(alpha = 0.65f), RoundedCornerShape(18.dp))
                .testTag("activate_notif_widget_button"),
        ) {
            Icon(Icons.Rounded.NotificationsActive, null, tint = LzIceBlue)
            Spacer(Modifier.width(10.dp))
            Text("Activar en Panel Rápido y Bloqueo", color = LzTextPrimary)
        }

        Spacer(Modifier.height(16.dp))
    }
}
