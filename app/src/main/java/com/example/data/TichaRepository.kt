package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

class TichaRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    private fun safeId(): String = UUID.randomUUID().toString().replace("-", "").take(20)

    private fun <T> Flow<T>.logFirestoreErrors(uid: String, op: OperationType, path: String): Flow<T> =
        this.catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val toLog = firestoreError ?: (error as? Exception)
            if (toLog != null && auth.currentUser?.uid == uid) {
                handleFirestoreError(toLog, op, path)
            }
            throw error
        }

    // --- USER PROFILE & ACCOUNT BOOTSTRAP ---

    suspend fun ensureUserProfile(): Result<PublicProfile> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not authenticated"))
        return try {
            val user = auth.currentUser!!
            val privateRef = db.collection("users").document(uid)
            val publicRef = db.collection("public_profiles").document(uid)

            val privateSnap = privateRef.get().await()
            if (!privateSnap.exists()) {
                val payload = mapOf(
                    "userId" to uid,
                    "email" to (user.email ?: ""),
                    "phone" to "",
                    "role" to "user",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                privateRef.set(payload).await()
            }

            val publicSnap = publicRef.get().await()
            val profile = if (!publicSnap.exists()) {
                val rawName = user.displayName?.takeIf { it.isNotBlank() }
                    ?: user.email?.substringBefore("@")
                    ?: "Ticha Creator"
                val handleBase = rawName.lowercase().replace(Regex("[^a-z0-9]"), "").take(16)
                    .ifBlank { "creator" }
                val handle = "${handleBase}_${uid.take(4).lowercase()}"
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to rawName.take(80),
                    "handle" to handle.take(40),
                    "bio" to "Connecting, sharing & discovering on Ticha Connect",
                    "avatarUrl" to (user.photoUrl?.toString()?.take(1000) ?: ""),
                    "visibility" to "public",
                    "followersCount" to 0L,
                    "followingCount" to 0L,
                    "postsCount" to 0L,
                    "verified" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                publicRef.set(payload).await()
                PublicProfile(
                    id = uid,
                    userId = uid,
                    displayName = rawName.take(80),
                    handle = handle.take(40),
                    bio = "Connecting, sharing & discovering on Ticha Connect",
                    avatarUrl = user.photoUrl?.toString() ?: "",
                    visibility = "public"
                )
            } else {
                publicSnap.toObject(PublicProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    ?: PublicProfile(id = uid, userId = uid, displayName = user.displayName ?: "Creator")
            }
            Result.success(profile)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "public_profiles/$uid")
            Result.failure(e)
        }
    }

    fun observeMyProfile(uid: String): Flow<PublicProfile?> =
        db.collection("public_profiles").document(uid)
            .snapshots()
            .map { it.toObject(PublicProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .logFirestoreErrors(uid, OperationType.GET, "public_profiles/$uid")

    fun observePublicProfiles(uid: String): Flow<List<PublicProfile>> =
        db.collection("public_profiles")
            .whereEqualTo("visibility", "public")
            .snapshots()
            .map { it.toObjects(PublicProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .logFirestoreErrors(uid, OperationType.LIST, "public_profiles")

    suspend fun updateMyProfile(
        displayName: String,
        handle: String,
        bio: String,
        avatarUrl: String,
        phone: String? = null
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val safeName = displayName.trim().take(80).ifBlank { "Creator" }
        val safeHandle = handle.trim().lowercase().replace(Regex("[^a-z0-9_]"), "").take(40).ifBlank { "creator" }
        val safeBio = bio.trim().take(280)
        return try {
            db.collection("public_profiles").document(uid).update(
                mapOf(
                    "displayName" to safeName,
                    "handle" to safeHandle,
                    "bio" to safeBio,
                    "avatarUrl" to avatarUrl.take(1000),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            if (phone != null) {
                db.collection("users").document(uid).update(
                    mapOf(
                        "phone" to phone.trim().take(40),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "public_profiles/$uid")
            Result.failure(e)
        }
    }

    // --- POSTS & SHORT VIDEOS (REELS) ---

    fun observePosts(uid: String): Flow<List<Post>> =
        db.collection("posts")
            .whereEqualTo("visibility", "public")
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(Post::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
            }
            .logFirestoreErrors(uid, OperationType.LIST, "posts")

    suspend fun createPost(
        author: PublicProfile,
        caption: String,
        mediaUrl: String,
        mediaType: String,
        feedType: String,
        hashtags: List<String>,
        audioTitle: String
    ): Result<String> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val docId = "post_${safeId()}"
        val cleanTags = hashtags
            .map { it.trim().removePrefix("#").lowercase().replace(Regex("[^a-z0-9_]"), "").take(40) }
            .filter { it.isNotBlank() }
            .distinct()
            .take(10)
        return try {
            val payload = mapOf(
                "authorId" to uid,
                "authorName" to author.displayName.take(80).ifBlank { "Creator" },
                "authorHandle" to author.handle.take(40).ifBlank { "creator" },
                "authorAvatarUrl" to author.avatarUrl.take(1000),
                "caption" to caption.trim().take(1200),
                "mediaUrl" to mediaUrl.trim().take(1200),
                "mediaType" to if (mediaType in listOf("image", "video", "text")) mediaType else "image",
                "feedType" to if (feedType == "reel") "reel" else "post",
                "hashtags" to cleanTags,
                "audioTitle" to audioTitle.trim().take(120),
                "likesCount" to 0L,
                "commentsCount" to 0L,
                "sharesCount" to 0L,
                "visibility" to "public",
                "flagged" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("posts").document(docId).set(payload).await()
            try {
                db.collection("public_profiles").document(uid).update(
                    mapOf(
                        "postsCount" to FieldValue.increment(1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } catch (_: Exception) {
                // Non-fatal counter bump
            }
            Result.success(docId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "posts/$docId")
            Result.failure(e)
        }
    }

    suspend fun deletePost(postId: String): Result<Unit> {
        return try {
            requireUserId()
            db.collection("posts").document(postId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "posts/$postId")
            Result.failure(e)
        }
    }

    suspend fun toggleLike(post: Post, actor: PublicProfile, currentlyLiked: Boolean): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        if (isFeaturedId(post.id)) return Result.success(Unit)
        val likeRef = db.collection("posts").document(post.id).collection("likes").document(uid)
        val postRef = db.collection("posts").document(post.id)
        return try {
            if (currentlyLiked) {
                likeRef.delete().await()
                postRef.update(
                    mapOf(
                        "likesCount" to (post.likesCount - 1L).coerceAtLeast(0L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                likeRef.set(
                    mapOf(
                        "userId" to uid,
                        "postId" to post.id,
                        "visibility" to "public",
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                postRef.update(
                    mapOf(
                        "likesCount" to FieldValue.increment(1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                if (post.authorId != uid && !isFeaturedId(post.authorId)) {
                    sendNotification(
                        recipientId = post.authorId,
                        actor = actor,
                        type = "like",
                        message = "${actor.displayName} liked your post.",
                        targetId = post.id
                    )
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "posts/${post.id}/likes/$uid")
            Result.failure(e)
        }
    }

    suspend fun incrementShareCount(postId: String): Result<Unit> {
        if (isFeaturedId(postId)) return Result.success(Unit)
        return try {
            requireUserId()
            db.collection("posts").document(postId).update(
                mapOf(
                    "sharesCount" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "posts/$postId")
            Result.failure(e)
        }
    }

    fun observeComments(postId: String): Flow<List<PostComment>> = flow {
        val uid = requireUserId()
        if (isFeaturedId(postId)) {
            emit(emptyList())
            return@flow
        }
        emitAll(
            db.collection("posts").document(postId).collection("comments")
                .whereEqualTo("visibility", "public")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(PostComment::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.createdAt?.toDate()?.time ?: 0L }
                }
                .logFirestoreErrors(uid, OperationType.LIST, "posts/$postId/comments")
        )
    }

    suspend fun addComment(post: Post, actor: PublicProfile, text: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val clean = text.trim().take(500)
        if (clean.isBlank()) return Result.failure(IllegalArgumentException("Comment cannot be empty"))
        if (isFeaturedId(post.id)) return Result.success(Unit)
        val commentId = "cmt_${safeId()}"
        return try {
            val payload = mapOf(
                "postId" to post.id,
                "authorId" to uid,
                "authorName" to actor.displayName.take(80).ifBlank { "Creator" },
                "authorAvatarUrl" to actor.avatarUrl.take(1000),
                "text" to clean,
                "visibility" to "public",
                "createdAt" to FieldValue.serverTimestamp()
            )
            db.collection("posts").document(post.id).collection("comments").document(commentId).set(payload).await()
            db.collection("posts").document(post.id).update(
                mapOf(
                    "commentsCount" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            if (post.authorId != uid && !isFeaturedId(post.authorId)) {
                sendNotification(
                    recipientId = post.authorId,
                    actor = actor,
                    type = "comment",
                    message = "${actor.displayName} commented: \"${clean.take(60)}\"",
                    targetId = post.id
                )
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "posts/${post.id}/comments/$commentId")
            Result.failure(e)
        }
    }

    // --- BOOKMARKS & FOLLOWS ---

    fun observeBookmarks(uid: String): Flow<Set<String>> =
        db.collection("users").document(uid).collection("bookmarks")
            .snapshots()
            .map { snapshot -> snapshot.documents.map { it.id }.toSet() }
            .logFirestoreErrors(uid, OperationType.LIST, "users/$uid/bookmarks")

    suspend fun toggleBookmark(postId: String, currentlySaved: Boolean): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val ref = db.collection("users").document(uid).collection("bookmarks").document(postId)
        return try {
            if (currentlySaved) {
                ref.delete().await()
            } else {
                ref.set(
                    mapOf(
                        "postId" to postId,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "users/$uid/bookmarks/$postId")
            Result.failure(e)
        }
    }

    fun observeMyFollows(uid: String): Flow<Set<String>> =
        db.collection("follows")
            .whereArrayContains("memberUids", uid)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(FollowEdge::class.java)
                    .filter { it.followerId == uid }
                    .map { it.targetId }
                    .toSet()
            }
            .logFirestoreErrors(uid, OperationType.LIST, "follows")

    suspend fun toggleFollow(targetUserId: String, targetName: String, actor: PublicProfile, currentlyFollowing: Boolean): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        if (targetUserId == uid || isFeaturedId(targetUserId)) return Result.success(Unit)
        val edgeId = "${uid}_${targetUserId}".take(128).replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
        val ref = db.collection("follows").document(edgeId)
        return try {
            if (currentlyFollowing) {
                ref.delete().await()
            } else {
                ref.set(
                    mapOf(
                        "followerId" to uid,
                        "targetId" to targetUserId,
                        "memberUids" to listOf(uid, targetUserId),
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                sendNotification(
                    recipientId = targetUserId,
                    actor = actor,
                    type = "follow",
                    message = "${actor.displayName} started following you.",
                    targetId = uid
                )
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "follows/$edgeId")
            Result.failure(e)
        }
    }

    // --- CONVERSATIONS, PRIVATE MESSAGES & VOICE NOTES ---

    fun observeConversations(uid: String): Flow<List<Conversation>> =
        db.collection("conversations")
            .whereArrayContains("memberUids", uid)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(Conversation::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.updatedAt?.toDate()?.time ?: 0L }
            }
            .logFirestoreErrors(uid, OperationType.LIST, "conversations")

    suspend fun createOrOpenConversation(
        peerUserId: String,
        peerName: String,
        peerHandle: String,
        peerAvatarUrl: String,
        peerPhone: String = ""
    ): Result<String> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val members = listOf(uid, peerUserId).sorted()
        val convId = "conv_${members[0].take(16)}_${members[1].take(16)}"
            .replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
        val ref = db.collection("conversations").document(convId)
        return try {
            val snap = ref.get().await()
            if (!snap.exists()) {
                val payload = mapOf(
                    "memberUids" to members,
                    "title" to peerName.take(100).ifBlank { "Direct Chat" },
                    "peerName" to peerName.take(80).ifBlank { "Friend" },
                    "peerHandle" to peerHandle.take(40),
                    "peerAvatarUrl" to peerAvatarUrl.take(1000),
                    "peerPhone" to peerPhone.take(40),
                    "lastMessage" to "Start chatting on Ticha Connect",
                    "lastMessageType" to "text",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                ref.set(payload).await()
            }
            Result.success(convId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "conversations/$convId")
            Result.failure(e)
        }
    }

    fun observeMessages(uid: String, conversationId: String): Flow<List<ChatMessage>> =
        db.collection("conversations").document(conversationId).collection("messages")
            .whereArrayContains("memberUids", uid)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(ChatMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.createdAt?.toDate()?.time ?: 0L }
            }
            .logFirestoreErrors(uid, OperationType.LIST, "conversations/$conversationId/messages")

    suspend fun sendMessage(
        conversation: Conversation,
        sender: PublicProfile,
        text: String,
        messageType: String = "text",
        durationSec: Long = 0L
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val cleanText = text.trim().take(1000)
        val msgId = "msg_${safeId()}"
        val members = if (conversation.memberUids.size == 2) conversation.memberUids else listOf(uid, "peer")
        return try {
            val payload = mapOf(
                "conversationId" to conversation.id,
                "memberUids" to members,
                "senderId" to uid,
                "senderName" to sender.displayName.take(80).ifBlank { "Me" },
                "text" to cleanText,
                "messageType" to if (messageType in listOf("text", "voice", "image", "call")) messageType else "text",
                "mediaDurationSec" to durationSec.coerceIn(0L, 600L),
                "createdAt" to FieldValue.serverTimestamp()
            )
            db.collection("conversations").document(conversation.id)
                .collection("messages").document(msgId).set(payload).await()
            val preview = when (messageType) {
                "voice" -> "Voice message (${durationSec}s)"
                "call" -> cleanText.ifBlank { "Call update" }
                else -> cleanText
            }.take(500)
            db.collection("conversations").document(conversation.id).update(
                mapOf(
                    "lastMessage" to preview,
                    "lastMessageType" to messageType,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            val peerId = members.firstOrNull { it != uid }
            if (peerId != null && !isFeaturedId(peerId)) {
                sendNotification(
                    recipientId = peerId,
                    actor = sender,
                    type = if (messageType == "call") "call" else "message",
                    message = "${sender.displayName}: ${preview.take(80)}",
                    targetId = conversation.id
                )
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "conversations/${conversation.id}/messages/$msgId")
            Result.failure(e)
        }
    }

    // --- VOICE & VIDEO CALL SIGNALING ---

    fun observeCalls(uid: String): Flow<List<CallSession>> =
        db.collection("calls")
            .whereArrayContains("memberUids", uid)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(CallSession::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
            }
            .logFirestoreErrors(uid, OperationType.LIST, "calls")

    suspend fun startCall(
        caller: PublicProfile,
        calleeId: String,
        calleeName: String,
        calleePhone: String,
        callType: String
    ): Result<CallSession> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val callId = "call_${safeId()}"
        val members = listOf(uid, calleeId.ifBlank { "peer_line" })
        return try {
            val payload = mapOf(
                "callerId" to uid,
                "callerName" to caller.displayName.take(80).ifBlank { "Me" },
                "calleeId" to calleeId.ifBlank { "peer_line" },
                "calleeName" to calleeName.take(80).ifBlank { "Contact" },
                "calleePhone" to calleePhone.take(40),
                "memberUids" to members,
                "callType" to if (callType == "video") "video" else "voice",
                "status" to "ringing",
                "durationSec" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("calls").document(callId).set(payload).await()
            if (calleeId.isNotBlank() && calleeId != uid && !isFeaturedId(calleeId)) {
                sendNotification(
                    recipientId = calleeId,
                    actor = caller,
                    type = "call",
                    message = "Incoming ${callType} call from ${caller.displayName}",
                    targetId = callId
                )
            }
            Result.success(
                CallSession(
                    id = callId,
                    callerId = uid,
                    callerName = caller.displayName,
                    calleeId = calleeId,
                    calleeName = calleeName,
                    calleePhone = calleePhone,
                    memberUids = members,
                    callType = callType,
                    status = "ringing"
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "calls/$callId")
            Result.failure(e)
        }
    }

    suspend fun updateCallStatus(callId: String, status: String, durationSec: Long): Result<Unit> {
        return try {
            requireUserId()
            db.collection("calls").document(callId).update(
                mapOf(
                    "status" to if (status in listOf("ringing", "connected", "ended")) status else "ended",
                    "durationSec" to durationSec.coerceIn(0L, 36000L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "calls/$callId")
            Result.failure(e)
        }
    }

    // --- NOTIFICATIONS ---

    fun observeNotifications(uid: String): Flow<List<AppNotification>> =
        db.collection("notifications")
            .whereEqualTo("recipientId", uid)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(AppNotification::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
            }
            .logFirestoreErrors(uid, OperationType.LIST, "notifications")

    suspend fun sendNotification(
        recipientId: String,
        actor: PublicProfile,
        type: String,
        message: String,
        targetId: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val notifId = "ntf_${safeId()}"
        return try {
            db.collection("notifications").document(notifId).set(
                mapOf(
                    "recipientId" to recipientId,
                    "actorId" to uid,
                    "actorName" to actor.displayName.take(80).ifBlank { "Creator" },
                    "type" to if (type in listOf("like", "comment", "follow", "message", "call")) type else "like",
                    "message" to message.take(300),
                    "targetId" to targetId.take(128),
                    "read" to false,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "notifications/$notifId")
            Result.failure(e)
        }
    }

    suspend fun markNotificationRead(notifId: String): Result<Unit> {
        return try {
            requireUserId()
            db.collection("notifications").document(notifId).update(mapOf("read" to true)).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "notifications/$notifId")
            Result.failure(e)
        }
    }

    // --- REPORTING, BLOCKING & ADMIN MODERATION ---

    fun observeBlockedUsers(uid: String): Flow<List<BlockedUser>> =
        db.collection("users").document(uid).collection("blocked")
            .snapshots()
            .map { it.toObjects(BlockedUser::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .logFirestoreErrors(uid, OperationType.LIST, "users/$uid/blocked")

    suspend fun blockUser(targetUserId: String, targetName: String, reason: String = "Blocked by user"): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val cleanId = targetUserId.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(128)
        return try {
            db.collection("users").document(uid).collection("blocked").document(cleanId).set(
                mapOf(
                    "blockedUserId" to cleanId,
                    "blockedName" to targetName.take(80).ifBlank { "User" },
                    "reason" to reason.take(200),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "users/$uid/blocked/$cleanId")
            Result.failure(e)
        }
    }

    suspend fun unblockUser(blockedUserId: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            db.collection("users").document(uid).collection("blocked").document(blockedUserId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "users/$uid/blocked/$blockedUserId")
            Result.failure(e)
        }
    }

    suspend fun submitReport(
        targetType: String,
        targetId: String,
        reason: String,
        details: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val reportId = "rpt_${safeId()}"
        val cleanTargetId = targetId.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(128)
        return try {
            db.collection("reports").document(reportId).set(
                mapOf(
                    "reporterId" to uid,
                    "targetType" to if (targetType == "user") "user" else "post",
                    "targetId" to cleanTargetId,
                    "reason" to reason.trim().take(120).ifBlank { "Inappropriate content" },
                    "details" to details.trim().take(600),
                    "status" to "open",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            if (targetType == "post" && !isFeaturedId(targetId)) {
                try {
                    db.collection("posts").document(targetId).update(
                        mapOf(
                            "flagged" to true,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                } catch (_: Exception) {
                    // Non-fatal flag
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "reports/$reportId")
            Result.failure(e)
        }
    }

    fun observeReportsForUser(uid: String, isAdmin: Boolean): Flow<List<ModerationReport>> {
        val query = if (isAdmin) {
            db.collection("reports")
        } else {
            db.collection("reports").whereEqualTo("reporterId", uid)
        }
        return query.snapshots()
            .map { snapshot ->
                snapshot.toObjects(ModerationReport::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
            }
            .logFirestoreErrors(uid, OperationType.LIST, "reports")
    }

    suspend fun resolveReport(reportId: String, status: String): Result<Unit> {
        return try {
            requireUserId()
            db.collection("reports").document(reportId).update(
                mapOf(
                    "status" to if (status in listOf("resolved", "dismissed")) status else "resolved",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "reports/$reportId")
            Result.failure(e)
        }
    }

    suspend fun removeFlaggedPost(postId: String): Result<Unit> {
        return try {
            requireUserId()
            db.collection("posts").document(postId).update(
                mapOf(
                    "visibility" to "removed",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "posts/$postId")
            Result.failure(e)
        }
    }

    fun isCurrentUserAdmin(): Boolean {
        val user = auth.currentUser ?: return false
        return user.email.equals("hopemungwa071@gmail.com", ignoreCase = true) && user.isEmailVerified
    }
}
