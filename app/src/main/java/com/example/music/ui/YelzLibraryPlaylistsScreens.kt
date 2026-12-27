package com.example.music.ui

import android.graphics.BitmapFactory
import android.widget.VideoView
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.AlertDialog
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.viewinterop.AndroidView
import com.example.music.model.PlaybackState
import com.example.music.model.Playlist
import com.example.music.model.Track
import com.example.music.model.formatTimeMs
import com.example.ui.theme.YelzNeonTitle
import java.io.File

private enum class LibraryFilter(val label: String) {
    ALL("Todas"),
    LIKED("Me Gusta"),
    TOP("Top 100"),
    UNPLAYED("No Reproducidas"),
    HISTORY("Historial"),
}

@Composable
fun YelzLibraryTabScreen(
    state: PlaybackState,
    hasAudioPermission: Boolean,
    onScan: () -> Unit,
    onImportFiles: () -> Unit,
    onImportFolder: () -> Unit,
    onPlayTrackById: (String) -> Unit,
    onOpenNowPlaying: () -> Unit,
    onToggleLike: (String) -> Unit,
    onAddToPlaylist: (Track) -> Unit,
) {
    var filter by remember { mutableStateOf(LibraryFilter.ALL) }
    val list = remember(state.allTracks, state.likedIds, state.trackStats, filter) {
        when (filter) {
            LibraryFilter.ALL -> state.allTracks
            LibraryFilter.LIKED -> state.allTracks.filter { it.id in state.likedIds }
            LibraryFilter.TOP -> state.allTracks.filter { (state.trackStats[it.id]?.playCount ?: 0) > 0 }
                .sortedByDescending { state.trackStats[it.id]?.playCount ?: 0 }.take(100)
            LibraryFilter.UNPLAYED -> state.allTracks.filter { (state.trackStats[it.id]?.playCount ?: 0) == 0 }
            LibraryFilter.HISTORY -> state.allTracks.filter { (state.trackStats[it.id]?.lastPlayedMs ?: 0L) > 0L }
                .sortedByDescending { state.trackStats[it.id]?.lastPlayedMs ?: 0L }
        }
    }
    val shape = RoundedCornerShape(state.appearance.shapeStyle.cornerDp.dp)

    Column(modifier = Modifier.fillMaxSize().padding(top = 12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                YelzNeonTitle("Biblioteca", style = MaterialTheme.typography.displaySmall)
                Text("${state.allTracks.size} pistas · MP3, WAV, M4A, FLAC, OGG, AAC", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (state.isScanning) {
                CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.5.dp, color = MaterialTheme.colorScheme.primary)
            }
        }
        Spacer(Modifier.height(10.dp))

        Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = onScan,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                shape = shape,
                modifier = Modifier.weight(1f).height(46.dp),
            ) {
                Icon(Icons.Rounded.Refresh, "Escanear", modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(if (hasAudioPermission) "Escanear" else "Permitir")
            }
            OutlinedButton(onClick = onImportFiles, shape = shape, modifier = Modifier.height(46.dp)) {
                Icon(Icons.Rounded.AudioFile, "Archivos", modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text("Archivos")
            }
            OutlinedButton(onClick = onImportFolder, shape = shape, modifier = Modifier.height(46.dp)) {
                Icon(Icons.Rounded.CreateNewFolder, "Carpeta", modifier = Modifier.size(18.dp))
            }
        }

        Spacer(Modifier.height(10.dp))
        LazyRow(contentPadding = PaddingValues(horizontal = 18.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            itemsIndexed(LibraryFilter.entries) { _, f ->
                FilterChip(
                    selected = f == filter,
                    onClick = { filter = f },
                    label = { Text(f.label) },
                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = MaterialTheme.colorScheme.primary, selectedLabelColor = Color.White),
                )
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = if (state.currentTrack != null) 96.dp else 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (list.isEmpty()) {
                item {
                    Surface(shape = shape, color = MaterialTheme.colorScheme.surface.copy(0.85f), modifier = Modifier.fillMaxWidth()) {
                        Text(
                            "No hay canciones en \"${filter.label}\". Pulsa Escanear, Archivos o Carpeta para cargar música local.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(18.dp),
                        )
                    }
                }
            }
            items(list, key = { it.id }) { track ->
                val isCurrent = state.currentTrack?.id == track.id
                val isLiked = track.id in state.likedIds
                Surface(
                    shape = shape,
                    color = if (isCurrent) MaterialTheme.colorScheme.primary.copy(0.20f) else MaterialTheme.colorScheme.surface.copy(0.86f),
                    modifier = Modifier.fillMaxWidth().clickable { onPlayTrackById(track.id); onOpenNowPlaying() },
                ) {
                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        TrackCoverImage(track.albumArtUri, modifier = Modifier.size(50.dp).clip(RoundedCornerShape(12.dp)))
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(track.title, style = MaterialTheme.typography.titleMedium, color = if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("${track.artist} · ${formatTimeMs(track.durationMs)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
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

@Composable
fun YelzPlaylistsScreen(
    state: PlaybackState,
    onCreatePlaylist: () -> Unit,
    onRenamePlaylist: (id: String, name: String) -> Unit,
    onDeletePlaylist: (id: String) -> Unit,
    onSelectAndPlayPlaylist: (Int) -> Unit,
    onSetPlaylistCover: (id: String, uri: android.net.Uri, isVideo: Boolean) -> Unit,
) {
    var editingPlaylist by remember { mutableStateOf<Playlist?>(null) }
    var targetCoverPlaylistId by remember { mutableStateOf<String?>(null) }

    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        val id = targetCoverPlaylistId
        if (uri != null && id != null) onSetPlaylistCover(id, uri, false)
    }
    val videoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        val id = targetCoverPlaylistId
        if (uri != null && id != null) onSetPlaylistCover(id, uri, true)
    }
    val shape = RoundedCornerShape(state.appearance.shapeStyle.cornerDp.dp)

    Column(modifier = Modifier.fillMaxSize().padding(top = 12.dp)) {
        Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                YelzNeonTitle("Playlists", style = MaterialTheme.typography.displaySmall)
                Text("${state.playlists.size} listas disponibles", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Button(
                onClick = onCreatePlaylist,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                shape = shape,
            ) {
                Icon(Icons.Rounded.Add, "Crear", modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text("Nueva")
            }
        }
        Spacer(Modifier.height(10.dp))
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, bottom = if (state.currentTrack != null) 96.dp else 18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            itemsIndexed(state.playlists, key = { _, p -> p.id }) { idx, pl ->
                val custom = !pl.isSystem && pl.id.startsWith("user_")
                Surface(
                    shape = shape,
                    color = MaterialTheme.colorScheme.surface.copy(0.88f),
                    modifier = Modifier.fillMaxWidth().border(1.dp, MaterialTheme.colorScheme.outline.copy(0.45f), shape).clickable { onSelectAndPlayPlaylist(idx) },
                ) {
                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(66.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(Brush.linearGradient(listOf(MaterialTheme.colorScheme.primary.copy(0.7f), MaterialTheme.colorScheme.secondary.copy(0.7f)))),
                            contentAlignment = Alignment.Center,
                        ) {
                            when {
                                pl.isVideoCover && !pl.coverUri.isNullOrBlank() && File(pl.coverUri).exists() -> {
                                    AndroidView(
                                        factory = { ctx ->
                                            VideoView(ctx).apply {
                                                setVideoPath(pl.coverUri)
                                                setOnPreparedListener { mp -> mp.isLooping = true; mp.setVolume(0f, 0f); start() }
                                                setOnErrorListener { _, _, _ -> true }
                                            }
                                        },
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                }
                                !pl.isVideoCover && !pl.coverUri.isNullOrBlank() && File(pl.coverUri).exists() -> {
                                    val bmp = remember(pl.coverUri) { runCatching { BitmapFactory.decodeFile(pl.coverUri) }.getOrNull() }
                                    bmp?.let { Image(it.asImageBitmap(), pl.name, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize()) }
                                }
                                else -> Text(pl.name.take(2).uppercase(), color = Color.White, fontWeight = FontWeight.Bold)
                            }
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(pl.name, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("${pl.trackIds.size} canciones${if (custom) " · Personal" else ""}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        if (custom) {
                            IconButton(onClick = { targetCoverPlaylistId = pl.id; imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }) {
                                Icon(Icons.Rounded.Image, "Portada foto", tint = MaterialTheme.colorScheme.secondary)
                            }
                            IconButton(onClick = { targetCoverPlaylistId = pl.id; videoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)) }) {
                                Icon(Icons.Rounded.Videocam, "Portada video", tint = MaterialTheme.colorScheme.primary)
                            }
                            IconButton(onClick = { editingPlaylist = pl }) {
                                Icon(Icons.Rounded.Edit, "Editar", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            IconButton(onClick = { onDeletePlaylist(pl.id) }) {
                                Icon(Icons.Rounded.DeleteOutline, "Eliminar", tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }
        }
    }

    editingPlaylist?.let { pl ->
        var newName by remember(pl.id) { mutableStateOf(pl.name) }
        AlertDialog(
            onDismissRequest = { editingPlaylist = null },
            title = { Text("Editar playlist") },
            text = { OutlinedTextField(value = newName, onValueChange = { newName = it.take(40) }, singleLine = true, label = { Text("Nombre") }) },
            confirmButton = {
                Button(onClick = {
                    if (newName.isNotBlank()) onRenamePlaylist(pl.id, newName)
                    editingPlaylist = null
                }) { Text("Guardar") }
            },
            dismissButton = { TextButton(onClick = { editingPlaylist = null }) { Text("Cancelar") } },
        )
    }
}
