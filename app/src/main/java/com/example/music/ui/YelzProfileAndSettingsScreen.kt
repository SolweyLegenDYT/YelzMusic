package com.example.music.ui

import android.graphics.BitmapFactory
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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.music.model.AppAppearanceConfig
import com.example.music.model.AppLanguage
import com.example.music.model.PlaybackState
import com.example.music.model.ProfileConfig
import com.example.ui.theme.YelzNeonTitle
import java.io.File

@Composable
fun YelzProfileScreen(
    state: PlaybackState,
    onUpdateProfile: ((ProfileConfig) -> ProfileConfig) -> Unit,
    onUpdateAppearance: ((AppAppearanceConfig) -> AppAppearanceConfig) -> Unit,
    onPickProfilePhoto: (android.net.Uri) -> Unit,
    onOpenAppearance: () -> Unit,
    onOpenWidgets: () -> Unit,
    onSetPinLock: (String?) -> Unit,
    onExportBackup: () -> Unit,
    onImportBackup: () -> Unit,
    onClearCache: () -> Unit,
    onResetAll: () -> Unit,
    onShareCurrent: () -> Unit,
    onCopyDiscordStatus: (String) -> Unit,
    onSendDiscordWebhook: () -> Unit = {},
    onShareToDiscord: () -> Unit = {},
    onDisconnectDiscord: () -> Unit = {},
) {
    val context = LocalContext.current
    var showPinDialog by remember { mutableStateOf(false) }
    var nameDraft by remember(state.profile.name) { mutableStateOf(state.profile.name) }
    var bioDraft by remember(state.profile.bio) { mutableStateOf(state.profile.bio) }
    var discordClientIdDraft by remember(state.profile.discordClientId) { mutableStateOf(state.profile.discordClientId) }
    var discordWebhookDraft by remember(state.profile.discordWebhookUrl) { mutableStateOf(state.profile.discordWebhookUrl) }

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) onPickProfilePhoto(uri)
    }
    val photoBmp = remember(state.profile.photoPath) {
        state.profile.photoPath?.let { p -> if (File(p).exists()) runCatching { BitmapFactory.decodeFile(p) }.getOrNull() else null }
    }
    val shape = RoundedCornerShape(state.appearance.shapeStyle.cornerDp.dp)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        YelzNeonTitle("Perfil & Ajustes", style = MaterialTheme.typography.displaySmall)

        // Profile Card
        Surface(shape = shape, color = MaterialTheme.colorScheme.surface.copy(0.90f), modifier = Modifier.fillMaxWidth().border(1.dp, MaterialTheme.colorScheme.outline.copy(0.45f), shape)) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .border(2.dp, MaterialTheme.colorScheme.primary, CircleShape)
                            .clickable { photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                        contentAlignment = Alignment.Center,
                    ) {
                        if (photoBmp != null) Image(photoBmp.asImageBitmap(), "Foto perfil", contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                        else Icon(Icons.Rounded.Person, "Perfil", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(34.dp))
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        OutlinedTextField(
                            value = nameDraft,
                            onValueChange = { nameDraft = it.take(28); onUpdateProfile { p -> p.copy(name = nameDraft) } },
                            label = { Text("Tu nombre") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
                OutlinedTextField(
                    value = bioDraft,
                    onValueChange = { bioDraft = it.take(120); onUpdateProfile { p -> p.copy(bio = bioDraft) } },
                    label = { Text("Biografía") },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        // Listening Stats
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatCard("Minutos", "${state.totalListenMinutes}", Modifier.weight(1f), shape)
            StatCard("Top Artista", state.topArtist ?: "—", Modifier.weight(1f), shape)
            StatCard("Top Canción", state.topTrack?.title ?: "—", Modifier.weight(1f), shape)
        }

        // Quick studio launchers
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(
                onClick = onOpenAppearance,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                shape = CircleShape,
                modifier = Modifier.weight(1f).height(50.dp),
            ) {
                Icon(Icons.Rounded.Palette, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Diseño")
            }
            Button(
                onClick = onOpenWidgets,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                shape = CircleShape,
                modifier = Modifier.weight(1f).height(50.dp),
            ) {
                Icon(Icons.Rounded.Widgets, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Widgets")
            }
        }

        // Real Discord connection card (OAuth2 + Webhook + MediaSession RPC + direct share)
        val isDiscordLinked = state.profile.discordAccessToken.isNotBlank() && state.profile.discordUsername.isNotBlank()
        Surface(
            shape = shape,
            color = MaterialTheme.colorScheme.surface.copy(0.92f),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, Color(0xFF5865F2).copy(alpha = if (state.profile.discordEnabled) 0.8f else 0.35f), shape),
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "Conectar con Discord",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF7986FF),
                        )
                        Text(
                            if (isDiscordLinked) "Conectado: ${state.profile.discordDisplayName} (@${state.profile.discordUsername})"
                            else "OAuth2 real, Webhook a tu canal y estado RPC",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(
                        checked = state.profile.discordEnabled,
                        onCheckedChange = { on -> onUpdateProfile { it.copy(discordEnabled = on) } },
                    )
                }

                if (state.profile.discordEnabled) {
                    // OAuth2 Account Link
                    if (isDiscordLinked) {
                        OutlinedButton(
                            onClick = onDisconnectDiscord,
                            shape = CircleShape,
                            modifier = Modifier.fillMaxWidth().height(48.dp),
                        ) {
                            Text("Desconectar cuenta de Discord", color = MaterialTheme.colorScheme.error)
                        }
                    } else {
                        OutlinedTextField(
                            value = discordClientIdDraft,
                            onValueChange = { raw ->
                                val clean = raw.filter(Char::isDigit).take(22)
                                discordClientIdDraft = clean
                                onUpdateProfile { it.copy(discordClientId = clean) }
                            },
                            label = { Text("Discord Client ID (OAuth2)") },
                            placeholder = { Text("Ej: 123456789012345678") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Text(
                            "Redirect URI para tu app en Discord: yelzmusic://discord-auth",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            Button(
                                onClick = {
                                    com.example.music.util.DiscordIntegration.openOAuthBrowser(context, discordClientIdDraft)
                                },
                                enabled = com.example.music.util.DiscordIntegration.isValidClientId(discordClientIdDraft),
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF5865F2)),
                                shape = CircleShape,
                                modifier = Modifier.weight(1f).height(48.dp),
                            ) {
                                Text("Conectar")
                            }
                            OutlinedButton(
                                onClick = { com.example.music.util.DiscordIntegration.openDeveloperPortal(context) },
                                shape = CircleShape,
                                modifier = Modifier.weight(1f).height(48.dp),
                            ) {
                                Text("Crear ID")
                            }
                        }
                    }

                    // Discord Webhook auto-updater
                    OutlinedTextField(
                        value = discordWebhookDraft,
                        onValueChange = { url ->
                            discordWebhookDraft = url.trim()
                            onUpdateProfile { it.copy(discordWebhookUrl = url.trim()) }
                        },
                        label = { Text("Webhook de canal (opcional)") },
                        placeholder = { Text("https://discord.com/api/webhooks/...") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    ToggleRow(
                        "Enviar canción al Webhook automáticamente",
                        "Publica el embed en tu servidor al cambiar pista",
                        state.profile.discordAutoWebhook,
                    ) { on ->
                        onUpdateProfile { it.copy(discordAutoWebhook = on) }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = onSendDiscordWebhook,
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF5865F2)),
                            shape = CircleShape,
                            modifier = Modifier.weight(1f).height(48.dp),
                        ) {
                            Text("Enviar ahora")
                        }
                        OutlinedButton(
                            onClick = onShareToDiscord,
                            shape = CircleShape,
                            modifier = Modifier.weight(1f).height(48.dp),
                        ) {
                            Icon(Icons.Rounded.Share, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Discord")
                        }
                    }

                    // MediaSession / Kizzy RPC helper
                    val track = state.currentTrack
                    val rpcJson = com.example.music.util.DiscordIntegration.formatRichPresenceJson(track, state.isPlaying, state.positionMs)
                    val statusLine = if (track != null) "Escuchando ${track.title} — ${track.artist} en Yelz Music" else "Listo para escuchar en Yelz Music"
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(onClick = { onCopyDiscordStatus(statusLine) }, shape = CircleShape, modifier = Modifier.weight(1f).height(48.dp)) {
                            Text("Copiar texto")
                        }
                        OutlinedButton(onClick = { onCopyDiscordStatus(rpcJson) }, shape = CircleShape, modifier = Modifier.weight(1f).height(48.dp)) {
                            Text("Copiar RPC")
                        }
                    }
                    Text(
                        "Android no permite Rich Presence oficial en apps móviles; Yelz Music ya publica MediaSession en vivo compatible con Kizzy/RPC.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        // Language, Battery & Data Saver
        Surface(shape = shape, color = MaterialTheme.colorScheme.surface.copy(0.90f), modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Idioma", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AppLanguage.entries.forEach { lang ->
                        FilterChip(
                            selected = state.appearance.language == lang,
                            onClick = { onUpdateAppearance { it.copy(language = lang) } },
                            label = { Text(lang.labelEs) },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = MaterialTheme.colorScheme.primary, selectedLabelColor = Color.White),
                        )
                    }
                }
                ToggleRow("Modo ahorro de batería", "Reduce animaciones rainbow y blur", state.appearance.batterySaver) { on ->
                    onUpdateAppearance { it.copy(batterySaver = on) }
                }
                ToggleRow("Ahorro de datos", "Optimiza vistas previas en memoria", state.appearance.dataSaver) { on ->
                    onUpdateAppearance { it.copy(dataSaver = on) }
                }
                ToggleRow("Alto contraste", "Mejora lectura y accesibilidad", state.appearance.highContrast) { on ->
                    onUpdateAppearance { it.copy(highContrast = on) }
                }
            }
        }

        // Security & Backup
        Surface(shape = shape, color = MaterialTheme.colorScheme.surface.copy(0.90f), modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { showPinDialog = true }, shape = shape, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Rounded.Lock, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (state.profile.pinHash != null) "Cambiar PIN" else "Bloqueo PIN")
                    }
                    OutlinedButton(onClick = onClearCache, shape = shape, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Rounded.CleaningServices, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Caché")
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onExportBackup, shape = shape, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Rounded.Backup, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Respaldar")
                    }
                    OutlinedButton(onClick = onImportBackup, shape = shape, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Rounded.Restore, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Restaurar")
                    }
                }
                TextButton(onClick = onResetAll, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                    Text("Restablecer todos los ajustes", color = MaterialTheme.colorScheme.error)
                }
            }
        }
        Spacer(Modifier.height(if (state.currentTrack != null) 96.dp else 18.dp))
    }

    if (showPinDialog) {
        var pin by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showPinDialog = false },
            title = { Text("Configurar bloqueo PIN") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Escribe 4 a 8 dígitos para proteger Yelz Music.")
                    OutlinedTextField(
                        value = pin,
                        onValueChange = { if (it.length <= 8 && it.all(Char::isDigit)) pin = it },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        label = { Text("Nuevo PIN") },
                    )
                }
            },
            confirmButton = {
                Button(onClick = { onSetPinLock(pin); showPinDialog = false }, enabled = pin.length >= 4) {
                    Text("Activar")
                }
            },
            dismissButton = {
                Row {
                    if (state.profile.pinHash != null) {
                        TextButton(onClick = { onSetPinLock(null); showPinDialog = false }) { Text("Quitar PIN", color = MaterialTheme.colorScheme.error) }
                    }
                    TextButton(onClick = { showPinDialog = false }) { Text("Cancelar") }
                }
            },
        )
    }
}

@Composable
private fun StatCard(label: String, value: String, modifier: Modifier, shape: RoundedCornerShape) {
    Surface(shape = shape, color = MaterialTheme.colorScheme.surface.copy(0.9f), modifier = modifier) {
        Column(modifier = Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(value, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold, maxLines = 1)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
        }
    }
}

@Composable
private fun ToggleRow(title: String, subtitle: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
