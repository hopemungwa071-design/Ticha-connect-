package com.example.ui.components

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.ClickableText
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.ui.theme.CyanPulse
import com.example.ui.theme.ElectricPurple
import com.example.ui.theme.ElectricPurpleGlow
import com.example.ui.theme.HeartMagenta
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.ObsidianSurfaceElevated
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.google.firebase.Timestamp
import java.util.Locale
import java.util.concurrent.TimeUnit

fun formatCompactCount(count: Long): String = when {
    count >= 1_000_000L -> String.format(Locale.US, "%.1fM", count / 1_000_000.0)
    count >= 1_000L -> String.format(Locale.US, "%.1fK", count / 1_000.0)
    else -> count.toString()
}

fun formatRelativeTime(timestamp: Timestamp?): String {
    if (timestamp == null) return "Just now"
    val diffMs = (System.currentTimeMillis() - timestamp.toDate().time).coerceAtLeast(0L)
    val minutes = TimeUnit.MILLISECONDS.toMinutes(diffMs)
    val hours = TimeUnit.MILLISECONDS.toHours(diffMs)
    val days = TimeUnit.MILLISECONDS.toDays(diffMs)
    return when {
        minutes < 1 -> "Just now"
        minutes < 60 -> "${minutes}m ago"
        hours < 24 -> "${hours}h ago"
        days < 7 -> "${days}d ago"
        else -> "${days / 7}w ago"
    }
}

fun resolveDrawableRes(mediaUrl: String): Int? = when (mediaUrl) {
    "res:img_post_neon_dance" -> R.drawable.img_post_neon_dance
    "res:img_post_studio_music" -> R.drawable.img_post_studio_music
    "res:img_post_city_skyline" -> R.drawable.img_post_city_skyline
    "res:img_auth_hero" -> R.drawable.img_auth_hero
    "res:img_ticha_logo" -> R.drawable.img_ticha_logo
    else -> null
}

@Composable
fun TichaMediaImage(
    mediaUrl: String,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop
) {
    val localRes = resolveDrawableRes(mediaUrl)
    when {
        localRes != null -> Image(
            painter = painterResource(id = localRes),
            contentDescription = contentDescription,
            contentScale = contentScale,
            modifier = modifier
        )
        mediaUrl.isNotBlank() -> AsyncImage(
            model = mediaUrl,
            contentDescription = contentDescription,
            contentScale = contentScale,
            modifier = modifier
        )
        else -> Box(
            modifier = modifier.background(
                Brush.linearGradient(listOf(ObsidianSurfaceElevated, ObsidianBlack))
            ),
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_ticha_logo),
                contentDescription = contentDescription,
                modifier = Modifier.size(64.dp).clip(RoundedCornerShape(16.dp))
            )
        }
    }
}

@Composable
fun TichaAvatar(
    avatarUrl: String,
    displayName: String,
    size: Dp = 42.dp,
    showGradientRing: Boolean = true,
    onClick: (() -> Unit)? = null
) {
    val ringModifier = if (showGradientRing) {
        Modifier
            .border(
                width = 2.dp,
                brush = Brush.linearGradient(listOf(ElectricPurpleGlow, CyanPulse)),
                shape = CircleShape
            )
            .padding(2.5.dp)
    } else {
        Modifier
    }
    val clickModifier = if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier

    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .then(ringModifier)
            .then(clickModifier)
            .background(ObsidianSurfaceElevated, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        val localRes = resolveDrawableRes(avatarUrl)
        when {
            localRes != null -> Image(
                painter = painterResource(id = localRes),
                contentDescription = displayName,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize().clip(CircleShape)
            )
            avatarUrl.isNotBlank() -> AsyncImage(
                model = avatarUrl,
                contentDescription = displayName,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize().clip(CircleShape)
            )
            else -> {
                val initial = displayName.trim().firstOrNull()?.uppercase()
                if (initial != null) {
                    Text(
                        text = initial,
                        style = MaterialTheme.typography.titleSmall.copy(
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold
                        )
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.Person,
                        contentDescription = displayName,
                        tint = TextSecondary,
                        modifier = Modifier.size(size * 0.5f)
                    )
                }
            }
        }
    }
}

@Suppress("DEPRECATION")
@Composable
fun HashtagCaptionText(
    caption: String,
    onHashtagClick: (String) -> Unit,
    modifier: Modifier = Modifier,
    maxLines: Int = Int.MAX_VALUE,
    textColor: Color = TextPrimary
) {
    val annotated = remember(caption, textColor) {
        buildAnnotatedString {
            val regex = Regex("#[a-zA-Z0-9_]+")
            var cursor = 0
            for (match in regex.findAll(caption)) {
                if (match.range.first > cursor) {
                    withStyle(SpanStyle(color = textColor)) {
                        append(caption.substring(cursor, match.range.first))
                    }
                }
                val tag = match.value.removePrefix("#").lowercase()
                pushStringAnnotation(tag = "HASHTAG", annotation = tag)
                withStyle(
                    SpanStyle(
                        color = CyanPulse,
                        fontWeight = FontWeight.SemiBold
                    )
                ) {
                    append(match.value)
                }
                pop()
                cursor = match.range.last + 1
            }
            if (cursor < caption.length) {
                withStyle(SpanStyle(color = textColor)) {
                    append(caption.substring(cursor))
                }
            }
        }
    }

    ClickableText(
        text = annotated,
        style = MaterialTheme.typography.bodyMedium,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier,
        onClick = { offset ->
            annotated.getStringAnnotations(tag = "HASHTAG", start = offset, end = offset)
                .firstOrNull()?.let { ann -> onHashtagClick(ann.item) }
        }
    )
}

