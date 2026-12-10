package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.AccountStatus
import com.example.data.model.CoinTransaction
import com.example.data.model.DefaultCatalog
import com.example.data.model.EmojiPack
import com.example.data.model.GameItem
import com.example.data.model.PublicProfile
import com.example.data.model.SocialPost
import com.example.data.model.SupportTicket
import com.example.data.model.SystemConfig
import com.example.data.model.UserPrivate
import com.example.data.model.VerificationBadge
import com.example.data.model.VoiceRoom
import com.example.data.remote.unwrapFirestoreError
import com.example.data.repository.GamingVoiceRepository
import com.example.data.repository.SocialFeedRepository
import com.example.data.repository.UserProfileRepository
import com.example.data.repository.WalletMessagingRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class AdminViewModel(
    private val adminUid: String,
    private val userRepo: UserProfileRepository,
    private val gamingRepo: GamingVoiceRepository,
    private val feedRepo: SocialFeedRepository,
    private val walletRepo: WalletMessagingRepository
) : ViewModel() {

    private val _adminBanner = MutableStateFlow<String?>(null)
    val adminBanner: StateFlow<String?> = _adminBanner.asStateFlow()

    val allProfiles: StateFlow<List<PublicProfile>> = userRepo.observeAllProfilesForAdmin()
        .catch { err ->
            val root = unwrapFirestoreError(err) ?: throw (err as CancellationException)
            Log.w("AdminVM", "Error observing profiles", root)
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val allPrivateUsers: StateFlow<List<UserPrivate>> = userRepo.observeAllPrivateUsersForAdmin()
        .catch { err ->
            val root = unwrapFirestoreError(err) ?: throw (err as CancellationException)
            Log.w("AdminVM", "Error observing users", root)
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val allPosts: StateFlow<List<SocialPost>> = feedRepo.observeAllPostsForAdmin()
        .catch { err ->
            val root = unwrapFirestoreError(err) ?: throw (err as CancellationException)
            Log.w("AdminVM", "Error observing posts", root)
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val allGames: StateFlow<List<GameItem>> = gamingRepo.observeAllGamesForAdmin()
        .map { cloudGames ->
            val cloudMap = cloudGames.associateBy { it.id }
            val merged = DefaultCatalog.games25.map { def -> cloudMap[def.id] ?: def }
            val extra = cloudGames.filter { cg -> DefaultCatalog.games25.none { it.id == cg.id } }
            merged + extra
        }
        .catch { err ->
            val root = unwrapFirestoreError(err) ?: throw (err as CancellationException)
            Log.w("AdminVM", "Error observing games", root)
            emit(DefaultCatalog.games25)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), DefaultCatalog.games25)

    val allEmojiPacks: StateFlow<List<EmojiPack>> = gamingRepo.observeAllEmojiPacksForAdmin()
        .catch { err ->
            val root = unwrapFirestoreError(err) ?: throw (err as CancellationException)
            Log.w("AdminVM", "Error observing emoji packs", root)
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val allVoiceRooms: StateFlow<List<VoiceRoom>> = gamingRepo.observeAllVoiceRoomsForAdmin()
        .catch { err ->
            val root = unwrapFirestoreError(err) ?: throw (err as CancellationException)
            Log.w("AdminVM", "Error observing voice rooms", root)
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val allTransactions: StateFlow<List<CoinTransaction>> = walletRepo.observeAllTransactionsForAdmin()
        .catch { err ->
            val root = unwrapFirestoreError(err) ?: throw (err as CancellationException)
            Log.w("AdminVM", "Error observing transactions", root)
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val allTickets: StateFlow<List<SupportTicket>> = walletRepo.observeAllTicketsForAdmin()
        .catch { err ->
            val root = unwrapFirestoreError(err) ?: throw (err as CancellationException)
            Log.w("AdminVM", "Error observing tickets", root)
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val systemConfig: StateFlow<SystemConfig> = gamingRepo.observeSystemConfig()
        .catch { err ->
            val root = unwrapFirestoreError(err) ?: throw (err as CancellationException)
            Log.w("AdminVM", "Error observing config", root)
            emit(SystemConfig())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), SystemConfig())

    fun clearBanner() {
        _adminBanner.value = null
    }

    fun moderateUser(
        targetUid: String,
        status: AccountStatus,
        addWarning: Boolean,
        badge: VerificationBadge,
        faceVerified: Boolean,
        note: String
    ) {
        viewModelScope.launch {
            userRepo.adminModerateUser(targetUid, status, addWarning, badge, faceVerified, note)
                .onSuccess { _adminBanner.value = "User updated ($status)" }
                .onFailure { _adminBanner.value = it.localizedMessage ?: "Failed" }
        }
    }

    fun adjustUserCoins(targetUid: String, delta: Long) {
        viewModelScope.launch {
            userRepo.adminAdjustUserCoins(targetUid, delta)
                .onSuccess { _adminBanner.value = "Adjusted coins by $delta" }
                .onFailure { _adminBanner.value = it.localizedMessage ?: "Failed" }
        }
    }

    fun moderatePost(postId: String, status: String) {
        viewModelScope.launch {
            feedRepo.adminSetPostStatus(postId, status)
                .onSuccess { _adminBanner.value = "Post marked $status" }
                .onFailure { _adminBanner.value = it.localizedMessage ?: "Failed" }
        }
    }

    fun deletePost(postId: String) {
        viewModelScope.launch {
            feedRepo.deletePost(postId)
                .onSuccess { _adminBanner.value = "Post removed permanently" }
                .onFailure { _adminBanner.value = it.localizedMessage ?: "Delete failed" }
        }
    }

    fun sync25GamesCatalog() {
        viewModelScope.launch {
            gamingRepo.seedDefault25Games()
                .onSuccess { _adminBanner.value = "Synced 25 games to cloud catalog!" }
                .onFailure { _adminBanner.value = it.localizedMessage ?: "Sync failed" }
        }
    }

    fun toggleGame(game: GameItem, enabled: Boolean, featured: Boolean) {
        viewModelScope.launch {
            gamingRepo.adminToggleGame(game, enabled, featured)
                .onSuccess { _adminBanner.value = "${game.title} updated" }
                .onFailure { _adminBanner.value = it.localizedMessage ?: "Update failed" }
        }
    }

    fun createEmojiPack(name: String, emojisRaw: String, premium: Boolean, price: Long) {
        val emojis = emojisRaw.split(" ", ",").map { it.trim() }.filter { it.isNotEmpty() }.take(24)
        if (emojis.isEmpty()) {
            _adminBanner.value = "Add at least one emoji"
            return
        }
        viewModelScope.launch {
            gamingRepo.adminCreateEmojiPack(name, emojis, premium, price)
                .onSuccess { _adminBanner.value = "Emoji pack '$name' published!" }
                .onFailure { _adminBanner.value = it.localizedMessage ?: "Failed" }
        }
    }

    fun deleteEmojiPack(packId: String) {
        viewModelScope.launch {
            gamingRepo.adminDeleteEmojiPack(packId)
                .onSuccess { _adminBanner.value = "Emoji pack removed" }
                .onFailure { _adminBanner.value = it.localizedMessage ?: "Delete failed" }
        }
    }

    fun controlVoiceRoom(roomId: String, live: Boolean, locked: Boolean) {
        viewModelScope.launch {
            gamingRepo.adminControlVoiceRoom(roomId, live, locked)
                .onSuccess { _adminBanner.value = "Voice room updated" }
                .onFailure { _adminBanner.value = it.localizedMessage ?: "Update failed" }
        }
    }

    fun reviewWithdrawal(tx: CoinTransaction, approve: Boolean) {
        viewModelScope.launch {
            walletRepo.adminReviewWithdrawal(tx, approve)
                .onSuccess {
                    _adminBanner.value = if (approve) "Withdrawal approved!" else "Withdrawal rejected & coins refunded"
                }
                .onFailure { _adminBanner.value = it.localizedMessage ?: "Review failed" }
        }
    }

    fun replySupportTicket(ticket: SupportTicket, replyText: String, nextStatus: String) {
        viewModelScope.launch {
            walletRepo.sendTicketReply(
                ticketId = ticket.id,
                ticketUserId = ticket.userId,
                senderName = "RAZIB Support Admin",
                staff = true,
                text = replyText,
                nextStatus = nextStatus
            ).onSuccess {
                _adminBanner.value = "Reply sent & status set to $nextStatus"
            }.onFailure {
                _adminBanner.value = it.localizedMessage ?: "Reply failed"
            }
        }
    }

    fun saveSystemConfig(config: SystemConfig) {
        viewModelScope.launch {
            gamingRepo.adminSaveSystemConfig(config)
                .onSuccess { _adminBanner.value = "Global settings & language packs saved!" }
                .onFailure { _adminBanner.value = it.localizedMessage ?: "Save failed" }
        }
    }
}
