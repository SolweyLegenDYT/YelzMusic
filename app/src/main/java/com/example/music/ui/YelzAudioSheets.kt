package com.example.music.ui

import android.content.Context
import android.media.AudioManager
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.music.model.AudioFxConfig
import com.example.music.model.Track
import com.example.music.model.YelzDesignCatalog
import com.example.ui.theme.YelzNeonTitle
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun YelzAudioFxSheet(
    fx: AudioFxConfig,
    sleepRemainingSec: Int,
    onUpdateFx: ((AudioFxConfig) -> AudioFxConfig) -> Unit,
    onSetSleepTimer: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val audioMgr = remember { context.getSystemService(Context.AUDIO_SERVICE) as AudioManager }
    val maxVol = remember { audioMgr.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1) }
    var volFraction by remember {
        mutableFloatStateOf(audioMgr.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat() / maxVol)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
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
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.Equalizer, null, tint = MaterialTheme.colorScheme.primary)
                YelzNeonTitle("Audio FX & Ecualizador", style = MaterialTheme.typography.headlineMedium)
            }

            // Volume
            Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceVariant.copy(0.6f)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.VolumeUp, null, tint = MaterialTheme.colorScheme.secondary)
                        Spacer(Modifier.width(8.dp))
                        Text("Volumen multimedia", modifier = Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                        Text("${(volFraction * 100).toInt()}%", color = MaterialTheme.colorScheme.secondary, fontWeight = FontWeight.Bold)
                    }
                    Slider(
                        value = volFraction,
                        onValueChange = { v ->
                            volFraction = v
                            audioMgr.setStreamVolume(AudioManager.STREAM_MUSIC, (v * maxVol).roundToInt(), 0)
                        },
                    )
                }
            }

            // Speed & Crossfade
            Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceVariant.copy(0.6f)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Velocidad", style = MaterialTheme.typography.titleMedium)
                        Text(String.format("%.2fx", fx.speed), color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                    }
                    Slider(
                        value = fx.speed,
                        valueRange = 0.5f..3.0f,
                        onValueChange = { v -> onUpdateFx { it.copy(speed = (v * 20).roundToInt() / 20f) } },
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(0.75f, 1.0f, 1.25f, 1.5f, 2.0f).forEach { sp ->
                            FilterChip(
                                selected = kotlin.math.abs(fx.speed - sp) < 0.03f,
                                onClick = { onUpdateFx { it.copy(speed = sp) } },
                                label = { Text("${sp}x") },
                            )
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Crossfade (suavizado)", style = MaterialTheme.typography.titleMedium)
                        Text("${fx.crossfadeSec}s", color = MaterialTheme.colorScheme.secondary, fontWeight = FontWeight.Bold)
                    }
                    Slider(
                        value = fx.crossfadeSec.toFloat(),
                        valueRange = 0f..12f,
                        steps = 11,
                        onValueChange = { v -> onUpdateFx { it.copy(crossfadeSec = v.roundToInt()) } },
                    )
                }
            }

            // 10-Band EQ + 5 Presets
            Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceVariant.copy(0.6f)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Ecualizador 10 bandas", modifier = Modifier.weight(1f), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Switch(
                            checked = fx.eqEnabled,
                            onCheckedChange = { en -> onUpdateFx { it.copy(eqEnabled = en) } },
                        )
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        YelzDesignCatalog.eqPresets.forEach { preset ->
                            FilterChip(
                                selected = fx.eqPresetId == preset.id,
                                onClick = {
                                    onUpdateFx { it.copy(eqEnabled = true, eqPresetId = preset.id, eqBands = preset.bands) }
                                },
                                label = { Text(preset.label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                                    selectedLabelColor = Color.White,
                                ),
                            )
                        }
                    }
                    val safeBands = if (fx.eqBands.size == 10) fx.eqBands else List(10) { 0f }
                    safeBands.forEachIndexed { idx, value ->
                        val freq = YelzDesignCatalog.eqFrequencies.getOrElse(idx) { "${idx + 1}" }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                "${freq}Hz",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.width(46.dp),
                            )
                            Slider(
                                value = value.coerceIn(-1f, 1f),
                                valueRange = -1f..1f,
                                onValueChange = { nv ->
                                    val next = safeBands.toMutableList().also { it[idx] = nv }
                                    onUpdateFx { it.copy(eqEnabled = true, eqPresetId = "custom", eqBands = next) }
                                },
                                colors = SliderDefaults.colors(
                                    thumbColor = MaterialTheme.colorScheme.primary,
                                    activeTrackColor = MaterialTheme.colorScheme.primary,
                                ),
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                String.format("%+d", (value * 12).roundToInt()),
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.width(28.dp),
                            )
                        }
                    }
                }
            }

            // Sleep timer
            Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceVariant.copy(0.6f)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.Timer, null, tint = MaterialTheme.colorScheme.primary)
                        Text(
                            if (sleepRemainingSec > 0) "Dormir en ${sleepRemainingSec / 60}m ${sleepRemainingSec % 60}s" else "Temporizador para dormir",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(0, 10, 20, 30, 45, 60).forEach { min ->
                            FilterChip(
                                selected = if (min == 0) sleepRemainingSec == 0 else fx.sleepTimerMinutes == min && sleepRemainingSec > 0,
                                onClick = {
                                    onUpdateFx { it.copy(sleepTimerMinutes = min) }
                                    onSetSleepTimer(min)
                                },
                                label = { Text(if (min == 0) "Off" else "${min}m") },
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun YelzLyricsSheet(
    track: Track,
    lyricsText: String,
    karaokeEnabled: Boolean,
    onToggleKaraoke: (Boolean) -> Unit,
    onSaveLyrics: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var editing by remember { mutableStateOf(lyricsText.isBlank()) }
    var draft by remember(lyricsText) { mutableStateOf(lyricsText) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Lyrics, null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(track.title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text(track.artist, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                OutlinedButton(onClick = { editing = !editing }) {
                    Icon(if (editing) Icons.Rounded.Lyrics else Icons.Rounded.Edit, null)
                    Spacer(Modifier.width(4.dp))
                    Text(if (editing) "Ver" else "Editar")
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Modo Karaoke Neon Rainbow", modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                Switch(checked = karaokeEnabled, onCheckedChange = onToggleKaraoke)
            }

            if (editing) {
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    placeholder = { Text("Pega o escribe la letra de esta canción aquí...") },
                    minLines = 8,
                    modifier = Modifier.fillMaxWidth(),
                )
                Button(
                    onClick = {
                        onSaveLyrics(draft)
                        editing = false
                    },
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                ) {
                    Icon(Icons.Rounded.Save, null)
                    Spacer(Modifier.width(8.dp))
                    Text("Guardar letra")
                }
            } else {
                val lines = lyricsText.lines().filter { it.isNotBlank() }
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.background.copy(0.65f),
                    modifier = Modifier.fillMaxWidth().border(1.dp, MaterialTheme.colorScheme.outline.copy(0.35f), RoundedCornerShape(18.dp)),
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        lines.forEachIndexed { idx, line ->
                            if (karaokeEnabled && idx % 2 == 0) {
                                YelzNeonTitle(line, style = MaterialTheme.typography.titleMedium, maxLines = 3)
                            } else {
                                Text(
                                    line,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.88f),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
