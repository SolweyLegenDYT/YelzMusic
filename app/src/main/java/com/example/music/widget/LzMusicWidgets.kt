package com.example.music.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.os.Build
import android.view.View
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import com.example.music.data.LocalMusicScanner
import com.example.music.data.MusicPreferencesRepository
import com.example.music.model.LoopMode
import com.example.music.model.PlaybackState
import com.example.music.model.Track
import com.example.music.model.WidgetConfig
import com.example.music.model.formatTimeMs
import com.example.music.service.MusicPlaybackService
import com.example.music.service.PlaybackStore
import com.example.music.service.WidgetActionReceiver
import com.example.music.util.BitmapEffects
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

object LzWidgetUpdater {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private var cachedBgKey: String = ""
    private var cachedSmallBg: Bitmap? = null
    private var cachedMediumBg: Bitmap? = null
    private var cachedLargeBg: Bitmap? = null
    private var cached2x2Bg: Bitmap? = null
    private var cached5x2Bg: Bitmap? = null
    private var cachedNotifMiniBg: Bitmap? = null

    private var cachedCoverTrackId: String? = "__init__"
    private var cachedCoverSmall: Bitmap? = null
    private var cachedCoverLarge: Bitmap? = null
    private var cachedLockBlurBg: Bitmap? = null

    fun invalidateBackgroundCache() {
        cachedBgKey = ""
        cachedSmallBg = null
        cachedMediumBg = null
        cachedLargeBg = null
        cached2x2Bg = null
        cached5x2Bg = null
        cachedNotifMiniBg = null
    }

    fun updateAllAsync(context: Context, state: PlaybackState = PlaybackStore.current()) {
        val appContext = context.applicationContext
        scope.launch {
            runCatching {
                ensureCaches(appContext, state.widgetConfig, state.currentTrack)
                updateWidgetProviders(appContext, state)
            }
        }
    }

    fun updateAllSync(context: Context, state: PlaybackState) {
        val appContext = context.applicationContext
        runCatching {
            ensureCaches(appContext, state.widgetConfig, state.currentTrack)
            updateWidgetProviders(appContext, state)
        }
    }

    fun buildMiniNotificationViews(context: Context, state: PlaybackState): RemoteViews {
        val appContext = context.applicationContext
        ensureCaches(appContext, state.widgetConfig, state.currentTrack)
        val views = RemoteViews(appContext.packageName, R.layout.notif_lz_mini)
        val track = state.currentTrack
        views.setImageViewBitmap(R.id.notif_bg, cachedNotifMiniBg)
        views.setImageViewBitmap(R.id.notif_cover, cachedCoverSmall)
        views.setTextViewText(R.id.notif_title, track?.title ?: appContext.getString(R.string.widget_no_track))
        views.setTextViewText(R.id.notif_artist, track?.artist ?: appContext.getString(R.string.widget_tap_open))
        views.setTextColor(R.id.notif_title, state.widgetConfig.textColorHex.toInt())
        views.setProgressBar(R.id.notif_progress, 100, (state.progressFraction * 100f).toInt(), false)
        views.setImageViewResource(R.id.notif_play_pause, if (state.isPlaying) R.drawable.ic_w_pause else R.drawable.ic_w_play)
        views.setImageViewResource(R.id.notif_loop, loopIconRes(state.loopMode))
        views.setOnClickPendingIntent(R.id.notif_cover, openAppPendingIntent(appContext, 100))
        views.setOnClickPendingIntent(R.id.notif_root, openAppPendingIntent(appContext, 101))
        views.setOnClickPendingIntent(R.id.notif_prev, actionPendingIntent(appContext, MusicPlaybackService.ACTION_PREV, 102))
        views.setOnClickPendingIntent(R.id.notif_play_pause, actionPendingIntent(appContext, MusicPlaybackService.ACTION_PLAY_PAUSE, 103))
        views.setOnClickPendingIntent(R.id.notif_next, actionPendingIntent(appContext, MusicPlaybackService.ACTION_NEXT, 104))
        views.setOnClickPendingIntent(R.id.notif_loop, actionPendingIntent(appContext, MusicPlaybackService.ACTION_LOOP, 105))
        views.setOnClickPendingIntent(R.id.notif_skip3, actionPendingIntent(appContext, MusicPlaybackService.ACTION_SKIP_3, 106))
        views.setOnClickPendingIntent(R.id.notif_close, actionPendingIntent(appContext, MusicPlaybackService.ACTION_CLOSE, 107))
        return views
    }

