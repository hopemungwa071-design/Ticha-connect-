package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppNotification
import com.example.data.BlockedUser
import com.example.data.CallSession
import com.example.data.ChatMessage
import com.example.data.Conversation
import com.example.data.ModerationReport
import com.example.data.Post
import com.example.data.PostComment
import com.example.data.PublicProfile
import com.example.data.ShowcaseContent
import com.example.data.TichaRepository
import com.example.data.UiState
import com.example.data.unwrapFirestoreError
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class MainViewModel(
    private val repository: TichaRepository,
    val currentUserId: String
) : ViewModel() {

    val isAdmin: Boolean = repository.isCurrentUserAdmin()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private val _selectedHashtag = MutableStateFlow<String?>(null)
    val selectedHashtag: StateFlow<String?> = _selectedHashtag.asStateFlow()

    private val _likedPostIdsLocal = MutableStateFlow<Set<String>>(emptySet())
    val likedPostIds: StateFlow<Set<String>> = _likedPostIdsLocal.asStateFlow()

    private val _followedFeaturedIds = MutableStateFlow<Set<String>>(emptySet())

    private val _activeConversation = MutableStateFlow<Conversation?>(null)
    val activeConversation: StateFlow<Conversation?> = _activeConversation.asStateFlow()

    private val _activeCall = MutableStateFlow<CallSession?>(null)
    val activeCall: StateFlow<CallSession?> = _activeCall.asStateFlow()

    private val _activeCommentPost = MutableStateFlow<Post?>(null)
    val activeCommentPost: StateFlow<Post?> = _activeCommentPost.asStateFlow()

    private val _featuredComments = MutableStateFlow<Map<String, List<PostComment>>>(
        mapOf(
            "featured_reel_dance" to listOf(
                PostComment(id = "fc1", postId = "featured_reel_dance", authorName = "Devon Beats", text = "The lighting on this choreography is unreal!"),
                PostComment(id = "fc2", postId = "featured_reel_dance", authorName = "Zara Vision", text = "Pure neon energy #nightdance")
            ),
            "featured_reel_studio" to listOf(
                PostComment(id = "fc3", postId = "featured_reel_studio", authorName = "Maya K.", text = "Need this synth loop for my next reel!")
            ),
            "featured_reel_skyline" to listOf(
                PostComment(id = "fc4", postId = "featured_reel_skyline", authorName = "Devon Beats", text = "Those blue reflections hit different.")
            )
        )
    )

    init {
        viewModelScope.launch {
            repository.ensureUserProfile()
        }
    }

    val myProfile: StateFlow<PublicProfile?> = repository.observeMyProfile(currentUserId)
        .catch { error ->
            error.unwrapFirestoreError()
            emit(null)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    val allProfiles: StateFlow<List<PublicProfile>> = repository.observePublicProfiles(currentUserId)
        .catch { error ->
            error.unwrapFirestoreError()
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val blockedUsers: StateFlow<List<BlockedUser>> = repository.observeBlockedUsers(currentUserId)
        .catch { error ->
            error.unwrapFirestoreError()
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val bookmarkedPostIds: StateFlow<Set<String>> = repository.observeBookmarks(currentUserId)
        .catch { error ->
            error.unwrapFirestoreError()
            emit(emptySet())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptySet())

    val followingIds: StateFlow<Set<String>> = combine(
        repository.observeMyFollows(currentUserId).catch {
            it.unwrapFirestoreError()
            emit(emptySet())
        },
        _followedFeaturedIds
    ) { live, featured -> live + featured }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptySet())

    val remotePostsState: StateFlow<UiState<List<Post>>> = repository.observePosts(currentUserId)
        .map<List<Post>, UiState<List<Post>>> { UiState.Success(it) }
        .catch { error ->
            val root = error.unwrapFirestoreError()
            emit(UiState.Error(root.message ?: "Unable to load posts"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val homeFeedPosts: StateFlow<List<Post>> = combine(remotePostsState, blockedUsers) { state, blocked ->
        val blockedSet = blocked.map { it.blockedUserId }.toSet()
        val live = (state as? UiState.Success)?.data.orEmpty()
        (live + ShowcaseContent.featuredHomePosts)
            .filter { it.authorId !in blockedSet }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), ShowcaseContent.featuredHomePosts)

    val discoverReels: StateFlow<List<Post>> = combine(remotePostsState, blockedUsers) { state, blocked ->
        val blockedSet = blocked.map { it.blockedUserId }.toSet()
        val liveReels = (state as? UiState.Success)?.data.orEmpty()
            .filter { it.feedType == "reel" || it.mediaType == "video" }
        (liveReels + ShowcaseContent.featuredReels)
            .filter { it.authorId !in blockedSet }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), ShowcaseContent.featuredReels)

    val activeComments: StateFlow<List<PostComment>> = combine(
        _activeCommentPost,
        _featuredComments
    ) { post, featured -> post to featured }
        .flatMapLatest { (post, featuredMap) ->
            when {
                post == null -> flowOf(emptyList())
                post.id.startsWith(ShowcaseContent.FEATURED_PREFIX) -> flowOf(featuredMap[post.id].orEmpty())
                else -> repository.observeComments(post.id).catch {
                    it.unwrapFirestoreError()
                    emit(emptyList())
                }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val conversations: StateFlow<List<Conversation>> = repository.observeConversations(currentUserId)
        .catch { error ->
            error.unwrapFirestoreError()
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val activeMessages: StateFlow<List<ChatMessage>> = _activeConversation
        .flatMapLatest { conv ->
            if (conv == null) flowOf(emptyList())
            else repository.observeMessages(currentUserId, conv.id).catch {
                it.unwrapFirestoreError()
                emit(emptyList())
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val callHistory: StateFlow<List<CallSession>> = repository.observeCalls(currentUserId)
        .catch { error ->
            error.unwrapFirestoreError()
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val notifications: StateFlow<List<AppNotification>> = repository.observeNotifications(currentUserId)
        .catch { error ->
            error.unwrapFirestoreError()
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val reports: StateFlow<List<ModerationReport>> = repository.observeReportsForUser(currentUserId, isAdmin)
        .catch { error ->
            error.unwrapFirestoreError()
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    fun selectHashtag(tag: String?) {
        _selectedHashtag.value = tag?.removePrefix("#")?.lowercase()?.takeIf { it.isNotBlank() }
    }

    fun openComments(post: Post?) {
        _activeCommentPost.value = post
    }

    fun openConversation(conversation: Conversation?) {
        _activeConversation.value = conversation
    }

    private fun currentActor(): PublicProfile =
        myProfile.value ?: PublicProfile(
            id = currentUserId,
            userId = currentUserId,
            displayName = "Ticha Creator",
            handle = "creator"
        )

    fun toggleLike(post: Post) {
        val currentlyLiked = post.id in _likedPostIdsLocal.value
        _likedPostIdsLocal.value = if (currentlyLiked) {
            _likedPostIdsLocal.value - post.id
        } else {
            _likedPostIdsLocal.value + post.id
        }
        viewModelScope.launch {
            repository.toggleLike(post, currentActor(), currentlyLiked)
        }
    }

    fun ensureLiked(post: Post) {
        if (post.id !in _likedPostIdsLocal.value) {
            toggleLike(post)
        }
    }

    fun recordShare(post: Post) {
        viewModelScope.launch {
            repository.incrementShareCount(post.id)
        }
    }

    fun addComment(post: Post, text: String) {
        val clean = text.trim()
        if (clean.isBlank()) return
        if (post.id.startsWith(ShowcaseContent.FEATURED_PREFIX)) {
            val newComment = PostComment(
                id = "fc_${System.currentTimeMillis()}",
                postId = post.id,
                authorId = currentUserId,
                authorName = currentActor().displayName,
                authorAvatarUrl = currentActor().avatarUrl,
                text = clean
            )
            val existing = _featuredComments.value[post.id].orEmpty()
            _featuredComments.value = _featuredComments.value + (post.id to (existing + newComment))
            return
        }
        viewModelScope.launch {
            repository.addComment(post, currentActor(), clean)
                .onFailure { _statusMessage.value = "Could not post comment" }
        }
    }

    fun toggleBookmark(postId: String) {
        val currentlySaved = postId in bookmarkedPostIds.value
        viewModelScope.launch {
            repository.toggleBookmark(postId, currentlySaved)
                .onSuccess {
                    _statusMessage.value = if (currentlySaved) "Removed from Saved" else "Saved to profile"
                }
        }
    }

    fun toggleFollow(targetUserId: String, targetName: String) {
        val isFollowing = targetUserId in followingIds.value
        if (targetUserId.startsWith(ShowcaseContent.FEATURED_PREFIX)) {
            _followedFeaturedIds.value = if (isFollowing) {
                _followedFeaturedIds.value - targetUserId
            } else {
                _followedFeaturedIds.value + targetUserId
            }
            return
        }
        viewModelScope.launch {
            repository.toggleFollow(targetUserId, targetName, currentActor(), isFollowing)
        }
    }

    fun createPost(
        caption: String,
        mediaUrl: String,
        mediaType: String,
        feedType: String,
        hashtags: List<String>,
        audioTitle: String,
        onComplete: (Boolean) -> Unit
    ) {
        viewModelScope.launch {
            repository.createPost(
                author = currentActor(),
                caption = caption,
                mediaUrl = mediaUrl,
                mediaType = mediaType,
                feedType = feedType,
                hashtags = hashtags,
                audioTitle = audioTitle
            ).onSuccess {
                _statusMessage.value = if (feedType == "reel") "Short video published to Discover!" else "Post shared to Home feed!"
                onComplete(true)
            }.onFailure {
                _statusMessage.value = it.message ?: "Failed to publish post"
                onComplete(false)
            }
        }
    }

    fun deletePost(postId: String) {
        viewModelScope.launch {
            repository.deletePost(postId)
                .onSuccess { _statusMessage.value = "Post deleted" }
                .onFailure { _statusMessage.value = "Could not delete post" }
        }
    }

    fun updateProfile(displayName: String, handle: String, bio: String, avatarUrl: String, phone: String?) {
        viewModelScope.launch {
            repository.updateMyProfile(displayName, handle, bio, avatarUrl, phone)
                .onSuccess { _statusMessage.value = "Profile updated" }
                .onFailure { _statusMessage.value = "Could not update profile" }
        }
    }

    fun startChatWith(peer: PublicProfile, onReady: (Conversation) -> Unit = {}) {
        viewModelScope.launch {
            repository.createOrOpenConversation(
                peerUserId = peer.userId.ifBlank { peer.id },
                peerName = peer.displayName,
                peerHandle = peer.handle,
                peerAvatarUrl = peer.avatarUrl
            ).onSuccess { convId ->
                val conv = Conversation(
                    id = convId,
                    memberUids = listOf(currentUserId, peer.userId.ifBlank { peer.id }).sorted(),
                    title = peer.displayName,
                    peerName = peer.displayName,
                    peerHandle = peer.handle,
                    peerAvatarUrl = peer.avatarUrl
                )
                _activeConversation.value = conv
                onReady(conv)
            }.onFailure {
                _statusMessage.value = "Could not open chat"
            }
        }
    }

    fun startQuickContactChat(peerName: String, peerPhone: String, onReady: (Conversation) -> Unit = {}) {
        val safePeerId = "contact_${peerName.lowercase().replace(Regex("[^a-z0-9]"), "_").take(14)}"
        viewModelScope.launch {
            repository.createOrOpenConversation(
                peerUserId = safePeerId,
                peerName = peerName,
                peerHandle = peerPhone.ifBlank { peerName.lowercase().replace(" ", "") },
                peerAvatarUrl = "",
                peerPhone = peerPhone
            ).onSuccess { convId ->
                val conv = Conversation(
                    id = convId,
                    memberUids = listOf(currentUserId, safePeerId).sorted(),
                    title = peerName,
                    peerName = peerName,
                    peerHandle = peerPhone,
                    peerPhone = peerPhone
                )
                _activeConversation.value = conv
                onReady(conv)
            }
        }
    }

    fun sendMessage(conversation: Conversation, text: String, messageType: String = "text", durationSec: Long = 0L) {
        viewModelScope.launch {
            repository.sendMessage(conversation, currentActor(), text, messageType, durationSec)
                .onFailure { _statusMessage.value = "Message failed to send" }
        }
    }

    fun initiateCall(calleeId: String, calleeName: String, calleePhone: String, callType: String) {
        viewModelScope.launch {
            repository.startCall(currentActor(), calleeId, calleeName, calleePhone, callType)
                .onSuccess { session -> _activeCall.value = session }
                .onFailure { _statusMessage.value = "Unable to start call" }
        }
    }

    fun updateActiveCallStatus(status: String, durationSec: Long) {
        val call = _activeCall.value ?: return
        _activeCall.value = if (status == "ended") null else call.copy(status = status, durationSec = durationSec)
        viewModelScope.launch {
            repository.updateCallStatus(call.id, status, durationSec)
        }
    }

    fun markNotificationRead(notifId: String) {
        viewModelScope.launch {
            repository.markNotificationRead(notifId)
        }
    }

    fun submitReport(targetType: String, targetId: String, reason: String, details: String) {
        viewModelScope.launch {
            repository.submitReport(targetType, targetId, reason, details)
                .onSuccess { _statusMessage.value = "Report submitted for review" }
                .onFailure { _statusMessage.value = "Failed to submit report" }
        }
    }

    fun blockUser(targetUserId: String, targetName: String) {
        viewModelScope.launch {
            repository.blockUser(targetUserId, targetName)
                .onSuccess { _statusMessage.value = "Blocked $targetName" }
        }
    }

    fun unblockUser(blockedUserId: String) {
        viewModelScope.launch {
            repository.unblockUser(blockedUserId)
                .onSuccess { _statusMessage.value = "User unblocked" }
        }
    }

    fun resolveReport(reportId: String, status: String) {
        viewModelScope.launch {
            repository.resolveReport(reportId, status)
                .onSuccess { _statusMessage.value = "Report marked $status" }
        }
    }

    fun removeFlaggedPost(postId: String) {
        viewModelScope.launch {
            repository.removeFlaggedPost(postId)
                .onSuccess { _statusMessage.value = "Post removed from public feed" }
        }
    }
}
