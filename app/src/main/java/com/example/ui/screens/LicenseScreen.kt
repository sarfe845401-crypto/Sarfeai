package com.example.ui.screens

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
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.UiState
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
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun LicenseScreen(viewModel: SarfeViewModel) {
    val licenseState by viewModel.licenseState.collectAsStateWithLifecycle()
    val adminLicensesState by viewModel.adminLicensesState.collectAsStateWithLifecycle()
    val isLoading by viewModel.licenseActionLoading.collectAsStateWithLifecycle()
    val feedback by viewModel.licenseFeedback.collectAsStateWithLifecycle()
    val lastIssuedKey by viewModel.lastIssuedKey.collectAsStateWithLifecycle()

    var adminPlan by remember { mutableStateOf("Sarfe AI Pro") }
    var adminDays by remember { mutableStateOf("365") }
    var adminMaxDevices by remember { mutableStateOf("2") }
    var adminLabel by remember { mutableStateOf("") }

    val binding = (licenseState as? UiState.Success)?.data
    val dateFmt = remember { SimpleDateFormat("dd MMM yyyy", Locale.getDefault()) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text("License & Security", style = MaterialTheme.typography.headlineMedium)
            Text(
                "Server-verified device binding via zero-trust Firestore registry.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        item {
            val active = viewModel.isLicenseActive(binding)
            GlassCard(
                borderColor = (if (active) EmeraldOnline else CoralStop).copy(alpha = 0.45f),
                accentGradient = true
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(
                            Icons.Rounded.VerifiedUser,
                            contentDescription = null,
                            tint = if (active) EmeraldOnline else CoralStop
                        )
                        Text(binding?.planName ?: "No Active License", style = MaterialTheme.typography.titleLarge)
                    }
                    StatusPill(
                        label = binding?.status ?: "INACTIVE",
                        color = if (active) EmeraldOnline else CoralStop
                    )
                }
                Spacer(Modifier.height(12.dp))
                LicenseInfoRow("Key Hash", CryptoUtils.shortHash(binding?.licenseKeyHash ?: "—"))
                LicenseInfoRow("Bound Device", CryptoUtils.shortHash(viewModel.deviceHash))
                LicenseInfoRow("Device Limit", "${binding?.maxDevices ?: 0} device(s)")
                LicenseInfoRow("Expires", binding?.expiresAt?.toDate()?.let { dateFmt.format(it) } ?: "—")
                Spacer(Modifier.height(12.dp))
                Button(
                    onClick = { viewModel.verifyActiveLicense() },
                    enabled = !isLoading,
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue, contentColor = ObsidianBlack),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Verify License Now", fontWeight = FontWeight.Bold)
                }
                if (!feedback.isNullOrBlank()) {
                    Spacer(Modifier.height(8.dp))
                    Text(feedback.orEmpty(), style = MaterialTheme.typography.bodySmall, color = ElectricBlue)
                }
            }
        }

        if (viewModel.isVerifiedAdmin) {
            item {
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
                    onUseIssuedKey = { key -> viewModel.activateLicense(key) }
                )
            }

            val issuedList = (adminLicensesState as? UiState.Success)?.data.orEmpty()
            if (issuedList.isNotEmpty()) {
                item {
                    Text("Issued Licenses (${issuedList.size})", style = MaterialTheme.typography.titleMedium)
                }
                items(issuedList, key = { it.id }) { rec ->
                    val isRevoked = rec.status == "REVOKED"
                    GlassCard(borderColor = (if (isRevoked) CoralStop else NeonViolet).copy(alpha = 0.3f)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(rec.planName, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = rec.label.ifBlank { CryptoUtils.shortHash(rec.id) },
                                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "Devices: ${rec.boundDevices.size}/${rec.maxDevices} · Exp: ${dateFmt.format(rec.expiresAt?.toDate() ?: Date())}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ElectricBlue
                                )
                            }
                            StatusPill(label = rec.status, color = if (isRevoked) CoralStop else EmeraldOnline)
                        }
                        Spacer(Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = {
                                viewModel.toggleLicenseStatusAsAdmin(
                                    rec.id,
                                    if (isRevoked) "ACTIVE" else "REVOKED"
                                )
                            }
                        ) {
                            Icon(
                                if (isRevoked) Icons.Rounded.CheckCircle else Icons.Rounded.Block,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(if (isRevoked) "Restore License" else "Revoke License")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LicenseInfoRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface)
    }
}