    fun buildLockNotificationViews(context: Context, state: PlaybackState): RemoteViews {
        val appContext = context.applicationContext
        ensureCaches(appContext, state.widgetConfig, state.currentTrack)
        val views = RemoteViews(appContext.packageName, R.layout.notif_lz_lock)
        val track = state.currentTrack
        views.setImageViewBitmap(R.id.lock_bg_blur, cachedLockBlurBg)
        views.setImageViewBitmap(R.id.lock_cover, cachedCoverSmall)
        views.setTextViewText(R.id.lock_badge, state.activePlaylist?.name?.uppercase() ?: "YELZ MUSIC")
        views.setTextViewText(R.id.lock_title, track?.title ?: appContext.getString(R.string.widget_no_track))
        views.setTextViewText(R.id.lock_artist, track?.artist ?: appContext.getString(R.string.widget_tap_open))
        views.setTextViewText(R.id.lock_pos, formatTimeMs(state.positionMs))
        views.setTextViewText(R.id.lock_dur, formatTimeMs(state.durationMs))
        views.setProgressBar(R.id.lock_progress, 100, (state.progressFraction * 100f).toInt(), false)
        views.setImageViewResource(R.id.lock_play_pause, if (state.isPlaying) R.drawable.ic_w_pause else R.drawable.ic_w_play)
        views.setImageViewResource(R.id.lock_loop, loopIconRes(state.loopMode))
        views.setImageViewResource(R.id.lock_like, if (state.isCurrentLiked) R.drawable.ic_w_heart_filled else R.drawable.ic_w_heart_outline)
        views.setOnClickPendingIntent(R.id.lock_cover, openAppPendingIntent(appContext, 200))
        views.setOnClickPendingIntent(R.id.lock_root, openAppPendingIntent(appContext, 201))
        views.setOnClickPendingIntent(R.id.lock_prev, actionPendingIntent(appContext, MusicPlaybackService.ACTION_PREV, 202))
        views.setOnClickPendingIntent(R.id.lock_play_pause, actionPendingIntent(appContext, MusicPlaybackService.ACTION_PLAY_PAUSE, 203))
        views.setOnClickPendingIntent(R.id.lock_next, actionPendingIntent(appContext, MusicPlaybackService.ACTION_NEXT, 204))
        views.setOnClickPendingIntent(R.id.lock_loop, actionPendingIntent(appContext, MusicPlaybackService.ACTION_LOOP, 205))
        views.setOnClickPendingIntent(R.id.lock_like, actionPendingIntent(appContext, MusicPlaybackService.ACTION_LIKE, 206))
        views.setOnClickPendingIntent(R.id.lock_skip3, actionPendingIntent(appContext, MusicPlaybackService.ACTION_SKIP_3, 207))
        return views
    }

