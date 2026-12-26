package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.data.SocialPlatform
import com.example.ui.SarfeViewModel
import com.example.ui.components.GlassCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldOnline
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.ObsidianBlack

@Composable
fun SocialScreen(viewModel: SarfeViewModel) {
    val draft by viewModel.socialDraft.collectAsStateWithLifecycle()
    val isLoading by viewModel.socialDraftLoading.collectAsStateWithLifecycle()
    val clipboard = LocalClipboardManager.current

    var selectedPlatform by remember { mutableStateOf(SocialPlatform.INSTAGRAM) }
    var draftType by remember { mutableStateOf("Post Caption") }
    var topic by remember { mutableStateOf("") }
    var profileSearch by remember { mutableStateOf("") }
    var selectedMediaUri by remember { mutableStateOf<Uri?>(null) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri -> selectedMediaUri = uri }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            StatusPill(label = "OFFICIAL APIS & USER CONFIRMATION", color = EmeraldOnline)
            Spacer(Modifier.height(8.dp))
            Text("Social Media Assistant", style = MaterialTheme.typography.headlineMedium)
            Text(
                "Draft captions, comments, search profiles, attach photos, and share via official Android intents. No spam or fake engagement.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // Platform Selector
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(SocialPlatform.entries) { p ->
                    FilterChip(
                        selected = selectedPlatform == p,
                        onClick = { selectedPlatform = p },
                        label = { Text(p.displayName) }
                    )
                }
            }
        }

        // Quick Open & Search
        item {
            GlassCard(borderColor = ElectricBlue.copy(alpha = 0.35f)) {
                Text("Launch & Profile Search", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = profileSearch,
                    onValueChange = { profileSearch = it },
                    label = { Text("Search ${selectedPlatform.displayName} profile or topic") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = { viewModel.openSocialPlatform(selectedPlatform, profileSearch) },
                        colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue, contentColor = ObsidianBlack),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Search")
                    }
                    OutlinedButton(
                        onClick = { viewModel.openSocialPlatform(selectedPlatform, "") },
                        border = BorderStroke(1.dp, ElectricBlue.copy(alpha = 0.5f)),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Open App")
                    }
                }
            }
        }

        // AI Post / Comment Drafter
        item {
            GlassCard(borderColor = NeonViolet.copy(alpha = 0.4f), accentGradient = true) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = NeonViolet)
                    Text("Gemini Draft Studio", style = MaterialTheme.typography.titleMedium)
                }
                Spacer(Modifier.height(10.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(listOf("Post Caption", "Comment Reply", "Video Description", "Thread Hook")) { type ->
                        FilterChip(
                            selected = draftType == type,
                            onClick = { draftType = type },
                            label = { Text(type) }
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = topic,
                    onValueChange = { topic = it },
                    label = { Text("What is your post or comment about?") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = { viewModel.generateSocialDraft(selectedPlatform, draftType, topic) },
                    enabled = !isLoading,
                    colors = ButtonDefaults.buttonColors(containerColor = NeonViolet, contentColor = ObsidianBlack),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), color = ObsidianBlack, strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Generate $draftType", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Review, Attach Media & Share
        item {
            GlassCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Review Draft & Media", style = MaterialTheme.typography.titleMedium)
                    IconButton(onClick = { clipboard.setText(AnnotatedString(draft)) }) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy draft", tint = ElectricBlue)
                    }
                }
                OutlinedTextField(
                    value = draft,
                    onValueChange = { viewModel.updateSocialDraft(it) },
                    label = { Text("Editable draft text") },
                    minLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )

                if (selectedMediaUri != null) {
                    Spacer(Modifier.height(10.dp))
                    AsyncImage(
                        model = selectedMediaUri,
                        contentDescription = "Selected photo for post draft",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(160.dp)
                            .clip(RoundedCornerShape(14.dp))
                    )
                }

                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = {
                            photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Attach Photo")
                    }
                    Button(
                        onClick = { viewModel.shareSocialDraft(selectedPlatform, selectedMediaUri) },
                        enabled = draft.isNotBlank() || selectedMediaUri != null,
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldOnline, contentColor = ObsidianBlack),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Share", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
