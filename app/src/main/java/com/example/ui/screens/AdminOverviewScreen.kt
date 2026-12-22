package com.example.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddTask
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.PendingActions
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.AppConfig
import com.example.data.ClaimStatus
import com.example.data.EarningTask
import com.example.data.TaskClaim
import com.example.data.UserProfile
import com.example.data.WithdrawalRequest
import com.example.ui.theme.AdminSlate
import com.example.ui.theme.AdminSlateDeep
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.GoldBright

@Composable
fun AdminOverviewScreen(
    config: AppConfig,
    users: List<UserProfile>,
    tasks: List<EarningTask>,
    claims: List<TaskClaim>,
    withdrawals: List<WithdrawalRequest>,
    isBusy: Boolean,
    onSaveConfig: (AppConfig) -> Unit,
    onToggleMaintenance: (Boolean) -> Unit,
    onSeedStarterTasks: () -> Unit,
    onOpenApprovals: () -> Unit,
    onOpenTasks: () -> Unit
) {
    val activeTasksCount = tasks.count { it.active }
    val pendingClaimsCount = claims.count { it.statusEnum == ClaimStatus.PENDING }
    val pendingWithdrawalsCount = withdrawals.count { it.statusEnum == ClaimStatus.PENDING }
    val totalCoinsInCirculation = users.sumOf { it.coins }

    var announcement by remember { mutableStateOf(config.announcement) }
    var dailyBonus by remember { mutableStateOf(config.dailyBonusCoins.toString()) }
    var minWithdraw by remember { mutableStateOf(config.minWithdrawalCoins.toString()) }
    var coinRate by remember { mutableStateOf(config.coinRatePerUnit.toInt().toString()) }
    var currencySymbol by remember { mutableStateOf(config.currencySymbol) }

    LaunchedEffect(
        config.announcement,
        config.dailyBonusCoins,
        config.minWithdrawalCoins,
        config.coinRatePerUnit,
        config.currencySymbol
    ) {
        announcement = config.announcement
        dailyBonus = config.dailyBonusCoins.toString()
        minWithdraw = config.minWithdrawalCoins.toString()
        coinRate = config.coinRatePerUnit.toInt().coerceAtLeast(1).toString()
        currencySymbol = config.currencySymbol
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Authoritative Admin Control Header
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(Brush.linearGradient(listOf(AdminSlateDeep, AdminSlate)))
                    .padding(20.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(GoldBright.copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AdminPanelSettings,
                                contentDescription = null,
                                tint = GoldBright,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Admin Control Center",
                                style = MaterialTheme.typography.titleLarge,
                                color = Color.White
                            )
                            Text(
                                text = "Full live control over users, tasks, rates & payouts",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.78f)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color.White.copy(alpha = 0.08f))
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Maintenance Mode",
                                style = MaterialTheme.typography.titleSmall,
                                color = Color.White
                            )
                            Text(
                                text = if (config.maintenanceMode) "User earning paused" else "App live for all users",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (config.maintenanceMode) GoldBright else EmeraldBright
                            )
                        }
                        Switch(
                            checked = config.maintenanceMode,
                            onCheckedChange = onToggleMaintenance,
                            enabled = !isBusy,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = AdminSlateDeep,
                                checkedTrackColor = GoldBright
                            ),
                            modifier = Modifier.testTag("admin_maintenance_switch")
                        )
                    }
                }
            }
        }

        // KPI Grid
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    AdminKpiCard(
                        icon = Icons.Rounded.Group,
                        label = "Total Users",
                        value = "${users.size}",
                        sub = "%,d coins held".format(totalCoinsInCirculation),
                        modifier = Modifier.weight(1f)
                    )
                    AdminKpiCard(
                        icon = Icons.Rounded.TaskAlt,
                        label = "Active Tasks",
                        value = "$activeTasksCount",
                        sub = "${tasks.size} total tasks",
                        onClick = onOpenTasks,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    AdminKpiCard(
                        icon = Icons.Rounded.PendingActions,
                        label = "Pending Claims",
                        value = "$pendingClaimsCount",
                        sub = "need review",
                        accentColor = if (pendingClaimsCount > 0) GoldBright else EmeraldDeep,
                        onClick = onOpenApprovals,
                        modifier = Modifier.weight(1f)
                    )
                    AdminKpiCard(
                        icon = Icons.Rounded.Payments,
                        label = "Pending Payouts",
                        value = "$pendingWithdrawalsCount",
                        sub = "withdrawal queue",
                        accentColor = if (pendingWithdrawalsCount > 0) GoldBright else EmeraldDeep,
                        onClick = onOpenApprovals,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        if (tasks.isEmpty()) {
            item {
                OutlinedButton(
                    onClick = onSeedStarterTasks,
                    enabled = !isBusy,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("seed_starter_tasks_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AddTask,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.size(8.dp))
                    Text("Quick-Add 4 Starter Tasks")
                }
            }
        }

        // Global Controls Card
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = null,
                            tint = AdminSlateDeep,
                            modifier = Modifier.size(22.dp)
                        )
                        Text(
                            text = "Global Economy & Broadcast",
                            style = MaterialTheme.typography.titleMedium
                        )
                    }

                    OutlinedTextField(
                        value = announcement,
                        onValueChange = { if (it.length <= 300) announcement = it },
                        label = { Text("Live Announcement Banner") },
                        placeholder = { Text("Message shown on every user's Home screen") },
                        maxLines = 3,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_announcement_input")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = dailyBonus,
                            onValueChange = { dailyBonus = it.filter { c -> c.isDigit() } },
                            label = { Text("Daily Bonus") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("admin_daily_bonus_input")
                        )
                        OutlinedTextField(
                            value = minWithdraw,
                            onValueChange = { minWithdraw = it.filter { c -> c.isDigit() } },
                            label = { Text("Min Withdraw") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("admin_min_withdraw_input")
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = coinRate,
                            onValueChange = { coinRate = it.filter { c -> c.isDigit() } },
                            label = { Text("Coins per 1 Unit") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("admin_coin_rate_input")
                        )
                        OutlinedTextField(
                            value = currencySymbol,
                            onValueChange = { if (it.length <= 6) currencySymbol = it },
                            label = { Text("Currency") },
                            singleLine = true,
                            modifier = Modifier
                                .weight(0.6f)
                                .testTag("admin_currency_input")
                        )
                    }

                    Button(
                        onClick = {
                            onSaveConfig(
                                config.copy(
                                    announcement = announcement,
                                    dailyBonusCoins = dailyBonus.toLongOrNull() ?: config.dailyBonusCoins,
                                    minWithdrawalCoins = (minWithdraw.toLongOrNull() ?: config.minWithdrawalCoins).coerceAtLeast(1L),
                                    coinRatePerUnit = (coinRate.toDoubleOrNull() ?: config.coinRatePerUnit).coerceAtLeast(1.0),
                                    currencySymbol = currencySymbol.ifBlank { "₹" }
                                )
                            )
                        },
                        enabled = !isBusy,
                        colors = ButtonDefaults.buttonColors(containerColor = AdminSlateDeep),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("admin_save_config_button")
                    ) {
                        Text("Save & Push Live Config")
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }
}

@Composable
private fun AdminKpiCard(
    icon: ImageVector,
    label: String,
    value: String,
    sub: String,
    modifier: Modifier = Modifier,
    accentColor: Color = EmeraldDeep,
    onClick: (() -> Unit)? = null
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        onClick = { onClick?.invoke() },
        enabled = onClick != null
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier.size(22.dp)
            )
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = sub,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