@Composable
fun ReportAndBlockDialog(
    targetName: String,
    targetType: String,
    onDismiss: () -> Unit,
    onSubmitReport: (reason: String, details: String) -> Unit,
    onBlockUser: (() -> Unit)? = null
) {
    val reasons = listOf("Spam", "Harassment", "Unsafe content", "Impersonation")
    var selectedReason by remember { mutableStateOf(reasons.first()) }
    var details by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianSurfaceElevated,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Flag, contentDescription = null, tint = HeartMagenta)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Report $targetType", color = TextPrimary)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "Help keep Ticha Connect safe. Choose a reason for reporting $targetName.",
                    style = MaterialTheme.typography.bodySmall.copy(color = TextSecondary)
                )
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    reasons.chunked(2).forEach { pair ->
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            pair.forEach { reason ->
                                FilterChip(
                                    selected = selectedReason == reason,
                                    onClick = { selectedReason = reason },
                                    label = { Text(reason, maxLines = 1) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = ElectricPurple.copy(alpha = 0.25f),
                                        selectedLabelColor = TextPrimary
                                    )
                                )
                            }
                        }
                    }
                }
                OutlinedTextField(
                    value = details,
                    onValueChange = { details = it.take(400) },
                    label = { Text("Additional details (optional)") },
                    maxLines = 3,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = ElectricPurple,
                        unfocusedBorderColor = ObsidianOutline,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                if (onBlockUser != null) {
                    Surface(
                        onClick = {
                            onBlockUser()
                            onDismiss()
                        },
                        color = HeartMagenta.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, HeartMagenta.copy(alpha = 0.35f)),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.Block, contentDescription = null, tint = HeartMagenta, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                "Also block $targetName",
                                style = MaterialTheme.typography.labelLarge.copy(color = HeartMagenta)
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSubmitReport(selectedReason, details)
                    onDismiss()
                },
                colors = ButtonDefaults.buttonColors(containerColor = ElectricPurple),
                modifier = Modifier.testTag("submit_report_button")
            ) {
                Text("Submit Report")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = TextSecondary)
            }
        }
    )
}

fun shareContentIntent(context: Context, title: String, body: String) {
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, title)
        putExtra(Intent.EXTRA_TEXT, "$body\n\nShared via TICHA CONNECT • Connect • Share • Discover")
    }
    try {
        context.startActivity(Intent.createChooser(intent, "Share via"))
    } catch (_: Exception) {
        Toast.makeText(context, "No sharing app available", Toast.LENGTH_SHORT).show()
    }
}

fun launchSmsIntent(context: Context, phoneNumber: String, message: String) {
    val cleanNumber = phoneNumber.trim().replace(Regex("[^0-9+]"), "")
    val uri = Uri.parse("smsto:${Uri.encode(cleanNumber)}")
    val intent = Intent(Intent.ACTION_SENDTO, uri).apply {
        putExtra("sms_body", message)
    }
    try {
        context.startActivity(intent)
    } catch (_: Exception) {
        Toast.makeText(context, "No SMS app found on this device", Toast.LENGTH_SHORT).show()
    }
}

fun launchDialIntent(context: Context, phoneNumber: String) {
    val cleanNumber = phoneNumber.trim().replace(Regex("[^0-9+]"), "")
    val uri = Uri.parse("tel:${Uri.encode(cleanNumber)}")
    val intent = Intent(Intent.ACTION_DIAL, uri)
    try {
        context.startActivity(intent)
    } catch (_: Exception) {
        Toast.makeText(context, "No phone dialer found on this device", Toast.LENGTH_SHORT).show()
    }
}

@Composable
fun BrandHeaderRow(
    subtitle: String? = null,
    actions: @Composable () -> Unit = {}
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Image(
                painter = painterResource(id = R.drawable.img_ticha_logo),
                contentDescription = "Ticha Connect logo",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .border(
                        1.dp,
                        Brush.linearGradient(listOf(ElectricPurpleGlow, CyanPulse)),
                        RoundedCornerShape(10.dp)
                    )
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column {
                Text(
                    text = "TICHA CONNECT",
                    style = MaterialTheme.typography.titleLarge.copy(
                        brush = Brush.horizontalGradient(listOf(TextPrimary, CyanPulse))
                    )
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall.copy(color = TextSecondary)
                    )
                }
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            actions()
        }
    }
}
