package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.AccountStatus
import com.example.data.model.PublicProfile
import com.example.data.model.SocialPost
import com.example.data.model.SystemConfig
import com.example.data.model.UserPrivate
import com.example.data.model.VerificationBadge
import com.example.i18n.AppLanguage
import com.example.i18n.LocalStrings
import androidx.compose.ui.platform.LocalContext
import com.example.ui.components.CrownAvatarFrame
import com.example.ui.components.ShareUserLinkCard
import com.example.ui.theme.CrownGold
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldVerified
import com.example.ui.theme.MidnightVoid
import com.example.ui.theme.NeonMagenta
import com.example.ui.viewmodel.AdminViewModel
import com.example.utils.MediaUtils
import com.example.utils.ShareUtils

@Composable
fun AdminPanelScreen(
    adminViewModel: AdminViewModel,
    onExitAdmin: () -> Unit,
    onSignOut: () -> Unit
) {
    BackHandler(onBack = onExitAdmin)
    val strings = LocalStrings.current
    val snackbarHostState = remember { SnackbarHostState() }

    val profiles by adminViewModel.allProfiles.collectAsStateWithLifecycle()
    val privateUsers by adminViewModel.allPrivateUsers.collectAsStateWithLifecycle()
    val posts by adminViewModel.allPosts.collectAsStateWithLifecycle()
    val games by adminViewModel.allGames.collectAsStateWithLifecycle()
    val emojiPacks by adminViewModel.allEmojiPacks.collectAsStateWithLifecycle()
    val voiceRooms by adminViewModel.allVoiceRooms.collectAsStateWithLifecycle()
    val transactions by adminViewModel.allTransactions.collectAsStateWithLifecycle()
    val tickets by adminViewModel.allTickets.collectAsStateWithLifecycle()
    val systemConfig by adminViewModel.systemConfig.collectAsStateWithLifecycle()
    val banner by adminViewModel.adminBanner.collectAsStateWithLifecycle()

    LaunchedEffect(banner) {
        if (banner != null) {
            snackbarHostState.showSnackbar(banner!!)
            adminViewModel.clearBanner()
        }
    }

    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf(
        strings.adminUsers,
        strings.adminContent,
        strings.adminGames,
        strings.adminFinance,
        strings.adminSupport,
        strings.adminSettings
    )

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 6.dp) {
                Column(modifier = Modifier.statusBarsPadding()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Filled.AdminPanelSettings, contentDescription = null, tint = NeonMagenta)
                            Text(strings.adminPanelTitle, style = MaterialTheme.typography.titleLarge, color = NeonMagenta)
                        }
                        val context = LocalContext.current
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            IconButton(
                                onClick = { ShareUtils.shareUserAppLink(context, "RAZIB PLACE Admin") },
                                modifier = Modifier.testTag("admin_share_link_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Share,
                                    contentDescription = strings.shareAppLinkTitle,
                                    tint = ElectricCyan
                                )
                            }
                            OutlinedButton(onClick = onExitAdmin) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                                Spacer(Modifier.width(4.dp))
                                Text(strings.switchToUser)
                            }
                            IconButton(
                                onClick = onSignOut,
                                modifier = Modifier.testTag("admin_sign_out_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Logout,
                                    contentDescription = strings.signOut,
                                    tint = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }

                    ScrollableTabRow(selectedTabIndex = selectedTab, edgePadding = 12.dp) {
                        tabs.forEachIndexed { idx, label ->
                            Tab(
                                selected = selectedTab == idx,
                                onClick = { selectedTab = idx },
                                text = { Text(label) }
                            )
                        }
                    }
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .navigationBarsPadding()
        ) {
            when (selectedTab) {
                0 -> AdminUsersTab(
                    profiles = profiles,
                    privateUsers = privateUsers,
                    onModerateUser = adminViewModel::moderateUser,
                    onAdjustCoins = adminViewModel::adjustUserCoins
                )
                1 -> AdminContentModerationTab(
                    posts = posts,
                    onModeratePost = adminViewModel::moderatePost,
                    onDeletePost = adminViewModel::deletePost
                )
                2 -> AdminFeaturesGamesTab(
                    games = games,
                    emojiPacks = emojiPacks,
                    voiceRooms = voiceRooms,
                    systemConfig = systemConfig,
                    onSync25Games = adminViewModel::sync25GamesCatalog,
                    onToggleGame = adminViewModel::toggleGame,
                    onCreateEmojiPack = adminViewModel::createEmojiPack,
                    onDeleteEmojiPack = adminViewModel::deleteEmojiPack,
                    onControlVoiceRoom = adminViewModel::controlVoiceRoom,
                    onSaveConfig = adminViewModel::saveSystemConfig
                )
                3 -> AdminFinanceTab(
                    transactions = transactions,
                    onReviewWithdrawal = adminViewModel::reviewWithdrawal
                )
                4 -> AdminSupportTicketsTab(
                    tickets = tickets,
                    onReplyTicket = adminViewModel::replySupportTicket
                )
                5 -> AdminSystemSettingsTab(
                    systemConfig = systemConfig,
                    onSaveConfig = adminViewModel::saveSystemConfig
                )
            }
        }
    }
}

