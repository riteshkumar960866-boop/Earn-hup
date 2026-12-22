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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.PendingActions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Tab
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.AppConfig
import com.example.data.ClaimStatus
import com.example.data.TaskClaim
import com.example.data.WithdrawalRequest
import com.example.ui.components.ClaimStatusPill
import com.example.ui.components.CoinBadge
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.formatCoinsToCurrency
import com.example.ui.components.formatTimestamp
import com.example.ui.theme.EmeraldDeep

@Composable
fun AdminApprovalsScreen(
    config: AppConfig,
    claims: List<TaskClaim>,
    withdrawals: List<WithdrawalRequest>,
    isBusy: Boolean,
    onReviewClaim: (TaskClaim, Boolean, String) -> Unit,
    onReviewWithdrawal: (WithdrawalRequest, Boolean, String) -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var pendingClaimAction by remember { mutableStateOf<Pair<TaskClaim, Boolean>?>(null) }
    var pendingWithdrawalAction by remember { mutableStateOf<Pair<WithdrawalRequest, Boolean>?>(null) }

    val pendingClaims = claims.count { it.statusEnum == ClaimStatus.PENDING }
    val pendingPayouts = withdrawals.count { it.statusEnum == ClaimStatus.PENDING }

    Column(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            Text(
                text = "Approvals Queue",
                style = MaterialTheme.typography.headlineLarge
            )
            Text(
                text = "Review task submissions and payout requests in real time.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        PrimaryTabRow(selectedTabIndex = selectedTab) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = { Text("Claims ($pendingClaims)") },
                modifier = Modifier.testTag("approvals_claims_tab")
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = { Text("Payouts ($pendingPayouts)") },
                modifier = Modifier.testTag("approvals_payouts_tab")
            )
        }

        if (selectedTab == 0) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (claims.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Rounded.PendingActions,
                            title = "No task claims yet",
                            subtitle = "User claims will appear here for instant review."
                        )
                    }
                } else {
                    items(claims, key = { it.id }) { claim ->
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = claim.taskTitle,
                                        style = MaterialTheme.typography.titleMedium,
                                        modifier = Modifier.weight(1f)
                                    )
                                    CoinBadge(amount = claim.rewardCoins)
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${claim.userName} • ${formatTimestamp(claim.createdAt)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    ClaimStatusPill(claim.statusEnum)
                                }
                                if (claim.proofNote.isNotBlank()) {
                                    Text(
                                        text = "Proof: ${claim.proofNote}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                if (claim.adminNote.isNotBlank()) {
                                    Text(
                                        text = "Admin note: ${claim.adminNote}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                if (claim.statusEnum == ClaimStatus.PENDING) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(top = 6.dp),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        OutlinedButton(
                                            onClick = { pendingClaimAction = claim to false },
                                            enabled = !isBusy,
                                            modifier = Modifier.weight(1f).height(48.dp)
                                        ) {
                                            Text("Reject", color = MaterialTheme.colorScheme.error)
                                        }
                                        Button(
                                            onClick = { pendingClaimAction = claim to true },
                                            enabled = !isBusy,
                                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldDeep),
                                            modifier = Modifier.weight(1f).height(48.dp)
                                        ) {
                                            Text("Approve & Credit")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                item { Spacer(modifier = Modifier.height(12.dp)) }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (withdrawals.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Rounded.Payments,
                            title = "No payout requests yet",
                            subtitle = "User withdrawal requests appear here for approval or refund."
                        )
                    }
                } else {
                    items(withdrawals, key = { it.id }) { req ->
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${req.coins} coins (${formatCoinsToCurrency(req.coins, config)})",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    ClaimStatusPill(req.statusEnum)
                                }
                                Text(
                                    text = "${req.userName} • ${req.methodEnum.displayLabel}: ${req.payoutDestination}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = formatTimestamp(req.createdAt),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (req.adminNote.isNotBlank()) {
                                    Text(
                                        text = "Admin note: ${req.adminNote}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                if (req.statusEnum == ClaimStatus.PENDING) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(top = 6.dp),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        OutlinedButton(
                                            onClick = { pendingWithdrawalAction = req to false },
                                            enabled = !isBusy,
                                            modifier = Modifier.weight(1f).height(48.dp)
                                        ) {
                                            Text("Reject & Refund", color = MaterialTheme.colorScheme.error)
                                        }
                                        Button(
                                            onClick = { pendingWithdrawalAction = req to true },
                                            enabled = !isBusy,
                                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldDeep),
                                            modifier = Modifier.weight(1f).height(48.dp)
                                        ) {
                                            Text("Mark Paid")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                item { Spacer(modifier = Modifier.height(12.dp)) }
            }
        }
    }

    if (pendingClaimAction != null) {
        val (claim, approve) = pendingClaimAction!!
        AdminNoteConfirmDialog(
            title = if (approve) "Approve Task Claim?" else "Reject Task Claim?",
            subtitle = if (approve) "Credits +${claim.rewardCoins} coins to ${claim.userName}." else "No coins will be added to ${claim.userName}.",
            confirmLabel = if (approve) "Approve" else "Reject",
            destructive = !approve,
            onDismiss = { pendingClaimAction = null },
            onConfirm = { note ->
                onReviewClaim(claim, approve, note)
                pendingClaimAction = null
            }
        )
    }

    if (pendingWithdrawalAction != null) {
        val (req, approve) = pendingWithdrawalAction!!
        AdminNoteConfirmDialog(
            title = if (approve) "Approve Payout?" else "Reject & Refund Payout?",
            subtitle = if (approve) {
                "Marks ${req.coins} coins as paid to ${req.payoutDestination}."
            } else {
                "Refunds ${req.coins} coins back to ${req.userName}'s wallet."
            },
            confirmLabel = if (approve) "Approve Payout" else "Reject & Refund",
            destructive = !approve,
            onDismiss = { pendingWithdrawalAction = null },
            onConfirm = { note ->
                onReviewWithdrawal(req, approve, note)
                pendingWithdrawalAction = null
            }
        )
    }
}

@Composable
private fun AdminNoteConfirmDialog(
    title: String,
    subtitle: String,
    confirmLabel: String,
    destructive: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var note by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(22.dp),
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(subtitle, style = MaterialTheme.typography.bodyMedium)
                OutlinedTextField(
                    value = note,
                    onValueChange = { if (it.length <= 200) note = it },
                    label = { Text("Optional Note / Reference ID") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
        confirmButton = {
            Button(
                onClick = { onConfirm(note) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (destructive) MaterialTheme.colorScheme.error else EmeraldDeep
                )
            ) {
                Text(confirmLabel)
            }
        }
    )
}
