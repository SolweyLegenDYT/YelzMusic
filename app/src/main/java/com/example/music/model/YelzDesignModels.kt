package com.example.music.model

import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import com.example.R

enum class ThemeMode(val labelEs: String) {
    DARK("Oscuro"),
    LIGHT("Claro"),
    AUTO("Automático"),
    AMOLED("AMOLED"),
}

enum class ShapeStyle(val labelEs: String, val cornerDp: Int) {
    ROUNDED("Redondo", 20),
    SQUARE("Cuadrado", 6),
    PILL("Píldora", 32),
}

enum class TextSizeScale(val labelEs: String, val multiplier: Float) {
    SMALL("Pequeño", 0.90f),
    MEDIUM("Mediano", 1.00f),
    LARGE("Grande", 1.12f),
    GIANT("Gigante", 1.24f),
}

enum class AppLanguage(val labelEs: String, val code: String) {
    ES("Español", "es"),
    EN("English", "en"),
    PT("Português", "pt"),
}

enum class AppBgType(val labelEs: String) {
    THEME("Tema base"),
    USER_COVER("Portada Yelz"),
    CUSTOM_IMAGE("Mi imagen"),
    CUSTOM_VIDEO("Mi video (mudo)"),
    WALLPAPER("Fondo inicio"),
    LOCK_WALLPAPER("Fondo bloqueo"),
    SOLID("Color sólido"),
    GRADIENT("Degradado"),
    GALAXY("Galaxia"),
    BEACH("Playa"),
    ANIME("Anime"),
    NEON_CITY("Ciudad Neon"),
}

data class YelzFontOption(
    val id: String,
    val label: String,
    val fontFamily: FontFamily,
    val defaultWeight: FontWeight = FontWeight.Normal,
    val defaultStyle: FontStyle = FontStyle.Normal,
    val letterSpacing: TextUnit = 0.sp,
)

data class YelzLogoOption(
    val id: String,
    val label: String,
    val symbol: String,
    val startHex: Long,
    val endHex: Long,
)

data class EqPreset(
    val id: String,
    val label: String,
    val bands: List<Float>, // 10 bands in -1f..1f
)

data class AppAppearanceConfig(
    val themeMode: ThemeMode = ThemeMode.DARK,
    val neonEnabled: Boolean = true,
    val rainbowEnabled: Boolean = true,
    val rainbowAnimated: Boolean = true,
    val glowEnabled: Boolean = true,
    val primaryColorHex: Long = 0xFFFF3B7F,
    val backgroundColorHex: Long = 0xFF090A12,
    val cardColorHex: Long = 0xFF141625,
    val buttonColorHex: Long = 0xFFFF3B7F,
    val textColorHex: Long = 0xFFF7F8FC,
    val iconColorHex: Long = 0xFFF7F8FC,
    val progressColorHex: Long = 0xFF38BDF8,
    val fontId: String = "poppins",
    val textSizeScale: TextSizeScale = TextSizeScale.MEDIUM,
    val boldText: Boolean = false,
    val italicText: Boolean = false,
    val shapeStyle: ShapeStyle = ShapeStyle.ROUNDED,
    val uiScale: Float = 1.0f,
    val opacity: Float = 0.88f,
    val blur: Float = 0.25f,
    val brightness: Float = 1.0f,
    val contrast: Float = 1.0f,
    val saturation: Float = 1.0f,
    val highContrast: Boolean = false,
    val bgType: AppBgType = AppBgType.USER_COVER,
    val customBgPath: String? = null,
    val customVideoUri: String? = null,
    val solidBgHex: Long = 0xFF090A12,
    val gradientId: String = "crimson_ice",
    val logoId: String = "yelz_pulse",
    val customLogoPath: String? = null,
    val karaokeEnabled: Boolean = true,
    val batterySaver: Boolean = false,
    val dataSaver: Boolean = false,
    val language: AppLanguage = AppLanguage.ES,
)