    private fun updateWidgetProviders(context: Context, state: PlaybackState) {
        val m = AppWidgetManager.getInstance(context)
        m.getAppWidgetIds(ComponentName(context, LzWidgetSmallProvider::class.java)).takeIf { it.isNotEmpty() }?.let { ids ->
            val rv = buildSmallWidget(context, state); ids.forEach { m.updateAppWidget(it, rv) }
        }
        m.getAppWidgetIds(ComponentName(context, LzWidgetMediumProvider::class.java)).takeIf { it.isNotEmpty() }?.let { ids ->
            val rv = buildMediumWidget(context, state); ids.forEach { m.updateAppWidget(it, rv) }
        }
        m.getAppWidgetIds(ComponentName(context, LzWidgetLargeProvider::class.java)).takeIf { it.isNotEmpty() }?.let { ids ->
            val rv = buildLargeWidget(context, state); ids.forEach { m.updateAppWidget(it, rv) }
        }
        m.getAppWidgetIds(ComponentName(context, YelzWidget2x2Provider::class.java)).takeIf { it.isNotEmpty() }?.let { ids ->
            val rv = build2x2Widget(context, state); ids.forEach { m.updateAppWidget(it, rv) }
        }
        m.getAppWidgetIds(ComponentName(context, YelzWidget5x2Provider::class.java)).takeIf { it.isNotEmpty() }?.let { ids ->
            val rv = build5x2Widget(context, state); ids.forEach { m.updateAppWidget(it, rv) }
        }
    }

    private fun buildSmallWidget(context: Context, state: PlaybackState): RemoteViews {
        val rv = RemoteViews(context.packageName, R.layout.widget_lz_small)
        val t = state.currentTrack
        val cfg = state.widgetConfig
        rv.setImageViewBitmap(R.id.widget_bg, cachedSmallBg)
        rv.setImageViewBitmap(R.id.widget_cover, cachedCoverSmall)
        rv.setTextViewText(R.id.widget_title, t?.title ?: context.getString(R.string.widget_no_track))
        rv.setTextColor(R.id.widget_title, cfg.textColorHex.toInt())
        rv.setTextViewText(R.id.widget_subtitle, if (t != null) { if (cfg.showAlbumName) "${t.artist} · ${t.album}" else t.artist } else context.getString(R.string.widget_tap_open))
        rv.setTextViewText(R.id.widget_time, formatTimeMs(state.positionMs))
        rv.setProgressBar(R.id.widget_progress, 100, (state.progressFraction * 100f).toInt(), false)
        bindCommonButtons(context, rv, state, 300)
        return rv
    }

    private fun buildMediumWidget(context: Context, state: PlaybackState): RemoteViews {
        val rv = RemoteViews(context.packageName, R.layout.widget_lz_medium)
        val t = state.currentTrack
        val cfg = state.widgetConfig
        rv.setImageViewBitmap(R.id.widget_bg, cachedMediumBg)
        rv.setImageViewBitmap(R.id.widget_cover, cachedCoverSmall)
        rv.setTextViewText(R.id.widget_album, if (cfg.showAlbumName) t?.album ?: state.activePlaylist?.name ?: "YELZ MUSIC" else "")
        rv.setTextViewText(R.id.widget_title, t?.title ?: context.getString(R.string.widget_no_track))
        rv.setTextColor(R.id.widget_title, cfg.textColorHex.toInt())
        rv.setTextViewText(R.id.widget_artist, t?.artist ?: context.getString(R.string.widget_tap_open))
        rv.setTextViewText(R.id.widget_pos, formatTimeMs(state.positionMs))
        rv.setTextViewText(R.id.widget_dur, formatTimeMs(state.durationMs))
        rv.setProgressBar(R.id.widget_progress, 100, (state.progressFraction * 100f).toInt(), false)
        bindCommonButtons(context, rv, state, 400)
        return rv
    }

    private fun buildLargeWidget(context: Context, state: PlaybackState): RemoteViews {
        val rv = RemoteViews(context.packageName, R.layout.widget_lz_large)
        val t = state.currentTrack
        val cfg = state.widgetConfig
        rv.setImageViewBitmap(R.id.widget_bg, cachedLargeBg)
        rv.setImageViewBitmap(R.id.widget_cover, cachedCoverLarge)
        rv.setTextViewText(R.id.widget_playlist_badge, state.activePlaylist?.name?.uppercase() ?: "YELZ MUSIC")
        rv.setTextViewText(R.id.widget_title, t?.title ?: context.getString(R.string.widget_no_track))
        rv.setTextColor(R.id.widget_title, cfg.textColorHex.toInt())
        rv.setTextViewText(R.id.widget_artist, t?.artist ?: context.getString(R.string.widget_tap_open))
        rv.setTextViewText(R.id.widget_album, if (cfg.showAlbumName) t?.album ?: "" else "")
        rv.setTextViewText(R.id.widget_pos, formatTimeMs(state.positionMs))
        rv.setTextViewText(R.id.widget_dur, formatTimeMs(state.durationMs))
        rv.setProgressBar(R.id.widget_progress, 100, (state.progressFraction * 100f).toInt(), false)
        bindCommonButtons(context, rv, state, 500)
        return rv
    }

