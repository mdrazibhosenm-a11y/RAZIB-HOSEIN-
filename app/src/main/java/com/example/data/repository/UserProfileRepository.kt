package com.example.data.repository

import com.example.data.model.AccountStatus
import com.example.data.model.CrownStyle
import com.example.data.model.PublicProfile
import com.example.data.model.UserPrivate
import com.example.data.model.VerificationBadge
import com.example.data.remote.OperationType
import com.example.data.remote.handleFirestoreError
import com.google.firebase.Firebase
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

class UserProfileRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUserId(): String =
        auth.currentUser?.uid ?: throw IllegalStateException("Google Sign-In required.")

    suspend fun ensureUserProvisioned(
        uid: String,
        email: String,
        displayName: String,
        preferredLanguage: String
    ): Result<Unit> = try {
        val cleanName = displayName.trim().ifBlank { "Player" }.take(40)
        val userRef = db.collection("users").document(uid)
        val profileRef = db.collection("public_profiles").document(uid)

        val userSnap = userRef.get().await()
        if (!userSnap.exists()) {
            userRef.set(
                mapOf(
                    "userId" to uid,
                    "email" to email.take(120),
                    "displayName" to cleanName,
                    "coinBalance" to 500L,
                    "totalEarnedCoins" to 500L,
                    "totalSpentCoins" to 0L,
                    "faceVerified" to false,
                    "accountStatus" to AccountStatus.ACTIVE.name,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

        val profileSnap = profileRef.get().await()
        if (!profileSnap.exists()) {
            profileRef.set(
                mapOf(
                    "userId" to uid,
                    "displayName" to cleanName,
                    "bio" to "Ready to dominate RAZIB PLACE!",
                    "occupation" to "Pro Gamer",
                    "location" to "Global Arena",
                    "crownStyle" to CrownStyle.ROYAL_GOLD.name,
                    "faceVerified" to false,
                    "verificationBadge" to VerificationBadge.NONE.name,
                    "accountStatus" to AccountStatus.ACTIVE.name,
                    "warningCount" to 0L,
                    "preferredLanguage" to preferredLanguage.take(10),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "users/$uid")
        Result.failure(e)
    }

    suspend fun checkIsAdmin(uid: String): Boolean {
        val currentUser = auth.currentUser ?: return false
        if (currentUser.email == "mdrazibhosenm@gmail.com" && currentUser.isEmailVerified) {
            return true
        }
        return try {
            db.collection("admins").document(uid).get().await().exists()
        } catch (_: Exception) {
            false
        }
    }

    fun observePrivateUser(uid: String): Flow<UserPrivate?> = flow {
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { it.toObject(UserPrivate::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) handleFirestoreError(fsErr ?: error, OperationType.GET, path)
                    throw error
                }
        )
    }

    fun observePublicProfile(uid: String): Flow<PublicProfile?> = flow {
        val path = "public_profiles/$uid"
        emitAll(
            db.collection("public_profiles").document(uid)
                .snapshots()
                .map { it.toObject(PublicProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) handleFirestoreError(fsErr ?: error, OperationType.GET, path)
                    throw error
                }
        )
    }

    fun observeActivePlayers(): Flow<List<PublicProfile>> = flow {
        val path = "public_profiles"
        emitAll(
            db.collection(path)
                .whereEqualTo("accountStatus", AccountStatus.ACTIVE.name)
                .snapshots()
                .map { snap -> snap.toObjects(PublicProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser != null) handleFirestoreError(fsErr ?: error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observeAllProfilesForAdmin(): Flow<List<PublicProfile>> = flow {
        val path = "public_profiles"
        emitAll(
            db.collection(path)
                .snapshots()
                .map { snap -> snap.toObjects(PublicProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser != null) handleFirestoreError(fsErr ?: error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observeAllPrivateUsersForAdmin(): Flow<List<UserPrivate>> = flow {
        val path = "users"
        emitAll(
            db.collection(path)
                .snapshots()
                .map { snap -> snap.toObjects(UserPrivate::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser != null) handleFirestoreError(fsErr ?: error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    suspend fun completeFaceVerification(): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            requireUserId()
            db.collection("users").document(uid).update(
                mapOf(
                    "faceVerified" to true,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            db.collection("public_profiles").document(uid).update(
                mapOf(
                    "faceVerified" to true,
                    "verificationBadge" to VerificationBadge.VERIFIED.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "public_profiles/$uid")
            Result.failure(e)
        }
    }

    suspend fun updateProfileCustomization(
        displayName: String,
        bio: String,
        occupation: String,
        location: String,
        crownStyle: CrownStyle,
        avatarDataUrl: String?,
        preferredLanguage: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            requireUserId()
            val cleanName = displayName.trim().take(40)
            require(cleanName.length >= 2) { "Name must be at least 2 characters" }

            val profileUpdates = mutableMapOf<String, Any>(
                "displayName" to cleanName,
                "bio" to bio.trim().take(200),
                "occupation" to occupation.trim().take(60),
                "location" to location.trim().take(80),
                "crownStyle" to crownStyle.name,
                "preferredLanguage" to preferredLanguage.take(10),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (!avatarDataUrl.isNullOrBlank() && avatarDataUrl.length <= 350000) {
                profileUpdates["avatarUrl"] = avatarDataUrl
            }

            db.collection("public_profiles").document(uid).update(profileUpdates).await()
            db.collection("users").document(uid).update(
                mapOf(
                    "displayName" to cleanName,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "public_profiles/$uid")
            Result.failure(e)
        }
    }

    suspend fun adminModerateUser(
        targetUid: String,
        newStatus: AccountStatus,
        addWarning: Boolean,
        verificationBadge: VerificationBadge,
        faceVerified: Boolean,
        adminNote: String
    ): Result<Unit> = try {
        requireUserId()
        val profileUpdates = mutableMapOf<String, Any>(
            "accountStatus" to newStatus.name,
            "verificationBadge" to verificationBadge.name,
            "faceVerified" to faceVerified,
            "adminNote" to adminNote.trim().take(300),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (addWarning) {
            profileUpdates["warningCount"] = FieldValue.increment(1L)
        }
        db.collection("public_profiles").document(targetUid).update(profileUpdates).await()
        db.collection("users").document(targetUid).update(
            mapOf(
                "accountStatus" to newStatus.name,
                "faceVerified" to faceVerified,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "public_profiles/$targetUid")
        Result.failure(e)
    }

    suspend fun adminAdjustUserCoins(targetUid: String, deltaCoins: Long): Result<Unit> = try {
        requireUserId()
        val userRef = db.collection("users").document(targetUid)
        val snap = userRef.get().await()
        val current = snap.getLong("coinBalance") ?: 0L
        val next = (current + deltaCoins).coerceAtLeast(0L)
        userRef.update(
            mapOf(
                "coinBalance" to next,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "users/$targetUid")
        Result.failure(e)
    }
}
