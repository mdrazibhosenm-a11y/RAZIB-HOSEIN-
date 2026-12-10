package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.data.model.GameItem
import com.example.ui.theme.CrownGold
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldVerified
import com.example.ui.theme.MidnightVoid
import com.example.ui.theme.NeonMagenta
import kotlinx.coroutines.delay
import kotlin.random.Random

@Composable
fun MiniGameArenaDialog(
    game: GameItem,
    onDismiss: () -> Unit,
    onWinCoins: (Long) -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 8.dp,
            modifier = Modifier
                .fillMaxWidth()
                .border(1.5.dp, ElectricCyan.copy(alpha = 0.5f), RoundedCornerShape(24.dp))
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(game.iconEmoji, fontSize = 26.sp)
                        Column {
                            Text(
                                text = game.title,
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "${game.category} • +${game.rewardCoins} coins reward",
                                style = MaterialTheme.typography.labelSmall,
                                color = CrownGold
                            )
                        }
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = "Close game")
                    }
                }

                when (game.playableType) {
                    "LUDO" -> LudoMiniGame(rewardCoins = game.rewardCoins, onWin = onWinCoins)
                    "CAR_RACING" -> CarRacingMiniGame(rewardCoins = game.rewardCoins, onWin = onWinCoins)
                    "BATTLE_ROYALE" -> BattleRoyaleMiniGame(rewardCoins = game.rewardCoins, onWin = onWinCoins)
                    "TIC_TAC_TOE" -> TicTacToeMiniGame(rewardCoins = game.rewardCoins, onWin = onWinCoins)
                    "TRIVIA" -> TriviaMiniGame(rewardCoins = game.rewardCoins, onWin = onWinCoins)
                    "COLOR_TAP" -> ReflexTapMiniGame(rewardCoins = game.rewardCoins, onWin = onWinCoins)
                    else -> LuckyDiceMiniGame(rewardCoins = game.rewardCoins, onWin = onWinCoins)
                }
            }
        }
    }
}

