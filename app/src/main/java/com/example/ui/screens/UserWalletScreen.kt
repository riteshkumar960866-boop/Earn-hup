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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.AccountStatus
import com.example.data.AppConfig
import com.example.data.CoinTransaction
import com.example.data.PayoutMethod
import com.example.data.UserProfile
import com.example.data.WithdrawalRequest
import com.example.ui.components.ClaimStatusPill
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.MaintenanceBanner
import com.example.ui.components.SuspendedBanner
import com.example.ui.components.WalletHeroCard
import com.example.ui.components.formatCoinsToCurrency
import com.example.ui.components.formatTimestamp
import com.example.ui.theme.EmeraldDeep

@Composable
fun UserWalletScreen(
    profile: UserProfile?,
    config: AppConfig,
    withdrawals: List<WithdrawalRequest>,
    transactions: List<CoinTransaction>,
    isBusy: Boolean,
    onRequestWithdrawal: (Long, PayoutMethod, String) -> Unit
) {
    var showWithdrawDialog by remember { mutableStateOf(false) }
    val isSuspended = profile?.statusEnum == AccountStatus.SUSPENDED
    val balance = profile?.coins ?: 0L
    val canWithdraw = !isSuspended && !config.maintenanceMode && balance >= config.minWithdrawalCoins && !isBusy

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (isSuspended) item { SuspendedBanner() }
        if (config.maintenanceMode) item { MaintenanceBanner() }

        item {
            WalletHeroCard(
                coins = balance,
                totalEarned = profile?.totalEarned ?: 0L,
                tasksCompleted = profile?.tasksCompleted ?: 0L,
                config = config
            )
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Request Payout",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Min. ${config.minWithdrawalCoins} coins (${formatCoinsToCurrency(config.minWithdrawalCoins, config)}) • Withdrawn so far: ${profile?.totalWithdrawn ?: 0L}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Button(
                        onClick = { showWithdrawDialog = true },
                        enabled = canWithdraw,
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldDeep),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("open_withdraw_dialog_button")
                    ) {
                        Text(
                            text = if (balance < config.minWithdrawalCoins) {
                                "Need ${config.minWithdrawalCoins - balance} more coins"
                            } else {
                                "Withdraw Coins"
                            },
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }

        item {
            Text(
                text = "Withdrawal Requests (${withdrawals.size})",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        if (withdrawals.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.Payments,
                    title = "No withdrawals yet",
                    subtitle = "Reach ${config.minWithdrawalCoins} coins to submit your first payout request."
                )
            }
        } else {
            items(withdrawals, key = { it.id }) { req ->
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface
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
                                text = "${req.coins} coins • ${req.methodEnum.displayLabel}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            ClaimStatusPill(req.statusEnum)
                        }
                        Text(
                            text = "${req.payoutDestination}  •  ${formatCoinsToCurrency(req.coins, config)}",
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
                    }
                }
            }
        }

        item {
            Text(
                text = "Coin Ledger (${transactions.size})",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(top = 6.dp)
            )
        }

        if (transactions.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.History,
                    title = "Ledger is empty",
                    subtitle = "All bonuses, task rewards, and admin adjustments are logged here."
                )
            }
        } else {
            items(transactions, key = { it.id }) { tx ->
                TransactionRowCard(tx = tx)
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }

    if (showWithdrawDialog && profile != null) {
        WithdrawDialog(
            balance = balance,
            config = config,
            defaultDestination = profile.payoutNote,
            onDismiss = { showWithdrawDialog = false },
            onSubmit = { amount, method, dest ->
                onRequestWithdrawal(amount, method, dest)
                showWithdrawDialog = false
            }
        )
    }
}

@Composable
private fun WithdrawDialog(
    balance: Long,
    config: AppConfig,
    defaultDestination: String,
    onDismiss: () -> Unit,
    onSubmit: (Long, PayoutMethod, String) -> Unit
) {
    var selectedMethod by remember { mutableStateOf(PayoutMethod.UPI) }
    var amountText by remember { mutableStateOf(config.minWithdrawalCoins.toString()) }
    var destination by remember { mutableStateOf(defaultDestination) }

    val parsedAmount = amountText.toLongOrNull() ?: 0L
    val isAmountValid = parsedAmount >= config.minWithdrawalCoins && parsedAmount <= balance
    val isDestValid = destination.trim().length >= 3

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        icon = {
            androidx.compose.material3.Icon(
                imageVector = Icons.Rounded.AccountBalanceWallet,
                contentDescription = null,
                tint = EmeraldDeep
            )
        },
        title = { Text("Request Withdrawal") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Available: $balance coins (${formatCoinsToCurrency(balance, config)})",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(PayoutMethod.entries) { method ->
                        FilterChip(
                            selected = selectedMethod == method,
                            onClick = { selectedMethod = method },
                            label = { Text(method.displayLabel) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = EmeraldDeep,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                            )
                        )
                    }
                }

                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Coins to Withdraw") },
                    supportingText = {
                        Text(
                            if (parsedAmount > 0) "≈ ${formatCoinsToCurrency(parsedAmount, config)} (min ${config.minWithdrawalCoins})"
                            else "Minimum ${config.minWithdrawalCoins} coins"
                        )
                    },
                    isError = amountText.isNotEmpty() && !isAmountValid,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("withdraw_amount_input")
                )

                OutlinedTextField(
                    value = destination,
                    onValueChange = { if (it.length <= 120) destination = it },
                    label = { Text("${selectedMethod.displayLabel} Details") },
                    placeholder = { Text(selectedMethod.hint) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("withdraw_destination_input")
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
        confirmButton = {
            Button(
                onClick = { onSubmit(parsedAmount, selectedMethod, destination) },
                enabled = isAmountValid && isDestValid,
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldDeep),
                modifier = Modifier.testTag("confirm_withdraw_button")
            ) {
                Text("Submit")
            }
        }
    )
}
