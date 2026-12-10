package com.example.data.repository

import com.example.data.model.PostComment
import com.example.data.model.PublicProfile
import com.example.data.model.SocialPost
import com.example.data.remote.OperationType
import com.example.data.remote.handleFirestoreError
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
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

class SocialFeedRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUserId(): String =
        auth.currentUser?.uid ?: throw IllegalStateException("Google Sign-In required.")

    fun observeApprovedPosts(): Flow<List<SocialPost>> = flow {
        val path = "posts"
        emitAll(
            db.collection(path)
                .whereEqualTo("moderationStatus", "APPROVED")
                .snapshots()
                .map { snap ->
                    snap.toObjects(SocialPost::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser != null) handleFirestoreError(fsErr ?: error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observeAllPostsForAdmin(): Flow<List<SocialPost>> = flow {
        val path = "posts"
        emitAll(
            db.collection(path)
                .snapshots()
                .map { snap ->
                    snap.toObjects(SocialPost::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser != null) handleFirestoreError(fsErr ?: error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    suspend fun createPost(
        profile: PublicProfile,
        caption: String,
        mediaType: String,
        mediaPreviewData: String?,
        videoDurationSec: Long
    ): Result<Unit> = try {
        val uid = requireUserId()
        val payload = mapOf(
            "authorId" to uid,
            "authorName" to profile.displayName.ifBlank { "Player" }.take(40),
            "authorAvatarUrl" to profile.avatarUrl.takeIf { it.isNotBlank() && it.length <= 350000 },
            "authorCrown" to profile.crownStyle.take(30),
            "authorVerified" to profile.faceVerified,
            "caption" to caption.trim().take(500),
            "mediaType" to mediaType,
            "mediaPreviewData" to mediaPreviewData?.takeIf { it.isNotBlank() && it.length <= 350000 },
            "videoDurationSec" to videoDurationSec.coerceIn(0L, 10L),
            "likesCount" to 0L,
            "commentsCount" to 0L,
            "sharesCount" to 0L,
            "moderationStatus" to "APPROVED",
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        ).filterValues { it != null }
        db.collection("posts").document().set(payload).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.CREATE, "posts")
        Result.failure(e)
    }

    suspend fun toggleLike(postId: String): Result<Boolean> = try {
        val uid = requireUserId()
        val likeRef = db.collection("posts").document(postId).collection("likes").document(uid)
        val postRef = db.collection("posts").document(postId)
        val liked = likeRef.get().await().exists()
        if (liked) {
            likeRef.delete().await()
            val cur = postRef.get().await().getLong("likesCount") ?: 1L
            postRef.update(
                mapOf(
                    "likesCount" to (cur - 1L).coerceAtLeast(0L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(false)
        } else {
            likeRef.set(
                mapOf(
                    "userId" to uid,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            postRef.update(
                mapOf(
                    "likesCount" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(true)
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "posts/$postId")
        Result.failure(e)
    }

    fun observeComments(postId: String): Flow<List<PostComment>> = flow {
        val path = "posts/$postId/comments"
        emitAll(
            db.collection("posts").document(postId).collection("comments")
                .whereEqualTo("postId", postId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(PostComment::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.createdAt?.seconds ?: Long.MAX_VALUE }
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser != null) handleFirestoreError(fsErr ?: error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    suspend fun addComment(postId: String, authorName: String, text: String): Result<Unit> = try {
        val uid = requireUserId()
        val cleanText = text.trim().take(300)
        require(cleanText.isNotBlank()) { "Comment cannot be empty" }
        db.collection("posts").document(postId).collection("comments").document().set(
            mapOf(
                "postId" to postId,
                "authorId" to uid,
                "authorName" to authorName.ifBlank { "Player" }.take(40),
                "text" to cleanText,
                "createdAt" to FieldValue.serverTimestamp()
            )
        ).await()
        db.collection("posts").document(postId).update(
            mapOf(
                "commentsCount" to FieldValue.increment(1L),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.CREATE, "posts/$postId/comments")
        Result.failure(e)
    }

    suspend fun incrementShare(postId: String): Result<Unit> = try {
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

    suspend fun adminSetPostStatus(postId: String, status: String): Result<Unit> = try {
        requireUserId()
        db.collection("posts").document(postId).update(
            mapOf(
                "moderationStatus" to status,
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

    suspend fun deletePost(postId: String): Result<Unit> = try {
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
