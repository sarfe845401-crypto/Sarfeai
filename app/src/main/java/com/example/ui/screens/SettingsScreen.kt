package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Contacts
import androidx.compose.material.icons.rounded.Dangerous
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.AssistantLanguage
import com.example.data.UiState
import com.example.ui.SarfeViewModel
import com.example.ui.components.GlassCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.AmberWarn
import com.example.ui.theme.CoralStop
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldOnline
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.ObsidianBlack

@Composable
fun SettingsScreen(
    viewModel: SarfeViewModel,
    onRequestMicPermission: () -> Unit,
    onRequestContactsPermission: () -> Unit,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    val profileState by viewModel.userProfileState.collectAsStateWithLifecycle()
    val voices by viewModel.availableVoices.collectAsStateWithLifecycle()
    val profile = (profileState as? UiState.Success)?.data

    var displayName by remember { mutableStateOf(profile?.displayName ?: viewModel.currentUserDisplayName) }
    var language by remember { mutableStateOf(AssistantLanguage.fromCode(profile?.language)) }
    var voicePref by remember { mutableStateOf(profile?.voicePreference.orEmpty()) }
    var speechRate by remember { mutableDoubleStateOf(profile?.speechRate ?: 1.0) }
    var continuousMode by remember { mutableStateOf(profile?.continuousMode ?: false) }
    var customPrefs by remember { mutableStateOf(profile?.customPreferences.orEmpty()) }

    LaunchedEffect(profile) {
        if (profile != null) {
            displayName = profile.displayName
            language = AssistantLanguage.fromCode(profile.language)
            voicePref = profile.voicePreference
            speechRate = profile.speechRate
            continuousMode = profile.continuousMode
            customPrefs = profile.customPreferences
        }
    }

    val micGranted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
    val contactsGranted = ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text("Settings & Privacy", style = MaterialTheme.typography.headlineMedium)
            Text(
                "Customize Sarfe AI voice, language, approved memories, and Android permissions.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // Language & Personality
        item {
            GlassCard(borderColor = ElectricBlue.copy(alpha = 0.35f)) {
                Text("Assistant Profile", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = displayName,
                    onValueChange = { displayName = it },
                    label = { Text("Your Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))
                Text("Conversation Language", style = MaterialTheme.typography.labelLarge)
                Spacer(Modifier.height(6.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(AssistantLanguage.entries) { lang ->
                        FilterChip(
                            selected = language == lang,
                            onClick = { language = lang },
                            label = { Text(lang.displayName) }
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = customPrefs,
                    onValueChange = { customPrefs = it },
                    label = { Text("User-Approved Preferences (Memory)") },
                    placeholder = { Text("e.g., Prefer short replies, call me Boss…") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // Voice Engine Controls
        item {
            GlassCard(borderColor = NeonViolet.copy(alpha = 0.35f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.RecordVoiceOver, contentDescription = null, tint = NeonViolet)
                    Text("Voice & Speech", style = MaterialTheme.typography.titleMedium)
                }
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Speaking Speed", style = MaterialTheme.typography.bodyMedium)
                    Text("${"%.2f".format(speechRate)}x", style = MaterialTheme.typography.labelMedium, color = ElectricBlue)
                }
                Slider(
                    value = speechRate.toFloat(),
                    onValueChange = { speechRate = it.toDouble() },
                    valueRange = 0.5f..1.8f
                )

                Spacer(Modifier.height(6.dp))
                Text("Device Voice Options (${voices.size})", style = MaterialTheme.typography.labelLarge)
                Spacer(Modifier.height(6.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(
                            selected = voicePref.isBlank(),
                            onClick = { voicePref = "" },
                            label = { Text("System Default") }
                        )
                    }
                    items(voices, key = { it.id }) { v ->
                        FilterChip(
                            selected = voicePref == v.id,
                            onClick = { voicePref = v.id },
                            label = { Text(v.displayName) }
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Continuous Conversation", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "Automatically listen again after Sarfe AI finishes speaking.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(checked = continuousMode, onCheckedChange = { continuousMode = it })
                }

                Spacer(Modifier.height(12.dp))
                Button(
                    onClick = {
                        viewModel.savePreferences(displayName, language, voicePref, speechRate, continuousMode, customPrefs)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue, contentColor = ObsidianBlack),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Save Preferences", fontWeight = FontWeight.Bold)
                }
            }
        }

        // Permission Manager
        item {
            GlassCard {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.Security, contentDescription = null, tint = EmeraldOnline)
                    Text("Permission Manager", style = MaterialTheme.typography.titleMedium)
                }
                Spacer(Modifier.height(10.dp))
                PermissionRow(
                    icon = Icons.Rounded.Mic,
                    title = "Microphone",
                    reason = "Needed for Hindi/English voice commands.",
                    granted = micGranted,
                    onRequest = onRequestMicPermission
                )
                Spacer(Modifier.height(10.dp))
                PermissionRow(
                    icon = Icons.Rounded.Contacts,
                    title = "Contacts",
                    reason = "Only used when you search contacts to call or message.",
                    granted = contactsGranted,
                    onRequest = onRequestContactsPermission
                )
                Spacer(Modifier.height(10.dp))
                OutlinedButton(
                    onClick = { viewModel.openSetting("permissions") },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Open Android App Permissions")
                }
            }
        }

        // Safety & Account
        item {
            GlassCard(borderColor = CoralStop.copy(alpha = 0.4f)) {
                Text("Safety & Account", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = { viewModel.stopAllAutomation() },
                    colors = ButtonDefaults.buttonColors(containerColor = CoralStop, contentColor = ObsidianBlack),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.Dangerous, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Stop All Assistant Automation", fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.height(10.dp))
                OutlinedButton(
                    onClick = onSignOut,
                    border = BorderStroke(1.dp, CoralStop.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, tint = CoralStop, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Sign Out (${viewModel.currentUserEmail})", color = CoralStop)
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    "SARFE AI · Developed by SARFE ALAM · Powered by Firebase AI Logic",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun PermissionRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    reason: String,
    granted: Boolean,
    onRequest: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.weight(1f)
        ) {
            Icon(icon, contentDescription = null, tint = if (granted) EmeraldOnline else AmberWarn)
            Column {
                Text(title, style = MaterialTheme.typography.titleSmall)
                Text(reason, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        if (granted) {
            StatusPill(label = "GRANTED", color = EmeraldOnline)
        } else {
            OutlinedButton(onClick = onRequest) {
                Text("Allow")
            }
        }
    }
}
