package com.example.ui.viewmodel

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.CategoryItem
import com.example.data.model.Channel
import com.example.data.model.NotificationItem
import com.example.data.model.Playlist
import com.example.data.model.ReactionType
import com.example.data.model.ReportItem
import com.example.data.model.ReportStatus
import com.example.data.model.Story
import com.example.data.model.StoryMediaType
import com.example.data.model.StoryView
import com.example.data.model.Subscription
import com.example.data.model.UiState
import com.example.data.model.UploadProgressState
import com.example.data.model.UserProfile
import com.example.data.model.Video
import com.example.data.model.VideoFormat
import com.example.data.model.VideoVisibility
import com.example.data.repository.SocialAdminRepository
import com.example.data.repository.UserChannelRepository
import com.example.data.repository.VideoRepository
import com.example.data.util.MediaUtils
import com.example.data.util.unwrapFirestoreError
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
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

@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModel(
    private val currentUserId: String,
    private val userChannelRepo: UserChannelRepository,
    private val videoRepo: VideoRepository,
    private val socialAdminRepo: SocialAdminRepository
) : ViewModel() {

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedCategory = MutableStateFlow("All")
    val selectedCategory: StateFlow<String> = _selectedCategory.asStateFlow()

    private val _uploadState = MutableStateFlow(UploadProgressState())
    val uploadState: StateFlow<UploadProgressState> = _uploadState.asStateFlow()

    private val _isAdmin = MutableStateFlow(false)
    val isAdmin: StateFlow<Boolean> = _isAdmin.asStateFlow()

    val isGuest: Boolean get() = currentUserId.isBlank()

    val userProfile: StateFlow<UserProfile?> = (
        if (currentUserId.isBlank()) flowOf(null)
        else userChannelRepo.observeUserProfile(currentUserId)
            .catch { error -> unwrapFirestoreError(error); emit(null) }
        ).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    val myChannel: StateFlow<Channel?> = (
        if (currentUserId.isBlank()) flowOf(null)
        else userChannelRepo.observeMyChannel(currentUserId)
            .catch { error -> unwrapFirestoreError(error); emit(null) }
        ).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    val publicChannels: StateFlow<List<Channel>> = userChannelRepo.observePublicChannels()
        .catch { error -> unwrapFirestoreError(error); emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val publicVideosState: StateFlow<UiState<List<Video>>> = videoRepo.observePublicVideos()
        .map<List<Video>, UiState<List<Video>>> { UiState.Success(it) }
        .catch { error ->
            val root = unwrapFirestoreError(error)
            emit(UiState.Error(root.message ?: "Failed to load videos"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val myVideos: StateFlow<List<Video>> = (
        if (currentUserId.isBlank()) flowOf(emptyList())
        else videoRepo.observeMyVideos(currentUserId)
            .catch { error -> unwrapFirestoreError(error); emit(emptyList()) }
        ).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val activeStories: StateFlow<List<Story>> = socialAdminRepo.observeActiveStories()
        .catch { error -> unwrapFirestoreError(error); emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val subscriptions: StateFlow<List<Subscription>> = (
        if (currentUserId.isBlank()) flowOf(emptyList())
        else userChannelRepo.observeSubscriptions(currentUserId)
            .catch { error -> unwrapFirestoreError(error); emit(emptyList()) }
        ).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val mySubscribers: StateFlow<List<Subscription>> = (
        if (currentUserId.isBlank()) flowOf(emptyList())
        else userChannelRepo.observeMyChannelSubscribers(currentUserId)
            .catch { error -> unwrapFirestoreError(error); emit(emptyList()) }
        ).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val notifications: StateFlow<List<NotificationItem>> = (
        if (currentUserId.isBlank()) flowOf(emptyList())
        else socialAdminRepo.observeNotifications(currentUserId)
            .catch { error -> unwrapFirestoreError(error); emit(emptyList()) }
        ).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val playlists: StateFlow<List<Playlist>> = (
        if (currentUserId.isBlank()) flowOf(emptyList())
        else videoRepo.observePlaylists(currentUserId)
            .catch { error -> unwrapFirestoreError(error); emit(emptyList()) }
        ).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val categories: StateFlow<List<String>> = socialAdminRepo.observeEnabledCategories()
        .catch { error -> unwrapFirestoreError(error); emit(SocialAdminRepository.DEFAULT_CATEGORIES) }
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000L),
            SocialAdminRepository.DEFAULT_CATEGORIES
        )

    // Live Search Suggestions
    val searchSuggestions: StateFlow<List<String>> = combine(
        _searchQuery,
        publicVideosState,
        publicChannels
    ) { query, videosUi, channels ->
        val q = query.trim().lowercase()
        if (q.isBlank()) return@combine emptyList()
        val videos = (videosUi as? UiState.Success)?.data ?: emptyList()
        val titleMatches = videos.map { it.title }.filter { it.lowercase().contains(q) }
        val tagMatches = videos.flatMap { it.tags }.filter { it.lowercase().contains(q) }
        val channelMatches = channels.map { it.name }.filter { it.lowercase().contains(q) }
        (titleMatches + channelMatches + tagMatches).distinct().take(6)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    // Admin Flows (only active when _isAdmin is true)
    val adminUsers: StateFlow<List<UserProfile>> = _isAdmin
        .flatMapLatest { admin ->
            if (!admin) flowOf(emptyList())
            else socialAdminRepo.observeAllUsersAdmin().catch { unwrapFirestoreError(it); emit(emptyList()) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val adminChannels: StateFlow<List<Channel>> = _isAdmin
        .flatMapLatest { admin ->
            if (!admin) flowOf(emptyList())
            else socialAdminRepo.observeAllChannelsAdmin().catch { unwrapFirestoreError(it); emit(emptyList()) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val adminVideos: StateFlow<List<Video>> = _isAdmin
        .flatMapLatest { admin ->
            if (!admin) flowOf(emptyList())
            else socialAdminRepo.observeAllVideosAdmin().catch { unwrapFirestoreError(it); emit(emptyList()) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val adminReports: StateFlow<List<ReportItem>> = _isAdmin
        .flatMapLatest { admin ->
            if (!admin) flowOf(emptyList())
            else socialAdminRepo.observeAllReportsAdmin().catch { unwrapFirestoreError(it); emit(emptyList()) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val adminCategories: StateFlow<List<CategoryItem>> = _isAdmin
        .flatMapLatest { admin ->
            if (!admin) flowOf(emptyList())
            else socialAdminRepo.observeAllCategoriesAdmin().catch { unwrapFirestoreError(it); emit(emptyList()) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    init {
        if (currentUserId.isNotBlank()) {
            viewModelScope.launch {
                Firebase.auth.currentUser?.let { user ->
                    userChannelRepo.ensureUserProfile(user)
                }
                _isAdmin.value = socialAdminRepo.checkIsAdmin()
            }
        }
    }

    fun clearToast() {
        _toastMessage.value = null
    }

    fun showToast(msg: String) {
        _toastMessage.value = msg
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setSelectedCategory(category: String) {
        _selectedCategory.value = category
    }

    fun updateProfile(
        context: Context,
        username: String,
        bio: String,
        newAvatarUri: Uri?
    ) {
        viewModelScope.launch {
            val avatarData = newAvatarUri?.let {
                MediaUtils.compressUriToBase64DataUri(context, it, maxDimension = 400)
            }
            userChannelRepo.updateUserProfile(username, bio, avatarData)
                .onSuccess { _toastMessage.value = "Profile updated" }
                .onFailure { _toastMessage.value = it.message ?: "Failed to update profile" }
        }
    }

    fun createChannel(
        context: Context,
        name: String,
        handle: String,
        description: String,
        logoUri: Uri?,
        bannerUri: Uri?,
        onSuccess: (Channel) -> Unit = {}
    ) {
        viewModelScope.launch {
            val logo = logoUri?.let { MediaUtils.compressUriToBase64DataUri(context, it, 400) }
            val banner = bannerUri?.let { MediaUtils.compressUriToBase64DataUri(context, it, 800) }
            userChannelRepo.createChannel(name, handle, description, logo, banner)
                .onSuccess { ch ->
                    _toastMessage.value = "Channel @${ch.handle} created!"
                    onSuccess(ch)
                }
                .onFailure { _toastMessage.value = it.message ?: "Could not create channel" }
        }
    }

    fun updateChannel(
        context: Context,
        channelId: String,
        name: String,
        description: String,
        logoUri: Uri?,
        bannerUri: Uri?
    ) {
        viewModelScope.launch {
            val logo = logoUri?.let { MediaUtils.compressUriToBase64DataUri(context, it, 400) }
            val banner = bannerUri?.let { MediaUtils.compressUriToBase64DataUri(context, it, 800) }
            userChannelRepo.updateChannel(channelId, name, description, logo, banner)
                .onSuccess { _toastMessage.value = "Channel customization saved" }
                .onFailure { _toastMessage.value = it.message ?: "Failed to update channel" }
        }
    }

    fun toggleSubscription(channel: Channel) {
        viewModelScope.launch {
            userChannelRepo.toggleSubscription(channel, userProfile.value)
                .onSuccess { subscribed ->
                    _toastMessage.value = if (subscribed) "Subscribed to ${channel.name}" else "Unsubscribed"
                }
                .onFailure { _toastMessage.value = it.message ?: "Subscription action failed" }
        }
    }

    fun uploadVideo(
        context: Context,
        title: String,
        description: String,
        category: String,
        tagsRaw: String,
        format: VideoFormat,
        visibility: VideoVisibility,
        localVideoUri: Uri?,
        remoteVideoUrl: String,
        customThumbnailUri: Uri?
    ) {
        val channel = myChannel.value
        if (channel == null) {
            _toastMessage.value = "Create your channel first before uploading"
            return
        }
        viewModelScope.launch {
            _uploadState.value = UploadProgressState(active = true, progress = 0.05f, stageLabel = "Starting upload...")
            val tags = tagsRaw.split(",").map { it.trim() }.filter { it.isNotEmpty() }
            val subIds = mySubscribers.value.map { it.subscriberId }
            val result = videoRepo.uploadVideo(
                context = context,
                channel = channel,
                title = title,
                description = description,
                category = category,
                tags = tags,
                format = format,
                visibility = visibility,
                localVideoUri = localVideoUri,
                remoteVideoUrl = remoteVideoUrl,
                customThumbnailUri = customThumbnailUri,
                subscriberIdsToNotify = subIds,
                onProgress = { pct, label ->
                    _uploadState.value = UploadProgressState(
                        active = true,
                        progress = pct,
                        stageLabel = label
                    )
                }
            )
            result.onSuccess { vid ->
                _uploadState.value = UploadProgressState(
                    active = false,
                    progress = 1f,
                    stageLabel = "Uploaded!",
                    completedVideoId = vid.id
                )
                _toastMessage.value = "${if (format == VideoFormat.SHORT) "Short" else "Video"} published!"
            }.onFailure { err ->
                _uploadState.value = UploadProgressState(
                    active = false,
                    progress = 0f,
                    error = err.message ?: "Upload failed"
                )
                _toastMessage.value = err.message ?: "Upload failed"
            }
        }
    }

    fun resetUploadState() {
        _uploadState.value = UploadProgressState()
    }

    fun updateVideo(
        videoId: String,
        title: String,
        description: String,
        category: String,
        tagsRaw: String,
        visibility: VideoVisibility
    ) {
        viewModelScope.launch {
            val tags = tagsRaw.split(",").map { it.trim() }.filter { it.isNotEmpty() }
            videoRepo.updateVideo(videoId, title, description, category, tags, visibility, null)
                .onSuccess { _toastMessage.value = "Video updated" }
                .onFailure { _toastMessage.value = it.message ?: "Update failed" }
        }
    }

    fun deleteVideo(videoId: String) {
        viewModelScope.launch {
            videoRepo.deleteVideo(videoId)
                .onSuccess { _toastMessage.value = "Video deleted" }
                .onFailure { _toastMessage.value = it.message ?: "Delete failed" }
        }
    }

    fun createStory(
        context: Context,
        mediaType: StoryMediaType,
        localMediaUri: Uri?,
        remoteMediaUrl: String,
        caption: String,
        onComplete: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _uploadState.value = UploadProgressState(active = true, progress = 0.3f, stageLabel = "Publishing story...")
            val mediaPayload: String? = if (localMediaUri != null) {
                if (mediaType == StoryMediaType.PHOTO) {
                    MediaUtils.compressUriToBase64DataUri(context, localMediaUri, 960)
                } else {
                    val copied = MediaUtils.copyVideoToLocalCache(context, localMediaUri, "story_${System.currentTimeMillis()}")
                    copied?.let { Uri.fromFile(it).toString() }
                }
            } else {
                remoteMediaUrl.trim().takeIf { MediaUtils.isSafeMediaUrl(it) }
            }
            if (mediaPayload.isNullOrBlank()) {
                _uploadState.value = UploadProgressState(active = false, error = "Invalid story media")
                _toastMessage.value = "Select a photo/video or valid URL for your story"
                return@launch
            }
            socialAdminRepo.createStory(
                channel = myChannel.value,
                profile = userProfile.value,
                mediaType = mediaType,
                mediaUrlOrData = mediaPayload,
                caption = caption
            ).onSuccess {
                _uploadState.value = UploadProgressState(active = false, progress = 1f, stageLabel = "Story live!")
                _toastMessage.value = "Story shared (live for 24h)"
                onComplete()
            }.onFailure { err ->
                _uploadState.value = UploadProgressState(active = false, error = err.message)
                _toastMessage.value = err.message ?: "Failed to post story"
            }
        }
    }

    fun recordStoryView(story: Story) {
        if (currentUserId.isBlank()) return
        viewModelScope.launch {
            socialAdminRepo.recordStoryView(story, userProfile.value)
        }
    }

    fun observeStoryViews(storyId: String, ownerId: String): Flow<List<StoryView>> =
        if (currentUserId.isBlank() || ownerId.isBlank()) flowOf(emptyList())
        else socialAdminRepo.observeStoryViews(storyId, ownerId)
            .catch { unwrapFirestoreError(it); emit(emptyList()) }

    fun toggleShortReaction(video: Video) {
        if (currentUserId.isBlank()) return
        viewModelScope.launch {
            videoRepo.toggleReaction(video, ReactionType.LIKE, userProfile.value)
                .onFailure { _toastMessage.value = it.message ?: "Reaction failed" }
        }
    }

    fun addQuickComment(video: Video, text: String) {
        if (currentUserId.isBlank()) return
        viewModelScope.launch {
            videoRepo.addComment(video, userProfile.value, text)
                .onSuccess { _toastMessage.value = "Comment posted" }
                .onFailure { _toastMessage.value = it.message ?: "Failed to comment" }
        }
    }

    fun observeVideoComments(video: Video) =
        videoRepo.observeComments(video).catch { unwrapFirestoreError(it); emit(emptyList()) }

    fun recordShortView(video: Video) {
        if (currentUserId.isBlank()) return
        viewModelScope.launch {
            videoRepo.recordViewAndWatchTime(video, incrementView = true, watchedSeconds = 5L)
        }
    }

    suspend fun resolvePlayableUri(context: Context, video: Video): Uri? =
        videoRepo.resolvePlayableUri(context, video)

    fun createPlaylist(title: String, description: String, initialVideoId: String? = null) {
        viewModelScope.launch {
            videoRepo.createPlaylist(title, description, initialVideoId)
                .onSuccess { _toastMessage.value = "Playlist \"${it.title}\" created" }
                .onFailure { _toastMessage.value = it.message ?: "Could not create playlist" }
        }
    }

    fun toggleVideoInPlaylist(playlist: Playlist, videoId: String) {
        viewModelScope.launch {
            videoRepo.toggleVideoInPlaylist(playlist, videoId)
                .onSuccess { added ->
                    _toastMessage.value = if (added) "Saved to ${playlist.title}" else "Removed from ${playlist.title}"
                }
                .onFailure { _toastMessage.value = it.message ?: "Playlist update failed" }
        }
    }

    fun markNotificationRead(notifId: String) {
        viewModelScope.launch {
            socialAdminRepo.markNotificationRead(currentUserId, notifId)
        }
    }

    fun markAllNotificationsRead() {
        viewModelScope.launch {
            socialAdminRepo.markAllNotificationsRead(currentUserId, notifications.value)
                .onSuccess { _toastMessage.value = "All notifications marked read" }
        }
    }

    fun submitReport(targetType: String, targetId: String, targetTitle: String, reason: String) {
        viewModelScope.launch {
            socialAdminRepo.submitReport(targetType, targetId, targetTitle, reason)
                .onSuccess { _toastMessage.value = "Report submitted for admin review" }
                .onFailure { _toastMessage.value = it.message ?: "Could not submit report" }
        }
    }

    // Admin actions
    fun setUserSuspended(userId: String, suspended: Boolean) {
        viewModelScope.launch {
            socialAdminRepo.setUserSuspended(userId, suspended)
                .onSuccess { _toastMessage.value = if (suspended) "User suspended" else "User restored" }
                .onFailure { _toastMessage.value = it.message ?: "Action failed" }
        }
    }

    fun setChannelSuspended(channelId: String, suspended: Boolean) {
        viewModelScope.launch {
            socialAdminRepo.setChannelSuspended(channelId, suspended)
                .onSuccess { _toastMessage.value = if (suspended) "Channel suspended" else "Channel restored" }
                .onFailure { _toastMessage.value = it.message ?: "Action failed" }
        }
    }

    fun resolveReport(report: ReportItem, status: ReportStatus, removeContent: Boolean) {
        viewModelScope.launch {
            socialAdminRepo.resolveReport(report, status, removeContent)
                .onSuccess {
                    _toastMessage.value = if (removeContent) "Content removed & report resolved" else "Report updated"
                }
                .onFailure { _toastMessage.value = it.message ?: "Moderation action failed" }
        }
    }

    fun upsertCategory(name: String, enabled: Boolean, sortOrder: Long) {
        viewModelScope.launch {
            socialAdminRepo.upsertCategory(name, enabled, sortOrder)
                .onSuccess { _toastMessage.value = "Category \"$name\" saved" }
                .onFailure { _toastMessage.value = it.message ?: "Category update failed" }
        }
    }

    fun deleteCategory(categoryId: String) {
        viewModelScope.launch {
            socialAdminRepo.deleteCategory(categoryId)
                .onSuccess { _toastMessage.value = "Category deleted" }
                .onFailure { _toastMessage.value = it.message ?: "Delete failed" }
        }
    }
}