data class ProfileConfig(
    val name: String = "Yelz Lover",
    val bio: String = "Escuchando música en Yelz Music",
    val photoPath: String? = null,
    val discordEnabled: Boolean = false,
    val discordCustomTag: String = "",
    val discordClientId: String = "",
    val discordUserId: String = "",
    val discordUsername: String = "",
    val discordDisplayName: String = "",
    val discordAccessToken: String = "",
    val discordWebhookUrl: String = "",
    val discordAutoWebhook: Boolean = false,
    val discordBroadcastMedia: Boolean = true,
    val pinHash: String? = null,
)

data class AudioFxConfig(
    val speed: Float = 1.0f,
    val crossfadeSec: Int = 0,
    val eqEnabled: Boolean = false,
    val eqPresetId: String = "neon",
    val eqBands: List<Float> = listOf(0.2f, 0.35f, 0.2f, 0f, 0.1f, 0.25f, 0.4f, 0.45f, 0.35f, 0.3f),
    val sleepTimerMinutes: Int = 0,
)

data class TrackStat(
    val playCount: Int = 0,
    val lastPlayedMs: Long = 0L,
    val totalListenMs: Long = 0L,
)

object YelzDesignCatalog {

    val genres: List<String> = listOf(
        "Pop", "Reggaetón", "Rock", "Lo-Fi", "K-Pop", "Electrónica",
        "Baladas", "Trap", "Rap", "Jazz", "Cumbia", "Salsa",
    )

    val neonColors: List<Pair<String, Long>> = listOf(
        "Rosa Neon" to 0xFFFF3B7F,
        "Rojo Fuego" to 0xFFFF3B5C,
        "Coral Glow" to 0xFFFF6B6B,
        "Naranja Neon" to 0xFFFF8C42,
        "Ámbar" to 0xFFFFB703,
        "Amarillo Luz" to 0xFFFEE440,
        "Lima Eléctrica" to 0xFF9EF01A,
        "Verde Neon" to 0xFF2CE59B,
        "Menta" to 0xFF00F5D4,
        "Turquesa" to 0xFF06D6A0,
        "Cian Hielo" to 0xFF22D3EE,
        "Azul Cielo" to 0xFF38BDF8,
        "Azul Eléctrico" to 0xFF4C8DFF,
        "Índigo" to 0xFF6366F1,
        "Morado Neon" to 0xFF9B5CFF,
        "Violeta" to 0xFFA855F7,
        "Fucsia" to 0xFFE879F9,
        "Magenta" to 0xFFFF00A8,
        "Lavanda" to 0xFFC084FC,
        "Rubí" to 0xFFE11D48,
        "Durazno" to 0xFFFB7185,
        "Oro Rosa" to 0xFFF472B6,
        "Cobalto" to 0xFF2563EB,
        "Océano" to 0xFF0EA5E9,
        "Esmeralda" to 0xFF10B981,
        "Neón Jade" to 0xFF34D399,
        "Plasma" to 0xFF8B5CF6,
        "Sakura" to 0xFFFF99C8,
        "Blanco Hielo" to 0xFFE2E8F0,
        "Plata" to 0xFFCBD5E1,
    )

    val rainbowColors: List<Long> = listOf(
        0xFFFF3B7F,
        0xFFFF8C42,
        0xFFFEE440,
        0xFF2CE59B,
        0xFF22D3EE,
        0xFF4C8DFF,
        0xFF9B5CFF,
        0xFFFF3B7F,
    )

