package com.example.data.model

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

enum class VideoFormat {
    VIDEO, SHORT;
    companion object {
        fun fromRaw(raw: String?): VideoFormat =
            entries.firstOrNull { it.name == raw } ?: VIDEO
    }
}

enum class VideoVisibility(val label: String) {
    PUBLIC("Public"),
    UNLISTED("Unlisted"),
    PRIVATE("Private");
    companion object {
        fun fromRaw(raw: String?): VideoVisibility =
            entries.firstOrNull { it.name == raw } ?: PUBLIC
    }
}

enum class ReactionType {
    LIKE, DISLIKE;
    companion object {
        fun fromRaw(raw: String?): ReactionType? =
            entries.firstOrNull { it.name == raw }
    }
}

enum class StoryMediaType {
    PHOTO, VIDEO;
    companion object {
        fun fromRaw(raw: String?): StoryMediaType =
            entries.firstOrNull { it.name == raw } ?: PHOTO
    }
}

enum class NotificationType {
    SUBSCRIBER, LIKE, COMMENT, NEW_VIDEO, STORY_VIEW;
    companion object {
        fun fromRaw(raw: String?): NotificationType =
            entries.firstOrNull { it.name == raw } ?: NEW_VIDEO
    }
}

enum class ReportStatus {
    PENDING, REVIEWED, DISMISSED, REMOVED;
    companion object {
        fun fromRaw(raw: String?): ReportStatus =
            entries.firstOrNull { it.name == raw } ?: PENDING
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val username: String = "",
    val bio: String = "",
    val avatarData: String? = null,
    val channelId: String? = null,
    val suspended: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Channel(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val name: String = "",
    val handle: String = "",
    val description: String = "",
    val logoData: String? = null,
    val bannerData: String? = null,
    val subscriberCount: Long = 0L,
    val totalViews: Long = 0L,
    val totalWatchSeconds: Long = 0L,
    val suspended: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Video(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val channelId: String = "",
    val channelName: String = "",
    val channelHandle: String = "",
    val channelLogo: String? = null,
    val title: String = "",
    val description: String = "",
    val category: String = "Entertainment",
    val tags: List<String> = emptyList(),
    val format: String = VideoFormat.VIDEO.name,
    val visibility: String = VideoVisibility.PUBLIC.name,
    val videoUrl: String = "",
    val chunkedInFirestore: Boolean = false,
    val chunkCount: Long = 0L,
    val thumbnailData: String? = null,
    val durationSeconds: Long = 0L,
    val viewsCount: Long = 0L,
    val watchSeconds: Long = 0L,
    val likesCount: Long = 0L,
    val dislikesCount: Long = 0L,
    val commentsCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val isShortFormat: Boolean get() = VideoFormat.fromRaw(format) == VideoFormat.SHORT
    val visibilityEnum: VideoVisibility get() = VideoVisibility.fromRaw(visibility)
}

@Keep
@IgnoreExtraProperties
data class VideoReaction(
    @DocumentId val id: String = "",
    val userId: String = "",
    val type: String = ReactionType.LIKE.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Comment(
    @DocumentId val id: String = "",
    val videoId: String = "",
    val videoVisibility: String = VideoVisibility.PUBLIC.name,
    val videoOwnerId: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val authorAvatar: String? = null,
    val text: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Story(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val channelId: String = "",
    val authorName: String = "",
    val authorAvatar: String? = null,
    val mediaType: String = StoryMediaType.PHOTO.name,
    val mediaUrl: String = "",
    val caption: String = "",
    val active: Boolean = true,
    val expiresAtMillis: Long = 0L,
    val viewCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    val mediaTypeEnum: StoryMediaType get() = StoryMediaType.fromRaw(mediaType)
}

@Keep
@IgnoreExtraProperties
data class StoryView(
    @DocumentId val id: String = "",
    val storyOwnerId: String = "",
    val viewerId: String = "",
    val viewerName: String = "",
    val viewerAvatar: String? = null,
    @ServerTimestamp val viewedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Subscription(
    @DocumentId val id: String = "",
    val subscriberId: String = "",
    val channelId: String = "",
    val channelOwnerId: String = "",
    val channelName: String = "",
    val channelHandle: String = "",
    val channelLogo: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Playlist(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val title: String = "",
    val description: String = "",
    val videoIds: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class NotificationItem(
    @DocumentId val id: String = "",
    val recipientId: String = "",
    val actorId: String = "",
    val actorName: String = "",
    val actorAvatar: String? = null,
    val type: String = NotificationType.NEW_VIDEO.name,
    val targetId: String = "",
    val message: String = "",
    val read: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CategoryItem(
    @DocumentId val id: String = "",
    val name: String = "",
    val enabled: Boolean = true,
    val sortOrder: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ReportItem(
    @DocumentId val id: String = "",
    val reporterId: String = "",
    val targetType: String = "VIDEO",
    val targetId: String = "",
    val targetTitle: String = "",
    val reason: String = "",
    val status: String = ReportStatus.PENDING.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class UploadProgressState(
    val active: Boolean = false,
    val progress: Float = 0f,
    val stageLabel: String = "",
    val error: String? = null,
    val completedVideoId: String? = null
)
