package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.CoinTransaction
import com.example.data.model.Conversation
import com.example.data.model.CrownStyle
import com.example.data.model.DefaultCatalog
import com.example.data.model.DirectMessage
import com.example.data.model.EmojiPack
import com.example.data.model.GameItem
import com.example.data.model.PostComment
import com.example.data.model.PublicProfile
import com.example.data.model.SocialPost
import com.example.data.model.SupportTicket
import com.example.data.model.SystemConfig
import com.example.data.model.TicketReply
import com.example.data.model.UiState
import com.example.data.model.UserPrivate
import com.example.data.model.VirtualGift
import com.example.data.model.VoiceRoom
import com.example.data.model.VoiceRoomMessage
import com.example.data.remote.unwrapFirestoreError
import com.example.data.repository.GamingVoiceRepository
import com.example.data.repository.SocialFeedRepository
import com.example.data.repository.UserProfileRepository
import com.example.data.repository.WalletMessagingRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class MainAppViewModel(
    private val currentUserId: String,
    private val userEmail: String,
    private val initialDisplayName: String,
    private val initialLanguageCode: String,
    private val userRepo: UserProfileRepository,
    private val gamingRepo: GamingVoiceRepository,
    private val feedRepo: SocialFeedRepository,
    private val walletRepo: WalletMessagingRepository
) : ViewModel() {

    private val _isAdmin = MutableStateFlow(false)
    val isAdmin: StateFlow<Boolean> = _isAdmin.asStateFlow()

    private val _isAdminCheckComplete = MutableStateFlow(false)
    val isAdminCheckComplete: StateFlow<Boolean> = _isAdminCheckComplete.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    private val _activeVoiceRoomId = MutableStateFlow<String?>(null)
    val activeVoiceRoomId: StateFlow<String?> = _activeVoiceRoomId.asStateFlow()

    private val _activeConversationId = MutableStateFlow<String?>(null)
    val activeConversationId: StateFlow<String?> = _activeConversationId.asStateFlow()

    private val _activeCommentsPostId = MutableStateFlow<String?>(null)
    val activeCommentsPostId: StateFlow<String?> = _activeCommentsPostId.asStateFlow()

    private val _activeTicket = MutableStateFlow<SupportTicket?>(null)
    val activeTicket: StateFlow<SupportTicket?> = _activeTicket.asStateFlow()

    init {
        viewModelScope.launch {
            try {
                userRepo.ensureUserProvisioned(
                    uid = currentUserId,
                    email = userEmail,
                    displayName = initialDisplayName,
                    preferredLanguage = initialLanguageCode
                )
                _isAdmin.value = userRepo.checkIsAdmin(currentUserId)
            } finally {
                _isAdminCheckComplete.value = true
            }
        }
    }

    val privateUserState: StateFlow<UiState<UserPrivate?>> = userRepo.observePrivateUser(currentUserId)
        .map<UserPrivate?, UiState<UserPrivate?>> { UiState.Success(it) }
        .catch { err ->
            val root = unwrapFirestoreError(err) ?: throw (err as CancellationException)
            Log.w("MainVM", "Error observing user", root)
            emit(UiState.Error(root.message ?: "Failed to load account"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val publicProfileState: StateFlow<UiState<PublicProfile?>> = userRepo.observePublicProfile(currentUserId)
        .map<PublicProfile?, UiState<PublicProfile?>> { UiState.Success(it) }
        .catch { err ->
            val root = unwrapFirestoreError(err) ?: throw (err as CancellationException)
            Log.w("MainVM", "Error observing profile", root)
            emit(UiState.Error(root.message ?: "Failed to load profile"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val activePlayers: StateFlow<List<PublicProfile>> = userRepo.observeActivePlayers()
        .catch { err ->
            val root = unwrapFirestoreError(err) ?: throw (err as CancellationException)
            Log.w("MainVM", "Error observing active players", root)
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val gamesState: StateFlow<List<GameItem>> = gamingRepo.observeEnabledGames()
        .map { cloudGames ->
            if (cloudGames.isEmpty()) DefaultCatalog.games25
            else {
                val cloudById = cloudGames.associateBy { it.id }
                val merged = DefaultCatalog.games25.mapNotNull { def ->
                    cloudById[def.id] ?: def
                }
                val extra = cloudGames.filter { cg -> DefaultCatalog.games25.none { it.id == cg.id } }
                (merged + extra).filter { it.enabled }
            }
        }
        .catch { err ->
            val root = unwrapFirestoreError(err) ?: throw (err as CancellationException)
            Log.w("MainVM", "Error observing games", root)
            emit(DefaultCatalog.games25)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), DefaultCatalog.games25)

    val voiceRooms: StateFlow<List<VoiceRoom>> = gamingRepo.observeLiveVoiceRooms()
        .catch { err ->
            val root = unwrapFirestoreError(err) ?: throw (err as CancellationException)
            Log.w("MainVM", "Error observing voice rooms", root)
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val activeVoiceMessages: StateFlow<List<VoiceRoomMessage>> = _activeVoiceRoomId
        .flatMapLatest { roomId ->
            if (roomId == null) flowOf(emptyList())
            else gamingRepo.observeVoiceRoomMessages(roomId)
        }
        .catch { err ->
            val root = unwrapFirestoreError(err) ?: throw (err as CancellationException)
            Log.w("MainVM", "Error observing voice messages", root)
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val emojiPacks: StateFlow<List<EmojiPack>> = gamingRepo.observeEnabledEmojiPacks()
        .map { packs -> if (packs.isEmpty()) DefaultCatalog.defaultEmojiPacks else packs }
        .catch { err ->
            val root = unwrapFirestoreError(err) ?: throw (err as CancellationException)
            Log.w("MainVM", "Error observing emoji packs", root)
            emit(DefaultCatalog.defaultEmojiPacks)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), DefaultCatalog.defaultEmojiPacks)

    val systemConfig: StateFlow<SystemConfig> = gamingRepo.observeSystemConfig()
        .catch { err ->
            val root = unwrapFirestoreError(err) ?: throw (err as CancellationException)
            Log.w("MainVM", "Error observing system config", root)
            emit(SystemConfig())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), SystemConfig())

    val postsState: StateFlow<UiState<List<SocialPost>>> = feedRepo.observeApprovedPosts()
        .map<List<SocialPost>, UiState<List<SocialPost>>> { UiState.Success(it) }
        .catch { err ->
            val root = unwrapFirestoreError(err) ?: throw (err as CancellationException)
            Log.w("MainVM", "Error observing posts", root)
            emit(UiState.Error(root.message ?: "Failed to load feed"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val activePostComments: StateFlow<List<PostComment>> = _activeCommentsPostId
        .flatMapLatest { postId ->
            if (postId == null) flowOf(emptyList())
            else feedRepo.observeComments(postId)
        }
        .catch { err ->
            val root = unwrapFirestoreError(err) ?: throw (err as CancellationException)
            Log.w("MainVM", "Error observing comments", root)
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val conversations: StateFlow<List<Conversation>> = walletRepo.observeConversations(currentUserId)
        .catch { err ->
            val root = unwrapFirestoreError(err) ?: throw (err as CancellationException)
            Log.w("MainVM", "Error observing conversations", root)
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val activeDirectMessages: StateFlow<List<DirectMessage>> = _activeConversationId
        .flatMapLatest { convId ->
            if (convId == null) flowOf(emptyList())
            else walletRepo.observeDirectMessages(convId, currentUserId)
        }
        .catch { err ->
            val root = unwrapFirestoreError(err) ?: throw (err as CancellationException)
            Log.w("MainVM", "Error observing direct messages", root)
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val transactions: StateFlow<List<CoinTransaction>> = walletRepo.observeUserTransactions(currentUserId)
        .catch { err ->
            val root = unwrapFirestoreError(err) ?: throw (err as CancellationException)
            Log.w("MainVM", "Error observing transactions", root)
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val supportTickets: StateFlow<List<SupportTicket>> = walletRepo.observeUserTickets(currentUserId)
        .catch { err ->
            val root = unwrapFirestoreError(err) ?: throw (err as CancellationException)
            Log.w("MainVM", "Error observing tickets", root)
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val activeTicketReplies: StateFlow<List<TicketReply>> = _activeTicket
        .flatMapLatest { ticket ->
            if (ticket == null) flowOf(emptyList())
            else walletRepo.observeTicketReplies(ticket.id, ticket.userId)
        }
        .catch { err ->
            val root = unwrapFirestoreError(err) ?: throw (err as CancellationException)
            Log.w("MainVM", "Error observing ticket replies", root)
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    fun clearBanner() {
        _statusBanner.value = null
    }

    fun showMessage(msg: String) {
        _statusBanner.value = msg
    }

    fun completeFaceVerification(onDone: () -> Unit = {}) {
        viewModelScope.launch {
            userRepo.completeFaceVerification()
                .onSuccess {
                    _statusBanner.value = "Face verification complete! Gaming Hub unlocked."
                    onDone()
                }
                .onFailure { _statusBanner.value = it.localizedMessage ?: "Verification failed" }
        }
    }

    fun updateProfile(
        displayName: String,
        bio: String,
        occupation: String,
        location: String,
        crownStyle: CrownStyle,
        avatarDataUrl: String?,
        preferredLanguage: String
    ) {
        viewModelScope.launch {
            userRepo.updateProfileCustomization(
                displayName, bio, occupation, location, crownStyle, avatarDataUrl, preferredLanguage
            ).onSuccess {
                _statusBanner.value = "Profile updated!"
            }.onFailure {
                _statusBanner.value = it.localizedMessage ?: "Could not update profile"
            }
        }
    }

    fun awardGameWin(coins: Long, gameTitle: String) {
        viewModelScope.launch {
            gamingRepo.awardGameCoins(currentUserId, coins, gameTitle)
                .onSuccess { _statusBanner.value = "+$coins coins won in $gameTitle!" }
                .onFailure { _statusBanner.value = it.localizedMessage ?: "Reward failed" }
        }
    }

    fun createVoiceRoom(title: String, category: String, language: String) {
        val profile = (publicProfileState.value as? UiState.Success)?.data
        val hostName = profile?.displayName?.ifBlank { initialDisplayName } ?: initialDisplayName
        viewModelScope.launch {
            gamingRepo.createVoiceRoom(currentUserId, hostName, title, category, language)
                .onSuccess { roomId ->
                    _activeVoiceRoomId.value = roomId
                    _statusBanner.value = "Voice room live!"
                }
                .onFailure { _statusBanner.value = it.localizedMessage ?: "Failed to start room" }
        }
    }

    fun joinVoiceRoom(roomId: String) {
        viewModelScope.launch {
            _activeVoiceRoomId.value = roomId
            gamingRepo.updateVoiceRoomParticipants(roomId, 1L)
        }
    }

    fun leaveVoiceRoom() {
        val roomId = _activeVoiceRoomId.value ?: return
        _activeVoiceRoomId.value = null
        viewModelScope.launch {
            gamingRepo.updateVoiceRoomParticipants(roomId, -1L)
        }
    }

    fun sendVoiceMessage(roomId: String, text: String, emoji: String? = null) {
        val profile = (publicProfileState.value as? UiState.Success)?.data
        val name = profile?.displayName?.ifBlank { initialDisplayName } ?: initialDisplayName
        viewModelScope.launch {
            gamingRepo.sendVoiceRoomMessage(roomId, currentUserId, name, text, emoji)
                .onFailure { _statusBanner.value = it.localizedMessage ?: "Failed to send" }
        }
    }

    fun createPost(
        caption: String,
        mediaType: String,
        mediaPreviewData: String?,
        videoDurationSec: Long
    ) {
        val profile = (publicProfileState.value as? UiState.Success)?.data
            ?: PublicProfile(userId = currentUserId, displayName = initialDisplayName)
        viewModelScope.launch {
            feedRepo.createPost(profile, caption, mediaType, mediaPreviewData, videoDurationSec)
                .onSuccess { _statusBanner.value = "Posted to RAZIB PLACE feed!" }
                .onFailure { _statusBanner.value = it.localizedMessage ?: "Post failed" }
        }
    }

    fun togglePostLike(postId: String) {
        viewModelScope.launch {
            feedRepo.toggleLike(postId)
        }
    }

    fun sharePost(postId: String) {
        viewModelScope.launch {
            feedRepo.incrementShare(postId)
                .onSuccess { _statusBanner.value = "Post shared!" }
        }
    }

    fun openPostComments(postId: String?) {
        _activeCommentsPostId.value = postId
    }

    fun addPostComment(postId: String, text: String) {
        val profile = (publicProfileState.value as? UiState.Success)?.data
        val name = profile?.displayName?.ifBlank { initialDisplayName } ?: initialDisplayName
        viewModelScope.launch {
            feedRepo.addComment(postId, name, text)
                .onFailure { _statusBanner.value = it.localizedMessage ?: "Comment failed" }
        }
    }

    fun startChatWith(peer: PublicProfile) {
        val profile = (publicProfileState.value as? UiState.Success)?.data
        val myName = profile?.displayName?.ifBlank { initialDisplayName } ?: initialDisplayName
        viewModelScope.launch {
            walletRepo.getOrCreateConversation(currentUserId, myName, peer.userId, peer.displayName)
                .onSuccess { convId -> _activeConversationId.value = convId }
                .onFailure { _statusBanner.value = it.localizedMessage ?: "Could not open chat" }
        }
    }

    fun openConversation(convId: String?) {
        _activeConversationId.value = convId
    }

    fun sendDirectMessage(conversation: Conversation, text: String) {
        val profile = (publicProfileState.value as? UiState.Success)?.data
        val myName = profile?.displayName?.ifBlank { initialDisplayName } ?: initialDisplayName
        viewModelScope.launch {
            walletRepo.sendDirectMessage(conversation.id, myName, conversation.participantIds, text)
                .onFailure { _statusBanner.value = it.localizedMessage ?: "Message failed" }
        }
    }

    fun sendVirtualGift(conversation: Conversation, gift: VirtualGift) {
        val profile = (publicProfileState.value as? UiState.Success)?.data
        val myName = profile?.displayName?.ifBlank { initialDisplayName } ?: initialDisplayName
        val peerName = conversation.participantNames.entries.firstOrNull { it.key != currentUserId }?.value ?: "Player"
        viewModelScope.launch {
            walletRepo.sendVirtualGift(
                conversation.id, myName, conversation.participantIds, peerName, gift
            ).onSuccess {
                _statusBanner.value = "Sent ${gift.emoji} ${gift.name}!"
            }.onFailure {
                _statusBanner.value = it.localizedMessage ?: "Gift failed"
            }
        }
    }

    fun buyCoins(coins: Long, method: String) {
        viewModelScope.launch {
            walletRepo.buyCoins(coins, method)
                .onSuccess { _statusBanner.value = "+$coins coins added to wallet!" }
                .onFailure { _statusBanner.value = it.localizedMessage ?: "Purchase failed" }
        }
    }

    fun requestWithdraw(coins: Long, method: String, accountDetails: String) {
        viewModelScope.launch {
            walletRepo.requestWithdrawal(coins, method, accountDetails)
                .onSuccess { _statusBanner.value = "Withdrawal request submitted for Admin review." }
                .onFailure { _statusBanner.value = it.localizedMessage ?: "Withdrawal failed" }
        }
    }

    fun submitSupportTicket(subject: String, category: String, message: String) {
        val profile = (publicProfileState.value as? UiState.Success)?.data
        val myName = profile?.displayName?.ifBlank { initialDisplayName } ?: initialDisplayName
        viewModelScope.launch {
            walletRepo.createSupportTicket(myName, subject, category, message)
                .onSuccess { _statusBanner.value = "Support ticket opened!" }
                .onFailure { _statusBanner.value = it.localizedMessage ?: "Failed to submit ticket" }
        }
    }

    fun openTicket(ticket: SupportTicket?) {
        _activeTicket.value = ticket
    }

    fun sendTicketReply(ticket: SupportTicket, text: String) {
        val profile = (publicProfileState.value as? UiState.Success)?.data
        val myName = profile?.displayName?.ifBlank { initialDisplayName } ?: initialDisplayName
        viewModelScope.launch {
            walletRepo.sendTicketReply(ticket.id, ticket.userId, myName, staff = false, text = text)
                .onFailure { _statusBanner.value = it.localizedMessage ?: "Reply failed" }
        }
    }
}