    val fonts: List<YelzFontOption> by lazy {
        val poppins = FontFamily(Font(R.font.poppins, FontWeight.Normal))
        val montserrat = FontFamily(Font(R.font.montserrat, FontWeight.Normal))
        val bebas = FontFamily(Font(R.font.bebas_neue, FontWeight.Normal))
        val pacifico = FontFamily(Font(R.font.pacifico, FontWeight.Normal))
        val playfair = FontFamily(Font(R.font.playfair_display, FontWeight.Normal))
        val pressStart = FontFamily(Font(R.font.press_start_2p, FontWeight.Normal))
        val orbitron = FontFamily(Font(R.font.orbitron, FontWeight.Normal))
        val gothic = FontFamily(Font(R.font.unifrakturmaguntia, FontWeight.Normal))
        val caveat = FontFamily(Font(R.font.caveat, FontWeight.Normal))
        val space = FontFamily(Font(R.font.space_grotesk, FontWeight.Normal))
        val jetbrains = FontFamily(Font(R.font.jetbrains_mono, FontWeight.Normal))
        val bangers = FontFamily(Font(R.font.bangers, FontWeight.Normal))
        val dancing = FontFamily(Font(R.font.dancing_script, FontWeight.Normal))
        val marker = FontFamily(Font(R.font.permanent_marker, FontWeight.Normal))
        val outfit = FontFamily(Font(R.font.outfit, FontWeight.Normal))
        val jakarta = FontFamily(Font(R.font.plus_jakarta_sans, FontWeight.Normal))
        val fredoka = FontFamily(Font(R.font.fredoka, FontWeight.Normal))

        listOf(
            YelzFontOption("poppins", "Poppins", poppins),
            YelzFontOption("montserrat", "Montserrat", montserrat),
            YelzFontOption("bebas", "Bebas", bebas, letterSpacing = 0.6.sp),
            YelzFontOption("pacifico", "Cursiva", pacifico),
            YelzFontOption("gothic", "Gótica", gothic),
            YelzFontOption("pixel", "Pixel", pressStart),
            YelzFontOption("orbitron", "Futurista", orbitron, letterSpacing = 0.5.sp),
            YelzFontOption("kawaii", "Kawaii", fredoka),
            YelzFontOption("playfair", "Elegante", playfair),
            YelzFontOption("caveat", "Manuscrita", caveat),
            YelzFontOption("retro", "Retro", bangers, letterSpacing = 0.6.sp),
            YelzFontOption("dancing", "Romance", dancing),
            YelzFontOption("marker", "Graffiti", marker),
            YelzFontOption("space", "Cyber", space),
            YelzFontOption("mono", "Tech Mono", jetbrains),
            YelzFontOption("outfit", "Outfit", outfit),
            YelzFontOption("jakarta", "Jakarta", jakarta),
            YelzFontOption("poppins_wide", "Airy Sans", poppins, letterSpacing = 1.2.sp),
            YelzFontOption("mont_bold", "Bold Studio", montserrat, defaultWeight = FontWeight.Bold),
            YelzFontOption("playfair_italic", "Editorial", playfair, defaultStyle = FontStyle.Italic),
            YelzFontOption("space_wide", "Neon Space", space, letterSpacing = 0.9.sp),
            YelzFontOption("mono_italic", "Terminal", jetbrains, defaultStyle = FontStyle.Italic),
            YelzFontOption("outfit_bold", "Display", outfit, defaultWeight = FontWeight.Bold),
            YelzFontOption("jakarta_bold", "Clean Bold", jakarta, defaultWeight = FontWeight.SemiBold),
            YelzFontOption("fredoka_wide", "Soft Pop", fredoka, letterSpacing = 0.6.sp),
            YelzFontOption("orbitron_bold", "Sci-Fi Max", orbitron, defaultWeight = FontWeight.Bold),
            YelzFontOption("sys_sans", "Moderna", FontFamily.SansSerif),
            YelzFontOption("sys_serif", "Clásica", FontFamily.Serif),
            YelzFontOption("sys_mono", "Código", FontFamily.Monospace),
            YelzFontOption("sys_cursive", "Firma", FontFamily.Cursive),
        )
    }

    fun fontById(id: String): YelzFontOption =
        fonts.firstOrNull { it.id == id } ?: fonts.first()

