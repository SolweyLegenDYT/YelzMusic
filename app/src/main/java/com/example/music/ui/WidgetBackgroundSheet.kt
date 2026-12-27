package com.example.music.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.music.model.ShapeStyle
import com.example.music.model.WidgetBgType
import com.example.music.model.WidgetCatalog
import com.example.music.model.WidgetConfig
import com.example.music.model.YelzDesignCatalog
import com.example.music.util.BitmapEffects
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WidgetBackgroundSheet(
    config: WidgetConfig,
    onDismiss: () -> Unit,
    onUseCurrentWallpaper: (Boolean) -> Unit,
    onPickImageUri: (android.net.Uri) -> Unit,
    onUpdateConfig: ((WidgetConfig) -> WidgetConfig) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val context = LocalContext.current
    var wallpaperPreview by remember { mutableStateOf<android.graphics.Bitmap?>(null) }

    LaunchedEffect(Unit) {
        wallpaperPreview = withContext(Dispatchers.Default) {
            BitmapEffects.tryReadDeviceWallpaper(context, 320, 200, lockScreen = false)
        }
    }
    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) onPickImageUri(uri)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text("Personalizar Widget", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)

            // Home Wallpaper, Lock Wallpaper, Custom Image
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (config.bgType == WidgetBgType.CURRENT_WALLPAPER) MaterialTheme.colorScheme.primary.copy(0.24f) else MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.weight(1f).clickable { onUseCurrentWallpaper(false) },
                ) {
                    Box {
                        wallpaperPreview?.let { bmp ->
                            Image(bmp.asImageBitmap(), null, contentScale = ContentScale.Crop, alpha = 0.35f, modifier = Modifier.matchParentSize())
                        }
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Rounded.Wallpaper, "Fondo inicio", tint = MaterialTheme.colorScheme.primary)
                            Text("Fondo inicio", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (config.bgType == WidgetBgType.LOCK_WALLPAPER) MaterialTheme.colorScheme.primary.copy(0.24f) else MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.weight(1f).clickable { onUseCurrentWallpaper(true) },
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Rounded.Lock, "Fondo bloqueo", tint = MaterialTheme.colorScheme.secondary)
                        Text("Fondo bloqueo", style = MaterialTheme.typography.labelLarge)
                    }
                }
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (config.bgType == WidgetBgType.CUSTOM_IMAGE) MaterialTheme.colorScheme.secondary.copy(0.24f) else MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.weight(1f).clickable {
                        photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Rounded.AddPhotoAlternate, "Subir imagen", tint = MaterialTheme.colorScheme.onSurface)
                        Text("Subir foto", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }

            // Preset HD wallpapers
            Text("Fondos predefinidos", style = MaterialTheme.typography.titleMedium)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(end = 8.dp)) {
                items(WidgetCatalog.presets) { preset ->
                    val selected = config.bgType == WidgetBgType.PRESET && config.presetId == preset.id
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.clickable {
                            onUpdateConfig { it.copy(bgType = WidgetBgType.PRESET, presetId = preset.id) }
                        },
                    ) {
                        Box(
                            modifier = Modifier
                                .size(width = 86.dp, height = 60.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .border(if (selected) 2.5.dp else 1.dp, if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline, RoundedCornerShape(12.dp)),
                        ) {
                            Image(painterResource(preset.drawableRes), preset.label, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                            if (selected) {
                                Icon(Icons.Rounded.Check, null, tint = Color.White, modifier = Modifier.align(Alignment.TopEnd).padding(4.dp).size(18.dp))
                            }
                        }
                        Spacer(Modifier.height(2.dp))
                        Text(preset.label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }

            // Gradients & Solids
            Text("Degradados y sólidos", style = MaterialTheme.typography.titleMedium)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(WidgetCatalog.gradients) { grad ->
                    val selected = config.bgType == WidgetBgType.GRADIENT && config.gradientId == grad.id
                    Box(
                        modifier = Modifier
                            .size(width = 74.dp, height = 46.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Brush.linearGradient(listOf(Color(grad.startColor), Color(grad.endColor))))
                            .border(if (selected) 2.5.dp else 1.dp, if (selected) Color.White else MaterialTheme.colorScheme.outline, RoundedCornerShape(12.dp))
                            .clickable { onUpdateConfig { it.copy(bgType = WidgetBgType.GRADIENT, gradientId = grad.id) } },
                        contentAlignment = Alignment.Center,
                    ) {
                        if (selected) Icon(Icons.Rounded.Check, null, tint = Color.White)
                    }
                }
            }
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(WidgetCatalog.solidColors) { hex ->
                    val selected = config.bgType == WidgetBgType.SOLID_COLOR && config.solidColorHex == hex
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(Color(hex))
                            .border(if (selected) 3.dp else 1.dp, if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline, CircleShape)
                            .clickable { onUpdateConfig { it.copy(bgType = WidgetBgType.SOLID_COLOR, solidColorHex = hex) } },
                    )
                }
            }

            // Neon, Rainbow, Colors, Border, Shadow
            Text("Colores y estilo del widget", style = MaterialTheme.typography.titleMedium)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(YelzDesignCatalog.neonColors.take(16)) { (name, hex) ->
                    val selected = config.buttonColorHex == hex
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(Color(hex))
                            .border(if (selected) 3.dp else 1.dp, if (selected) Color.White else Color.Transparent, CircleShape)
                            .clickable { onUpdateConfig { it.copy(buttonColorHex = hex) } },
                        contentAlignment = Alignment.Center,
                    ) {
                        if (selected) Icon(Icons.Rounded.Check, name, tint = Color.White, modifier = Modifier.size(18.dp))
                    }
                }
            }
            Text("Color de texto", style = MaterialTheme.typography.labelLarge)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(listOf(0xFFFFFFFF, 0xFF0F172A, 0xFFFF3B7F, 0xFF38BDF8, 0xFFFEE440, 0xFF2CE59B, 0xFFE879F9)) { hex ->
                    val selected = config.textColorHex == hex
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(Color(hex))
                            .border(if (selected) 3.dp else 1.dp, MaterialTheme.colorScheme.outline, CircleShape)
                            .clickable { onUpdateConfig { it.copy(textColorHex = hex) } },
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ShapeStyle.entries.forEach { s ->
                    FilterChip(
                        selected = config.buttonShape == s,
                        onClick = { onUpdateConfig { it.copy(buttonShape = s) } },
                        label = { Text(s.labelEs) },
                    )
                }
            }

            Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceVariant.copy(0.6f)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    WidgetSwitch("Neon en widget", config.neonEnabled) { v -> onUpdateConfig { it.copy(neonEnabled = v) } }
                    WidgetSwitch("Borde Rainbow", config.rainbowEnabled) { v -> onUpdateConfig { it.copy(rainbowEnabled = v) } }
                    WidgetSwitch("Borde visible", config.borderEnabled) { v -> onUpdateConfig { it.copy(borderEnabled = v) } }
                    WidgetSwitch("Sombra", config.shadowEnabled) { v -> onUpdateConfig { it.copy(shadowEnabled = v) } }
                    WidgetSwitch("Mostrar álbum", config.showAlbumName) { v -> onUpdateConfig { it.copy(showAlbumName = v) } }
                    WidgetSwitch("Botones Anterior / Siguiente", config.showPrevNext) { v -> onUpdateConfig { it.copy(showPrevNext = v) } }
                    WidgetSwitch("Botón Loop", config.showLoop) { v -> onUpdateConfig { it.copy(showLoop = v) } }
                    WidgetSwitch("Botón Me Gusta", config.showLike) { v -> onUpdateConfig { it.copy(showLike = v) } }
                    WidgetSwitch("Botón Shuffle", config.showShuffle) { v -> onUpdateConfig { it.copy(showShuffle = v) } }
                    WidgetSwitch("Botón Saltar +3", config.showSkip3) { v -> onUpdateConfig { it.copy(showSkip3 = v) } }
                    WidgetSwitch("Botón Sig. Playlist", config.showNextPlaylist) { v -> onUpdateConfig { it.copy(showNextPlaylist = v) } }

                    Text("Blur: ${(config.blurAmount * 100).toInt()}%", style = MaterialTheme.typography.bodyMedium)
                    Slider(value = config.blurAmount, onValueChange = { v -> onUpdateConfig { it.copy(blurAmount = v) } })
                    Text("Oscuridad / Transparencia: ${(config.overlayOpacity * 100).toInt()}%", style = MaterialTheme.typography.bodyMedium)
                    Slider(value = config.overlayOpacity, valueRange = 0.15f..0.90f, onValueChange = { v -> onUpdateConfig { it.copy(overlayOpacity = v) } })
                    Text("Esquinas: ${config.cornerRadiusDp} dp", style = MaterialTheme.typography.bodyMedium)
                    Slider(
                        value = config.cornerRadiusDp.toFloat(),
                        valueRange = 8f..32f,
                        onValueChange = { v -> onUpdateConfig { it.copy(cornerRadiusDp = v.toInt()) } },
                        colors = SliderDefaults.colors(thumbColor = MaterialTheme.colorScheme.secondary),
                    )
                }
            }
        }
    }
}

@Composable
private fun WidgetSwitch(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
