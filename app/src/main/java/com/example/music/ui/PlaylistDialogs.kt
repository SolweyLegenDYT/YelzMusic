package com.example.music.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.music.model.Playlist
import com.example.music.model.Track
import com.example.ui.theme.LzCrimson
import com.example.ui.theme.LzIceBlue
import com.example.ui.theme.LzOutline
import com.example.ui.theme.LzSurfaceDark
import com.example.ui.theme.LzSurfaceVariant
import com.example.ui.theme.LzTextPrimary
import com.example.ui.theme.LzTextSecondary

@Composable
fun CreatePlaylistDialog(
    onDismiss: () -> Unit,
    onCreate: (String) -> Unit,
) {
    var name by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = LzSurfaceDark,
        titleContentColor = LzTextPrimary,
        textContentColor = LzTextSecondary,
        title = { Text("Nueva playlist", style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Se sincronizará con el botón Siguiente playlist de tus widgets.")
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(40) },
                    placeholder = { Text("Ej: Favoritas noche") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = LzSurfaceVariant,
                        unfocusedContainerColor = LzSurfaceVariant,
                        focusedBorderColor = LzCrimson,
                        unfocusedBorderColor = LzOutline,
                        focusedTextColor = LzTextPrimary,
                        unfocusedTextColor = LzTextPrimary,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val clean = name.trim()
                    if (clean.isNotEmpty()) {
                        onCreate(clean)
                        onDismiss()
                    }
                },
                enabled = name.trim().isNotEmpty(),
                colors = ButtonDefaults.buttonColors(containerColor = LzCrimson),
            ) {
                Text("Crear")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar", color = LzTextSecondary)
            }
        },
    )
}

@Composable
fun AddTrackToPlaylistDialog(
    track: Track,
    playlists: List<Playlist>,
    onDismiss: () -> Unit,
    onToggleTrack: (playlistId: String, trackId: String) -> Unit,
    onDeletePlaylist: (playlistId: String) -> Unit,
    onOpenCreate: () -> Unit,
) {
    val customPlaylists = playlists.filter { !it.isSystem && it.id.startsWith("user_") }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = LzSurfaceDark,
        titleContentColor = LzTextPrimary,
        textContentColor = LzTextSecondary,
        title = {
            Text(
                "Añadir \"${track.title}\"",
                style = MaterialTheme.typography.titleLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (customPlaylists.isEmpty()) {
                    Text("Aún no tienes playlists propias. Crea una para organizarla en tus widgets.")
                } else {
                    customPlaylists.forEach { pl ->
                        val contains = track.id in pl.trackIds
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = LzSurfaceVariant,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onToggleTrack(pl.id, track.id) },
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    if (contains) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                    contentDescription = if (contains) "Incluida" else "No incluida",
                                    tint = if (contains) LzCrimson else LzTextSecondary,
                                )
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(pl.name, style = MaterialTheme.typography.titleMedium, color = LzTextPrimary)
                                    Text("${pl.trackIds.size} canciones", style = MaterialTheme.typography.labelSmall, color = LzTextSecondary)
                                }
                                IconButton(onClick = { onDeletePlaylist(pl.id) }) {
                                    Icon(
                                        Icons.Rounded.DeleteOutline,
                                        contentDescription = "Eliminar playlist",
                                        tint = LzTextSecondary,
                                    )
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(4.dp))
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = LzIceBlue.copy(alpha = 0.16f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            onDismiss()
                            onOpenCreate()
                        },
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        Icon(Icons.Rounded.Add, null, tint = LzIceBlue)
                        Spacer(Modifier.width(6.dp))
                        Text("Crear nueva playlist", color = Color.White, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Listo", color = LzCrimson)
            }
        },
    )
}