@Composable
private fun AdminUsersTab(
    profiles: List<PublicProfile>,
    privateUsers: List<UserPrivate>,
    onModerateUser: (String, AccountStatus, Boolean, VerificationBadge, Boolean, String) -> Unit,
    onAdjustCoins: (String, Long) -> Unit
) {
    val privateMap = remember(privateUsers) { privateUsers.associateBy { it.userId } }
    var editingProfile by remember { mutableStateOf<PublicProfile?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            ShareUserLinkCard(
                inviterName = "RAZIB PLACE Admin",
                modifier = Modifier.testTag("admin_share_link_card")
            )
        }
        item {
            Text("Registered Users (${profiles.size})", style = MaterialTheme.typography.titleMedium, color = ElectricCyan)
        }
        items(profiles, key = { it.userId }) { profile ->
            val priv = privateMap[profile.userId]
            Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CrownAvatarFrame(
                        displayName = profile.displayName,
                        avatarDataUrl = profile.avatarUrl,
                        crownStyleRaw = profile.crownStyle,
                        verified = profile.faceVerified,
                        size = 48.dp
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(profile.displayName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text(priv?.email ?: profile.userId.take(12), style = MaterialTheme.typography.bodySmall)
                        Text(
                            text = "${profile.accountStatus} • Warnings: ${profile.warningCount} • ${priv?.coinBalance ?: 0} 🪙",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (profile.accountStatus == "SUSPENDED") MaterialTheme.colorScheme.error else CrownGold
                        )
                    }
                    Button(onClick = { editingProfile = profile }) {
                        Text("Manage")
                    }
                }
            }
        }
    }

    editingProfile?.let { prof ->
        var status by remember { mutableStateOf(AccountStatus.safeFrom(prof.accountStatus)) }
        var badge by remember { mutableStateOf(VerificationBadge.safeFrom(prof.verificationBadge)) }
        var faceVerified by remember { mutableStateOf(prof.faceVerified) }
        var note by remember { mutableStateOf(prof.adminNote) }
        var addWarning by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { editingProfile = null },
            title = { Text("Manage ${prof.displayName}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Account Status:", style = MaterialTheme.typography.labelMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        AccountStatus.entries.forEach { s ->
                            FilterChip(selected = status == s, onClick = { status = s }, label = { Text(s.name) })
                        }
                    }
                    Text("Verification Badge:", style = MaterialTheme.typography.labelMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        VerificationBadge.entries.forEach { b ->
                            FilterChip(selected = badge == b, onClick = { badge = b }, label = { Text(b.name.take(6)) })
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Face Verified")
                        Switch(checked = faceVerified, onCheckedChange = { faceVerified = it })
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Issue Warning (+1)")
                        Switch(checked = addWarning, onCheckedChange = { addWarning = it })
                    }
                    OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text("Admin Note") }, singleLine = true)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { onAdjustCoins(prof.userId, 100L) }) { Text("+100 🪙") }
                        OutlinedButton(onClick = { onAdjustCoins(prof.userId, -100L) }) { Text("-100 🪙") }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    onModerateUser(prof.userId, status, addWarning, badge, faceVerified, note)
                    editingProfile = null
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { editingProfile = null }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun AdminContentModerationTab(
    posts: List<SocialPost>,
    onModeratePost: (String, String) -> Unit,
    onDeletePost: (String) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Social Feed Moderation (${posts.size})", style = MaterialTheme.typography.titleMedium, color = ElectricCyan)
        }
        items(posts, key = { it.id }) { post ->
            val bmp = remember(post.mediaPreviewData) { MediaUtils.decodeDataUrlToBitmap(post.mediaPreviewData) }
            Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("${post.authorName} • ${post.mediaType}", style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = post.moderationStatus,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (post.moderationStatus == "APPROVED") EmeraldVerified else NeonMagenta
                        )
                    }
                    Text(post.caption, style = MaterialTheme.typography.bodyMedium)
                    if (bmp != null) {
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = "Moderated media",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxWidth().height(130.dp).clip(RoundedCornerShape(12.dp))
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { onModeratePost(post.id, "APPROVED") },
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldVerified, contentColor = MidnightVoid)
                        ) { Text("Approve") }
                        OutlinedButton(onClick = { onModeratePost(post.id, "FLAGGED") }) { Text("Flag") }
                        IconButton(onClick = { onDeletePost(post.id) }) {
                            Icon(Icons.Filled.Delete, contentDescription = "Remove", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminSystemSettingsTab(
    systemConfig: SystemConfig,
    onSaveConfig: (SystemConfig) -> Unit
) {
    var maintenance by remember(systemConfig.maintenanceMode) { mutableStateOf(systemConfig.maintenanceMode) }
    var defaultLang by remember(systemConfig.defaultLanguage) { mutableStateOf(systemConfig.defaultLanguage) }
    var minWithdraw by remember(systemConfig.minWithdrawCoins) { mutableStateOf(systemConfig.minWithdrawCoins.toString()) }
    val enabledLangs = remember(systemConfig.enabledLanguages) {
        mutableStateListOf<String>().apply { addAll(systemConfig.enabledLanguages) }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Surface(shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Multilingual Packs & Global Settings", style = MaterialTheme.typography.titleMedium, color = ElectricCyan)

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Maintenance Mode")
                        Switch(checked = maintenance, onCheckedChange = { maintenance = it })
                    }

                    OutlinedTextField(
                        value = minWithdraw,
                        onValueChange = { minWithdraw = it.filter { c -> c.isDigit() } },
                        label = { Text("Minimum Withdraw Coins") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Text("Active Language Packs:", style = MaterialTheme.typography.labelMedium, color = CrownGold)
                    AppLanguage.entries.forEach { lang ->
                        val active = enabledLangs.contains(lang.code)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("${lang.flagEmoji} ${lang.nativeLabel} (${lang.code})")
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FilterChip(
                                    selected = defaultLang == lang.code,
                                    onClick = { defaultLang = lang.code },
                                    label = { Text("Default") }
                                )
                                Switch(
                                    checked = active,
                                    onCheckedChange = { checked ->
                                        if (checked && !enabledLangs.contains(lang.code)) enabledLangs.add(lang.code)
                                        else if (!checked && enabledLangs.size > 1) enabledLangs.remove(lang.code)
                                    }
                                )
                            }
                        }
                    }

                    Button(
                        onClick = {
                            onSaveConfig(
                                systemConfig.copy(
                                    maintenanceMode = maintenance,
                                    defaultLanguage = defaultLang,
                                    enabledLanguages = enabledLangs.toList(),
                                    minWithdrawCoins = (minWithdraw.toLongOrNull() ?: 200L).coerceAtLeast(10L)
                                )
                            )
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = MidnightVoid),
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Publish Global Settings", fontWeight = FontWeight.Bold) }
                }
            }
        }
    }
}
