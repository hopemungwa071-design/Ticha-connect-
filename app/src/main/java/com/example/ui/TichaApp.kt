package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddBox
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.rounded.AddBox
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.auth.authStateFlow
import com.example.auth.signOut
import com.example.data.TichaRepository
import com.example.ui.screens.AdminDashboardScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CallOverlayScreen
import com.example.ui.screens.CommentsBottomSheet
import com.example.ui.screens.CreateScreen
import com.example.ui.screens.DiscoverScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.MessagesScreen
import com.example.ui.screens.NotificationsScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.SearchScreen
import com.example.ui.theme.CyanPulse
import com.example.ui.theme.ElectricPurple
import com.example.ui.theme.ElectricPurpleContainer
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceElevated
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

enum class MainTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
) {
    HOME("Home", Icons.Rounded.Home, Icons.Outlined.Home, "nav_home"),
    DISCOVER("Discover", Icons.Rounded.Explore, Icons.Outlined.Explore, "nav_discover"),
    CREATE("Create", Icons.Rounded.AddBox, Icons.Outlined.AddBox, "nav_create"),
    MESSAGES("Messages", Icons.Rounded.Forum, Icons.Outlined.Forum, "nav_messages"),
    PROFILE("Profile", Icons.Rounded.Person, Icons.Outlined.Person, "nav_profile")
}

private enum class SubScreen { NONE, SEARCH, NOTIFICATIONS, ADMIN }

@Composable
fun TichaApp(auth: FirebaseAuth = Firebase.auth) {
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    val user = currentUser

    if (user == null) {
        AuthScreen(onAuthSuccess = {})
    } else {
        key(user.uid) {
            AuthenticatedTichaShell(currentUserId = user.uid)
        }
    }
}

