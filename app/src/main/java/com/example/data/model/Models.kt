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

enum class CrownStyle(val label: String) {
    ROYAL_GOLD("Royal Gold"),
    CYBER_NEON("Cyber Neon"),
    EMBER_RUBY("Ember Ruby"),
    AURORA_PRISM("Aurora Prism");

    companion object {
        fun safeFrom(raw: String?): CrownStyle =
            entries.firstOrNull { it.name == raw } ?: ROYAL_GOLD
    }
}

enum class VerificationBadge {
    NONE, VERIFIED, VIP_CROWN, ADMIN;

    companion object {
        fun safeFrom(raw: String?): VerificationBadge =
            entries.firstOrNull { it.name == raw } ?: NONE
    }
}

enum class AccountStatus {
    ACTIVE, WARNED, SUSPENDED;

    companion object {
        fun safeFrom(raw: String?): AccountStatus =
            entries.firstOrNull { it.name == raw } ?: ACTIVE
    }
}

@Keep
@IgnoreExtraProperties
data class PublicProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val bio: String = "",
    val occupation: String = "",
    val location: String = "",
    val avatarUrl: String = "",
    val crownStyle: String = CrownStyle.ROYAL_GOLD.name,
    val faceVerified: Boolean = false,
    val verificationBadge: String = VerificationBadge.NONE.name,
    val accountStatus: String = AccountStatus.ACTIVE.name,
    val warningCount: Long = 0L,
    val adminNote: String = "",
    val preferredLanguage: String = "en",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class UserPrivate(
    @DocumentId val id: String = "",
    val userId: String = "",
    val email: String = "",
    val displayName: String = "",
    val coinBalance: Long = 500L,
    val totalEarnedCoins: Long = 500L,
    val totalSpentCoins: Long = 0L,
    val faceVerified: Boolean = false,
    val accountStatus: String = AccountStatus.ACTIVE.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class GameItem(
    @DocumentId val id: String = "",
    val title: String = "",
    val category: String = "",
    val description: String = "",
    val iconEmoji: String = "🎮",
    val accentColorHex: String = "#00E5FF",
    val playableType: String = "LUCKY_DICE",
    val minBetCoins: Long = 10L,
    val rewardCoins: Long = 50L,
    val activePlayers: Long = 120L,
    val enabled: Boolean = true,
    val featured: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class VoiceRoom(
    @DocumentId val id: String = "",
    val hostId: String = "",
    val hostName: String = "",
    val title: String = "",
    val gameCategory: String = "Ludo",
    val language: String = "English",
    val participantCount: Long = 1L,
    val live: Boolean = true,
    val locked: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class VoiceRoomMessage(
    @DocumentId val id: String = "",
    val roomId: String = "",
    val senderId: String = "",
    val senderName: String = "",
    val text: String = "",
    val emoji: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SocialPost(
    @DocumentId val id: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val authorAvatarUrl: String? = null,
    val authorCrown: String = CrownStyle.ROYAL_GOLD.name,
    val authorVerified: Boolean = false,
    val caption: String = "",
    val mediaType: String = "TEXT", // TEXT, PHOTO, VIDEO
    val mediaPreviewData: String? = null,
    val videoDurationSec: Long = 0L,
    val likesCount: Long = 0L,
    val commentsCount: Long = 0L,
    val sharesCount: Long = 0L,
    val moderationStatus: String = "APPROVED",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PostComment(
    @DocumentId val id: String = "",
    val postId: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val text: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Conversation(
    @DocumentId val id: String = "",
    val participantIds: List<String> = emptyList(),
    val participantNames: Map<String, String> = emptyMap(),
    val lastMessage: String = "",
    val lastGiftEmoji: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class DirectMessage(
    @DocumentId val id: String = "",
    val senderId: String = "",
    val senderName: String = "",
    val memberUids: List<String> = emptyList(),
    val text: String = "",
    val giftName: String? = null,
    val giftEmoji: String? = null,
    val giftCoins: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CoinTransaction(
    @DocumentId val id: String = "",
    val userId: String = "",
    val txType: String = "TOP_UP", // TOP_UP, WITHDRAW, GIFT_SENT, GAME_REWARD, ADMIN_ADJUST
    val amount: Long = 0L,
    val status: String = "COMPLETED", // COMPLETED, PENDING, APPROVED, REJECTED
    val paymentMethod: String = "In-App",
    val accountDetails: String? = null,
    val recipientName: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SupportTicket(
    @DocumentId val id: String = "",
    val userId: String = "",
    val userName: String = "",
    val subject: String = "",
    val category: String = "OTHER", // PAYMENT, ACCOUNT, BUG, REPORT, OTHER
    val message: String = "",
    val status: String = "OPEN", // OPEN, IN_PROGRESS, RESOLVED
    val adminReply: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class TicketReply(
    @DocumentId val id: String = "",
    val ticketUserId: String = "",
    val senderId: String = "",
    val senderName: String = "",
    val staff: Boolean = false,
    val text: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class EmojiPack(
    @DocumentId val id: String = "",
    val name: String = "",
    val emojis: List<String> = emptyList(),
    val premium: Boolean = false,
    val coinPrice: Long = 0L,
    val enabled: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SystemConfig(
    @DocumentId val id: String = "global",
    val maintenanceMode: Boolean = false,
    val adsEnabled: Boolean = true,
    val bannerAdText: String = "RAZIB PLACE Season 4 Tournament • Win 5,000 Bonus Coins!",
    val rewardedAdBonusCoins: Long = 35L,
    val defaultLanguage: String = "en",
    val enabledLanguages: List<String> = listOf("en", "bn", "ar", "es", "hi", "fr"),
    val minWithdrawCoins: Long = 200L,
    @ServerTimestamp val updatedAt: Timestamp? = null
)
