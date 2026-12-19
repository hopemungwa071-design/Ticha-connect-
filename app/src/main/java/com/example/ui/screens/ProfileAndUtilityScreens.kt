package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Tag
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AppNotification
import com.example.data.BlockedUser
import com.example.data.ModerationReport
import com.example.data.Post
import com.example.data.PublicProfile
import com.example.data.ShowcaseContent
import com.example.ui.components.TichaAvatar
import com.example.ui.components.TichaMediaImage
import com.example.ui.components.formatCompactCount
import com.example.ui.components.formatRelativeTime
import com.example.ui.theme.CobaltBlue
import com.example.ui.theme.CyanPulse
import com.example.ui.theme.ElectricPurple
import com.example.ui.theme.ElectricPurpleGlow
import com.example.ui.theme.EmeraldOnline
import com.example.ui.theme.HeartMagenta
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceElevated
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun ProfileScreen(
    currentUserId: String,
    profile: PublicProfile?,
    allPosts: List<Post>,
    bookmarkedIds: Set<String>,
    blockedUsers: List<BlockedUser>,
    isAdmin: Boolean,
    onUpdateProfile: (String, String, String, String, String?) -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenAdmin: () -> Unit,
    onUnblockUser: (String) -> Unit,
    onOpenDiscover: () -> Unit,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    var selectedTab by remember { mutableStateOf("Posts") }
    var showEditDialog by remember { mutableStateOf(false) }
    var showBlockedDialog by remember { mutableStateOf(false) }
    var pendingAvatarUrl by remember(profile?.avatarUrl) { mutableStateOf(profile?.avatarUrl ?: "") }

    val avatarPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            } catch (_: Exception) {
            }
            pendingAvatarUrl = uri.toString()
            onUpdateProfile(
                profile?.displayName ?: "Creator",
                profile?.handle ?: "creator",
                profile?.bio ?: "",
                uri.toString(),
                null
            )
        }
    }

    val myPosts = remember(allPosts, currentUserId) { allPosts.filter { it.authorId == currentUserId } }
    val myVideos = remember(myPosts) { myPosts.filter { it.mediaType == "video" || it.feedType == "reel" } }
    val savedPosts = remember(allPosts, bookmarkedIds) { allPosts.filter { it.id in bookmarkedIds } }
    val displayed = when (selectedTab) {
        "Videos" -> myVideos
        "Saved" -> savedPosts
        else -> myPosts
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "@${profile?.handle ?: "creator"}",
                style = MaterialTheme.typography.titleLarge.copy(color = TextPrimary)
            )
            Row {
                IconButton(onClick = onOpenNotifications) {
                    Icon(Icons.Rounded.Notifications, contentDescription = "Notifications", tint = TextPrimary)
                }
                if (isAdmin) {
                    IconButton(onClick = onOpenAdmin, modifier = Modifier.testTag("profile_admin_button")) {
                        Icon(Icons.Rounded.AdminPanelSettings, contentDescription = "Admin Dashboard", tint = CyanPulse)
                    }
                }
                IconButton(onClick = onSignOut, modifier = Modifier.testTag("sign_out_button")) {
                    Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = stringResource(R.string.sign_out), tint = HeartMagenta)
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(contentAlignment = Alignment.BottomEnd) {
                TichaAvatar(
                    avatarUrl = pendingAvatarUrl,
                    displayName = profile?.displayName ?: "Ticha Creator",
                    size = 92.dp,
                    showGradientRing = true,
                    onClick = {
                        avatarPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    }
                )
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(Brush.linearGradient(listOf(ElectricPurple, CyanPulse)))
                        .clickable {
                            avatarPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.Edit, contentDescription = "Change avatar", tint = TextPrimary, modifier = Modifier.size(16.dp))
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = profile?.displayName ?: "Ticha Creator",
                style = MaterialTheme.typography.headlineSmall.copy(color = TextPrimary)
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = profile?.bio?.ifBlank { "Connect • Share • Discover" } ?: "Connect • Share • Discover",
                style = MaterialTheme.typography.bodySmall.copy(color = TextSecondary)
            )

            Spacer(modifier = Modifier.height(16.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                ProfileStat("Posts", formatCompactCount(myPosts.size.toLong()))
                ProfileStat("Followers", formatCompactCount(profile?.followersCount ?: 0L))
                ProfileStat("Following", formatCompactCount(profile?.followingCount ?: 0L))
                ProfileStat("Saved", formatCompactCount(savedPosts.size.toLong()))
            }

            Spacer(modifier = Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = { showEditDialog = true },
                    border = BorderStroke(1.dp, ElectricPurpleGlow),
                    modifier = Modifier.weight(1f).height(44.dp)
                ) {
                    Icon(Icons.Rounded.Edit, null, tint = ElectricPurpleGlow, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Edit Profile", color = TextPrimary)
                }
                OutlinedButton(
                    onClick = { showBlockedDialog = true },
                    border = BorderStroke(1.dp, ObsidianOutline),
                    modifier = Modifier.weight(1f).height(44.dp)
                ) {
                    Icon(Icons.Rounded.Block, null, tint = TextSecondary, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Blocked (${blockedUsers.size})", color = TextSecondary)
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("Posts", "Videos", "Saved").forEach { tab ->
                    val selected = selectedTab == tab
                    Surface(
                        onClick = { selectedTab = tab },
                        color = if (selected) ElectricPurple.copy(alpha = 0.25f) else ObsidianSurface,
                        border = BorderStroke(1.dp, if (selected) ElectricPurpleGlow else ObsidianOutline),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier.padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(tab, color = if (selected) TextPrimary else TextSecondary, style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        if (displayed.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "No $selectedTab yet.",
                    style = MaterialTheme.typography.bodyMedium.copy(color = TextSecondary)
                )
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(12.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(displayed, key = { it.id }) { post ->
                    Box(
                        modifier = Modifier
                            .aspectRatio(0.8f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(ObsidianSurfaceElevated)
                            .clickable { onOpenDiscover() }
                    ) {
                        TichaMediaImage(
                            mediaUrl = post.mediaUrl,
                            contentDescription = post.caption.take(30),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
            }
        }
    }

    if (showEditDialog) {
        var name by remember { mutableStateOf(profile?.displayName ?: "") }
        var handle by remember { mutableStateOf(profile?.handle ?: "") }
        var bio by remember { mutableStateOf(profile?.bio ?: "") }
        var phone by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showEditDialog = false },
            containerColor = ObsidianSurfaceElevated,
            title = { Text("Edit Profile", color = TextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it.take(60) }, label = { Text("Display name") }, singleLine = true)
                    OutlinedTextField(value = handle, onValueChange = { handle = it.take(30) }, label = { Text("Handle") }, singleLine = true)
                    OutlinedTextField(value = bio, onValueChange = { bio = it.take(200) }, label = { Text("Bio") }, maxLines = 3)
                    OutlinedTextField(value = phone, onValueChange = { phone = it.take(24) }, label = { Text("Phone (optional for SMS/Calls)") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateProfile(name, handle, bio, pendingAvatarUrl, phone.ifBlank { null })
                        showEditDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricPurple)
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showEditDialog = false }) { Text("Cancel", color = TextSecondary) }
            }
        )
    }

    if (showBlockedDialog) {
        AlertDialog(
            onDismissRequest = { showBlockedDialog = false },
            containerColor = ObsidianSurfaceElevated,
            title = { Text("Blocked Users", color = TextPrimary) },
            text = {
                if (blockedUsers.isEmpty()) {
                    Text("You haven't blocked anyone.", color = TextSecondary)
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        blockedUsers.forEach { blocked ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(blocked.blockedName, color = TextPrimary)
                                TextButton(onClick = { onUnblockUser(blocked.blockedUserId) }) {
                                    Text("Unblock", color = CyanPulse)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showBlockedDialog = false }) { Text("Done", color = TextPrimary) }
            }
        )
    }
}

@Composable
private fun ProfileStat(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleLarge.copy(color = TextPrimary))
        Text(label, style = MaterialTheme.typography.labelSmall.copy(color = TextSecondary))
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SearchScreen(
    profiles: List<PublicProfile>,
    posts: List<Post>,
    onBack: () -> Unit,
    onSelectHashtag: (String) -> Unit,
    onStartChatWith: (PublicProfile) -> Unit
) {
    BackHandler { onBack() }
    var query by remember { mutableStateOf("") }

    val matchingUsers = remember(query, profiles) {
        if (query.isBlank()) profiles.take(6)
        else profiles.filter {
            it.displayName.contains(query, true) || it.handle.contains(query, true)
        }
    }
    val matchingPosts = remember(query, posts) {
        if (query.isBlank()) posts.take(8)
        else posts.filter {
            it.caption.contains(query, true) ||
                it.authorName.contains(query, true) ||
                it.hashtags.any { t -> t.contains(query.removePrefix("#"), true) }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack)
            .padding(top = 8.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.cd_back), tint = TextPrimary)
            }
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search users, videos, #hashtags...", color = TextSecondary) },
                leadingIcon = { Icon(Icons.Rounded.Search, null, tint = CyanPulse) },
                trailingIcon = {
                    if (query.isNotBlank()) {
                        IconButton(onClick = { query = "" }) {
                            Icon(Icons.Rounded.Close, "Clear", tint = TextSecondary)
                        }
                    }
                },
                singleLine = true,
                shape = CircleShape,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = ElectricPurple,
                    unfocusedBorderColor = ObsidianOutline,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary
                ),
                modifier = Modifier.weight(1f).padding(end = 8.dp).testTag("search_input_field")
            )
        }

        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Text("Trending Hashtags", style = MaterialTheme.typography.titleSmall.copy(color = CyanPulse))
                Spacer(modifier = Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ShowcaseContent.trendingHashtags.forEach { tag ->
                        Surface(
                            onClick = { onSelectHashtag(tag) },
                            color = ObsidianSurfaceElevated,
                            border = BorderStroke(1.dp, ElectricPurple.copy(alpha = 0.4f)),
                            shape = CircleShape
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.Tag, null, tint = CyanPulse, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(tag, color = TextPrimary, style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
            }

            if (matchingUsers.isNotEmpty()) {
                item {
                    Text("Creators", style = MaterialTheme.typography.titleSmall.copy(color = TextSecondary))
                }
                items(matchingUsers, key = { it.id }) { peer ->
                    Surface(
                        color = ObsidianSurface,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TichaAvatar(peer.avatarUrl, peer.displayName, size = 42.dp)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(peer.displayName, color = TextPrimary, style = MaterialTheme.typography.titleSmall)
                                Text("@${peer.handle}", color = TextSecondary, style = MaterialTheme.typography.labelSmall)
                            }
                            IconButton(onClick = { onStartChatWith(peer) }) {
                                Icon(Icons.Rounded.Forum, "Message creator", tint = CyanPulse)
                            }
                        }
                    }
                }
            }

            item {
                Text("Videos & Posts", style = MaterialTheme.typography.titleSmall.copy(color = TextSecondary))
            }
            items(matchingPosts, key = { it.id }) { post ->
                Surface(
                    onClick = {
                        val firstTag = post.hashtags.firstOrNull()
                        if (firstTag != null) onSelectHashtag(firstTag) else onBack()
                    },
                    color = ObsidianSurface,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TichaMediaImage(
                            mediaUrl = post.mediaUrl,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.size(56.dp).clip(RoundedCornerShape(10.dp))
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(post.authorName, color = CyanPulse, style = MaterialTheme.typography.labelMedium)
                            Text(post.caption, color = TextPrimary, style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun NotificationsScreen(
    notifications: List<AppNotification>,
    onBack: () -> Unit,
    onMarkRead: (String) -> Unit
) {
    BackHandler { onBack() }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.cd_back), tint = TextPrimary)
            }
            Text("Notifications", style = MaterialTheme.typography.titleLarge.copy(color = TextPrimary))
        }

        if (notifications.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("All caught up! New likes, comments, calls, and messages appear here.", color = TextSecondary, style = MaterialTheme.typography.bodyMedium)
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(notifications, key = { it.id }) { notif ->
                    val icon = when (notif.type) {
                        "like" -> Icons.Rounded.Favorite
                        "follow" -> Icons.Rounded.PersonAdd
                        "call" -> Icons.Rounded.Call
                        "message" -> Icons.Rounded.Forum
                        else -> Icons.Rounded.Notifications
                    }
                    Surface(
                        onClick = { if (!notif.read) onMarkRead(notif.id) },
                        color = if (notif.read) ObsidianSurface else ElectricPurple.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, if (notif.read) ObsidianOutline else ElectricPurpleGlow.copy(alpha = 0.5f)),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(icon, null, tint = if (notif.type == "like") HeartMagenta else CyanPulse)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(notif.message, color = TextPrimary, style = MaterialTheme.typography.bodyMedium)
                                Text(formatRelativeTime(notif.createdAt), color = TextSecondary, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AdminDashboardScreen(
    postsCount: Int,
    profilesCount: Int,
    reports: List<ModerationReport>,
    onBack: () -> Unit,
    onResolveReport: (String, String) -> Unit,
    onRemovePost: (String) -> Unit
) {
    BackHandler { onBack() }
    val openCount = reports.count { it.status == "open" }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.cd_back), tint = TextPrimary)
            }
            Icon(Icons.Rounded.AdminPanelSettings, null, tint = CyanPulse)
            Spacer(modifier = Modifier.width(8.dp))
            Text("Admin Dashboard", style = MaterialTheme.typography.titleLarge.copy(color = TextPrimary))
        }

        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    AdminMetricCard("Users", profilesCount.toString(), CyanPulse, Modifier.weight(1f))
                    AdminMetricCard("Posts", postsCount.toString(), ElectricPurpleGlow, Modifier.weight(1f))
                    AdminMetricCard("Open Flags", openCount.toString(), HeartMagenta, Modifier.weight(1f))
                }
            }

            item {
                Text("Moderation Reports", style = MaterialTheme.typography.titleMedium.copy(color = TextPrimary))
            }

            if (reports.isEmpty()) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = ObsidianSurface),
                        border = BorderStroke(1.dp, ObsidianOutline)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(20.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.CheckCircle, null, tint = EmeraldOnline)
                            Spacer(modifier = Modifier.width(12.dp))
                            Text("No reports in the queue. Community is healthy!", color = TextSecondary)
                        }
                    }
                }
            } else {
                items(reports, key = { it.id }) { report ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = ObsidianSurface),
                        border = BorderStroke(1.dp, if (report.status == "open") HeartMagenta.copy(alpha = 0.5f) else ObsidianOutline),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Flag, null, tint = HeartMagenta, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("${report.targetType.uppercase()} • ${report.reason}", color = TextPrimary, style = MaterialTheme.typography.titleSmall)
                                Spacer(modifier = Modifier.weight(1f))
                                Text(report.status.uppercase(), color = if (report.status == "open") HeartMagenta else EmeraldOnline, style = MaterialTheme.typography.labelSmall)
                            }
                            if (report.details.isNotBlank()) {
                                Text(report.details, color = TextSecondary, style = MaterialTheme.typography.bodySmall)
                            }
                            Text("Target ID: ${report.targetId}", color = TextSecondary, style = MaterialTheme.typography.labelSmall)
                            if (report.status == "open") {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    if (report.targetType == "post") {
                                        Button(
                                            onClick = {
                                                onRemovePost(report.targetId)
                                                onResolveReport(report.id, "resolved")
                                            },
                                            colors = ButtonDefaults.buttonColors(containerColor = HeartMagenta)
                                        ) {
                                            Icon(Icons.Rounded.Delete, null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Remove")
                                        }
                                    }
                                    OutlinedButton(onClick = { onResolveReport(report.id, "resolved") }) {
                                        Text("Resolve", color = EmeraldOnline)
                                    }
                                    TextButton(onClick = { onResolveReport(report.id, "dismissed") }) {
                                        Text("Dismiss", color = TextSecondary)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminMetricCard(label: String, value: String, accent: androidx.compose.ui.graphics.Color, modifier: Modifier = Modifier) {
    Card(
        colors = CardDefaults.cardColors(containerColor = ObsidianSurface),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
        shape = RoundedCornerShape(16.dp),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(value, style = MaterialTheme.typography.headlineMedium.copy(color = accent))
            Text(label, style = MaterialTheme.typography.labelSmall.copy(color = TextSecondary))
        }
    }
}
