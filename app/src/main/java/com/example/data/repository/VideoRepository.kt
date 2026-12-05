package com.example.data.repository

import android.content.Context
import android.net.Uri
import com.example.R
import com.example.data.model.Channel
import com.example.data.model.Comment
import com.example.data.model.NotificationType
import com.example.data.model.Playlist
import com.example.data.model.ReactionType
import com.example.data.model.UserProfile
import com.example.data.model.Video
import com.example.data.model.VideoFormat
import com.example.data.model.VideoReaction
import com.example.data.model.VideoVisibility
import com.example.data.util.MediaUtils
import com.example.data.util.OperationType
import com.example.data.util.handleFirestoreError
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.io.File

class VideoRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("User must be signed in with Google before writing.")
    }

    fun observePublicVideos(): Flow<List<Video>> =
        db.collection("videos")
            .whereEqualTo("visibility", VideoVisibility.PUBLIC.name)
            .snapshots()
            .map { snap ->
                snap.toObjects(Video::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }

    fun observeMyVideos(userId: String): Flow<List<Video>> =
        db.collection("videos")
            .whereEqualTo("ownerId", userId)
            .snapshots()
            .map { snap ->
                snap.toObjects(Video::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }

    suspend fun getVideo(videoId: String): Result<Video?> {
        val path = "videos/$videoId"
        return try {
            val snap = db.collection("videos").document(videoId).get().await()
            Result.success(
                snap.toObject(Video::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            Result.failure(e)
        }
    }

    suspend fun resolvePlayableUri(context: Context, video: Video): Uri? {
        if (video.chunkedInFirestore && video.chunkCount > 0L) {
            val localFile = File(context.cacheDir, "chillhub_stream/${video.id}.mp4")
            if (localFile.exists() && localFile.length() > 0L) {
                return Uri.fromFile(localFile)
            }
            return try {
                val base = db.collection("videos").document(video.id).collection("chunks")
                val query = if (video.ownerId == auth.currentUser?.uid) {
                    base.whereEqualTo("ownerId", video.ownerId)
                } else {
                    base.whereEqualTo("visibility", video.visibility)
                }
                val snap = query.get().await()
                val base64Chunks = snap.documents
                    .sortedBy { it.getLong("index") ?: 0L }
                    .mapNotNull { it.getString("data") }
                if (base64Chunks.isEmpty()) return null
                val assembled = MediaUtils.writeBase64ChunksToCache(context, video.id, base64Chunks)
                assembled?.let { Uri.fromFile(it) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                handleFirestoreError(e, OperationType.LIST, "videos/${video.id}/chunks")
                null
            }
        }
        val url = video.videoUrl.trim()
        if (url.isBlank()) return null
        if (url.startsWith("file://")) {
            val f = File(Uri.parse(url).path ?: return null)
            return if (f.exists()) Uri.fromFile(f) else null
        }
        return Uri.parse(url)
    }

    suspend fun uploadVideo(
        context: Context,
        channel: Channel,
        title: String,
        description: String,
        category: String,
        tags: List<String>,
        format: VideoFormat,
        visibility: VideoVisibility,
        localVideoUri: Uri?,
        remoteVideoUrl: String,
        customThumbnailUri: Uri?,
        subscriberIdsToNotify: List<String>,
        onProgress: (Float, String) -> Unit
    ): Result<Video> {
        var docPath = "videos"
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim().take(120)
            require(cleanTitle.isNotEmpty()) { "Title is required" }

            val videoRef = db.collection("videos").document()
            docPath = videoRef.path

            onProgress(0.10f, "Inspecting media...")
            var durationSeconds = 0L
            var autoThumb: String? = null
            var chunked = false
            var chunkCount = 0L
            var finalVideoUrl = remoteVideoUrl.trim().take(2000)

            if (localVideoUri != null) {
                val inspected = MediaUtils.inspectLocalVideo(context, localVideoUri)
                durationSeconds = inspected.durationSeconds
                autoThumb = inspected.extractedThumbnailDataUri

                onProgress(0.25f, "Preparing video file...")
                val cachedLocal = MediaUtils.copyVideoToLocalCache(context, localVideoUri, videoRef.id)
                if (cachedLocal != null) {
                    finalVideoUrl = Uri.fromFile(cachedLocal).toString()
                    val chunks = MediaUtils.readFileAsBase64Chunks(cachedLocal)
                    if (chunks.isNotEmpty()) {
                        chunked = true
                        chunkCount = chunks.size.toLong()
                        chunks.forEachIndexed { idx, chunkData ->
                            val pct = 0.30f + 0.45f * ((idx + 1).toFloat() / chunks.size.toFloat())
                            onProgress(pct, "Uploading video chunk ${idx + 1}/${chunks.size}...")
                            val chunkPayload = mapOf(
                                "ownerId" to uid,
                                "visibility" to visibility.name,
                                "index" to idx.toLong(),
                                "data" to chunkData,
                                "createdAt" to FieldValue.serverTimestamp()
                            )
                            videoRef.collection("chunks").document("chunk_$idx").set(chunkPayload).await()
                        }
                    }
                }
            } else {
                require(MediaUtils.isSafeMediaUrl(finalVideoUrl)) {
                    "Provide a valid https:// video URL or select a video file"
                }
            }

            onProgress(0.80f, "Processing thumbnail...")
            val customThumb = customThumbnailUri?.let {
                MediaUtils.compressUriToBase64DataUri(context, it, maxDimension = 720)
            }
            val finalThumb = customThumb ?: autoThumb

            onProgress(0.90f, "Publishing to Chill Hub...")
            val cleanTags = tags.map { it.trim().take(24) }.filter { it.isNotEmpty() }.take(10)
            val payload = mutableMapOf<String, Any?>(
                "ownerId" to uid,
                "channelId" to channel.id,
                "channelName" to channel.name,
                "channelHandle" to channel.handle,
                "channelLogo" to channel.logoData?.takeIf { it.length <= 350_000 },
                "title" to cleanTitle,
                "description" to description.trim().take(2000),
                "category" to category.trim().ifEmpty { "Entertainment" }.take(40),
                "tags" to cleanTags,
                "format" to format.name,
                "visibility" to visibility.name,
                "videoUrl" to finalVideoUrl,
                "chunkedInFirestore" to chunked,
                "chunkCount" to chunkCount,
                "thumbnailData" to finalThumb?.takeIf { it.length <= 400_000 },
                "durationSeconds" to durationSeconds,
                "viewsCount" to 0L,
                "watchSeconds" to 0L,
                "likesCount" to 0L,
                "dislikesCount" to 0L,
                "commentsCount" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null } as Map<String, Any>

            videoRef.set(payload).await()

            if (visibility == VideoVisibility.PUBLIC && subscriberIdsToNotify.isNotEmpty()) {
                onProgress(0.95f, "Notifying subscribers...")
                subscriberIdsToNotify.distinct().take(20).forEach { subUid ->
                    if (subUid != uid) {
                        val notif = mutableMapOf<String, Any?>(
                            "recipientId" to subUid,
                            "actorId" to uid,
                            "actorName" to channel.name.take(60),
                            "actorAvatar" to channel.logoData?.takeIf { it.length <= 350_000 },
                            "type" to NotificationType.NEW_VIDEO.name,
                            "targetId" to videoRef.id,
                            "message" to "${channel.name} uploaded: $cleanTitle".take(240),
                            "read" to false,
                            "createdAt" to FieldValue.serverTimestamp()
                        ).filterValues { it != null } as Map<String, Any>
                        runCatching {
                            db.collection("users").document(subUid)
                                .collection("notifications").document().set(notif).await()
                        }
                    }
                }
            }

            onProgress(1.0f, "Published!")
            val created = videoRef.get().await().toObject(
                Video::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            ) ?: Video(id = videoRef.id, ownerId = uid, title = cleanTitle)
            Result.success(created)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateVideo(
        videoId: String,
        title: String,
        description: String,
        category: String,
        tags: List<String>,
        visibility: VideoVisibility,
        thumbnailData: String?
    ): Result<Unit> {
        val path = "videos/$videoId"
        return try {
            requireUserId()
            val cleanTitle = title.trim().take(120)
            require(cleanTitle.isNotEmpty()) { "Title cannot be empty" }
            val updates = mutableMapOf<String, Any>(
                "title" to cleanTitle,
                "description" to description.trim().take(2000),
                "category" to category.trim().ifEmpty { "Entertainment" }.take(40),
                "tags" to tags.map { it.trim().take(24) }.filter { it.isNotEmpty() }.take(10),
                "visibility" to visibility.name,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (!thumbnailData.isNullOrBlank() && thumbnailData.length <= 400_000) {
                updates["thumbnailData"] = thumbnailData
            }
            db.collection("videos").document(videoId).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteVideo(videoId: String): Result<Unit> {
        val path = "videos/$videoId"
        return try {
            requireUserId()
            val chunks = db.collection("videos").document(videoId).collection("chunks").get().await()
            chunks.documents.forEach { it.reference.delete().await() }
            db.collection("videos").document(videoId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun recordViewAndWatchTime(
        video: Video,
        incrementView: Boolean,
        watchedSeconds: Long
    ): Result<Unit> {
        val path = "videos/${video.id}"
        return try {
            requireUserId()
            val safeSeconds = watchedSeconds.coerceIn(0L, 3600L)
            if (!incrementView && safeSeconds == 0L) return Result.success(Unit)

            val videoUpdates = mutableMapOf<String, Any>(
                "updatedAt" to FieldValue.serverTimestamp()
            )
            val channelUpdates = mutableMapOf<String, Any>(
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (incrementView) {
                videoUpdates["viewsCount"] = FieldValue.increment(1L)
                channelUpdates["totalViews"] = FieldValue.increment(1L)
            }
            if (safeSeconds > 0L) {
                videoUpdates["watchSeconds"] = FieldValue.increment(safeSeconds)
                channelUpdates["totalWatchSeconds"] = FieldValue.increment(safeSeconds)
            }

            db.collection("videos").document(video.id).update(videoUpdates).await()
            runCatching {
                db.collection("channels").document(video.channelId).update(channelUpdates).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    fun observeReaction(videoId: String, userId: String): Flow<ReactionType?> =
        db.collection("videos").document(videoId)
            .collection("reactions").document(userId)
            .snapshots()
            .map { snap ->
                if (!snap.exists()) null
                else ReactionType.fromRaw(snap.getString("type"))
            }

    suspend fun toggleReaction(
        video: Video,
        desired: ReactionType,
        actorProfile: UserProfile?
    ): Result<ReactionType?> {
        var path = "videos/${video.id}/reactions"
        return try {
            val uid = requireUserId()
            path = "videos/${video.id}/reactions/$uid"
            val reactRef = db.collection("videos").document(video.id)
                .collection("reactions").document(uid)
            val videoRef = db.collection("videos").document(video.id)
            val existing = reactRef.get().await()
            val prevType = if (existing.exists()) ReactionType.fromRaw(existing.getString("type")) else null

            var likeDelta = 0L
            var dislikeDelta = 0L
            val resultType: ReactionType?

            when {
                prevType == desired -> {
                    reactRef.delete().await()
                    if (desired == ReactionType.LIKE) likeDelta = -1L else dislikeDelta = -1L
                    resultType = null
                }
                prevType == null -> {
                    reactRef.set(
                        mapOf(
                            "userId" to uid,
                            "type" to desired.name,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                    if (desired == ReactionType.LIKE) likeDelta = 1L else dislikeDelta = 1L
                    resultType = desired
                }
                else -> {
                    reactRef.update(
                        mapOf(
                            "type" to desired.name,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                    if (desired == ReactionType.LIKE) {
                        likeDelta = 1L
                        dislikeDelta = -1L
                    } else {
                        likeDelta = -1L
                        dislikeDelta = 1L
                    }
                    resultType = desired
                }
            }

            val latest = videoRef.get().await()
            val curLikes = latest.getLong("likesCount") ?: 0L
            val curDislikes = latest.getLong("dislikesCount") ?: 0L
            videoRef.update(
                mapOf(
                    "likesCount" to (curLikes + likeDelta).coerceAtLeast(0L),
                    "dislikesCount" to (curDislikes + dislikeDelta).coerceAtLeast(0L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            if (resultType == ReactionType.LIKE && video.ownerId != uid) {
                val actorName = actorProfile?.username?.takeIf { it.isNotBlank() } ?: "Someone"
                val notif = mutableMapOf<String, Any?>(
                    "recipientId" to video.ownerId,
                    "actorId" to uid,
                    "actorName" to actorName.take(60),
                    "actorAvatar" to actorProfile?.avatarData?.takeIf { it.length <= 350_000 },
                    "type" to NotificationType.LIKE.name,
                    "targetId" to video.id,
                    "message" to "$actorName liked your video \"${video.title}\"".take(240),
                    "read" to false,
                    "createdAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null } as Map<String, Any>
                runCatching {
                    db.collection("users").document(video.ownerId)
                        .collection("notifications").document().set(notif).await()
                }
            }
            Result.success(resultType)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    fun observeComments(video: Video): Flow<List<Comment>> {
        val base = db.collection("videos").document(video.id).collection("comments")
        val query = if (video.ownerId == auth.currentUser?.uid) {
            base.whereEqualTo("videoOwnerId", video.ownerId)
        } else {
            base.whereEqualTo("videoVisibility", video.visibility)
        }
        return query.snapshots().map { snap ->
            snap.toObjects(Comment::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .sortedByDescending { it.createdAt?.seconds ?: 0L }
        }
    }

    suspend fun addComment(
        video: Video,
        actorProfile: UserProfile?,
        text: String
    ): Result<Unit> {
        var path = "videos/${video.id}/comments"
        return try {
            val uid = requireUserId()
            val cleanText = text.trim().take(500)
            require(cleanText.isNotEmpty()) { "Comment cannot be empty" }
            val commentRef = db.collection("videos").document(video.id)
                .collection("comments").document()
            path = commentRef.path
            val authorName = actorProfile?.username?.takeIf { it.isNotBlank() } ?: "Chill Viewer"
            val payload = mutableMapOf<String, Any?>(
                "videoId" to video.id,
                "videoVisibility" to video.visibility,
                "videoOwnerId" to video.ownerId,
                "authorId" to uid,
                "authorName" to authorName.take(60),
                "authorAvatar" to actorProfile?.avatarData?.takeIf { it.length <= 350_000 },
                "text" to cleanText,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null } as Map<String, Any>

            commentRef.set(payload).await()
            db.collection("videos").document(video.id).update(
                mapOf(
                    "commentsCount" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            if (video.ownerId != uid) {
                val notif = mutableMapOf<String, Any?>(
                    "recipientId" to video.ownerId,
                    "actorId" to uid,
                    "actorName" to authorName.take(60),
                    "actorAvatar" to actorProfile?.avatarData?.takeIf { it.length <= 350_000 },
                    "type" to NotificationType.COMMENT.name,
                    "targetId" to video.id,
                    "message" to "$authorName commented: \"$cleanText\"".take(240),
                    "read" to false,
                    "createdAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null } as Map<String, Any>
                runCatching {
                    db.collection("users").document(video.ownerId)
                        .collection("notifications").document().set(notif).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteComment(video: Video, commentId: String): Result<Unit> {
        val path = "videos/${video.id}/comments/$commentId"
        return try {
            requireUserId()
            db.collection("videos").document(video.id)
                .collection("comments").document(commentId).delete().await()
            val videoRef = db.collection("videos").document(video.id)
            val curComments = videoRef.get().await().getLong("commentsCount") ?: 0L
            videoRef.update(
                mapOf(
                    "commentsCount" to (curComments - 1L).coerceAtLeast(0L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    fun observePlaylists(userId: String): Flow<List<Playlist>> =
        db.collection("users").document(userId).collection("playlists")
            .snapshots()
            .map { snap ->
                snap.toObjects(Playlist::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.updatedAt?.seconds ?: 0L }
            }

    suspend fun createPlaylist(
        title: String,
        description: String = "",
        initialVideoId: String? = null
    ): Result<Playlist> {
        var path = "users/playlists"
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim().take(80)
            require(cleanTitle.isNotEmpty()) { "Playlist title is required" }
            val ref = db.collection("users").document(uid).collection("playlists").document()
            path = ref.path
            val initialIds = listOfNotNull(initialVideoId?.takeIf { it.isNotBlank() })
            val payload = mapOf(
                "ownerId" to uid,
                "title" to cleanTitle,
                "description" to description.trim().take(300),
                "videoIds" to initialIds,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            ref.set(payload).await()
            Result.success(
                Playlist(id = ref.id, ownerId = uid, title = cleanTitle, videoIds = initialIds)
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleVideoInPlaylist(playlist: Playlist, videoId: String): Result<Boolean> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid/playlists/${playlist.id}"
        return try {
            requireUserId()
            val updatedIds = playlist.videoIds.toMutableList()
            val added: Boolean
            if (updatedIds.contains(videoId)) {
                updatedIds.remove(videoId)
                added = false
            } else {
                if (updatedIds.size < 50) updatedIds.add(videoId)
                added = true
            }
            db.collection("users").document(uid).collection("playlists").document(playlist.id)
                .update(
                    mapOf(
                        "videoIds" to updatedIds,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(added)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }
}