@Composable
private fun LudoMiniGame(rewardCoins: Long, onWin: (Long) -> Unit) {
    var playerPos by remember { mutableIntStateOf(0) }
    var botPos by remember { mutableIntStateOf(0) }
    var lastRoll by remember { mutableIntStateOf(0) }
    var status by remember { mutableStateOf("Reach 24 tiles first to win!") }
    var finished by remember { mutableStateOf(false) }
    var claimed by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(status, style = MaterialTheme.typography.bodyMedium, color = ElectricCyan)
        Text("You: Tile $playerPos / 24", style = MaterialTheme.typography.labelMedium)
        LinearProgressIndicator(
            progress = { playerPos / 24f },
            modifier = Modifier.fillMaxWidth().height(10.dp).clip(RoundedCornerShape(5.dp)),
            color = EmeraldVerified
        )
        Text("Bot: Tile $botPos / 24", style = MaterialTheme.typography.labelMedium)
        LinearProgressIndicator(
            progress = { botPos / 24f },
            modifier = Modifier.fillMaxWidth().height(10.dp).clip(RoundedCornerShape(5.dp)),
            color = NeonMagenta
        )

        if (lastRoll > 0) {
            Text(
                text = "🎲 Rolled: $lastRoll",
                style = MaterialTheme.typography.headlineSmall,
                color = CrownGold,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )
        }

        if (!finished) {
            Button(
                onClick = {
                    val roll = Random.nextInt(1, 7)
                    lastRoll = roll
                    playerPos = (playerPos + roll).coerceAtMost(24)
                    if (playerPos == 8 || playerPos == 16) {
                        playerPos = (playerPos + 2).coerceAtMost(24)
                        status = "Cosmic Boost tile! +2 extra steps!"
                    } else {
                        status = "Rolled $roll! Bot rolling..."
                    }
                    if (playerPos >= 24) {
                        finished = true
                        status = "Victory! You reached Home first!"
                    } else {
                        val botRoll = Random.nextInt(1, 6)
                        botPos = (botPos + botRoll).coerceAtMost(24)
                        if (botPos >= 24) {
                            finished = true
                            status = "Bot finished first! Try again."
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("🎲 Roll Ludo Dice")
            }
        } else if (playerPos >= 24 && !claimed) {
            Button(
                onClick = {
                    claimed = true
                    onWin(rewardCoins)
                },
                colors = ButtonDefaults.buttonColors(containerColor = CrownGold, contentColor = MidnightVoid),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Filled.EmojiEvents, contentDescription = null)
                Text(" Claim +$rewardCoins Coins", fontWeight = FontWeight.Bold)
            }
        } else {
            OutlinedButton(
                onClick = {
                    playerPos = 0; botPos = 0; lastRoll = 0; finished = false; claimed = false
                    status = "Reach 24 tiles first to win!"
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Play Again")
            }
        }
    }
}

@Composable
private fun CarRacingMiniGame(rewardCoins: Long, onWin: (Long) -> Unit) {
    var playerLane by remember { mutableIntStateOf(1) }
    var obstacleLane by remember { mutableIntStateOf(Random.nextInt(0, 3)) }
    var obstacleY by remember { mutableIntStateOf(0) }
    var score by remember { mutableIntStateOf(0) }
    var crashed by remember { mutableStateOf(false) }
    var claimed by remember { mutableStateOf(false) }

    LaunchedEffect(crashed, score) {
        if (!crashed && score < 8) {
            delay(180L)
            if (obstacleY >= 4) {
                if (obstacleLane == playerLane) {
                    crashed = true
                } else {
                    score += 1
                    obstacleY = 0
                    obstacleLane = Random.nextInt(0, 3)
                }
            } else {
                obstacleY += 1
            }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = if (crashed) "Crashed! Dodged $score/8" else if (score >= 8) "Finish Line Cleared!" else "Cars Dodged: $score / 8",
            style = MaterialTheme.typography.titleMedium,
            color = if (crashed) MaterialTheme.colorScheme.error else ElectricCyan
        )

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(170.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(MidnightVoid)
        ) {
            val laneW = size.width / 3f
            val rowH = size.height / 5f
            for (i in 1..2) {
                drawLine(
                    color = Color.White.copy(alpha = 0.2f),
                    start = Offset(laneW * i, 0f),
                    end = Offset(laneW * i, size.height),
                    strokeWidth = 3f
                )
            }
            // Obstacle block
            drawRect(
                color = NeonMagenta,
                topLeft = Offset(obstacleLane * laneW + laneW * 0.25f, obstacleY * rowH + 6f),
                size = Size(laneW * 0.5f, rowH * 0.7f)
            )
            // Player car
            drawRect(
                color = ElectricCyan,
                topLeft = Offset(playerLane * laneW + laneW * 0.22f, 4 * rowH + 4f),
                size = Size(laneW * 0.56f, rowH * 0.8f)
            )
        }

        if (!crashed && score < 8) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = { playerLane = (playerLane - 1).coerceAtLeast(0) },
                    modifier = Modifier.weight(1f)
                ) { Text("⬅️ Left") }
                Button(
                    onClick = { playerLane = (playerLane + 1).coerceAtMost(2) },
                    modifier = Modifier.weight(1f)
                ) { Text("Right ➡️") }
            }
        } else if (score >= 8 && !claimed) {
            Button(
                onClick = {
                    claimed = true
                    onWin(rewardCoins)
                },
                colors = ButtonDefaults.buttonColors(containerColor = CrownGold, contentColor = MidnightVoid),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("🏆 Claim +$rewardCoins Coins", fontWeight = FontWeight.Bold)
            }
        } else {
            OutlinedButton(
                onClick = {
                    playerLane = 1; obstacleY = 0; score = 0; crashed = false; claimed = false
                },
                modifier = Modifier.fillMaxWidth()
            ) { Text("Race Again") }
        }
    }
}

