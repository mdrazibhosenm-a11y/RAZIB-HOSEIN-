package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AddCard
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.CoinTransaction
import com.example.data.model.DefaultCatalog
import com.example.data.model.SupportTicket
import com.example.data.model.SystemConfig
import com.example.data.model.TicketReply
import com.example.data.model.UserPrivate
import com.example.i18n.LocalStrings
import com.example.ui.theme.CrownGold
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldVerified
import com.example.ui.theme.MidnightVoid
import com.example.ui.theme.NeonMagenta

@Composable
fun WalletAndSupportScreen(
    userPrivate: UserPrivate?,
    transactions: List<CoinTransaction>,
    tickets: List<SupportTicket>,
    activeTicket: SupportTicket?,
    ticketReplies: List<TicketReply>,
    systemConfig: SystemConfig,
    onBuyCoins: (Long, String) -> Unit,
    onRequestWithdraw: (Long, String, String) -> Unit,
    onSubmitTicket: (String, String, String) -> Unit,
    onOpenTicket: (SupportTicket?) -> Unit,
    onReplyTicket: (SupportTicket, String) -> Unit
) {
    val strings = LocalStrings.current
    var subTab by remember { mutableIntStateOf(0) } // 0 = Coin Wallet, 1 = Customer Service
    var showBuyDialog by remember { mutableStateOf(false) }
    var showWithdrawDialog by remember { mutableStateOf(false) }
    var showNewTicketDialog by remember { mutableStateOf(false) }

    if (activeTicket != null) {
        BackHandler { onOpenTicket(null) }
        TicketThreadView(
            ticket = activeTicket,
            replies = ticketReplies,
            onBack = { onOpenTicket(null) },
            onSendReply = { txt -> onReplyTicket(activeTicket, txt) }
        )
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = subTab == 0,
                    onClick = { subTab = 0 },
                    shape = SegmentedButtonDefaults.itemShape(0, 2)
                ) {
                    Text(strings.walletTitle)
                }
                SegmentedButton(
                    selected = subTab == 1,
                    onClick = { subTab = 1 },
                    shape = SegmentedButtonDefaults.itemShape(1, 2)
                ) {
                    Text("${strings.supportTitle} (${tickets.size})")
                }
            }
        }

        if (subTab == 0) {
            item {
                val balance = userPrivate?.coinBalance ?: 0L
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(
                            1.5.dp,
                            Brush.linearGradient(listOf(CrownGold, ElectricCyan)),
                            RoundedCornerShape(22.dp)
                        )
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Filled.AccountBalanceWallet, contentDescription = null, tint = CrownGold)
                            Text(strings.coinBalance, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text(
                            text = "$balance 🪙",
                            style = MaterialTheme.typography.displaySmall,
                            color = CrownGold,
                            fontWeight = FontWeight.Bold
                        )
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = { showBuyDialog = true },
                                colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = MidnightVoid),
                                modifier = Modifier.weight(1f).testTag("buy_coins_button")
                            ) {
                                Icon(Icons.Filled.AddCard, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(strings.buyCoins, fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = { showWithdrawDialog = true },
                                modifier = Modifier.weight(1f).testTag("withdraw_coins_button")
                            ) {
                                Icon(Icons.Filled.Payments, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(strings.withdrawCoins)
                            }
                        }
                    }
                }
            }

            item {
                Text("Transaction History", style = MaterialTheme.typography.titleMedium, color = ElectricCyan)
            }

            if (transactions.isEmpty()) {
                item {
                    Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.fillMaxWidth()) {
                        Text("No transactions yet.", modifier = Modifier.padding(20.dp), style = MaterialTheme.typography.bodyMedium)
                    }
                }
            } else {
                items(transactions, key = { it.id }) { tx ->
                    val statusColor = when (tx.status) {
                        "COMPLETED", "APPROVED" -> EmeraldVerified
                        "PENDING" -> CrownGold
                        else -> NeonMagenta
                    }
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(tx.txType.replace('_', ' '), style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = listOfNotNull(tx.paymentMethod, tx.recipientName, tx.accountDetails).joinToString(" • "),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text("${tx.amount} 🪙", style = MaterialTheme.typography.labelMedium, color = CrownGold)
                                Text(tx.status, style = MaterialTheme.typography.labelSmall, color = statusColor)
                            }
                        }
                    }
                }
            }
        } else {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.SupportAgent, contentDescription = null, tint = ElectricCyan)
                        Text(strings.supportTitle, style = MaterialTheme.typography.titleLarge)
                    }
                    Button(
                        onClick = { showNewTicketDialog = true },
                        modifier = Modifier.testTag("new_ticket_button")
                    ) {
                        Text(strings.submitTicket)
                    }
                }
            }

            if (tickets.isEmpty()) {
                item {
                    Surface(shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "Need help with payments, verification, or reporting? Open a support ticket for live assistance.",
                            modifier = Modifier.padding(20.dp),
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            } else {
                items(tickets, key = { it.id }) { ticket ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.fillMaxWidth().clickable { onOpenTicket(ticket) }
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(ticket.subject, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text(
                                    text = ticket.status,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (ticket.status == "RESOLVED") EmeraldVerified else CrownGold
                                )
                            }
                            Text(ticket.message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            if (!ticket.adminReply.isNullOrBlank()) {
                                Text("Admin: ${ticket.adminReply}", style = MaterialTheme.typography.bodySmall, color = ElectricCyan)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showBuyDialog) {
        var method by remember { mutableStateOf("Card / Wallet") }
        AlertDialog(
            onDismissRequest = { showBuyDialog = false },
            title = { Text(strings.buyCoins) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("Card / Wallet", "bKash", "Nagad", "PayPal").forEach { m ->
                            FilterChip(selected = method == m, onClick = { method = m }, label = { Text(m) })
                        }
                    }
                    DefaultCatalog.coinPackages.forEach { pack ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.fillMaxWidth().clickable {
                                onBuyCoins(pack.coins, method)
                                showBuyDialog = false
                            }
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Icon(Icons.Filled.MonetizationOn, contentDescription = null, tint = CrownGold)
                                    Column {
                                        Text("${pack.coins} Coins", style = MaterialTheme.typography.titleSmall)
                                        Text(pack.bonusLabel, style = MaterialTheme.typography.labelSmall, color = EmeraldVerified)
                                    }
                                }
                                Text(pack.priceLabel, style = MaterialTheme.typography.titleMedium, color = ElectricCyan)
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showBuyDialog = false }) { Text("Close") } }
        )
    }

    if (showWithdrawDialog) {
        var amountStr by remember { mutableStateOf(systemConfig.minWithdrawCoins.toString()) }
        var method by remember { mutableStateOf("bKash") }
        var accountDetails by remember { mutableStateOf("") }
        val minCoins = systemConfig.minWithdrawCoins
        val balance = userPrivate?.coinBalance ?: 0L
        AlertDialog(
            onDismissRequest = { showWithdrawDialog = false },
            title = { Text("${strings.withdrawCoins} (Min $minCoins 🪙)") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Available: $balance 🪙", style = MaterialTheme.typography.labelMedium, color = CrownGold)
                    OutlinedTextField(
                        value = amountStr,
                        onValueChange = { amountStr = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Coins Amount") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = method,
                        onValueChange = { method = it },
                        label = { Text("Method (bKash / Nagad / PayPal / Bank)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = accountDetails,
                        onValueChange = { accountDetails = it },
                        label = { Text("Account Number / Email") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    val amt = amountStr.toLongOrNull() ?: 0L
                    if (amt >= minCoins && amt <= balance && accountDetails.isNotBlank()) {
                        onRequestWithdraw(amt, method, accountDetails)
                        showWithdrawDialog = false
                    }
                }) { Text("Submit Request") }
            },
            dismissButton = { TextButton(onClick = { showWithdrawDialog = false }) { Text("Cancel") } }
        )
    }

    if (showNewTicketDialog) {
        var subject by remember { mutableStateOf("") }
        var category by remember { mutableStateOf("PAYMENT") }
        var message by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showNewTicketDialog = false },
            title = { Text(strings.submitTicket) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("PAYMENT", "ACCOUNT", "BUG", "REPORT").forEach { cat ->
                            FilterChip(selected = category == cat, onClick = { category = cat }, label = { Text(cat) })
                        }
                    }
                    OutlinedTextField(
                        value = subject,
                        onValueChange = { subject = it },
                        label = { Text("Subject") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = message,
                        onValueChange = { message = it },
                        label = { Text("Describe your issue") },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (subject.trim().length >= 2 && message.trim().length >= 2) {
                        onSubmitTicket(subject, category, message)
                        showNewTicketDialog = false
                    }
                }) { Text("Send") }
            },
            dismissButton = { TextButton(onClick = { showNewTicketDialog = false }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun TicketThreadView(
    ticket: SupportTicket,
    replies: List<TicketReply>,
    onBack: () -> Unit,
    onSendReply: (String) -> Unit
) {
    var replyInput by remember { mutableStateOf("") }
    Column(modifier = Modifier.fillMaxSize()) {
        Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 4.dp) {
            Row(modifier = Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
                Column {
                    Text(ticket.subject, style = MaterialTheme.typography.titleMedium)
                    Text("${ticket.category} • ${ticket.status}", style = MaterialTheme.typography.labelSmall, color = CrownGold)
                }
            }
        }
        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text("Original Issue", style = MaterialTheme.typography.labelSmall, color = ElectricCyan)
                        Text(ticket.message, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
            items(replies, key = { it.id }) { rep ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (rep.staff) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = if (rep.staff) "🛡️ ${rep.senderName}" else rep.senderName,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (rep.staff) ElectricCyan else CrownGold
                        )
                        Text(rep.text, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }
        Row(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = replyInput,
                onValueChange = { replyInput = it },
                placeholder = { Text("Reply to support...") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = {
                if (replyInput.isNotBlank()) {
                    onSendReply(replyInput)
                    replyInput = ""
                }
            }) {
                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send", tint = ElectricCyan)
            }
        }
    }
}
