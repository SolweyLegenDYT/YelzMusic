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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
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
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.MusicNote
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
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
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

private enum class HomeChip(val label: String) {
    ALL("Todo"),
    MUSIC("Música"),
    PLAYLISTS("Playlists"),
}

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
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surface)
                .border(1.5.dp, MaterialTheme.colorScheme.primary, CircleShape)
                .clickable(onClick = onProfileClick),
            contentAlignment = Alignment.Center,
        ) {
            if (photoBmp != null) {
                Image(photoBmp.asImageBitmap(), "Foto de perfil", contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            } else {
                Icon(Icons.Rounded.Person, "Perfil", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(24.dp))
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            YelzNeonTitle(
                text = YelzStrings.greeting(state.appearance.language, state.profile.name),
                style = MaterialTheme.typography.headlineMedium,
            )
            if (state.profile.discordDisplayName.isNotBlank()) {
                Text(
                    text = "Discord: ${state.profile.discordDisplayName}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.secondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        IconButton(onClick = onNotificationsClick) {
            Icon(Icons.Rounded.Notifications, "Notificaciones", tint = MaterialTheme.colorScheme.onBackground)
        }
        IconButton(onClick = onSettingsClick) {
            Icon(Icons.Rounded.Settings, "Diseño y ajustes", tint = MaterialTheme.colorScheme.onBackground)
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
    var selectedChip by remember { mutableStateOf(HomeChip.ALL) }
    val recommended = remember(state.allTracks) { state.allTracks.shuffled().take(12) }
    val topPlayed = remember(state.allTracks, state.trackStats) {
        state.allTracks.sortedByDescending { state.trackStats[it.id]?.playCount ?: 0 }.take(12)
    }
    val artists = remember(state.allTracks) {
        state.allTracks.groupBy { it.artist }.entries.sortedByDescending { it.value.size }.take(12)
    }
    val quickItems = remember(state.playlists, state.allTracks) {
        val fromPl = state.playlists.take(4).mapIndexed { idx, pl ->
            QuickTileData(
                id = "pl_${pl.id}",
                title = pl.name,
                artUri = state.allTracks.firstOrNull { it.id in pl.trackIds }?.albumArtUri,
                coverFile = pl.coverUri?.takeIf { !pl.isVideoCover && File(it).exists() },
                isLikedTile = pl.id == "liked",
                onClick = { onSelectPlaylistAndOpen(idx) },
            )
        }
        val extraTracks = state.allTracks.take((6 - fromPl.size).coerceAtLeast(0)).map { tr ->
            QuickTileData(
                id = "tr_${tr.id}",
                title = tr.title,
                artUri = tr.albumArtUri,
                coverFile = null,
                isLikedTile = false,
                onClick = { onPlayTrackById(tr.id); onOpenNowPlaying() },
            )
        }
        (fromPl + extraTracks).take(6)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = if (state.currentTrack != null) 112.dp else 24.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        item {
            Column {
                YelzTopHeader(
                    state = state,
                    onProfileClick = onOpenProfile,
                    onNotificationsClick = onOpenNotifications,
                    onSettingsClick = onOpenAppearance,
                )
                // Spotify-style top filter pills
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(HomeChip.entries) { chip ->
                        val active = chip == selectedChip
                        FilterChip(
                            selected = active,
                            onClick = { selectedChip = chip },
                            label = { Text(chip.label, fontWeight = if (active) FontWeight.Bold else FontWeight.Medium) },
                            shape = CircleShape,
                            border = null,
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = Color.White,
                                containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.78f),
                                labelColor = MaterialTheme.colorScheme.onSurface,
                            ),
                        )
                    }
                    item {
                        FilterChip(
                            selected = false,
                            onClick = onOpenAppearance,
                            label = { Text("Diseño Neon") },
                            shape = CircleShape,
                            border = null,
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.78f),
                                labelColor = MaterialTheme.colorScheme.onSurface,
                            ),
                        )
                    }
                    item {
                        FilterChip(
                            selected = false,
                            onClick = onOpenWidgets,
                            leadingIcon = { Icon(Icons.Rounded.Widgets, null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.secondary) },
                            label = { Text("Widgets") },
                            shape = CircleShape,
                            border = null,
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.78f),
                                labelColor = MaterialTheme.colorScheme.onSurface,
                            ),
                        )
                    }
                }
            }
        }

        // Signature Spotify 2x3 quick-access tile grid
        if (quickItems.isNotEmpty() && selectedChip != HomeChip.MUSIC) {
            item {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    quickItems.chunked(2).forEach { rowItems ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            rowItems.forEach { item ->
                                SpotifyQuickTile(item = item, modifier = Modifier.weight(1f))
                            }
                            if (rowItems.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }
        }

        if (state.allTracks.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.86f),
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                ) {
                    Row(
                        modifier = Modifier.padding(18.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(Brush.linearGradient(listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.secondary))),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Rounded.MusicNote, null, tint = Color.White, modifier = Modifier.size(28.dp))
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Escanea tu música local", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                            Text(
                                "Abre Biblioteca para cargar MP3, WAV, M4A, FLAC, OGG y AAC desde tu celular.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        } else {
            if (selectedChip != HomeChip.PLAYLISTS) {
                item {
                    SpotifySectionHeader("Hecho para ti")
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        items(recommended, key = { it.id }) { track ->
                            SpotifyMediaCard(
                                track = track,
                                isLiked = track.id in state.likedIds,
                                cornerDp = state.appearance.shapeStyle.cornerDp.coerceAtMost(16),
                                onPlay = { onPlayTrackById(track.id); onOpenNowPlaying() },
                                onLike = { onToggleLike(track.id) },
                                onAddToPlaylist = { onAddToPlaylist(track) },
                                onShare = { onShareTrack(track) },
                            )
                        }
                    }
                }

                item {
                    SpotifySectionHeader("Tus más escuchadas")
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        items(topPlayed, key = { "top_${it.id}" }) { track ->
                            SpotifyMediaCard(
                                track = track,
                                isLiked = track.id in state.likedIds,
                                cornerDp = state.appearance.shapeStyle.cornerDp.coerceAtMost(16),
                                onPlay = { onPlayTrackById(track.id); onOpenNowPlaying() },
                                onLike = { onToggleLike(track.id) },
                                onAddToPlaylist = { onAddToPlaylist(track) },
                                onShare = { onShareTrack(track) },
                            )
                        }
                    }
                }
            }

            if (selectedChip != HomeChip.MUSIC) {
                item {
                    SpotifySectionHeader("Tus playlists")
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        itemsIndexed(state.playlists) { idx, pl ->
                            SpotifyPlaylistCard(
                                pl = pl,
                                firstArt = state.allTracks.firstOrNull { it.id in pl.trackIds }?.albumArtUri,
                                cornerDp = state.appearance.shapeStyle.cornerDp.coerceAtMost(16),
                                onClick = { onSelectPlaylistAndOpen(idx) },
                            )
                        }
                    }
                }
            }

            item {
                SpotifySectionHeader("Artistas populares")
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    items(artists, key = { it.key }) { (artist, items) ->
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .width(112.dp)
                                .clickable { items.firstOrNull()?.let { onPlayTrackById(it.id); onOpenNowPlaying() } },
                        ) {
                            TrackCoverImage(
                                artUri = items.firstOrNull()?.albumArtUri,
                                modifier = Modifier.size(106.dp).clip(CircleShape),
                            )
                            Spacer(Modifier.height(8.dp))
                            Text(
                                artist,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onBackground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center,
                            )
                            Text(
                                "Artista · ${items.size}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }
    }
}

private data class QuickTileData(
    val id: String,
    val title: String,
    val artUri: String?,
    val coverFile: String?,
    val isLikedTile: Boolean,
    val onClick: () -> Unit,
)

@Composable
private fun SpotifyQuickTile(item: QuickTileData, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.80f),
        modifier = modifier
            .height(58.dp)
            .clickable(onClick = item.onClick),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier.size(58.dp).background(
                    if (item.isLikedTile) Brush.linearGradient(listOf(Color(0xFF450AF5), Color(0xFF8E8EE5)))
                    else Brush.linearGradient(listOf(MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.surface))
                ),
                contentAlignment = Alignment.Center,
            ) {
                when {
                    item.coverFile != null -> {
                        val bmp = remember(item.coverFile) { runCatching { BitmapFactory.decodeFile(item.coverFile) }.getOrNull() }
                        if (bmp != null) Image(bmp.asImageBitmap(), item.title, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                    }
                    item.isLikedTile -> Icon(Icons.Rounded.Favorite, item.title, tint = Color.White, modifier = Modifier.size(24.dp))
                    else -> TrackCoverImage(item.artUri, modifier = Modifier.fillMaxSize())
                }
            }
            Text(
                text = item.title,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 10.dp).weight(1f),
            )
        }
    }
}

