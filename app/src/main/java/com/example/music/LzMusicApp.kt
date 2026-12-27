package com.example.music

import android.Manifest
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.R
import com.example.music.data.LocalMusicScanner
import com.example.music.model.Track
import com.example.music.model.YelzStrings
import com.example.music.service.MusicPlaybackService
import com.example.music.ui.AddTrackToPlaylistDialog
import com.example.music.ui.CreatePlaylistDialog
import com.example.music.ui.GradientProgressBar
import com.example.music.ui.MusicViewModel
import com.example.music.ui.NowPlayingScreen
import com.example.music.ui.TrackCoverImage
import com.example.music.ui.WidgetBackgroundSheet
import com.example.music.ui.YelzAppBackground
import com.example.music.ui.YelzAppearanceScreen
import com.example.music.ui.YelzAudioFxSheet
import com.example.music.ui.YelzHomeScreen
import com.example.music.ui.YelzLibraryTabScreen
import com.example.music.ui.YelzLyricsSheet
import com.example.music.ui.YelzPinLockScreen
import com.example.music.ui.YelzPlaylistsScreen
import com.example.music.ui.YelzProfileScreen
import com.example.music.ui.YelzSearchScreen
import com.example.music.ui.YelzSplashScreen
import com.example.music.ui.YelzWidgetsStudioScreen
import com.example.ui.theme.YelzMusicTheme
import kotlinx.coroutines.delay

private enum class YelzTab {
    HOME, SEARCH, LIBRARY, PLAYLISTS, PROFILE
}

