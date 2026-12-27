package com.example.music.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.music.model.AppAppearanceConfig
import com.example.music.model.AppBgType
import com.example.music.model.AppLanguage
import com.example.music.model.AudioFxConfig
import com.example.music.model.LoopMode
import com.example.music.model.Playlist
import com.example.music.model.ProfileConfig
import com.example.music.model.ShapeStyle
import com.example.music.model.TextSizeScale
import com.example.music.model.ThemeMode
import com.example.music.model.Track
import com.example.music.model.TrackStat
import com.example.music.model.WidgetBgType
import com.example.music.model.WidgetConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest

private val Context.musicDataStore by preferencesDataStore(name = "yelz_music_prefs")

data class SavedMusicPrefs(
    val likedIds: Set<String> = emptySet(),
    val loopMode: LoopMode = LoopMode.OFF,
    val isShuffle: Boolean = false,
    val lastTrackId: String? = null,
    val importedTracks: List<Track> = emptyList(),
    val customPlaylists: List<Playlist> = emptyList(),
    val widgetConfig: WidgetConfig = WidgetConfig(),
    val appearance: AppAppearanceConfig = AppAppearanceConfig(),
    val profile: ProfileConfig = ProfileConfig(),
    val audioFx: AudioFxConfig = AudioFxConfig(),
    val trackStats: Map<String, TrackStat> = emptyMap(),
    val lyricsByTrackId: Map<String, String> = emptyMap(),
)

class MusicPreferencesRepository(private val context: Context) {

    private object Keys {
        val LIKED_IDS = stringSetPreferencesKey("liked_ids")
        val LOOP_MODE = stringPreferencesKey("loop_mode")
        val IS_SHUFFLE = booleanPreferencesKey("is_shuffle")
        val LAST_TRACK_ID = stringPreferencesKey("last_track_id")
        val IMPORTED_TRACKS = stringPreferencesKey("imported_tracks_json")
        val CUSTOM_PLAYLISTS = stringPreferencesKey("custom_playlists_json")
        val WIDGET_JSON = stringPreferencesKey("widget_config_json")
        val APPEARANCE_JSON = stringPreferencesKey("appearance_config_json")
        val PROFILE_JSON = stringPreferencesKey("profile_config_json")
        val AUDIO_FX_JSON = stringPreferencesKey("audio_fx_json")
        val TRACK_STATS_JSON = stringPreferencesKey("track_stats_json")
        val LYRICS_JSON = stringPreferencesKey("lyrics_json")
    }

    val prefsFlow: Flow<SavedMusicPrefs> = context.musicDataStore.data.map { p ->
        SavedMusicPrefs(
            likedIds = p[Keys.LIKED_IDS] ?: emptySet(),
            loopMode = runCatching { LoopMode.valueOf(p[Keys.LOOP_MODE] ?: "OFF") }.getOrDefault(LoopMode.OFF),
            isShuffle = p[Keys.IS_SHUFFLE] ?: false,
            lastTrackId = p[Keys.LAST_TRACK_ID],
            importedTracks = decodeTracks(p[Keys.IMPORTED_TRACKS]),
            customPlaylists = decodePlaylists(p[Keys.CUSTOM_PLAYLISTS]),
            widgetConfig = decodeWidgetConfig(p[Keys.WIDGET_JSON]),
            appearance = decodeAppearance(p[Keys.APPEARANCE_JSON]),
            profile = decodeProfile(p[Keys.PROFILE_JSON]),
            audioFx = decodeAudioFx(p[Keys.AUDIO_FX_JSON]),
            trackStats = decodeTrackStats(p[Keys.TRACK_STATS_JSON]),
            lyricsByTrackId = decodeLyrics(p[Keys.LYRICS_JSON]),
        )
    }

    suspend fun getSnapshot(): SavedMusicPrefs = prefsFlow.first()

    suspend fun toggleLike(trackId: String): Set<String> {
        var updated: Set<String> = emptySet()
        context.musicDataStore.edit { p ->
            val set = p[Keys.LIKED_IDS]?.toMutableSet() ?: mutableSetOf()
            if (!set.add(trackId)) set.remove(trackId)
            p[Keys.LIKED_IDS] = set
            updated = set
        }
        return updated
    }

