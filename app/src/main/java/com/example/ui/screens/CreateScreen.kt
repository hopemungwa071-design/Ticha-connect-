package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.ShowcaseContent
import com.example.ui.components.BrandHeaderRow
import com.example.ui.components.TichaMediaImage
import com.example.ui.theme.CobaltBlue
import com.example.ui.theme.CyanPulse
import com.example.ui.theme.ElectricPurple
import com.example.ui.theme.ElectricPurpleGlow
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceElevated
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CreateScreen(
    onPublish: (
        caption: String,
        mediaUrl: String,
        mediaType: String,
        feedType: String,
        hashtags: List<String>,
        audioTitle: String,
        onComplete: (Boolean) -> Unit
    ) -> Unit
) {
    val context = LocalContext.current
    var feedType by remember { mutableStateOf("reel") } // "reel" (Discover) or "post" (Home)
    var mediaType by remember { mutableStateOf("video") } // "video", "image", "text"
    var mediaUrl by remember { mutableStateOf("") }
    var caption by remember { mutableStateOf("") }
    var audioTitle by remember { mutableStateOf("Original Sound • Ticha Connect") }
    var customTag by remember { mutableStateOf("") }
    var isPublishing by remember { mutableStateOf(false) }
    val selectedTags = remember { mutableStateListOf("tichaconnect") }

    // Zero-permission Android Photo Picker (Google Play policy compliant)
    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: Exception) {
                // Not all providers support persistable permissions
            }
            val mime = context.contentResolver.getType(uri).orEmpty()
            mediaType = if (mime.startsWith("video")) "video" else "image"
            mediaUrl = uri.toString()
        }
    }

    val mediaSamples = listOf(
        Triple("Neon Dance", "res:img_post_neon_dance", "video"),
        Triple("Studio Synth", "res:img_post_studio_music", "video"),
        Triple("City Skyline", "res:img_post_city_skyline", "image")
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack)
    ) {
        BrandHeaderRow(subtitle = "Create & Share")

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Post vs Short Video Reel Toggle
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                listOf("reel" to "Short Video (Discover)", "post" to "Feed Post (Home)").forEach { (key, label) ->
                    val active = feedType == key
                    Surface(
                        onClick = { feedType = key },
                        color = if (active) ElectricPurple.copy(alpha = 0.25f) else ObsidianSurface,
                        border = BorderStroke(
                            1.5.dp,
                            if (active) ElectricPurpleGlow else ObsidianOutline
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("create_mode_$key")
                    ) {
                        Box(
                            modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    color = if (active) TextPrimary else TextSecondary
                                ),
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            // Media Preview Card
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(210.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(ObsidianSurface)
                    .border(
                        width = 1.dp,
                        color = if (mediaUrl.isNotBlank()) CyanPulse.copy(alpha = 0.5f) else ObsidianOutline,
                        shape = RoundedCornerShape(20.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (mediaUrl.isNotBlank()) {
                    TichaMediaImage(
                        mediaUrl = mediaUrl,
                        contentDescription = "Selected media preview",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    if (mediaType == "video") {
                        Box(
                            modifier = Modifier
                                .size(52.dp)
                                .clip(CircleShape)
                                .background(ObsidianBlack.copy(alpha = 0.6f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = TextPrimary, modifier = Modifier.size(32.dp))
                        }
                    }
                    IconButton(
                        onClick = { mediaUrl = "" },
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(8.dp)
                            .clip(CircleShape)
                            .background(ObsidianBlack.copy(alpha = 0.65f))
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "Clear media", tint = TextPrimary)
                    }
                } else {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Rounded.Upload,
                            contentDescription = null,
                            tint = ElectricPurpleGlow,
                            modifier = Modifier.size(40.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Pick a photo or video to share",
                            style = MaterialTheme.typography.titleSmall.copy(color = TextPrimary)
                        )
                        Text(
                            text = "Uses secure Android Photo Picker",
                            style = MaterialTheme.typography.bodySmall.copy(color = TextSecondary)
                        )
                    }
                }
            }

            // Pick Photo / Pick Video Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    border = BorderStroke(1.dp, CyanPulse.copy(alpha = 0.6f)),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("pick_photo_button")
                ) {
                    Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, tint = CyanPulse, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Photo", color = TextPrimary)
                }

                OutlinedButton(
                    onClick = {
                        photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
                    },
                    border = BorderStroke(1.dp, ElectricPurpleGlow.copy(alpha = 0.7f)),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("pick_video_button")
                ) {
                    Icon(Icons.Rounded.VideoLibrary, contentDescription = null, tint = ElectricPurpleGlow, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Video", color = TextPrimary)
                }
            }

            // Quick Artwork Backgrounds (for instant testing/creating)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Or pick a Ticha studio backdrop",
                    style = MaterialTheme.typography.labelMedium.copy(color = TextSecondary)
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    mediaSamples.forEach { (label, key, type) ->
                        val selected = mediaUrl == key
                        FilterChip(
                            selected = selected,
                            onClick = {
                                mediaUrl = key
                                mediaType = type
                            },
                            label = { Text(label, maxLines = 1) },
                            leadingIcon = if (selected) {
                                { Icon(Icons.Rounded.CheckCircle, null, modifier = Modifier.size(16.dp)) }
                            } else null,
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = CobaltBlue.copy(alpha = 0.35f),
                                selectedLabelColor = TextPrimary
                            )
                        )
                    }
                }
            }

            // Caption Input
            OutlinedTextField(
                value = caption,
                onValueChange = { caption = it.take(1000) },
                label = { Text("Write a caption & add #hashtags") },
                placeholder = { Text("What's happening in your world?") },
                minLines = 3,
                maxLines = 5,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = ElectricPurple,
                    unfocusedBorderColor = ObsidianOutline,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("create_caption_input")
            )

            // Audio Label (for Short Video Reels)
            if (feedType == "reel") {
                OutlinedTextField(
                    value = audioTitle,
                    onValueChange = { audioTitle = it.take(100) },
                    label = { Text("Sound / Audio title") },
                    leadingIcon = { Icon(Icons.Rounded.MusicNote, null, tint = CyanPulse) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = CyanPulse,
                        unfocusedBorderColor = ObsidianOutline,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // Hashtags Selector
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Hashtags",
                    style = MaterialTheme.typography.titleSmall.copy(color = TextPrimary)
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    (ShowcaseContent.trendingHashtags.take(7) + selectedTags).distinct().forEach { tag ->
                        val active = tag in selectedTags
                        FilterChip(
                            selected = active,
                            onClick = {
                                if (active) selectedTags.remove(tag)
                                else if (selectedTags.size < 10) selectedTags.add(tag)
                            },
                            label = { Text("#$tag") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ElectricPurple.copy(alpha = 0.3f),
                                selectedLabelColor = CyanPulse
                            )
                        )
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = customTag,
                        onValueChange = { customTag = it.take(30) },
                        placeholder = { Text("Add custom #tag") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = ElectricPurple,
                            unfocusedBorderColor = ObsidianOutline,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary
                        ),
                        modifier = Modifier.weight(1f)
                    )
                    Surface(
                        onClick = {
                            val clean = customTag.trim().removePrefix("#").lowercase()
                            if (clean.isNotBlank() && clean !in selectedTags && selectedTags.size < 10) {
                                selectedTags.add(clean)
                            }
                            customTag = ""
                        },
                        color = ObsidianSurfaceElevated,
                        border = BorderStroke(1.dp, CyanPulse),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.height(52.dp)
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("Add", color = CyanPulse, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Gradient Publish CTA
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Brush.horizontalGradient(listOf(ElectricPurple, CobaltBlue)))
            ) {
                Button(
                    onClick = {
                        if (isPublishing) return@Button
                        val effectiveMediaType = if (mediaUrl.isBlank()) "text" else mediaType
                        val extractedTags = Regex("#([a-zA-Z0-9_]+)").findAll(caption)
                            .map { it.groupValues[1].lowercase() }
                            .toList()
                        val finalTags = (selectedTags + extractedTags).distinct().take(10)
                        val captionWithTags = if (caption.isBlank()) {
                            finalTags.joinToString(" ") { "#$it" }
                        } else caption
                        isPublishing = true
                        onPublish(
                            captionWithTags,
                            mediaUrl,
                            effectiveMediaType,
                            feedType,
                            finalTags,
                            audioTitle
                        ) { ok ->
                            isPublishing = false
                            if (ok) {
                                caption = ""
                                mediaUrl = ""
                            }
                        }
                    },
                    enabled = !isPublishing && (caption.isNotBlank() || mediaUrl.isNotBlank()),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.Transparent,
                        disabledContainerColor = Color.Transparent,
                        contentColor = TextPrimary
                    ),
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("publish_post_button")
                ) {
                    if (isPublishing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(22.dp),
                            color = TextPrimary,
                            strokeWidth = 2.dp
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text("Publishing...")
                    } else {
                        Text(
                            text = if (feedType == "reel") "Publish Short Video" else "Share Post",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}
