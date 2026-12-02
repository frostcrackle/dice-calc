package io.github.frostcrackle.dicecalc.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.frostcrackle.dicecalc.MainViewModel
import io.github.frostcrackle.dicecalc.data.CustomDie
import io.github.frostcrackle.dicecalc.data.newCustomDie

@Composable
fun DiceScreen(viewModel: MainViewModel) {
    var editing by remember { mutableStateOf<CustomDie?>(null) }
    var deleteTarget by remember { mutableStateOf<CustomDie?>(null) }
    val pinnedCount = viewModel.customDice.count { it.pinned }

    val currentEditing = editing
    if (currentEditing != null) {
        DieEditorScreen(
            initial = currentEditing,
            onDismiss = { editing = null },
            onSave = { die ->
                val problem = viewModel.saveDie(die)
                if (problem == null) editing = null
                problem
            }
        )
        return
    }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Text("My dice", style = MaterialTheme.typography.headlineLarge)
            }
            item {
                Text(
                    "Build a die with any values and relative weights, then use it in an expression as 2{Name}.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            item {
                Text(
                    "Star up to 4 dice to show them on the Roll keypad.",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (viewModel.customDice.isEmpty()) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                        )
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text("No custom dice yet", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "Tap + to create one. A face with weight 3 is three times as likely as weight 1.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            items(viewModel.customDice, key = { it.id }) { die ->
                DiceCard(
                    die = die,
                    canPin = die.pinned || pinnedCount < 4,
                    onTogglePin = { viewModel.togglePinnedDie(die.id) },
                    onEdit = { editing = die },
                    onDelete = { deleteTarget = die }
                )
            }
        }

        FloatingActionButton(
            onClick = { editing = newCustomDie() },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
        ) {
            Icon(Icons.Default.Add, contentDescription = "New die")
        }
    }

    deleteTarget?.let { die ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text("Delete ${die.name}?") },
            text = { Text("Expressions that use this die will stop working until you add it again.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.deleteDie(die.id)
                        deleteTarget = null
                    }
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteTarget = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun DiceCard(
    die: CustomDie,
    canPin: Boolean,
    onTogglePin: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Card(onClick = onEdit) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, top = 12.dp, bottom = 12.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(die.name, style = MaterialTheme.typography.titleMedium)
                Text(
                    text = faceSummary(die),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "${die.faces.size} faces · total weight ${die.faces.sumOf { it.weight }}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(onClick = onTogglePin, enabled = canPin) {
                Icon(
                    Icons.Default.Star,
                    contentDescription = if (die.pinned) "Unpin ${die.name}" else "Pin ${die.name}",
                    tint = if (die.pinned) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant.copy(
                            alpha = if (canPin) 0.55f else 0.2f
                        )
                    }
                )
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Default.Delete, contentDescription = "Delete ${die.name}")
            }
        }
    }
}

private fun faceSummary(die: CustomDie): String {
    val shown = die.faces.take(6).joinToString(", ") { face ->
        if (face.weight == 1) face.value.toString() else "${face.value}×${face.weight}"
    }
    return shown + if (die.faces.size > 6) " …" else ""
}