@Composable
private fun AuthenticatedTichaShell(currentUserId: String) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: MainViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) { "APPLICATION_KEY missing" }
                val db = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                MainViewModel(TichaRepository(db), currentUserId)
            }
        }
    )

    val myProfile by viewModel.myProfile.collectAsStateWithLifecycle()
    val allProfiles by viewModel.allProfiles.collectAsStateWithLifecycle()
    val homePosts by viewModel.homeFeedPosts.collectAsStateWithLifecycle()
    val discoverReels by viewModel.discoverReels.collectAsStateWithLifecycle()
    val likedPostIds by viewModel.likedPostIds.collectAsStateWithLifecycle()
    val bookmarkedIds by viewModel.bookmarkedPostIds.collectAsStateWithLifecycle()
    val followingIds by viewModel.followingIds.collectAsStateWithLifecycle()
    val selectedHashtag by viewModel.selectedHashtag.collectAsStateWithLifecycle()
    val activeCommentPost by viewModel.activeCommentPost.collectAsStateWithLifecycle()
    val activeComments by viewModel.activeComments.collectAsStateWithLifecycle()
    val conversations by viewModel.conversations.collectAsStateWithLifecycle()
    val activeConversation by viewModel.activeConversation.collectAsStateWithLifecycle()
    val activeMessages by viewModel.activeMessages.collectAsStateWithLifecycle()
    val callHistory by viewModel.callHistory.collectAsStateWithLifecycle()
    val activeCall by viewModel.activeCall.collectAsStateWithLifecycle()
    val notifications by viewModel.notifications.collectAsStateWithLifecycle()
    val blockedUsers by viewModel.blockedUsers.collectAsStateWithLifecycle()
    val reports by viewModel.reports.collectAsStateWithLifecycle()
    val statusMessage by viewModel.statusMessage.collectAsStateWithLifecycle()

    var currentTab by remember { mutableStateOf(MainTab.HOME) }
    var subScreen by remember { mutableStateOf(SubScreen.NONE) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(statusMessage) {
        statusMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearStatusMessage()
        }
    }

    // Active full-screen Voice / Video Call overlay
    activeCall?.let { call ->
        CallOverlayScreen(
            call = call,
            onUpdateStatus = { status, dur -> viewModel.updateActiveCallStatus(status, dur) }
        )
        return
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack)
    ) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            containerColor = ObsidianBlack,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = {
                SnackbarHost(snackbarHostState) { data ->
                    Snackbar(
                        snackbarData = data,
                        containerColor = ObsidianSurfaceElevated,
                        contentColor = TextPrimary
                    )
                }
            },
            bottomBar = {
                if (!useRail && subScreen == SubScreen.NONE && activeConversation == null) {
                    NavigationBar(
                        containerColor = ObsidianSurface,
                        windowInsets = WindowInsets.navigationBars
                    ) {
                        MainTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label, maxLines = 1) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = CyanPulse,
                                    selectedTextColor = TextPrimary,
                                    indicatorColor = ElectricPurpleContainer,
                                    unselectedIconColor = TextSecondary,
                                    unselectedTextColor = TextSecondary
                                ),
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail && subScreen == SubScreen.NONE) {
                    NavigationRail(
                        containerColor = ObsidianSurface,
                        modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)
                    ) {
                        MainTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = CyanPulse,
                                    selectedTextColor = TextPrimary,
                                    indicatorColor = ElectricPurpleContainer,
                                    unselectedIconColor = TextSecondary,
                                    unselectedTextColor = TextSecondary
                                ),
                                modifier = Modifier.testTag("${tab.testTag}_rail")
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    when (subScreen) {
                        SubScreen.SEARCH -> SearchScreen(
                            profiles = allProfiles,
                            posts = (discoverReels + homePosts).distinctBy { it.id },
                            onBack = { subScreen = SubScreen.NONE },
                            onSelectHashtag = { tag ->
                                viewModel.selectHashtag(tag)
                                subScreen = SubScreen.NONE
                                currentTab = MainTab.DISCOVER
                            },
                            onStartChatWith = { peer ->
                                viewModel.startChatWith(peer)
                                subScreen = SubScreen.NONE
                                currentTab = MainTab.MESSAGES
                            }
                        )
                        SubScreen.NOTIFICATIONS -> NotificationsScreen(
                            notifications = notifications,
                            onBack = { subScreen = SubScreen.NONE },
                            onMarkRead = { viewModel.markNotificationRead(it) }
                        )
                        SubScreen.ADMIN -> AdminDashboardScreen(
                            postsCount = (discoverReels + homePosts).distinctBy { it.id }.size,
                            profilesCount = allProfiles.size,
                            reports = reports,
                            onBack = { subScreen = SubScreen.NONE },
                            onResolveReport = { id, status -> viewModel.resolveReport(id, status) },
                            onRemovePost = { id -> viewModel.removeFlaggedPost(id) }
                        )
                        SubScreen.NONE -> when (currentTab) {
                            MainTab.HOME -> HomeScreen(
                                currentUserId = currentUserId,
                                myProfile = myProfile,
                                posts = homePosts,
                                profiles = allProfiles,
                                likedPostIds = likedPostIds,
                                bookmarkedPostIds = bookmarkedIds,
                                followingIds = followingIds,
                                unreadNotifications = notifications.count { !it.read },
                                isAdmin = viewModel.isAdmin,
                                onSearchClick = { subScreen = SubScreen.SEARCH },
                                onNotificationsClick = { subScreen = SubScreen.NOTIFICATIONS },
                                onAdminClick = { subScreen = SubScreen.ADMIN },
                                onCreateClick = { currentTab = MainTab.CREATE },
                                onDiscoverClick = { currentTab = MainTab.DISCOVER },
                                onHashtagClick = { tag ->
                                    viewModel.selectHashtag(tag)
                                    currentTab = MainTab.DISCOVER
                                },
                                onLikeClick = { viewModel.toggleLike(it) },
                                onCommentClick = { viewModel.openComments(it) },
                                onShareClick = { viewModel.recordShare(it) },
                                onBookmarkClick = { viewModel.toggleBookmark(it) },
                                onFollowClick = { uid, name -> viewModel.toggleFollow(uid, name) },
                                onDeletePost = { viewModel.deletePost(it) },
                                onReportPost = { post, reason, details ->
                                    viewModel.submitReport("post", post.id, reason, details)
                                },
                                onBlockUser = { uid, name -> viewModel.blockUser(uid, name) }
                            )
                            MainTab.DISCOVER -> DiscoverScreen(
                                currentUserId = currentUserId,
                                reels = discoverReels,
                                selectedHashtag = selectedHashtag,
                                likedPostIds = likedPostIds,
                                bookmarkedPostIds = bookmarkedIds,
                                followingIds = followingIds,
                                onSelectHashtag = { viewModel.selectHashtag(it) },
                                onSearchClick = { subScreen = SubScreen.SEARCH },
                                onLikeClick = { viewModel.toggleLike(it) },
                                onDoubleTapLike = { viewModel.ensureLiked(it) },
                                onCommentClick = { viewModel.openComments(it) },
                                onShareClick = { viewModel.recordShare(it) },
                                onBookmarkClick = { viewModel.toggleBookmark(it) },
                                onFollowClick = { uid, name -> viewModel.toggleFollow(uid, name) },
                                onReportPost = { post, reason, details ->
                                    viewModel.submitReport("post", post.id, reason, details)
                                },
                                onBlockUser = { uid, name -> viewModel.blockUser(uid, name) }
                            )
                            MainTab.CREATE -> CreateScreen(
                                onPublish = { caption, mediaUrl, mediaType, feedType, tags, audio, done ->
                                    viewModel.createPost(caption, mediaUrl, mediaType, feedType, tags, audio) { ok ->
                                        done(ok)
                                        if (ok) currentTab = if (feedType == "reel") MainTab.DISCOVER else MainTab.HOME
                                    }
                                }
                            )
                            MainTab.MESSAGES -> MessagesScreen(
                                currentUserId = currentUserId,
                                conversations = conversations,
                                activeConversation = activeConversation,
                                activeMessages = activeMessages,
                                callHistory = callHistory,
                                profiles = allProfiles,
                                onOpenConversation = { viewModel.openConversation(it) },
                                onStartChatWith = { viewModel.startChatWith(it) },
                                onStartQuickContact = { name, phone -> viewModel.startQuickContactChat(name, phone) },
                                onSendMessage = { conv, text, type, dur -> viewModel.sendMessage(conv, text, type, dur) },
                                onStartCall = { id, name, phone, type -> viewModel.initiateCall(id, name, phone, type) },
                                onReportUser = { id, reason, details -> viewModel.submitReport("user", id, reason, details) },
                                onBlockUser = { id, name -> viewModel.blockUser(id, name) }
                            )
                            MainTab.PROFILE -> ProfileScreen(
                                currentUserId = currentUserId,
                                profile = myProfile,
                                allPosts = (discoverReels + homePosts).distinctBy { it.id },
                                bookmarkedIds = bookmarkedIds,
                                blockedUsers = blockedUsers,
                                isAdmin = viewModel.isAdmin,
                                onUpdateProfile = { name, handle, bio, avatar, phone ->
                                    viewModel.updateProfile(name, handle, bio, avatar, phone)
                                },
                                onOpenNotifications = { subScreen = SubScreen.NOTIFICATIONS },
                                onOpenAdmin = { subScreen = SubScreen.ADMIN },
                                onUnblockUser = { viewModel.unblockUser(it) },
                                onOpenDiscover = { currentTab = MainTab.DISCOVER },
                                onSignOut = {
                                    signOut(credentialManager, scope)
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    activeCommentPost?.let { post ->
        CommentsBottomSheet(
            post = post,
            comments = activeComments,
            onDismiss = { viewModel.openComments(null) },
            onSubmitComment = { text -> viewModel.addComment(post, text) }
        )
    }
}
