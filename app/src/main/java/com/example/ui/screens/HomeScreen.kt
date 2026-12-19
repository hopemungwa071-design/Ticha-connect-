package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.Post
import com.example.data.PublicProfile
import com.example.data.ShowcaseContent
import com.example.ui.components.BrandHeaderRow
import com.example.ui.components.HashtagCaptionText
import com.example.ui.components.ReportAndBlockDialog
import com.example.ui.components.TichaAvatar
import com.example.ui.components.TichaMediaImage
import com.example.ui.components.formatCompactCount
import com.example.ui.components.formatRelativeTime
import com.example.ui.components.shareContentIntent
import com.example.ui.theme.CyanPulse
import com.example.ui.theme.ElectricPurple
import com.example.ui.theme.ElectricPurpleGlow
import com.example.ui.theme.HeartMagenta
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceElevated
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun HomeScreen(
    currentUserId: String,
    myProfile: PublicProfile?,
    posts: List<Post>,
    profiles: List<PublicProfile>,
    likedPostIds: Set<String>,
    bookmarkedPostIds: Set<String>,
    followingIds: Set<String>,
    unreadNotifications: Int,
    isAdmin: Boolean,
    onSearchClick: () -> Unit,
    onNotificationsClick: () -> Unit,
    onAdminClick: () -> Unit,
    onCreateClick: () -> Unit,
    onDiscoverClick: () -> Unit,
    onHashtagClick: (String) -> Unit,
    onLikeClick: (Post) -> Unit,
    onCommentClick: (Post) -> Unit,
    onShareClick: (Post) -> Unit,
    onBookmarkClick: (String) -> Unit,
    onFollowClick: (String, String) -> Unit,
    onDeletePost: (String) -> Unit,
    onReportPost: (Post, String, String) -> Unit,
    onBlockUser: (String, String) -> Unit
) {
    val context = LocalContext.current
    var reportTarget by remember { mutableStateOf<Post?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack)
    ) {
        BrandHeaderRow(
            subtitle = stringResource(R.string.brand_slogan),
            actions = {
                IconButton(
                    onClick = onSearchClick,
                    modifier = Modifier.testTag("home_search_button")
                ) {
                    Icon(Icons.Rounded.Search, contentDescription = stringResource(R.string.cd_search), tint = TextPrimary)
                }
                IconButton(
                    onClick = onNotificationsClick,
                    modifier = Modifier.testTag("home_notifications_button")
                ) {
                    BadgedBox(
                        badge = {
                            if (unreadNotifications > 0) {
                                Badge(containerColor = HeartMagenta) {
                                    Text(unreadNotifications.coerceAtMost(99).toString())
                                }
                            }
                        }
                    ) {
                        Icon(Icons.Rounded.Notifications, contentDescription = stringResource(R.string.cd_notifications), tint = TextPrimary)
                    }
                }
                if (isAdmin) {
                    IconButton(
                        onClick = onAdminClick,
                        modifier = Modifier.testTag("home_admin_button")
                    ) {
                        Icon(Icons.Rounded.AdminPanelSettings, contentDescription = stringResource(R.string.cd_admin_dashboard), tint = CyanPulse)
                    }
                }
            }
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Stories / Active Creators Strip
            item {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    item {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .width(68.dp)
                                .clickable { onCreateClick() }
                        ) {
                            Box(contentAlignment = Alignment.BottomEnd) {
                                TichaAvatar(
                                    avatarUrl = myProfile?.avatarUrl ?: "",
                                    displayName = myProfile?.displayName ?: "You",
                                    size = 60.dp,
                                    showGradientRing = false
                                )
                                Box(
                                    modifier = Modifier
                                        .size(22.dp)
                                        .clip(CircleShape)
                                        .background(Brush.linearGradient(listOf(ElectricPurple, CyanPulse))),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Rounded.Add, contentDescription = "Add story", tint = TextPrimary, modifier = Modifier.size(15.dp))
                                }
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text("Your Story", style = MaterialTheme.typography.labelSmall, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }

                    val storyPeers = ShowcaseContent.featuredReels.map {
                        Triple(it.authorName, it.authorAvatarUrl, true)
                    } + profiles.filter { it.userId != currentUserId }.take(8).map {
                        Triple(it.displayName, it.avatarUrl, false)
                    }
                    items(storyPeers) { (name, avatar, _) ->
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .width(68.dp)
                                .clickable { onDiscoverClick() }
                        ) {
                            TichaAvatar(
                                avatarUrl = avatar,
                                displayName = name,
                                size = 60.dp,
                                showGradientRing = true
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = name.substringBefore(" "),
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // Facebook-style Quick Composer Pill
            item {
                Surface(
                    onClick = onCreateClick,
                    color = ObsidianSurface,
                    border = BorderStroke(1.dp, ObsidianOutline),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .testTag("home_quick_post_card")
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TichaAvatar(
                            avatarUrl = myProfile?.avatarUrl ?: "",
                            displayName = myProfile?.displayName ?: "You",
                            size = 40.dp,
                            showGradientRing = false
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = "Share a photo, video, or thought...",
                            style = MaterialTheme.typography.bodyMedium.copy(color = TextSecondary),
                            modifier = Modifier.weight(1f)
                        )
                        Icon(
                            imageVector = Icons.Rounded.Videocam,
                            contentDescription = "Create video",
                            tint = ElectricPurpleGlow
                        )
                    }
                }
            }

            // Trending Hashtags Strip
            item {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(ShowcaseContent.trendingHashtags.take(6)) { tag ->
                        Surface(
                            onClick = { onHashtagClick(tag) },
                            color = ObsidianSurfaceElevated,
                            border = BorderStroke(1.dp, ElectricPurple.copy(alpha = 0.35f)),
                            shape = CircleShape
                        ) {
                            Text(
                                text = "#$tag",
                                style = MaterialTheme.typography.labelMedium.copy(color = CyanPulse),
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }

            // Feed Post Cards
            items(posts, key = { it.id }) { post ->
                val isLiked = post.id in likedPostIds
                val isSaved = post.id in bookmarkedPostIds
                val isFollowing = post.authorId in followingIds
                val isOwnPost = post.authorId == currentUserId
                FeedPostCard(
                    post = post,
                    isLiked = isLiked,
                    isSaved = isSaved,
                    isFollowing = isFollowing,
                    isOwnPost = isOwnPost,
                    onFollowClick = { onFollowClick(post.authorId, post.authorName) },
                    onLikeClick = { onLikeClick(post) },
                    onCommentClick = { onCommentClick(post) },
                    onShareClick = {
                        onShareClick(post)
                        shareContentIntent(context, "${post.authorName} on TICHA CONNECT", post.caption)
                    },
                    onBookmarkClick = { onBookmarkClick(post.id) },
                    onHashtagClick = onHashtagClick,
                    onWatchReelClick = onDiscoverClick,
                    onDeleteClick = { onDeletePost(post.id) },
                    onReportClick = { reportTarget = post }
                )
            }
        }
    }

    reportTarget?.let { target ->
        ReportAndBlockDialog(
            targetName = target.authorName,
            targetType = "post",
            onDismiss = { reportTarget = null },
            onSubmitReport = { reason, details ->
                onReportPost(target, reason, details)
            },
            onBlockUser = if (target.authorId != currentUserId) {
                { onBlockUser(target.authorId, target.authorName) }
            } else null
        )
    }
}

@Composable
private fun FeedPostCard(
    post: Post,
    isLiked: Boolean,
    isSaved: Boolean,
    isFollowing: Boolean,
    isOwnPost: Boolean,
    onFollowClick: () -> Unit,
    onLikeClick: () -> Unit,
    onCommentClick: () -> Unit,
    onShareClick: () -> Unit,
    onBookmarkClick: () -> Unit,
    onHashtagClick: (String) -> Unit,
    onWatchReelClick: () -> Unit,
    onDeleteClick: () -> Unit,
    onReportClick: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }

    Card(
        colors = CardDefaults.cardColors(containerColor = ObsidianSurface),
        border = BorderStroke(1.dp, ObsidianOutline.copy(alpha = 0.7f)),
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp)
    ) {
        Column(modifier = Modifier.padding(vertical = 12.dp)) {
            // Post Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TichaAvatar(
                    avatarUrl = post.authorAvatarUrl,
                    displayName = post.authorName,
                    size = 42.dp
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = post.authorName,
                            style = MaterialTheme.typography.titleSmall.copy(color = TextPrimary),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (post.id.startsWith(ShowcaseContent.FEATURED_PREFIX)) {
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(
                                imageVector = Icons.Rounded.Verified,
                                contentDescription = "Verified creator",
                                tint = CyanPulse,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                    Text(
                        text = "@${post.authorHandle} • ${formatRelativeTime(post.createdAt)}",
                        style = MaterialTheme.typography.labelSmall.copy(color = TextSecondary)
                    )
                }

                if (!isOwnPost) {
                    Surface(
                        onClick = onFollowClick,
                        color = if (isFollowing) ObsidianSurfaceElevated else ElectricPurple.copy(alpha = 0.2f),
                        border = BorderStroke(1.dp, if (isFollowing) ObsidianOutline else ElectricPurple),
                        shape = CircleShape
                    ) {
                        Text(
                            text = if (isFollowing) "Following" else "Follow",
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = if (isFollowing) TextSecondary else TextPrimary,
                                fontWeight = FontWeight.SemiBold
                            ),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }

                Box {
                    IconButton(onClick = { menuExpanded = true }) {
                        Icon(
                            imageVector = Icons.Rounded.MoreVert,
                            contentDescription = stringResource(R.string.cd_more_options),
                            tint = TextSecondary
                        )
                    }
                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false },
                        containerColor = ObsidianSurfaceElevated
                    ) {
                        if (isOwnPost) {
                            DropdownMenuItem(
                                text = { Text("Delete post", color = HeartMagenta) },
                                leadingIcon = { Icon(Icons.Rounded.Delete, null, tint = HeartMagenta) },
                                onClick = {
                                    menuExpanded = false
                                    onDeleteClick()
                                }
                            )
                        } else {
                            DropdownMenuItem(
                                text = { Text("Report or block", color = TextPrimary) },
                                leadingIcon = { Icon(Icons.Rounded.MoreVert, null, tint = HeartMagenta) },
                                onClick = {
                                    menuExpanded = false
                                    onReportClick()
                                }
                            )
                        }
                    }
                }
            }

            if (post.caption.isNotBlank()) {
                Spacer(modifier = Modifier.height(10.dp))
                HashtagCaptionText(
                    caption = post.caption,
                    onHashtagClick = onHashtagClick,
                    modifier = Modifier.padding(horizontal = 14.dp)
                )
            }

            if (post.mediaUrl.isNotBlank()) {
                Spacer(modifier = Modifier.height(10.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(260.dp)
                        .clickable { if (post.mediaType == "video") onWatchReelClick() }
                ) {
                    TichaMediaImage(
                        mediaUrl = post.mediaUrl,
                        contentDescription = post.caption.take(40),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    if (post.mediaType == "video") {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color.Black.copy(alpha = 0.22f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(CircleShape)
                                    .background(ObsidianBlack.copy(alpha = 0.65f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PlayArrow,
                                    contentDescription = "Watch video",
                                    tint = TextPrimary,
                                    modifier = Modifier.size(34.dp)
                                )
                            }
                        }
                        Surface(
                            color = ObsidianBlack.copy(alpha = 0.72f),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(10.dp)
                        ) {
                            Text(
                                text = "REEL",
                                style = MaterialTheme.typography.labelSmall.copy(color = CyanPulse, fontWeight = FontWeight.Bold),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            // Engagement Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clickable { onLikeClick() }
                        .padding(horizontal = 8.dp, vertical = 10.dp)
                ) {
                    Icon(
                        imageVector = if (isLiked) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
                        contentDescription = stringResource(R.string.cd_like),
                        tint = if (isLiked) HeartMagenta else TextSecondary,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = formatCompactCount(post.likesCount + if (isLiked) 1L else 0L),
                        style = MaterialTheme.typography.labelMedium.copy(color = if (isLiked) HeartMagenta else TextSecondary)
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clickable { onCommentClick() }
                        .padding(horizontal = 8.dp, vertical = 10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.ChatBubbleOutline,
                        contentDescription = stringResource(R.string.cd_comment),
                        tint = TextSecondary,
                        modifier = Modifier.size(21.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = formatCompactCount(post.commentsCount),
                        style = MaterialTheme.typography.labelMedium.copy(color = TextSecondary)
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clickable { onShareClick() }
                        .padding(horizontal = 8.dp, vertical = 10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Share,
                        contentDescription = stringResource(R.string.cd_share),
                        tint = TextSecondary,
                        modifier = Modifier.size(21.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = formatCompactCount(post.sharesCount),
                        style = MaterialTheme.typography.labelMedium.copy(color = TextSecondary)
                    )
                }

                Spacer(modifier = Modifier.weight(1f))

                IconButton(onClick = onBookmarkClick) {
                    Icon(
                        imageVector = if (isSaved) Icons.Rounded.Bookmark else Icons.Outlined.BookmarkBorder,
                        contentDescription = stringResource(R.string.cd_bookmark),
                        tint = if (isSaved) ElectricPurpleGlow else TextSecondary
                    )
                }
            }
        }
    }
}
