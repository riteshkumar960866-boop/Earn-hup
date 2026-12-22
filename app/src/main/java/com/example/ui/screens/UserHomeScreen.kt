package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AccountStatus
import com.example.data.AppConfig
import com.example.data.CoinTransaction
import com.example.data.EarningTask
import com.example.data.TaskClaim
import com.example.data.UserProfile
import com.example.ui.components.AnnouncementBanner
import com.example.ui.components.CoinBadge
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.MaintenanceBanner
import com.example.ui.components.StatusPill
import com.example.ui.components.SuspendedBanner
import com.example.ui.components.WalletHeroCard
import com.example.ui.components.categoryIcon
import com.example.ui.components.formatTimestamp
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldMintSoft
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldOnContainer
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.GoldSoft

@Composable
fun UserHomeScreen(
    profile: UserProfile?,
    config: AppConfig,
    tasks: List<EarningTask>,
    claims: List<TaskClaim>,
    transactions: List<CoinTransaction>,
    todayDateKey: String,
    isBusy: Boolean,
    onClaimDailyBonus: () -> Unit,
    onOpenTasks: () -> Unit,
    onOpenWallet: () -> Unit,
    onSelectTask: (EarningTask) -> Unit
) {
    val isSuspended = profile?.statusEnum == AccountStatus.SUSPENDED
    val alreadyCheckedIn = profile?.lastCheckInDate == todayDateKey
    val claimsByTaskId = claims.associateBy { it.taskId }
    val previewTasks = tasks.take(3)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (isSuspended) {
            item { SuspendedBanner() }
        }
        if (config.maintenanceMode) {
            item { MaintenanceBanner() }
        }
        if (config.announcement.isNotBlank()) {
            item { AnnouncementBanner(message = config.announcement) }
        }

        item {
            WalletHeroCard(
                coins = profile?.coins ?: 0L,
                totalEarned = profile?.totalEarned ?: 0L,
                tasksCompleted = profile?.tasksCompleted ?: 0L,
                config = config,
                actionLabel = "Withdraw",
                onActionClick = onOpenWallet
            )
        }

        // Daily Check-in Card
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                ),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (alreadyCheckedIn) EmeraldMintSoft else GoldSoft),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (alreadyCheckedIn) Icons.Rounded.CheckCircle else Icons.Rounded.CardGiftcard,
                            contentDescription = null,
                            tint = if (alreadyCheckedIn) EmeraldDeep else GoldPrimary,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Daily Check-In Bonus",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (alreadyCheckedIn) {
                                "Claimed today! Come back tomorrow."
                            } else if (config.dailyBonusCoins > 0) {
                                "Tap to grab +${config.dailyBonusCoins} coins instantly"
                            } else {
                                "Currently paused by Admin"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Button(
                        onClick = onClaimDailyBonus,
                        enabled = !alreadyCheckedIn && !isSuspended && !config.maintenanceMode && config.dailyBonusCoins > 0 && !isBusy,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = GoldPrimary,
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.testTag("daily_bonus_button")
                    ) {
                        Text(
                            text = if (alreadyCheckedIn) "Done" else "+${config.dailyBonusCoins}",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }

        // Featured Tasks Section Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Featured Tasks",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                TextButton(
                    onClick = onOpenTasks,
                    modifier = Modifier.testTag("view_all_tasks_button")
                ) {
                    Text("View All")
                    Spacer(modifier = Modifier.size(4.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }

        if (previewTasks.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.TaskAlt,
                    title = "No active tasks yet",
                    subtitle = "When the Admin publishes new tasks, they will appear here live."
                )
            }
        } else {
            items(previewTasks, key = { it.id }) { task ->
                val claim = claimsByTaskId[task.id]
                TaskRowCard(
                    task = task,
                    claim = claim,
                    enabled = !isSuspended && !config.maintenanceMode,
                    onClick = { onSelectTask(task) }
                )
            }
        }

        // Recent Activity Preview
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Recent Activity",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                TextButton(onClick = onOpenWallet) {
                    Text("Wallet")
                }
            }
        }

        if (transactions.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.History,
                    title = "No coin activity yet",
                    subtitle = "Claim your daily bonus or finish a task to start earning."
                )
            }
        } else {
            items(transactions.take(4), key = { it.id }) { tx ->
                TransactionRowCard(tx = tx)
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }
}

@Composable
fun TaskRowCard(
    task: EarningTask,
    claim: TaskClaim?,
    enabled: Boolean,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("task_card_${task.id}")
            .clip(RoundedCornerShape(20.dp))
            .clickable(enabled = enabled || claim != null, onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = categoryIcon(task.categoryEnum),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(26.dp)
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = task.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = task.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StatusPill(
                        label = task.categoryEnum.displayLabel,
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (task.autoApprove) {
                        StatusPill(
                            label = "Instant",
                            containerColor = EmeraldMintSoft,
                            contentColor = EmeraldDeep
                        )
                    } else {
                        StatusPill(
                            label = "Review",
                            containerColor = GoldSoft,
                            contentColor = GoldOnContainer
                        )
                    }
                }
            }
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                CoinBadge(amount = task.rewardCoins)
                if (claim != null) {
                    Text(
                        text = claim.statusEnum.displayLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = when (claim.statusEnum.name) {
                            "APPROVED" -> EmeraldDeep
                            "REJECTED" -> MaterialTheme.colorScheme.error
                            else -> GoldPrimary
                        },
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
fun TransactionRowCard(tx: CoinTransaction) {
    val isCredit = tx.coinsDelta >= 0
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(if (isCredit) EmeraldMintSoft else GoldSoft),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.History,
                    contentDescription = null,
                    tint = if (isCredit) EmeraldDeep else GoldOnContainer,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = tx.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${tx.typeEnum.displayLabel} • ${formatTimestamp(tx.createdAt)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = if (isCredit) "+${tx.coinsDelta}" else "${tx.coinsDelta}",
                style = MaterialTheme.typography.titleMedium,
                color = if (isCredit) EmeraldDeep else GoldPrimary,
                fontWeight = FontWeight.Bold
            )
        }
    }
}
