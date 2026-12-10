package com.example.data.repository

import com.example.data.model.DefaultCatalog
import com.example.data.model.EmojiPack
import com.example.data.model.GameItem
import com.example.data.model.SystemConfig
import com.example.data.model.VoiceRoom
import com.example.data.model.VoiceRoomMessage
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

class GamingVoiceRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUserId(): String =
        auth.currentUser?.uid ?: throw IllegalStateException("Google Sign-In required.")

    fun observeEnabledGames(): Flow<List<GameItem>> = flow {
        val path = "games"
        emitAll(
            db.collection(path)
                .whereEqualTo("enabled", true)
                .snapshots()
                .map { snap -> snap.toObjects(GameItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser != null) handleFirestoreError(fsErr ?: error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observeAllGamesForAdmin(): Flow<List<GameItem>> = flow {
        val path = "games"
        emitAll(
            db.collection(path)
                .snapshots()
                .map { snap -> snap.toObjects(GameItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser != null) handleFirestoreError(fsErr ?: error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    suspend fun seedDefault25Games(): Result<Unit> = try {
        requireUserId()
        val batch = db.batch()
        DefaultCatalog.games25.forEach { game ->
            val ref = db.collection("games").document(game.id)
            batch.set(
                ref,
                mapOf(
                    "title" to game.title,
                    "category" to game.category,
                    "description" to game.description,
                    "iconEmoji" to game.iconEmoji,
                    "accentColorHex" to game.accentColorHex,
                    "playableType" to game.playableType,
                    "minBetCoins" to game.minBetCoins,
                    "rewardCoins" to game.rewardCoins,
                    "activePlayers" to game.activePlayers,
                    "enabled" to game.enabled,
                    "featured" to game.featured,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
        }
        batch.commit().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "games")
        Result.failure(e)
    }

    suspend fun adminToggleGame(game: GameItem, enabled: Boolean, featured: Boolean): Result<Unit> = try {
        requireUserId()
        val ref = db.collection("games").document(game.id)
        val snap = ref.get().await()
        if (!snap.exists()) {
            ref.set(
                mapOf(
                    "title" to game.title,
                    "category" to game.category,
                    "description" to game.description,
                    "iconEmoji" to game.iconEmoji,
                    "accentColorHex" to game.accentColorHex,
                    "playableType" to game.playableType,
                    "minBetCoins" to game.minBetCoins,
                    "rewardCoins" to game.rewardCoins,
                    "activePlayers" to game.activePlayers,
                    "enabled" to enabled,
                    "featured" to featured,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } else {
            ref.update(
                mapOf(
                    "enabled" to enabled,
                    "featured" to featured,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "games/${game.id}")
        Result.failure(e)
    }

    suspend fun awardGameCoins(uid: String, coins: Long, gameTitle: String): Result<Unit> = try {
        requireUserId()
        val cleanCoins = coins.coerceAtLeast(1L)
        db.collection("users").document(uid).update(
            mapOf(
                "coinBalance" to FieldValue.increment(cleanCoins),
                "totalEarnedCoins" to FieldValue.increment(cleanCoins),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        db.collection("coin_transactions").document().set(
            mapOf(
                "userId" to uid,
                "txType" to "GAME_REWARD",
                "amount" to cleanCoins,
                "status" to "COMPLETED",
                "paymentMethod" to "Arena Win",
                "recipientName" to gameTitle.take(60),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "users/$uid")
        Result.failure(e)
    }

    // --- Voice Rooms ---
    fun observeLiveVoiceRooms(): Flow<List<VoiceRoom>> = flow {
        val path = "voice_rooms"
        emitAll(
            db.collection(path)
                .whereEqualTo("live", true)
                .snapshots()
                .map { snap -> snap.toObjects(VoiceRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser != null) handleFirestoreError(fsErr ?: error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observeAllVoiceRoomsForAdmin(): Flow<List<VoiceRoom>> = flow {
        val path = "voice_rooms"
        emitAll(
            db.collection(path)
                .snapshots()
                .map { snap -> snap.toObjects(VoiceRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser != null) handleFirestoreError(fsErr ?: error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    suspend fun createVoiceRoom(
        hostId: String,
        hostName: String,
        title: String,
        category: String,
        language: String
    ): Result<String> = try {
        requireUserId()
        val ref = db.collection("voice_rooms").document()
        ref.set(
            mapOf(
                "hostId" to hostId,
                "hostName" to hostName.trim().ifBlank { "Host" }.take(40),
                "title" to title.trim().take(80),
                "gameCategory" to category.trim().take(30),
                "language" to language.trim().take(20),
                "participantCount" to 1L,
                "live" to true,
                "locked" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Result.success(ref.id)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.CREATE, "voice_rooms")
        Result.failure(e)
    }

    suspend fun updateVoiceRoomParticipants(roomId: String, delta: Long): Result<Unit> = try {
        requireUserId()
        val ref = db.collection("voice_rooms").document(roomId)
        val current = ref.get().await().getLong("participantCount") ?: 1L
        val next = (current + delta).coerceIn(0L, 500L)
        ref.update(
            mapOf(
                "participantCount" to next,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "voice_rooms/$roomId")
        Result.failure(e)
    }

    suspend fun adminControlVoiceRoom(roomId: String, live: Boolean, locked: Boolean): Result<Unit> = try {
        requireUserId()
        db.collection("voice_rooms").document(roomId).update(
            mapOf(
                "live" to live,
                "locked" to locked,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "voice_rooms/$roomId")
        Result.failure(e)
    }

    fun observeVoiceRoomMessages(roomId: String): Flow<List<VoiceRoomMessage>> = flow {
        val path = "voice_rooms/$roomId/messages"
        emitAll(
            db.collection("voice_rooms").document(roomId).collection("messages")
                .whereEqualTo("roomId", roomId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(VoiceRoomMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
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

    suspend fun sendVoiceRoomMessage(
        roomId: String,
        senderId: String,
        senderName: String,
        text: String,
        emoji: String? = null
    ): Result<Unit> = try {
        requireUserId()
        val payload = mapOf(
            "roomId" to roomId,
            "senderId" to senderId,
            "senderName" to senderName.trim().ifBlank { "Player" }.take(40),
            "text" to text.trim().take(300),
            "emoji" to emoji?.take(24),
            "createdAt" to FieldValue.serverTimestamp()
        ).filterValues { it != null }
        db.collection("voice_rooms").document(roomId).collection("messages").document().set(payload).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.CREATE, "voice_rooms/$roomId/messages")
        Result.failure(e)
    }

    // --- Emoji Packs ---
    fun observeEnabledEmojiPacks(): Flow<List<EmojiPack>> = flow {
        val path = "emoji_packs"
        emitAll(
            db.collection(path)
                .whereEqualTo("enabled", true)
                .snapshots()
                .map { snap -> snap.toObjects(EmojiPack::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser != null) handleFirestoreError(fsErr ?: error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observeAllEmojiPacksForAdmin(): Flow<List<EmojiPack>> = flow {
        val path = "emoji_packs"
        emitAll(
            db.collection(path)
                .snapshots()
                .map { snap -> snap.toObjects(EmojiPack::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser != null) handleFirestoreError(fsErr ?: error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    suspend fun adminCreateEmojiPack(name: String, emojis: List<String>, premium: Boolean, coinPrice: Long): Result<Unit> = try {
        requireUserId()
        db.collection("emoji_packs").document().set(
            mapOf(
                "name" to name.trim().take(40),
                "emojis" to emojis.take(24),
                "premium" to premium,
                "coinPrice" to coinPrice.coerceAtLeast(0L),
                "enabled" to true,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.CREATE, "emoji_packs")
        Result.failure(e)
    }

    suspend fun adminDeleteEmojiPack(packId: String): Result<Unit> = try {
        requireUserId()
        db.collection("emoji_packs").document(packId).delete().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.DELETE, "emoji_packs/$packId")
        Result.failure(e)
    }

    // --- System Config & Ads ---
    fun observeSystemConfig(): Flow<SystemConfig> = flow {
        val path = "system_config/global"
        emitAll(
            db.collection("system_config").document("global")
                .snapshots()
                .map { snap ->
                    snap.toObject(SystemConfig::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        ?: SystemConfig()
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser != null) handleFirestoreError(fsErr ?: error, OperationType.GET, path)
                    throw error
                }
        )
    }

    suspend fun adminSaveSystemConfig(config: SystemConfig): Result<Unit> = try {
        requireUserId()
        db.collection("system_config").document("global").set(
            mapOf(
                "maintenanceMode" to config.maintenanceMode,
                "adsEnabled" to config.adsEnabled,
                "bannerAdText" to config.bannerAdText.trim().take(160),
                "rewardedAdBonusCoins" to config.rewardedAdBonusCoins.coerceIn(0L, 10000L),
                "defaultLanguage" to config.defaultLanguage.take(10),
                "enabledLanguages" to config.enabledLanguages.take(12).ifEmpty { listOf("en") },
                "minWithdrawCoins" to config.minWithdrawCoins.coerceIn(10L, 1000000L),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "system_config/global")
        Result.failure(e)
    }
}
