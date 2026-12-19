package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

@Keep
@IgnoreExtraProperties
data class UserPrivate(
    @DocumentId val id: String = "",
    val userId: String = "",
    val email: String = "",
    val phone: String = "",
    val role: String = "user",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PublicProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val handle: String = "",
    val bio: String = "",
    val avatarUrl: String = "",
    val visibility: String = "public",
    val followersCount: Long = 0L,
    val followingCount: Long = 0L,
    val postsCount: Long = 0L,
    val verified: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Post(
    @DocumentId val id: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val authorHandle: String = "",
    val authorAvatarUrl: String = "",
    val caption: String = "",
    val mediaUrl: String = "",
    val mediaType: String = "image",
    val feedType: String = "post",
    val hashtags: List<String> = emptyList(),
    val audioTitle: String = "Original Sound • Ticha Connect",
    val likesCount: Long = 0L,
    val commentsCount: Long = 0L,
    val sharesCount: Long = 0L,
    val visibility: String = "public",
    val flagged: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PostComment(
    @DocumentId val id: String = "",
    val postId: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val authorAvatarUrl: String = "",
    val text: String = "",
    val visibility: String = "public",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PostLike(
    @DocumentId val id: String = "",
    val userId: String = "",
    val postId: String = "",
    val visibility: String = "public",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FollowEdge(
    @DocumentId val id: String = "",
    val followerId: String = "",
    val targetId: String = "",
    val memberUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Conversation(
    @DocumentId val id: String = "",
    val memberUids: List<String> = emptyList(),
    val title: String = "",
    val peerName: String = "",
    val peerHandle: String = "",
    val peerAvatarUrl: String = "",
    val peerPhone: String = "",
    val lastMessage: String = "",
    val lastMessageType: String = "text",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ChatMessage(
    @DocumentId val id: String = "",
    val conversationId: String = "",
    val memberUids: List<String> = emptyList(),
    val senderId: String = "",
    val senderName: String = "",
    val text: String = "",
    val messageType: String = "text",
    val mediaDurationSec: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CallSession(
    @DocumentId val id: String = "",
    val callerId: String = "",
    val callerName: String = "",
    val calleeId: String = "",
    val calleeName: String = "",
    val calleePhone: String = "",
    val memberUids: List<String> = emptyList(),
    val callType: String = "voice",
    val status: String = "ringing",
    val durationSec: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AppNotification(
    @DocumentId val id: String = "",
    val recipientId: String = "",
    val actorId: String = "",
    val actorName: String = "",
    val type: String = "like",
    val message: String = "",
    val targetId: String = "",
    val read: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ModerationReport(
    @DocumentId val id: String = "",
    val reporterId: String = "",
    val targetType: String = "post",
    val targetId: String = "",
    val reason: String = "",
    val details: String = "",
    val status: String = "open",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Bookmark(
    @DocumentId val id: String = "",
    val postId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class BlockedUser(
    @DocumentId val id: String = "",
    val blockedUserId: String = "",
    val blockedName: String = "",
    val reason: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

/**
 * Curated local featured reels/posts so the vertical Discover feed and Home feed
 * always render crisp visual art immediately on fresh accounts, while real user
 * posts from Firestore merge seamlessly at the top.
 */
object ShowcaseContent {
    const val FEATURED_PREFIX = "featured_"

    val trendingHashtags = listOf(
        "tichaconnect",
        "nightdance",
        "synthstudio",
        "citylights",
        "creators",
        "musicvibes",
        "streetstyle",
        "techlife",
        "viralreels",
        "connect"
    )

    val featuredReels: List<Post> = listOf(
        Post(
            id = "featured_reel_dance",
            authorId = "featured_creator_maya",
            authorName = "Maya K.",
            authorHandle = "mayamoves",
            authorAvatarUrl = "res:img_post_neon_dance",
            caption = "Midnight rooftop choreography under neon skies! Drop your favorite move in the comments #nightdance #tichaconnect #viralreels #streetstyle",
            mediaUrl = "res:img_post_neon_dance",
            mediaType = "video",
            feedType = "reel",
            hashtags = listOf("nightdance", "tichaconnect", "viralreels", "streetstyle"),
            audioTitle = "Electric Pulse (Remix) • Maya K.",
            likesCount = 12840L,
            commentsCount = 642L,
            sharesCount = 1920L,
            visibility = "public",
            flagged = false
        ),
        Post(
            id = "featured_reel_studio",
            authorId = "featured_creator_devon",
            authorName = "Devon Beats",
            authorHandle = "devonstudio",
            authorAvatarUrl = "res:img_post_studio_music",
            caption = "Late night analog synth session — building the next anthem for creators everywhere #synthstudio #musicvibes #creators #tichaconnect",
            mediaUrl = "res:img_post_studio_music",
            mediaType = "video",
            feedType = "reel",
            hashtags = listOf("synthstudio", "musicvibes", "creators", "tichaconnect"),
            audioTitle = "Midnight Analog Loop • Devon Beats",
            likesCount = 9415L,
            commentsCount = 418L,
            sharesCount = 1105L,
            visibility = "public",
            flagged = false
        ),
        Post(
            id = "featured_reel_skyline",
            authorId = "featured_creator_zara",
            authorName = "Zara Vision",
            authorHandle = "zaralens",
            authorAvatarUrl = "res:img_post_city_skyline",
            caption = "Violet twilight over the bay. Shot handheld after sunset — swipe up for more city frames #citylights #techlife #connect #tichaconnect",
            mediaUrl = "res:img_post_city_skyline",
            mediaType = "image",
            feedType = "reel",
            hashtags = listOf("citylights", "techlife", "connect", "tichaconnect"),
            audioTitle = "Skyline Echoes • Ambient Mix",
            likesCount = 15290L,
            commentsCount = 812L,
            sharesCount = 2340L,
            visibility = "public",
            flagged = false
        )
    )

    val featuredHomePosts: List<Post> = listOf(
        Post(
            id = "featured_post_skyline",
            authorId = "featured_creator_zara",
            authorName = "Zara Vision",
            authorHandle = "zaralens",
            authorAvatarUrl = "res:img_post_city_skyline",
            caption = "Evening glow across the waterfront. Nothing beats purple and blue reflections when the city wakes up. #citylights #tichaconnect #creators",
            mediaUrl = "res:img_post_city_skyline",
            mediaType = "image",
            feedType = "post",
            hashtags = listOf("citylights", "tichaconnect", "creators"),
            audioTitle = "",
            likesCount = 4210L,
            commentsCount = 198L,
            sharesCount = 540L,
            visibility = "public",
            flagged = false
        ),
        Post(
            id = "featured_post_studio",
            authorId = "featured_creator_devon",
            authorName = "Devon Beats",
            authorHandle = "devonstudio",
            authorAvatarUrl = "res:img_post_studio_music",
            caption = "Just dropped a fresh beat pack! Connect via DM or hop on a quick voice call to collab. #synthstudio #musicvibes #connect",
            mediaUrl = "res:img_post_studio_music",
            mediaType = "video",
            feedType = "post",
            hashtags = listOf("synthstudio", "musicvibes", "connect"),
            audioTitle = "Midnight Analog Loop • Devon Beats",
            likesCount = 3180L,
            commentsCount = 142L,
            sharesCount = 390L,
            visibility = "public",
            flagged = false
        )
    )
}

fun isFeaturedId(id: String): Boolean = id.startsWith(ShowcaseContent.FEATURED_PREFIX)
