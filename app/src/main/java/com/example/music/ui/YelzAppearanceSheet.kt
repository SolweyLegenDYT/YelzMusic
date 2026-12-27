package com.example.music.ui

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.music.model.AppAppearanceConfig
import com.example.music.model.AppBgType
import com.example.music.model.ShapeStyle
import com.example.music.model.TextSizeScale
import com.example.music.model.ThemeMode
import com.example.music.model.WidgetCatalog
import com.example.music.model.YelzDesignCatalog
import com.example.ui.theme.YelzNeonTitle

private enum class ColorTarget(val label: String) {
    PRIMARY("Principal"),
    BACKGROUND("Fondo"),
    CARD("Tarjetas"),
    BUTTON("Botones"),
    TEXT("Texto"),
    PROGRESS("Progreso"),
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun YelzAppearanceScreen(
    appearance: AppAppearanceConfig,
    onUpdateAppearance: ((AppAppearanceConfig) -> AppAppearanceConfig) -> Unit,
    onImportBgImage: (Uri) -> Unit,
    onImportBgVideo: (Uri) -> Unit,
    onImportCustomLogo: (Uri) -> Unit,
    onClose: () -> Unit,
) {
    BackHandler(onBack = onClose)

    val imgPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) onImportBgImage(uri)
    }
    val vidPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) onImportBgVideo(uri)
    }
    val logoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) onImportCustomLogo(uri)
    }

    var colorTarget by remember { mutableStateOf(ColorTarget.PRIMARY) }
    val currentHexValue = when (colorTarget) {
        ColorTarget.PRIMARY -> appearance.primaryColorHex
        ColorTarget.BACKGROUND -> appearance.backgroundColorHex
        ColorTarget.CARD -> appearance.cardColorHex
        ColorTarget.BUTTON -> appearance.buttonColorHex
        ColorTarget.TEXT -> appearance.textColorHex
        ColorTarget.PROGRESS -> appearance.progressColorHex
    }
    var hexInput by remember(colorTarget, currentHexValue) {
        mutableStateOf(String.format("#%06X", currentHexValue and 0xFFFFFFL))
    }

    fun applyColorHex(hex: Long) {
        val opaque = hex or 0xFF000000L
        onUpdateAppearance { cfg ->
            when (colorTarget) {
                ColorTarget.PRIMARY -> cfg.copy(primaryColorHex = opaque)
                ColorTarget.BACKGROUND -> cfg.copy(backgroundColorHex = opaque)
                ColorTarget.CARD -> cfg.copy(cardColorHex = opaque)
                ColorTarget.BUTTON -> cfg.copy(buttonColorHex = opaque)
                ColorTarget.TEXT -> cfg.copy(textColorHex = opaque)
                ColorTarget.PROGRESS -> cfg.copy(progressColorHex = opaque)
            }
        }
    }

    val shape = RoundedCornerShape(appearance.shapeStyle.cornerDp.dp)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background.copy(alpha = 0.94f))
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onClose, modifier = Modifier.testTag("appearance_back_button")) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Volver", tint = MaterialTheme.colorScheme.onBackground)
            }
            Spacer(Modifier.width(4.dp))
            Column(modifier = Modifier.weight(1f)) {
                YelzNeonTitle("Diseño Neon", style = MaterialTheme.typography.headlineMedium)
                Text(
                    "Personaliza colores, 30 fuentes, fondo y logo",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            IconButton(onClick = onClose, modifier = Modifier.testTag("appearance_close_button")) {
                Icon(Icons.Rounded.Close, "Cerrar", tint = MaterialTheme.colorScheme.onBackground)
            }
        }

        // Theme Mode
        SectionCard(shape) {
            Text("Modo de tema", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ThemeMode.entries.forEach { mode ->
                    FilterChip(
                        selected = appearance.themeMode == mode,
                        onClick = { onUpdateAppearance { it.copy(themeMode = mode) } },
                        label = { Text(mode.labelEs) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = Color.White,
                        ),
                    )
                }
            }
            Text("Forma de tarjetas y botones", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ShapeStyle.entries.forEach { s ->
                    FilterChip(
                        selected = appearance.shapeStyle == s,
                        onClick = { onUpdateAppearance { it.copy(shapeStyle = s) } },
                        label = { Text(s.labelEs) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.secondary,
                            selectedLabelColor = Color.White,
                        ),
                    )
                }
            }
        }

        // Neon & Rainbow Switches
        SectionCard(shape) {
            Text("Efectos Neon y Rainbow", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            ToggleRow("Estilo Neon", "Bordes y acentos luminosos", appearance.neonEnabled) { v ->
                onUpdateAppearance { it.copy(neonEnabled = v) }
            }
            ToggleRow("Degradado Rainbow", "Títulos con arcoíris suave", appearance.rainbowEnabled) { v ->
                onUpdateAppearance { it.copy(rainbowEnabled = v) }
            }
            ToggleRow("Animación Rainbow", "Movimiento fluido del color", appearance.rainbowAnimated) { v ->
                onUpdateAppearance { it.copy(rainbowAnimated = v) }
            }
            ToggleRow("Brillo / Glow", "Sombra neon en portada y texto", appearance.glowEnabled) { v ->
                onUpdateAppearance { it.copy(glowEnabled = v) }
            }
            ToggleRow("Letras Karaoke Neon", "Efecto arcoíris en la letra", appearance.karaokeEnabled) { v ->
                onUpdateAppearance { it.copy(karaokeEnabled = v) }
            }
            ToggleRow("Alto contraste", "Mayor legibilidad y bordes", appearance.highContrast) { v ->
                onUpdateAppearance { it.copy(highContrast = v) }
            }
            OutlinedButton(
                onClick = {
                    onUpdateAppearance {
                        it.copy(neonEnabled = false, rainbowEnabled = false, rainbowAnimated = false, glowEnabled = false)
                    }
                },
                modifier = Modifier.fillMaxWidth().height(48.dp),
            ) {
                Text("Dejar estilo plano y limpio")
            }
        }

        // 30 Neon Colors + HEX Picker
        SectionCard(shape) {
            Text("Colores (30 tonos + HEX)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(ColorTarget.entries) { target ->
                    FilterChip(
                        selected = colorTarget == target,
                        onClick = { colorTarget = target },
                        label = { Text(target.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = Color.White,
                        ),
                    )
                }
            }
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(vertical = 4.dp)) {
                items(YelzDesignCatalog.neonColors) { (name, hex) ->
                    val selected = (currentHexValue and 0xFFFFFFL) == (hex and 0xFFFFFFL)
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(Color(hex))
                                .border(if (selected) 3.dp else 1.dp, if (selected) Color.White else MaterialTheme.colorScheme.outline, CircleShape)
                                .clickable { applyColorHex(hex) },
                            contentAlignment = Alignment.Center,
                        ) {
                            if (selected) Icon(Icons.Rounded.Check, name, tint = Color.White, modifier = Modifier.size(20.dp))
                        }
                        Spacer(Modifier.height(2.dp))
                        Text(name.split(" ").first(), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = hexInput,
                    onValueChange = { raw ->
                        if (raw.length <= 7) hexInput = raw.uppercase()
                    },
                    label = { Text("Código HEX") },
                    placeholder = { Text("#FF3B7F") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                Button(
                    onClick = {
                        val cleaned = hexInput.removePrefix("#").trim()
                        val parsed = cleaned.toLongOrNull(16)
                        if (parsed != null && cleaned.length == 6) {
                            applyColorHex(0xFF000000L or parsed)
                        }
                    },
                    modifier = Modifier.height(52.dp),
                ) {
                    Text("Aplicar")
                }
            }
        }

        // 30 Fonts + Size + Bold / Italic
        SectionCard(shape) {
            Text("Tipografía (30 estilos)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(vertical = 4.dp)) {
                items(YelzDesignCatalog.fonts) { opt ->
                    val selected = appearance.fontId == opt.id
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (selected) MaterialTheme.colorScheme.primary.copy(0.24f) else MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .width(124.dp)
                            .border(
                                width = if (selected) 2.dp else 1.dp,
                                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(0.4f),
                                shape = RoundedCornerShape(14.dp),
                            )
                            .clickable { onUpdateAppearance { it.copy(fontId = opt.id) } },
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                "Aa",
                                fontFamily = opt.fontFamily,
                                fontWeight = opt.defaultWeight,
                                fontStyle = opt.defaultStyle,
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                opt.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
            Text("Tamaño de letra", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextSizeScale.entries.forEach { sz ->
                    FilterChip(
                        selected = appearance.textSizeScale == sz,
                        onClick = { onUpdateAppearance { it.copy(textSizeScale = sz) } },
                        label = { Text(sz.labelEs) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = Color.White,
                        ),
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                FilterChip(
                    selected = appearance.boldText,
                    onClick = { onUpdateAppearance { it.copy(boldText = !it.boldText) } },
                    label = { Text("Negrita", fontWeight = FontWeight.Bold) },
                    modifier = Modifier.weight(1f),
                )
                FilterChip(
                    selected = appearance.italicText,
                    onClick = { onUpdateAppearance { it.copy(italicText = !it.italicText) } },
                    label = { Text("Cursiva") },
                    modifier = Modifier.weight(1f),
                )
            }
        }

        // App Background
        SectionCard(shape) {
            Text("Fondo de la app", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                AppBgType.entries.forEach { bg ->
                    FilterChip(
                        selected = appearance.bgType == bg,
                        onClick = { onUpdateAppearance { it.copy(bgType = bg) } },
                        label = { Text(bg.labelEs) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = Color.White,
                        ),
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = { imgPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                    modifier = Modifier.weight(1f).height(48.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                ) {
                    Icon(Icons.Rounded.Image, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Imagen", maxLines = 1)
                }
                OutlinedButton(
                    onClick = { vidPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)) },
                    modifier = Modifier.weight(1f).height(48.dp),
                ) {
                    Icon(Icons.Rounded.Videocam, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Video mudo", maxLines = 1)
                }
            }
            if (appearance.bgType == AppBgType.GRADIENT) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(WidgetCatalog.gradients) { g ->
                        FilterChip(
                            selected = appearance.gradientId == g.id,
                            onClick = { onUpdateAppearance { it.copy(gradientId = g.id) } },
                            label = { Text(g.label) },
                        )
                    }
                }
            }
            LabeledSlider("Oscuridad / Opacidad", appearance.opacity, 0.35f..0.96f) { v ->
                onUpdateAppearance { it.copy(opacity = v) }
            }
            LabeledSlider("Desenfoque (Blur)", appearance.blur, 0f..1f) { v ->
                onUpdateAppearance { it.copy(blur = v) }
            }
            LabeledSlider("Brillo", appearance.brightness, 0.5f..1.5f) { v ->
                onUpdateAppearance { it.copy(brightness = v) }
            }
            LabeledSlider("Contraste", appearance.contrast, 0.6f..1.6f) { v ->
                onUpdateAppearance { it.copy(contrast = v) }
            }
            LabeledSlider("Saturación", appearance.saturation, 0f..2f) { v ->
                onUpdateAppearance { it.copy(saturation = v) }
            }
        }

        // Logo Picker (10 neon logos + upload)
        SectionCard(shape) {
            Text("Logo de Yelz Music", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(vertical = 4.dp)) {
                items(YelzDesignCatalog.logos) { logo ->
                    val selected = appearance.logoId == logo.id
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.clickable { onUpdateAppearance { it.copy(logoId = logo.id) } },
                    ) {
                        Box(
                            modifier = Modifier
                                .size(54.dp)
                                .clip(CircleShape)
                                .border(
                                    width = if (selected) 3.dp else 1.dp,
                                    color = if (selected) Color.White else MaterialTheme.colorScheme.outline.copy(0.4f),
                                    shape = CircleShape,
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            YelzLogoBadge(appearance = appearance.copy(logoId = logo.id), size = 50.dp)
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(logo.label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            OutlinedButton(
                onClick = { logoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                modifier = Modifier.fillMaxWidth().height(48.dp),
            ) {
                Icon(Icons.Rounded.AddPhotoAlternate, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Subir mi propio logo")
            }
        }

        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun SectionCard(
    shape: RoundedCornerShape,
    content: @Composable () -> Unit,
) {
    Surface(
        shape = shape,
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.90f),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(0.42f), shape),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            content()
        }
    }
}

@Composable
private fun ToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun LabeledSlider(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onChange: (Float) -> Unit,
) {
    Column {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
            Text(
                "${((value - range.start) / (range.endInclusive - range.start) * 100).toInt()}%",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold,
            )
        }
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = MaterialTheme.colorScheme.primary,
                activeTrackColor = MaterialTheme.colorScheme.primary,
            ),
        )
    }
}
