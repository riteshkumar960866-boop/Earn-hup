package com.example.ui.screens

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AccountStatus
import com.example.data.AppConfig
import com.example.data.BOOTSTRAPPED_ADMIN_EMAIL
import com.example.data.UserProfile
import com.example.ui.components.AvatarInitials
import com.example.ui.components.CoinBadge
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.StatusPill
import com.example.ui.components.formatCoinsToCurrency
import com.example.ui.theme.AdminSlateDeep
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldMintSoft

@Composable
fun AdminUsersScreen(
    currentUserId: String,
    config: AppConfig,
    users: List<UserProfile>,
    adminIds: Set<String>,
    isBusy: Boolean,
    onAdjustCoins: (UserProfile, Long, String) -> Unit,
    onSetUserStatus: (UserProfile, AccountStatus) -> Unit,
    onSetAdminRole: (UserProfile, Boolean) -> Unit
) {
    var query by remember { mutableStateOf("") }
    var selectedUser by remember { mutableStateOf<UserProfile?>(null) }

    val filtered = remember(users, query) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) users
        else users.filter {
            it.displayName.lowercase().contains(q) || it.email.lowercase().contains(q)
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Manage Users (${users.size})",
                    style = MaterialTheme.typography.headlineLarge
                )
                Text(
                    text = "Tap any user to add/deduct coins, suspend access, or grant Admin rights.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                placeholder = { Text("Search by name or email") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_user_search_input")
            )
        }

        if (filtered.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.Group,
                    title = "No users found",
                    subtitle = "Try clearing the search query."
                )
            }
        } else {
            items(filtered, key = { it.effectiveId }) { user ->
                val isUserAdmin = adminIds.contains(user.effectiveId) ||
                    user.email.equals(BOOTSTRAPPED_ADMIN_EMAIL, ignoreCase = true)
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .clickable { selectedUser = user }
                        .testTag("admin_user_row_${user.effectiveId}"),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        AvatarInitials(
                            name = user.displayName,
                            bgColor = if (isUserAdmin) AdminSlateDeep else EmeraldDeep
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(
                                text = user.displayName.ifBlank { "Member" },
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = user.email,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                if (isUserAdmin) {
                                    StatusPill(
                                        label = "ADMIN",
                                        containerColor = AdminSlateDeep,
                                        contentColor = Color.White
                                    )
                                }
                                StatusPill(
                                    label = user.statusEnum.displayLabel.uppercase(),
                                    containerColor = if (user.statusEnum == AccountStatus.ACTIVE) {
                                        EmeraldMintSoft
                                    } else {
                                        MaterialTheme.colorScheme.errorContainer
                                    },
                                    contentColor = if (user.statusEnum == AccountStatus.ACTIVE) {
                                        EmeraldDeep
                                    } else {
                                        MaterialTheme.colorScheme.onErrorContainer
                                    }
                                )
                            }
                        }
                        CoinBadge(amount = user.coins, prefix = "")
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }

    if (selectedUser != null) {
        val target = selectedUser!!
        val isRootAdmin = target.email.equals(BOOTSTRAPPED_ADMIN_EMAIL, ignoreCase = true)
        val isTargetAdmin = adminIds.contains(target.effectiveId) || isRootAdmin

        ManageUserDialog(
            user = target,
            config = config,
            isTargetAdmin = isTargetAdmin,
            isProtectedRoot = isRootAdmin || target.effectiveId == currentUserId,
            isBusy = isBusy,
            onDismiss = { selectedUser = null },
            onAdjustCoins = { delta, reason ->
                onAdjustCoins(target, delta, reason)
                selectedUser = null
            },
            onSetStatus = { status ->
                onSetUserStatus(target, status)
                selectedUser = null
            },
            onToggleAdmin = { grant ->
                onSetAdminRole(target, grant)
                selectedUser = null
            }
        )
    }
}

@Composable
private fun ManageUserDialog(
    user: UserProfile,
    config: AppConfig,
    isTargetAdmin: Boolean,
    isProtectedRoot: Boolean,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onAdjustCoins: (Long, String) -> Unit,
    onSetStatus: (AccountStatus) -> Unit,
    onToggleAdmin: (Boolean) -> Unit
) {
    var deltaText by remember { mutableStateOf("50") }
    var reason by remember { mutableStateOf("Admin bonus") }
    val amount = deltaText.toLongOrNull() ?: 0L

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        title = {
            Column {
                Text(user.displayName.ifBlank { "Member" }, style = MaterialTheme.typography.titleLarge)
                Text(
                    text = "${user.email} • ${user.coins} coins (${formatCoinsToCurrency(user.coins, config)})",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (user.payoutNote.isNotBlank()) {
                    Text(
                        text = "Saved Payout: ${user.payoutNote}",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium
                    )
                }
                Text(
                    text = "Earned: ${user.totalEarned} • Withdrawn: ${user.totalWithdrawn} • Tasks: ${user.tasksCompleted}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                HorizontalDivider()

                Text("Adjust Balance", style = MaterialTheme.typography.titleSmall)
                OutlinedTextField(
                    value = deltaText,
                    onValueChange = { deltaText = it.filter { c -> c.isDigit() } },
                    label = { Text("Coins") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("admin_adjust_coins_input")
                )
                OutlinedTextField(
                    value = reason,
                    onValueChange = { if (it.length <= 80) reason = it },
                    label = { Text("Reason") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { onAdjustCoins(-amount, reason) },
                        enabled = amount > 0L && !isBusy,
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Text("Deduct -$amount", color = MaterialTheme.colorScheme.error)
                    }
                    Button(
                        onClick = { onAdjustCoins(amount, reason) },
                        enabled = amount > 0L && !isBusy,
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldDeep),
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Text("Add +$amount")
                    }
                }

                HorizontalDivider()

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Account Active", style = MaterialTheme.typography.titleSmall)
                    Switch(
                        checked = user.statusEnum == AccountStatus.ACTIVE,
                        enabled = !isProtectedRoot && !isBusy,
                        onCheckedChange = { active ->
                            onSetStatus(if (active) AccountStatus.ACTIVE else AccountStatus.SUSPENDED)
                        }
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Admin Access", style = MaterialTheme.typography.titleSmall)
                        if (isProtectedRoot) {
                            Text(
                                "Primary owner / current session protected",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Switch(
                        checked = isTargetAdmin,
                        enabled = !isProtectedRoot && !isBusy,
                        onCheckedChange = { grant -> onToggleAdmin(grant) }
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}
