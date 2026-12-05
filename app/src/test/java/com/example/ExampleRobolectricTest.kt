package com.example

import android.content.Context
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.CategoryItem
import com.example.data.model.Channel
import com.example.data.model.NotificationItem
import com.example.data.model.NotificationType
import com.example.data.model.ReportItem
import com.example.data.model.ReportStatus
import com.example.data.model.UiState
import com.example.data.model.UploadProgressState
import com.example.data.model.UserProfile
import com.example.data.model.Video
import com.example.data.model.VideoFormat
import com.example.data.model.VideoVisibility
import com.example.ui.screens.AdminPanelScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.ChannelScreen
import com.example.ui.screens.CreateMode
import com.example.ui.screens.CreatorStudioScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.NotificationsScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.SubscriptionsScreen
import com.example.ui.screens.UploadScreen
import com.example.ui.theme.ChillHubTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h915dp-xxhdpi")
class ExampleRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `read chill hub strings from application context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("Chill Hub", context.getString(R.string.app_name))
        assertTrue(context.getString(R.string.firestore_database_id).isNotBlank())
    }

    @Test
    fun `home screen displays feed filters category and live search`() {
        val sampleVideos = listOf(
            Video(
                id = "v1",
                ownerId = "u1",
                channelId = "c1",
                channelName = "Pixel Pulse",
                channelHandle = "pixelpulse",
                title = "Kotlin Multiplatform Deep Dive",
                category = "Tech",
                format = VideoFormat.VIDEO.name,
                viewsCount = 1200L
            ),
            Video(
                id = "v2",
                ownerId = "u2",
                channelId = "c2",
                channelName = "Synth Wave",
                channelHandle = "synthwave",
                title = "Midnight Analog Session",
                category = "Music",
                format = VideoFormat.VIDEO.name,
                viewsCount = 5400L
            )
        )
        var selectedCategory by mutableStateOf("All")
        var searchQuery by mutableStateOf("")

        composeRule.setContent {
            ChillHubTheme {
                HomeScreen(
                    videosState = UiState.Success(sampleVideos),
                    stories = emptyList(),
                    categories = listOf("Tech", "Music"),
                    selectedCategory = selectedCategory,
                    searchQuery = searchQuery,
                    searchSuggestions = if (searchQuery.isNotBlank()) listOf("Kotlin Multiplatform Deep Dive") else emptyList(),
                    unreadNotificationCount = 2,
                    userProfile = UserProfile(userId = "u1", username = "Alex"),
                    isAdmin = true,
                    isWideScreen = false,
                    onSearchQueryChange = { searchQuery = it },
                    onCategorySelected = { selectedCategory = it },
                    onVideoClick = {},
                    onShortClick = { _, _ -> },
                    onChannelClick = {},
                    onStoryClick = {},
                    onAddStoryClick = {},
                    onNotificationsClick = {},
                    onAdminClick = {},
                    onUploadClick = {}
                )
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("home_admin_button").assertIsDisplayed()
        composeRule.onAllNodesWithText("Kotlin Multiplatform Deep Dive").onFirst().assertExists()
        composeRule.onAllNodesWithText("Midnight Analog Session").onFirst().assertExists()

        // Filter by Tech category
        composeRule.onNodeWithTag("category_chip_Tech").performClick()
        composeRule.waitForIdle()
        assertEquals("Tech", selectedCategory)
        composeRule.onAllNodesWithText("Kotlin Multiplatform Deep Dive").onFirst().assertExists()
        composeRule.onAllNodesWithText("Midnight Analog Session").assertCountEquals(0)

        // Reset category and open live search
        composeRule.onNodeWithTag("category_chip_All").performClick()
        composeRule.onNodeWithTag("home_search_toggle").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("home_search_input").performTextInput("Midnight")
        composeRule.waitForIdle()
        assertEquals("Midnight", searchQuery)
        composeRule.onAllNodesWithText("Midnight Analog Session").onFirst().assertExists()
    }

    @Test
    fun `upload screen switches modes and submits video url payload`() {
        val channel = Channel(id = "ch1", ownerId = "u1", name = "Studio One", handle = "studioone")
        var capturedTitle = ""
        var capturedFormat: VideoFormat? = null
        var capturedVisibility: VideoVisibility? = null
        var capturedUrl = ""

        composeRule.setContent {
            ChillHubTheme {
                UploadScreen(
                    myChannel = channel,
                    categories = listOf("Tech", "Gaming"),
                    uploadState = UploadProgressState(),
                    initialMode = CreateMode.VIDEO,
                    onCreateChannelClick = {},
                    onUploadVideo = { title, _, _, _, format, visibility, _: Uri?, remoteUrl, _ ->
                        capturedTitle = title
                        capturedFormat = format
                        capturedVisibility = visibility
                        capturedUrl = remoteUrl
                    },
                    onUploadStory = { _, _, _, _ -> },
                    onResetUploadState = {}
                )
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("create_mode_SHORT").performClick()
        composeRule.onNodeWithText("PC / Cloud URL").performClick()
        composeRule.onNodeWithTag("remote_video_url_input")
            .performTextInput("https://cdn.example.com/clip.mp4")
        composeRule.onNodeWithTag("upload_title_input").performScrollTo().performTextInput("Vertical Skate Reel")
        composeRule.onNodeWithTag("visibility_UNLISTED").performScrollTo().performClick()
        composeRule.onNodeWithTag("publish_video_button").performScrollTo().performClick()
        composeRule.waitForIdle()

        assertEquals("Vertical Skate Reel", capturedTitle)
        assertEquals(VideoFormat.SHORT, capturedFormat)
        assertEquals(VideoVisibility.UNLISTED, capturedVisibility)
        assertEquals("https://cdn.example.com/clip.mp4", capturedUrl)
    }

    @Test
    fun `creator studio displays metrics and switches tabs`() {
        val channel = Channel(
            id = "ch1",
            ownerId = "u1",
            name = "CineCraft",
            handle = "cinecraft",
            subscriberCount = 420L,
            totalViews = 9500L,
            totalWatchSeconds = 7200L
        )
        val videos = listOf(
            Video(id = "v1", ownerId = "u1", title = "Color Grading 101", viewsCount = 9500L, likesCount = 310L)
        )

        composeRule.setContent {
            ChillHubTheme {
                CreatorStudioScreen(
                    channel = channel,
                    myVideos = videos,
                    mySubscribers = emptyList(),
                    categories = listOf("Cinema"),
                    onBack = {},
                    onUpdateVideo = { _, _, _, _, _, _ -> },
                    onDeleteVideo = {},
                    onUpdateChannel = { _, _, _, _, _ -> }
                )
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithText("9.5K").assertIsDisplayed()
        composeRule.onNodeWithText("Color Grading 101").assertExists()
        composeRule.onNodeWithTag("studio_tab_1").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Color Grading 101").assertIsDisplayed()
        composeRule.onNodeWithTag("studio_tab_3").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("studio_save_channel_button").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `admin panel resolves reported videos`() {
        var resolved = false

        composeRule.setContent {
            ChillHubTheme {
                AdminPanelScreen(
                    isAdmin = true,
                    users = listOf(UserProfile(id = "u1", userId = "u1", username = "CreatorOne")),
                    channels = listOf(Channel(id = "c1", ownerId = "u1", name = "CreatorOne TV", handle = "creatorone")),
                    videos = listOf(Video(id = "v1", title = "Sample Clip", format = VideoFormat.VIDEO.name)),
                    reports = listOf(
                        ReportItem(
                            id = "r1",
                            reporterId = "u2",
                            targetType = "VIDEO",
                            targetId = "v1",
                            targetTitle = "Sample Clip",
                            reason = "Spam link",
                            status = ReportStatus.PENDING.name
                        )
                    ),
                    categories = listOf(CategoryItem(id = "tech", name = "Tech", enabled = true, sortOrder = 0L)),
                    onBack = {},
                    onToggleUserSuspended = { _, _ -> },
                    onToggleChannelSuspended = { _, _ -> },
                    onResolveReport = { _, _, _ -> resolved = true },
                    onUpsertCategory = { _, _, _ -> },
                    onDeleteCategory = {}
                )
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("admin_tab_1").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Sample Clip").assertIsDisplayed()
        composeRule.onNodeWithText("Dismiss").performClick()
        composeRule.waitForIdle()
        assertTrue(resolved)
    }

    @Test
    fun `notifications screen displays items and triggers mark all read`() {
        var markedAll = false

        composeRule.setContent {
            ChillHubTheme {
                NotificationsScreen(
                    notifications = listOf(
                        NotificationItem(
                            id = "n1",
                            recipientId = "u1",
                            actorId = "u2",
                            actorName = "Maya",
                            type = NotificationType.SUBSCRIBER.name,
                            message = "Maya subscribed to your channel",
                            read = false
                        )
                    ),
                    onBack = {},
                    onMarkAllRead = { markedAll = true },
                    onNotificationClick = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Maya subscribed to your channel").assertIsDisplayed()
        composeRule.onNodeWithTag("notifications_mark_all_read").performClick()
        composeRule.waitForIdle()
        assertTrue(markedAll)
    }

    @Test
    fun `auth screen exposes watch as guest button and triggers callback`() {
        var guestClicked = false

        composeRule.setContent {
            ChillHubTheme {
                AuthScreen(
                    onAuthSuccess = {},
                    onWatchAsGuest = { guestClicked = true }
                )
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("google_sign_in_button").assertIsDisplayed()
        composeRule.onNodeWithTag("watch_as_guest_button").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        assertTrue(guestClicked)
    }

    @Test
    fun `home screen in guest mode shows sign in button instead of notifications and browses public feed`() {
        var signInTriggered = false
        val sampleVideos = listOf(
            Video(
                id = "v1",
                ownerId = "u1",
                channelId = "c1",
                channelName = "Pixel Pulse",
                channelHandle = "pixelpulse",
                title = "Public Guest Video",
                category = "Tech",
                format = VideoFormat.VIDEO.name,
                viewsCount = 500L
            )
        )

        composeRule.setContent {
            ChillHubTheme {
                HomeScreen(
                    videosState = UiState.Success(sampleVideos),
                    stories = emptyList(),
                    categories = listOf("Tech"),
                    selectedCategory = "All",
                    searchQuery = "",
                    searchSuggestions = emptyList(),
                    unreadNotificationCount = 0,
                    userProfile = null,
                    isAdmin = false,
                    isWideScreen = false,
                    isGuest = true,
                    onSignInClick = { signInTriggered = true },
                    onSearchQueryChange = {},
                    onCategorySelected = {},
                    onVideoClick = {},
                    onShortClick = { _, _ -> },
                    onChannelClick = {},
                    onStoryClick = {},
                    onAddStoryClick = {},
                    onNotificationsClick = {},
                    onAdminClick = {},
                    onUploadClick = {}
                )
            }
        }

        composeRule.waitForIdle()
        composeRule.onAllNodesWithText("Public Guest Video").onFirst().assertExists()
        composeRule.onNodeWithTag("home_notifications_button").assertDoesNotExist()
        composeRule.onNodeWithTag("home_guest_signin_button").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        assertTrue(signInTriggered)
    }

    @Test
    fun `upload screen in guest mode displays sign in prompt`() {
        var uploadSignIn = false

        composeRule.setContent {
            ChillHubTheme {
                UploadScreen(
                    myChannel = null,
                    categories = listOf("Tech"),
                    uploadState = UploadProgressState(),
                    onCreateChannelClick = {},
                    onUploadVideo = { _, _, _, _, _, _, _, _, _ -> },
                    onUploadStory = { _, _, _, _ -> },
                    onResetUploadState = {},
                    isGuest = true,
                    onSignInClick = { uploadSignIn = true }
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("guest_upload_signin_button").assertIsDisplayed().performClick()
        assertTrue(uploadSignIn)
    }

    @Test
    fun `subscriptions screen in guest mode displays sign in prompt and creators`() {
        var subsSignIn = false

        composeRule.setContent {
            ChillHubTheme {
                SubscriptionsScreen(
                    currentUserId = "",
                    subscriptions = emptyList(),
                    publicChannels = listOf(Channel(id = "c1", ownerId = "u1", name = "Synth Wave", handle = "synthwave")),
                    videosState = UiState.Success(emptyList()),
                    onChannelClick = {},
                    onVideoClick = {},
                    onToggleSubscribe = {},
                    isGuest = true,
                    onSignInClick = { subsSignIn = true }
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Creators to Follow").assertIsDisplayed()
        composeRule.onNodeWithTag("guest_subs_signin_button").assertIsDisplayed().performClick()
        assertTrue(subsSignIn)
    }

    @Test
    fun `profile screen in guest mode displays watching as guest card`() {
        var profileSignIn = false

        composeRule.setContent {
            ChillHubTheme {
                ProfileScreen(
                    userProfile = null,
                    myChannel = null,
                    playlists = emptyList(),
                    allPublicVideos = emptyList(),
                    unreadNotificationCount = 0,
                    isAdmin = false,
                    onUpdateProfile = { _, _, _ -> },
                    onCreateChannel = { _, _, _, _, _ -> },
                    onCreatePlaylist = { _, _ -> },
                    onOpenChannel = {},
                    onOpenCreatorStudio = {},
                    onOpenNotifications = {},
                    onOpenAdminPanel = {},
                    onVideoClick = {},
                    isGuest = true,
                    onSignInClick = { profileSignIn = true }
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Watching as Guest").assertIsDisplayed()
        composeRule.onNodeWithTag("guest_profile_signin_button").assertIsDisplayed().performClick()
        assertTrue(profileSignIn)
    }

    @Test
    fun `channel screen in guest mode gates subscribe button with sign in prompt`() {
        var requireSignInCalled = false

        composeRule.setContent {
            ChillHubTheme {
                ChannelScreen(
                    channel = Channel(id = "c1", ownerId = "u1", name = "CineCraft", handle = "cinecraft"),
                    channelVideos = emptyList(),
                    playlists = emptyList(),
                    currentUserId = "",
                    isSubscribed = false,
                    onBack = {},
                    onToggleSubscribe = {},
                    onOpenStudio = {},
                    onVideoClick = {},
                    onShortClick = {},
                    onDeleteVideo = {},
                    isGuest = true,
                    onRequireSignIn = { requireSignInCalled = true }
                )
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("channel_subscribe_button").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        assertTrue(requireSignInCalled)
    }
}