@Composable
private fun BattleRoyaleMiniGame(rewardCoins: Long, onWin: (Long) -> Unit) {
    var enemiesLeft by remember { mutableIntStateOf(5) }
    var hp by remember { mutableIntStateOf(100) }
    var zoneLevel by remember { mutableIntStateOf(1) }
    var targetCell by remember { mutableIntStateOf(Random.nextInt(0, 9)) }
    var claimed by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("HP: $hp%", color = EmeraldVerified, style = MaterialTheme.typography.labelMedium)
            Text("Zone $zoneLevel", color = CrownGold, style = MaterialTheme.typography.labelMedium)
            Text("Targets: $enemiesLeft", color = NeonMagenta, style = MaterialTheme.typography.labelMedium)
        }

        if (enemiesLeft > 0 && hp > 0) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                for (r in 0..2) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        for (c in 0..2) {
                            val idx = r * 3 + c
                            val isTarget = idx == targetCell
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (isTarget) NeonMagenta.copy(alpha = 0.3f) else MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier
                                    .size(64.dp)
                                    .clickable {
                                        if (isTarget) {
                                            enemiesLeft -= 1
                                            zoneLevel += 1
                                            targetCell = Random.nextInt(0, 9)
                                        } else {
                                            hp = (hp - 20).coerceAtLeast(0)
                                        }
                                    }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(if (isTarget) "🎯" else "🛡️", fontSize = 24.sp)
                                }
                            }
                        }
                    }
                }
            }
            Text("Tap the enemy target 🔥 to eliminate!", style = MaterialTheme.typography.bodySmall)
        } else if (enemiesLeft == 0 && !claimed) {
            Text("BOOYAH! Arena Champion!", style = MaterialTheme.typography.headlineSmall, color = CrownGold)
            Button(
                onClick = {
                    claimed = true
                    onWin(rewardCoins)
                },
                colors = ButtonDefaults.buttonColors(containerColor = CrownGold, contentColor = MidnightVoid),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("🔥 Claim +$rewardCoins Coins", fontWeight = FontWeight.Bold)
            }
        } else {
            Text(if (hp <= 0) "Eliminated in Zone!" else "Reward Claimed!", color = MaterialTheme.colorScheme.error)
            OutlinedButton(
                onClick = { enemiesLeft = 5; hp = 100; zoneLevel = 1; claimed = false },
                modifier = Modifier.fillMaxWidth()
            ) { Text("Drop Again") }
        }
    }
}

@Composable
private fun TicTacToeMiniGame(rewardCoins: Long, onWin: (Long) -> Unit) {
    val board = remember { mutableStateListOf("", "", "", "", "", "", "", "", "") }
    var status by remember { mutableStateOf("Your turn (X)") }
    var winner by remember { mutableStateOf<String?>(null) }
    var claimed by remember { mutableStateOf(false) }

    fun checkWinner(): String? {
        val lines = listOf(
            listOf(0, 1, 2), listOf(3, 4, 5), listOf(6, 7, 8),
            listOf(0, 3, 6), listOf(1, 4, 7), listOf(2, 5, 8),
            listOf(0, 4, 8), listOf(2, 4, 6)
        )
        for (l in lines) {
            if (board[l[0]].isNotEmpty() && board[l[0]] == board[l[1]] && board[l[1]] == board[l[2]]) {
                return board[l[0]]
            }
        }
        return if (board.all { it.isNotEmpty() }) "DRAW" else null
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(status, style = MaterialTheme.typography.titleSmall, color = ElectricCyan)
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            for (r in 0..2) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    for (c in 0..2) {
                        val idx = r * 3 + c
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier
                                .size(68.dp)
                                .clickable(enabled = winner == null && board[idx].isEmpty()) {
                                    board[idx] = "X"
                                    val w1 = checkWinner()
                                    if (w1 != null) {
                                        winner = w1
                                        status = if (w1 == "X") "You Won!" else "Draw!"
                                    } else {
                                        val emptyIdx = board.indices.filter { board[it].isEmpty() }.randomOrNull()
                                        if (emptyIdx != null) {
                                            board[emptyIdx] = "O"
                                            val w2 = checkWinner()
                                            if (w2 != null) {
                                                winner = w2
                                                status = if (w2 == "O") "Bot Won!" else "Draw!"
                                            }
                                        }
                                    }
                                }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = board[idx],
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = if (board[idx] == "X") ElectricCyan else NeonMagenta
                                )
                            }
                        }
                    }
                }
            }
        }

        if (winner == "X" && !claimed) {
            Button(
                onClick = { claimed = true; onWin(rewardCoins) },
                colors = ButtonDefaults.buttonColors(containerColor = CrownGold, contentColor = MidnightVoid),
                modifier = Modifier.fillMaxWidth()
            ) { Text("Claim +$rewardCoins Coins", fontWeight = FontWeight.Bold) }
        } else if (winner != null) {
            OutlinedButton(
                onClick = {
                    for (i in 0..8) board[i] = ""
                    winner = null; claimed = false; status = "Your turn (X)"
                },
                modifier = Modifier.fillMaxWidth()
            ) { Text("Rematch") }
        }
    }
}

