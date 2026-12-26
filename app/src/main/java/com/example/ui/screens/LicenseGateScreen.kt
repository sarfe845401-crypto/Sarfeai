package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.security.CryptoUtils
import com.example.ui.SarfeViewModel
import com.example.ui.components.GlassCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.CoralStop
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldOnline
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.ObsidianBorder

@Composable
fun LicenseGateScreen(
    viewModel: SarfeViewModel,
    onSignOut: () -> Unit
) {
    var licenseInput by remember { mutableStateOf("") }
    var showAdminIssuer by remember { mutableStateOf(false) }
    var adminPlan by remember { mutableStateOf("Sarfe AI Pro") }
    var adminDays by remember { mutableStateOf("365") }
    var adminMaxDevices by remember { mutableStateOf("2") }
    var adminLabel by remember { mutableStateOf("") }

    val isLoading by viewModel.licenseActionLoading.collectAsStateWithLifecycle()
    val feedback by viewModel.licenseFeedback.collectAsStateWithLifecycle()
    val lastIssuedKey by viewModel.lastIssuedKey.collectAsStateWithLifecycle()
    val clipboard = LocalClipboardManager.current

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(listOf(ObsidianBlack, Color(0xFF0A0F24), ObsidianBlack))
            )
            .safeDrawingPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 560.dp)
                .align(Alignment.Center)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                StatusPill(label = "LICENSE REQUIRED", color = NeonViolet)
                TextButton(onClick = onSignOut) {
                    Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Sign Out")
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = ElectricBlue.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, ElectricBlue.copy(alpha = 0.45f))
                ) {
                    Icon(
                        imageVector = Icons.Rounded.VerifiedUser,
                        contentDescription = null,
                        tint = ElectricBlue,
                        modifier = Modifier
                            .padding(14.dp)
                            .size(28.dp)
                    )
                }
                Column {
                    Text(
                        text = "Activate SARFE AI",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Signed in as ${viewModel.currentUserEmail}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            GlassCard(borderColor = ElectricBlue.copy(alpha = 0.35f), accentGradient = true) {
                Text(
                    text = "Enter your server-verified license key to bind this device.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(14.dp))

                OutlinedTextField(
                    value = licenseInput,
                    onValueChange = { licenseInput = it.uppercase() },
                    label = { Text("License Key") },
                    placeholder = { Text("SARFE-XXXX-XXXX-XXXX") },
                    leadingIcon = { Icon(Icons.Rounded.Key, contentDescription = null, tint = ElectricBlue) },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(fontFamily = MonoFontFamily),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = ElectricBlue,
                        unfocusedBorderColor = ObsidianBorder,
                        focusedLabelColor = ElectricBlue
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("license_key_input")
                )

                Spacer(Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "DEVICE BINDING ID",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = CryptoUtils.shortHash(viewModel.deviceHash),
                            style = MaterialTheme.typography.labelMedium,
                            color = EmeraldOnline
                        )
                    }
                    IconButton(
                        onClick = { clipboard.setText(AnnotatedString(viewModel.deviceHash)) }
                    ) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy device hash", tint = ElectricBlue)
                    }
                }

                Spacer(Modifier.height(16.dp))

                Button(
                    onClick = { viewModel.activateLicense(licenseInput) },
                    enabled = !isLoading && licenseInput.trim().length >= 8,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue, contentColor = ObsidianBlack),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("activate_license_button")
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), color = ObsidianBlack, strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.Rounded.Shield, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Activate License", fontWeight = FontWeight.Bold)
                    }
                }

                if (!feedback.isNullOrBlank()) {
                    Spacer(Modifier.height(12.dp))
                    val isOk = feedback!!.startsWith("Activated") || feedback!!.startsWith("Issued")
                    Surface(
                        color = (if (isOk) EmeraldOnline else CoralStop).copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, (if (isOk) EmeraldOnline else CoralStop).copy(alpha = 0.45f)),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = feedback.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = if (isOk) EmeraldOnline else CoralStop,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            }

            // Admin-only issuer strictly guarded by Firestore security rules + verified email
            if (viewModel.isVerifiedAdmin) {
                OutlinedButton(
                    onClick = { showAdminIssuer = !showAdminIssuer },
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, NeonViolet.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.AdminPanelSettings, contentDescription = null, tint = NeonViolet)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (showAdminIssuer) "Hide Admin License Issuer" else "Open Admin License Issuer",
                        color = NeonViolet
                    )
                }

                if (showAdminIssuer) {
                    AdminIssuerCard(
                        planName = adminPlan,
                        onPlanChange = { adminPlan = it },
                        days = adminDays,
                        onDaysChange = { adminDays = it.filter(Char::isDigit) },
                        maxDevices = adminMaxDevices,
                        onMaxDevicesChange = { adminMaxDevices = it.filter(Char::isDigit) },
                        label = adminLabel,
                        onLabelChange = { adminLabel = it },
                        isLoading = isLoading,
                        lastIssuedKey = lastIssuedKey,
                        onIssue = {
                            viewModel.issueLicenseKeyAsAdmin(
                                planName = adminPlan,
                                validDays = adminDays.toIntOrNull() ?: 365,
                                maxDevices = adminMaxDevices.toIntOrNull() ?: 2,
                                label = adminLabel
                            )
                        },
                        onUseIssuedKey = { key ->
                            licenseInput = key
                            viewModel.activateLicense(key)
                        }
                    )
                }
            } else {
                GlassCard {
                    Text(
                        text = "How licensing works",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "No master key is hardcoded in the app. Keys are hashed with SHA-256 and verified against the secure Firestore registry with device binding, expiration, and revocation enforcement.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
fun AdminIssuerCard(
    planName: String,
    onPlanChange: (String) -> Unit,
    days: String,
    onDaysChange: (String) -> Unit,
    maxDevices: String,
    onMaxDevicesChange: (String) -> Unit,
    label: String,
    onLabelChange: (String) -> Unit,
    isLoading: Boolean,
    lastIssuedKey: String?,
    onIssue: () -> Unit,
    onUseIssuedKey: (String) -> Unit
) {
    val clipboard = LocalClipboardManager.current
    GlassCard(borderColor = NeonViolet.copy(alpha = 0.5f)) {
        StatusPill(label = "VERIFIED ADMIN ISSUER", color = NeonViolet)
        Spacer(Modifier.height(10.dp))
        OutlinedTextField(
            value = planName,
            onValueChange = onPlanChange,
            label = { Text("Plan Name") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedTextField(
                value = days,
                onValueChange = onDaysChange,
                label = { Text("Valid Days") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = maxDevices,
                onValueChange = onMaxDevicesChange,
                label = { Text("Max Devices") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
        }
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = label,
            onValueChange = onLabelChange,
            label = { Text("Customer / Note Label") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(12.dp))
        Button(
            onClick = onIssue,
            enabled = !isLoading,
            colors = ButtonDefaults.buttonColors(containerColor = NeonViolet, contentColor = ObsidianBlack),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Generate & Register New Key", fontWeight = FontWeight.Bold)
        }

        if (!lastIssuedKey.isNullOrBlank()) {
            Spacer(Modifier.height(12.dp))
            GlassCard(borderColor = EmeraldOnline.copy(alpha = 0.4f)) {
                Text("New Key (save now — only SHA-256 hash is stored):", style = MaterialTheme.typography.labelSmall, color = EmeraldOnline)
                Spacer(Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = lastIssuedKey,
                        style = MaterialTheme.typography.titleMedium.copy(fontFamily = MonoFontFamily),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    IconButton(onClick = { clipboard.setText(AnnotatedString(lastIssuedKey)) }) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy license key", tint = EmeraldOnline)
                    }
                }
                Spacer(Modifier.height(6.dp))
                Button(
                    onClick = { onUseIssuedKey(lastIssuedKey) },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldOnline, contentColor = ObsidianBlack)
                ) {
                    Text("Activate This Key on My Device", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
