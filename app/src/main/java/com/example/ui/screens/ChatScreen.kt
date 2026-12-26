package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.StopCircle
import androidx.compose.material3.AssistChip
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.ChatMessage
import com.example.data.UiState
import com.example.data.VoiceState
import com.example.ui.SarfeViewModel
import com.example.ui.components.GlassCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.CoralStop
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldOnline
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianSurfaceElevated

@Composable
fun ChatScreen(
    viewModel: SarfeViewModel,
    onRequestMicAndListen: () -> Unit
) {
    val messagesState by viewModel.messagesState.collectAsStateWithLifecycle()
    val streamingReply by viewModel.streamingReply.collectAsStateWithLifecycle()
    val voiceState by viewModel.voiceState.collectAsStateWithLifecycle()
    val isSpeaking by viewModel.isSpeaking.collectAsStateWithLifecycle()
    val isListening by viewModel.isListening.collectAsStateWithLifecycle()
    val listState = rememberLazyListState()

    var input by remember { mutableStateOf("") }
    val messages = (messagesState as? UiState.Success)?.data.orEmpty()

    val suggestions = listOf(
        "Mera din plan karne mein madad karo",
        "Write a polite Hindi birthday wish",
        "Explain AI agents in simple Hinglish",
        "Give me 3 focus tips for today"
    )

    LaunchedEffect(messages.size, streamingReply.length) {
        val total = messages.size + if (streamingReply.isNotBlank()) 1 else 0
        if (total > 0) {
            listState.animateScrollToItem((total - 1).coerceAtLeast(0))
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Sub-header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = ElectricBlue, modifier = Modifier.size(18.dp))
                Text("Gemini Streaming Chat", style = MaterialTheme.typography.titleMedium)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (isSpeaking) {
                    IconButton(onClick = { viewModel.stopSpeaking() }) {
                        Icon(Icons.Rounded.StopCircle, contentDescription = "Stop speaking", tint = CoralStop)
                    }
                }
                IconButton(onClick = { viewModel.clearChatHistory() }) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Clear chat history")
                }
            }
        }

        // Messages area
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            when (messagesState) {
                is UiState.Loading -> item {
                    Box(modifier = Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = ElectricBlue)
                    }
                }
                is UiState.Error -> item {
                    GlassCard(borderColor = CoralStop.copy(alpha = 0.5f)) {
                        Text(
                            text = (messagesState as UiState.Error).message,
                            color = CoralStop,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
                else -> {
                    if (messages.isEmpty() && streamingReply.isBlank()) {
                        item {
                            GlassCard(borderColor = ElectricBlue.copy(alpha = 0.3f), accentGradient = true) {
                                Text(
                                    text = "Start a conversation in Hindi, English, or Hinglish.",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = "SARFE AI remembers your approved preferences and responds in real time.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                    items(messages, key = { it.id.ifBlank { "${it.role}_${it.text.hashCode()}" } }) { msg ->
                        ChatBubble(msg)
                    }
                    if (streamingReply.isNotBlank()) {
                        item {
                            ChatBubble(
                                ChatMessage(role = "assistant", text = streamingReply, language = viewModel.currentLanguage().code),
                                isStreaming = true
                            )
                        }
                    } else if (voiceState == VoiceState.THINKING) {
                        item {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.padding(vertical = 8.dp)
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = NeonViolet)
                                Text("SARFE AI is thinking…", style = MaterialTheme.typography.bodySmall, color = NeonViolet)
                            }
                        }
                    }
                }
            }
        }

        // Suggestions
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(suggestions) { s ->
                AssistChip(
                    onClick = { viewModel.sendChatMessage(s) },
                    label = { Text(s, style = MaterialTheme.typography.bodySmall) }
                )
            }
        }

        // Composer Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilledIconButton(
                onClick = {
                    if (isListening) viewModel.voiceEngine.stopListening()
                    else onRequestMicAndListen()
                },
                colors = IconButtonDefaults.filledIconButtonColors(
                    containerColor = if (isListening) EmeraldOnline else ObsidianSurfaceElevated,
                    contentColor = if (isListening) ObsidianBlack else ElectricBlue
                ),
                modifier = Modifier
                    .size(48.dp)
                    .testTag("chat_mic_button")
            ) {
                Icon(Icons.Rounded.Mic, contentDescription = "Voice input")
            }

            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                placeholder = { Text("Message SARFE AI…") },
                maxLines = 3,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = ElectricBlue,
                    unfocusedBorderColor = ObsidianBorder
                ),
                modifier = Modifier
                    .weight(1f)
                    .testTag("chat_message_input")
            )

            FilledIconButton(
                onClick = {
                    if (input.isNotBlank()) {
                        val msg = input
                        input = ""
                        viewModel.sendChatMessage(msg)
                    }
                },
                colors = IconButtonDefaults.filledIconButtonColors(
                    containerColor = ElectricBlue,
                    contentColor = ObsidianBlack
                ),
                modifier = Modifier
                    .size(48.dp)
                    .testTag("chat_send_button")
            ) {
                Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Send message")
            }
        }
    }
}

@Composable
private fun ChatBubble(message: ChatMessage, isStreaming: Boolean = false) {
    val isUser = message.role == "user"
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
    ) {
        Surface(
            modifier = Modifier.widthIn(max = 310.dp),
            shape = RoundedCornerShape(
                topStart = 18.dp,
                topEnd = 18.dp,
                bottomStart = if (isUser) 18.dp else 4.dp,
                bottomEnd = if (isUser) 4.dp else 18.dp
            ),
            color = if (isUser) ElectricBlue.copy(alpha = 0.20f) else ObsidianSurfaceElevated,
            border = BorderStroke(
                1.dp,
                if (isUser) ElectricBlue.copy(alpha = 0.45f) else ObsidianBorder
            )
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Text(
                    text = message.text,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (message.actionSummary.isNotBlank()) {
                    Spacer(Modifier.height(6.dp))
                    StatusPill(label = message.actionSummary, color = EmeraldOnline)
                }
                if (isStreaming) {
                    Spacer(Modifier.height(4.dp))
                    Text("Streaming…", style = MaterialTheme.typography.labelSmall, color = NeonViolet)
                }
            }
        }
    }
}
