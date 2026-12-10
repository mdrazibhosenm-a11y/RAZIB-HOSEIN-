package com.example.data.repository

import com.example.data.model.CoinTransaction
import com.example.data.model.Conversation
import com.example.data.model.DirectMessage
import com.example.data.model.SupportTicket
import com.example.data.model.TicketReply
import com.example.data.model.VirtualGift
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

class WalletMessagingRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUserId(): String =
        auth.currentUser?.uid ?: throw IllegalStateException("Google Sign-In required.")

    // --- Direct Conversations & Virtual Gifting ---
    fun observeConversations(uid: String): Flow<List<Conversation>> = flow {
        val path = "conversations"
        emitAll(
            db.collection(path)
                .whereArrayContains("participantIds", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Conversation::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) handleFirestoreError(fsErr ?: error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    suspend fun getOrCreateConversation(
        myUid: String,
        myName: String,
        peerUid: String,
        peerName: String
    ): Result<String> = try {
        requireUserId()
        val ids = listOf(myUid, peerUid).sorted()
        val convId = "${ids[0]}_${ids[1]}"
        val ref = db.collection("conversations").document(convId)
        val snap = ref.get().await()
        if (!snap.exists()) {
            ref.set(
                mapOf(
                    "participantIds" to ids,
                    "participantNames" to mapOf(
                        myUid to myName.ifBlank { "Player" }.take(40),
                        peerUid to peerName.ifBlank { "Player" }.take(40)
                    ),
                    "lastMessage" to "Started a chat on RAZIB PLACE",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
        Result.success(convId)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.CREATE, "conversations")
        Result.failure(e)
    }

    fun observeDirectMessages(convId: String, uid: String): Flow<List<DirectMessage>> = flow {
        val path = "conversations/$convId/messages"
        emitAll(
            db.collection("conversations").document(convId).collection("messages")
                .whereArrayContains("memberUids", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(DirectMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.createdAt?.seconds ?: Long.MAX_VALUE }
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) handleFirestoreError(fsErr ?: error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    suspend fun sendDirectMessage(
        convId: String,
        senderName: String,
        memberUids: List<String>,
        text: String
    ): Result<Unit> = try {
        val uid = requireUserId()
        val cleanText = text.trim().take(500)
        require(cleanText.isNotBlank()) { "Message cannot be empty" }
        db.collection("conversations").document(convId).collection("messages").document().set(
            mapOf(
                "senderId" to uid,
                "senderName" to senderName.ifBlank { "Player" }.take(40),
                "memberUids" to memberUids,
                "text" to cleanText,
                "giftCoins" to 0L,
                "createdAt" to FieldValue.serverTimestamp()
            )
        ).await()
        db.collection("conversations").document(convId).update(
            mapOf(
                "lastMessage" to cleanText.take(300),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.CREATE, "conversations/$convId/messages")
        Result.failure(e)
    }

    suspend fun sendVirtualGift(
        convId: String,
        senderName: String,
        memberUids: List<String>,
        recipientName: String,
        gift: VirtualGift
    ): Result<Unit> = try {
        val uid = requireUserId()
        val userRef = db.collection("users").document(uid)
        val snap = userRef.get().await()
        val balance = snap.getLong("coinBalance") ?: 0L
        require(balance >= gift.coinCost) { "Insufficient coins for ${gift.name}" }

        userRef.update(
            mapOf(
                "coinBalance" to (balance - gift.coinCost),
                "totalSpentCoins" to FieldValue.increment(gift.coinCost),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()

        db.collection("conversations").document(convId).collection("messages").document().set(
            mapOf(
                "senderId" to uid,
                "senderName" to senderName.ifBlank { "Player" }.take(40),
                "memberUids" to memberUids,
                "text" to "Sent ${gift.emoji} ${gift.name} (${gift.coinCost} coins)",
                "giftName" to gift.name.take(40),
                "giftEmoji" to gift.emoji.take(24),
                "giftCoins" to gift.coinCost,
                "createdAt" to FieldValue.serverTimestamp()
            )
        ).await()

        db.collection("conversations").document(convId).update(
            mapOf(
                "lastMessage" to "${gift.emoji} Sent ${gift.name}",
                "lastGiftEmoji" to gift.emoji,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()

        db.collection("coin_transactions").document().set(
            mapOf(
                "userId" to uid,
                "txType" to "GIFT_SENT",
                "amount" to gift.coinCost,
                "status" to "COMPLETED",
                "paymentMethod" to "Virtual Gift",
                "recipientName" to recipientName.take(60),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "conversations/$convId/messages")
        Result.failure(e)
    }

    // --- Coin Wallet & Transactions ---
    fun observeUserTransactions(uid: String): Flow<List<CoinTransaction>> = flow {
        val path = "coin_transactions"
        emitAll(
            db.collection(path)
                .whereEqualTo("userId", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(CoinTransaction::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) handleFirestoreError(fsErr ?: error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observeAllTransactionsForAdmin(): Flow<List<CoinTransaction>> = flow {
        val path = "coin_transactions"
        emitAll(
            db.collection(path)
                .snapshots()
                .map { snap ->
                    snap.toObjects(CoinTransaction::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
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

    suspend fun buyCoins(coins: Long, paymentMethod: String): Result<Unit> = try {
        val uid = requireUserId()
        require(coins > 0L) { "Coin amount must be positive" }
        db.collection("users").document(uid).update(
            mapOf(
                "coinBalance" to FieldValue.increment(coins),
                "totalEarnedCoins" to FieldValue.increment(coins),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        db.collection("coin_transactions").document().set(
            mapOf(
                "userId" to uid,
                "txType" to "TOP_UP",
                "amount" to coins,
                "status" to "COMPLETED",
                "paymentMethod" to paymentMethod.take(40),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.CREATE, "coin_transactions")
        Result.failure(e)
    }

    suspend fun requestWithdrawal(
        coins: Long,
        paymentMethod: String,
        accountDetails: String
    ): Result<Unit> = try {
        val uid = requireUserId()
        require(coins >= 1L) { "Invalid withdrawal amount" }
        val userRef = db.collection("users").document(uid)
        val balance = userRef.get().await().getLong("coinBalance") ?: 0L
        require(balance >= coins) { "Insufficient coin balance" }

        userRef.update(
            mapOf(
                "coinBalance" to (balance - coins),
                "totalSpentCoins" to FieldValue.increment(coins),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()

        db.collection("coin_transactions").document().set(
            mapOf(
                "userId" to uid,
                "txType" to "WITHDRAW",
                "amount" to coins,
                "status" to "PENDING",
                "paymentMethod" to paymentMethod.take(40),
                "accountDetails" to accountDetails.trim().take(120),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.CREATE, "coin_transactions")
        Result.failure(e)
    }

    suspend fun adminReviewWithdrawal(tx: CoinTransaction, approve: Boolean): Result<Unit> = try {
        requireUserId()
        val nextStatus = if (approve) "APPROVED" else "REJECTED"
        db.collection("coin_transactions").document(tx.id).update(
            mapOf(
                "status" to nextStatus,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        if (!approve) {
            db.collection("users").document(tx.userId).update(
                mapOf(
                    "coinBalance" to FieldValue.increment(tx.amount),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "coin_transactions/${tx.id}")
        Result.failure(e)
    }

    // --- Customer Service Support Tickets ---
    fun observeUserTickets(uid: String): Flow<List<SupportTicket>> = flow {
        val path = "support_tickets"
        emitAll(
            db.collection(path)
                .whereEqualTo("userId", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(SupportTicket::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) handleFirestoreError(fsErr ?: error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observeAllTicketsForAdmin(): Flow<List<SupportTicket>> = flow {
        val path = "support_tickets"
        emitAll(
            db.collection(path)
                .snapshots()
                .map { snap ->
                    snap.toObjects(SupportTicket::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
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

    suspend fun createSupportTicket(
        userName: String,
        subject: String,
        category: String,
        message: String
    ): Result<Unit> = try {
        val uid = requireUserId()
        val cleanSubject = subject.trim().take(100)
        val cleanMessage = message.trim().take(600)
        require(cleanSubject.length >= 2 && cleanMessage.length >= 2) { "Subject and message are required" }
        db.collection("support_tickets").document().set(
            mapOf(
                "userId" to uid,
                "userName" to userName.ifBlank { "Player" }.take(40),
                "subject" to cleanSubject,
                "category" to category,
                "message" to cleanMessage,
                "status" to "OPEN",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.CREATE, "support_tickets")
        Result.failure(e)
    }

    fun observeTicketReplies(ticketId: String, ticketUserId: String): Flow<List<TicketReply>> = flow {
        val path = "support_tickets/$ticketId/replies"
        emitAll(
            db.collection("support_tickets").document(ticketId).collection("replies")
                .whereEqualTo("ticketUserId", ticketUserId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(TicketReply::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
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

    suspend fun sendTicketReply(
        ticketId: String,
        ticketUserId: String,
        senderName: String,
        staff: Boolean,
        text: String,
        nextStatus: String? = null
    ): Result<Unit> = try {
        val uid = requireUserId()
        val cleanText = text.trim().take(500)
        require(cleanText.isNotBlank()) { "Reply cannot be empty" }
        db.collection("support_tickets").document(ticketId).collection("replies").document().set(
            mapOf(
                "ticketUserId" to ticketUserId,
                "senderId" to uid,
                "senderName" to senderName.ifBlank { "Support" }.take(40),
                "staff" to staff,
                "text" to cleanText,
                "createdAt" to FieldValue.serverTimestamp()
            )
        ).await()
        if (staff) {
            val updates = mutableMapOf<String, Any>(
                "adminReply" to cleanText.take(600),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (nextStatus != null) {
                updates["status"] = nextStatus
            }
            db.collection("support_tickets").document(ticketId).update(updates).await()
        }
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.CREATE, "support_tickets/$ticketId/replies")
        Result.failure(e)
    }

    suspend fun adminUpdateTicketStatus(ticketId: String, status: String): Result<Unit> = try {
        requireUserId()
        db.collection("support_tickets").document(ticketId).update(
            mapOf(
                "status" to status,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "support_tickets/$ticketId")
        Result.failure(e)
    }
}
