package com.example.ui.screens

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AccountStatus
import com.example.data.AppConfig
import com.example.data.UserProfile
import com.example.ui.components.AvatarInitials
import com.example.ui.components.StatusPill
import com.example.ui.components.formatCoinsToCurrency
import com.example.ui.theme.AdminSlateDeep
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldMintSoft

@Composable
fun UserProfileScreen(
    profile: UserProfile?,
    config: AppConfig,
    isAdmin: Boolean,
    isBusy: Boolean,
    onSaveProfile: (String, String) -> Unit,
    onSwitchToAdmin: () -> Unit,
    onSignOut: () -> Unit
) {
    var displayName by remember { mutableStateOf("") }
    var payoutNote by remember { mutableStateOf("") }

    LaunchedEffect(profile?.displayName, profile?.payoutNote) {
        if (profile != null) {
            if (displayName.isEmpty()) displayName = profile.displayName
            if (payoutNote.isEmpty()) payoutNote = profile.payoutNote
        }
    }

    val status = profile?.statusEnum ?: AccountStatus.ACTIVE

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    AvatarInitials(
                        name = profile?.displayName ?: "Member",
                        sizeDp = 60,
                        bgColor = if (isAdmin) AdminSlateDeep else EmeraldDeep
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = profile?.displayName?.ifBlank { "Member" } ?: "Loading...",
                            style = MaterialTheme.typography.titleLarge
                        )
                        Text(
                            text = profile?.email.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            StatusPill(
                                label = if (isAdmin) "ADMIN" else "USER",
                                containerColor = if (isAdmin) AdminSlateDeep else EmeraldMintSoft,
                                contentColor = if (isAdmin) Color.White else EmeraldDeep
                            )
                            StatusPill(
                                label = status.displayLabel.uppercase(),
                                containerColor = if (status == AccountStatus.ACTIVE) EmeraldMintSoft else MaterialTheme.colorScheme.errorContainer,
                                contentColor = if (status == AccountStatus.ACTIVE) EmeraldDeep else MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                    }
                }
            }
        }

        // Stats Summary
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                StatTile(
                    label = "Balance",
                    value = "${profile?.coins ?: 0L}",
                    sub = formatCoinsToCurrency(profile?.coins ?: 0L, config),
                    modifier = Modifier.weight(1f)
                )
                StatTile(
                    label = "Earned",
                    value = "${profile?.totalEarned ?: 0L}",
                    sub = "total coins",
                    modifier = Modifier.weight(1f)
                )
                StatTile(
                    label = "Tasks",
                    value = "${profile?.tasksCompleted ?: 0L}",
                    sub = "completed",
                    modifier = Modifier.weight(1f)
                )
            }
        }

        if (isAdmin) {
            item {
                Button(
                    onClick = onSwitchToAdmin,
                    colors = ButtonDefaults.buttonColors(containerColor = AdminSlateDeep),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("open_admin_panel_shortcut")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AdminPanelSettings,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.size(8.dp))
                    Text("Open Admin Control Panel")
                }
            }
        }

        // Edit Profile & Saved Payout Handle
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = null,
                            tint = EmeraldDeep,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "Profile & Default Payout",
                            style = MaterialTheme.typography.titleMedium
                        )
                    }

                    OutlinedTextField(
                        value = displayName,
                        onValueChange = { if (it.length <= 80) displayName = it },
                        label = { Text("Display Name") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("profile_name_input")
                    )
                    OutlinedTextField(
                        value = payoutNote,
                        onValueChange = { if (it.length <= 120) payoutNote = it },
                        label = { Text("Saved Payout Handle (UPI / PayPal / Email)") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("profile_payout_input")
                    )
                    Button(
                        onClick = { onSaveProfile(displayName, payoutNote) },
                        enabled = displayName.trim().isNotEmpty() && !isBusy && status == AccountStatus.ACTIVE,
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldDeep),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("save_profile_button")
                    ) {
                        Text("Save Profile")
                    }
                }
            }
        }

        item {
            OutlinedButton(
                onClick = onSignOut,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("sign_out_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.Logout,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.size(8.dp))
                Text(
                    text = stringResource(R.string.sign_out),
                    color = MaterialTheme.colorScheme.error
                )
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }
}

@Composable
private fun StatTile(
    label: String,
    value: String,
    sub: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = sub,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}
