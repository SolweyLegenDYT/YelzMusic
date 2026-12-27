package com.example.ui.theme

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Text
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.music.model.AppAppearanceConfig
import com.example.music.model.ThemeMode
import com.example.music.model.YelzDesignCatalog

val LocalYelzAppearance = compositionLocalOf { AppAppearanceConfig() }

@Composable
fun YelzMusicTheme(
    appearance: AppAppearanceConfig = AppAppearanceConfig(),
    content: @Composable () -> Unit,
) {
    val systemDark = isSystemInDarkTheme()
    val useDark = when (appearance.themeMode) {
        ThemeMode.DARK, ThemeMode.AMOLED -> true
        ThemeMode.LIGHT -> false
        ThemeMode.AUTO -> systemDark
    }
    val primary = Color(appearance.primaryColorHex)
    val progress = Color(appearance.progressColorHex)
    val bg = when (appearance.themeMode) {
        ThemeMode.AMOLED -> Color(0xFF000000)
        ThemeMode.LIGHT -> if (appearance.highContrast) Color(0xFFFFFFFF) else Color(0xFFF4F6FB)
        ThemeMode.DARK -> Color(appearance.backgroundColorHex)
        ThemeMode.AUTO -> if (systemDark) Color(appearance.backgroundColorHex) else Color(0xFFF4F6FB)
    }
    val card = when (appearance.themeMode) {
        ThemeMode.AMOLED -> Color(0xFF0A0A0F)
        ThemeMode.LIGHT -> if (appearance.highContrast) Color(0xFFECEFF6) else Color(0xFFFFFFFF)
        ThemeMode.DARK -> Color(appearance.cardColorHex)
        ThemeMode.AUTO -> if (systemDark) Color(appearance.cardColorHex) else Color(0xFFFFFFFF)
    }
    val textMain = if (useDark) Color(appearance.textColorHex) else Color(0xFF101320)
    val textSub = if (useDark) textMain.copy(alpha = if (appearance.highContrast) 0.90f else 0.70f)
    else Color(0xFF47506A)
    val outline = if (useDark) Color.White.copy(alpha = if (appearance.highContrast) 0.42f else 0.16f)
    else Color.Black.copy(alpha = if (appearance.highContrast) 0.30f else 0.12f)

    val colorScheme = if (useDark) {
        darkColorScheme(
            primary = primary,
            onPrimary = Color.White,
            primaryContainer = primary.copy(alpha = 0.28f),
            onPrimaryContainer = Color.White,
            secondary = progress,
            onSecondary = Color.White,
            secondaryContainer = card,
            onSecondaryContainer = progress,
            tertiary = LzNeonViolet,
            background = bg,
            onBackground = textMain,
            surface = card,
            onSurface = textMain,
            surfaceVariant = card.copy(alpha = 0.85f),
            onSurfaceVariant = textSub,
            outline = outline,
            outlineVariant = outline.copy(alpha = 0.5f),
            error = LzError,
            onError = Color.White,
        )
    } else {
        lightColorScheme(
            primary = primary,
            onPrimary = Color.White,
            primaryContainer = primary.copy(alpha = 0.18f),
            onPrimaryContainer = Color(0xFF181A24),
            secondary = progress,
            onSecondary = Color.White,
            secondaryContainer = Color(0xFFE7ECF7),
            onSecondaryContainer = progress,
            tertiary = LzNeonViolet,
            background = bg,
            onBackground = textMain,
            surface = card,
            onSurface = textMain,
            surfaceVariant = Color(0xFFE9EDF6),
            onSurfaceVariant = textSub,
            outline = outline,
            outlineVariant = outline.copy(alpha = 0.5f),
            error = LzError,
            onError = Color.White,
        )
    }

    val fontOpt = YelzDesignCatalog.fontById(appearance.fontId)
    val scale = appearance.textSizeScale.multiplier
    val weightBoost = if (appearance.boldText) FontWeight.Bold else fontOpt.defaultWeight
    val italic = if (appearance.italicText) FontStyle.Italic else fontOpt.defaultStyle

    fun ts(sizeSp: Float, lineSp: Float, baseWeight: FontWeight = FontWeight.Normal) = TextStyle(
        fontFamily = fontOpt.fontFamily,
        fontWeight = if (appearance.boldText) FontWeight.Bold else if (baseWeight == FontWeight.Normal) weightBoost else baseWeight,
        fontStyle = italic,
        fontSize = (sizeSp * scale).sp,
        lineHeight = (lineSp * scale).sp,
        letterSpacing = fontOpt.letterSpacing,
    )

    val typography = Typography(
        displayLarge = ts(40f, 48f, FontWeight.Bold),
        displayMedium = ts(34f, 42f, FontWeight.Bold),
        displaySmall = ts(28f, 34f, FontWeight.Bold),
        headlineLarge = ts(26f, 32f, FontWeight.Bold),
        headlineMedium = ts(22f, 28f, FontWeight.Bold),
        headlineSmall = ts(20f, 26f, FontWeight.SemiBold),
        titleLarge = ts(19f, 24f, FontWeight.SemiBold),
        titleMedium = ts(15f, 20f, FontWeight.SemiBold),
        titleSmall = ts(14f, 19f, FontWeight.Medium),
        bodyLarge = ts(15f, 21f),
        bodyMedium = ts(13f, 18f),
        bodySmall = ts(12f, 16f),
        labelLarge = ts(13f, 16f, FontWeight.SemiBold),
        labelMedium = ts(11.5f, 15f, FontWeight.Medium),
        labelSmall = ts(10.5f, 13f, FontWeight.Medium),
    )

    val c = appearance.shapeStyle.cornerDp
    val shapes = Shapes(
        small = RoundedCornerShape((c * 0.5f).dp),
        medium = RoundedCornerShape((c * 0.8f).dp),
        large = RoundedCornerShape(c.dp),
        extraLarge = RoundedCornerShape((c * 1.25f).coerceAtMost(36f).dp),
    )

    CompositionLocalProvider(LocalYelzAppearance provides appearance) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            shapes = shapes,
            content = content,
        )
    }
}

