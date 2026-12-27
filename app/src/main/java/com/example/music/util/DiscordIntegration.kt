package com.example.music.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import com.example.music.model.Track
import com.example.music.model.formatTimeMs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

data class DiscordUserInfo(
    val id: String,
    val username: String,
    val displayName: String,
)

object DiscordIntegration {
    const val REDIRECT_URI = "yelzmusic://discord-auth"
    private const val DISCORD_DEV_PORTAL = "https://discord.com/developers/applications"

    fun isValidClientId(raw: String): Boolean {
        val clean = raw.trim()
        return clean.length in 16..22 && clean.all(Char::isDigit)
    }

    fun isValidWebhookUrl(raw: String): Boolean {
        val clean = raw.trim()
        return (clean.startsWith("https://discord.com/api/webhooks/") ||
            clean.startsWith("https://discordapp.com/api/webhooks/") ||
            clean.startsWith("https://ptb.discord.com/api/webhooks/") ||
            clean.startsWith("https://canary.discord.com/api/webhooks/")) &&
            clean.length > 40
    }

    fun buildOAuthUrl(clientId: String): String {
        val encodedRedirect = URLEncoder.encode(REDIRECT_URI, "UTF-8")
        return "https://discord.com/oauth2/authorize" +
            "?client_id=${clientId.trim()}" +
            "&redirect_uri=$encodedRedirect" +
            "&response_type=token" +
            "&scope=identify"
    }

    fun openOAuthBrowser(context: Context, clientId: String): Boolean = runCatching {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(buildOAuthUrl(clientId))).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
        true
    }.getOrDefault(false)

    fun openDeveloperPortal(context: Context) {
        runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(DISCORD_DEV_PORTAL)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }

    fun extractTokenFromCallbackUri(uri: Uri?): String? {
        if (uri == null || uri.scheme != "yelzmusic" || uri.host != "discord-auth") return null
        val fragment = uri.fragment.orEmpty()
        if (fragment.isBlank()) return null
        return fragment.split("&")
            .mapNotNull { pair ->
                val idx = pair.indexOf('=')
                if (idx > 0) pair.substring(0, idx) to Uri.decode(pair.substring(idx + 1)) else null
            }
            .firstOrNull { it.first == "access_token" }
            ?.second
            ?.takeIf { it.isNotBlank() }
    }

    suspend fun fetchCurrentUser(accessToken: String): Result<DiscordUserInfo> = withContext(Dispatchers.IO) {
        runCatching {
            val conn = (URL("https://discord.com/api/v10/users/@me").openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 8000
                readTimeout = 8000
                setRequestProperty("Authorization", "Bearer ${accessToken.trim()}")
                setRequestProperty("Accept", "application/json")
            }
            val code = conn.responseCode
            val body = (if (code in 200..299) conn.inputStream else conn.errorStream)
                ?.bufferedReader()?.readText().orEmpty()
            conn.disconnect()
            require(code in 200..299) { "Discord rechazó el token (HTTP $code)" }
            val json = JSONObject(body)
            val id = json.getString("id")
            val username = json.getString("username")
            val display = json.optString("global_name").takeIf { it.isNotBlank() } ?: username
            DiscordUserInfo(id = id, username = username, displayName = display)
        }
    }

    suspend fun sendNowPlayingWebhook(
        webhookUrl: String,
        track: Track,
        listenerName: String,
        positionMs: Long = 0L,
        isPlaying: Boolean = true,
        accentColorHex: Long = 0xFF3B7F,
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanUrl = webhookUrl.trim()
            require(isValidWebhookUrl(cleanUrl)) { "URL de Webhook de Discord inválida" }
            val embed = JSONObject().apply {
                put("title", if (isPlaying) "Escuchando ahora" else "En pausa")
                put("description", "**${track.title}**\n${track.artist}")
                put("color", (accentColorHex and 0xFFFFFFL).toInt())
                put(
                    "fields",
                    JSONArray().apply {
                        put(JSONObject().apply { put("name", "Álbum"); put("value", track.album.ifBlank { "Local" }); put("inline", true) })
                        put(JSONObject().apply { put("name", "Tiempo"); put("value", "${formatTimeMs(positionMs)} / ${formatTimeMs(track.durationMs)}"); put("inline", true) })
                    },
                )
                put("footer", JSONObject().apply { put("text", "$listenerName · Yelz Music") })
            }
            val payload = JSONObject().apply {
                put("username", "Yelz Music")
                put("embeds", JSONArray().put(embed))
            }.toString()

            val conn = (URL(cleanUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                doOutput = true
                connectTimeout = 8000
                readTimeout = 8000
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
            }
            conn.outputStream.use { it.write(payload.toByteArray(Charsets.UTF_8)) }
            val code = conn.responseCode
            conn.disconnect()
            require(code in 200..299) { "Webhook error HTTP $code" }
        }
    }

    fun shareToDiscordApp(context: Context, text: String) {
        val discordIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
            setPackage("com.discord")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val launched = runCatching {
            context.startActivity(discordIntent)
            true
        }.getOrDefault(false)
        if (!launched) {
            val chooser = Intent.createChooser(
                Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, text)
                },
                "Compartir en Discord",
            ).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
            runCatching { context.startActivity(chooser) }
        }
    }

    fun formatRichPresenceJson(track: Track?, isPlaying: Boolean, positionMs: Long): String {
        val obj = JSONObject().apply {
            put("type", 2) // Listening
            put("name", "Yelz Music")
            put("details", track?.title ?: "Listo para escuchar")
            put("state", track?.artist ?: "Música local")
            put("large_text", track?.album ?: "Yelz Music")
            put("playing", isPlaying)
            put("position_ms", positionMs)
            put("duration_ms", track?.durationMs ?: 0L)
        }
        return obj.toString(2)
    }
}
