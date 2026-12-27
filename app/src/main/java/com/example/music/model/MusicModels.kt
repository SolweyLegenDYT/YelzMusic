package com.example.music.model

import androidx.annotation.DrawableRes
import com.example.R

enum class LoopMode {
    OFF,
    ALL,
    ONE;

    fun next(): LoopMode = when (this) {
        OFF -> ALL
        ALL -> ONE
        ONE -> OFF
    }

    fun labelEs(): String = when (this) {
        OFF -> "Sin repetir"
        ALL -> "Repetir todo"
        ONE -> "Repetir una"
    }
}

enum class WidgetBgType {
    CURRENT_WALLPAPER,
    LOCK_WALLPAPER,
    CUSTOM_IMAGE,
    PRESET,
    GRADIENT,
    SOLID_COLOR;

    fun labelEs(): String = when (this) {
        CURRENT_WALLPAPER -> "Mi fondo actual"
        LOCK_WALLPAPER -> "Fondo bloqueo"
        CUSTOM_IMAGE -> "Subir imagen"
        PRESET -> "Presets HD"
        GRADIENT -> "Degradado"
        SOLID_COLOR -> "Color sólido"
    }
}

data class Track(
    val id: String,
    val title: String,
    val artist: String,
    val album: String,
    val durationMs: Long,
    val contentUri: String,
    val albumArtUri: String? = null,
    val genre: String = "Pop",
    val isImported: Boolean = false,
)

data class Playlist(
    val id: String,
    val name: String,
    val trackIds: List<String>,
    val isSystem: Boolean = false,
    val coverUri: String? = null,
    val isVideoCover: Boolean = false,
)

data class WidgetPreset(
    val id: String,
    val label: String,
    @DrawableRes val drawableRes: Int,
)

data class WidgetGradient(
    val id: String,
    val label: String,
    val startColor: Long,
    val endColor: Long,
    val accentColor: Long,
)

data class WidgetConfig(
    val bgType: WidgetBgType = WidgetBgType.PRESET,
    val presetId: String = "user_custom",
    val gradientId: String = "crimson_ice",
    val solidColorHex: Long = 0xFF141826,
    val customImagePath: String? = null,
    val blurAmount: Float = 0.45f,
    val overlayOpacity: Float = 0.58f,
    val borderEnabled: Boolean = true,
    val shadowEnabled: Boolean = true,
    val neonEnabled: Boolean = true,
    val rainbowEnabled: Boolean = false,
    val textColorHex: Long = 0xFFFFFFFF,
    val buttonColorHex: Long = 0xFFFF3B7F,
    val fontId: String = "poppins",
    val buttonShape: ShapeStyle = ShapeStyle.PILL,
    val showAlbumName: Boolean = true,
    val showPrevNext: Boolean = true,
    val showLoop: Boolean = true,
    val showLike: Boolean = true,
    val showShuffle: Boolean = true,
    val showSkip3: Boolean = true,
    val showNextPlaylist: Boolean = true,
    val cornerRadiusDp: Int = 22,
)

data class PlaybackState(
    val allTracks: List<Track> = emptyList(),
    val playlists: List<Playlist> = emptyList(),
    val currentPlaylistIndex: Int = 0,
    val currentTrackIndex: Int = -1,
    val isPlaying: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val loopMode: LoopMode = LoopMode.OFF,
    val isShuffle: Boolean = false,
    val likedIds: Set<String> = emptySet(),
    val trackStats: Map<String, TrackStat> = emptyMap(),
    val lyricsByTrackId: Map<String, String> = emptyMap(),
    val isScanning: Boolean = false,
    val statusMessage: String? = null,
    val widgetConfig: WidgetConfig = WidgetConfig(),
    val appearance: AppAppearanceConfig = AppAppearanceConfig(),
    val profile: ProfileConfig = ProfileConfig(),
    val audioFx: AudioFxConfig = AudioFxConfig(),
    val sleepRemainingSec: Int = 0,
) {
    val activePlaylist: Playlist?
        get() = playlists.getOrNull(currentPlaylistIndex)

    val queueTracks: List<Track>
        get() {
            val playlist = activePlaylist ?: return allTracks
            val map = allTracks.associateBy { it.id }
            return playlist.trackIds.mapNotNull { map[it] }.ifEmpty { allTracks }
        }

    val currentTrack: Track?
        get() {
            val q = queueTracks
            return if (currentTrackIndex in q.indices) q[currentTrackIndex] else null
        }

    val isCurrentLiked: Boolean
        get() = currentTrack?.id?.let { likedIds.contains(it) } == true

    val progressFraction: Float
        get() = if (durationMs > 0L) (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f

    val totalListenMinutes: Int
        get() = (trackStats.values.sumOf { it.totalListenMs } / 60_000L).toInt()

    val topTrack: Track?
        get() {
            val bestId = trackStats.maxByOrNull { it.value.playCount }?.key ?: return null
            return allTracks.firstOrNull { it.id == bestId }
        }

    val topArtist: String?
        get() {
            if (trackStats.isEmpty()) return null
            val byId = allTracks.associateBy { it.id }
            return trackStats.entries
                .mapNotNull { (id, st) -> byId[id]?.artist?.let { it to st.playCount } }
                .groupBy({ it.first }, { it.second })
                .maxByOrNull { (_, counts) -> counts.sum() }
                ?.key
        }
}

object WidgetCatalog {
    val presets: List<WidgetPreset> = listOf(
        WidgetPreset("user_custom", "Yelz Portada", R.drawable.img_bg_user_custom),
        WidgetPreset("galaxy", "Galaxia", R.drawable.img_bg_galaxy),
        WidgetPreset("neon_city", "Ciudad Neon", R.drawable.img_bg_neon_city),
        WidgetPreset("anime", "Anime", R.drawable.img_bg_anime),
        WidgetPreset("beach", "Playa", R.drawable.img_bg_beach),
        WidgetPreset("minimal", "Minimal", R.drawable.img_bg_minimal),
    )

    val gradients: List<WidgetGradient> = listOf(
        WidgetGradient("crimson_ice", "Rojo & Hielo", 0xFF3E0A1D, 0xFF0A2454, 0xFFFF3B7F),
        WidgetGradient("violet_night", "Morado Neon", 0xFF2B1055, 0xFF7597DE, 0xFF9B5CFF),
        WidgetGradient("cyber_sunset", "Atardecer", 0xFFFF2A6D, 0xFF421C52, 0xFFFF8A65),
        WidgetGradient("ocean_deep", "Océano", 0xFF0F2027, 0xFF2C5364, 0xFF22D3EE),
        WidgetGradient("emerald_dark", "Esmeralda", 0xFF093028, 0xFF237A57, 0xFF2CE59B),
        WidgetGradient("rainbow_dark", "Neon RGB", 0xFF5A1040, 0xFF103F6E, 0xFFFF3B7F),
    )

    val solidColors: List<Long> = listOf(
        0xFF0D0F18,
        0xFF000000,
        0xFF1F1020,
        0xFF0E1D33,
        0xFF2B0E08,
        0xFF102A24,
        0xFF261A3B,
        0xFF33111E,
    )

    fun presetById(id: String): WidgetPreset =
        presets.firstOrNull { it.id == id } ?: presets.first()

    fun gradientById(id: String): WidgetGradient =
        gradients.firstOrNull { it.id == id } ?: gradients.first()
}

fun formatTimeMs(ms: Long): String {
    val safeSec = (ms.coerceAtLeast(0L) / 1000L)
    val min = safeSec / 60L
    val sec = safeSec % 60L
    return "%d:%02d".format(min, sec)
}
