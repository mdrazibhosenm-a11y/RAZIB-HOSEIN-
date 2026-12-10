package com.example

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DynamicFeed
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.model.AccountStatus
import com.example.data.model.UiState
import com.example.data.repository.GamingVoiceRepository
import com.example.data.repository.SocialFeedRepository
import com.example.data.repository.UserProfileRepository
import com.example.data.repository.WalletMessagingRepository
import com.example.data.repository.authStateFlow
import com.example.data.repository.performSignOut
import com.example.i18n.AppLanguage
import com.example.i18n.LanguagePreferences
import com.example.i18n.LocalStrings
import com.example.i18n.stringsFor
import com.example.ui.components.CoinBadgePill
import com.example.ui.components.LanguageSwitcherButton
import com.example.ui.screens.AdminPanelScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.ChatAndGiftsScreen
import com.example.ui.screens.FaceVerificationScreen
import com.example.ui.screens.GamingHubScreen
import com.example.ui.screens.LoginPortal
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.SocialFeedScreen
import com.example.ui.screens.WalletAndSupportScreen
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.NeonMagenta
import com.example.ui.theme.RazibPlaceTheme
import com.example.ui.viewmodel.AdminViewModel
import com.example.ui.viewmodel.MainAppViewModel
import com.example.utils.ShareUtils
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private var invitedFromLinkState by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        invitedFromLinkState = isInviteIntent(intent)
        setContent {
            RazibPlaceTheme {
                RazibPlaceRoot(invitedFromLink = invitedFromLinkState)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (isInviteIntent(intent)) {
            invitedFromLinkState = true
        }
    }

    private fun isInviteIntent(intent: Intent?): Boolean {
        val data = intent?.data ?: return false
        return data.scheme == "razibplace" ||
            data.host?.contains("run.app") == true ||
            data.getQueryParameter("invite") != null
    }
}

