package com.example.music.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaMetadata
import android.media.MediaPlayer
import android.media.PlaybackParams
import android.media.audiofx.Equalizer
import android.media.session.MediaSession
import android.media.session.PlaybackState as AndroidPlaybackState
import android.net.Uri
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.music.data.LocalMusicScanner
import com.example.music.data.MusicPreferencesRepository
import com.example.music.model.LoopMode
import com.example.music.model.PlaybackState
import com.example.music.model.Track
import com.example.music.model.TrackStat
import com.example.music.util.BitmapEffects
import com.example.music.widget.LzWidgetUpdater
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.random.Random

class WidgetActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action == MusicPlaybackService.ACTION_CLOSE) {
            val stopIntent = Intent(context, MusicPlaybackService::class.java).apply { this.action = ACTION_CLOSE_INTERNAL }
            if (PlaybackStore.isServiceRunning) runCatching { context.startService(stopIntent) }
            else context.getSystemService(NotificationManager::class.java)?.cancel(MusicPlaybackService.NOTIF_ID)
            return
        }
        MusicPlaybackService.sendAction(context, action)
    }
    companion object {
        const val ACTION_CLOSE_INTERNAL = MusicPlaybackService.ACTION_CLOSE
    }
}

class MusicPlaybackService : Service() {

