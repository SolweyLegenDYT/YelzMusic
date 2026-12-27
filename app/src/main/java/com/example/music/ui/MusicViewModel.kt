package com.example.music.ui

import android.app.Application
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.music.data.LocalMusicScanner
import com.example.music.data.MusicPreferencesRepository
import com.example.music.model.AppAppearanceConfig
import com.example.music.model.AppBgType
import com.example.music.model.AudioFxConfig
import com.example.music.model.PlaybackState
import com.example.music.model.ProfileConfig
import com.example.music.model.Track
import com.example.music.model.WidgetBgType
import com.example.music.model.WidgetConfig
import com.example.music.service.MusicPlaybackService
import com.example.music.service.PlaybackStore
import com.example.music.util.BitmapEffects
import com.example.music.widget.LzWidgetLargeProvider
import com.example.music.widget.LzWidgetMediumProvider
import com.example.music.widget.LzWidgetSmallProvider
import com.example.music.widget.LzWidgetUpdater
import com.example.music.widget.YelzWidget2x2Provider
import com.example.music.widget.YelzWidget5x2Provider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MusicViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    private val prefsRepo = MusicPreferencesRepository(appContext)
    val playbackState: StateFlow<PlaybackState> = PlaybackStore.state

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    private val _isUnlocked = MutableStateFlow(true)
    val isUnlocked: StateFlow<Boolean> = _isUnlocked.asStateFlow()

    init {
        viewModelScope.launch {
            val prefs = prefsRepo.getSnapshot()
            _isUnlocked.value = prefs.profile.pinHash.isNullOrBlank()
            PlaybackStore.update {
                it.copy(
                    likedIds = prefs.likedIds,
                    loopMode = prefs.loopMode,
                    isShuffle = prefs.isShuffle,
                    widgetConfig = prefs.widgetConfig,
                    appearance = prefs.appearance,
                    profile = prefs.profile,
                    audioFx = prefs.audioFx,
                    trackStats = prefs.trackStats,
                    lyricsByTrackId = prefs.lyricsByTrackId,
                )
            }
            if (LocalMusicScanner.hasAudioPermission(appContext)) scanLibrary(silent = true)
            else if (prefs.importedTracks.isNotEmpty()) applyTracks(prefs.importedTracks, prefs.lastTrackId)
            else LzWidgetUpdater.updateAllAsync(appContext)
        }
    }

    fun clearToast() { _toastMessage.value = null }
    fun showMessage(msg: String) { _toastMessage.value = msg }

    fun tryUnlockPin(pin: String): Boolean {
        val stored = PlaybackStore.current().profile.pinHash ?: return true
        val ok = MusicPreferencesRepository.hashPin(pin) == stored
        if (ok) _isUnlocked.value = true
        else _toastMessage.value = "PIN incorrecto"
        return ok
    }

    fun setPinLock(pin: String?) {
        val hash = pin?.takeIf { it.length >= 4 }?.let { MusicPreferencesRepository.hashPin(it) }
        updateProfile { it.copy(pinHash = hash) }
        _toastMessage.value = if (hash != null) "Bloqueo con PIN activado" else "Bloqueo con PIN desactivado"
    }

    fun scanLibrary(silent: Boolean = false) {
        viewModelScope.launch {
            PlaybackStore.update { it.copy(isScanning = true) }
            val prefs = prefsRepo.getSnapshot()
            val scanned = LocalMusicScanner.scanDeviceTracks(appContext)
            val merged = (scanned + prefs.importedTracks).distinctBy { it.contentUri }
            applyTracks(merged, prefs.lastTrackId)
            PlaybackStore.update { it.copy(isScanning = false) }
            if (!silent) {
                _toastMessage.value = if (merged.isEmpty()) "No se encontraron audios. Puedes importar archivos o carpetas."
                else "${merged.size} canciones listas en Yelz Music"
            }
        }
    }

    fun importAudioFiles(uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            PlaybackStore.update { it.copy(isScanning = true) }
            val imported = uris.mapNotNull { LocalMusicScanner.importTrackFromUri(appContext, it) }
            if (imported.isNotEmpty()) {
                val allImported = prefsRepo.addImportedTracks(imported)
                val merged = (LocalMusicScanner.scanDeviceTracks(appContext) + allImported).distinctBy { it.contentUri }
                applyTracks(merged, imported.first().id)
                _toastMessage.value = "${imported.size} archivo(s) importado(s)"
            } else _toastMessage.value = "No se pudieron leer los archivos"
            PlaybackStore.update { it.copy(isScanning = false) }
        }
    }

    fun importFolderTree(treeUri: Uri) {
        viewModelScope.launch {
            PlaybackStore.update { it.copy(isScanning = true) }
            val imported = LocalMusicScanner.importFolderTree(appContext, treeUri)
            if (imported.isNotEmpty()) {
                val allImported = prefsRepo.addImportedTracks(imported)
                val merged = (LocalMusicScanner.scanDeviceTracks(appContext) + allImported).distinctBy { it.contentUri }
                applyTracks(merged, imported.first().id)
                _toastMessage.value = "${imported.size} canciones importadas de la carpeta"
            } else _toastMessage.value = "No se encontraron audios en esa carpeta"
            PlaybackStore.update { it.copy(isScanning = false) }
        }
    }

    private suspend fun applyTracks(merged: List<Track>, preferredTrackId: String?) {
        val st = PlaybackStore.current()
        val snap = prefsRepo.getSnapshot()
        val playlists = LocalMusicScanner.buildPlaylists(merged, st.likedIds, snap.customPlaylists, st.trackStats)
        val safePl = st.currentPlaylistIndex.coerceIn(0, (playlists.size - 1).coerceAtLeast(0))
        val targetId = st.currentTrack?.id ?: preferredTrackId
        val nextIdx = merged.indexOfFirst { it.id == targetId }.takeIf { it >= 0 } ?: if (merged.isNotEmpty()) 0 else -1
        PlaybackStore.update {
            it.copy(
                allTracks = merged, playlists = playlists, currentPlaylistIndex = safePl, currentTrackIndex = nextIdx,
                durationMs = if (it.isPlaying) it.durationMs else (merged.getOrNull(nextIdx)?.durationMs ?: 0L),
            )
        }
        LzWidgetUpdater.updateAllAsync(appContext, PlaybackStore.current())
    }

    fun selectPlaylist(index: Int) {
        PlaybackStore.update { st -> st.copy(currentPlaylistIndex = index.coerceIn(0, (st.playlists.size - 1).coerceAtLeast(0))) }
        LzWidgetUpdater.updateAllAsync(appContext, PlaybackStore.current())
    }

    fun createPlaylist(name: String) {
        val clean = name.trim(); if (clean.isEmpty()) return
        viewModelScope.launch {
            val updated = prefsRepo.createPlaylist(clean)
            PlaybackStore.update { st -> st.copy(playlists = LocalMusicScanner.buildPlaylists(st.allTracks, st.likedIds, updated, st.trackStats)) }
            _toastMessage.value = "Playlist \"$clean\" creada"
        }
    }

    fun renamePlaylist(playlistId: String, newName: String) {
        viewModelScope.launch {
            val updated = prefsRepo.updatePlaylist(playlistId, newName = newName)
            PlaybackStore.update { st -> st.copy(playlists = LocalMusicScanner.buildPlaylists(st.allTracks, st.likedIds, updated, st.trackStats)) }
            _toastMessage.value = "Playlist actualizada"
        }
    }

    fun updatePlaylistCover(playlistId: String, uri: Uri, isVideo: Boolean) {
        viewModelScope.launch {
            val path = if (isVideo) {
                prefsRepo.importVideoToFilesDir(uri, "pl_cover_$playlistId.mp4")
            } else {
                prefsRepo.importImageToFilesDir(uri, "pl_cover_$playlistId.jpg", 640)
            }
            if (path == null) { _toastMessage.value = "No se pudo guardar la portada"; return@launch }
            val updated = prefsRepo.updatePlaylist(playlistId, coverUri = path, updateCover = true, isVideoCover = isVideo)
            PlaybackStore.update { st -> st.copy(playlists = LocalMusicScanner.buildPlaylists(st.allTracks, st.likedIds, updated, st.trackStats)) }
            _toastMessage.value = "Portada de playlist actualizada"
        }
    }

    fun deletePlaylist(playlistId: String) {
        viewModelScope.launch {
            val updated = prefsRepo.deletePlaylist(playlistId)
            PlaybackStore.update { st ->
                val rebuilt = LocalMusicScanner.buildPlaylists(st.allTracks, st.likedIds, updated, st.trackStats)
                st.copy(playlists = rebuilt, currentPlaylistIndex = st.currentPlaylistIndex.coerceIn(0, (rebuilt.size - 1).coerceAtLeast(0)))
            }
            _toastMessage.value = "Playlist eliminada"
        }
    }

    fun toggleTrackInPlaylist(playlistId: String, trackId: String) {
        viewModelScope.launch {
            val updated = prefsRepo.toggleTrackInPlaylist(playlistId, trackId)
            PlaybackStore.update { st -> st.copy(playlists = LocalMusicScanner.buildPlaylists(st.allTracks, st.likedIds, updated, st.trackStats)) }
            val added = updated.firstOrNull { it.id == playlistId }?.trackIds?.contains(trackId) == true
            _toastMessage.value = if (added) "Canción añadida a la playlist" else "Canción quitada"
        }
    }

    fun playTrack(queueIndex: Int, playlistIndex: Int? = null) {
        MusicPlaybackService.sendAction(appContext, MusicPlaybackService.ACTION_PLAY_TRACK, trackIndex = queueIndex, playlistIndex = playlistIndex)
    }

    fun playTrackById(trackId: String) {
        val st = PlaybackStore.current()
        val allIdx = st.allTracks.indexOfFirst { it.id == trackId }
        if (allIdx >= 0) playTrack(allIdx, playlistIndex = 0)
    }

    fun togglePlayPause() = MusicPlaybackService.sendAction(appContext, MusicPlaybackService.ACTION_PLAY_PAUSE)
    fun stopPlayback() = MusicPlaybackService.sendAction(appContext, MusicPlaybackService.ACTION_STOP)
    fun playPrevious() = MusicPlaybackService.sendAction(appContext, MusicPlaybackService.ACTION_PREV)
    fun playNext() = MusicPlaybackService.sendAction(appContext, MusicPlaybackService.ACTION_NEXT)
    fun cycleLoop() = MusicPlaybackService.sendAction(appContext, MusicPlaybackService.ACTION_LOOP)
    fun toggleShuffle() = MusicPlaybackService.sendAction(appContext, MusicPlaybackService.ACTION_SHUFFLE)
    fun skipThree() = MusicPlaybackService.sendAction(appContext, MusicPlaybackService.ACTION_SKIP_3)
    fun skipFive() = MusicPlaybackService.sendAction(appContext, MusicPlaybackService.ACTION_SKIP_5)
    fun nextPlaylist() = MusicPlaybackService.sendAction(appContext, MusicPlaybackService.ACTION_NEXT_PLAYLIST)
    fun seekByDelta(deltaMs: Long) {
        val st = PlaybackStore.current()
        seekTo((st.positionMs + deltaMs).coerceIn(0L, st.durationMs.coerceAtLeast(1L)))
    }

    fun seekTo(ms: Long) {
        PlaybackStore.update { it.copy(positionMs = ms.coerceIn(0L, it.durationMs.coerceAtLeast(1L))) }
        MusicPlaybackService.sendAction(appContext, MusicPlaybackService.ACTION_SEEK, seekMs = ms)
    }

    fun setSleepTimer(minutes: Int) {
        MusicPlaybackService.sendAction(appContext, MusicPlaybackService.ACTION_SET_SLEEP, sleepMin = minutes)
    }

    fun toggleLikeCurrent() { PlaybackStore.current().currentTrack?.id?.let { toggleLikeTrack(it) } }

    fun toggleLikeTrack(trackId: String) {
        viewModelScope.launch {
            val updated = prefsRepo.toggleLike(trackId)
            val snap = prefsRepo.getSnapshot()
            PlaybackStore.update { st ->
                st.copy(likedIds = updated, playlists = LocalMusicScanner.buildPlaylists(st.allTracks, updated, snap.customPlaylists, st.trackStats))
            }
            if (PlaybackStore.isServiceRunning) MusicPlaybackService.sendAction(appContext, MusicPlaybackService.ACTION_REFRESH)
            else LzWidgetUpdater.updateAllAsync(appContext, PlaybackStore.current())
        }
    }

    fun saveLyrics(trackId: String, text: String) {
        viewModelScope.launch {
            val map = prefsRepo.saveLyrics(trackId, text)
            PlaybackStore.update { it.copy(lyricsByTrackId = map) }
            _toastMessage.value = "Letra guardada"
        }
    }

    fun updateAppearance(transform: (AppAppearanceConfig) -> AppAppearanceConfig) {
        viewModelScope.launch {
            val updated = transform(PlaybackStore.current().appearance)
            prefsRepo.saveAppearance(updated)
            PlaybackStore.update { it.copy(appearance = updated) }
        }
    }

    fun updateProfile(transform: (ProfileConfig) -> ProfileConfig) {
        viewModelScope.launch {
            val updated = transform(PlaybackStore.current().profile)
            prefsRepo.saveProfile(updated)
            PlaybackStore.update { it.copy(profile = updated) }
        }
    }

    fun updateAudioFx(transform: (AudioFxConfig) -> AudioFxConfig) {
        viewModelScope.launch {
            val updated = transform(PlaybackStore.current().audioFx)
            prefsRepo.saveAudioFx(updated)
            PlaybackStore.update { it.copy(audioFx = updated) }
            if (PlaybackStore.isServiceRunning) MusicPlaybackService.sendAction(appContext, MusicPlaybackService.ACTION_APPLY_FX)
        }
    }

    fun updateWidgetConfig(transform: (WidgetConfig) -> WidgetConfig) {
        viewModelScope.launch {
            val updated = transform(PlaybackStore.current().widgetConfig)
            prefsRepo.saveWidgetConfig(updated)
            PlaybackStore.update { it.copy(widgetConfig = updated) }
            LzWidgetUpdater.invalidateBackgroundCache()
            LzWidgetUpdater.updateAllAsync(appContext, PlaybackStore.current())
            if (PlaybackStore.isServiceRunning) MusicPlaybackService.sendAction(appContext, MusicPlaybackService.ACTION_REFRESH)
        }
    }

    fun importAppBackgroundImage(uri: Uri) {
        viewModelScope.launch {
            val path = prefsRepo.importImageToFilesDir(uri, "yelz_app_bg.jpg", 1280)
            if (path != null) {
                updateAppearance { it.copy(bgType = AppBgType.CUSTOM_IMAGE, customBgPath = path) }
                _toastMessage.value = "Fondo de la app actualizado"
            }
        }
    }

    fun importAppBackgroundVideo(uri: Uri) {
        viewModelScope.launch {
            val path = prefsRepo.importVideoToFilesDir(uri, "yelz_app_bg.mp4")
            if (path != null) {
                updateAppearance { it.copy(bgType = AppBgType.CUSTOM_VIDEO, customVideoUri = path) }
                _toastMessage.value = "Video de fondo (sin audio) aplicado"
            }
        }
    }

    fun importCustomLogo(uri: Uri) {
        viewModelScope.launch {
            val path = prefsRepo.importImageToFilesDir(uri, "yelz_custom_logo.png", 512)
            if (path != null) {
                updateAppearance { it.copy(customLogoPath = path, logoId = "custom") }
                _toastMessage.value = "Logo personalizado guardado"
            }
        }
    }

    fun importProfilePhoto(uri: Uri) {
        viewModelScope.launch {
            val path = prefsRepo.importImageToFilesDir(uri, "yelz_profile_photo.jpg", 512)
            if (path != null) {
                updateProfile { it.copy(photoPath = path) }
                _toastMessage.value = "Foto de perfil actualizada"
            }
        }
    }

    fun useCurrentDeviceWallpaper(lockScreen: Boolean = false) {
        viewModelScope.launch {
            val wp = BitmapEffects.tryReadDeviceWallpaper(appContext, 300, 300, lockScreen = lockScreen)
            if (wp == null) {
                _toastMessage.value = "Android no permitió leer ese fondo. Elige una imagen de tu galería."
                return@launch
            }
            wp.recycle()
            updateWidgetConfig {
                it.copy(bgType = if (lockScreen) WidgetBgType.LOCK_WALLPAPER else WidgetBgType.CURRENT_WALLPAPER)
            }
            _toastMessage.value = if (lockScreen) "Fondo de bloqueo aplicado a widgets" else "Fondo actual aplicado a widgets"
        }
    }

    fun pickCustomWidgetImage(uri: Uri) {
        viewModelScope.launch {
            val path = prefsRepo.importCustomWidgetBackground(uri) ?: run {
                _toastMessage.value = "No se pudo cargar la imagen"; return@launch
            }
            updateWidgetConfig { it.copy(bgType = WidgetBgType.CUSTOM_IMAGE, customImagePath = path) }
            _toastMessage.value = "Imagen aplicada a los widgets"
        }
    }

    fun refreshWidgetsOnResume() {
        val cfg = PlaybackStore.current().widgetConfig
        if (cfg.bgType == WidgetBgType.CURRENT_WALLPAPER || cfg.bgType == WidgetBgType.LOCK_WALLPAPER) {
            LzWidgetUpdater.invalidateBackgroundCache()
        }
        LzWidgetUpdater.updateAllAsync(appContext, PlaybackStore.current())
    }

    fun activateNotificationPlayer() {
        MusicPlaybackService.sendAction(appContext, MusicPlaybackService.ACTION_REFRESH)
        _toastMessage.value = "Widget activado en Panel Rápido y Pantalla de Bloqueo"
    }

    fun pinHomeWidget(size: WidgetSize) {
        val cls = when (size) {
            WidgetSize.SMALL_4X1 -> LzWidgetSmallProvider::class.java
            WidgetSize.MEDIUM_4X2 -> LzWidgetMediumProvider::class.java
            WidgetSize.LARGE_4X4 -> LzWidgetLargeProvider::class.java
            WidgetSize.SQUARE_2X2 -> YelzWidget2x2Provider::class.java
            WidgetSize.WIDE_5X2 -> YelzWidget5x2Provider::class.java
        }
        val ok = LzWidgetUpdater.requestPinWidget(appContext, cls)
        _toastMessage.value = if (ok) "Confirma para añadir ${size.label}"
        else "Mantén pulsado tu escritorio → Widgets → ${size.label}"
    }

    fun exportBackupToUri(uri: Uri) {
        viewModelScope.launch {
            val ok = withContext(Dispatchers.IO) {
                runCatching {
                    val json = prefsRepo.exportBackupJson()
                    appContext.contentResolver.openOutputStream(uri)?.use { it.write(json.toByteArray()) }
                    true
                }.getOrDefault(false)
            }
            _toastMessage.value = if (ok) "Respaldo exportado correctamente" else "No se pudo exportar"
        }
    }

    fun importBackupFromUri(uri: Uri) {
        viewModelScope.launch {
            val ok = withContext(Dispatchers.IO) {
                runCatching {
                    val raw = appContext.contentResolver.openInputStream(uri)?.bufferedReader()?.readText().orEmpty()
                    prefsRepo.importBackupJson(raw)
                }.getOrDefault(false)
            }
            if (ok) {
                val prefs = prefsRepo.getSnapshot()
                PlaybackStore.update {
                    it.copy(
                        appearance = prefs.appearance, profile = prefs.profile,
                        widgetConfig = prefs.widgetConfig, audioFx = prefs.audioFx,
                        likedIds = prefs.likedIds, trackStats = prefs.trackStats,
                        lyricsByTrackId = prefs.lyricsByTrackId,
                    )
                }
                LzWidgetUpdater.invalidateBackgroundCache()
                LzWidgetUpdater.updateAllAsync(appContext, PlaybackStore.current())
                _toastMessage.value = "Respaldo restaurado"
            } else _toastMessage.value = "Archivo de respaldo inválido"
        }
    }

    fun clearCache() {
        viewModelScope.launch {
            val bytes = prefsRepo.clearImageCache()
            val kb = (bytes / 1024L).coerceAtLeast(0L)
            _toastMessage.value = "Caché liberado ($kb KB)"
        }
    }

    fun resetAll() {
        viewModelScope.launch {
            prefsRepo.resetAllSettings()
            PlaybackStore.update {
                it.copy(
                    appearance = AppAppearanceConfig(),
                    profile = ProfileConfig(),
                    widgetConfig = WidgetConfig(),
                    audioFx = AudioFxConfig(),
                    likedIds = emptySet(),
                    trackStats = emptyMap(),
                    lyricsByTrackId = emptyMap(),
                )
            }
            LzWidgetUpdater.invalidateBackgroundCache()
            LzWidgetUpdater.updateAllAsync(appContext, PlaybackStore.current())
            _toastMessage.value = "Ajustes restablecidos"
        }
    }

    fun shareTrack(context: Context, track: Track) {
        val text = "Escuchando \"${track.title}\" de ${track.artist} en Yelz Music"
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        }
        runCatching { context.startActivity(Intent.createChooser(intent, "Compartir canción")) }
    }

    fun copyTrackText(context: Context, text: String) {
        val cm = context.getSystemService(ClipboardManager::class.java)
        cm?.setPrimaryClip(ClipData.newPlainText("Yelz Music", text))
        _toastMessage.value = "Copiado al portapapeles"
    }

    fun connectDiscordWithToken(token: String) {
        if (token.isBlank()) return
        viewModelScope.launch {
            _toastMessage.value = "Verificando cuenta de Discord..."
            val result = com.example.music.util.DiscordIntegration.fetchCurrentUser(token)
            result.onSuccess { user ->
                updateProfile {
                    it.copy(
                        discordEnabled = true,
                        discordAccessToken = token,
                        discordUserId = user.id,
                        discordUsername = user.username,
                        discordDisplayName = user.displayName,
                    )
                }
                _toastMessage.value = "Conectado a Discord como ${user.displayName}"
            }.onFailure { err ->
                _toastMessage.value = "No se pudo conectar a Discord: ${err.message ?: "error de red"}"
            }
        }
    }

    fun disconnectDiscord() {
        updateProfile {
            it.copy(
                discordAccessToken = "",
                discordUserId = "",
                discordUsername = "",
                discordDisplayName = "",
            )
        }
        _toastMessage.value = "Cuenta de Discord desconectada"
    }

    fun sendCurrentTrackToDiscordWebhook() {
        val st = PlaybackStore.current()
        val track = st.currentTrack ?: run {
            _toastMessage.value = "Reproduce una canción primero"
            return
        }
        val url = st.profile.discordWebhookUrl.trim()
        if (!com.example.music.util.DiscordIntegration.isValidWebhookUrl(url)) {
            _toastMessage.value = "Pega un Webhook válido de Discord (https://discord.com/api/webhooks/...)"
            return
        }
        viewModelScope.launch {
            val res = com.example.music.util.DiscordIntegration.sendNowPlayingWebhook(
                webhookUrl = url,
                track = track,
                listenerName = st.profile.discordDisplayName.ifBlank { st.profile.name },
                positionMs = st.positionMs,
                isPlaying = st.isPlaying,
                accentColorHex = st.appearance.primaryColorHex,
            )
            _toastMessage.value = if (res.isSuccess) "Estado enviado al canal de Discord"
            else "Error al enviar: ${res.exceptionOrNull()?.message ?: "verifica el webhook"}"
        }
    }

    fun shareCurrentToDiscord(context: Context) {
        val st = PlaybackStore.current()
        val track = st.currentTrack
        val text = if (track != null) {
            "Escuchando **${track.title}** — ${track.artist} (${track.album}) en Yelz Music"
        } else {
            "Escuchando música en Yelz Music"
        }
        com.example.music.util.DiscordIntegration.shareToDiscordApp(context, text)
    }
}

enum class WidgetSize(val label: String) {
    SMALL_4X1("Yelz 4x1"),
    MEDIUM_4X2("Yelz 4x2"),
    LARGE_4X4("Yelz 4x4"),
    SQUARE_2X2("Yelz 2x2"),
    WIDE_5X2("Yelz 5x2"),
}
