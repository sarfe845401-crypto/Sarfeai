package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.UiState
import com.example.ui.SarfeViewModel
import com.example.ui.components.GlassCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.AmberWarn
import com.example.ui.theme.CoralStop
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldOnline
import com.example.ui.theme.NeonViolet
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HistoryScreen(viewModel: SarfeViewModel) {
    val messagesState by viewModel.messagesState.collectAsStateWithLifecycle()
    val logsState by viewModel.activityLogsState.collectAsStateWithLifecycle()
    var selectedTab by remember { mutableIntStateOf(0) }
    val fmt = remember { SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault()) }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    label = { Text("Activity Log") }
                )
                FilterChip(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    label = { Text("Conversations") }
                )
            }
            IconButton(onClick = {
                if (selectedTab == 0) viewModel.clearActivityLogs()
                else viewModel.clearChatHistory()
            }) {
                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Clear list")
            }
        }

        if (selectedTab == 0) {
            when (val state = logsState) {
                is UiState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = ElectricBlue)
                }
                is UiState.Error -> Text(state.message, color = CoralStop, modifier = Modifier.padding(16.dp))
                is UiState.Success -> {
                    if (state.data.isEmpty()) {
                        EmptyHistoryState("No assistant actions logged yet.", "Every call prompt, SMS draft, app launch, and stop command is audited here.")
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(state.data, key = { it.id.ifBlank { it.hashCode().toString() } }) { log ->
                                val badgeColor = when (log.status) {
                                    "CONFIRMED", "LAUNCHED" -> EmeraldOnline
                                    "FAILED", "STOPPED" -> CoralStop
                                    else -> AmberWarn
                                }
                                GlassCard(borderColor = badgeColor.copy(alpha = 0.3f)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("${log.actionType} · ${log.target}", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                                        StatusPill(label = log.status, color = badgeColor)
                                    }
                                    Spacer(Modifier.height(4.dp))
                                    Text(log.details, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Spacer(Modifier.height(4.dp))
                                    val ts = log.createdAt?.toDate() ?: Date()
                                    Text(fmt.format(ts), style = MaterialTheme.typography.labelSmall, color = ElectricBlue)
                                }
                            }
                        }
                    }
                }
                else -> Unit
            }
        } else {
            when (val state = messagesState) {
                is UiState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = ElectricBlue)
                }
                is UiState.Error -> Text(state.message, color = CoralStop, modifier = Modifier.padding(16.dp))
                is UiState.Success -> {
                    if (state.data.isEmpty()) {
                        EmptyHistoryState("No conversations yet.", "Start talking with Sarfe AI on Home or Chat.")
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(state.data.reversed(), key = { it.id.ifBlank { it.hashCode().toString() } }) { msg ->
                                GlassCard(borderColor = (if (msg.role == "user") ElectricBlue else NeonViolet).copy(alpha = 0.3f)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        StatusPill(
                                            label = if (msg.role == "user") "YOU" else "SARFE AI",
                                            color = if (msg.role == "user") ElectricBlue else NeonViolet
                                        )
                                        Text(
                                            fmt.format(msg.createdAt?.toDate() ?: Date()),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Spacer(Modifier.height(6.dp))
                                    Text(msg.text, style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                        }
                    }
                }
                else -> Unit
            }
        }
    }
}

@Composable
private fun EmptyHistoryState(title: String, subtitle: String) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        GlassCard(borderColor = ElectricBlue.copy(alpha = 0.25f)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(6.dp))
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