    companion object {
        const val CHANNEL_ID = "yelz_music_playback_channel"
        const val NOTIF_ID = 4209

        const val ACTION_PLAY_TRACK = "com.example.music.PLAY_TRACK"
        const val ACTION_PLAY_PAUSE = "com.example.music.PLAY_PAUSE"
        const val ACTION_STOP = "com.example.music.STOP"
        const val ACTION_PREV = "com.example.music.PREV"
        const val ACTION_NEXT = "com.example.music.NEXT"
        const val ACTION_LOOP = "com.example.music.LOOP"
        const val ACTION_LIKE = "com.example.music.LIKE"
        const val ACTION_SHUFFLE = "com.example.music.SHUFFLE"
        const val ACTION_SKIP_3 = "com.example.music.SKIP_3"
        const val ACTION_SKIP_5 = "com.example.music.SKIP_5"
        const val ACTION_NEXT_PLAYLIST = "com.example.music.NEXT_PLAYLIST"
        const val ACTION_SEEK = "com.example.music.SEEK"
        const val ACTION_APPLY_FX = "com.example.music.APPLY_FX"
        const val ACTION_SET_SLEEP = "com.example.music.SET_SLEEP"
        const val ACTION_CLOSE = "com.example.music.CLOSE"
        const val ACTION_REFRESH = "com.example.music.REFRESH"

        const val EXTRA_TRACK_INDEX = "extra_track_index"
        const val EXTRA_PLAYLIST_INDEX = "extra_playlist_index"
        const val EXTRA_SEEK_MS = "extra_seek_ms"
        const val EXTRA_SLEEP_MIN = "extra_sleep_min"

        fun sendAction(
            context: Context,
            action: String,
            trackIndex: Int? = null,
            playlistIndex: Int? = null,
            seekMs: Long? = null,
            sleepMin: Int? = null,
        ) {
            val intent = Intent(context, MusicPlaybackService::class.java).apply {
                this.action = action
                if (trackIndex != null) putExtra(EXTRA_TRACK_INDEX, trackIndex)
                if (playlistIndex != null) putExtra(EXTRA_PLAYLIST_INDEX, playlistIndex)
                if (seekMs != null) putExtra(EXTRA_SEEK_MS, seekMs)
                if (sleepMin != null) putExtra(EXTRA_SLEEP_MIN, sleepMin)
            }
            if (action == ACTION_CLOSE) {
                if (PlaybackStore.isServiceRunning) runCatching { context.startService(intent) }
                return
            }
            runCatching { ContextCompat.startForegroundService(context, intent) }
        }
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private lateinit var prefsRepo: MusicPreferencesRepository
    private lateinit var mediaSession: MediaSession
    private lateinit var audioManager: AudioManager
    private var focusRequest: AudioFocusRequest? = null
    private var mediaPlayer: MediaPlayer? = null
    private var equalizer: Equalizer? = null
    private var preparedTrackId: String? = null
    private var progressJob: Job? = null
    private var sleepJob: Job? = null
    private var ticksSinceStatsSave = 0

    private val noisyReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == AudioManager.ACTION_AUDIO_BECOMING_NOISY) {
                pausePlayback()
            }
        }
    }

    private val focusListener = AudioManager.OnAudioFocusChangeListener { change ->
        when (change) {
            AudioManager.AUDIOFOCUS_LOSS,
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> pausePlayback()
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK -> runCatching { mediaPlayer?.setVolume(0.25f, 0.25f) }
            AudioManager.AUDIOFOCUS_GAIN -> runCatching { mediaPlayer?.setVolume(1f, 1f) }
        }
    }

    override fun onCreate() {
        super.onCreate()
        PlaybackStore.isServiceRunning = true
        prefsRepo = MusicPreferencesRepository(applicationContext)
        audioManager = getSystemService(AudioManager::class.java)
        createNotificationChannel()
        setupMediaSession()
        runCatching {
            val filter = IntentFilter(AudioManager.ACTION_AUDIO_BECOMING_NOISY)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                registerReceiver(noisyReceiver, filter, RECEIVER_NOT_EXPORTED)
            } else {
                registerReceiver(noisyReceiver, filter)
            }
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val action = intent?.action ?: ACTION_REFRESH
        if (action == ACTION_CLOSE) {
            stopAndDismiss()
            return START_NOT_STICKY
        }

        runCatching { startForeground(NOTIF_ID, buildNotification(PlaybackStore.current())) }

        scope.launch {
            ensureLibraryLoadedIfEmpty()
            when (action) {
                ACTION_PLAY_TRACK -> {
                    val plIdx = intent?.getIntExtra(EXTRA_PLAYLIST_INDEX, -1) ?: -1
                    val trIdx = intent?.getIntExtra(EXTRA_TRACK_INDEX, 0) ?: 0
                    if (plIdx >= 0) {
                        PlaybackStore.update { st ->
                            st.copy(currentPlaylistIndex = plIdx.coerceIn(0, (st.playlists.size - 1).coerceAtLeast(0)))
                        }
                    }
                    playAtIndex(trIdx)
                }
                ACTION_PLAY_PAUSE -> togglePlayPause()
                ACTION_STOP -> stopPlaybackOnly()
                ACTION_PREV -> playPrevious()
                ACTION_NEXT -> playNext(autoAdvance = false)
                ACTION_SKIP_3 -> skipBy(3)
                ACTION_SKIP_5 -> skipBy(5)
                ACTION_NEXT_PLAYLIST -> switchToNextPlaylist()
                ACTION_LOOP -> cycleLoopMode()
                ACTION_LIKE -> toggleLikeCurrent()
                ACTION_SHUFFLE -> toggleShuffle()
                ACTION_SEEK -> seekTo(intent?.getLongExtra(EXTRA_SEEK_MS, 0L) ?: 0L)
                ACTION_APPLY_FX -> applyAudioFxToPlayer()
                ACTION_SET_SLEEP -> startSleepTimer(intent?.getIntExtra(EXTRA_SLEEP_MIN, 0) ?: 0)
                ACTION_REFRESH -> pushStateToSystem()
            }
        }
        return START_STICKY
    }

    private suspend fun ensureLibraryLoadedIfEmpty() {
        val st = PlaybackStore.current()
        if (st.allTracks.isNotEmpty()) return
        val prefs = prefsRepo.getSnapshot()
        val scanned = LocalMusicScanner.scanDeviceTracks(applicationContext)
        val merged = (scanned + prefs.importedTracks).distinctBy { it.contentUri }
        val playlists = LocalMusicScanner.buildPlaylists(merged, prefs.likedIds, prefs.customPlaylists, prefs.trackStats)
        val idx = merged.indexOfFirst { it.id == prefs.lastTrackId }.takeIf { it >= 0 }
            ?: if (merged.isNotEmpty()) 0 else -1
        PlaybackStore.update {
            it.copy(
                allTracks = merged,
                playlists = playlists,
                currentTrackIndex = idx,
                loopMode = prefs.loopMode,
                isShuffle = prefs.isShuffle,
                likedIds = prefs.likedIds,
                widgetConfig = prefs.widgetConfig,
                appearance = prefs.appearance,
                profile = prefs.profile,
                audioFx = prefs.audioFx,
                trackStats = prefs.trackStats,
                lyricsByTrackId = prefs.lyricsByTrackId,
                durationMs = merged.getOrNull(idx)?.durationMs ?: 0L,
            )
        }
    }

    private fun setupMediaSession() {
        mediaSession = MediaSession(this, "YelzMusicSession").apply {
            setCallback(object : MediaSession.Callback() {
                override fun onPlay() = togglePlayPause()
                override fun onPause() = pausePlayback()
                override fun onSkipToNext() { scope.launch { playNext(false) } }
                override fun onSkipToPrevious() { scope.launch { playPrevious() } }
                override fun onSeekTo(pos: Long) = seekTo(pos)
                override fun onStop() = stopPlaybackOnly()
            })
            isActive = true
        }
    }

    private fun requestAudioFocus(): Boolean {
        return runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    .setOnAudioFocusChangeListener(focusListener)
                    .build()
                focusRequest = req
                audioManager.requestAudioFocus(req) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
            } else {
                @Suppress("DEPRECATION")
                audioManager.requestAudioFocus(focusListener, AudioManager.STREAM_MUSIC, AudioManager.AUDIOFOCUS_GAIN) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
            }
        }.getOrDefault(true)
    }

    private fun playAtIndex(index: Int) {
        val queue = PlaybackStore.current().queueTracks
        if (queue.isEmpty()) {
            PlaybackStore.update { it.copy(statusMessage = "Escanea o importa tu música primero", isPlaying = false) }
            pushStateToSystem()
            return
        }
        val safeIdx = ((index % queue.size) + queue.size) % queue.size
        startTrackPlayback(queue[safeIdx], safeIdx)
    }

    private fun startTrackPlayback(track: Track, queueIndex: Int) {
        releasePlayer()
        requestAudioFocus()
        runCatching {
            val mp = MediaPlayer().apply {
                setWakeMode(applicationContext, PowerManager.PARTIAL_WAKE_LOCK)
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                setDataSource(applicationContext, Uri.parse(track.contentUri))
                setOnPreparedListener { player ->
                    preparedTrackId = track.id
                    attachEqualizer(player.audioSessionId)
                    applyAudioFxToPlayer(player)
                    val crossfade = PlaybackStore.current().audioFx.crossfadeSec
                    if (crossfade > 0) player.setVolume(0.15f, 0.15f)
                    player.start()
                    if (crossfade > 0) {
                        scope.launch {
                            for (step in 2..10) {
                                delay((crossfade * 60L).coerceIn(40L, 200L))
                                runCatching { player.setVolume(step / 10f, step / 10f) }
                            }
                        }
                    }
                    val dur = player.duration.toLong().coerceAtLeast(track.durationMs)
                    val now = System.currentTimeMillis()
                    PlaybackStore.update { st ->
                        val prevStat = st.trackStats[track.id] ?: TrackStat()
                        val updatedStats = st.trackStats.toMutableMap().apply {
                            put(track.id, prevStat.copy(playCount = prevStat.playCount + 1, lastPlayedMs = now))
                        }
                        st.copy(
                            currentTrackIndex = queueIndex,
                            isPlaying = true,
                            positionMs = 0L,
                            durationMs = dur,
                            trackStats = updatedStats,
                            statusMessage = null,
                        )
                    }
                    scope.launch {
                        prefsRepo.setLastTrackId(track.id)
                        prefsRepo.saveTrackStats(PlaybackStore.current().trackStats)
                        val stNow = PlaybackStore.current()
                        val prof = stNow.profile
                        if (prof.discordEnabled && prof.discordAutoWebhook && com.example.music.util.DiscordIntegration.isValidWebhookUrl(prof.discordWebhookUrl)) {
                            com.example.music.util.DiscordIntegration.sendNowPlayingWebhook(
                                webhookUrl = prof.discordWebhookUrl,
                                track = track,
                                listenerName = prof.discordDisplayName.ifBlank { prof.name },
                                positionMs = 0L,
                                isPlaying = true,
                                accentColorHex = stNow.appearance.primaryColorHex,
                            )
                        }
                    }
                    startProgressLoop()
                    pushStateToSystem()
                }
                setOnCompletionListener { scope.launch { playNext(autoAdvance = true) } }
                setOnErrorListener { _, _, _ ->
                    PlaybackStore.update { it.copy(isPlaying = false, statusMessage = "No se pudo reproducir: ${track.title}") }
                    stopProgressLoop()
                    pushStateToSystem()
                    true
                }
                prepareAsync()
            }
            mediaPlayer = mp
            PlaybackStore.update { it.copy(currentTrackIndex = queueIndex, durationMs = track.durationMs, positionMs = 0L) }
            pushStateToSystem()
        }.onFailure {
            PlaybackStore.update { it.copy(isPlaying = false, statusMessage = "Archivo no disponible: ${track.title}") }
            pushStateToSystem()
        }
    }

    private fun attachEqualizer(sessionId: Int) {
        runCatching { equalizer?.release() }
        equalizer = runCatching {
            Equalizer(0, sessionId).apply {
                enabled = PlaybackStore.current().audioFx.eqEnabled
            }
        }.getOrNull()
    }

    private fun applyAudioFxToPlayer(target: MediaPlayer? = mediaPlayer) {
        val fx = PlaybackStore.current().audioFx
        runCatching {
            if (target != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && preparedTrackId != null) {
                val params = target.playbackParams ?: PlaybackParams()
                params.speed = fx.speed.coerceIn(0.5f, 3.0f)
                val wasPlaying = runCatching { target.isPlaying }.getOrDefault(false)
                target.playbackParams = params
                if (!wasPlaying) runCatching { target.pause() }
            }
        }
        runCatching {
            equalizer?.let { eq ->
                eq.enabled = fx.eqEnabled
                val range = eq.bandLevelRange
                val minLvl = range[0].toInt()
                val maxLvl = range[1].toInt()
                val numBands = eq.numberOfBands.toInt()
                for (b in 0 until numBands) {
                    val srcIdx = ((b.toFloat() / numBands.coerceAtLeast(1)) * fx.eqBands.size).toInt().coerceIn(0, fx.eqBands.lastIndex)
                    val norm = fx.eqBands[srcIdx].coerceIn(-1f, 1f)
                    val level = ((norm + 1f) * 0.5f * (maxLvl - minLvl) + minLvl).toInt().toShort()
                    eq.setBandLevel(b.toShort(), level)
                }
            }
        }
    }

    private fun startSleepTimer(minutes: Int) {
        sleepJob?.cancel()
        if (minutes <= 0) {
            PlaybackStore.update { it.copy(sleepRemainingSec = 0, audioFx = it.audioFx.copy(sleepTimerMinutes = 0), statusMessage = "Temporizador desactivado") }
            return
        }
        PlaybackStore.update {
            it.copy(
                sleepRemainingSec = minutes * 60,
                audioFx = it.audioFx.copy(sleepTimerMinutes = minutes),
                statusMessage = "Se pausará en $minutes min",
            )
        }
        sleepJob = scope.launch {
            while (isActive) {
                delay(1000L)
                val left = (PlaybackStore.current().sleepRemainingSec - 1).coerceAtLeast(0)
                PlaybackStore.update { it.copy(sleepRemainingSec = left) }
                if (left == 0) {
                    pausePlayback()
                    PlaybackStore.update { it.copy(statusMessage = "Temporizador finalizado", audioFx = it.audioFx.copy(sleepTimerMinutes = 0)) }
                    break
                }
            }
        }
    }

    private fun togglePlayPause() {
        val st = PlaybackStore.current()
        val mp = mediaPlayer
        val track = st.currentTrack ?: run {
            if (st.queueTracks.isNotEmpty()) playAtIndex(0)
            else {
                PlaybackStore.update { it.copy(statusMessage = "Escanea o importa música para reproducir") }
                pushStateToSystem()
            }
            return
        }
        if (mp == null || preparedTrackId != track.id) {
            startTrackPlayback(track, st.currentTrackIndex.coerceAtLeast(0))
            return
        }
        if (runCatching { mp.isPlaying }.getOrDefault(false)) pausePlayback()
        else {
            requestAudioFocus()
            runCatching { mp.start() }
            startProgressLoop()
            PlaybackStore.update { it.copy(isPlaying = true) }
            pushStateToSystem()
        }
    }

    private fun pausePlayback() {
        val mp = mediaPlayer ?: return
        runCatching {
            if (mp.isPlaying) mp.pause()
            stopProgressLoop()
            PlaybackStore.update { it.copy(isPlaying = false, positionMs = mp.currentPosition.toLong()) }
            pushStateToSystem()
        }
    }

    private fun stopPlaybackOnly() {
        stopProgressLoop()
        runCatching {
            mediaPlayer?.pause()
            mediaPlayer?.seekTo(0)
        }
        PlaybackStore.update { it.copy(isPlaying = false, positionMs = 0L, statusMessage = "Reproducción detenida") }
        pushStateToSystem()
    }

    private fun playPrevious() {
        val st = PlaybackStore.current()
        val queue = st.queueTracks
        if (queue.isEmpty()) return
        if (st.positionMs > 4000L && mediaPlayer != null && preparedTrackId == st.currentTrack?.id) {
            seekTo(0L); return
        }
        val prevIdx = if (st.isShuffle && queue.size > 1) Random.nextInt(queue.size)
        else ((st.currentTrackIndex - 1) + queue.size) % queue.size
        playAtIndex(prevIdx)
    }

    private fun playNext(autoAdvance: Boolean) {
        val st = PlaybackStore.current()
        val queue = st.queueTracks
        if (queue.isEmpty()) return
        if (autoAdvance && st.loopMode == LoopMode.ONE && st.currentTrack != null) {
            startTrackPlayback(st.currentTrack!!, st.currentTrackIndex.coerceAtLeast(0)); return
        }
        if (autoAdvance && st.loopMode == LoopMode.OFF && !st.isShuffle && st.currentTrackIndex >= queue.lastIndex) {
            stopPlaybackOnly(); return
        }
        val nextIdx = if (st.isShuffle && queue.size > 1) {
            var c = Random.nextInt(queue.size)
            if (c == st.currentTrackIndex) c = (c + 1) % queue.size
            c
        } else (st.currentTrackIndex + 1) % queue.size
        playAtIndex(nextIdx)
    }

    private fun skipBy(step: Int) {
        val st = PlaybackStore.current()
        val queue = st.queueTracks
        if (queue.isEmpty()) return
        playAtIndex((st.currentTrackIndex.coerceAtLeast(0) + step) % queue.size)
    }

    private fun switchToNextPlaylist() {
        val st = PlaybackStore.current()
        if (st.playlists.size <= 1) {
            PlaybackStore.update { it.copy(statusMessage = "Solo hay una playlist disponible") }
            pushStateToSystem(); return
        }
        val nextPl = (st.currentPlaylistIndex + 1) % st.playlists.size
        val plName = st.playlists[nextPl].name
        PlaybackStore.update { it.copy(currentPlaylistIndex = nextPl, currentTrackIndex = 0, statusMessage = "Playlist: $plName") }
        playAtIndex(0)
    }

    private suspend fun cycleLoopMode() {
        val next = PlaybackStore.current().loopMode.next()
        prefsRepo.setLoopMode(next)
        PlaybackStore.update { it.copy(loopMode = next, statusMessage = next.labelEs()) }
        pushStateToSystem()
    }

    private suspend fun toggleShuffle() {
        val next = !PlaybackStore.current().isShuffle
        prefsRepo.setShuffle(next)
        PlaybackStore.update { it.copy(isShuffle = next, statusMessage = if (next) "Aleatorio activado" else "Aleatorio desactivado") }
        pushStateToSystem()
    }

    private suspend fun toggleLikeCurrent() {
        val track = PlaybackStore.current().currentTrack ?: return
        val updatedLikes = prefsRepo.toggleLike(track.id)
        val snap = prefsRepo.getSnapshot()
        PlaybackStore.update { st ->
            st.copy(
                likedIds = updatedLikes,
                playlists = LocalMusicScanner.buildPlaylists(st.allTracks, updatedLikes, snap.customPlaylists, st.trackStats),
                statusMessage = if (track.id in updatedLikes) "Añadida a Me Gusta" else "Quitada de Me Gusta",
            )
        }
        pushStateToSystem()
    }

    private fun seekTo(posMs: Long) {
        val st = PlaybackStore.current()
        val clamped = posMs.coerceIn(0L, st.durationMs.coerceAtLeast(1L))
        runCatching { if (mediaPlayer != null && preparedTrackId == st.currentTrack?.id) mediaPlayer?.seekTo(clamped.toInt()) }
        PlaybackStore.update { it.copy(positionMs = clamped) }
        pushStateToSystem()
    }

    private fun startProgressLoop() {
        progressJob?.cancel()
        progressJob = scope.launch {
            while (isActive) {
                delay(1000L)
                val mp = mediaPlayer ?: break
                if (!runCatching { mp.isPlaying }.getOrDefault(false)) continue
                val pos = runCatching { mp.currentPosition.toLong() }.getOrDefault(0L)
                val dur = runCatching { mp.duration.toLong() }.getOrDefault(PlaybackStore.current().durationMs)
                PlaybackStore.update { st ->
                    val trId = st.currentTrack?.id
                    val updatedStats = if (trId != null) {
                        val cur = st.trackStats[trId] ?: TrackStat()
                        st.trackStats.toMutableMap().apply { put(trId, cur.copy(totalListenMs = cur.totalListenMs + 1000L)) }
                    } else st.trackStats
                    st.copy(positionMs = pos, durationMs = dur.coerceAtLeast(st.durationMs), trackStats = updatedStats)
                }
                ticksSinceStatsSave++
                if (ticksSinceStatsSave >= 15) {
                    ticksSinceStatsSave = 0
                    prefsRepo.saveTrackStats(PlaybackStore.current().trackStats)
                }
                pushStateToSystem()
            }
        }
    }

    private fun stopProgressLoop() {
        progressJob?.cancel()
        progressJob = null
    }

    private fun pushStateToSystem() {
        val state = PlaybackStore.current()
        updateMediaSession(state)
        getSystemService(NotificationManager::class.java)?.notify(NOTIF_ID, buildNotification(state))
        LzWidgetUpdater.updateAllAsync(applicationContext, state)
    }

    private fun updateMediaSession(state: PlaybackState) {
        val track = state.currentTrack
        val meta = MediaMetadata.Builder().apply {
            putString(MediaMetadata.METADATA_KEY_TITLE, track?.title ?: getString(R.string.widget_no_track))
            putString(MediaMetadata.METADATA_KEY_ARTIST, track?.artist ?: getString(R.string.app_name))
            putString(MediaMetadata.METADATA_KEY_ALBUM, track?.album ?: getString(R.string.widget_album_default))
            putLong(MediaMetadata.METADATA_KEY_DURATION, state.durationMs)
            putBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART, BitmapEffects.loadTrackCover(applicationContext, track, 256))
        }.build()
        mediaSession.setMetadata(meta)
        val pb = AndroidPlaybackState.Builder()
            .setActions(
                AndroidPlaybackState.ACTION_PLAY or AndroidPlaybackState.ACTION_PAUSE or
                    AndroidPlaybackState.ACTION_PLAY_PAUSE or AndroidPlaybackState.ACTION_SKIP_TO_NEXT or
                    AndroidPlaybackState.ACTION_SKIP_TO_PREVIOUS or AndroidPlaybackState.ACTION_SEEK_TO or
                    AndroidPlaybackState.ACTION_STOP
            )
            .setState(
                if (state.isPlaying) AndroidPlaybackState.STATE_PLAYING else AndroidPlaybackState.STATE_PAUSED,
                state.positionMs,
                if (state.isPlaying) state.audioFx.speed else 0f,
            ).build()
        mediaSession.setPlaybackState(pb)
    }

    private fun buildNotification(state: PlaybackState): Notification {
        val mini = LzWidgetUpdater.buildMiniNotificationViews(applicationContext, state)
        val lock = LzWidgetUpdater.buildLockNotificationViews(applicationContext, state)
        val openPending = PendingIntent.getActivity(
            this, 99,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) Notification.Builder(this, CHANNEL_ID)
        else @Suppress("DEPRECATION") Notification.Builder(this)
        builder.setSmallIcon(R.drawable.ic_w_music_note)
            .setContentTitle(state.currentTrack?.title ?: getString(R.string.app_name))
            .setContentText(state.currentTrack?.artist ?: getString(R.string.widget_tap_open))
            .setContentIntent(openPending)
            .setVisibility(Notification.VISIBILITY_PUBLIC)
            .setCategory(Notification.CATEGORY_TRANSPORT)
            .setOnlyAlertOnce(true)
            .setOngoing(state.isPlaying)
            .setShowWhen(false)
            .setCustomContentView(mini)
            .setCustomBigContentView(lock)
            .setCustomHeadsUpContentView(mini)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            builder.setForegroundServiceBehavior(Notification.FOREGROUND_SERVICE_IMMEDIATE)
        }
        return builder.build()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val ch = NotificationChannel(CHANNEL_ID, getString(R.string.notif_channel_name), NotificationManager.IMPORTANCE_LOW).apply {
                description = getString(R.string.notif_channel_desc)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                setShowBadge(false)
            }
            getSystemService(NotificationManager::class.java)?.createNotificationChannel(ch)
        }
    }

    private fun stopAndDismiss() {
        stopProgressLoop()
        sleepJob?.cancel()
        releasePlayer()
        PlaybackStore.update { it.copy(isPlaying = false, sleepRemainingSec = 0) }
        LzWidgetUpdater.updateAllAsync(applicationContext, PlaybackStore.current())
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun releasePlayer() {
        runCatching { equalizer?.release() }
        equalizer = null
        runCatching { mediaPlayer?.stop() }
        runCatching { mediaPlayer?.release() }
        mediaPlayer = null
        preparedTrackId = null
    }

    override fun onDestroy() {
        PlaybackStore.isServiceRunning = false
        stopProgressLoop()
        sleepJob?.cancel()
        runCatching { unregisterReceiver(noisyReceiver) }
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) focusRequest?.let { audioManager.abandonAudioFocusRequest(it) }
            else @Suppress("DEPRECATION") audioManager.abandonAudioFocus(focusListener)
        }
        releasePlayer()
        runCatching { mediaSession.release() }
        scope.cancel()
        super.onDestroy()
    }
}
