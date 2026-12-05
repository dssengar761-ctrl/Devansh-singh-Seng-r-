package com.example.ui.viewmodel

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.Channel
import com.example.data.model.Comment
import com.example.data.model.ReactionType
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.data.model.Video
import com.example.data.repository.SocialAdminRepository
import com.example.data.repository.UserChannelRepository
import com.example.data.repository.VideoRepository
import com.example.data.util.unwrapFirestoreError
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class VideoPlayerViewModel(
    private val videoId: String,
    private val currentUserId: String,
    private val videoRepo: VideoRepository,
    private val userChannelRepo: UserChannelRepository,
    private val socialAdminRepo: SocialAdminRepository
) : ViewModel() {

    private val _videoState = MutableStateFlow<UiState<Video>>(UiState.Loading)
    val videoState: StateFlow<UiState<Video>> = _videoState.asStateFlow()

    private val _channel = MutableStateFlow<Channel?>(null)
    val channel: StateFlow<Channel?> = _channel.asStateFlow()

    private val _playableUri = MutableStateFlow<Uri?>(null)
    val playableUri: StateFlow<Uri?> = _playableUri.asStateFlow()

    private val _mediaError = MutableStateFlow<String?>(null)
    val mediaError: StateFlow<String?> = _mediaError.asStateFlow()

    private val _feedback = MutableStateFlow<String?>(null)
    val feedback: StateFlow<String?> = _feedback.asStateFlow()

    private var viewRecorded = false

    val reaction: StateFlow<ReactionType?> = (
        if (currentUserId.isBlank()) flowOf(null)
        else videoRepo.observeReaction(videoId, currentUserId)
            .catch { unwrapFirestoreError(it); emit(null) }
        ).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    val comments: StateFlow<List<Comment>> = _videoState
        .flatMapLatest { state ->
            val video = (state as? UiState.Success)?.data
            if (video == null) flowOf(emptyList())
            else videoRepo.observeComments(video).catch { unwrapFirestoreError(it); emit(emptyList()) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    fun load(context: Context) {
        viewModelScope.launch {
            _videoState.value = UiState.Loading
            videoRepo.getVideo(videoId)
                .onSuccess { video ->
                    if (video == null) {
                        _videoState.value = UiState.Error("Video no longer exists or is private")
                        return@onSuccess
                    }
                    _videoState.value = UiState.Success(video)
                    userChannelRepo.getChannel(video.channelId).onSuccess { _channel.value = it }

                    val resolved = videoRepo.resolvePlayableUri(context, video)
                    if (resolved != null) {
                        _playableUri.value = resolved
                        _mediaError.value = null
                    } else {
                        _mediaError.value = "Media stream could not be resolved"
                    }

                    if (!viewRecorded && currentUserId.isNotBlank()) {
                        viewRecorded = true
                        videoRepo.recordViewAndWatchTime(video, incrementView = true, watchedSeconds = 0L)
                        _videoState.value = UiState.Success(video.copy(viewsCount = video.viewsCount + 1L))
                    }
                }
                .onFailure { err ->
                    _videoState.value = UiState.Error(err.message ?: "Failed to load video")
                }
        }
    }

    fun recordWatchChunk(seconds: Long) {
        if (currentUserId.isBlank()) return
        val video = (_videoState.value as? UiState.Success)?.data ?: return
        if (seconds <= 0L) return
        viewModelScope.launch {
            videoRepo.recordViewAndWatchTime(video, incrementView = false, watchedSeconds = seconds)
        }
    }

    fun toggleReaction(desired: ReactionType, actorProfile: UserProfile?) {
        val video = (_videoState.value as? UiState.Success)?.data ?: return
        val prev = reaction.value
        viewModelScope.launch {
            videoRepo.toggleReaction(video, desired, actorProfile)
                .onSuccess { next ->
                    val likeDelta = when {
                        prev == ReactionType.LIKE && next != ReactionType.LIKE -> -1L
                        prev != ReactionType.LIKE && next == ReactionType.LIKE -> 1L
                        else -> 0L
                    }
                    val dislikeDelta = when {
                        prev == ReactionType.DISLIKE && next != ReactionType.DISLIKE -> -1L
                        prev != ReactionType.DISLIKE && next == ReactionType.DISLIKE -> 1L
                        else -> 0L
                    }
                    _videoState.value = UiState.Success(
                        video.copy(
                            likesCount = (video.likesCount + likeDelta).coerceAtLeast(0L),
                            dislikesCount = (video.dislikesCount + dislikeDelta).coerceAtLeast(0L)
                        )
                    )
                }
                .onFailure { _feedback.value = it.message ?: "Reaction failed" }
        }
    }

    fun postComment(actorProfile: UserProfile?, text: String) {
        val video = (_videoState.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            videoRepo.addComment(video, actorProfile, text)
                .onSuccess {
                    _videoState.value = UiState.Success(video.copy(commentsCount = video.commentsCount + 1L))
                }
                .onFailure { _feedback.value = it.message ?: "Failed to post comment" }
        }
    }

    fun deleteComment(commentId: String) {
        val video = (_videoState.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            videoRepo.deleteComment(video, commentId)
                .onSuccess {
                    _videoState.value = UiState.Success(
                        video.copy(commentsCount = (video.commentsCount - 1L).coerceAtLeast(0L))
                    )
                }
                .onFailure { _feedback.value = it.message ?: "Failed to delete comment" }
        }
    }

    fun reportVideo(reason: String) {
        val video = (_videoState.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            socialAdminRepo.submitReport("VIDEO", video.id, video.title, reason)
                .onSuccess { _feedback.value = "Report submitted to Chill Hub moderators" }
                .onFailure { _feedback.value = it.message ?: "Report failed" }
        }
    }

    fun clearFeedback() {
        _feedback.value = null
    }
}
