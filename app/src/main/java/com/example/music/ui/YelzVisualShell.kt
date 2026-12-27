package com.example.music.ui

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.widget.VideoView
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.R
import com.example.music.model.AppAppearanceConfig
import com.example.music.model.AppBgType
import com.example.music.model.WidgetCatalog
import com.example.music.model.YelzDesignCatalog
import com.example.music.util.BitmapEffects
import com.example.ui.theme.YelzNeonTitle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

@Composable
fun YelzAppBackground(
    appearance: AppAppearanceConfig,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var bitmap by remember { mutableStateOf<Bitmap?>(null) }

    val colorMatrix = remember(appearance.brightness, appearance.contrast, appearance.saturation) {
        val m = ColorMatrix()
        m.setToSaturation(appearance.saturation.coerceIn(0f, 2f))
        val c = appearance.contrast.coerceIn(0.6f, 1.6f)
        val b = (appearance.brightness - 1f) * 80f
        val t = (1f - c) * 128f + b
        m.timesAssign(
            ColorMatrix(
                floatArrayOf(
                    c, 0f, 0f, 0f, t,
                    0f, c, 0f, 0f, t,
                    0f, 0f, c, 0f, t,
                    0f, 0f, 0f, 1f, 0f,
                )
            )
        )
        m
    }

    LaunchedEffect(
        appearance.bgType, appearance.customBgPath, appearance.blur,
        appearance.gradientId, appearance.solidBgHex,
    ) {
        bitmap = withContext(Dispatchers.Default) {
            val raw: Bitmap? = when (appearance.bgType) {
                AppBgType.USER_COVER -> BitmapFactory.decodeResource(context.resources, R.drawable.img_bg_user_custom)
                AppBgType.GALAXY -> BitmapFactory.decodeResource(context.resources, R.drawable.img_bg_galaxy)
                AppBgType.BEACH -> BitmapFactory.decodeResource(context.resources, R.drawable.img_bg_beach)
                AppBgType.ANIME -> BitmapFactory.decodeResource(context.resources, R.drawable.img_bg_anime)
                AppBgType.NEON_CITY -> BitmapFactory.decodeResource(context.resources, R.drawable.img_bg_neon_city)
                AppBgType.CUSTOM_IMAGE -> appearance.customBgPath?.let { path ->
                    if (File(path).exists()) BitmapFactory.decodeFile(path) else null
                }
                AppBgType.WALLPAPER -> BitmapEffects.tryReadDeviceWallpaper(context, 480, 860, lockScreen = false)
                AppBgType.LOCK_WALLPAPER -> BitmapEffects.tryReadDeviceWallpaper(context, 480, 860, lockScreen = true)
                AppBgType.THEME, AppBgType.SOLID, AppBgType.GRADIENT, AppBgType.CUSTOM_VIDEO -> null
            }
            if (raw != null && appearance.blur > 0.05f && !appearance.batterySaver) {
                BitmapEffects.fastBlur(raw, (appearance.blur * 14f).toInt().coerceIn(1, 12))
            } else raw
        }
    }

    Box(modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        when (appearance.bgType) {
            AppBgType.CUSTOM_VIDEO -> {
                val path = appearance.customVideoUri
                if (!path.isNullOrBlank() && File(path).exists()) {
                    AndroidView(
                        factory = { ctx ->
                            VideoView(ctx).apply {
                                setVideoPath(path)
                                setOnPreparedListener { mp ->
                                    mp.isLooping = true
                                    mp.setVolume(0f, 0f)
                                    start()
                                }
                                setOnErrorListener { _, _, _ -> true }
                            }
                        },
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
            AppBgType.SOLID -> Box(Modifier.fillMaxSize().background(Color(appearance.solidBgHex)))
            AppBgType.GRADIENT -> {
                val g = WidgetCatalog.gradientById(appearance.gradientId)
                Box(
                    Modifier.fillMaxSize().background(
                        Brush.verticalGradient(listOf(Color(g.startColor), Color(g.endColor)))
                    )
                )
            }
            AppBgType.THEME -> Unit
            else -> {
                bitmap?.let { bmp ->
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        colorFilter = ColorFilter.colorMatrix(colorMatrix),
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        }
        if (appearance.bgType != AppBgType.THEME) {
            val scrimAlpha = (appearance.opacity.coerceIn(0.35f, 0.96f))
            Box(
                Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background.copy(alpha = scrimAlpha)),
            )
        }
    }
}

@Composable
fun YelzLogoBadge(
    appearance: AppAppearanceConfig,
    size: Dp = 44.dp,
) {
    val logo = YelzDesignCatalog.logoById(appearance.logoId)
    val customFile = appearance.customLogoPath?.let { File(it) }?.takeIf { it.exists() && appearance.logoId == "custom" }
    val customBmp = remember(customFile?.absolutePath) {
        customFile?.let { runCatching { BitmapFactory.decodeFile(it.absolutePath) }.getOrNull() }
    }
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(Brush.linearGradient(listOf(Color(logo.startHex), Color(logo.endHex))))
            .border(1.5.dp, Color.White.copy(alpha = 0.5f), CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        if (customBmp != null) {
            Image(
                bitmap = customBmp.asImageBitmap(),
                contentDescription = "Logo Yelz Music",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Text(
                logo.symbol,
                color = Color.White,
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.titleMedium,
            )
        }
    }
}

@Composable
fun YelzSplashScreen(appearance: AppAppearanceConfig) {
    val trans = rememberInfiniteTransition(label = "splash")
    val pulse by trans.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(tween(900, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "pulse",
    )
    val glowAlpha by trans.animateFloat(
        initialValue = 0.45f,
        targetValue = 0.95f,
        animationSpec = infiniteRepeatable(tween(900, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "glow",
    )

    Box(modifier = Modifier.fillMaxSize()) {
        Image(
            painter = painterResource(R.drawable.img_bg_user_custom),
            contentDescription = "Portada Yelz Music",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0x88090A12), Color(0xCC090A12), Color(0xEE090A12))
                    )
                ),
        )
        Column(
            modifier = Modifier.align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Box(
                modifier = Modifier
                    .scale(pulse)
                    .size(116.dp)
                    .clip(RoundedCornerShape(32.dp))
                    .border(
                        2.5.dp,
                        Brush.linearGradient(YelzDesignCatalog.rainbowColors.map { Color(it).copy(alpha = glowAlpha) }),
                        RoundedCornerShape(32.dp),
                    ),
            ) {
                Image(
                    painter = painterResource(R.drawable.img_bg_user_custom),
                    contentDescription = "Yelz Music",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }
            YelzNeonTitle("Yelz Music", style = MaterialTheme.typography.displaySmall)
            Text(
                "Tu música, tu estilo, tu neon",
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White.copy(alpha = 0.78f),
                modifier = Modifier.alpha(glowAlpha),
            )
        }
    }
}

@Composable
fun YelzPinLockScreen(
    onUnlock: (String) -> Boolean,
) {
    var pin by remember { mutableStateOf("") }
    Box(
        modifier = Modifier.fillMaxSize().background(Color(0xFF08090E)),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = Color(0xFF141726),
            modifier = Modifier.padding(28.dp).border(1.dp, Color.White.copy(0.16f), RoundedCornerShape(26.dp)),
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                YelzNeonTitle("Yelz Music", style = MaterialTheme.typography.headlineMedium)
                Text("Ingresa tu PIN para desbloquear", color = Color.White.copy(0.75f), style = MaterialTheme.typography.bodyMedium)
                OutlinedTextField(
                    value = pin,
                    onValueChange = { if (it.length <= 8 && it.all(Char::isDigit)) pin = it },
                    visualTransformation = PasswordVisualTransformation(),
                    placeholder = { Text("PIN") },
                    singleLine = true,
                )
                Button(
                    onClick = {
                        if (!onUnlock(pin)) pin = ""
                    },
                    enabled = pin.length >= 4,
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                ) {
                    Text("Desbloquear")
                }
            }
        }
    }
}
