package com.example.ui.screens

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BatteryStd
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.StopCircle
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.AppRoute
import com.example.data.UiState
import com.example.data.VoiceState
import com.example.ui.SarfeViewModel
import com.example.ui.components.GlassCard
import com.example.ui.components.SarfeOrb
import com.example.ui.components.StatusPill
import com.example.ui.components.VoiceWaveform
import com.example.ui.theme.CoralStop
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldOnline
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.ObsidianBorder

@Composable
fun HomeScreen(
    viewModel: SarfeViewModel,
    onRequestMicAndListen: () -> Unit,
    onNavigate: (AppRoute) -> Unit
) {
    val voiceState by viewModel.voiceState.collectAsStateWithLifecycle()
    val rmsLevel by viewModel.rmsLevel.collectAsStateWithLifecycle()
    val partialTranscript by viewModel.partialTranscript.collectAsStateWithLifecycle()
    val lastReply by viewModel.lastAssistantReply.collectAsStateWithLifecycle()
    val isSpeaking by viewModel.isSpeaking.collectAsStateWithLifecycle()
    val isListening by viewModel.isListening.collectAsStateWithLifecycle()
    val telemetry by viewModel.telemetry.collectAsStateWithLifecycle()
    val messagesState by viewModel.messagesState.collectAsStateWithLifecycle()
    val profileState by viewModel.userProfileState.collectAsStateWithLifecycle()

    val profile = (profileState as? UiState.Success)?.data
    val recentUserCommands = (messagesState as? UiState.Success)?.data
        .orEmpty()
        .filter { it.role == "user" }
        .takeLast(5)
        .reversed()

    var commandInput by remember { mutableStateOf("") }

    val quickSuggestions = listOf(
        "Hello Sarfe AI",
        "आज मौसम कैसा है?",
        "मेरा फोन कितना चार्ज है?",
        "YouTube खोलो",
        "गाना चलाओ",
        "Mere liye ek message likho"
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Greeting & Live Status Row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Namaste, ${profile?.displayName ?: viewModel.currentUserDisplayName.ifBlank { "Friend" }}",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Mode: ${profile?.language?.uppercase() ?: "HINGLISH"} · Gemini Cloud AI",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                StatusPill(
                    label = when (voiceState) {
                        VoiceState.LISTENING -> "LISTENING"
                        VoiceState.THINKING -> "THINKING"
                        VoiceState.SPEAKING -> "SPEAKING"
                        VoiceState.ERROR -> "CHECK"
                        VoiceState.IDLE -> "READY"
                    },
                    color = when (voiceState) {
                        VoiceState.LISTENING -> EmeraldOnline
                        VoiceState.THINKING -> NeonViolet
                        VoiceState.SPEAKING -> ElectricBlue
                        VoiceState.ERROR -> CoralStop
                        VoiceState.IDLE -> ElectricBlue
                    }
                )
            }
        }

        // Flagship Animated Orb Hero
        item {
            GlassCard(
                borderColor = ElectricBlue.copy(alpha = 0.28f),
                accentGradient = true,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    SarfeOrb(
                        voiceState = voiceState,
                        rmsLevel = rmsLevel,
                        onClick = {
                            when {
                                isListening -> viewModel.voiceEngine.stopListening()
                                isSpeaking -> viewModel.interruptAndSpeak()
                                else -> onRequestMicAndListen()
                            }
                        },
                        size = 200.dp,
                        modifier = Modifier.testTag("sarfe_orb_button")
                    )

                    VoiceWaveform(
                        active = isListening || isSpeaking || voiceState == VoiceState.THINKING,
                        rmsLevel = if (isListening) rmsLevel else 0.45f,
                        color = if (isListening) EmeraldOnline else ElectricBlue,
                        modifier = Modifier.padding(horizontal = 12.dp)
                    )

                    Spacer(Modifier.height(8.dp))

                    Text(
                        text = when {
                            isListening && partialTranscript.isNotBlank() -> partialTranscript
                            isListening -> "Listening… Hindi, English ya Hinglish me boliye"
                            voiceState == VoiceState.THINKING -> "SARFE AI soch raha hai…"
                            isSpeaking -> "Speaking… tap orb to interrupt"
                            else -> "Tap the orb to speak"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (isListening) EmeraldOnline else MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    if (isSpeaking || isListening) {
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            if (isSpeaking) {
                                OutlinedButton(
                                    onClick = { viewModel.stopSpeaking() },
                                    border = BorderStroke(1.dp, CoralStop.copy(alpha = 0.7f))
                                ) {
                                    Icon(Icons.Rounded.StopCircle, contentDescription = null, tint = CoralStop, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Stop Speaking", color = CoralStop)
                                }
                                Button(
                                    onClick = { viewModel.interruptAndSpeak() },
                                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldOnline, contentColor = ObsidianBlack)
                                ) {
                                    Icon(Icons.Rounded.Mic, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Interrupt")
                                }
                            } else {
                                OutlinedButton(
                                    onClick = { viewModel.voiceEngine.stopListening() },
                                    border = BorderStroke(1.dp, CoralStop.copy(alpha = 0.7f))
                                ) {
                                    Icon(Icons.Rounded.StopCircle, contentDescription = null, tint = CoralStop, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Stop Listening", color = CoralStop)
                                }
                            }
                        }
                    }
                }
            }
        }

        // AI Response Area
        item {
            GlassCard(borderColor = NeonViolet.copy(alpha = 0.35f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = NeonViolet, modifier = Modifier.size(18.dp))
                    Text("SARFE AI", style = MaterialTheme.typography.labelMedium, color = NeonViolet)
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    text = lastReply,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }

        // Text Command Bar
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = commandInput,
                    onValueChange = { commandInput = it },
                    placeholder = { Text("Ask or command in Hindi / English…") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = ElectricBlue,
                        unfocusedBorderColor = ObsidianBorder
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("home_command_input")
                )
                FilledIconButton(
                    onClick = {
                        if (commandInput.isNotBlank()) {
                            val cmd = commandInput
                            commandInput = ""
                            viewModel.runSmartCommand(cmd)
                        }
                    },
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = ElectricBlue,
                        contentColor = ObsidianBlack
                    ),
                    modifier = Modifier
                        .size(52.dp)
                        .testTag("home_send_command_button")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Send command")
                }
            }
        }

        // Quick Voice/Command Suggestions
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(quickSuggestions) { chipText ->
                    AssistChip(
                        onClick = { viewModel.runSmartCommand(chipText) },
                        label = { Text(chipText, style = MaterialTheme.typography.bodySmall) },
                        colors = AssistChipDefaults.assistChipColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainer,
                            labelColor = MaterialTheme.colorScheme.onSurface
                        ),
                        border = BorderStroke(1.dp, ObsidianBorder)
                    )
                }
            }
        }

        // Device Telemetry Strip
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                TelemetryTile(
                    icon = if (telemetry.charging) Icons.Rounded.BatteryChargingFull else Icons.Rounded.BatteryStd,
                    label = "BATTERY",
                    value = "${telemetry.batteryPercent}%",
                    accent = if (telemetry.batteryPercent > 25) EmeraldOnline else CoralStop,
                    modifier = Modifier.weight(1f)
                )
                TelemetryTile(
                    icon = Icons.Rounded.Memory,
                    label = "RAM / FREE",
                    value = "${"%.0f".format(telemetry.totalRamGb)}G / ${"%.0f".format(telemetry.freeStorageGb)}G",
                    accent = ElectricBlue,
                    modifier = Modifier.weight(1f)
                )
                TelemetryTile(
                    icon = Icons.Rounded.Wifi,
                    label = "NETWORK",
                    value = if (telemetry.isOnline) "Online" else "Offline",
                    accent = if (telemetry.isOnline) EmeraldOnline else CoralStop,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Quick Actions Grid
        item {
            Text("Quick Controls", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                QuickActionTile(Icons.Rounded.Call, "Phone & SMS", ElectricBlue, Modifier.weight(1f)) {
                    onNavigate(AppRoute.PHONE)
                }
                QuickActionTile(Icons.Rounded.MusicNote, "Music", NeonViolet, Modifier.weight(1f)) {
                    onNavigate(AppRoute.MUSIC)
                }
                QuickActionTile(Icons.Rounded.Share, "Social AI", EmeraldOnline, Modifier.weight(1f)) {
                    onNavigate(AppRoute.SOCIAL)
                }
            }
        }

        // Recent Commands
        if (recentUserCommands.isNotEmpty()) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Recent Commands", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "View All",
                        style = MaterialTheme.typography.labelLarge,
                        color = ElectricBlue,
                        modifier = Modifier.clickable { onNavigate(AppRoute.HISTORY) }
                    )
                }
            }
            items(recentUserCommands, key = { it.id.ifBlank { it.text.hashCode().toString() } }) { msg ->
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = msg.text,
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(Modifier.width(8.dp))
                        StatusPill(label = msg.language.uppercase(), color = ElectricBlue)
                    }
                }
            }
        }
    }
}

@Composable
private fun TelemetryTile(
    icon: ImageVector,
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    GlassCard(modifier = modifier, borderColor = accent.copy(alpha = 0.25f)) {
        Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
        Spacer(Modifier.height(6.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 1)
    }
}

@Composable
private fun QuickActionTile(
    icon: ImageVector,
    label: String,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        color = accent.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f))
    ) {
        Column(
            modifier = Modifier.padding(vertical = 14.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(icon, contentDescription = label, tint = accent, modifier = Modifier.size(22.dp))
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface, maxLines = 1)
        }
    }
}
