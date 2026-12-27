package com.example.music.data

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.provider.DocumentsContract
import android.provider.MediaStore
import android.provider.OpenableColumns
import androidx.core.content.ContextCompat
import com.example.music.model.Playlist
import com.example.music.model.Track
import com.example.music.model.TrackStat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object LocalMusicScanner {

    private val audioExtensions = setOf("mp3", "wav", "m4a", "flac", "ogg", "aac", "opus")

    fun requiredAudioPermission(): String =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Manifest.permission.READ_MEDIA_AUDIO
        } else {
            Manifest.permission.READ_EXTERNAL_STORAGE
        }

    fun hasAudioPermission(context: Context): Boolean =
        ContextCompat.checkSelfPermission(context, requiredAudioPermission()) ==
            PackageManager.PERMISSION_GRANTED

    suspend fun scanDeviceTracks(context: Context): List<Track> = withContext(Dispatchers.IO) {
        if (!hasAudioPermission(context)) return@withContext emptyList()
        val primary = queryMediaStore(context, onlyMusic = true)
        if (primary.isNotEmpty()) primary else queryMediaStore(context, onlyMusic = false)
    }

    private fun queryMediaStore(context: Context, onlyMusic: Boolean): List<Track> {
        val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
        } else {
            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        }

        val projection = arrayOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.ALBUM,
            MediaStore.Audio.Media.DURATION,
            MediaStore.Audio.Media.ALBUM_ID,
            MediaStore.Audio.Media.DISPLAY_NAME,
        )

        val selection = if (onlyMusic) {
            "${MediaStore.Audio.Media.IS_MUSIC} != 0 AND ${MediaStore.Audio.Media.DURATION} >= 3000"
        } else {
            "${MediaStore.Audio.Media.DURATION} >= 3000"
        }
        val sortOrder = "${MediaStore.Audio.Media.TITLE} COLLATE NOCASE ASC"
        val albumArtBase = Uri.parse("content://media/external/audio/albumart")

        val list = mutableListOf<Track>()
        runCatching {
            context.contentResolver.query(collection, projection, selection, null, sortOrder)?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
                val titleCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
                val artistCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
                val albumCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
                val durCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
                val albumIdCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)
                val nameCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DISPLAY_NAME)

                while (cursor.moveToNext()) {
                    val id = cursor.getLong(idCol)
                    val displayName = cursor.getString(nameCol).orEmpty()
                    val title = cursor.getString(titleCol).orEmpty().ifBlank {
                        displayName.substringBeforeLast('.').ifBlank { "Pista $id" }
                    }
                    val rawArtist = cursor.getString(artistCol).orEmpty()
                    val artist = if (rawArtist.isBlank() || rawArtist == "<unknown>") "Artista desconocido" else rawArtist
                    val rawAlbum = cursor.getString(albumCol).orEmpty()
                    val album = if (rawAlbum.isBlank() || rawAlbum == "<unknown>") "Biblioteca local" else rawAlbum
                    val duration = cursor.getLong(durCol).coerceAtLeast(0L)
                    val albumId = cursor.getLong(albumIdCol)
                    val contentUri = ContentUris.withAppendedId(collection, id).toString()
                    val albumArtUri = if (albumId > 0L) ContentUris.withAppendedId(albumArtBase, albumId).toString() else null

                    list.add(
                        Track(
                            id = "ms_$id",
                            title = title,
                            artist = artist,
                            album = album,
                            durationMs = duration,
                            contentUri = contentUri,
                            albumArtUri = albumArtUri,
                            genre = guessGenre("$title $artist $album $displayName"),
                        )
                    )
                }
            }
        }
        return list
    }

    suspend fun importTrackFromUri(context: Context, uri: Uri): Track? = withContext(Dispatchers.IO) {
        runCatching {
            val resolver = context.contentResolver
            runCatching { resolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
            var fallbackName = "Audio importado"
            resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) {
                    val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) {
                        fallbackName = c.getString(idx)?.substringBeforeLast('.').orEmpty().ifBlank { fallbackName }
                    }
                }
            }
            var title = fallbackName
            var artist = "Archivo local"
            var album = "Importados"
            var genre: String? = null
            var durationMs = 0L

            val mmr = MediaMetadataRetriever()
            runCatching {
                mmr.setDataSource(context, uri)
                mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE)?.takeIf { it.isNotBlank() }?.let { title = it }
                mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST)?.takeIf { it.isNotBlank() }?.let { artist = it }
                mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUM)?.takeIf { it.isNotBlank() }?.let { album = it }
                mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_GENRE)?.takeIf { it.isNotBlank() }?.let { genre = it }
                mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull()?.let { durationMs = it }
            }
            runCatching { mmr.release() }

            Track(
                id = "imp_${uri.toString().hashCode()}",
                title = title,
                artist = artist,
                album = album,
                durationMs = durationMs,
                contentUri = uri.toString(),
                genre = genre ?: guessGenre("$title $artist $album"),
                isImported = true,
            )
        }.getOrNull()
    }

    /**
     * Scans a user-picked folder (SAF OpenDocumentTree) for audio files recursively (depth 2).
     */
    suspend fun importFolderTree(context: Context, treeUri: Uri): List<Track> = withContext(Dispatchers.IO) {
        val resolver = context.contentResolver
        runCatching { resolver.takePersistableUriPermission(treeUri, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
        val results = mutableListOf<Uri>()
        fun walk(docId: String, depth: Int) {
            if (depth > 2) return
            val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, docId)
            runCatching {
                resolver.query(
                    childrenUri,
                    arrayOf(
                        DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                        DocumentsContract.Document.COLUMN_DISPLAY_NAME,
                        DocumentsContract.Document.COLUMN_MIME_TYPE,
                    ),
                    null, null, null,
                )?.use { c ->
                    while (c.moveToNext()) {
                        val id = c.getString(0) ?: continue
                        val name = c.getString(1).orEmpty()
                        val mime = c.getString(2).orEmpty()
                        if (mime == DocumentsContract.Document.MIME_TYPE_DIR) {
                            walk(id, depth + 1)
                        } else {
                            val ext = name.substringAfterLast('.', "").lowercase()
                            if (mime.startsWith("audio/") || ext in audioExtensions) {
                                results.add(DocumentsContract.buildDocumentUriUsingTree(treeUri, id))
                            }
                        }
                    }
                }
            }
        }
        runCatching { walk(DocumentsContract.getTreeDocumentId(treeUri), 0) }
        results.take(200).mapNotNull { importTrackFromUri(context, it) }
    }

    fun buildPlaylists(
        tracks: List<Track>,
        likedIds: Set<String>,
        customPlaylists: List<Playlist> = emptyList(),
        stats: Map<String, TrackStat> = emptyMap(),
    ): List<Playlist> {
        val playlists = mutableListOf<Playlist>()
        playlists.add(Playlist("all", "Todas", tracks.map { it.id }, isSystem = true))
        val liked = tracks.filter { it.id in likedIds }.map { it.id }
        if (liked.isNotEmpty()) playlists.add(Playlist("favorites", "Me Gusta", liked, isSystem = true))
        val topPlayed = tracks.filter { (stats[it.id]?.playCount ?: 0) > 0 }
            .sortedByDescending { stats[it.id]?.playCount ?: 0 }
            .take(100)
            .map { it.id }
        if (topPlayed.isNotEmpty()) playlists.add(Playlist("top100", "Top 100", topPlayed, isSystem = true))
        val recent = tracks.filter { (stats[it.id]?.lastPlayedMs ?: 0L) > 0L }
            .sortedByDescending { stats[it.id]?.lastPlayedMs ?: 0L }
            .take(30)
            .map { it.id }
        if (recent.isNotEmpty()) playlists.add(Playlist("recent", "Historial", recent, isSystem = true))
        val validIds = tracks.map { it.id }.toSet()
        customPlaylists.forEach { cp -> playlists.add(cp.copy(trackIds = cp.trackIds.filter { it in validIds })) }
        val imported = tracks.filter { it.isImported }.map { it.id }
        if (imported.isNotEmpty()) playlists.add(Playlist("imported", "Importados", imported, isSystem = true))
        return playlists
    }

    private fun guessGenre(text: String): String {
        val l = text.lowercase()
        return when {
            "reggaet" in l || "perreo" in l || "bad bunny" in l -> "Reggaetón"
            "lofi" in l || "lo-fi" in l || "chill" in l -> "Lo-Fi"
            "kpop" in l || "k-pop" in l || "bts" in l || "blackpink" in l -> "K-Pop"
            "rock" in l || "metal" in l || "punk" in l -> "Rock"
            "trap" in l -> "Trap"
            "rap" in l || "hip hop" in l || "hip-hop" in l -> "Rap"
            "electro" in l || "edm" in l || "remix" in l || "techno" in l || "house" in l -> "Electrónica"
            "jazz" in l || "blues" in l -> "Jazz"
            "cumbia" in l -> "Cumbia"
            "salsa" in l -> "Salsa"
            "balada" in l || "acoustic" in l || "acustic" in l -> "Baladas"
            else -> "Pop"
        }
    }
}