@Composable
private fun SpotifySectionHeader(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.headlineMedium,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onBackground,
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 12.dp),
    )
}

@Composable
private fun SpotifyMediaCard(
    track: Track,
    isLiked: Boolean,
    cornerDp: Int,
    onPlay: () -> Unit,
    onLike: () -> Unit,
    onAddToPlaylist: () -> Unit,
    onShare: () -> Unit,
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val artShape = RoundedCornerShape(cornerDp.dp.coerceAtLeast(8.dp))
    Column(
        modifier = Modifier
            .width(156.dp)
            .clickable(onClick = onPlay),
    ) {
        Box(modifier = Modifier.size(156.dp)) {
            TrackCoverImage(
                artUri = track.albumArtUri,
                modifier = Modifier.fillMaxSize().clip(artShape),
            )
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(8.dp)
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary)
                    .clickable(onClick = onPlay),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Rounded.PlayArrow, "Reproducir ${track.title}", tint = Color.White, modifier = Modifier.size(24.dp))
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.Top) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    track.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    track.artist,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Box {
                IconButton(onClick = { menuExpanded = true }) {
                    Icon(Icons.Rounded.MoreVert, "Opciones", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
                }
                DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                    DropdownMenuItem(text = { Text("Reproducir") }, onClick = { menuExpanded = false; onPlay() })
                    DropdownMenuItem(text = { Text(if (isLiked) "Quitar Me Gusta" else "Me Gusta") }, onClick = { menuExpanded = false; onLike() })
                    DropdownMenuItem(text = { Text("Agregar a playlist") }, onClick = { menuExpanded = false; onAddToPlaylist() })
                    DropdownMenuItem(text = { Text("Compartir") }, onClick = { menuExpanded = false; onShare() })
                }
            }
        }
    }
}

