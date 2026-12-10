package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.CoinTransaction
import com.example.data.model.EmojiPack
import com.example.data.model.GameItem
import com.example.data.model.SupportTicket
import com.example.data.model.SystemConfig
import com.example.data.model.VoiceRoom
import com.example.ui.theme.CrownGold
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldVerified
import com.example.ui.theme.MidnightVoid
import com.example.ui.theme.NeonMagenta

@Composable
fun AdminFeaturesGamesTab(
    games: List<GameItem>,
    emojiPacks: List<EmojiPack>,
    voiceRooms: List<VoiceRoom>,
    systemConfig: SystemConfig,
    onSync25Games: () -> Unit,
    onToggleGame: (GameItem, Boolean, Boolean) -> Unit,
    onCreateEmojiPack: (String, String, Boolean, Long) -> Unit,
    onDeleteEmojiPack: (String) -> Unit,
    onControlVoiceRoom: (String, Boolean, Boolean) -> Unit,
    onSaveConfig: (SystemConfig) -> Unit
) {
    var showAddEmoji by remember { mutableStateOf(false) }
    var adText by remember(systemConfig.bannerAdText) { mutableStateOf(systemConfig.bannerAdText) }
    var adsOn by remember(systemConfig.adsEnabled) { mutableStateOf(systemConfig.adsEnabled) }
    var adRewardStr by remember(systemConfig.rewardedAdBonusCoins) {
        mutableStateOf(systemConfig.rewardedAdBonusCoins.toString())
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Ads & Promotions Control", style = MaterialTheme.typography.titleMedium, color = CrownGold)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Enable In-App Ads & Rewarded Bonus")
                        Switch(checked = adsOn, onCheckedChange = { adsOn = it })
                    }
                    OutlinedTextField(
                        value = adText,
                        onValueChange = { adText = it },
                        label = { Text("Banner Ad Text") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = adRewardStr,
                        onValueChange = { adRewardStr = it.filter { c -> c.isDigit() } },
                        label = { Text("Rewarded Ad Bonus Coins") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = {
                            onSaveConfig(
                                systemConfig.copy(
                                    adsEnabled = adsOn,
                                    bannerAdText = adText,
                                    rewardedAdBonusCoins = adRewardStr.toLongOrNull() ?: 35L
                                )
                            )
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Save Ads Config") }
                }
            }
        }

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Emoji Packs (${emojiPacks.size})", style = MaterialTheme.typography.titleMedium, color = ElectricCyan)
                Button(onClick = { showAddEmoji = true }) {
                    Icon(Icons.Filled.Add, contentDescription = null)
                    Spacer(Modifier.width(4.dp))
                    Text("Add Pack")
                }
            }
        }

        items(emojiPacks, key = { it.id }) { pack ->
            Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${pack.name} (${if (pack.premium) "${pack.coinPrice} 🪙" else "Free"})", style = MaterialTheme.typography.titleSmall)
                        Text(pack.emojis.joinToString(" "), style = MaterialTheme.typography.bodyLarge)
                    }
                    IconButton(onClick = { onDeleteEmojiPack(pack.id) }) {
                        Icon(Icons.Filled.Delete, contentDescription = "Delete pack", tint = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }

        item {
            Text("Voice Rooms Control (${voiceRooms.size})", style = MaterialTheme.typography.titleMedium, color = NeonMagenta)
        }
        items(voiceRooms, key = { it.id }) { room ->
            Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(room.title, style = MaterialTheme.typography.titleSmall)
                        Text("Host: ${room.hostName} • Live: ${room.live} • Locked: ${room.locked}", style = MaterialTheme.typography.bodySmall)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(onClick = { onControlVoiceRoom(room.id, room.live, !room.locked) }) {
                            Text(if (room.locked) "Unlock" else "Lock")
                        }
                        OutlinedButton(onClick = { onControlVoiceRoom(room.id, !room.live, room.locked) }) {
                            Text(if (room.live) "Close" else "Open")
                        }
                    }
                }
            }
        }

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Games Catalog (${games.size})", style = MaterialTheme.typography.titleMedium, color = ElectricCyan)
                Button(onClick = onSync25Games) {
                    Icon(Icons.Filled.CloudUpload, contentDescription = null)
                    Spacer(Modifier.width(4.dp))
                    Text("Sync 25 Games")
                }
            }
        }

        items(games, key = { it.id }) { game ->
            Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${game.iconEmoji} ${game.title}", style = MaterialTheme.typography.titleSmall)
                        Text("${game.category} • Reward +${game.rewardCoins} 🪙", style = MaterialTheme.typography.bodySmall)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(onClick = { onToggleGame(game, game.enabled, !game.featured) }) {
                            Text(if (game.featured) "★ Feat" else "Feat")
                        }
                        Switch(checked = game.enabled, onCheckedChange = { onToggleGame(game, it, game.featured) })
                    }
                }
            }
        }
    }

    if (showAddEmoji) {
        var name by remember { mutableStateOf("") }
        var emojis by remember { mutableStateOf("🔥 🎮 👑 💎 ⚡") }
        var price by remember { mutableStateOf("0") }
        AlertDialog(
            onDismissRequest = { showAddEmoji = false },
            title = { Text("Create Emoji Pack") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Pack Name") }, singleLine = true)
                    OutlinedTextField(value = emojis, onValueChange = { emojis = it }, label = { Text("Emojis (space separated)") })
                    OutlinedTextField(value = price, onValueChange = { price = it.filter { c -> c.isDigit() } }, label = { Text("Coin Price (0 = Free)") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(onClick = {
                    val p = price.toLongOrNull() ?: 0L
                    if (name.trim().length >= 2) {
                        onCreateEmojiPack(name, emojis, p > 0L, p)
                        showAddEmoji = false
                    }
                }) { Text("Create") }
            },
            dismissButton = { TextButton(onClick = { showAddEmoji = false }) { Text("Cancel") } }
        )
    }
}

@Composable
fun AdminFinanceTab(
    transactions: List<CoinTransaction>,
    onReviewWithdrawal: (CoinTransaction, Boolean) -> Unit
) {
    val pendingWithdrawals = remember(transactions) {
        transactions.filter { it.txType == "WITHDRAW" && it.status == "PENDING" }
    }
    val totalVolume = remember(transactions) { transactions.sumOf { it.amount } }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.tertiaryContainer, modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.padding(16.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column {
                        Text("Platform Coin Volume", style = MaterialTheme.typography.labelSmall)
                        Text("$totalVolume 🪙", style = MaterialTheme.typography.headlineSmall, color = CrownGold, fontWeight = FontWeight.Bold)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("Pending Withdrawals", style = MaterialTheme.typography.labelSmall)
                        Text("${pendingWithdrawals.size}", style = MaterialTheme.typography.headlineSmall, color = NeonMagenta, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        if (pendingWithdrawals.isNotEmpty()) {
            item { Text("Withdrawal Approval Queue", style = MaterialTheme.typography.titleMedium, color = CrownGold) }
            items(pendingWithdrawals, key = { "pending_${it.id}" }) { tx ->
                Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("${tx.amount} 🪙 via ${tx.paymentMethod}", style = MaterialTheme.typography.titleMedium, color = CrownGold)
                        Text("User: ${tx.userId.take(10)}... • Account: ${tx.accountDetails ?: "-"}", style = MaterialTheme.typography.bodySmall)
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = { onReviewWithdrawal(tx, true) },
                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldVerified, contentColor = MidnightVoid),
                                modifier = Modifier.weight(1f)
                            ) { Text("Approve") }
                            OutlinedButton(
                                onClick = { onReviewWithdrawal(tx, false) },
                                modifier = Modifier.weight(1f)
                            ) { Text("Reject & Refund") }
                        }
                    }
                }
            }
        }

        item { Text("All Ledger Transactions (${transactions.size})", style = MaterialTheme.typography.titleMedium, color = ElectricCyan) }
        items(transactions, key = { it.id }) { tx ->
            Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${tx.txType} • ${tx.paymentMethod}", style = MaterialTheme.typography.titleSmall)
                        Text("UID: ${tx.userId.take(8)}...", style = MaterialTheme.typography.bodySmall)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("${tx.amount} 🪙", style = MaterialTheme.typography.labelMedium, color = CrownGold)
                        Text(tx.status, style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }
    }
}