    suspend fun setLoopMode(mode: LoopMode) {
        context.musicDataStore.edit { it[Keys.LOOP_MODE] = mode.name }
    }

    suspend fun setShuffle(enabled: Boolean) {
        context.musicDataStore.edit { it[Keys.IS_SHUFFLE] = enabled }
    }

    suspend fun setLastTrackId(trackId: String?) {
        context.musicDataStore.edit { p ->
            if (trackId != null) p[Keys.LAST_TRACK_ID] = trackId else p.remove(Keys.LAST_TRACK_ID)
        }
    }

    suspend fun saveAppearance(cfg: AppAppearanceConfig) {
        context.musicDataStore.edit { it[Keys.APPEARANCE_JSON] = encodeAppearance(cfg) }
    }

    suspend fun saveProfile(profile: ProfileConfig) {
        context.musicDataStore.edit { it[Keys.PROFILE_JSON] = encodeProfile(profile) }
    }

    suspend fun saveAudioFx(fx: AudioFxConfig) {
        context.musicDataStore.edit { it[Keys.AUDIO_FX_JSON] = encodeAudioFx(fx) }
    }

    suspend fun saveWidgetConfig(cfg: WidgetConfig) {
        context.musicDataStore.edit { it[Keys.WIDGET_JSON] = encodeWidgetConfig(cfg) }
    }

    suspend fun saveTrackStats(stats: Map<String, TrackStat>) {
        context.musicDataStore.edit { it[Keys.TRACK_STATS_JSON] = encodeTrackStats(stats) }
    }

    suspend fun saveLyrics(trackId: String, text: String): Map<String, String> {
        var result: Map<String, String> = emptyMap()
        context.musicDataStore.edit { p ->
            val map = decodeLyrics(p[Keys.LYRICS_JSON]).toMutableMap()
            if (text.isBlank()) map.remove(trackId) else map[trackId] = text
            p[Keys.LYRICS_JSON] = encodeLyrics(map)
            result = map
        }
        return result
    }

    suspend fun addImportedTracks(newTracks: List<Track>): List<Track> {
        var result: List<Track> = emptyList()
        context.musicDataStore.edit { p ->
            val existing = decodeTracks(p[Keys.IMPORTED_TRACKS]).toMutableList()
            val seen = existing.map { it.contentUri }.toSet()
            newTracks.forEach { if (it.contentUri !in seen) existing.add(it) }
            p[Keys.IMPORTED_TRACKS] = encodeTracks(existing)
            result = existing
        }
        return result
    }

    suspend fun createPlaylist(name: String, coverUri: String? = null, isVideo: Boolean = false): List<Playlist> {
        var result: List<Playlist> = emptyList()
        context.musicDataStore.edit { p ->
            val list = decodePlaylists(p[Keys.CUSTOM_PLAYLISTS]).toMutableList()
            val clean = name.trim().take(40)
            if (clean.isNotEmpty()) {
                list.add(
                    Playlist(
                        id = "user_${System.currentTimeMillis()}",
                        name = clean,
                        trackIds = emptyList(),
                        isSystem = false,
                        coverUri = coverUri,
                        isVideoCover = isVideo,
                    )
                )
            }
            p[Keys.CUSTOM_PLAYLISTS] = encodePlaylists(list)
            result = list
        }
        return result
    }

    suspend fun updatePlaylist(
        playlistId: String,
        newName: String? = null,
        coverUri: String? = null,
        updateCover: Boolean = false,
        isVideoCover: Boolean = false,
    ): List<Playlist> {
        var result: List<Playlist> = emptyList()
        context.musicDataStore.edit { p ->
            val updated = decodePlaylists(p[Keys.CUSTOM_PLAYLISTS]).map { pl ->
                if (pl.id != playlistId) pl
                else pl.copy(
                    name = newName?.trim()?.take(40)?.ifBlank { pl.name } ?: pl.name,
                    coverUri = if (updateCover) coverUri else pl.coverUri,
                    isVideoCover = if (updateCover) isVideoCover else pl.isVideoCover,
                )
            }
            p[Keys.CUSTOM_PLAYLISTS] = encodePlaylists(updated)
            result = updated
        }
        return result
    }