    private fun build2x2Widget(context: Context, state: PlaybackState): RemoteViews {
        val rv = RemoteViews(context.packageName, R.layout.widget_lz_2x2)
        val t = state.currentTrack
        rv.setImageViewBitmap(R.id.widget_bg, cached2x2Bg)
        rv.setImageViewBitmap(R.id.widget_cover, cachedCoverSmall)
        rv.setTextViewText(R.id.widget_title, t?.title ?: context.getString(R.string.widget_no_track))
        rv.setTextColor(R.id.widget_title, state.widgetConfig.textColorHex.toInt())
        rv.setImageViewResource(R.id.btn_play_pause, if (state.isPlaying) R.drawable.ic_w_pause else R.drawable.ic_w_play)
        rv.setOnClickPendingIntent(R.id.widget_cover, openAppPendingIntent(context, 600))
        rv.setOnClickPendingIntent(R.id.btn_prev, actionPendingIntent(context, MusicPlaybackService.ACTION_PREV, 601))
        rv.setOnClickPendingIntent(R.id.btn_play_pause, actionPendingIntent(context, MusicPlaybackService.ACTION_PLAY_PAUSE, 602))
        rv.setOnClickPendingIntent(R.id.btn_next, actionPendingIntent(context, MusicPlaybackService.ACTION_NEXT, 603))
        return rv
    }

    private fun build5x2Widget(context: Context, state: PlaybackState): RemoteViews {
        val rv = RemoteViews(context.packageName, R.layout.widget_lz_5x2)
        val t = state.currentTrack
        val cfg = state.widgetConfig
        rv.setImageViewBitmap(R.id.widget_bg, cached5x2Bg)
        rv.setImageViewBitmap(R.id.widget_cover, cachedCoverLarge)
        rv.setTextViewText(R.id.widget_album, if (cfg.showAlbumName) t?.album ?: state.activePlaylist?.name ?: "YELZ MUSIC" else "YELZ MUSIC")
        rv.setTextViewText(R.id.widget_title, t?.title ?: context.getString(R.string.widget_no_track))
        rv.setTextColor(R.id.widget_title, cfg.textColorHex.toInt())
        rv.setTextViewText(R.id.widget_artist, t?.artist ?: context.getString(R.string.widget_tap_open))
        rv.setTextViewText(R.id.widget_pos, formatTimeMs(state.positionMs))
        rv.setTextViewText(R.id.widget_dur, formatTimeMs(state.durationMs))
        rv.setProgressBar(R.id.widget_progress, 100, (state.progressFraction * 100f).toInt(), false)
        bindCommonButtons(context, rv, state, 700)
        return rv
    }

