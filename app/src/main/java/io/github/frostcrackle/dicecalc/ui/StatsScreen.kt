package io.github.frostcrackle.dicecalc.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import io.github.frostcrackle.dicecalc.data.StatsEntry
import kotlin.math.roundToInt

@Composable
fun StatsScreen(viewModel: MainViewModel) {
    var confirmClear by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Statistics", style = MaterialTheme.typography.headlineLarge)
        }
        item {
            Text(
                "Face counts from rolls on this device. New rolls update these automatically.",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        if (viewModel.stats.isEmpty()) {
            item {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                    )
                ) {
                    Text(
                        "No statistics yet. Roll some dice first.",
                        modifier = Modifier.padding(16.dp),
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        } else {
            val standard = viewModel.stats.filter { it.isStandard }
            val custom = viewModel.stats.filter { it.isCustom }
            val inline = viewModel.stats.filter { it.isInline }

            if (standard.isNotEmpty()) {
                item { SectionTitle("Standard dice") }
                items(standard, key = { it.id }) { entry -> StatsCard(entry) }
            }
            if (custom.isNotEmpty()) {
                item { SectionTitle("Custom dice") }
                items(custom, key = { it.id }) { entry -> StatsCard(entry) }
            }
            if (inline.isNotEmpty()) {
                item { SectionTitle("Inline faces") }
                items(inline, key = { it.id }) { entry -> StatsCard(entry) }
            }

            item {
                TextButton(onClick = { confirmClear = true }) {
                    Text("Clear statistics")
                }
            }
        }
    }

    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            title = { Text("Clear statistics?") },
            text = { Text("This removes all face counts. Roll history is not affected.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.clearStats()
                        confirmClear = false
                    }
                ) {
                    Text("Clear")
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmClear = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun SectionTitle(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        modifier = Modifier.padding(top = 4.dp)
    )
}

@Composable
private fun StatsCard(entry: StatsEntry) {
    val maxCount = entry.counts.values.maxOrNull()?.coerceAtLeast(1L) ?: 1L
    val mostCommon = entry.counts.maxByOrNull { it.value }

    Card {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(entry.name, style = MaterialTheme.typography.titleMedium)
                    Text(
                        "${entry.total} rolls · ${entry.counts.size} values seen",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                mostCommon?.let { (value, count) ->
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            "most: $value",
                            style = MaterialTheme.typography.labelMedium
                        )
                        Text(
                            "${(count * 100.0 / entry.total).roundToInt()}%",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                entry.counts.toSortedMap().forEach { (value, count) ->
                    Column(
                        modifier = Modifier.width(32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            count.toString(),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Box(
                            modifier = Modifier
                                .height(72.dp)
                                .width(16.dp),
                            contentAlignment = Alignment.BottomCenter
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .fillMaxHeight(
                                        if (count <= 0L) 0f else count.toFloat() / maxCount.toFloat()
                                    )
                                    .background(
                                        MaterialTheme.colorScheme.primary,
                                        RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp)
                                    )
                            )
                        }
                        Text(
                            value.toString(),
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                }
            }
        }
    }
}
