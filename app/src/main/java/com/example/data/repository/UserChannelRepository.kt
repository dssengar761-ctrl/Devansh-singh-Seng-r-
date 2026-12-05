package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.model.Channel
import com.example.data.model.NotificationType
import com.example.data.model.Subscription
import com.example.data.model.UserProfile
import com.example.data.util.OperationType
import com.example.data.util.handleFirestoreError
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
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
import java.util.Locale

class UserChannelRepository(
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
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(
                            UserProfile::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else null
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    val toLog = fsErr ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(toLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    suspend fun ensureUserProfile(user: FirebaseUser): Result<UserProfile> {
        val docPath = "users/${user.uid}"
        return try {
            val docRef = db.collection("users").document(user.uid)
            val snap = docRef.get().await()
            if (snap.exists()) {
                val existing = snap.toObject(
                    UserProfile::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ) ?: UserProfile(id = user.uid, userId = user.uid, username = "Chill Creator")
                return Result.success(existing)
            }
            val rawName = user.displayName?.trim()?.take(40).orEmpty()
            val safeName = if (rawName.length >= 2) rawName else "Chill Creator"
            val photo = user.photoUrl?.toString()?.takeIf { it.length <= 350_000 }
            val payload = mutableMapOf<String, Any?>(
                "userId" to user.uid,
                "username" to safeName,
                "bio" to "Exploring and sharing on Chill Hub",
                "avatarData" to photo,
                "suspended" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null } as Map<String, Any>
            docRef.set(payload).await()
            val created = docRef.get().await().toObject(
                UserProfile::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            ) ?: UserProfile(id = user.uid, userId = user.uid, username = safeName)
            Result.success(created)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateUserProfile(
        username: String,
        bio: String,
        avatarData: String?
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val docPath = "users/$uid"
        return try {
            requireUserId()
            val cleanName = username.trim().take(40)
            require(cleanName.length >= 2) { "Username must be at least 2 characters" }
            val cleanBio = bio.trim().take(300)
            val updates = mutableMapOf<String, Any>(
                "username" to cleanName,
                "bio" to cleanBio,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (!avatarData.isNullOrBlank() && avatarData.length <= 350_000) {
                updates["avatarData"] = avatarData
            }
            db.collection("users").document(uid).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    fun observePublicChannels(): Flow<List<Channel>> =
        db.collection("channels")
            .whereEqualTo("suspended", false)
            .snapshots()
            .map { snap ->
                snap.toObjects(Channel::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }

    fun observeMyChannel(userId: String): Flow<Channel?> =
        db.collection("channels")
            .whereEqualTo("ownerId", userId)
            .snapshots()
            .map { snap ->
                snap.toObjects(Channel::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .firstOrNull()
            }

    suspend fun getChannel(channelId: String): Result<Channel?> {
        val path = "channels/$channelId"
        return try {
            val snap = db.collection("channels").document(channelId).get().await()
            Result.success(
                snap.toObject(Channel::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            Result.failure(e)
        }
    }

    suspend fun createChannel(
        name: String,
        rawHandle: String,
        description: String,
        logoData: String?,
        bannerData: String?
    ): Result<Channel> {
        var path = "channels"
        return try {
            val uid = requireUserId()
            val cleanName = name.trim().take(60)
            require(cleanName.length >= 2) { "Channel name must be at least 2 characters" }
            val normalizedHandle = rawHandle.trim()
                .removePrefix("@")
                .lowercase(Locale.US)
                .replace(Regex("[^a-z0-9_\\-]"), "")
                .take(40)
            require(normalizedHandle.length >= 2) { "Handle must have at least 2 letters/numbers" }

            val handleDoc = db.collection("handles").document(normalizedHandle)
            val existingHandle = handleDoc.get().await()
            if (existingHandle.exists()) {
                return Result.failure(IllegalArgumentException("@$normalizedHandle is already taken"))
            }

            val channelRef = db.collection("channels").document()
            path = channelRef.path

            val handlePayload = mapOf(
                "channelId" to channelRef.id,
                "ownerId" to uid,
                "createdAt" to FieldValue.serverTimestamp()
            )
            handleDoc.set(handlePayload).await()

            val channelPayload = mutableMapOf<String, Any?>(
                "ownerId" to uid,
                "name" to cleanName,
                "handle" to normalizedHandle,
                "description" to description.trim().take(500),
                "logoData" to logoData?.takeIf { it.length <= 350_000 },
                "bannerData" to bannerData?.takeIf { it.length <= 450_000 },
                "subscriberCount" to 0L,
                "totalViews" to 0L,
                "totalWatchSeconds" to 0L,
                "suspended" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null } as Map<String, Any>

            channelRef.set(channelPayload).await()
            db.collection("users").document(uid).update(
                mapOf(
                    "channelId" to channelRef.id,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            val created = channelRef.get().await().toObject(
                Channel::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            ) ?: Channel(id = channelRef.id, ownerId = uid, name = cleanName, handle = normalizedHandle)
            Result.success(created)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateChannel(
        channelId: String,
        name: String,
        description: String,
        logoData: String?,
        bannerData: String?
    ): Result<Unit> {
        val path = "channels/$channelId"
        return try {
            requireUserId()
            val cleanName = name.trim().take(60)
            require(cleanName.length >= 2) { "Channel name must be at least 2 characters" }
            val updates = mutableMapOf<String, Any>(
                "name" to cleanName,
                "description" to description.trim().take(500),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (!logoData.isNullOrBlank() && logoData.length <= 350_000) {
                updates["logoData"] = logoData
            }
            if (!bannerData.isNullOrBlank() && bannerData.length <= 450_000) {
                updates["bannerData"] = bannerData
            }
            db.collection("channels").document(channelId).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    fun observeSubscriptions(userId: String): Flow<List<Subscription>> =
        db.collection("subscriptions")
            .whereEqualTo("subscriberId", userId)
            .snapshots()
            .map { snap ->
                snap.toObjects(Subscription::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }

    fun observeMyChannelSubscribers(ownerId: String): Flow<List<Subscription>> =
        db.collection("subscriptions")
            .whereEqualTo("channelOwnerId", ownerId)
            .snapshots()
            .map { snap ->
                snap.toObjects(Subscription::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }

    suspend fun toggleSubscription(
        channel: Channel,
        subscriberProfile: UserProfile?
    ): Result<Boolean> {
        var path = "subscriptions"
        return try {
            val uid = requireUserId()
            val subId = "${uid}_${channel.id}"
            path = "subscriptions/$subId"
            val subRef = db.collection("subscriptions").document(subId)
            val existing = subRef.get().await()
            val channelRef = db.collection("channels").document(channel.id)

            if (existing.exists()) {
                subRef.delete().await()
                val currentCount = (channelRef.get().await().getLong("subscriberCount") ?: 0L)
                channelRef.update(
                    mapOf(
                        "subscriberCount" to (currentCount - 1L).coerceAtLeast(0L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                Result.success(false)
            } else {
                val payload = mutableMapOf<String, Any?>(
                    "subscriberId" to uid,
                    "channelId" to channel.id,
                    "channelOwnerId" to channel.ownerId,
                    "channelName" to channel.name,
                    "channelHandle" to channel.handle,
                    "channelLogo" to channel.logoData?.takeIf { it.length <= 350_000 },
                    "createdAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null } as Map<String, Any>
                subRef.set(payload).await()
                channelRef.update(
                    mapOf(
                        "subscriberCount" to FieldValue.increment(1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()

                if (channel.ownerId != uid) {
                    val actorName = subscriberProfile?.username?.takeIf { it.isNotBlank() } ?: "Someone"
                    val notifPayload = mutableMapOf<String, Any?>(
                        "recipientId" to channel.ownerId,
                        "actorId" to uid,
                        "actorName" to actorName.take(60),
                        "actorAvatar" to subscriberProfile?.avatarData?.takeIf { it.length <= 350_000 },
                        "type" to NotificationType.SUBSCRIBER.name,
                        "targetId" to channel.id,
                        "message" to "$actorName subscribed to ${channel.name}".take(240),
                        "read" to false,
                        "createdAt" to FieldValue.serverTimestamp()
                    ).filterValues { it != null } as Map<String, Any>
                    db.collection("users").document(channel.ownerId)
                        .collection("notifications").document().set(notifPayload).await()
                }
                Result.success(true)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }
}
