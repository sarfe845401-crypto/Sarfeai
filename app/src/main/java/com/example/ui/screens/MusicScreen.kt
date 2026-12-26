package com.example.ui.screens

import android.view.KeyEvent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeMute
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.SarfeViewModel
import com.example.ui.components.GlassCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.ObsidianSurfaceElevated

@Composable
fun MusicScreen(viewModel: SarfeViewModel) {
    val telemetry by viewModel.telemetry.collectAsStateWithLifecycle()
    val installedApps by viewModel.installedApps.collectAsStateWithLifecycle()

    val musicApps = installedApps.filter { it.category == "Music" }
    val popularMusicTargets = listOf(
        "Spotify" to "Spotify",
        "YouTube Music" to "YouTube Music",
        "JioSaavn" to "JioSaavn",
        "Wynk Music" to "Wynk"
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            StatusPill(label = "ANDROID MEDIASESSION & VOLUME", color = NeonViolet)
            Spacer(Modifier.height(8.dp))
            Text("Music & Media Hub", style = MaterialTheme.typography.headlineMedium)
            Text(
                "Control your active media player directly using Android hardware media key dispatch.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // Playback Console
        item {
            GlassCard(borderColor = NeonViolet.copy(alpha = 0.45f), accentGradient = true) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Surface(
                        shape = CircleShape,
                        color = NeonViolet.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, NeonViolet.copy(alpha = 0.45f)),
                        modifier = Modifier.size(84.dp)
                    ) {
                        Icon(
                            Icons.Rounded.MusicNote,
                            contentDescription = null,
                            tint = ElectricBlue,
                            modifier = Modifier.padding(22.dp)
                        )
                    }
                    Spacer(Modifier.height(16.dp))
                    Text("System Media Controls", style = MaterialTheme.typography.titleLarge)
                    Text(
                        "Works with Spotify, YouTube Music & active audio sessions",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(20.dp))

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(18.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FilledIconButton(
                            onClick = { viewModel.sendMediaCommand(KeyEvent.KEYCODE_MEDIA_PREVIOUS, "Previous Track") },
                            colors = IconButtonDefaults.filledIconButtonColors(containerColor = ObsidianSurfaceElevated),
                            modifier = Modifier.size(56.dp)
                        ) {
                            Icon(Icons.Rounded.SkipPrevious, contentDescription = "Previous track")
                        }
                        FilledIconButton(
                            onClick = { viewModel.sendMediaCommand(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE, "Play / Pause") },
                            colors = IconButtonDefaults.filledIconButtonColors(
                                containerColor = ElectricBlue,
                                contentColor = ObsidianBlack
                            ),
                            modifier = Modifier.size(72.dp)
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = "Play or pause", modifier = Modifier.size(34.dp))
                        }
                        FilledIconButton(
                            onClick = { viewModel.sendMediaCommand(KeyEvent.KEYCODE_MEDIA_PAUSE, "Pause") },
                            colors = IconButtonDefaults.filledIconButtonColors(containerColor = ObsidianSurfaceElevated),
                            modifier = Modifier.size(56.dp)
                        ) {
                            Icon(Icons.Rounded.Pause, contentDescription = "Pause")
                        }
                        FilledIconButton(
                            onClick = { viewModel.sendMediaCommand(KeyEvent.KEYCODE_MEDIA_NEXT, "Next Track") },
                            colors = IconButtonDefaults.filledIconButtonColors(containerColor = ObsidianSurfaceElevated),
                            modifier = Modifier.size(56.dp)
                        ) {
                            Icon(Icons.Rounded.SkipNext, contentDescription = "Next track")
                        }
                    }
                }
            }
        }

        // Volume Control
        item {
            GlassCard(borderColor = ElectricBlue.copy(alpha = 0.3f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(
                            if (telemetry.musicVolume == 0) Icons.AutoMirrored.Rounded.VolumeMute else Icons.AutoMirrored.Rounded.VolumeUp,
                            contentDescription = null,
                            tint = ElectricBlue
                        )
                        Text("Media Volume", style = MaterialTheme.typography.titleMedium)
                    }
                    Text(
                        "${telemetry.musicVolume} / ${telemetry.maxMusicVolume}",
                        style = MaterialTheme.typography.labelMedium,
                        color = ElectricBlue
                    )
                }
                Spacer(Modifier.height(6.dp))
                Slider(
                    value = telemetry.musicVolume.toFloat(),
                    onValueChange = { viewModel.setMusicVolume(it.toInt()) },
                    valueRange = 0f..telemetry.maxMusicVolume.toFloat(),
                    colors = SliderDefaults.colors(
                        thumbColor = ElectricBlue,
                        activeTrackColor = ElectricBlue,
                        inactiveTrackColor = ObsidianSurfaceElevated
                    )
                )
            }
        }

        // Quick Launch Music Apps
        item {
            Text("Music Applications", style = MaterialTheme.typography.titleMedium)
        }
        if (musicApps.isNotEmpty()) {
            items(musicApps, key = { it.packageName }) { app ->
                MusicAppRow(label = app.label, subtitle = app.packageName) {
                    viewModel.launchApp(app)
                }
            }
        } else {
            items(popularMusicTargets) { (label, query) ->
                MusicAppRow(label = label, subtitle = "Tap to launch if installed") {
                    viewModel.launchAppByName(query)
                }
            }
        }
    }
}

@Composable
private fun MusicAppRow(label: String, subtitle: String, onClick: () -> Unit) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = ObsidianSurfaceElevated,
        border = BorderStroke(1.dp, NeonViolet.copy(alpha = 0.25f))
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(label, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Icon(Icons.Rounded.OpenInNew, contentDescription = "Open $label", tint = ElectricBlue)
        }
    }
}
