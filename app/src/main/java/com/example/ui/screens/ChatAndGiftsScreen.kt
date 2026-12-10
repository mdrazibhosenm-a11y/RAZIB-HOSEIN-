package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.Conversation
import com.example.data.model.DefaultCatalog
import com.example.data.model.DirectMessage
import com.example.data.model.EmojiPack
import com.example.data.model.PublicProfile
import com.example.data.model.VirtualGift
import com.example.i18n.LocalStrings
import com.example.ui.components.CrownAvatarFrame
import com.example.ui.theme.CrownGold
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.NeonMagenta

@Composable
fun ChatAndGiftsScreen(
    currentUserId: String,
    coinBalance: Long,
    activePlayers: List<PublicProfile>,
    conversations: List<Conversation>,
    activeConversationId: String?,
    directMessages: List<DirectMessage>,
    emojiPacks: List<EmojiPack>,
    onStartChatWith: (PublicProfile) -> Unit,
    onOpenConversation: (String?) -> Unit,
    onSendMessage: (Conversation, String) -> Unit,
    onSendGift: (Conversation, VirtualGift) -> Unit
) {
    val strings = LocalStrings.current
    val activeConv = conversations.firstOrNull { it.id == activeConversationId }

    if (activeConv != null) {
        BackHandler { onOpenConversation(null) }
        ConversationDetailPane(
            currentUserId = currentUserId,
            coinBalance = coinBalance,
            conversation = activeConv,
            messages = directMessages,
            emojiPacks = emojiPacks,
            onBack = { onOpenConversation(null) },
            onSendMessage = { txt -> onSendMessage(activeConv, txt) },
            onSendGift = { gift -> onSendGift(activeConv, gift) }
        )
    } else {
        val otherPlayers = remember(activePlayers, currentUserId) {
            activePlayers.filter { it.userId != currentUserId }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Text(
                    text = strings.liveChatTitle,
                    style = MaterialTheme.typography.titleLarge,
                    color = ElectricCyan
                )
            }

            if (otherPlayers.isNotEmpty()) {
                item {
                    Text(
                        text = "Active Global Players",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(8.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(otherPlayers, key = { it.userId }) { player ->
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier
                                    .width(120.dp)
                                    .clickable { onStartChatWith(player) }
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    CrownAvatarFrame(
                                        displayName = player.displayName,
                                        avatarDataUrl = player.avatarUrl,
                                        crownStyleRaw = player.crownStyle,
                                        verified = player.faceVerified,
                                        size = 46.dp
                                    )
                                    Text(
                                        text = player.displayName,
                                        style = MaterialTheme.typography.labelMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = player.location.ifBlank { "Global" },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item {
                Text(
                    text = "Recent Chats",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (conversations.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Filled.ChatBubbleOutline, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(38.dp))
                            Text(
                                text = "Tap any active player above to start live messaging or send a virtual gift!",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }
            } else {
                items(conversations, key = { it.id }) { conv ->
                    val peerName = conv.participantNames.entries.firstOrNull { it.key != currentUserId }?.value ?: "Player"
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenConversation(conv.id) }
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(peerName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text(
                                    text = conv.lastMessage,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (!conv.lastGiftEmoji.isNullOrBlank()) {
                                Text(conv.lastGiftEmoji, fontSize = 22.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ConversationDetailPane(
    currentUserId: String,
    coinBalance: Long,
    conversation: Conversation,
    messages: List<DirectMessage>,
    emojiPacks: List<EmojiPack>,
    onBack: () -> Unit,
    onSendMessage: (String) -> Unit,
    onSendGift: (VirtualGift) -> Unit
) {
    val strings = LocalStrings.current
    val peerName = conversation.participantNames.entries.firstOrNull { it.key != currentUserId }?.value ?: "Player"
    var input by remember { mutableStateOf("") }
    var showGiftDialog by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize()) {
        Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 4.dp) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                    Text(peerName, style = MaterialTheme.typography.titleLarge)
                }
                IconButton(
                    onClick = { showGiftDialog = true },
                    modifier = Modifier.testTag("open_gift_shop_button")
                ) {
                    Icon(Icons.Filled.CardGiftcard, contentDescription = strings.sendGift, tint = CrownGold)
                }
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(messages, key = { it.id }) { msg ->
                val isMe = msg.senderId == currentUserId
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = if (isMe) Alignment.CenterEnd else Alignment.CenterStart
                ) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (msg.giftCoins > 0) MaterialTheme.colorScheme.tertiaryContainer
                        else if (isMe) MaterialTheme.colorScheme.primaryContainer
                        else MaterialTheme.colorScheme.surfaceVariant,
                        modifier = if (msg.giftCoins > 0) Modifier.border(1.dp, CrownGold, RoundedCornerShape(16.dp)) else Modifier
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                            if (msg.giftCoins > 0 && !msg.giftEmoji.isNullOrBlank()) {
                                Text("${msg.giftEmoji} ${msg.giftName ?: "Gift"}", style = MaterialTheme.typography.titleMedium, color = CrownGold)
                            }
                            Text(msg.text, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
        }

        // Quick Admin-managed Emoji Bar
        val quickEmojis = remember(emojiPacks) { emojiPacks.flatMap { it.emojis }.take(12) }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            quickEmojis.forEach { emoji ->
                Text(
                    text = emoji,
                    fontSize = 20.sp,
                    modifier = Modifier.clickable { input += emoji }.padding(4.dp)
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                placeholder = { Text("Type a message...") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            IconButton(
                onClick = {
                    if (input.isNotBlank()) {
                        onSendMessage(input)
                        input = ""
                    }
                }
            ) {
                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send", tint = ElectricCyan)
            }
        }
    }

    if (showGiftDialog) {
        AlertDialog(
            onDismissRequest = { showGiftDialog = false },
            title = { Text("${strings.sendGift} (Balance: $coinBalance 🪙)") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    DefaultCatalog.virtualGifts.forEach { gift ->
                        val canAfford = coinBalance >= gift.coinCost
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(enabled = canAfford) {
                                    onSendGift(gift)
                                    showGiftDialog = false
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Text(gift.emoji, fontSize = 24.sp)
                                    Text(gift.name, style = MaterialTheme.typography.titleSmall)
                                }
                                Text(
                                    text = "${gift.coinCost} 🪙",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (canAfford) CrownGold else NeonMagenta
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showGiftDialog = false }) { Text("Close") }
            }
        )
    }
}
