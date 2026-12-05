package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.model.CategoryItem
import com.example.data.model.Channel
import com.example.data.model.NotificationItem
import com.example.data.model.NotificationType
import com.example.data.model.ReportItem
import com.example.data.model.ReportStatus
import com.example.data.model.Story
import com.example.data.model.StoryMediaType
import com.example.data.model.StoryView
import com.example.data.model.UserProfile
import com.example.data.model.Video
import com.example.data.util.MediaUtils
import com.example.data.util.OperationType
import com.example.data.util.handleFirestoreError
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class SocialAdminRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    companion object {
        val DEFAULT_CATEGORIES = listOf(
            "Music",
            "Gaming",
            "Tech",
            "Vlogs",
            "Cinema",
            "Education",
            "Sports",
            "Entertainment"
        )
    }

    private fun requireUserId(): String {
        return auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("User must be signed in with Google.")
    }

    // --- STORIES ---
    fun observeActiveStories(): Flow<List<Story>> =
        db.collection("stories")
            .whereEqualTo("active", true)
            .snapshots()
            .map { snap ->
                val now = System.currentTimeMillis()
                snap.toObjects(Story::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .filter { it.expiresAtMillis > now }
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }

    suspend fun createStory(
        channel: Channel?,
        profile: UserProfile?,
        mediaType: StoryMediaType,
        mediaUrlOrData: String,
        caption: String
    ): Result<Story> {
        var path = "stories"
        return try {
            val uid = requireUserId()
            require(mediaUrlOrData.isNotBlank() && mediaUrlOrData.length <= 700_000) {
                "Story media is invalid or too large"
            }
            val storyRef = db.collection("stories").document()
            path = storyRef.path
            val authorName = channel?.name?.takeIf { it.isNotBlank() }
                ?: profile?.username?.takeIf { it.isNotBlank() }
                ?: "Chill Creator"
            val authorAvatar = channel?.logoData ?: profile?.avatarData
            val expiresAt = System.currentTimeMillis() + 24L * 60L * 60L * 1000L

            val payload = mutableMapOf<String, Any?>(
                "ownerId" to uid,
                "channelId" to (channel?.id ?: uid),
                "authorName" to authorName.take(60),
                "authorAvatar" to authorAvatar?.takeIf { it.length <= 350_000 },
                "mediaType" to mediaType.name,
                "mediaUrl" to mediaUrlOrData,
                "caption" to caption.trim().take(200),
                "active" to true,
                "expiresAtMillis" to expiresAt,
                "viewCount" to 0L,
                "createdAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null } as Map<String, Any>

            storyRef.set(payload).await()
            val created = storyRef.get().await().toObject(
                Story::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            ) ?: Story(id = storyRef.id, ownerId = uid, authorName = authorName)
            Result.success(created)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun recordStoryView(story: Story, viewerProfile: UserProfile?): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.success(Unit)
        if (story.ownerId == uid) return Result.success(Unit)
        val viewPath = "stories/${story.id}/views/$uid"
        return try {
            val viewRef = db.collection("stories").document(story.id)
                .collection("views").document(uid)
            if (viewRef.get().await().exists()) return Result.success(Unit)

            val viewerName = viewerProfile?.username?.takeIf { it.isNotBlank() } ?: "Chill Viewer"
            val payload = mutableMapOf<String, Any?>(
                "storyOwnerId" to story.ownerId,
                "viewerId" to uid,
                "viewerName" to viewerName.take(60),
                "viewerAvatar" to viewerProfile?.avatarData?.takeIf { it.length <= 350_000 },
                "viewedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null } as Map<String, Any>

            viewRef.set(payload).await()
            db.collection("stories").document(story.id)
                .update("viewCount", FieldValue.increment(1L)).await()

            val notif = mutableMapOf<String, Any?>(
                "recipientId" to story.ownerId,
                "actorId" to uid,
                "actorName" to viewerName.take(60),
                "actorAvatar" to viewerProfile?.avatarData?.takeIf { it.length <= 350_000 },
                "type" to NotificationType.STORY_VIEW.name,
                "targetId" to story.id,
                "message" to "$viewerName viewed your story".take(240),
                "read" to false,
                "createdAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null } as Map<String, Any>
            runCatching {
                db.collection("users").document(story.ownerId)
                    .collection("notifications").document().set(notif).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, viewPath)
            Result.failure(e)
        }
    }

    fun observeStoryViews(storyId: String, ownerId: String): Flow<List<StoryView>> =
        db.collection("stories").document(storyId).collection("views")
            .whereEqualTo("storyOwnerId", ownerId)
            .snapshots()
            .map { snap ->
                snap.toObjects(StoryView::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.viewedAt?.seconds ?: 0L }
            }

    // --- NOTIFICATIONS ---
    fun observeNotifications(userId: String): Flow<List<NotificationItem>> =
        db.collection("users").document(userId).collection("notifications")
            .snapshots()
            .map { snap ->
                snap.toObjects(
                    NotificationItem::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ).sortedByDescending { it.createdAt?.seconds ?: 0L }
            }

    suspend fun markNotificationRead(userId: String, notifId: String): Result<Unit> {
        val path = "users/$userId/notifications/$notifId"
        return try {
            requireUserId()
            db.collection("users").document(userId)
                .collection("notifications").document(notifId)
                .update("read", true).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun markAllNotificationsRead(userId: String, items: List<NotificationItem>): Result<Unit> {
        val path = "users/$userId/notifications"
        return try {
            requireUserId()
            items.filter { !it.read && it.id.isNotBlank() }.forEach { item ->
                db.collection("users").document(userId)
                    .collection("notifications").document(item.id)
                    .update("read", true).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- CATEGORIES ---
    fun observeEnabledCategories(): Flow<List<String>> =
        db.collection("categories")
            .whereEqualTo("enabled", true)
            .snapshots()
            .map { snap ->
                val remote = snap.toObjects(
                    CategoryItem::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ).sortedBy { it.sortOrder }.map { it.name }
                if (remote.isEmpty()) DEFAULT_CATEGORIES else remote
            }

    // --- REPORTS ---
    suspend fun submitReport(
        targetType: String,
        targetId: String,
        targetTitle: String,
        reason: String
    ): Result<Unit> {
        var path = "reports"
        return try {
            val uid = requireUserId()
            val cleanReason = reason.trim().take(300)
            require(cleanReason.length >= 3) { "Please describe why you are reporting (min 3 chars)" }
            val ref = db.collection("reports").document()
            path = ref.path
            val payload = mapOf(
                "reporterId" to uid,
                "targetType" to targetType,
                "targetId" to targetId,
                "targetTitle" to targetTitle.trim().ifEmpty { "Reported item" }.take(120),
                "reason" to cleanReason,
                "status" to ReportStatus.PENDING.name,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            ref.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    // --- ADMIN PANEL ---
    suspend fun checkIsAdmin(): Boolean {
        val user = auth.currentUser ?: return false
        if (AuthManager.isBootstrapAdmin(user)) return true
        return try {
            db.collection("admins").document(user.uid).get().await().exists()
        } catch (_: Exception) {
            false
        }
    }

    fun observeAllUsersAdmin(): Flow<List<UserProfile>> =
        db.collection("users").snapshots().map { snap ->
            snap.toObjects(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        }

    fun observeAllChannelsAdmin(): Flow<List<Channel>> =
        db.collection("channels").snapshots().map { snap ->
            snap.toObjects(Channel::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        }

    fun observeAllVideosAdmin(): Flow<List<Video>> =
        db.collection("videos").snapshots().map { snap ->
            snap.toObjects(Video::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        }

    fun observeAllReportsAdmin(): Flow<List<ReportItem>> =
        db.collection("reports").snapshots().map { snap ->
            snap.toObjects(ReportItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .sortedByDescending { it.createdAt?.seconds ?: 0L }
        }

    fun observeAllCategoriesAdmin(): Flow<List<CategoryItem>> =
        db.collection("categories").snapshots().map { snap ->
            snap.toObjects(CategoryItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .sortedBy { it.sortOrder }
        }

    suspend fun setUserSuspended(userId: String, suspended: Boolean): Result<Unit> {
        val path = "users/$userId"
        return try {
            requireUserId()
            db.collection("users").document(userId).update(
                mapOf(
                    "suspended" to suspended,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun setChannelSuspended(channelId: String, suspended: Boolean): Result<Unit> {
        val path = "channels/$channelId"
        return try {
            requireUserId()
            db.collection("channels").document(channelId).update(
                mapOf(
                    "suspended" to suspended,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun resolveReport(
        report: ReportItem,
        newStatus: ReportStatus,
        removeContent: Boolean
    ): Result<Unit> {
        val path = "reports/${report.id}"
        return try {
            requireUserId()
            if (removeContent && report.targetType == "VIDEO" && report.targetId.isNotBlank()) {
                val chunks = db.collection("videos").document(report.targetId).collection("chunks").get().await()
                chunks.documents.forEach { it.reference.delete().await() }
                db.collection("videos").document(report.targetId).delete().await()
            } else if (removeContent && report.targetType == "STORY" && report.targetId.isNotBlank()) {
                db.collection("stories").document(report.targetId).delete().await()
            }
            db.collection("reports").document(report.id).update(
                mapOf(
                    "status" to newStatus.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun upsertCategory(name: String, enabled: Boolean, sortOrder: Long): Result<Unit> {
        val cleanName = name.trim().take(40)
        val docId = cleanName.lowercase().replace(Regex("[^a-z0-9_\\-]"), "_")
        val path = "categories/$docId"
        return try {
            requireUserId()
            require(cleanName.isNotEmpty()) { "Category name cannot be empty" }
            val ref = db.collection("categories").document(docId)
            val snap = ref.get().await()
            if (snap.exists()) {
                ref.update(
                    mapOf(
                        "name" to cleanName,
                        "enabled" to enabled,
                        "sortOrder" to sortOrder
                    )
                ).await()
            } else {
                ref.set(
                    mapOf(
                        "name" to cleanName,
                        "enabled" to enabled,
                        "sortOrder" to sortOrder,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteCategory(categoryId: String): Result<Unit> {
        val path = "categories/$categoryId"
        return try {
            requireUserId()
            db.collection("categories").document(categoryId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }
}