    suspend fun deletePlaylist(playlistId: String): List<Playlist> {
        var result: List<Playlist> = emptyList()
        context.musicDataStore.edit { p ->
            val updated = decodePlaylists(p[Keys.CUSTOM_PLAYLISTS]).filterNot { it.id == playlistId }
            p[Keys.CUSTOM_PLAYLISTS] = encodePlaylists(updated)
            result = updated
        }
        return result
    }

    suspend fun toggleTrackInPlaylist(playlistId: String, trackId: String): List<Playlist> {
        var result: List<Playlist> = emptyList()
        context.musicDataStore.edit { p ->
            val updated = decodePlaylists(p[Keys.CUSTOM_PLAYLISTS]).map { pl ->
                if (pl.id != playlistId) pl
                else {
                    val ids = pl.trackIds.toMutableList()
                    if (!ids.remove(trackId)) ids.add(trackId)
                    pl.copy(trackIds = ids)
                }
            }
            p[Keys.CUSTOM_PLAYLISTS] = encodePlaylists(updated)
            result = updated
        }
        return result
    }

    suspend fun resetAllSettings() {
        context.musicDataStore.edit { it.clear() }
    }

    suspend fun clearImageCache(): Long = withContext(Dispatchers.IO) {
        var freed = 0L
        runCatching {
            context.cacheDir.walkBottomUp().forEach { f ->
                if (f.isFile) {
                    freed += f.length()
                    f.delete()
                }
            }
        }
        freed
    }

    suspend fun exportBackupJson(): String {
        val snap = getSnapshot()
        return JSONObject().apply {
            put("app", "Yelz Music")
            put("version", 2)
            put("likedIds", JSONArray(snap.likedIds.toList()))
            put("playlists", JSONArray(encodePlaylists(snap.customPlaylists)))
            put("appearance", JSONObject(encodeAppearance(snap.appearance)))
            put("widget", JSONObject(encodeWidgetConfig(snap.widgetConfig)))
            put("profile", JSONObject(encodeProfile(snap.profile)))
            put("audioFx", JSONObject(encodeAudioFx(snap.audioFx)))
            put("stats", JSONObject(encodeTrackStats(snap.trackStats)))
            put("lyrics", JSONObject(encodeLyrics(snap.lyricsByTrackId)))
        }.toString(2)
    }

    suspend fun importBackupJson(raw: String): Boolean = runCatching {
        val o = JSONObject(raw)
        context.musicDataStore.edit { p ->
            o.optJSONArray("likedIds")?.let { arr ->
                val set = mutableSetOf<String>()
                for (i in 0 until arr.length()) arr.optString(i).takeIf { it.isNotBlank() }?.let { set.add(it) }
                p[Keys.LIKED_IDS] = set
            }
            o.optJSONArray("playlists")?.let { p[Keys.CUSTOM_PLAYLISTS] = it.toString() }
            o.optJSONObject("appearance")?.let { p[Keys.APPEARANCE_JSON] = it.toString() }
            o.optJSONObject("widget")?.let { p[Keys.WIDGET_JSON] = it.toString() }
            o.optJSONObject("profile")?.let { p[Keys.PROFILE_JSON] = it.toString() }
            o.optJSONObject("audioFx")?.let { p[Keys.AUDIO_FX_JSON] = it.toString() }
            o.optJSONObject("stats")?.let { p[Keys.TRACK_STATS_JSON] = it.toString() }
            o.optJSONObject("lyrics")?.let { p[Keys.LYRICS_JSON] = it.toString() }
        }
        true
    }.getOrDefault(false)

