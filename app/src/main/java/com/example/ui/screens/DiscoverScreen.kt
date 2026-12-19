package com.example.ui.screens

import android.net.Uri
import android.widget.VideoView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Tag
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.R
import com.example.data.Post
import com.example.data.PostComment
import com.example.data.ShowcaseContent
import com.example.ui.components.HashtagCaptionText
import com.example.ui.components.ReportAndBlockDialog
import com.example.ui.components.TichaAvatar
import com.example.ui.components.TichaMediaImage
import com.example.ui.components.formatCompactCount
import com.example.ui.components.formatRelativeTime
import com.example.ui.components.resolveDrawableRes
import com.example.ui.components.shareContentIntent
import com.example.ui.theme.CyanPulse
import com.example.ui.theme.ElectricPurple
import com.example.ui.theme.ElectricPurpleGlow
import com.example.ui.theme.HeartMagenta
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.ObsidianSurfaceElevated
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.delay

/**
 * TikTok-style full-screen vertical short-video scrolling screen for the Discover tab.
 * Supports vertical swipe navigation, playable VideoView streams for user videos,
 * kinetic reel preview for showcase reels, double-tap heart bursts, like/comment/share
 * overlays, and live clickable hashtag filtering.
 */
@Composable
fun DiscoverScreen(
    currentUserId: String,
    reels: List<Post>,
    selectedHashtag: String?,
    likedPostIds: Set<String>,
    bookmarkedPostIds: Set<String>,
    followingIds: Set<String>,
    onSelectHashtag: (String?) -> Unit,
    onSearchClick: () -> Unit,
    onLikeClick: (Post) -> Unit,
    onDoubleTapLike: (Post) -> Unit,
    onCommentClick: (Post) -> Unit,
    onShareClick: (Post) -> Unit,
    onBookmarkClick: (String) -> Unit,
    onFollowClick: (String, String) -> Unit,
    onReportPost: (Post, String, String) -> Unit,
    onBlockUser: (String, String) -> Unit
) {
    val context = LocalContext.current
    var feedTab by remember { mutableStateOf("For You") }
    var isMuted by remember { mutableStateOf(false) }
    var reportTarget by remember { mutableStateOf<Post?>(null) }

    val filteredReels = remember(reels, feedTab, selectedHashtag, followingIds) {
        val byTab = when (feedTab) {
            "Following" -> reels.filter { it.authorId in followingIds }.ifEmpty { reels }
            "Trending" -> reels.sortedByDescending { it.likesCount + it.sharesCount }
            else -> reels
        }
        if (selectedHashtag.isNullOrBlank()) {
            byTab
        } else {
            val tag = selectedHashtag.lowercase()
            byTab.filter { post ->
                post.hashtags.any { it.equals(tag, ignoreCase = true) } ||
                    post.caption.contains("#$tag", ignoreCase = true)
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack)
    ) {
        if (filteredReels.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = Icons.Rounded.Tag,
                    contentDescription = null,
                    tint = ElectricPurpleGlow,
                    modifier = Modifier.size(56.dp)
                )
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = "No reels found for #$selectedHashtag",
                    style = MaterialTheme.typography.titleLarge.copy(color = TextPrimary)
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Try another trending hashtag or clear the filter to explore all short videos.",
                    style = MaterialTheme.typography.bodyMedium.copy(color = TextSecondary)
                )
                Spacer(modifier = Modifier.height(20.dp))
                Surface(
                    onClick = { onSelectHashtag(null) },
                    color = ElectricPurple,
                    shape = CircleShape
                ) {
                    Text(
                        text = "Show All Reels",
                        style = MaterialTheme.typography.labelLarge.copy(color = TextPrimary),
                        modifier = Modifier.padding(horizontal = 22.dp, vertical = 12.dp)
                    )
                }
            }
        } else {
            val pagerState = rememberPagerState(
                initialPage = 0,
                pageCount = { filteredReels.size }
            )

            VerticalPager(
                state = pagerState,
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("discover_vertical_pager"),
                beyondViewportPageCount = 1
            ) { pageIndex ->
                val reel = filteredReels[pageIndex]
                val isCurrentPage = pagerState.currentPage == pageIndex
                ShortVideoPage(
                    reel = reel,
                    isActive = isCurrentPage,
                    isMuted = isMuted,
                    isOwnPost = reel.authorId == currentUserId,
                    isLiked = reel.id in likedPostIds,
                    isSaved = reel.id in bookmarkedPostIds,
                    isFollowing = reel.authorId in followingIds,
                    onToggleMute = { isMuted = !isMuted },
                    onLikeClick = { onLikeClick(reel) },
                    onDoubleTapLike = { onDoubleTapLike(reel) },
                    onCommentClick = { onCommentClick(reel) },
                    onShareClick = {
                        onShareClick(reel)
                        shareContentIntent(context, "${reel.authorName} • TICHA CONNECT Reel", reel.caption)
                    },
                    onBookmarkClick = { onBookmarkClick(reel.id) },
                    onFollowClick = { onFollowClick(reel.authorId, reel.authorName) },
                    onHashtagClick = { tag -> onSelectHashtag(tag) },
                    onMoreClick = { reportTarget = reel }
                )
            }
        }

        // Top Floating Overlay: Tabs + Search + Hashtag Filter Bar
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .background(
                    Brush.verticalGradient(
                        listOf(
                            ObsidianBlack.copy(alpha = 0.85f),
                            ObsidianBlack.copy(alpha = 0.35f),
                            Color.Transparent
                        )
                    )
                )
                .padding(top = 8.dp, bottom = 10.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier.padding(start = 6.dp)
                ) {
                    listOf("Following", "For You", "Trending").forEach { tab ->
                        val selected = feedTab == tab
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .clickable { feedTab = tab }
                                .padding(vertical = 8.dp)
                                .testTag("discover_tab_${tab.lowercase().replace(" ", "_")}")
                        ) {
                            Text(
                                text = tab,
                                style = MaterialTheme.typography.titleSmall.copy(
                                    color = if (selected) TextPrimary else TextSecondary.copy(alpha = 0.8f),
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    fontSize = if (selected) 16.sp else 14.sp
                                )
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Box(
                                modifier = Modifier
                                    .width(if (selected) 26.dp else 0.dp)
                                    .height(3.dp)
                                    .clip(CircleShape)
                                    .background(
                                        Brush.horizontalGradient(listOf(ElectricPurpleGlow, CyanPulse))
                                    )
                            )
                        }
                    }
                }

                IconButton(
                    onClick = onSearchClick,
                    modifier = Modifier.testTag("discover_search_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = stringResource(R.string.cd_search),
                        tint = TextPrimary
                    )
                }
            }

            // Hashtag Chips Row
            LazyRow(
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (!selectedHashtag.isNullOrBlank()) {
                    item {
                        Surface(
                            onClick = { onSelectHashtag(null) },
                            color = ElectricPurple,
                            shape = CircleShape,
                            modifier = Modifier.testTag("clear_hashtag_chip")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "#$selectedHashtag",
                                    style = MaterialTheme.typography.labelMedium.copy(color = TextPrimary, fontWeight = FontWeight.Bold)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Icon(Icons.Rounded.Close, contentDescription = "Clear hashtag", tint = TextPrimary, modifier = Modifier.size(14.dp))
                            }
                        }
                    }
                }
                items(ShowcaseContent.trendingHashtags.filter { it != selectedHashtag }) { tag ->
                    Surface(
                        onClick = { onSelectHashtag(tag) },
                        color = ObsidianBlack.copy(alpha = 0.55f),
                        border = BorderStroke(1.dp, TextPrimary.copy(alpha = 0.25f)),
                        shape = CircleShape
                    ) {
                        Text(
                            text = "#$tag",
                            style = MaterialTheme.typography.labelSmall.copy(color = CyanPulse),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }
    }

    reportTarget?.let { target ->
        ReportAndBlockDialog(
            targetName = target.authorName,
            targetType = "short video",
            onDismiss = { reportTarget = null },
            onSubmitReport = { reason, details -> onReportPost(target, reason, details) },
            onBlockUser = if (target.authorId != currentUserId) {
                { onBlockUser(target.authorId, target.authorName) }
            } else null
        )
    }
}