    private fun bindCommonButtons(context: Context, rv: RemoteViews, state: PlaybackState, reqBase: Int) {
        val cfg = state.widgetConfig
        rv.setImageViewResource(R.id.btn_play_pause, if (state.isPlaying) R.drawable.ic_w_pause else R.drawable.ic_w_play)
        rv.setImageViewResource(R.id.btn_loop, loopIconRes(state.loopMode))
        rv.setImageViewResource(R.id.btn_like, if (state.isCurrentLiked) R.drawable.ic_w_heart_filled else R.drawable.ic_w_heart_outline)
        rv.setImageViewResource(R.id.btn_shuffle, if (state.isShuffle) R.drawable.ic_w_shuffle_on else R.drawable.ic_w_shuffle)

        rv.setViewVisibility(R.id.btn_prev, if (cfg.showPrevNext) View.VISIBLE else View.GONE)
        rv.setViewVisibility(R.id.btn_next, if (cfg.showPrevNext) View.VISIBLE else View.GONE)
        rv.setViewVisibility(R.id.btn_loop, if (cfg.showLoop) View.VISIBLE else View.GONE)
        rv.setViewVisibility(R.id.btn_like, if (cfg.showLike) View.VISIBLE else View.GONE)
        rv.setViewVisibility(R.id.btn_shuffle, if (cfg.showShuffle) View.VISIBLE else View.GONE)
        rv.setViewVisibility(R.id.btn_skip3, if (cfg.showSkip3) View.VISIBLE else View.GONE)
        rv.setViewVisibility(R.id.btn_playlist, if (cfg.showNextPlaylist) View.VISIBLE else View.GONE)

        rv.setOnClickPendingIntent(R.id.widget_cover, openAppPendingIntent(context, reqBase + 0))
        rv.setOnClickPendingIntent(R.id.widget_info_tap, openAppPendingIntent(context, reqBase + 1))
        rv.setOnClickPendingIntent(R.id.btn_prev, actionPendingIntent(context, MusicPlaybackService.ACTION_PREV, reqBase + 2))
        rv.setOnClickPendingIntent(R.id.btn_play_pause, actionPendingIntent(context, MusicPlaybackService.ACTION_PLAY_PAUSE, reqBase + 3))
        rv.setOnClickPendingIntent(R.id.btn_next, actionPendingIntent(context, MusicPlaybackService.ACTION_NEXT, reqBase + 4))
        rv.setOnClickPendingIntent(R.id.btn_loop, actionPendingIntent(context, MusicPlaybackService.ACTION_LOOP, reqBase + 5))
        rv.setOnClickPendingIntent(R.id.btn_like, actionPendingIntent(context, MusicPlaybackService.ACTION_LIKE, reqBase + 6))
        rv.setOnClickPendingIntent(R.id.btn_shuffle, actionPendingIntent(context, MusicPlaybackService.ACTION_SHUFFLE, reqBase + 7))
        rv.setOnClickPendingIntent(R.id.btn_skip3, actionPendingIntent(context, MusicPlaybackService.ACTION_SKIP_3, reqBase + 8))
        rv.setOnClickPendingIntent(R.id.btn_playlist, actionPendingIntent(context, MusicPlaybackService.ACTION_NEXT_PLAYLIST, reqBase + 9))
    }

    @Synchronized
    private fun ensureCaches(context: Context, config: WidgetConfig, track: Track?) {
        val bgKey = "${config.bgType}|${config.presetId}|${config.gradientId}|${config.solidColorHex}|${config.customImagePath}|${(config.blurAmount * 100).toInt()}|${(config.overlayOpacity * 100).toInt()}|${config.cornerRadiusDp}|${config.borderEnabled}|${config.neonEnabled}|${config.rainbowEnabled}|${config.buttonColorHex}"
        if (bgKey != cachedBgKey || cachedSmallBg == null || cachedMediumBg == null || cachedLargeBg == null || cached2x2Bg == null || cached5x2Bg == null || cachedNotifMiniBg == null) {
            val radius = (config.cornerRadiusDp * context.resources.displayMetrics.density).coerceIn(12f, 48f)
            cachedSmallBg = BitmapEffects.renderWidgetBackground(context, config, 480, 128, radius * 0.8f)
            cachedMediumBg = BitmapEffects.renderWidgetBackground(context, config, 480, 232, radius * 0.9f)
            cachedLargeBg = BitmapEffects.renderWidgetBackground(context, config, 420, 420, radius)
            cached2x2Bg = BitmapEffects.renderWidgetBackground(context, config, 220, 220, radius * 0.85f)
            cached5x2Bg = BitmapEffects.renderWidgetBackground(context, config, 520, 210, radius * 0.9f)
            cachedNotifMiniBg = BitmapEffects.renderWidgetBackground(context, config, 480, 112, 0f)
            cachedBgKey = bgKey
        }
        val trackKey = track?.id ?: "__empty__"
        if (trackKey != cachedCoverTrackId || cachedCoverSmall == null || cachedCoverLarge == null || cachedLockBlurBg == null) {
            val rawCover = BitmapEffects.loadTrackCover(context, track, maxSize = 240)
            cachedCoverSmall = BitmapEffects.roundCorners(BitmapEffects.centerCropSquare(rawCover, 128), 22f)
            cachedCoverLarge = BitmapEffects.roundCorners(BitmapEffects.centerCropSquare(rawCover, 220), 30f)
            cachedLockBlurBg = BitmapEffects.renderBlurredCoverBackground(rawCover, 480, 220, 0f)
            cachedCoverTrackId = trackKey
        }
    }