@Composable
fun YelzNeonTitle(
    text: String,
    style: TextStyle = MaterialTheme.typography.headlineMedium,
    modifier: Modifier = Modifier,
    maxLines: Int = 1,
) {
    val cfg = LocalYelzAppearance.current
    val baseColor = MaterialTheme.colorScheme.onBackground
    val primary = Color(cfg.primaryColorHex)
    val glowShadow = if (cfg.neonEnabled && cfg.glowEnabled && !cfg.batterySaver) {
        Shadow(color = primary.copy(alpha = 0.65f), offset = Offset(0f, 0f), blurRadius = 18f)
    } else null

    if (cfg.rainbowEnabled) {
        val offset = if (cfg.rainbowAnimated && !cfg.batterySaver) {
            val trans = rememberInfiniteTransition(label = "rainbow_title")
            val anim by trans.animateFloat(
                initialValue = 0f,
                targetValue = 700f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 4800, easing = LinearEasing),
                    repeatMode = RepeatMode.Restart,
                ),
                label = "rainbow_shift",
            )
            anim
        } else 0f
        val brush = Brush.linearGradient(
            colors = YelzDesignCatalog.rainbowColors.map { Color(it) },
            start = Offset(offset - 350f, 0f),
            end = Offset(offset + 350f, 40f),
        )
        Text(
            text = text,
            style = style.copy(brush = brush, shadow = glowShadow),
            maxLines = maxLines,
            overflow = TextOverflow.Ellipsis,
            modifier = modifier,
        )
    } else {
        Text(
            text = text,
            style = style.merge(LocalTextStyle.current).copy(shadow = glowShadow),
            color = if (cfg.neonEnabled) primary else baseColor,
            maxLines = maxLines,
            overflow = TextOverflow.Ellipsis,
            modifier = modifier,
        )
    }
}

// Legacy alias keeping existing references compiling cleanly while migrating
@Composable
fun LzMusicTheme(content: @Composable () -> Unit) = YelzMusicTheme(content = content)
