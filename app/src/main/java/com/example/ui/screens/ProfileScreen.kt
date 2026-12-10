package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.Work
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.CrownStyle
import com.example.data.model.PublicProfile
import com.example.data.model.SystemConfig
import com.example.i18n.AppLanguage
import com.example.i18n.LocalStrings
import com.example.ui.components.CrownAvatarFrame
import com.example.ui.components.LanguageSwitcherButton
import com.example.ui.theme.CrownGold
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldVerified
import com.example.ui.theme.MidnightVoid
import com.example.ui.theme.NeonMagenta
import com.example.utils.MediaUtils
import kotlinx.coroutines.launch

@Composable
fun ProfileScreen(
    profile: PublicProfile?,
    userEmail: String,
    isAdmin: Boolean,
    currentLanguage: AppLanguage,
    systemConfig: SystemConfig,
    onSelectLanguage: (AppLanguage) -> Unit,
    onSaveProfile: (
        displayName: String,
        bio: String,
        occupation: String,
        location: String,
        crownStyle: CrownStyle,
        avatarDataUrl: String?,
        preferredLanguage: String
    ) -> Unit,
    onOpenAdminPanel: () -> Unit,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val strings = LocalStrings.current

    var displayName by remember(profile?.displayName) { mutableStateOf(profile?.displayName ?: "") }
    var bio by remember(profile?.bio) { mutableStateOf(profile?.bio ?: "") }
    var occupation by remember(profile?.occupation) { mutableStateOf(profile?.occupation ?: "") }
    var location by remember(profile?.location) { mutableStateOf(profile?.location ?: "") }
    var selectedCrown by remember(profile?.crownStyle) {
        mutableStateOf(CrownStyle.safeFrom(profile?.crownStyle))
    }
    var pendingAvatar by remember(profile?.avatarUrl) { mutableStateOf(profile?.avatarUrl) }

    LaunchedEffect(profile) {
        if (profile != null) {
            displayName = profile.displayName
            bio = profile.bio
            occupation = profile.occupation
            location = profile.location
            selectedCrown = CrownStyle.safeFrom(profile.crownStyle)
            pendingAvatar = profile.avatarUrl
        }
    }

    val avatarPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val dataUrl = MediaUtils.compressImageUriToDataUrl(context, uri, maxDim = 320)
                if (dataUrl != null) pendingAvatar = dataUrl
            }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    BoxAvatarPicker(
                        displayName = displayName.ifBlank { "Player" },
                        avatarDataUrl = pendingAvatar,
                        crownStyle = selectedCrown.name,
                        verified = profile?.faceVerified == true,
                        onPickAvatar = {
                            avatarPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        }
                    )

                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = displayName.ifBlank { "Player" },
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold
                        )
                        if (profile?.faceVerified == true) {
                            Icon(Icons.Filled.Verified, contentDescription = strings.verifiedBadge, tint = EmeraldVerified, modifier = Modifier.size(20.dp))
                        }
                    }

                    if (userEmail.isNotBlank()) {
                        Text(
                            text = userEmail,
                            style = MaterialTheme.typography.bodySmall,
                            color = ElectricCyan
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(50),
                        color = EmeraldVerified.copy(alpha = 0.16f)
                    ) {
                        Text(
                            text = "👑 ${selectedCrown.label} • ${profile?.verificationBadge ?: "VERIFIED"}",
                            style = MaterialTheme.typography.labelMedium,
                            color = CrownGold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        if (occupation.isNotBlank()) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.Work, contentDescription = null, modifier = Modifier.size(15.dp), tint = ElectricCyan)
                                Spacer(Modifier.width(4.dp))
                                Text(occupation, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                        if (location.isNotBlank()) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.LocationOn, contentDescription = null, modifier = Modifier.size(15.dp), tint = NeonMagenta)
                                Spacer(Modifier.width(4.dp))
                                Text(location, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }
        }

        if (isAdmin) {
            item {
                Button(
                    onClick = onOpenAdminPanel,
                    colors = ButtonDefaults.buttonColors(containerColor = NeonMagenta, contentColor = MaterialTheme.colorScheme.onSecondary),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("open_admin_panel_button")
                ) {
                    Icon(Icons.Filled.AdminPanelSettings, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(strings.switchToAdmin, fontWeight = FontWeight.Bold)
                }
            }
        }

        item {
            com.example.ui.components.ShareUserLinkCard(
                inviterName = displayName.ifBlank { null }
            )
        }

        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(strings.editProfile, style = MaterialTheme.typography.titleMedium, color = ElectricCyan)
                        LanguageSwitcherButton(
                            currentLanguage = currentLanguage,
                            enabledLanguageCodes = systemConfig.enabledLanguages,
                            onSelectLanguage = onSelectLanguage
                        )
                    }

                    OutlinedTextField(
                        value = displayName,
                        onValueChange = { displayName = it },
                        label = { Text(strings.displayName) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("profile_name_input")
                    )
                    OutlinedTextField(
                        value = bio,
                        onValueChange = { bio = it },
                        label = { Text(strings.bio) },
                        maxLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = occupation,
                        onValueChange = { occupation = it },
                        label = { Text(strings.occupation) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = location,
                        onValueChange = { location = it },
                        label = { Text(strings.location) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Text(strings.crownFrame, style = MaterialTheme.typography.labelMedium, color = CrownGold)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        CrownStyle.entries.forEach { style ->
                            FilterChip(
                                selected = selectedCrown == style,
                                onClick = { selectedCrown = style },
                                label = { Text(style.label.substringBefore(" ")) }
                            )
                        }
                    }

                    Button(
                        onClick = {
                            onSaveProfile(
                                displayName,
                                bio,
                                occupation,
                                location,
                                selectedCrown,
                                pendingAvatar,
                                currentLanguage.code
                            )
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = MidnightVoid),
                        modifier = Modifier.fillMaxWidth().testTag("save_profile_button")
                    ) {
                        Text(strings.saveChanges, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        item {
            OutlinedButton(
                onClick = onSignOut,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth().testTag("sign_out_button")
            ) {
                Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(strings.signOut)
            }
        }
    }
}

@Composable
private fun BoxAvatarPicker(
    displayName: String,
    avatarDataUrl: String?,
    crownStyle: String,
    verified: Boolean,
    onPickAvatar: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.clickable(onClick = onPickAvatar)
    ) {
        CrownAvatarFrame(
            displayName = displayName,
            avatarDataUrl = avatarDataUrl,
            crownStyleRaw = crownStyle,
            verified = verified,
            size = 88.dp
        )
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Icon(Icons.Filled.CameraAlt, contentDescription = "Change photo", modifier = Modifier.size(14.dp), tint = ElectricCyan)
            Text("Tap to change photo", style = MaterialTheme.typography.labelSmall, color = ElectricCyan)
        }
    }
}
