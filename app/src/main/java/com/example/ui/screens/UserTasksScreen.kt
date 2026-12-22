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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.AccountStatus
import com.example.data.AppConfig
import com.example.data.EarningTask
import com.example.data.TaskCategory
import com.example.data.TaskClaim
import com.example.data.UserProfile
import com.example.ui.components.ClaimStatusPill
import com.example.ui.components.CoinBadge
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.MaintenanceBanner
import com.example.ui.components.SuspendedBanner
import com.example.ui.components.openSafeExternalUrl
import com.example.ui.theme.EmeraldDeep

@Composable
fun UserTasksScreen(
    profile: UserProfile?,
    config: AppConfig,
    tasks: List<EarningTask>,
    claims: List<TaskClaim>,
    isBusy: Boolean,
    selectedTask: EarningTask?,
    onSelectTask: (EarningTask?) -> Unit,
    onSubmitClaim: (EarningTask, String) -> Unit
) {
    var selectedCategory by remember { mutableStateOf<TaskCategory?>(null) }
    val isSuspended = profile?.statusEnum == AccountStatus.SUSPENDED
    val claimsByTask = remember(claims) { claims.associateBy { it.taskId } }
    val filteredTasks = remember(tasks, selectedCategory) {
        if (selectedCategory == null) tasks
        else tasks.filter { it.categoryEnum == selectedCategory }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Earn Coins",
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "Finish tasks curated by Admin to unlock instant or reviewed rewards.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (isSuspended) item { SuspendedBanner() }
        if (config.maintenanceMode) item { MaintenanceBanner() }

        item {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    FilterChip(
                        selected = selectedCategory == null,
                        onClick = { selectedCategory = null },
                        label = { Text("All (${tasks.size})") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = EmeraldDeep,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                        )
                    )
                }
                items(TaskCategory.entries) { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = cat },
                        label = { Text(cat.displayLabel) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = EmeraldDeep,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                        )
                    )
                }
            }
        }

        if (filteredTasks.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.TaskAlt,
                    title = "No tasks in this category",
                    subtitle = "Check back soon or try another category chip."
                )
            }
        } else {
            items(filteredTasks, key = { it.id }) { task ->
                TaskRowCard(
                    task = task,
                    claim = claimsByTask[task.id],
                    enabled = !isSuspended && !config.maintenanceMode,
                    onClick = { onSelectTask(task) }
                )
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }

    if (selectedTask != null) {
        TaskClaimDialog(
            task = selectedTask,
            existingClaim = claimsByTask[selectedTask.id],
            canSubmit = !isSuspended && !config.maintenanceMode && !isBusy,
            onDismiss = { onSelectTask(null) },
            onSubmit = { proof ->
                onSubmitClaim(selectedTask, proof)
                onSelectTask(null)
            }
        )
    }
}

@Composable
private fun TaskClaimDialog(
    task: EarningTask,
    existingClaim: TaskClaim?,
    canSubmit: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (String) -> Unit
) {
    val context = LocalContext.current
    var proofNote by remember(task.id) { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = task.title,
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.weight(1f)
                )
                CoinBadge(amount = task.rewardCoins)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = task.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (task.externalUrl.isNotBlank()) {
                    OutlinedButton(
                        onClick = { openSafeExternalUrl(context, task.externalUrl) },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.size(8.dp))
                        Text("Open Task Link")
                    }
                }

                if (existingClaim != null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Status:",
                            style = MaterialTheme.typography.labelMedium
                        )
                        ClaimStatusPill(existingClaim.statusEnum)
                    }
                    if (existingClaim.proofNote.isNotBlank()) {
                        Text(
                            text = "Your note: ${existingClaim.proofNote}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (existingClaim.adminNote.isNotBlank()) {
                        Text(
                            text = "Admin note: ${existingClaim.adminNote}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                } else {
                    Text(
                        text = if (task.autoApprove) {
                            "Instant reward: coins are credited as soon as you claim."
                        } else {
                            "Manual review: submit a short answer or proof note for Admin approval."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )

                    if (!task.autoApprove) {
                        OutlinedTextField(
                            value = proofNote,
                            onValueChange = { if (it.length <= 300) proofNote = it },
                            label = { Text("Answer / Proof Note") },
                            placeholder = { Text("Write your answer or confirmation note") },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("task_proof_input"),
                            maxLines = 3
                        )
                    }
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Close")
            }
        },
        confirmButton = {
            if (existingClaim == null) {
                Button(
                    onClick = { onSubmit(proofNote) },
                    enabled = canSubmit && (task.autoApprove || proofNote.trim().isNotEmpty()),
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldDeep),
                    modifier = Modifier.testTag("submit_task_claim_button")
                ) {
                    Text(task.actionLabel.ifBlank { "Claim" })
                }
            }
        }
    )
}