    val logos: List<YelzLogoOption> = listOf(
        YelzLogoOption("yelz_pulse", "Pulse Neon", "YM", 0xFFFF3B7F, 0xFF4C8DFF),
        YelzLogoOption("cyber_wave", "Cyber Wave", "≈", 0xFF22D3EE, 0xFF9B5CFF),
        YelzLogoOption("star_pop", "Star Pop", "★", 0xFFFEE440, 0xFFFF3B7F),
        YelzLogoOption("night_moon", "Night Glow", "☾", 0xFF9B5CFF, 0xFF38BDF8),
        YelzLogoOption("flash_beat", "Beat Flash", "⚡", 0xFFFFB703, 0xFFFF3B5C),
        YelzLogoOption("crown_vip", "VIP Crown", "♛", 0xFFE879F9, 0xFFFFB703),
        YelzLogoOption("heart_vibe", "Love Vibe", "♥", 0xFFFF3B5C, 0xFFFF8C42),
        YelzLogoOption("vinyl_disc", "Vinyl", "◎", 0xFF2CE59B, 0xFF38BDF8),
        YelzLogoOption("infinity", "Infinite", "∞", 0xFF4C8DFF, 0xFFFF3B7F),
        YelzLogoOption("note_pro", "Note Pro", "♪", 0xFF00F5D4, 0xFF9B5CFF),
    )

    fun logoById(id: String): YelzLogoOption =
        logos.firstOrNull { it.id == id } ?: logos.first()

    val eqPresets: List<EqPreset> = listOf(
        EqPreset("bass", "Bass", listOf(0.85f, 0.75f, 0.55f, 0.2f, 0f, -0.05f, 0f, 0.1f, 0.2f, 0.25f)),
        EqPreset("neon", "Neon", listOf(0.4f, 0.5f, 0.25f, 0.0f, 0.15f, 0.3f, 0.55f, 0.65f, 0.6f, 0.5f)),
        EqPreset("chill", "Chill", listOf(0.25f, 0.2f, 0.1f, 0.1f, 0.0f, -0.1f, -0.1f, 0.05f, 0.1f, 0.15f)),
        EqPreset("party", "Party", listOf(0.75f, 0.65f, 0.35f, -0.1f, -0.15f, 0.15f, 0.45f, 0.65f, 0.75f, 0.65f)),
        EqPreset("rock", "Rock", listOf(0.5f, 0.35f, 0.15f, -0.2f, -0.1f, 0.2f, 0.45f, 0.6f, 0.65f, 0.5f)),
    )

    val eqFrequencies: List<String> = listOf("31", "62", "125", "250", "500", "1K", "2K", "4K", "8K", "16K")
}

object YelzStrings {
    fun greeting(lang: AppLanguage, name: String): String = when (lang) {
        AppLanguage.ES -> "Hola, $name"
        AppLanguage.EN -> "Hi, $name"
        AppLanguage.PT -> "Olá, $name"
    }

    fun navHome(lang: AppLanguage): String = when (lang) {
        AppLanguage.ES -> "Inicio"; AppLanguage.EN -> "Home"; AppLanguage.PT -> "Início"
    }

    fun navSearch(lang: AppLanguage): String = when (lang) {
        AppLanguage.ES -> "Buscar"; AppLanguage.EN -> "Search"; AppLanguage.PT -> "Buscar"
    }

    fun navLibrary(lang: AppLanguage): String = when (lang) {
        AppLanguage.ES -> "Biblioteca"; AppLanguage.EN -> "Library"; AppLanguage.PT -> "Biblioteca"
    }

    fun navPlaylists(lang: AppLanguage): String = when (lang) {
        AppLanguage.ES -> "Playlists"; AppLanguage.EN -> "Playlists"; AppLanguage.PT -> "Playlists"
    }

    fun navProfile(lang: AppLanguage): String = when (lang) {
        AppLanguage.ES -> "Perfil"; AppLanguage.EN -> "Profile"; AppLanguage.PT -> "Perfil"
    }
}