@Composable
private fun TriviaMiniGame(rewardCoins: Long, onWin: (Long) -> Unit) {
    val questions = remember {
        listOf(
            Triple("Which game features a 4-color cross board & dice?", listOf("Ludo", "Chess", "Poker"), 0),
            Triple("How many players typically start a classic Ludo match?", listOf("2 to 4", "10", "1"), 0),
            Triple("Which currency powers gifts & rewards in RAZIB PLACE?", listOf("Coins", "Tickets", "Points"), 0)
        )
    }
    var qIdx by remember { mutableIntStateOf(0) }
    var correctCount by remember { mutableIntStateOf(0) }
    var done by remember { mutableStateOf(false) }
    var claimed by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (!done) {
            val q = questions[qIdx]
            Text("Question ${qIdx + 1}/${questions.size}", style = MaterialTheme.typography.labelMedium, color = ElectricCyan)
            Text(q.first, style = MaterialTheme.typography.titleMedium)
            q.second.forEachIndexed { idx, opt ->
                OutlinedButton(
                    onClick = {
                        if (idx == q.third) correctCount += 1
                        if (qIdx + 1 < questions.size) qIdx += 1 else done = true
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { Text(opt) }
            }
        } else {
            Text("Score: $correctCount / ${questions.size}", style = MaterialTheme.typography.headlineSmall, color = CrownGold)
            if (correctCount >= 2 && !claimed) {
                Button(
                    onClick = { claimed = true; onWin(rewardCoins) },
                    colors = ButtonDefaults.buttonColors(containerColor = CrownGold, contentColor = MidnightVoid),
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Claim +$rewardCoins Coins", fontWeight = FontWeight.Bold) }
            } else {
                OutlinedButton(
                    onClick = { qIdx = 0; correctCount = 0; done = false; claimed = false },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Try Again") }
            }
        }
    }
}

@Composable
private fun ReflexTapMiniGame(rewardCoins: Long, onWin: (Long) -> Unit) {
    var taps by remember { mutableIntStateOf(0) }
    var activeTile by remember { mutableIntStateOf(Random.nextInt(0, 6)) }
    var claimed by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text("Lightning Hits: $taps / 10", style = MaterialTheme.typography.titleMedium, color = ElectricCyan)
        if (taps < 10) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for (i in 0..5) {
                    val lit = i == activeTile
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (lit) ElectricCyan else MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .weight(1f)
                            .aspectRatio(0.8f)
                            .clickable {
                                if (lit) {
                                    taps += 1
                                    activeTile = Random.nextInt(0, 6)
                                }
                            }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(if (lit) "⚡" else "•", fontSize = 22.sp, color = if (lit) MidnightVoid else Color.Gray)
                        }
                    }
                }
            }
        } else if (!claimed) {
            Button(
                onClick = { claimed = true; onWin(rewardCoins) },
                colors = ButtonDefaults.buttonColors(containerColor = CrownGold, contentColor = MidnightVoid),
                modifier = Modifier.fillMaxWidth()
            ) { Text("⚡ Claim +$rewardCoins Coins", fontWeight = FontWeight.Bold) }
        } else {
            Text("Coins Credited!", color = EmeraldVerified)
        }
    }
}

@Composable
private fun LuckyDiceMiniGame(rewardCoins: Long, onWin: (Long) -> Unit) {
    var d1 by remember { mutableIntStateOf(0) }
    var d2 by remember { mutableIntStateOf(0) }
    var house by remember { mutableIntStateOf(7) }
    var claimed by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text("Beat House Target: $house+", style = MaterialTheme.typography.titleMedium, color = CrownGold)
        if (d1 > 0) {
            Text("🎲 $d1  +  🎲 $d2  =  ${d1 + d2}", style = MaterialTheme.typography.headlineMedium, color = ElectricCyan)
        }
        val won = (d1 + d2) >= house
        if (d1 == 0) {
            Button(
                onClick = {
                    d1 = Random.nextInt(1, 7)
                    d2 = Random.nextInt(1, 7)
                },
                modifier = Modifier.fillMaxWidth()
            ) { Text("Roll Neon Dice") }
        } else if (won && !claimed) {
            Button(
                onClick = { claimed = true; onWin(rewardCoins) },
                colors = ButtonDefaults.buttonColors(containerColor = CrownGold, contentColor = MidnightVoid),
                modifier = Modifier.fillMaxWidth()
            ) { Text("🎉 Won! Claim +$rewardCoins Coins", fontWeight = FontWeight.Bold) }
        } else {
            OutlinedButton(
                onClick = { d1 = 0; d2 = 0; claimed = false; house = Random.nextInt(6, 9) },
                modifier = Modifier.fillMaxWidth()
            ) { Text("Roll Again") }
        }
    }
}
