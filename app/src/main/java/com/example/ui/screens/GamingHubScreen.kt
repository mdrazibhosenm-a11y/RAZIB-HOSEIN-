package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SportsEsports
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.data.model.EmojiPack
import com.example.data.model.GameItem
import com.example.data.model.SystemConfig
import com.example.data.model.VoiceRoom
import com.example.data.model.VoiceRoomMessage
import com.example.i18n.LocalStrings
import com.example.ui.theme.CrownGold
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldVerified
import com.example.ui.theme.MidnightVoid
import com.example.ui.theme.NeonMagenta

@Composable
fun GamingHubScreen(
    games: List<GameItem>,
    voiceRooms: List<VoiceRoom>,
    activeRoomId: String?,
    voiceMessages: List<VoiceRoomMessage>,
    emojiPacks: List<EmojiPack>,
    systemConfig: SystemConfig,
    onPlayWinCoins: (Long, String) -> Unit,
    onCreateVoiceRoom: (String, String, String) -> Unit,
    onJoinVoiceRoom: (String) -> Unit,
    onLeaveVoiceRoom: () -> Unit,
    onSendVoiceMessage: (String, String, String?) -> Unit,
    onClaimRewardedAd: (Long) -> Unit
) {
    val strings = LocalStrings.current
    var subTab by remember { mutableIntStateOf(0) } // 0 = Games, 1 = Voice Rooms
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("All") }
    var playingGame by remember { mutableStateOf<GameItem?>(null) }
    var showCreateRoomDialog by remember { mutableStateOf(false) }

    val categories = remember(games) {
        listOf("All") + games.map { it.category }.distinct()
    }
    val featuredGames = remember(games) { games.filter { it.featured } }
    val filteredGames = remember(games, searchQuery, selectedCategory) {
        games.filter { g ->
            (selectedCategory == "All" || g.category == selectedCategory) &&
                (searchQuery.isBlank() || g.title.contains(searchQuery, ignoreCase = true) ||
                    g.category.contains(searchQuery, ignoreCase = true))
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (systemConfig.adsEnabled) {
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.tertiaryContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, CrownGold.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Filled.Campaign, contentDescription = "Promo Ad", tint = CrownGold)
                        Text(
                            text = systemConfig.bannerAdText,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = { onClaimRewardedAd(systemConfig.rewardedAdBonusCoins) },
                            colors = ButtonDefaults.buttonColors(containerColor = CrownGold, contentColor = MidnightVoid),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier.testTag("claim_ad_bonus_button")
                        ) {
                            Text("+${systemConfig.rewardedAdBonusCoins}", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        }

        item {
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = subTab == 0,
                    onClick = { subTab = 0 },
                    shape = SegmentedButtonDefaults.itemShape(0, 2)
                ) {
                    Text("${strings.tabGames} (${games.size})")
                }
                SegmentedButton(
                    selected = subTab == 1,
                    onClick = { subTab = 1 },
                    shape = SegmentedButtonDefaults.itemShape(1, 2)
                ) {
                    Text("${strings.voiceRoomsTitle} (${voiceRooms.size})")
                }
            }
        }

        if (subTab == 0) {
            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text(strings.searchGames) },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("search_games_input")
                )
            }

            if (featuredGames.isNotEmpty() && searchQuery.isBlank() && selectedCategory == "All") {
                item {
                    Text(
                        text = strings.featuredGames,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.height(8.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(featuredGames, key = { it.id }) { game ->
                            FeaturedGameCard(
                                game = game,
                                playLabel = strings.playNow,
                                onClick = { playingGame = game }
                            )
                        }
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    categories.forEach { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = cat },
                            label = { Text(if (cat == "All") strings.allCategories else cat) }
                        )
                    }
                }
            }

            items(filteredGames, key = { it.id }) { game ->
                GameRowCard(
                    game = game,
                    playLabel = strings.playNow,
                    onPlay = { playingGame = game }
                )
            }
        } else {
            val joinedRoom = voiceRooms.firstOrNull { it.id == activeRoomId }
            if (joinedRoom != null) {
                item {
                    ActiveVoiceRoomCard(
                        room = joinedRoom,
                        messages = voiceMessages,
                        emojiPacks = emojiPacks,
                        leaveLabel = strings.leaveRoom,
                        onLeave = onLeaveVoiceRoom,
                        onSendMessage = { txt, emo -> onSendVoiceMessage(joinedRoom.id, txt, emo) }
                    )
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = strings.voiceRoomsTitle,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Button(
                        onClick = { showCreateRoomDialog = true },
                        modifier = Modifier.testTag("create_voice_room_button")
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(strings.createVoiceRoom)
                    }
                }
            }

            if (voiceRooms.isEmpty()) {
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
                            Icon(Icons.Filled.Mic, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(40.dp))
                            Text("No live voice rooms yet. Start one for your squad!", style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            } else {
                items(voiceRooms, key = { it.id }) { room ->
                    VoiceRoomListItem(
                        room = room,
                        isJoined = room.id == activeRoomId,
                        joinLabel = strings.joinRoom,
                        onJoin = { onJoinVoiceRoom(room.id) }
                    )
                }
            }
        }
    }

    playingGame?.let { game ->
        MiniGameArenaDialog(
            game = game,
            onDismiss = { playingGame = null },
            onWinCoins = { coins -> onPlayWinCoins(coins, game.title) }
        )
    }

    if (showCreateRoomDialog) {
        var title by remember { mutableStateOf("") }
        var category by remember { mutableStateOf("Ludo") }
        var lang by remember { mutableStateOf("English") }
        AlertDialog(
            onDismissRequest = { showCreateRoomDialog = false },
            title = { Text(strings.createVoiceRoom) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Room Title") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = category,
                        onValueChange = { category = it },
                        label = { Text("Game Category") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = lang,
                        onValueChange = { lang = it },
                        label = { Text("Language") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (title.trim().length >= 2) {
                            onCreateVoiceRoom(title, category, lang)
                            showCreateRoomDialog = false
                        }
                    }
                ) { Text("Go Live") }
            },
            dismissButton = {
                TextButton(onClick = { showCreateRoomDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun FeaturedGameCard(
    game: GameItem,
    playLabel: String,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier
            .width(215.dp)
            .clickable(onClick = onClick)
            .border(
                1.dp,
                Brush.linearGradient(listOf(ElectricCyan, NeonMagenta)),
                RoundedCornerShape(20.dp)
            )
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(game.iconEmoji, fontSize = 32.sp)
                Surface(
                    shape = RoundedCornerShape(50),
                    color = CrownGold.copy(alpha = 0.2f)
                ) {
                    Text(
                        text = "+${game.rewardCoins} 🪙",
                        style = MaterialTheme.typography.labelSmall,
                        color = CrownGold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
            Text(
                text = game.title,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "${game.category} • ${game.activePlayers} online",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Button(
                onClick = onClick,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                Text(playLabel)
            }
        }
    }
}

@Composable
private fun GameRowCard(
    game: GameItem,
    playLabel: String,
    onPlay: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onPlay)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.size(52.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(game.iconEmoji, fontSize = 26.sp)
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(game.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    text = "${game.category} • Win +${game.rewardCoins} coins",
                    style = MaterialTheme.typography.bodySmall,
                    color = CrownGold
                )
                Text(
                    text = game.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Button(
                onClick = onPlay,
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Filled.SportsEsports, contentDescription = playLabel, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text(playLabel)
            }
        }
    }
}

@Composable
private fun VoiceRoomListItem(
    room: VoiceRoom,
    isJoined: Boolean,
    joinLabel: String,
    onJoin: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(shape = CircleShape, color = NeonMagenta.copy(alpha = 0.2f), modifier = Modifier.size(44.dp)) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Filled.Mic, contentDescription = null, tint = NeonMagenta)
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(room.title, style = MaterialTheme.typography.titleMedium)
                Text(
                    text = "${room.hostName} • ${room.gameCategory} • ${room.language}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Icon(Icons.Filled.People, contentDescription = null, modifier = Modifier.size(14.dp), tint = EmeraldVerified)
                    Text("${room.participantCount} in voice", style = MaterialTheme.typography.labelSmall, color = EmeraldVerified)
                }
            }
            if (!room.locked) {
                Button(onClick = onJoin, enabled = !isJoined) {
                    Text(if (isJoined) "Live" else joinLabel)
                }
            } else {
                Text("Locked", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}

@Composable
private fun ActiveVoiceRoomCard(
    room: VoiceRoom,
    messages: List<VoiceRoomMessage>,
    emojiPacks: List<EmojiPack>,
    leaveLabel: String,
    onLeave: () -> Unit,
    onSendMessage: (String, String?) -> Unit
) {
    val context = LocalContext.current
    var micEnabled by remember { mutableStateOf(false) }
    var text by remember { mutableStateOf("") }

    val micLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        micEnabled = granted
    }

    val pulse = rememberInfiniteTransition(label = "voice_wave")
    val barScale by pulse.animateFloat(
        initialValue = 0.4f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(450), RepeatMode.Reverse),
        label = "bar_scale"
    )

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.5.dp, ElectricCyan, RoundedCornerShape(20.dp))
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("🎙️ ${room.title}", style = MaterialTheme.typography.titleMedium, color = ElectricCyan)
                    Text("${room.participantCount} players • ${room.language}", style = MaterialTheme.typography.bodySmall)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    IconButton(
                        onClick = {
                            if (micEnabled) {
                                micEnabled = false
                            } else {
                                val hasMic = ContextCompat.checkSelfPermission(
                                    context, Manifest.permission.RECORD_AUDIO
                                ) == PackageManager.PERMISSION_GRANTED
                                if (hasMic) micEnabled = true
                                else micLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            }
                        }
                    ) {
                        Icon(
                            imageVector = if (micEnabled) Icons.Filled.Mic else Icons.Filled.MicOff,
                            contentDescription = "Toggle Mic",
                            tint = if (micEnabled) EmeraldVerified else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    OutlinedButton(onClick = onLeave) {
                        Text(leaveLabel)
                    }
                }
            }

            if (micEnabled) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text("Mic Live", style = MaterialTheme.typography.labelSmall, color = EmeraldVerified)
                    repeat(6) { idx ->
                        val h = (8 + (idx % 3) * 6 * barScale).dp
                        Box(
                            modifier = Modifier
                                .width(4.dp)
                                .height(h)
                                .background(EmeraldVerified, RoundedCornerShape(2.dp))
                        )
                    }
                }
            }

            // Emoji Pack quick reactions
            val emojis = remember(emojiPacks) { emojiPacks.flatMap { it.emojis }.take(10) }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                emojis.forEach { emoji ->
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.clickable { onSendMessage("Reacted $emoji", emoji) }
                    ) {
                        Text(emoji, fontSize = 18.sp, modifier = Modifier.padding(8.dp))
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                messages.takeLast(5).forEach { msg ->
                    Text(
                        text = "${msg.senderName}: ${msg.text}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    placeholder = { Text("Say something in voice room...") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = {
                        if (text.isNotBlank()) {
                            onSendMessage(text, null)
                            text = ""
                        }
                    }
                ) {
                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send", tint = ElectricCyan)
                }
            }
        }
    }
}
