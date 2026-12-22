package com.example.ui.screens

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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddTask
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.EarningTask
import com.example.data.TaskCategory
import com.example.ui.components.CoinBadge
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.AdminSlateDeep
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldMintSoft
import com.example.ui.theme.GoldOnContainer
import com.example.ui.theme.GoldSoft

@Composable
fun AdminTasksScreen(
    tasks: List<EarningTask>,
    isBusy: Boolean,
    onUpsertTask: (EarningTask) -> Unit,
    onToggleActive: (EarningTask, Boolean) -> Unit,
    onDeleteTask: (String) -> Unit,
    onSeedStarterTasks: () -> Unit
) {
    var editingTask by remember { mutableStateOf<EarningTask?>(null) }
    var showEditor by remember { mutableStateOf(false) }
    var taskPendingDelete by remember { mutableStateOf<EarningTask?>(null) }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 92.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Manage Tasks",
                        style = MaterialTheme.typography.headlineLarge
                    )
                    Text(
                        text = "Create, pause, update rewards, or switch between Instant & Manual approval.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (tasks.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Rounded.TaskAlt,
                        title = "No tasks created yet",
                        subtitle = "Create a custom task or seed 4 ready-to-use starter tasks.",
                        action = {
                            OutlinedButton(
                                onClick = onSeedStarterTasks,
                                enabled = !isBusy,
                                modifier = Modifier.testTag("admin_empty_seed_button")
                            ) {
                                Icon(Icons.Rounded.AddTask, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.size(6.dp))
                                Text("Add 4 Starter Tasks")
                            }
                        }
                    )
                }
            } else {
                items(tasks, key = { it.id }) { task ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = task.title,
                                        style = MaterialTheme.typography.titleMedium,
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
                                }
                                CoinBadge(amount = task.rewardCoins)
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    StatusPill(
                                        label = task.categoryEnum.displayLabel,
                                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    StatusPill(
                                        label = if (task.autoApprove) "Instant" else "Review",
                                        containerColor = if (task.autoApprove) EmeraldMintSoft else GoldSoft,
                                        contentColor = if (task.autoApprove) EmeraldDeep else GoldOnContainer
                                    )
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Switch(
                                        checked = task.active,
                                        onCheckedChange = { onToggleActive(task, it) },
                                        enabled = !isBusy
                                    )
                                    IconButton(
                                        onClick = {
                                            editingTask = task
                                            showEditor = true
                                        },
                                        modifier = Modifier.testTag("edit_task_${task.id}")
                                    ) {
                                        Icon(Icons.Rounded.Edit, contentDescription = "Edit task")
                                    }
                                    IconButton(
                                        onClick = { taskPendingDelete = task },
                                        modifier = Modifier.testTag("delete_task_${task.id}")
                                    ) {
                                        Icon(
                                            Icons.Rounded.Delete,
                                            contentDescription = "Delete task",
                                            tint = MaterialTheme.colorScheme.error
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = {
                editingTask = null
                showEditor = true
            },
            containerColor = AdminSlateDeep,
            contentColor = Color.White,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(18.dp)
                .testTag("admin_add_task_fab")
        ) {
            Icon(Icons.Rounded.Add, contentDescription = "Create task")
        }
    }

    if (showEditor) {
        TaskEditorDialog(
            initial = editingTask,
            onDismiss = { showEditor = false },
            onSave = { task ->
                onUpsertTask(task)
                showEditor = false
            }
        )
    }

    if (taskPendingDelete != null) {
        val target = taskPendingDelete!!
        AlertDialog(
            onDismissRequest = { taskPendingDelete = null },
            title = { Text("Delete Task?") },
            text = { Text("Remove \"${target.title}\" permanently? Users will no longer see it.") },
            dismissButton = {
                TextButton(onClick = { taskPendingDelete = null }) { Text("Cancel") }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteTask(target.id)
                        taskPendingDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Delete")
                }
            }
        )
    }
}

@Composable
private fun TaskEditorDialog(
    initial: EarningTask?,
    onDismiss: () -> Unit,
    onSave: (EarningTask) -> Unit
) {
    var title by remember { mutableStateOf(initial?.title ?: "") }
    var description by remember { mutableStateOf(initial?.description ?: "") }
    var category by remember { mutableStateOf(initial?.categoryEnum ?: TaskCategory.DAILY) }
    var rewardCoins by remember { mutableStateOf((initial?.rewardCoins ?: 25L).toString()) }
    var actionLabel by remember { mutableStateOf(initial?.actionLabel ?: "Claim Task") }
    var externalUrl by remember { mutableStateOf(initial?.externalUrl ?: "") }
    var autoApprove by remember { mutableStateOf(initial?.autoApprove ?: true) }
    var active by remember { mutableStateOf(initial?.active ?: true) }

    val parsedReward = rewardCoins.toLongOrNull() ?: 0L
    val isUrlValid = externalUrl.isBlank() || externalUrl.startsWith("https://") || externalUrl.startsWith("http://")
    val isValid = title.trim().length >= 3 && description.trim().length >= 5 && parsedReward in 1L..10_000L && isUrlValid

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        title = { Text(if (initial == null) "Create Earning Task" else "Edit Task") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { if (it.length <= 80) title = it },
                    label = { Text("Task Title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("task_editor_title")
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { if (it.length <= 400) description = it },
                    label = { Text("Instructions") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth().testTag("task_editor_desc")
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(TaskCategory.entries) { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat.displayLabel) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = AdminSlateDeep,
                                selectedLabelColor = Color.White
                            )
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = rewardCoins,
                        onValueChange = { rewardCoins = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Coins") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("task_editor_reward")
                    )
                    OutlinedTextField(
                        value = actionLabel,
                        onValueChange = { if (it.length <= 30) actionLabel = it },
                        label = { Text("Button Label") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = externalUrl,
                    onValueChange = { if (it.length <= 300) externalUrl = it },
                    label = { Text("Optional Link (https://...)") },
                    isError = !isUrlValid,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Instant Auto-Approve", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "Off = user submits note for Admin review",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(checked = autoApprove, onCheckedChange = { autoApprove = it })
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Visible to Users", style = MaterialTheme.typography.titleSmall)
                    Switch(checked = active, onCheckedChange = { active = it })
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        EarningTask(
                            id = initial?.id ?: "",
                            title = title,
                            description = description,
                            category = category.name,
                            rewardCoins = parsedReward,
                            actionLabel = actionLabel.ifBlank { "Claim Task" },
                            externalUrl = externalUrl,
                            active = active,
                            autoApprove = autoApprove,
                            createdBy = initial?.createdBy ?: "",
                            createdAt = initial?.createdAt
                        )
                    )
                },
                enabled = isValid,
                colors = ButtonDefaults.buttonColors(containerColor = AdminSlateDeep),
                modifier = Modifier.testTag("task_editor_save")
            ) {
                Text(if (initial == null) "Publish" else "Save")
            }
        }
    )
}
