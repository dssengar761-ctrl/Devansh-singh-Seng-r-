package com.example.ui

import android.app.Activity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Subscriptions
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Subscriptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.material3.windowsizeclass.calculateWindowSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.R
import com.example.data.model.NotificationType
import com.example.data.model.UiState
import com.example.data.model.VideoFormat
import com.example.data.repository.AuthManager.authStateFlow
import com.example.data.repository.SocialAdminRepository
import com.example.data.repository.UserChannelRepository
import com.example.data.repository.VideoRepository
import com.example.ui.screens.AdminPanelScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.ChannelScreen
import com.example.ui.screens.CreateMode
import com.example.ui.screens.CreatorStudioScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.NotificationsScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.ShortsScreen
import com.example.ui.screens.StoryViewerScreen
import com.example.ui.screens.SubscriptionsScreen
import com.example.ui.screens.UploadScreen
import com.example.ui.screens.VideoPlayerScreen
import com.example.ui.theme.ChillBlack
import com.example.ui.theme.ChillCrimson
import com.example.ui.theme.ChillMuted
import com.example.ui.theme.ChillSurface
import com.example.ui.theme.ChillWhite
import com.example.ui.viewmodel.MainViewModel
import com.example.ui.viewmodel.VideoPlayerViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

object ChillRoutes {
    const val HOME = "home"
    const val SHORTS = "shorts/{startIndex}"
    const val CREATE = "create/{mode}"
    const val SUBSCRIPTIONS = "subscriptions"
    const val PROFILE = "profile/{openCreateChannel}"
    const val PLAYER = "player/{videoId}"
    const val STORY = "story/{storyId}"
    const val CHANNEL = "channel/{channelId}"
    const val STUDIO = "studio"
    const val NOTIFICATIONS = "notifications"
    const val ADMIN = "admin"

    fun shorts(index: Int = 0) = "shorts/$index"
    fun create(mode: CreateMode = CreateMode.VIDEO) = "create/${mode.name}"
    fun profile(openCreateChannel: Boolean = false) = "profile/$openCreateChannel"
    fun player(videoId: String) = "player/$videoId"
    fun story(storyId: String) = "story/$storyId"
    fun channel(channelId: String) = "channel/$channelId"
}

private data class NavTabItem(
    val label: String,
    val basePrefix: String,
    val route: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val isCreate: Boolean = false
)