    suspend fun importImageToFilesDir(sourceUri: Uri, fileName: String, maxDim: Int = 960): String? =
        withContext(Dispatchers.IO) {
            runCatching {
                val outFile = File(context.filesDir, fileName)
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                context.contentResolver.openInputStream(sourceUri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
                var sample = 1
                while (bounds.outWidth / sample > maxDim || bounds.outHeight / sample > maxDim) sample *= 2
                val opts = BitmapFactory.Options().apply { inSampleSize = sample }
                val bmp = context.contentResolver.openInputStream(sourceUri)?.use {
                    BitmapFactory.decodeStream(it, null, opts)
                } ?: return@withContext null
                val largest = maxOf(bmp.width, bmp.height)
                val scaled = if (largest > maxDim) {
                    val ratio = maxDim.toFloat() / largest
                    Bitmap.createScaledBitmap(bmp, (bmp.width * ratio).toInt().coerceAtLeast(1), (bmp.height * ratio).toInt().coerceAtLeast(1), true)
                } else bmp
                FileOutputStream(outFile).use { scaled.compress(Bitmap.CompressFormat.JPEG, 88, it) }
                if (scaled !== bmp) bmp.recycle()
                scaled.recycle()
                outFile.absolutePath
            }.getOrNull()
        }

    suspend fun importCustomWidgetBackground(sourceUri: Uri): String? =
        importImageToFilesDir(sourceUri, "yelz_widget_bg_custom.jpg", 900)

    suspend fun importVideoToFilesDir(sourceUri: Uri, fileName: String): String? =
        withContext(Dispatchers.IO) {
            runCatching {
                val outFile = File(context.filesDir, fileName)
                context.contentResolver.openInputStream(sourceUri)?.use { input ->
                    FileOutputStream(outFile).use { output -> input.copyTo(output) }
                } ?: return@withContext null
                outFile.absolutePath
            }.getOrNull()
        }

    companion object {
        fun hashPin(pin: String): String {
            val md = MessageDigest.getInstance("SHA-256")
            return md.digest("yelz:$pin".toByteArray()).joinToString("") { "%02x".format(it) }
        }
    }

    private fun encodeTracks(tracks: List<Track>): String = JSONArray().apply {
        tracks.forEach { t ->
            put(JSONObject().apply {
                put("id", t.id); put("title", t.title); put("artist", t.artist)
                put("album", t.album); put("durationMs", t.durationMs)
                put("contentUri", t.contentUri); put("albumArtUri", t.albumArtUri ?: "")
                put("genre", t.genre)
            })
        }
    }.toString()

    private fun decodeTracks(raw: String?): List<Track> = if (raw.isNullOrBlank()) emptyList() else runCatching {
        val arr = JSONArray(raw)
        buildList {
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val uri = o.optString("contentUri")
                if (uri.isBlank()) continue
                add(Track(
                    id = o.optString("id", uri),
                    title = o.optString("title", "Audio importado"),
                    artist = o.optString("artist", "Archivo local"),
                    album = o.optString("album", "Importados"),
                    durationMs = o.optLong("durationMs", 0L),
                    contentUri = uri,
                    albumArtUri = o.optString("albumArtUri").takeIf { it.isNotBlank() },
                    genre = o.optString("genre", "Pop"),
                    isImported = true,
                ))
            }
        }
    }.getOrDefault(emptyList())

    private fun encodePlaylists(list: List<Playlist>): String = JSONArray().apply {
        list.forEach { pl ->
            put(JSONObject().apply {
                put("id", pl.id); put("name", pl.name)
                put("trackIds", JSONArray(pl.trackIds))
                put("coverUri", pl.coverUri ?: "")
                put("isVideoCover", pl.isVideoCover)
            })
        }
    }.toString()