@Composable
private fun SpotifyPlaylistCard(
    pl: Playlist,
    firstArt: String?,
    cornerDp: Int,
    onClick: () -> Unit,
) {
    val artShape = RoundedCornerShape(cornerDp.dp.coerceAtLeast(8.dp))
    val coverBmp = remember(pl.coverUri, pl.isVideoCover) {
        if (!pl.isVideoCover && !pl.coverUri.isNullOrBlank() && File(pl.coverUri).exists()) {
            runCatching { BitmapFactory.decodeFile(pl.coverUri) }.getOrNull()
        } else null
    }
    Column(
        modifier = Modifier
            .width(152.dp)
            .clickable(onClick = onClick),
    ) {
        Box(
            modifier = Modifier
                .size(152.dp)
                .clip(artShape)
                .background(
                    if (pl.id == "liked") Brush.linearGradient(listOf(Color(0xFF450AF5), Color(0xFFC4EFD9)))
                    else Brush.linearGradient(listOf(MaterialTheme.colorScheme.primary.copy(0.8f), MaterialTheme.colorScheme.secondary.copy(0.7f)))
                ),
            contentAlignment = Alignment.Center,
        ) {
            when {
                coverBmp != null -> Image(coverBmp.asImageBitmap(), pl.name, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                pl.id == "liked" -> Icon(Icons.Rounded.Favorite, pl.name, tint = Color.White, modifier = Modifier.size(56.dp))
                firstArt != null -> TrackCoverImage(firstArt, modifier = Modifier.fillMaxSize())
                else -> Text(pl.name.take(2).uppercase(), style = MaterialTheme.typography.displaySmall, color = Color.White, fontWeight = FontWeight.Bold)
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(pl.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onBackground, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text("${pl.trackIds.size} canciones", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
    }
}

private val browseGenrePalette = listOf(
    Color(0xFFE13300), Color(0xFFDC148C), Color(0xFF006450), Color(0xFF8400E7),
    Color(0xFF1E3264), Color(0xFFE8115B), Color(0xFF503750), Color(0xFFBA5D07),
    Color(0xFF27856A), Color(0xFF777777), Color(0xFFB02897), Color(0xFF148A08),
)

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
        YelzNeonTitle("Buscar", style = MaterialTheme.typography.displaySmall, modifier = Modifier.padding(horizontal = 16.dp))
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = { Text("¿Qué quieres escuchar?") },
            leadingIcon = { Icon(Icons.Rounded.Search, "Buscar", tint = Color(0xFF181A20)) },
            trailingIcon = {
                if (query.isNotEmpty() || selectedGenre != null) {
                    IconButton(onClick = { query = ""; selectedGenre = null }) {
                        Icon(Icons.Rounded.Close, "Limpiar búsqueda", tint = Color(0xFF181A20))
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(10.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = Color.White,
                unfocusedContainerColor = Color.White.copy(alpha = 0.94f),
                focusedTextColor = Color(0xFF121318),
                unfocusedTextColor = Color(0xFF121318),
                focusedPlaceholderColor = Color(0xFF5A6072),
                unfocusedPlaceholderColor = Color(0xFF5A6072),
                focusedBorderColor = MaterialTheme.colorScheme.primary,
                unfocusedBorderColor = Color.Transparent,
            ),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        )
        Spacer(Modifier.height(14.dp))

        if (query.isBlank() && selectedGenre == null) {
            Text(
                "Explorar todo",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
            )
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = if (state.currentTrack != null) 112.dp else 20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(YelzDesignCatalog.genres.chunked(2)) { pair ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        pair.forEach { genre ->
                            val colorIdx = YelzDesignCatalog.genres.indexOf(genre).coerceAtLeast(0)
                            val tileColor = browseGenrePalette[colorIdx % browseGenrePalette.size]
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(96.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(tileColor)
                                    .clickable { selectedGenre = genre },
                            ) {
                                Text(
                                    genre,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    modifier = Modifier.padding(14.dp),
                                )
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .offset(x = 12.dp, y = 10.dp)
                                        .size(58.dp)
                                        .rotate(24f)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(Color.White.copy(alpha = 0.22f)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(Icons.Rounded.GraphicEq, null, tint = Color.White.copy(0.9f), modifier = Modifier.size(28.dp))
                                }
                            }
                        }
                    }
                }
            }
        } else {
            if (selectedGenre != null) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilterChip(
                        selected = true,
                        onClick = { selectedGenre = null },
                        label = { Text(selectedGenre!!) },
                        trailingIcon = { Icon(Icons.Rounded.Close, "Quitar filtro", modifier = Modifier.size(16.dp)) },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = MaterialTheme.colorScheme.primary, selectedLabelColor = Color.White, selectedTrailingIconColor = Color.White),
                    )
                    Text("${results.size} resultados", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Spacer(Modifier.height(6.dp))
            }
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = if (state.currentTrack != null) 112.dp else 20.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                items(results, key = { it.id }) { track ->
                    val isCurrent = state.currentTrack?.id == track.id
                    val isLiked = track.id in state.likedIds
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onPlayTrackById(track.id); onOpenNowPlaying() }
                            .padding(vertical = 8.dp, horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        TrackCoverImage(track.albumArtUri, modifier = Modifier.size(52.dp).clip(RoundedCornerShape(6.dp)))
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                track.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onBackground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                "${track.artist} · ${track.genre} · ${formatTimeMs(track.durationMs)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        IconButton(onClick = { onAddToPlaylist(track) }) {
                            Icon(Icons.AutoMirrored.Rounded.PlaylistAdd, "Añadir a playlist", tint = MaterialTheme.colorScheme.onSurfaceVariant)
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
