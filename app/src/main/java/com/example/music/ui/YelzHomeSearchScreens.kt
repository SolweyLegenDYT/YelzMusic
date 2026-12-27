package com.example.music.ui

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.music.model.PlaybackState
import com.example.music.model.Playlist
import com.example.music.model.Track
import com.example.music.model.YelzDesignCatalog
import com.example.music.model.YelzStrings
import com.example.music.model.formatTimeMs
import com.example.ui.theme.YelzNeonTitle
import java.io.File

@Composable
fun YelzTopHeader(
    state: PlaybackState,
    onProfileClick: () -> Unit,
    onNotificationsClick: () -> Unit,
    onSettingsClick: () -> Unit,
) {
    val photoBmp = remember(state.profile.photoPath) {
        state.profile.photoPath?.let { p -> if (File(p).exists()) runCatching { BitmapFactory.decodeFile(p) }.getOrNull() else null }
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(46.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surface)
                .border(1.5.dp, MaterialTheme.colorScheme.primary, CircleShape)
                .clickable(onClick = onProfileClick),
            contentAlignment = Alignment.Center,
        ) {
            if (photoBmp != null) {
                Image(photoBmp.asImageBitmap(), "Foto de perfil", contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            } else {
                Icon(Icons.Rounded.Person, "Perfil", tint = MaterialTheme.colorScheme.primary)
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            YelzNeonTitle(
                text = YelzStrings.greeting(state.appearance.language, state.profile.name),
                style = MaterialTheme.typography.titleLarge,
            )
            Text(
                text = if (state.allTracks.isNotEmpty()) "${state.allTracks.size} canciones en Yelz Music" else "Escanea tu música local",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        IconButton(onClick = onNotificationsClick) {
            Icon(Icons.Rounded.Notifications, "Notificaciones", tint = MaterialTheme.colorScheme.onBackground)
        }
        IconButton(onClick = onSettingsClick) {
            Icon(Icons.Rounded.Settings, "Ajustes", tint = MaterialTheme.colorScheme.onBackground)
        }
    }
}

@Composable
fun YelzHomeScreen(
    state: PlaybackState,
    onPlayTrackById: (String) -> Unit,
    onOpenNowPlaying: () -> Unit,
    onToggleLike: (String) -> Unit,
    onAddToPlaylist: (Track) -> Unit,
    onShareTrack: (Track) -> Unit,
    onSelectPlaylistAndOpen: (Int) -> Unit,
    onOpenWidgets: () -> Unit,
    onOpenAppearance: () -> Unit,
    onOpenProfile: () -> Unit,
    onOpenNotifications: () -> Unit,
) {
    val recommended = remember(state.allTracks) { state.allTracks.shuffled().take(12) }
    val topPlayed = remember(state.allTracks, state.trackStats) {
        state.allTracks.sortedByDescending { state.trackStats[it.id]?.playCount ?: 0 }.take(12)
    }
    val artists = remember(state.allTracks) {
        state.allTracks.groupBy { it.artist }.entries.sortedByDescending { it.value.size }.take(12)
    }
    val corner = state.appearance.shapeStyle.cornerDp.dp

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = if (state.currentTrack != null) 96.dp else 20.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        item {
            YelzTopHeader(
                state = state,
                onProfileClick = onOpenProfile,
                onNotificationsClick = onOpenNotifications,
                onSettingsClick = onOpenAppearance,
            )
        }

        // Quick Action Pills (Widgets + Diseño)
        item {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(corner),
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.22f),
                    modifier = Modifier
                        .weight(1f)
                        .border(1.dp, MaterialTheme.colorScheme.primary.copy(0.6f), RoundedCornerShape(corner))
                        .clickable(onClick = onOpenAppearance),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        YelzLogoBadge(state.appearance, size = 32.dp)
                        Column {
                            Text("Diseño Neon", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onBackground)
                            Text("30 fuentes · colores", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
                Surface(
                    shape = RoundedCornerShape(corner),
                    color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.20f),
                    modifier = Modifier
                        .weight(1f)
                        .border(1.dp, MaterialTheme.colorScheme.secondary.copy(0.55f), RoundedCornerShape(corner))
                        .clickable(onClick = onOpenWidgets),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(Icons.Rounded.Widgets, "Widgets", tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(28.dp))
                        Column {
                            Text("Widgets", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onBackground)
                            Text("5 tamaños + bloqueo", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }

        if (state.allTracks.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(corner),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp).border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(corner)),
                ) {
                    Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Agrega tu música", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
                        Text(
                            "Ve a la pestaña Biblioteca para escanear MP3, WAV, M4A, FLAC, OGG y AAC de tu celular o subir carpetas completas.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        } else {
            item {
                SectionTitle("Recomendados")
                LazyRow(contentPadding = PaddingValues(horizontal = 18.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(recommended, key = { it.id }) { track ->
                        HomeSongCard(
                            track = track,
                            isLiked = track.id in state.likedIds,
                            cornerDp = state.appearance.shapeStyle.cornerDp,
                            onPlay = { onPlayTrackById(track.id); onOpenNowPlaying() },
                            onLike = { onToggleLike(track.id) },
                            onAddToPlaylist = { onAddToPlaylist(track) },
                            onShare = { onShareTrack(track) },
                        )
                    }
                }
            }

            item {
                SectionTitle("Más Reproducidos")
                LazyRow(contentPadding = PaddingValues(horizontal = 18.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(topPlayed, key = { "top_${it.id}" }) { track ->
                        HomeSongCard(
                            track = track,
                            isLiked = track.id in state.likedIds,
                            cornerDp = state.appearance.shapeStyle.cornerDp,
                            onPlay = { onPlayTrackById(track.id); onOpenNowPlaying() },
                            onLike = { onToggleLike(track.id) },
                            onAddToPlaylist = { onAddToPlaylist(track) },
                            onShare = { onShareTrack(track) },
                        )
                    }
                }
            }

            item {
                SectionTitle("Playlists")
                LazyRow(contentPadding = PaddingValues(horizontal = 18.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    itemsIndexed(state.playlists) { idx, pl ->
                        PlaylistMiniCard(pl = pl, cornerDp = state.appearance.shapeStyle.cornerDp) {
                            onSelectPlaylistAndOpen(idx)
                        }
                    }
                }
            }

            item {
                SectionTitle("Artistas")
                LazyRow(contentPadding = PaddingValues(horizontal = 18.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    items(artists, key = { it.key }) { (artist, items) ->
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.width(88.dp).clickable {
                                items.firstOrNull()?.let { onPlayTrackById(it.id); onOpenNowPlaying() }
                            },
                        ) {
                            TrackCoverImage(
                                artUri = items.firstOrNull()?.albumArtUri,
                                modifier = Modifier
                                    .size(78.dp)
                                    .clip(CircleShape)
                                    .border(1.5.dp, MaterialTheme.colorScheme.primary.copy(0.6f), CircleShape),
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(artist, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onBackground, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("${items.size} pistas", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleLarge,
        color = MaterialTheme.colorScheme.onBackground,
        modifier = Modifier.padding(horizontal = 18.dp, vertical = 6.dp),
    )
}

@Composable
private fun HomeSongCard(
    track: Track,
    isLiked: Boolean,
    cornerDp: Int,
    onPlay: () -> Unit,
    onLike: () -> Unit,
    onAddToPlaylist: () -> Unit,
    onShare: () -> Unit,
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(cornerDp.dp)
    Surface(
        shape = shape,
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.86f),
        modifier = Modifier
            .width(156.dp)
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(0.5f), shape)
            .clickable(onClick = onPlay),
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Box {
                TrackCoverImage(
                    artUri = track.albumArtUri,
                    modifier = Modifier.fillMaxWidth().height(132.dp).clip(RoundedCornerShape((cornerDp * 0.8f).dp)),
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(6.dp)
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary)
                        .clickable(onClick = onPlay),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Rounded.PlayArrow, "Reproducir", tint = Color.White, modifier = Modifier.size(20.dp))
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(track.title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(track.artist, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Box {
                    IconButton(onClick = { menuExpanded = true }) {
                        Icon(Icons.Rounded.MoreVert, "Opciones", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                        DropdownMenuItem(text = { Text("Reproducir") }, onClick = { menuExpanded = false; onPlay() })
                        DropdownMenuItem(
                            text = { Text(if (isLiked) "Quitar Me Gusta" else "Me Gusta") },
                            onClick = { menuExpanded = false; onLike() },
                        )
                        DropdownMenuItem(text = { Text("Agregar a playlist") }, onClick = { menuExpanded = false; onAddToPlaylist() })
                        DropdownMenuItem(text = { Text("Compartir") }, onClick = { menuExpanded = false; onShare() })
                    }
                }
            }
        }
    }
}

@Composable
private fun PlaylistMiniCard(pl: Playlist, cornerDp: Int, onClick: () -> Unit) {
    val shape = RoundedCornerShape(cornerDp.dp)
    Surface(
        shape = shape,
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.86f),
        modifier = Modifier
            .width(142.dp)
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(0.45f), shape)
            .clickable(onClick = onClick),
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            val coverBmp = remember(pl.coverUri, pl.isVideoCover) {
                if (!pl.isVideoCover && !pl.coverUri.isNullOrBlank() && File(pl.coverUri).exists()) {
                    runCatching { BitmapFactory.decodeFile(pl.coverUri) }.getOrNull()
                } else null
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(92.dp)
                    .clip(RoundedCornerShape((cornerDp * 0.7f).dp))
                    .background(Brush.linearGradient(listOf(MaterialTheme.colorScheme.primary.copy(0.6f), MaterialTheme.colorScheme.secondary.copy(0.6f)))),
                contentAlignment = Alignment.Center,
            ) {
                if (coverBmp != null) {
                    Image(coverBmp.asImageBitmap(), pl.name, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                } else {
                    Text(pl.name.take(2).uppercase(), style = MaterialTheme.typography.headlineMedium, color = Color.White, fontWeight = FontWeight.Bold)
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(pl.name, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text("${pl.trackIds.size} canciones", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
fun YelzSearchScreen(
    state: PlaybackState,
    onPlayTrackById: (String) -> Unit,
    onOpenNowPlaying: () -> Unit,
    onToggleLike: (String) -> Unit,
    onAddToPlaylist: (Track) -> Unit,
) {
    var query by remember { mutableStateOf("") }
    var selectedGenre by remember { mutableStateOf<String?>(null) }

    val results = remember(state.allTracks, query, selectedGenre, state.lyricsByTrackId) {
        state.allTracks.filter { t ->
            val genreOk = selectedGenre == null || t.genre.equals(selectedGenre, ignoreCase = true)
            val lyrics = state.lyricsByTrackId[t.id].orEmpty()
            val queryOk = query.isBlank() ||
                t.title.contains(query, ignoreCase = true) ||
                t.artist.contains(query, ignoreCase = true) ||
                t.album.contains(query, ignoreCase = true) ||
                lyrics.contains(query, ignoreCase = true)
            genreOk && queryOk
        }
    }

    Column(modifier = Modifier.fillMaxSize().padding(top = 12.dp)) {
        YelzNeonTitle("Buscar", style = MaterialTheme.typography.displaySmall, modifier = Modifier.padding(horizontal = 18.dp))
        Spacer(Modifier.height(10.dp))
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = { Text("Canción, artista, álbum o letra...") },
            leadingIcon = { Icon(Icons.Rounded.Search, "Buscar") },
            singleLine = true,
            shape = RoundedCornerShape(state.appearance.shapeStyle.cornerDp.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surface,
                unfocusedContainerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                focusedBorderColor = MaterialTheme.colorScheme.primary,
                unfocusedBorderColor = MaterialTheme.colorScheme.outline,
            ),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp),
        )
        Spacer(Modifier.height(10.dp))
        LazyRow(contentPadding = PaddingValues(horizontal = 18.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            item {
                FilterChip(
                    selected = selectedGenre == null,
                    onClick = { selectedGenre = null },
                    label = { Text("Todos") },
                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = MaterialTheme.colorScheme.primary, selectedLabelColor = Color.White),
                )
            }
            items(YelzDesignCatalog.genres) { genre ->
                FilterChip(
                    selected = selectedGenre == genre,
                    onClick = { selectedGenre = if (selectedGenre == genre) null else genre },
                    label = { Text(genre) },
                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = MaterialTheme.colorScheme.primary, selectedLabelColor = Color.White),
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = if (state.currentTrack != null) 96.dp else 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(results, key = { it.id }) { track ->
                val isLiked = track.id in state.likedIds
                Surface(
                    shape = RoundedCornerShape(state.appearance.shapeStyle.cornerDp.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                    modifier = Modifier.fillMaxWidth().clickable { onPlayTrackById(track.id); onOpenNowPlaying() },
                ) {
                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        TrackCoverImage(track.albumArtUri, modifier = Modifier.size(50.dp).clip(RoundedCornerShape(12.dp)))
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(track.title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("${track.artist} · ${track.genre} · ${formatTimeMs(track.durationMs)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        IconButton(onClick = { onToggleLike(track.id) }) {
                            Icon(
                                if (isLiked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                "Me Gusta",
                                tint = if (isLiked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }
}