    private fun decodePlaylists(raw: String?): List<Playlist> = if (raw.isNullOrBlank()) emptyList() else runCatching {
        val arr = JSONArray(raw)
        buildList {
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val id = o.optString("id"); val name = o.optString("name")
                if (id.isBlank() || name.isBlank()) continue
                val idsArr = o.optJSONArray("trackIds") ?: JSONArray()
                val ids = buildList { for (j in 0 until idsArr.length()) idsArr.optString(j).takeIf { it.isNotBlank() }?.let { add(it) } }
                add(Playlist(id, name, ids, false, o.optString("coverUri").takeIf { it.isNotBlank() }, o.optBoolean("isVideoCover", false)))
            }
        }
    }.getOrDefault(emptyList())

    private fun encodeWidgetConfig(c: WidgetConfig): String = JSONObject().apply {
        put("bgType", c.bgType.name); put("presetId", c.presetId); put("gradientId", c.gradientId)
        put("solidColorHex", c.solidColorHex); put("customImagePath", c.customImagePath ?: "")
        put("blurAmount", c.blurAmount.toDouble()); put("overlayOpacity", c.overlayOpacity.toDouble())
        put("borderEnabled", c.borderEnabled); put("shadowEnabled", c.shadowEnabled)
        put("neonEnabled", c.neonEnabled); put("rainbowEnabled", c.rainbowEnabled)
        put("textColorHex", c.textColorHex); put("buttonColorHex", c.buttonColorHex)
        put("fontId", c.fontId); put("buttonShape", c.buttonShape.name)
        put("showAlbumName", c.showAlbumName); put("showPrevNext", c.showPrevNext)
        put("showLoop", c.showLoop); put("showLike", c.showLike)
        put("showShuffle", c.showShuffle); put("showSkip3", c.showSkip3)
        put("showNextPlaylist", c.showNextPlaylist); put("cornerRadiusDp", c.cornerRadiusDp)
    }.toString()

    private fun decodeWidgetConfig(raw: String?): WidgetConfig = if (raw.isNullOrBlank()) WidgetConfig() else runCatching {
        val o = JSONObject(raw)
        WidgetConfig(
            bgType = runCatching { WidgetBgType.valueOf(o.optString("bgType")) }.getOrDefault(WidgetBgType.PRESET),
            presetId = o.optString("presetId", "user_custom"),
            gradientId = o.optString("gradientId", "crimson_ice"),
            solidColorHex = o.optLong("solidColorHex", 0xFF141826),
            customImagePath = o.optString("customImagePath").takeIf { it.isNotBlank() },
            blurAmount = o.optDouble("blurAmount", 0.45).toFloat(),
            overlayOpacity = o.optDouble("overlayOpacity", 0.58).toFloat(),
            borderEnabled = o.optBoolean("borderEnabled", true),
            shadowEnabled = o.optBoolean("shadowEnabled", true),
            neonEnabled = o.optBoolean("neonEnabled", true),
            rainbowEnabled = o.optBoolean("rainbowEnabled", false),
            textColorHex = o.optLong("textColorHex", 0xFFFFFFFF),
            buttonColorHex = o.optLong("buttonColorHex", 0xFFFF3B7F),
            fontId = o.optString("fontId", "poppins"),
            buttonShape = runCatching { ShapeStyle.valueOf(o.optString("buttonShape")) }.getOrDefault(ShapeStyle.PILL),
            showAlbumName = o.optBoolean("showAlbumName", true),
            showPrevNext = o.optBoolean("showPrevNext", true),
            showLoop = o.optBoolean("showLoop", true),
            showLike = o.optBoolean("showLike", true),
            showShuffle = o.optBoolean("showShuffle", true),
            showSkip3 = o.optBoolean("showSkip3", true),
            showNextPlaylist = o.optBoolean("showNextPlaylist", true),
            cornerRadiusDp = o.optInt("cornerRadiusDp", 22),
        )
    }.getOrDefault(WidgetConfig())

    private fun encodeAppearance(a: AppAppearanceConfig): String = JSONObject().apply {
        put("themeMode", a.themeMode.name); put("neonEnabled", a.neonEnabled)
        put("rainbowEnabled", a.rainbowEnabled); put("rainbowAnimated", a.rainbowAnimated)
        put("glowEnabled", a.glowEnabled); put("primaryColorHex", a.primaryColorHex)
        put("backgroundColorHex", a.backgroundColorHex); put("cardColorHex", a.cardColorHex)
        put("buttonColorHex", a.buttonColorHex); put("textColorHex", a.textColorHex)
        put("iconColorHex", a.iconColorHex); put("progressColorHex", a.progressColorHex)
        put("fontId", a.fontId); put("textSizeScale", a.textSizeScale.name)
        put("boldText", a.boldText); put("italicText", a.italicText)
        put("shapeStyle", a.shapeStyle.name); put("uiScale", a.uiScale.toDouble())
        put("opacity", a.opacity.toDouble()); put("blur", a.blur.toDouble())
        put("brightness", a.brightness.toDouble()); put("contrast", a.contrast.toDouble())
        put("saturation", a.saturation.toDouble()); put("highContrast", a.highContrast)
        put("bgType", a.bgType.name); put("customBgPath", a.customBgPath ?: "")
        put("customVideoUri", a.customVideoUri ?: ""); put("solidBgHex", a.solidBgHex)
        put("gradientId", a.gradientId); put("logoId", a.logoId)
        put("customLogoPath", a.customLogoPath ?: ""); put("karaokeEnabled", a.karaokeEnabled)
        put("batterySaver", a.batterySaver); put("dataSaver", a.dataSaver)
        put("language", a.language.name)
    }.toString()

    private fun decodeAppearance(raw: String?): AppAppearanceConfig = if (raw.isNullOrBlank()) AppAppearanceConfig() else runCatching {
        val o = JSONObject(raw)
        AppAppearanceConfig(
            themeMode = runCatching { ThemeMode.valueOf(o.optString("themeMode")) }.getOrDefault(ThemeMode.DARK),
            neonEnabled = o.optBoolean("neonEnabled", true),
            rainbowEnabled = o.optBoolean("rainbowEnabled", true),
            rainbowAnimated = o.optBoolean("rainbowAnimated", true),
            glowEnabled = o.optBoolean("glowEnabled", true),
            primaryColorHex = o.optLong("primaryColorHex", 0xFFFF3B7F),
            backgroundColorHex = o.optLong("backgroundColorHex", 0xFF090A12),
            cardColorHex = o.optLong("cardColorHex", 0xFF141625),
            buttonColorHex = o.optLong("buttonColorHex", 0xFFFF3B7F),
            textColorHex = o.optLong("textColorHex", 0xFFF7F8FC),
            iconColorHex = o.optLong("iconColorHex", 0xFFF7F8FC),
            progressColorHex = o.optLong("progressColorHex", 0xFF38BDF8),
            fontId = o.optString("fontId", "poppins"),
            textSizeScale = runCatching { TextSizeScale.valueOf(o.optString("textSizeScale")) }.getOrDefault(TextSizeScale.MEDIUM),
            boldText = o.optBoolean("boldText", false),
            italicText = o.optBoolean("italicText", false),
            shapeStyle = runCatching { ShapeStyle.valueOf(o.optString("shapeStyle")) }.getOrDefault(ShapeStyle.ROUNDED),
            uiScale = o.optDouble("uiScale", 1.0).toFloat(),
            opacity = o.optDouble("opacity", 0.88).toFloat(),
            blur = o.optDouble("blur", 0.25).toFloat(),
            brightness = o.optDouble("brightness", 1.0).toFloat(),
            contrast = o.optDouble("contrast", 1.0).toFloat(),
            saturation = o.optDouble("saturation", 1.0).toFloat(),
            highContrast = o.optBoolean("highContrast", false),
            bgType = runCatching { AppBgType.valueOf(o.optString("bgType")) }.getOrDefault(AppBgType.USER_COVER),
            customBgPath = o.optString("customBgPath").takeIf { it.isNotBlank() },
            customVideoUri = o.optString("customVideoUri").takeIf { it.isNotBlank() },
            solidBgHex = o.optLong("solidBgHex", 0xFF090A12),
            gradientId = o.optString("gradientId", "crimson_ice"),
            logoId = o.optString("logoId", "yelz_pulse"),
            customLogoPath = o.optString("customLogoPath").takeIf { it.isNotBlank() },
            karaokeEnabled = o.optBoolean("karaokeEnabled", true),
            batterySaver = o.optBoolean("batterySaver", false),
            dataSaver = o.optBoolean("dataSaver", false),
            language = runCatching { AppLanguage.valueOf(o.optString("language")) }.getOrDefault(AppLanguage.ES),
        )
    }.getOrDefault(AppAppearanceConfig())

    private fun encodeProfile(p: ProfileConfig): String = JSONObject().apply {
        put("name", p.name); put("bio", p.bio); put("photoPath", p.photoPath ?: "")
        put("discordEnabled", p.discordEnabled); put("discordCustomTag", p.discordCustomTag)
        put("discordClientId", p.discordClientId); put("discordUserId", p.discordUserId)
        put("discordUsername", p.discordUsername); put("discordDisplayName", p.discordDisplayName)
        put("discordAccessToken", p.discordAccessToken); put("discordWebhookUrl", p.discordWebhookUrl)
        put("discordAutoWebhook", p.discordAutoWebhook); put("discordBroadcastMedia", p.discordBroadcastMedia)
        put("pinHash", p.pinHash ?: "")
    }.toString()

    private fun decodeProfile(raw: String?): ProfileConfig = if (raw.isNullOrBlank()) ProfileConfig() else runCatching {
        val o = JSONObject(raw)
        ProfileConfig(
            name = o.optString("name", "Yelz Lover"),
            bio = o.optString("bio", "Escuchando música en Yelz Music"),
            photoPath = o.optString("photoPath").takeIf { it.isNotBlank() },
            discordEnabled = o.optBoolean("discordEnabled", false),
            discordCustomTag = o.optString("discordCustomTag", ""),
            discordClientId = o.optString("discordClientId", ""),
            discordUserId = o.optString("discordUserId", ""),
            discordUsername = o.optString("discordUsername", ""),
            discordDisplayName = o.optString("discordDisplayName", ""),
            discordAccessToken = o.optString("discordAccessToken", ""),
            discordWebhookUrl = o.optString("discordWebhookUrl", ""),
            discordAutoWebhook = o.optBoolean("discordAutoWebhook", false),
            discordBroadcastMedia = o.optBoolean("discordBroadcastMedia", true),
            pinHash = o.optString("pinHash").takeIf { it.isNotBlank() },
        )
    }.getOrDefault(ProfileConfig())

    private fun encodeAudioFx(fx: AudioFxConfig): String = JSONObject().apply {
        put("speed", fx.speed.toDouble()); put("crossfadeSec", fx.crossfadeSec)
        put("eqEnabled", fx.eqEnabled); put("eqPresetId", fx.eqPresetId)
        put("eqBands", JSONArray(fx.eqBands.map { it.toDouble() }))
        put("sleepTimerMinutes", fx.sleepTimerMinutes)
    }.toString()

    private fun decodeAudioFx(raw: String?): AudioFxConfig = if (raw.isNullOrBlank()) AudioFxConfig() else runCatching {
        val o = JSONObject(raw)
        val arr = o.optJSONArray("eqBands")
        val bands = if (arr != null && arr.length() == 10) {
            (0 until 10).map { arr.optDouble(it, 0.0).toFloat() }
        } else AudioFxConfig().eqBands
        AudioFxConfig(
            speed = o.optDouble("speed", 1.0).toFloat().coerceIn(0.5f, 3.0f),
            crossfadeSec = o.optInt("crossfadeSec", 0).coerceIn(0, 12),
            eqEnabled = o.optBoolean("eqEnabled", false),
            eqPresetId = o.optString("eqPresetId", "neon"),
            eqBands = bands,
            sleepTimerMinutes = o.optInt("sleepTimerMinutes", 0),
        )
    }.getOrDefault(AudioFxConfig())

    private fun encodeTrackStats(stats: Map<String, TrackStat>): String = JSONObject().apply {
        stats.forEach { (id, st) ->
            put(id, JSONObject().apply {
                put("plays", st.playCount); put("last", st.lastPlayedMs); put("total", st.totalListenMs)
            })
        }
    }.toString()

    private fun decodeTrackStats(raw: String?): Map<String, TrackStat> = if (raw.isNullOrBlank()) emptyMap() else runCatching {
        val o = JSONObject(raw)
        val map = mutableMapOf<String, TrackStat>()
        o.keys().forEach { k ->
            val v = o.optJSONObject(k) ?: return@forEach
            map[k] = TrackStat(v.optInt("plays", 0), v.optLong("last", 0L), v.optLong("total", 0L))
        }
        map
    }.getOrDefault(emptyMap())

    private fun encodeLyrics(map: Map<String, String>): String = JSONObject().apply {
        map.forEach { (k, v) -> put(k, v) }
    }.toString()

    private fun decodeLyrics(raw: String?): Map<String, String> = if (raw.isNullOrBlank()) emptyMap() else runCatching {
        val o = JSONObject(raw)
        val map = mutableMapOf<String, String>()
        o.keys().forEach { k -> map[k] = o.optString(k) }
        map
    }.getOrDefault(emptyMap())
}