@Composable
fun RazibPlaceRoot(
    auth: FirebaseAuth = Firebase.auth,
    invitedFromLink: Boolean = false
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val languagePrefs = remember(context) { LanguagePreferences(context) }
    val currentLanguage by languagePrefs.selectedLanguage.collectAsStateWithLifecycle(initialValue = AppLanguage.ENGLISH)
    val strings = remember(currentLanguage) { stringsFor(currentLanguage) }
    val layoutDir = if (currentLanguage.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr

    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    var selectedPortal by rememberSaveable { mutableStateOf(LoginPortal.USER) }
    var skipAutoSignIn by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(invitedFromLink) {
        if (invitedFromLink) {
            selectedPortal = LoginPortal.USER
        }
    }

    CompositionLocalProvider(
        LocalStrings provides strings,
        LocalLayoutDirection provides layoutDir
    ) {
        val user = currentUser
        if (user == null) {
            AuthScreen(
                currentLanguage = currentLanguage,
                selectedPortal = selectedPortal,
                skipAutoSignIn = skipAutoSignIn,
                invitedFromLink = invitedFromLink,
                onSelectPortal = { selectedPortal = it },
                onSelectLanguage = { lang -> scope.launch { languagePrefs.setLanguage(lang) } },
                onAuthSuccess = { portal ->
                    selectedPortal = portal
                    skipAutoSignIn = false
                }
            )
        } else {
            key(user.uid) {
                AuthenticatedAppShell(
                    currentUserId = user.uid,
                    userEmail = user.email ?: "",
                    initialDisplayName = user.displayName ?: "Player",
                    currentLanguage = currentLanguage,
                    targetPortal = selectedPortal,
                    onSwitchToUserPortal = { selectedPortal = LoginPortal.USER },
                    onDidSignOut = { skipAutoSignIn = true },
                    onSelectLanguage = { lang -> scope.launch { languagePrefs.setLanguage(lang) } }
                )
            }
        }
    }
}

@Composable
private fun AuthenticatedAppShell(
    currentUserId: String,
    userEmail: String,
    initialDisplayName: String,
    currentLanguage: AppLanguage,
    targetPortal: LoginPortal,
    onSwitchToUserPortal: () -> Unit,
    onDidSignOut: () -> Unit,
    onSelectLanguage: (AppLanguage) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val strings = LocalStrings.current

    val mainViewModel: MainAppViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val db = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                MainAppViewModel(
                    currentUserId = currentUserId,
                    userEmail = userEmail,
                    initialDisplayName = initialDisplayName,
                    initialLanguageCode = currentLanguage.code,
                    userRepo = UserProfileRepository(db),
                    gamingRepo = GamingVoiceRepository(db),
                    feedRepo = SocialFeedRepository(db),
                    walletRepo = WalletMessagingRepository(db)
                )
            }
        }
    )

    val privateUserState by mainViewModel.privateUserState.collectAsStateWithLifecycle()
    val publicProfileState by mainViewModel.publicProfileState.collectAsStateWithLifecycle()
    val isAdmin by mainViewModel.isAdmin.collectAsStateWithLifecycle()
    val isAdminCheckComplete by mainViewModel.isAdminCheckComplete.collectAsStateWithLifecycle()
    val systemConfig by mainViewModel.systemConfig.collectAsStateWithLifecycle()
    val statusBanner by mainViewModel.statusBanner.collectAsStateWithLifecycle()

    var showAdminPanel by rememberSaveable(currentUserId) { mutableStateOf(false) }

    LaunchedEffect(targetPortal, isAdminCheckComplete, isAdmin) {
        if (targetPortal == LoginPortal.ADMIN && isAdminCheckComplete && isAdmin) {
            showAdminPanel = true
        }
    }

    val handleSignOut: () -> Unit = {
        onDidSignOut()
        performSignOut(credentialManager = credentialManager, scope = scope)
    }

    if (targetPortal == LoginPortal.ADMIN && !isAdminCheckComplete) {
        Box(
            modifier = Modifier.fillMaxSize().statusBarsPadding(),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator(color = NeonMagenta)
        }
        return
    }

    if (targetPortal == LoginPortal.ADMIN && isAdminCheckComplete && !isAdmin) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp)
                .statusBarsPadding()
                .navigationBarsPadding(),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_access_denied_card")
            ) {
                Column(
                    modifier = Modifier.padding(22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.AdminPanelSettings,
                        contentDescription = null,
                        tint = NeonMagenta,
                        modifier = Modifier.size(56.dp)
                    )
                    Text(
                        text = strings.adminAccessDeniedTitle,
                        style = MaterialTheme.typography.titleLarge,
                        color = NeonMagenta,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                    if (userEmail.isNotBlank()) {
                        Text(
                            text = userEmail,
                            style = MaterialTheme.typography.labelLarge,
                            color = ElectricCyan,
                            textAlign = TextAlign.Center
                        )
                    }
                    Text(
                        text = strings.adminAccessDeniedDesc,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    Button(
                        onClick = handleSignOut,
                        colors = ButtonDefaults.buttonColors(containerColor = NeonMagenta),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("switch_to_admin_account_button")
                    ) {
                        Text(strings.tryAnotherAccount, fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = onSwitchToUserPortal,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("continue_as_user_button")
                    ) {
                        Text(strings.enterUserApp)
                    }
                }
            }
        }
        return
    }

    if (showAdminPanel && isAdmin) {
        val adminViewModel: AdminViewModel = viewModel(
            key = "admin_$currentUserId",
            factory = viewModelFactory {
                initializer {
                    val app = checkNotNull(this[APPLICATION_KEY])
                    val db = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                    AdminViewModel(
                        adminUid = currentUserId,
                        userRepo = UserProfileRepository(db),
                        gamingRepo = GamingVoiceRepository(db),
                        feedRepo = SocialFeedRepository(db),
                        walletRepo = WalletMessagingRepository(db)
                    )
                }
            }
        )
        AdminPanelScreen(
            adminViewModel = adminViewModel,
            onExitAdmin = {
                showAdminPanel = false
                onSwitchToUserPortal()
            },
            onSignOut = handleSignOut
        )
        return
    }

    val profile = (publicProfileState as? UiState.Success)?.data
    val userPrivate = (privateUserState as? UiState.Success)?.data

    if (publicProfileState is UiState.Loading && profile == null) {
        Box(
            modifier = Modifier.fillMaxSize().statusBarsPadding(),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator(color = ElectricCyan)
        }
        return
    }

    if (profile != null && AccountStatus.safeFrom(profile.accountStatus) == AccountStatus.SUSPENDED && !isAdmin) {
        Box(
            modifier = Modifier.fillMaxSize().padding(24.dp).statusBarsPadding().navigationBarsPadding(),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Icon(Icons.Filled.Block, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(64.dp))
                Text(strings.suspendedMessage, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
                Button(onClick = handleSignOut) { Text(strings.signOut) }
            }
        }
        return
    }

    if (profile != null && !profile.faceVerified && !isAdmin) {
        FaceVerificationScreen(
            displayName = profile.displayName.ifBlank { initialDisplayName },
            currentLanguage = currentLanguage,
            onSelectLanguage = onSelectLanguage,
            onVerificationComplete = { mainViewModel.completeFaceVerification() },
            onSignOut = handleSignOut
        )
        return
    }

    // Main RAZIB PLACE User Experience
    val activePlayers by mainViewModel.activePlayers.collectAsStateWithLifecycle()
    val games by mainViewModel.gamesState.collectAsStateWithLifecycle()
    val voiceRooms by mainViewModel.voiceRooms.collectAsStateWithLifecycle()
    val activeVoiceRoomId by mainViewModel.activeVoiceRoomId.collectAsStateWithLifecycle()
    val voiceMessages by mainViewModel.activeVoiceMessages.collectAsStateWithLifecycle()
    val emojiPacks by mainViewModel.emojiPacks.collectAsStateWithLifecycle()
    val postsState by mainViewModel.postsState.collectAsStateWithLifecycle()
    val activeCommentsPostId by mainViewModel.activeCommentsPostId.collectAsStateWithLifecycle()
    val activeComments by mainViewModel.activePostComments.collectAsStateWithLifecycle()
    val conversations by mainViewModel.conversations.collectAsStateWithLifecycle()
    val activeConvId by mainViewModel.activeConversationId.collectAsStateWithLifecycle()
    val directMessages by mainViewModel.activeDirectMessages.collectAsStateWithLifecycle()
    val transactions by mainViewModel.transactions.collectAsStateWithLifecycle()
    val tickets by mainViewModel.supportTickets.collectAsStateWithLifecycle()
    val activeTicket by mainViewModel.activeTicket.collectAsStateWithLifecycle()
    val ticketReplies by mainViewModel.activeTicketReplies.collectAsStateWithLifecycle()

    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(statusBanner) {
        if (statusBanner != null) {
            snackbarHostState.showSnackbar(statusBanner!!)
            mainViewModel.clearBanner()
        }
    }

    val navItems = listOf(
        Triple(strings.tabGames, Icons.Filled.SportsEsports, "nav_games"),
        Triple(strings.tabFeed, Icons.Filled.DynamicFeed, "nav_feed"),
        Triple(strings.tabChat, Icons.Filled.ChatBubble, "nav_chat"),
        Triple(strings.tabWallet, Icons.Filled.AccountBalanceWallet, "nav_wallet"),
        Triple(strings.tabProfile, Icons.Filled.Person, "nav_profile")
    )

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 4.dp) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.razib_place_emblem),
                                contentDescription = "RAZIB PLACE Logo",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.size(32.dp).clip(RoundedCornerShape(10.dp))
                            )
                            Text(
                                text = strings.appTitle,
                                style = MaterialTheme.typography.titleMedium,
                                color = ElectricCyan,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            if (isAdmin) {
                                Surface(
                                    onClick = { showAdminPanel = true },
                                    shape = RoundedCornerShape(50),
                                    color = NeonMagenta,
                                    contentColor = MaterialTheme.colorScheme.onSecondary,
                                    modifier = Modifier.testTag("topbar_admin_button")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.AdminPanelSettings,
                                            contentDescription = strings.switchToAdmin,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = strings.tabAdmin,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                            CoinBadgePill(
                                coins = userPrivate?.coinBalance ?: 0L,
                                onClick = { selectedTab = 3 }
                            )
                            LanguageSwitcherButton(
                                currentLanguage = currentLanguage,
                                enabledLanguageCodes = systemConfig.enabledLanguages,
                                onSelectLanguage = onSelectLanguage
                            )
                            var showTopMenu by remember { mutableStateOf(false) }
                            Box {
                                IconButton(
                                    onClick = { showTopMenu = true },
                                    modifier = Modifier.testTag("topbar_menu_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.MoreVert,
                                        contentDescription = "Menu",
                                        tint = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                DropdownMenu(
                                    expanded = showTopMenu,
                                    onDismissRequest = { showTopMenu = false }
                                ) {
                                    DropdownMenuItem(
                                        text = { Text(strings.shareLink) },
                                        leadingIcon = { Icon(Icons.Filled.Share, contentDescription = null, tint = ElectricCyan) },
                                        onClick = {
                                            showTopMenu = false
                                            ShareUtils.shareUserAppLink(
                                                context = context,
                                                inviterName = profile?.displayName?.ifBlank { null }
                                            )
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text(strings.copyLink) },
                                        leadingIcon = { Icon(Icons.Filled.ContentCopy, contentDescription = null) },
                                        onClick = {
                                            showTopMenu = false
                                            ShareUtils.copyLink(context)
                                            Toast.makeText(context, strings.linkCopiedMessage, Toast.LENGTH_SHORT).show()
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text(strings.signOut) },
                                        leadingIcon = { Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
                                        onClick = {
                                            showTopMenu = false
                                            handleSignOut()
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            },
            bottomBar = {
                if (!useRail) {
                    NavigationBar {
                        navItems.forEachIndexed { idx, (label, icon, tag) ->
                            NavigationBarItem(
                                selected = selectedTab == idx,
                                onClick = { selectedTab = idx },
                                icon = { Icon(icon, contentDescription = label) },
                                label = { Text(label, maxLines = 1) },
                                modifier = Modifier.testTag(tag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                if (useRail) {
                    NavigationRail {
                        Spacer(Modifier.size(8.dp))
                        navItems.forEachIndexed { idx, (label, icon, tag) ->
                            NavigationRailItem(
                                selected = selectedTab == idx,
                                onClick = { selectedTab = idx },
                                icon = { Icon(icon, contentDescription = label) },
                                label = { Text(label) },
                                modifier = Modifier.testTag(tag)
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    when (selectedTab) {
                        0 -> GamingHubScreen(
                            games = games,
                            voiceRooms = voiceRooms,
                            activeRoomId = activeVoiceRoomId,
                            voiceMessages = voiceMessages,
                            emojiPacks = emojiPacks,
                            systemConfig = systemConfig,
                            onPlayWinCoins = mainViewModel::awardGameWin,
                            onCreateVoiceRoom = mainViewModel::createVoiceRoom,
                            onJoinVoiceRoom = mainViewModel::joinVoiceRoom,
                            onLeaveVoiceRoom = mainViewModel::leaveVoiceRoom,
                            onSendVoiceMessage = mainViewModel::sendVoiceMessage,
                            onClaimRewardedAd = { bonus -> mainViewModel.awardGameWin(bonus, "Sponsored Ad Bonus") }
                        )
                        1 -> SocialFeedScreen(
                            postsState = postsState,
                            comments = activeComments,
                            activeCommentsPostId = activeCommentsPostId,
                            onCreatePost = mainViewModel::createPost,
                            onToggleLike = mainViewModel::togglePostLike,
                            onOpenComments = mainViewModel::openPostComments,
                            onAddComment = mainViewModel::addPostComment,
                            onSharePost = mainViewModel::sharePost
                        )
                        2 -> ChatAndGiftsScreen(
                            currentUserId = currentUserId,
                            coinBalance = userPrivate?.coinBalance ?: 0L,
                            activePlayers = activePlayers,
                            conversations = conversations,
                            activeConversationId = activeConvId,
                            directMessages = directMessages,
                            emojiPacks = emojiPacks,
                            onStartChatWith = mainViewModel::startChatWith,
                            onOpenConversation = mainViewModel::openConversation,
                            onSendMessage = mainViewModel::sendDirectMessage,
                            onSendGift = mainViewModel::sendVirtualGift
                        )
                        3 -> WalletAndSupportScreen(
                            userPrivate = userPrivate,
                            transactions = transactions,
                            tickets = tickets,
                            activeTicket = activeTicket,
                            ticketReplies = ticketReplies,
                            systemConfig = systemConfig,
                            onBuyCoins = mainViewModel::buyCoins,
                            onRequestWithdraw = mainViewModel::requestWithdraw,
                            onSubmitTicket = mainViewModel::submitSupportTicket,
                            onOpenTicket = mainViewModel::openTicket,
                            onReplyTicket = mainViewModel::sendTicketReply
                        )
                        else -> ProfileScreen(
                            profile = profile,
                            userEmail = userEmail,
                            isAdmin = isAdmin,
                            currentLanguage = currentLanguage,
                            systemConfig = systemConfig,
                            onSelectLanguage = onSelectLanguage,
                            onSaveProfile = mainViewModel::updateProfile,
                            onOpenAdminPanel = { showAdminPanel = true },
                            onSignOut = handleSignOut
                        )
                    }
                }
            }
        }
    }
}