@Composable
fun LzMusicApp(
    vm: MusicViewModel = viewModel(),
    incomingDiscordToken: String? = null,
    onConsumeDiscordToken: () -> Unit = {},
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val state by vm.playbackState.collectAsStateWithLifecycle()
    val toastMsg by vm.toastMessage.collectAsStateWithLifecycle()
    val isUnlocked by vm.isUnlocked.collectAsStateWithLifecycle()

    var showSplash by remember { mutableStateOf(true) }
    var currentTab by remember { mutableStateOf(YelzTab.HOME) }
    var showPlayer by remember { mutableStateOf(false) }
    var showAppearance by remember { mutableStateOf(false) }
    var showWidgets by remember { mutableStateOf(false) }
    var showBgSheet by remember { mutableStateOf(false) }
    var showAudioFx by remember { mutableStateOf(false) }
    var showLyrics by remember { mutableStateOf(false) }
    var showCreatePlaylist by remember { mutableStateOf(false) }
    var showNotificationsDialog by remember { mutableStateOf(false) }
    var trackForPlaylist by remember { mutableStateOf<Track?>(null) }
    var hasAudioPerm by remember { mutableStateOf(LocalMusicScanner.hasAudioPermission(context)) }

    LaunchedEffect(Unit) {
        delay(1300)
        showSplash = false
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                val granted = LocalMusicScanner.hasAudioPermission(context)
                if (granted && !hasAudioPerm) {
                    hasAudioPerm = true
                    vm.scanLibrary()
                }
                vm.refreshWidgetsOnResume()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val audioPermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        hasAudioPerm = granted
        if (granted) vm.scanLibrary()
        else vm.showMessage("Permiso denegado. Puedes importar canciones o carpetas manualmente.")
    }

    val notifPermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) vm.activateNotificationPlayer()
        else vm.showMessage("Activa las notificaciones para mostrar el widget en Panel Rápido y Bloqueo.")
    }

    val importAudioLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        if (uris.isNotEmpty()) vm.importAudioFiles(uris)
    }

    val importFolderLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { treeUri ->
        if (treeUri != null) vm.importFolderTree(treeUri)
    }

    val exportBackupLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) vm.exportBackupToUri(uri)
    }

    val importBackupLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) vm.importBackupFromUri(uri)
    }

    LaunchedEffect(incomingDiscordToken) {
        if (!incomingDiscordToken.isNullOrBlank()) {
            vm.connectDiscordWithToken(incomingDiscordToken)
            onConsumeDiscordToken()
        }
    }

    LaunchedEffect(toastMsg) {
        toastMsg?.let { msg ->
            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
            vm.clearToast()
        }
    }

    val requestScan: () -> Unit = {
        if (LocalMusicScanner.hasAudioPermission(context)) {
            hasAudioPerm = true
            vm.scanLibrary()
        } else {
            audioPermLauncher.launch(LocalMusicScanner.requiredAudioPermission())
        }
    }

    val requestNotifAndActivate: () -> Unit = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            vm.activateNotificationPlayer()
        }
    }

    YelzMusicTheme(appearance = state.appearance) {
        Box(modifier = Modifier.fillMaxSize()) {
            YelzAppBackground(appearance = state.appearance)

            when {
                showSplash -> YelzSplashScreen(appearance = state.appearance)
                !isUnlocked && !state.profile.pinHash.isNullOrBlank() -> YelzPinLockScreen(onUnlock = vm::tryUnlockPin)
                else -> {
                    Scaffold(
                        containerColor = Color.Transparent,
                        contentWindowInsets = WindowInsets.safeDrawing,
                        bottomBar = {
                            Column {
                                // Spotify-style floating mini player bar
                                state.currentTrack?.let { track ->
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
                                        tonalElevation = 6.dp,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 10.dp, vertical = 6.dp)
                                            .clickable { showPlayer = true }
                                            .testTag("mini_player_bar"),
                                    ) {
                                        Column {
                                            Row(
                                                modifier = Modifier.padding(start = 8.dp, end = 4.dp, top = 7.dp, bottom = 7.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                TrackCoverImage(
                                                    artUri = track.albumArtUri,
                                                    modifier = Modifier.size(44.dp).clip(RoundedCornerShape(6.dp)),
                                                )
                                                Spacer(Modifier.width(10.dp))
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        track.title,
                                                        style = MaterialTheme.typography.titleSmall,
                                                        color = MaterialTheme.colorScheme.onSurface,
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
                                                IconButton(onClick = vm::toggleLikeCurrent) {
                                                    Icon(
                                                        if (state.isCurrentLiked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                                        contentDescription = stringResource(R.string.cd_like),
                                                        tint = if (state.isCurrentLiked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                                    )
                                                }
                                                IconButton(onClick = vm::togglePlayPause) {
                                                    Icon(
                                                        if (state.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                                        contentDescription = stringResource(R.string.cd_play_pause),
                                                        tint = MaterialTheme.colorScheme.onSurface,
                                                    )
                                                }
                                                IconButton(onClick = vm::playNext) {
                                                    Icon(
                                                        Icons.Rounded.SkipNext,
                                                        contentDescription = stringResource(R.string.cd_next),
                                                        tint = MaterialTheme.colorScheme.onSurface,
                                                    )
                                                }
                                            }
                                            GradientProgressBar(state.progressFraction, heightDp = 2)
                                        }
                                    }
                                }

                                NavigationBar(
                                    containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                                    windowInsets = WindowInsets.navigationBars,
                                ) {
                                    val lang = state.appearance.language
                                    YelzTab.entries.forEach { tab ->
                                        val selected = tab == currentTab
                                        val label = when (tab) {
                                            YelzTab.HOME -> YelzStrings.navHome(lang)
                                            YelzTab.SEARCH -> YelzStrings.navSearch(lang)
                                            YelzTab.LIBRARY -> YelzStrings.navLibrary(lang)
                                            YelzTab.PLAYLISTS -> YelzStrings.navPlaylists(lang)
                                            YelzTab.PROFILE -> YelzStrings.navProfile(lang)
                                        }
                                        val icon = when (tab) {
                                            YelzTab.HOME -> Icons.Rounded.Home
                                            YelzTab.SEARCH -> Icons.Rounded.Search
                                            YelzTab.LIBRARY -> Icons.Rounded.LibraryMusic
                                            YelzTab.PLAYLISTS -> Icons.AutoMirrored.Rounded.QueueMusic
                                            YelzTab.PROFILE -> Icons.Rounded.Person
                                        }
                                        NavigationBarItem(
                                            selected = selected,
                                            onClick = { currentTab = tab },
                                            icon = { Icon(icon, contentDescription = label) },
                                            label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                            colors = NavigationBarItemDefaults.colors(
                                                selectedIconColor = Color.White,
                                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                                indicatorColor = MaterialTheme.colorScheme.primary,
                                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                            ),
                                            modifier = Modifier.testTag("nav_${tab.name.lowercase()}"),
                                        )
                                    }
                                }
                            }
                        },
                    ) { innerPadding ->
                        Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                            Crossfade(targetState = currentTab, label = "tab_fade") { tab ->
                                when (tab) {
                                    YelzTab.HOME -> YelzHomeScreen(
                                        state = state,
                                        onPlayTrackById = vm::playTrackById,
                                        onOpenNowPlaying = { showPlayer = true },
                                        onToggleLike = vm::toggleLikeTrack,
                                        onAddToPlaylist = { trackForPlaylist = it },
                                        onShareTrack = { vm.shareTrack(context, it) },
                                        onSelectPlaylistAndOpen = { idx ->
                                            vm.selectPlaylist(idx)
                                            currentTab = YelzTab.LIBRARY
                                        },
                                        onOpenWidgets = { showWidgets = true },
                                        onOpenAppearance = { showAppearance = true },
                                        onOpenProfile = { currentTab = YelzTab.PROFILE },
                                        onOpenNotifications = { showNotificationsDialog = true },
                                    )
                                    YelzTab.SEARCH -> YelzSearchScreen(
                                        state = state,
                                        onPlayTrackById = vm::playTrackById,
                                        onOpenNowPlaying = { showPlayer = true },
                                        onToggleLike = vm::toggleLikeTrack,
                                        onAddToPlaylist = { trackForPlaylist = it },
                                    )
                                    YelzTab.LIBRARY -> YelzLibraryTabScreen(
                                        state = state,
                                        hasAudioPermission = hasAudioPerm,
                                        onScan = requestScan,
                                        onImportFiles = { importAudioLauncher.launch(arrayOf("audio/*")) },
                                        onImportFolder = { importFolderLauncher.launch(null) },
                                        onPlayTrackById = vm::playTrackById,
                                        onOpenNowPlaying = { showPlayer = true },
                                        onToggleLike = vm::toggleLikeTrack,
                                        onAddToPlaylist = { trackForPlaylist = it },
                                    )
                                    YelzTab.PLAYLISTS -> YelzPlaylistsScreen(
                                        state = state,
                                        onCreatePlaylist = { showCreatePlaylist = true },
                                        onRenamePlaylist = vm::renamePlaylist,
                                        onDeletePlaylist = vm::deletePlaylist,
                                        onSelectAndPlayPlaylist = { idx ->
                                            vm.selectPlaylist(idx)
                                            vm.playTrack(0, idx)
                                            showPlayer = true
                                        },
                                        onSetPlaylistCover = vm::updatePlaylistCover,
                                    )
                                    YelzTab.PROFILE -> YelzProfileScreen(
                                        state = state,
                                        onUpdateProfile = vm::updateProfile,
                                        onUpdateAppearance = vm::updateAppearance,
                                        onPickProfilePhoto = vm::importProfilePhoto,
                                        onOpenAppearance = { showAppearance = true },
                                        onOpenWidgets = { showWidgets = true },
                                        onSetPinLock = vm::setPinLock,
                                        onExportBackup = { exportBackupLauncher.launch("yelz_music_backup.json") },
                                        onImportBackup = { importBackupLauncher.launch(arrayOf("application/json", "*/*")) },
                                        onClearCache = vm::clearCache,
                                        onResetAll = vm::resetAll,
                                        onShareCurrent = { state.currentTrack?.let { vm.shareTrack(context, it) } },
                                        onCopyDiscordStatus = { status -> vm.copyTrackText(context, status) },
                                        onSendDiscordWebhook = vm::sendCurrentTrackToDiscordWebhook,
                                        onShareToDiscord = { vm.shareCurrentToDiscord(context) },
                                        onDisconnectDiscord = vm::disconnectDiscord,
                                    )
                                }
                            }
                        }
                    }

                    // Full-screen Now Playing overlay
                    AnimatedVisibility(
                        visible = showPlayer,
                        enter = slideInVertically { it / 2 } + fadeIn(),
                        exit = slideOutVertically { it / 2 } + fadeOut(),
                    ) {
                        NowPlayingScreen(
                            state = state,
                            onPrev = vm::playPrevious,
                            onPlayPause = vm::togglePlayPause,
                            onNext = vm::playNext,
                            onStop = vm::stopPlayback,
                            onLoop = vm::cycleLoop,
                            onLike = vm::toggleLikeCurrent,
                            onShuffle = vm::toggleShuffle,
                            onSkip3 = vm::skipThree,
                            onSkip5 = vm::skipFive,
                            onSeekDelta = vm::seekByDelta,
                            onNextPlaylist = vm::nextPlaylist,
                            onSeek = vm::seekTo,
                            onOpenWidgets = { showWidgets = true },
                            onOpenAudioFx = { showAudioFx = true },
                            onOpenLyrics = { showLyrics = true },
                            onShare = { state.currentTrack?.let { vm.shareTrack(context, it) } },
                            onAddToPlaylist = { state.currentTrack?.let { trackForPlaylist = it } },
                            onClose = { showPlayer = false },
                        )
                    }

                    // Diseño Neon overlay
                    AnimatedVisibility(visible = showAppearance, enter = fadeIn(), exit = fadeOut()) {
                        YelzAppearanceScreen(
                            appearance = state.appearance,
                            onUpdateAppearance = vm::updateAppearance,
                            onImportBgImage = vm::importAppBackgroundImage,
                            onImportBgVideo = vm::importAppBackgroundVideo,
                            onImportCustomLogo = vm::importCustomLogo,
                            onClose = { showAppearance = false },
                        )
                    }

                    // Widgets Studio overlay
                    AnimatedVisibility(visible = showWidgets, enter = fadeIn(), exit = fadeOut()) {
                        YelzWidgetsStudioScreen(
                            state = state,
                            onOpenBackgroundSheet = { showBgSheet = true },
                            onOpenPlayer = {
                                showWidgets = false
                                showPlayer = true
                            },
                            onPinWidget = vm::pinHomeWidget,
                            onActivateNotification = requestNotifAndActivate,
                            onPrev = vm::playPrevious,
                            onPlayPause = vm::togglePlayPause,
                            onNext = vm::playNext,
                            onLoop = vm::cycleLoop,
                            onLike = vm::toggleLikeCurrent,
                            onShuffle = vm::toggleShuffle,
                            onSkip3 = vm::skipThree,
                            onNextPlaylist = vm::nextPlaylist,
                            onPreviewClose = {
                                MusicPlaybackService.sendAction(context, MusicPlaybackService.ACTION_CLOSE)
                                vm.showMessage("Reproductor de notificación cerrado")
                            },
                            onClose = { showWidgets = false },
                        )
                    }
                }
            }

            // Bottom sheets & dialogs
            if (showBgSheet) {
                WidgetBackgroundSheet(
                    config = state.widgetConfig,
                    onDismiss = { showBgSheet = false },
                    onUseCurrentWallpaper = vm::useCurrentDeviceWallpaper,
                    onPickImageUri = vm::pickCustomWidgetImage,
                    onUpdateConfig = vm::updateWidgetConfig,
                )
            }

            if (showAudioFx) {
                YelzAudioFxSheet(
                    fx = state.audioFx,
                    sleepRemainingSec = state.sleepRemainingSec,
                    onUpdateFx = vm::updateAudioFx,
                    onSetSleepTimer = vm::setSleepTimer,
                    onDismiss = { showAudioFx = false },
                )
            }

            if (showLyrics) {
                state.currentTrack?.let { tr ->
                    YelzLyricsSheet(
                        track = tr,
                        lyricsText = state.lyricsByTrackId[tr.id].orEmpty(),
                        karaokeEnabled = state.appearance.karaokeEnabled,
                        onToggleKaraoke = { en -> vm.updateAppearance { it.copy(karaokeEnabled = en) } },
                        onSaveLyrics = { text -> vm.saveLyrics(tr.id, text) },
                        onDismiss = { showLyrics = false },
                    )
                } ?: run { showLyrics = false }
            }

            if (showCreatePlaylist) {
                CreatePlaylistDialog(
                    onDismiss = { showCreatePlaylist = false },
                    onCreate = vm::createPlaylist,
                )
            }

            if (showNotificationsDialog) {
                AlertDialog(
                    onDismissRequest = { showNotificationsDialog = false },
                    title = { Text("Estado de Yelz Music") },
                    text = {
                        Text(
                            "Canciones cargadas: ${state.allTracks.size}\n" +
                                "Favoritas: ${state.likedIds.size}\n" +
                                "Minutos escuchados: ${state.totalListenMinutes}\n" +
                                (if (state.sleepRemainingSec > 0) "Temporizador activo: ${state.sleepRemainingSec / 60}m" else "Sin temporizador activo"),
                        )
                    },
                    confirmButton = {
                        TextButton(onClick = {
                            showNotificationsDialog = false
                            requestNotifAndActivate()
                        }) { Text("Activar reproductor") }
                    },
                    dismissButton = {
                        TextButton(onClick = { showNotificationsDialog = false }) { Text("Cerrar") }
                    },
                )
            }

            trackForPlaylist?.let { track ->
                AddTrackToPlaylistDialog(
                    track = track,
                    playlists = state.playlists,
                    onDismiss = { trackForPlaylist = null },
                    onToggleTrack = vm::toggleTrackInPlaylist,
                    onDeletePlaylist = vm::deletePlaylist,
                    onOpenCreate = { showCreatePlaylist = true },
                )
            }
        }
    }
}