@Composable
fun ChillHubApp() {
    val auth = Firebase.auth
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    val user = currentUser
    var isGuestMode by remember { mutableStateOf(false) }

    LaunchedEffect(user?.uid) {
        if (user != null) {
            isGuestMode = false
        }
    }

    if (user == null && !isGuestMode) {
        AuthScreen(
            onAuthSuccess = {},
            onWatchAsGuest = { isGuestMode = true }
        )
    } else {
        val uid = user?.uid ?: ""
        val isGuest = user == null
        key(uid.ifBlank { "guest" }) {
            ChillHubSession(
                currentUserId = uid,
                isGuest = isGuest,
                onExitGuestToSignIn = { isGuestMode = false }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3WindowSizeClassApi::class)
@Composable
private fun ChillHubSession(
    currentUserId: String,
    isGuest: Boolean,
    onExitGuestToSignIn: () -> Unit
) {
    val context = LocalContext.current
    val activity = context as? Activity
    val widthSizeClass = if (activity != null) {
        calculateWindowSizeClass(activity).widthSizeClass
    } else {
        WindowWidthSizeClass.Compact
    }
    val isWideScreen = widthSizeClass != WindowWidthSizeClass.Compact

    val mainViewModel: MainViewModel = viewModel(
        key = currentUserId.ifBlank { "guest" },
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val db = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                MainViewModel(
                    currentUserId = currentUserId,
                    userChannelRepo = UserChannelRepository(db),
                    videoRepo = VideoRepository(db),
                    socialAdminRepo = SocialAdminRepository(db)
                )
            }
        }
    )

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: ChillRoutes.HOME

    val snackbarHostState = remember { SnackbarHostState() }
    val toastMessage by mainViewModel.toastMessage.collectAsStateWithLifecycle()
    var showSignInDialog by remember { mutableStateOf(false) }

    val guestGate: (() -> Unit) -> Unit = { action ->
        if (isGuest) {
            showSignInDialog = true
        } else {
            action()
        }
    }

    LaunchedEffect(toastMessage) {
        toastMessage?.let {
            snackbarHostState.showSnackbar(it)
            mainViewModel.clearToast()
        }
    }

    val userProfile by mainViewModel.userProfile.collectAsStateWithLifecycle()
    val myChannel by mainViewModel.myChannel.collectAsStateWithLifecycle()
    val publicChannels by mainViewModel.publicChannels.collectAsStateWithLifecycle()
    val publicVideosState by mainViewModel.publicVideosState.collectAsStateWithLifecycle()
    val myVideos by mainViewModel.myVideos.collectAsStateWithLifecycle()
    val activeStories by mainViewModel.activeStories.collectAsStateWithLifecycle()
    val subscriptions by mainViewModel.subscriptions.collectAsStateWithLifecycle()
    val mySubscribers by mainViewModel.mySubscribers.collectAsStateWithLifecycle()
    val notifications by mainViewModel.notifications.collectAsStateWithLifecycle()
    val playlists by mainViewModel.playlists.collectAsStateWithLifecycle()
    val categories by mainViewModel.categories.collectAsStateWithLifecycle()
    val searchQuery by mainViewModel.searchQuery.collectAsStateWithLifecycle()
    val searchSuggestions by mainViewModel.searchSuggestions.collectAsStateWithLifecycle()
    val selectedCategory by mainViewModel.selectedCategory.collectAsStateWithLifecycle()
    val uploadState by mainViewModel.uploadState.collectAsStateWithLifecycle()
    val isAdmin by mainViewModel.isAdmin.collectAsStateWithLifecycle()

    val adminUsers by mainViewModel.adminUsers.collectAsStateWithLifecycle()
    val adminChannels by mainViewModel.adminChannels.collectAsStateWithLifecycle()
    val adminVideos by mainViewModel.adminVideos.collectAsStateWithLifecycle()
    val adminReports by mainViewModel.adminReports.collectAsStateWithLifecycle()
    val adminCategories by mainViewModel.adminCategories.collectAsStateWithLifecycle()

    val publicVideos = (publicVideosState as? UiState.Success)?.data ?: emptyList()
    val shortsList = remember(publicVideos) {
        publicVideos.filter { VideoFormat.fromRaw(it.format) == VideoFormat.SHORT }
    }
    val unreadNotifs = remember(notifications) { notifications.count { !it.read } }

    val navTabs = remember {
        listOf(
            NavTabItem("Home", "home", ChillRoutes.HOME, Icons.Filled.Home, Icons.Outlined.Home),
            NavTabItem("Shorts", "shorts", ChillRoutes.shorts(0), Icons.Filled.Bolt, Icons.Outlined.Bolt),
            NavTabItem("Create", "create", ChillRoutes.create(CreateMode.VIDEO), Icons.Filled.Add, Icons.Filled.Add, isCreate = true),
            NavTabItem("Subs", "subscriptions", ChillRoutes.SUBSCRIPTIONS, Icons.Filled.Subscriptions, Icons.Outlined.Subscriptions),
            NavTabItem("Profile", "profile", ChillRoutes.profile(false), Icons.Filled.Person, Icons.Outlined.Person)
        )
    }

    val showPrimaryNav = navTabs.any { currentRoute.startsWith(it.basePrefix) }

    fun navigateToPrimaryTab(route: String) {
        navController.navigate(route) {
            popUpTo(ChillRoutes.HOME) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    Scaffold(
        containerColor = ChillBlack,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        contentWindowInsets = WindowInsets.safeDrawing,
        bottomBar = {
            if (!isWideScreen && showPrimaryNav) {
                NavigationBar(
                    containerColor = ChillSurface,
                    contentColor = ChillWhite,
                    windowInsets = WindowInsets.navigationBars
                ) {
                    navTabs.forEach { tab ->
                        val selected = currentRoute.startsWith(tab.basePrefix)
                        NavigationBarItem(
                            selected = selected,
                            onClick = { navigateToPrimaryTab(tab.route) },
                            icon = {
                                if (tab.isCreate) {
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .background(ChillCrimson),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = tab.selectedIcon,
                                            contentDescription = tab.label,
                                            tint = ChillWhite
                                        )
                                    }
                                } else {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                }
                            },
                            label = {
                                Text(tab.label, style = MaterialTheme.typography.labelSmall)
                            },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = ChillWhite,
                                selectedTextColor = ChillWhite,
                                unselectedIconColor = ChillMuted,
                                unselectedTextColor = ChillMuted,
                                indicatorColor = ChillCrimson.copy(alpha = 0.22f)
                            ),
                            modifier = Modifier.testTag("bottom_nav_${tab.basePrefix}")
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
                .background(ChillBlack)
        ) {
            if (isWideScreen && showPrimaryNav) {
                NavigationRail(
                    containerColor = ChillSurface,
                    contentColor = ChillWhite,
                    modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)
                ) {
                    navTabs.forEach { tab ->
                        val selected = currentRoute.startsWith(tab.basePrefix)
                        NavigationRailItem(
                            selected = selected,
                            onClick = { navigateToPrimaryTab(tab.route) },
                            icon = {
                                Icon(
                                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                    contentDescription = tab.label
                                )
                            },
                            label = { Text(tab.label) },
                            colors = NavigationRailItemDefaults.colors(
                                selectedIconColor = ChillCrimson,
                                selectedTextColor = ChillWhite,
                                unselectedIconColor = ChillMuted,
                                unselectedTextColor = ChillMuted,
                                indicatorColor = ChillCrimson.copy(alpha = 0.18f)
                            )
                        )
                    }
                }
            }

            NavHost(
                navController = navController,
                startDestination = ChillRoutes.HOME,
                modifier = Modifier.weight(1f)
            ) {
                composable(ChillRoutes.HOME) {
                    HomeScreen(
                        videosState = publicVideosState,
                        stories = activeStories,
                        categories = categories,
                        selectedCategory = selectedCategory,
                        searchQuery = searchQuery,
                        searchSuggestions = searchSuggestions,
                        unreadNotificationCount = unreadNotifs,
                        userProfile = userProfile,
                        isAdmin = isAdmin,
                        isWideScreen = isWideScreen,
                        isGuest = isGuest,
                        onSignInClick = onExitGuestToSignIn,
                        onSearchQueryChange = mainViewModel::setSearchQuery,
                        onCategorySelected = mainViewModel::setSelectedCategory,
                        onVideoClick = { vid -> navController.navigate(ChillRoutes.player(vid.id)) },
                        onShortClick = { _, index -> navController.navigate(ChillRoutes.shorts(index)) },
                        onChannelClick = { chId -> navController.navigate(ChillRoutes.channel(chId)) },
                        onStoryClick = { story -> navController.navigate(ChillRoutes.story(story.id)) },
                        onAddStoryClick = { guestGate { navController.navigate(ChillRoutes.create(CreateMode.STORY)) } },
                        onNotificationsClick = { guestGate { navController.navigate(ChillRoutes.NOTIFICATIONS) } },
                        onAdminClick = { guestGate { navController.navigate(ChillRoutes.ADMIN) } },
                        onUploadClick = { guestGate { navController.navigate(ChillRoutes.create(CreateMode.VIDEO)) } }
                    )
                }

                composable(
                    route = ChillRoutes.SHORTS,
                    arguments = listOf(navArgument("startIndex") { type = NavType.IntType })
                ) { entry ->
                    val startIdx = entry.arguments?.getInt("startIndex") ?: 0
                    ShortsScreen(
                        shorts = shortsList,
                        initialIndex = startIdx,
                        currentUserId = currentUserId,
                        channels = publicChannels,
                        subscriptions = subscriptions,
                        resolvePlayableUri = mainViewModel::resolvePlayableUri,
                        observeComments = mainViewModel::observeVideoComments,
                        onShortViewed = mainViewModel::recordShortView,
                        onLikeShort = mainViewModel::toggleShortReaction,
                        onAddComment = mainViewModel::addQuickComment,
                        onToggleSubscribe = mainViewModel::toggleSubscription,
                        onChannelClick = { chId -> navController.navigate(ChillRoutes.channel(chId)) },
                        onUploadShortClick = { guestGate { navController.navigate(ChillRoutes.create(CreateMode.SHORT)) } },
                        isGuest = isGuest,
                        onRequireSignIn = { showSignInDialog = true }
                    )
                }

                composable(
                    route = ChillRoutes.CREATE,
                    arguments = listOf(navArgument("mode") { type = NavType.StringType })
                ) { entry ->
                    val rawMode = entry.arguments?.getString("mode") ?: CreateMode.VIDEO.name
                    val mode = CreateMode.entries.firstOrNull { it.name == rawMode } ?: CreateMode.VIDEO
                    UploadScreen(
                        myChannel = myChannel,
                        categories = categories,
                        uploadState = uploadState,
                        initialMode = mode,
                        onCreateChannelClick = { navController.navigate(ChillRoutes.profile(true)) },
                        onUploadVideo = { t, d, c, tags, fmt, vis, lUri, rUrl, thUri ->
                            mainViewModel.uploadVideo(context, t, d, c, tags, fmt, vis, lUri, rUrl, thUri)
                        },
                        onUploadStory = { mediaType, lUri, rUrl, caption ->
                            mainViewModel.createStory(context, mediaType, lUri, rUrl, caption) {
                                navController.popBackStack()
                            }
                        },
                        onResetUploadState = mainViewModel::resetUploadState,
                        isGuest = isGuest,
                        onSignInClick = onExitGuestToSignIn
                    )
                }

                composable(ChillRoutes.SUBSCRIPTIONS) {
                    SubscriptionsScreen(
                        currentUserId = currentUserId,
                        subscriptions = subscriptions,
                        publicChannels = publicChannels,
                        videosState = publicVideosState,
                        onChannelClick = { chId -> navController.navigate(ChillRoutes.channel(chId)) },
                        onVideoClick = { vid ->
                            if (vid.isShortFormat) {
                                val idx = shortsList.indexOfFirst { it.id == vid.id }.coerceAtLeast(0)
                                navController.navigate(ChillRoutes.shorts(idx))
                            } else {
                                navController.navigate(ChillRoutes.player(vid.id))
                            }
                        },
                        onToggleSubscribe = { ch -> guestGate { mainViewModel.toggleSubscription(ch) } },
                        isGuest = isGuest,
                        onSignInClick = onExitGuestToSignIn
                    )
                }

                composable(
                    route = ChillRoutes.PROFILE,
                    arguments = listOf(navArgument("openCreateChannel") { type = NavType.BoolType })
                ) { entry ->
                    val openCreate = entry.arguments?.getBoolean("openCreateChannel") ?: false
                    ProfileScreen(
                        userProfile = userProfile,
                        myChannel = myChannel,
                        playlists = playlists,
                        allPublicVideos = publicVideos,
                        unreadNotificationCount = unreadNotifs,
                        isAdmin = isAdmin,
                        showCreateChannelInitially = openCreate,
                        onUpdateProfile = { name, bio, uri -> mainViewModel.updateProfile(context, name, bio, uri) },
                        onCreateChannel = { n, h, d, l, b -> mainViewModel.createChannel(context, n, h, d, l, b) },
                        onCreatePlaylist = { title, desc -> mainViewModel.createPlaylist(title, desc) },
                        onOpenChannel = { chId -> navController.navigate(ChillRoutes.channel(chId)) },
                        onOpenCreatorStudio = { navController.navigate(ChillRoutes.STUDIO) },
                        onOpenNotifications = { navController.navigate(ChillRoutes.NOTIFICATIONS) },
                        onOpenAdminPanel = { navController.navigate(ChillRoutes.ADMIN) },
                        onVideoClick = { vid -> navController.navigate(ChillRoutes.player(vid.id)) },
                        isGuest = isGuest,
                        onSignInClick = onExitGuestToSignIn
                    )
                }

                composable(
                    route = ChillRoutes.PLAYER,
                    arguments = listOf(navArgument("videoId") { type = NavType.StringType })
                ) { entry ->
                    val videoId = entry.arguments?.getString("videoId") ?: return@composable
                    val playerViewModel: VideoPlayerViewModel = viewModel(
                        key = "${currentUserId.ifBlank { "guest" }}_$videoId",
                        factory = viewModelFactory {
                            initializer {
                                val app = checkNotNull(this[APPLICATION_KEY])
                                val db = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                                VideoPlayerViewModel(
                                    videoId = videoId,
                                    currentUserId = currentUserId,
                                    videoRepo = VideoRepository(db),
                                    userChannelRepo = UserChannelRepository(db),
                                    socialAdminRepo = SocialAdminRepository(db)
                                )
                            }
                        }
                    )
                    VideoPlayerScreen(
                        viewModel = playerViewModel,
                        currentUserId = currentUserId,
                        userProfile = userProfile,
                        subscriptions = subscriptions,
                        playlists = playlists,
                        onBack = { navController.popBackStack() },
                        onChannelClick = { chId -> navController.navigate(ChillRoutes.channel(chId)) },
                        onToggleSubscription = { ch -> guestGate { mainViewModel.toggleSubscription(ch) } },
                        onToggleVideoInPlaylist = { pl, vidId -> guestGate { mainViewModel.toggleVideoInPlaylist(pl, vidId) } },
                        onCreatePlaylist = { t, d, vidId -> guestGate { mainViewModel.createPlaylist(t, d, vidId) } },
                        onShowToast = mainViewModel::showToast,
                        isGuest = isGuest,
                        onRequireSignIn = { showSignInDialog = true }
                    )
                }

                composable(
                    route = ChillRoutes.STORY,
                    arguments = listOf(navArgument("storyId") { type = NavType.StringType })
                ) { entry ->
                    val storyId = entry.arguments?.getString("storyId") ?: ""
                    StoryViewerScreen(
                        stories = activeStories,
                        initialStoryId = storyId,
                        currentUserId = currentUserId,
                        onRecordStoryView = mainViewModel::recordStoryView,
                        observeStoryViews = mainViewModel::observeStoryViews,
                        onClose = { navController.popBackStack() }
                    )
                }

                composable(
                    route = ChillRoutes.CHANNEL,
                    arguments = listOf(navArgument("channelId") { type = NavType.StringType })
                ) { entry ->
                    val channelId = entry.arguments?.getString("channelId") ?: ""
                    val channel = remember(publicChannels, myChannel, channelId) {
                        if (myChannel?.id == channelId) myChannel
                        else publicChannels.firstOrNull { it.id == channelId }
                    }
                    val isOwner = channel?.ownerId == currentUserId
                    val chVideos = remember(publicVideos, myVideos, channelId, isOwner) {
                        if (isOwner) myVideos.filter { it.channelId == channelId }
                        else publicVideos.filter { it.channelId == channelId }
                    }
                    val isSub = subscriptions.any { it.channelId == channelId }
                    ChannelScreen(
                        channel = channel,
                        channelVideos = chVideos,
                        playlists = playlists,
                        currentUserId = currentUserId,
                        isSubscribed = isSub,
                        onBack = { navController.popBackStack() },
                        onToggleSubscribe = { ch -> guestGate { mainViewModel.toggleSubscription(ch) } },
                        onOpenStudio = { navController.navigate(ChillRoutes.STUDIO) },
                        onVideoClick = { vid -> navController.navigate(ChillRoutes.player(vid.id)) },
                        onShortClick = { vid ->
                            val idx = shortsList.indexOfFirst { it.id == vid.id }.coerceAtLeast(0)
                            navController.navigate(ChillRoutes.shorts(idx))
                        },
                        onDeleteVideo = mainViewModel::deleteVideo,
                        isGuest = isGuest,
                        onRequireSignIn = { showSignInDialog = true }
                    )
                }

                composable(ChillRoutes.STUDIO) {
                    CreatorStudioScreen(
                        channel = myChannel,
                        myVideos = myVideos,
                        mySubscribers = mySubscribers,
                        categories = categories,
                        onBack = { navController.popBackStack() },
                        onUpdateVideo = mainViewModel::updateVideo,
                        onDeleteVideo = mainViewModel::deleteVideo,
                        onUpdateChannel = { id, n, d, l, b -> mainViewModel.updateChannel(context, id, n, d, l, b) }
                    )
                }

                composable(ChillRoutes.NOTIFICATIONS) {
                    NotificationsScreen(
                        notifications = notifications,
                        onBack = { navController.popBackStack() },
                        onMarkAllRead = mainViewModel::markAllNotificationsRead,
                        onNotificationClick = { notif ->
                            mainViewModel.markNotificationRead(notif.id)
                            when (NotificationType.fromRaw(notif.type)) {
                                NotificationType.SUBSCRIBER -> navController.navigate(ChillRoutes.channel(notif.targetId))
                                NotificationType.LIKE,
                                NotificationType.COMMENT,
                                NotificationType.NEW_VIDEO -> navController.navigate(ChillRoutes.player(notif.targetId))
                                NotificationType.STORY_VIEW -> navController.navigate(ChillRoutes.story(notif.targetId))
                            }
                        }
                    )
                }

                composable(ChillRoutes.ADMIN) {
                    AdminPanelScreen(
                        isAdmin = isAdmin,
                        users = adminUsers,
                        channels = adminChannels,
                        videos = adminVideos,
                        reports = adminReports,
                        categories = adminCategories,
                        onBack = { navController.popBackStack() },
                        onToggleUserSuspended = mainViewModel::setUserSuspended,
                        onToggleChannelSuspended = mainViewModel::setChannelSuspended,
                        onResolveReport = mainViewModel::resolveReport,
                        onUpsertCategory = mainViewModel::upsertCategory,
                        onDeleteCategory = mainViewModel::deleteCategory
                    )
                }
            }
        }
    }

    if (showSignInDialog) {
        AlertDialog(
            onDismissRequest = { showSignInDialog = false },
            containerColor = ChillSurface,
            title = {
                Text(
                    text = "Sign in to Chill Hub",
                    color = ChillWhite,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = "Sign in with Google to like, comment, subscribe, save playlists, and upload Videos, Shorts & Stories.",
                    color = ChillMuted
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showSignInDialog = false
                        onExitGuestToSignIn()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ChillCrimson),
                    modifier = Modifier.testTag("guest_dialog_signin_button")
                ) {
                    Text("Sign in with Google", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showSignInDialog = false },
                    modifier = Modifier.testTag("guest_dialog_keep_watching_button")
                ) {
                    Text("Keep Watching", color = ChillMuted)
                }
            }
        )
    }
}