@Composable
private fun ShortVideoPage(
    reel: Post,
    isActive: Boolean,
    isMuted: Boolean,
    isOwnPost: Boolean,
    isLiked: Boolean,
    isSaved: Boolean,
    isFollowing: Boolean,
    onToggleMute: () -> Unit,
    onLikeClick: () -> Unit,
    onDoubleTapLike: () -> Unit,
    onCommentClick: () -> Unit,
    onShareClick: () -> Unit,
    onBookmarkClick: () -> Unit,
    onFollowClick: () -> Unit,
    onHashtagClick: (String) -> Unit,
    onMoreClick: () -> Unit
) {
    var isPlaying by remember(reel.id) { mutableStateOf(true) }
    var showHeartBurst by remember { mutableStateOf(false) }
    var simulatedProgress by remember(reel.id) { mutableFloatStateOf(0f) }

    val isExternalVideoUri = reel.mediaType == "video" &&
        reel.mediaUrl.isNotBlank() &&
        resolveDrawableRes(reel.mediaUrl) == null

    LaunchedEffect(showHeartBurst) {
        if (showHeartBurst) {
            delay(750L)
            showHeartBurst = false
        }
    }

    LaunchedEffect(isActive, isPlaying) {
        if (isActive && isPlaying) {
            while (true) {
                delay(120L)
                simulatedProgress = (simulatedProgress + 0.008f) % 1f
            }
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "reel_motion")
    val kenBurnsScale by infiniteTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 6500, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "ken_burns_scale"
    )
    val discRotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 5000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "disc_rotation"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack)
            .pointerInput(reel.id) {
                detectTapGestures(
                    onTap = { isPlaying = !isPlaying },
                    onDoubleTap = {
                        showHeartBurst = true
                        onDoubleTapLike()
                    }
                )
            }
    ) {
        // Real VideoView playback for content:// or https:// video streams
        if (isExternalVideoUri && isActive) {
            RealVideoPlayerLayer(
                videoUri = reel.mediaUrl,
                isPlaying = isPlaying,
                isMuted = isMuted,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            // Smooth kinetic artwork preview for showcase/photo reels
            TichaMediaImage(
                mediaUrl = reel.mediaUrl,
                contentDescription = reel.caption.take(40),
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .scale(if (isActive && isPlaying) kenBurnsScale else 1f)
            )
        }

        // Cinematic bottom & right scrims so overlays pop sharply
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to Color.Transparent,
                        0.55f to Color.Transparent,
                        0.82f to ObsidianBlack.copy(alpha = 0.65f),
                        1.0f to ObsidianBlack.copy(alpha = 0.94f)
                    )
                )
        )

        // Pause indicator overlay
        AnimatedVisibility(
            visible = !isPlaying,
            enter = fadeIn() + scaleIn(),
            exit = fadeOut() + scaleOut(),
            modifier = Modifier.align(Alignment.Center)
        ) {
            Box(
                modifier = Modifier
                    .size(76.dp)
                    .clip(CircleShape)
                    .background(ObsidianBlack.copy(alpha = 0.55f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = "Paused",
                    tint = TextPrimary,
                    modifier = Modifier.size(46.dp)
                )
            }
        }

        // Double-Tap Heart Burst Spring Animation
        AnimatedVisibility(
            visible = showHeartBurst,
            enter = scaleIn(animationSpec = spring(dampingRatio = 0.45f, stiffness = 420f)) + fadeIn(),
            exit = fadeOut(tween(300)) + scaleOut(),
            modifier = Modifier.align(Alignment.Center)
        ) {
            Icon(
                imageVector = Icons.Rounded.Favorite,
                contentDescription = null,
                tint = HeartMagenta,
                modifier = Modifier.size(116.dp)
            )
        }

        // Right-side Action Stack
        Column(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 12.dp, bottom = 36.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Creator Avatar + Follow Badge
            Box(contentAlignment = Alignment.BottomCenter) {
                TichaAvatar(
                    avatarUrl = reel.authorAvatarUrl,
                    displayName = reel.authorName,
                    size = 50.dp,
                    showGradientRing = true
                )
                if (!isOwnPost && !isFollowing) {
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(Brush.linearGradient(listOf(ElectricPurple, CyanPulse)))
                            .clickable { onFollowClick() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = "Follow creator",
                            tint = TextPrimary,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            }

            ReelOverlayAction(
                icon = if (isLiked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                count = formatCompactCount(reel.likesCount + if (isLiked) 1L else 0L),
                tint = if (isLiked) HeartMagenta else TextPrimary,
                contentDescription = stringResource(R.string.cd_like),
                testTag = "reel_like_button",
                onClick = onLikeClick
            )

            ReelOverlayAction(
                icon = Icons.Rounded.ChatBubble,
                count = formatCompactCount(reel.commentsCount),
                tint = TextPrimary,
                contentDescription = stringResource(R.string.cd_comment),
                testTag = "reel_comment_button",
                onClick = onCommentClick
            )

            ReelOverlayAction(
                icon = if (isSaved) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                count = if (isSaved) "Saved" else "Save",
                tint = if (isSaved) ElectricPurpleGlow else TextPrimary,
                contentDescription = stringResource(R.string.cd_bookmark),
                testTag = "reel_bookmark_button",
                onClick = onBookmarkClick
            )

            ReelOverlayAction(
                icon = Icons.Rounded.Share,
                count = formatCompactCount(reel.sharesCount),
                tint = TextPrimary,
                contentDescription = stringResource(R.string.cd_share),
                testTag = "reel_share_button",
                onClick = onShareClick
            )

            IconButton(onClick = onMoreClick) {
                Icon(
                    imageVector = Icons.Rounded.MoreHoriz,
                    contentDescription = stringResource(R.string.cd_more_options),
                    tint = TextPrimary
                )
            }

            // Spinning Vinyl / Audio Disc
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .rotate(if (isActive && isPlaying) discRotation else 0f)
                    .clip(CircleShape)
                    .background(Brush.sweepGradient(listOf(ElectricPurple, ObsidianBlack, CyanPulse, ObsidianBlack)))
                    .border(2.dp, TextPrimary.copy(alpha = 0.6f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.MusicNote,
                    contentDescription = null,
                    tint = TextPrimary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        // Bottom Left Caption, Handle & Audio Info
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth(0.78f)
                .padding(start = 16.dp, bottom = 28.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "@${reel.authorHandle}",
                    style = MaterialTheme.typography.titleMedium.copy(
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold
                    )
                )
                if (!isOwnPost) {
                    Spacer(modifier = Modifier.width(10.dp))
                    Surface(
                        onClick = onFollowClick,
                        color = if (isFollowing) Color.White.copy(alpha = 0.16f) else ElectricPurple,
                        shape = CircleShape
                    ) {
                        Text(
                            text = if (isFollowing) "Following" else "Follow",
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = TextPrimary,
                                fontWeight = FontWeight.SemiBold
                            ),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            HashtagCaptionText(
                caption = reel.caption,
                onHashtagClick = onHashtagClick,
                maxLines = 3,
                textColor = TextPrimary
            )

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    color = ObsidianBlack.copy(alpha = 0.5f),
                    shape = CircleShape
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.GraphicEq,
                            contentDescription = null,
                            tint = CyanPulse,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = reel.audioTitle.ifBlank { "Original Sound • Ticha Connect" },
                            style = MaterialTheme.typography.labelSmall.copy(color = TextPrimary),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                IconButton(onClick = onToggleMute) {
                    Icon(
                        imageVector = if (isMuted) Icons.Rounded.VolumeOff else Icons.Rounded.VolumeUp,
                        contentDescription = stringResource(R.string.cd_toggle_mute),
                        tint = TextPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                }

                IconButton(onClick = { isPlaying = !isPlaying }) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (isPlaying) "Pause" else "Play",
                        tint = TextPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        // Bottom Animated Progress Line
        LinearProgressIndicator(
            progress = { simulatedProgress },
            color = CyanPulse,
            trackColor = Color.White.copy(alpha = 0.2f),
            modifier = Modifier
                .fillMaxWidth()
                .height(2.5.dp)
                .align(Alignment.BottomCenter)
        )
    }
}

@Composable
private fun RealVideoPlayerLayer(
    videoUri: String,
    isPlaying: Boolean,
    isMuted: Boolean,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var videoViewRef by remember { mutableStateOf<VideoView?>(null) }

    DisposableEffect(videoUri) {
        onDispose {
            try {
                videoViewRef?.stopPlayback()
            } catch (_: Exception) {
            }
        }
    }

    AndroidView(
        factory = {
            VideoView(context).apply {
                setVideoURI(Uri.parse(videoUri))
                setOnPreparedListener { mp ->
                    mp.isLooping = true
                    val vol = if (isMuted) 0f else 1f
                    mp.setVolume(vol, vol)
                    if (isPlaying) start()
                }
                setOnErrorListener { _, _, _ -> true }
                videoViewRef = this
            }
        },
        update = { view ->
            if (isPlaying && !view.isPlaying) {
                try {
                    view.start()
                } catch (_: Exception) {
                }
            } else if (!isPlaying && view.isPlaying) {
                try {
                    view.pause()
                } catch (_: Exception) {
                }
            }
        },
        modifier = modifier
    )
}

@Composable
private fun ReelOverlayAction(
    icon: ImageVector,
    count: String,
    tint: Color,
    contentDescription: String,
    testTag: String,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clickable(onClick = onClick)
            .padding(4.dp)
            .testTag(testTag)
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(ObsidianBlack.copy(alpha = 0.4f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = tint,
                modifier = Modifier.size(28.dp)
            )
        }
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = count,
            style = MaterialTheme.typography.labelSmall.copy(
                color = TextPrimary,
                fontWeight = FontWeight.SemiBold
            )
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CommentsBottomSheet(
    post: Post,
    comments: List<PostComment>,
    onDismiss: () -> Unit,
    onSubmitComment: (String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var commentText by remember { mutableStateOf("") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = ObsidianSurfaceElevated,
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 12.dp, bottom = 8.dp)
                    .width(42.dp)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(ObsidianOutline)
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .height(420.dp)
                .padding(horizontal = 16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${comments.size} Comments",
                    style = MaterialTheme.typography.titleMedium.copy(color = TextPrimary)
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close comments", tint = TextSecondary)
                }
            }

            if (comments.isEmpty()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No comments yet. Start the conversation!",
                        style = MaterialTheme.typography.bodyMedium.copy(color = TextSecondary)
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(vertical = 8.dp)
                ) {
                    items(comments, key = { it.id }) { comment ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.Top
                        ) {
                            TichaAvatar(
                                avatarUrl = comment.authorAvatarUrl,
                                displayName = comment.authorName,
                                size = 36.dp,
                                showGradientRing = false
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = comment.authorName,
                                        style = MaterialTheme.typography.labelLarge.copy(color = TextPrimary)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = formatRelativeTime(comment.createdAt),
                                        style = MaterialTheme.typography.labelSmall.copy(color = TextSecondary)
                                    )
                                }
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = comment.text,
                                    style = MaterialTheme.typography.bodyMedium.copy(color = TextPrimary)
                                )
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = commentText,
                    onValueChange = { commentText = it.take(500) },
                    placeholder = { Text("Add a comment...", color = TextSecondary) },
                    singleLine = true,
                    shape = CircleShape,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = ElectricPurple,
                        unfocusedBorderColor = ObsidianOutline,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("comment_input_field")
                )
                Spacer(modifier = Modifier.width(8.dp))
                IconButton(
                    onClick = {
                        if (commentText.isNotBlank()) {
                            onSubmitComment(commentText)
                            commentText = ""
                        }
                    },
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Brush.linearGradient(listOf(ElectricPurple, CyanPulse)))
                        .testTag("send_comment_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Send,
                        contentDescription = "Post comment",
                        tint = TextPrimary
                    )
                }
            }
        }
    }
}