@Composable
fun AdminSupportTicketsTab(
    tickets: List<SupportTicket>,
    onReplyTicket: (SupportTicket, String, String) -> Unit
) {
    var selectedTicket by remember { mutableStateOf<SupportTicket?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Customer Service Queue (${tickets.size})", style = MaterialTheme.typography.titleMedium, color = ElectricCyan)
        }
        items(tickets, key = { it.id }) { ticket ->
            Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("${ticket.subject} (${ticket.category})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text(
                            text = ticket.status,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (ticket.status == "RESOLVED") EmeraldVerified else CrownGold
                        )
                    }
                    Text("From: ${ticket.userName}", style = MaterialTheme.typography.labelSmall, color = ElectricCyan)
                    Text(ticket.message, style = MaterialTheme.typography.bodySmall)
                    if (!ticket.adminReply.isNullOrBlank()) {
                        Text("Reply: ${ticket.adminReply}", style = MaterialTheme.typography.bodySmall, color = EmeraldVerified)
                    }
                    Button(onClick = { selectedTicket = ticket }) {
                        Text("Reply / Resolve")
                    }
                }
            }
        }
    }

    selectedTicket?.let { ticket ->
        var replyText by remember { mutableStateOf("") }
        var nextStatus by remember { mutableStateOf("RESOLVED") }
        AlertDialog(
            onDismissRequest = { selectedTicket = null },
            title = { Text("Respond to ${ticket.userName}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(ticket.message, style = MaterialTheme.typography.bodySmall)
                    OutlinedTextField(
                        value = replyText,
                        onValueChange = { replyText = it },
                        label = { Text("Admin Response") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { nextStatus = "IN_PROGRESS" }) { Text("In Progress") }
                        Button(onClick = { nextStatus = "RESOLVED" }) { Text("Resolved") }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (replyText.isNotBlank()) {
                        onReplyTicket(ticket, replyText, nextStatus)
                        selectedTicket = null
                    }
                }) { Text("Send ($nextStatus)") }
            },
            dismissButton = { TextButton(onClick = { selectedTicket = null }) { Text("Cancel") } }
        )
    }
}
