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
import androidx.compose.material.icons.automirrored.rounded.Message
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Brightness6
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Contacts
import androidx.compose.material.icons.rounded.Dangerous
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.SarfeViewModel
import com.example.ui.components.GlassCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.CoralStop
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldOnline
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.ObsidianBorder

@Composable
fun PhoneControlScreen(
    viewModel: SarfeViewModel,
    onRequestContactsPermission: () -> Unit
) {
    val telemetry by viewModel.telemetry.collectAsStateWithLifecycle()
    val contacts by viewModel.contacts.collectAsStateWithLifecycle()
    val installedApps by viewModel.installedApps.collectAsStateWithLifecycle()

    var contactQuery by remember { mutableStateOf("") }
    var dialNumber by remember { mutableStateOf("") }
    var smsRecipient by remember { mutableStateOf("") }
    var smsBody by remember { mutableStateOf("") }
    var appFilter by remember { mutableStateOf("") }

    val filteredApps = remember(installedApps, appFilter) {
        if (appFilter.isBlank()) installedApps.take(18)
        else installedApps.filter { it.label.contains(appFilter, ignoreCase = true) }.take(24)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Emergency Stop-All Banner
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = CoralStop.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, CoralStop.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.Dangerous, contentDescription = null, tint = CoralStop)
                        Column {
                            Text("Safety Control", style = MaterialTheme.typography.titleSmall, color = CoralStop)
                            Text("Stop all speech & pending actions", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Button(
                        onClick = { viewModel.stopAllAutomation() },
                        colors = ButtonDefaults.buttonColors(containerColor = CoralStop, contentColor = ObsidianBlack),
                        modifier = Modifier.testTag("stop_all_automation_button")
                    ) {
                        Text("STOP ALL", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Calling & Contacts
        item {
            GlassCard(borderColor = ElectricBlue.copy(alpha = 0.35f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.Call, contentDescription = null, tint = ElectricBlue)
                    Text("Calling & Contacts", style = MaterialTheme.typography.titleMedium)
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    "All calls open the Android dialer after your confirmation. Never places hidden calls.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = dialNumber,
                        onValueChange = { dialNumber = it },
                        label = { Text("Phone number") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = { viewModel.requestCallConfirmation("Dial Number", dialNumber) },
                        enabled = dialNumber.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue, contentColor = ObsidianBlack)
                    ) {
                        Text("Call")
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = contactQuery,
                        onValueChange = { contactQuery = it },
                        label = { Text("Search contacts") },
                        leadingIcon = { Icon(Icons.Rounded.Contacts, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedButton(onClick = {
                        onRequestContactsPermission()
                        viewModel.searchContacts(contactQuery)
                    }) {
                        Icon(Icons.Rounded.Search, contentDescription = "Search contacts", modifier = Modifier.size(18.dp))
                    }
                }
                if (contacts.isNotEmpty()) {
                    Spacer(Modifier.height(10.dp))
                    contacts.take(6).forEach { c ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { viewModel.requestCallConfirmation(c.name, c.phoneNumber) }
                                .padding(vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(c.name, style = MaterialTheme.typography.titleSmall)
                                Text(c.phoneNumber, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Row {
                                IconButton(onClick = {
                                    smsRecipient = c.phoneNumber
                                }) {
                                    Icon(Icons.AutoMirrored.Rounded.Message, contentDescription = "Message ${c.name}", tint = NeonViolet)
                                }
                                IconButton(onClick = { viewModel.requestCallConfirmation(c.name, c.phoneNumber) }) {
                                    Icon(Icons.Rounded.Call, contentDescription = "Call ${c.name}", tint = EmeraldOnline)
                                }
                            }
                        }
                    }
                }
            }
        }

        // SMS Composer (Play-Policy Compliant ACTION_SENDTO)
        item {
            GlassCard(borderColor = NeonViolet.copy(alpha = 0.35f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.AutoMirrored.Rounded.Message, contentDescription = null, tint = NeonViolet)
                    Text("SMS Composer", style = MaterialTheme.typography.titleMedium)
                }
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = smsRecipient,
                    onValueChange = { smsRecipient = it },
                    label = { Text("Recipient phone number") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = smsBody,
                    onValueChange = { smsBody = it },
                    label = { Text("Message text") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = { viewModel.requestSmsConfirmation(smsRecipient.ifBlank { "SMS Recipient" }, smsRecipient, smsBody) },
                    enabled = smsBody.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = NeonViolet, contentColor = ObsidianBlack),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Review & Open SMS App", fontWeight = FontWeight.Bold)
                }
            }
        }

        // System Settings Shortcuts
        item {
            Text("Device Settings", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                val settingsList = listOf(
                    Triple("wifi", "Wi-Fi", Icons.Rounded.Wifi),
                    Triple("bluetooth", "Bluetooth", Icons.Rounded.Bluetooth),
                    Triple("display", "Display", Icons.Rounded.Brightness6),
                    Triple("sound", "Sound", Icons.Rounded.VolumeUp),
                    Triple("battery", "Battery", Icons.Rounded.BatteryChargingFull),
                    Triple("permissions", "App Perms", Icons.Rounded.Settings),
                    Triple("accessibility", "Accessibility", Icons.Rounded.AccessibilityNew)
                )
                items(settingsList) { (key, label, icon) ->
                    SettingShortcutCard(label, icon) { viewModel.openSetting(key) }
                }
            }
        }

        // Battery & Device Diagnostics
        item {
            GlassCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.Memory, contentDescription = null, tint = EmeraldOnline)
                        Text("Device Diagnostics", style = MaterialTheme.typography.titleMedium)
                    }
                    IconButton(onClick = { viewModel.refreshTelemetry() }) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Refresh telemetry", tint = ElectricBlue)
                    }
                }
                Spacer(Modifier.height(8.dp))
                DiagRow("Device", "${telemetry.manufacturer} ${telemetry.deviceModel}")
                DiagRow("Android", "${telemetry.androidVersion} (API ${telemetry.sdkInt})")
                DiagRow("Battery", "${telemetry.batteryPercent}% · ${if (telemetry.charging) "Charging" else "Discharging"} · ${telemetry.batteryTempC}°C")
                DiagRow("Memory", "${"%.1f".format(telemetry.totalRamGb)} GB RAM · ${"%.1f".format(telemetry.freeStorageGb)} GB free")
            }
        }

        // Installed Applications Launcher
        item {
            GlassCard {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.Apps, contentDescription = null, tint = ElectricBlue)
                    Text("Installed Apps (${installedApps.size})", style = MaterialTheme.typography.titleMedium)
                }
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = appFilter,
                    onValueChange = { appFilter = it },
                    placeholder = { Text("Filter installed apps…") },
                    singleLine = true,
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))
                filteredApps.forEach { app ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { viewModel.launchApp(app) }
                            .padding(vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(app.label, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(app.packageName, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        StatusPill(label = app.category.uppercase(), color = if (app.category == "Music") NeonViolet else ElectricBlue)
                    }
                }
            }
        }

        // Accessibility Consent & Transparency Notice
        item {
            GlassCard(borderColor = ObsidianBorder) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.AccessibilityNew, contentDescription = null, tint = ElectricBlue)
                    Text("Accessibility Transparency", style = MaterialTheme.typography.titleSmall)
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    "Sarfe AI never secretly monitors your screen, logs passwords, or bypasses app protections. You can review or manage Android Accessibility settings directly at any time.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(8.dp))
                OutlinedButton(onClick = { viewModel.openSetting("accessibility") }) {
                    Text("Open Accessibility Settings")
                }
            }
        }
    }
}

@Composable
private fun SettingShortcutCard(label: String, icon: ImageVector, onClick: () -> Unit) {
    Surface(
        modifier = Modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = ElectricBlue.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, ElectricBlue.copy(alpha = 0.3f))
    ) {
        Column(
            modifier = Modifier
                .width(92.dp)
                .padding(vertical = 12.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(icon, contentDescription = label, tint = ElectricBlue, modifier = Modifier.size(22.dp))
            Text(label, style = MaterialTheme.typography.labelSmall, maxLines = 1)
        }
    }
}

@Composable
private fun DiagRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
    }
}