    private fun loopIconRes(mode: LoopMode): Int = when (mode) {
        LoopMode.OFF -> R.drawable.ic_w_loop_off
        LoopMode.ALL -> R.drawable.ic_w_loop_all
        LoopMode.ONE -> R.drawable.ic_w_loop_one
    }

    private fun openAppPendingIntent(context: Context, requestCode: Int): PendingIntent =
        PendingIntent.getActivity(
            context, requestCode,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

    private fun actionPendingIntent(context: Context, action: String, requestCode: Int): PendingIntent =
        PendingIntent.getBroadcast(
            context, requestCode,
            Intent(context, WidgetActionReceiver::class.java).apply { this.action = action },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

    fun requestPinWidget(context: Context, providerClass: Class<out AppWidgetProvider>): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return false
        val manager = AppWidgetManager.getInstance(context)
        if (!manager.isRequestPinAppWidgetSupported) return false
        return runCatching { manager.requestPinAppWidget(ComponentName(context, providerClass), null, null) }.getOrDefault(false)
    }
}

abstract class BaseLzWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        val appContext = context.applicationContext
        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            runCatching {
                val state = PlaybackStore.current()
                if (state.allTracks.isEmpty()) {
                    val prefs = MusicPreferencesRepository(appContext).getSnapshot()
                    val scanned = LocalMusicScanner.scanDeviceTracks(appContext)
                    val merged = (scanned + prefs.importedTracks).distinctBy { it.contentUri }
                    val playlists = LocalMusicScanner.buildPlaylists(merged, prefs.likedIds, prefs.customPlaylists, prefs.trackStats)
                    val lastIdx = merged.indexOfFirst { it.id == prefs.lastTrackId }.takeIf { it >= 0 } ?: if (merged.isNotEmpty()) 0 else -1
                    PlaybackStore.update {
                        it.copy(
                            allTracks = merged, playlists = playlists, currentTrackIndex = lastIdx,
                            loopMode = prefs.loopMode, isShuffle = prefs.isShuffle, likedIds = prefs.likedIds,
                            widgetConfig = prefs.widgetConfig, appearance = prefs.appearance,
                            profile = prefs.profile, audioFx = prefs.audioFx, trackStats = prefs.trackStats,
                            lyricsByTrackId = prefs.lyricsByTrackId,
                            durationMs = merged.getOrNull(lastIdx)?.durationMs ?: 0L,
                        )
                    }
                }
                LzWidgetUpdater.updateAllSync(appContext, PlaybackStore.current())
            }
            pendingResult.finish()
        }
    }
}

class LzWidgetSmallProvider : BaseLzWidgetProvider()
class LzWidgetMediumProvider : BaseLzWidgetProvider()
class LzWidgetLargeProvider : BaseLzWidgetProvider()
class YelzWidget2x2Provider : BaseLzWidgetProvider()
class YelzWidget5x2Provider : BaseLzWidgetProvider()
