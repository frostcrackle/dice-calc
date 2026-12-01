package dev.dan.dicecalc.ui

import android.text.format.DateUtils
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import dev.dan.dicecalc.MainViewModel
import dev.dan.dicecalc.RandomSource
import dev.dan.dicecalc.data.HistoryEntry
import dev.dan.dicecalc.data.RollDetail
import dev.dan.dicecalc.data.RollResult

@Composable
fun RollScreen(viewModel: MainViewModel) {
    val focusManager = LocalFocusManager.current

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        viewModel.refreshNetworkPermission()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
            .padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text("Dice Calc", style = MaterialTheme.typography.headlineLarge)
        Text(
            "Standard dice, custom faces, and weighted probabilities.",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        OutlinedTextField(
            value = viewModel.expression,
            onValueChange = viewModel::updateExpression,
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Expression") },
            placeholder = { Text("d6 + d4 + d100") },
            supportingText = { Text("d6 · 2d8 · d% · d{1,1,2} · {My Die} / 2{My Die}") },
            singleLine = true,
            isError = viewModel.error != null,
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Text,
                imeAction = ImeAction.Done
            ),
            keyboardActions = KeyboardActions(
                onDone = {
                    viewModel.roll()
                    focusManager.clearFocus()
                }
            )
        )

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = {
                    viewModel.roll()
                    focusManager.clearFocus()
                },
                modifier = Modifier.weight(1f),
                enabled = !viewModel.isRolling
            ) {
                if (viewModel.isRolling) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                } else {
                    Text("Roll")
                }
            }
            OutlinedButton(onClick = viewModel::clear) {
                Text("Clear")
            }
        }

        if (viewModel.isRolling || viewModel.result != null) {
            RandomnessStatus(viewModel)
        }

        viewModel.error?.let { message ->
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.errorContainer
                )
            ) {
                Text(
                    text = message,
                    modifier = Modifier.padding(16.dp),
                    color = MaterialTheme.colorScheme.onErrorContainer
                )
            }
        }

        viewModel.result?.let { result ->
            ResultCard(result)
        }

        if (viewModel.history.isNotEmpty()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "Recent rolls",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f)
                )
                TextButton(onClick = viewModel::clearHistory) {
                    Text("Clear")
                }
            }
            viewModel.history.take(10).forEach { entry ->
                HistoryCard(entry) {
                    viewModel.updateExpression(entry.expression)
                }
            }
        }
    }
}

@Composable
private fun ResultCard(result: RollResult) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer
        )
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "Total",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
            )
            Text(
                text = result.total.toString(),
                style = MaterialTheme.typography.displayLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
            Text(
                text = result.expression,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
            )

            if (result.details.isNotEmpty()) {
                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 4.dp),
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.2f)
                )
                result.details.forEach { detail ->
                    DetailRow(detail)
                }
            }
        }
    }
}

@Composable
private fun DetailRow(detail: RollDetail) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = detail.label,
                style = MaterialTheme.typography.labelLarge,
                modifier = Modifier.weight(1f),
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
            Text(
                text = detail.subtotal.toString(),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
        }
        Text(
            text = formatValues(detail.values),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f)
        )
    }
}

@Composable
private fun HistoryCard(entry: HistoryEntry, onClick: () -> Unit) {
    Card(
        onClick = onClick,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(entry.expression, style = MaterialTheme.typography.bodyLarge)
                Text(
                    text = relativeTime(entry.timestamp),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = entry.total.toString(),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun RandomnessStatus(viewModel: MainViewModel) {
    val context = LocalContext.current
    val sourceText = when {
        viewModel.isRolling && viewModel.hasApiKey && viewModel.useRandomOrg -> {
            "Contacting Random.org…"
        }
        viewModel.lastSource == RandomSource.RANDOM_ORG -> "Randomness: Random.org"
        viewModel.lastSource == RandomSource.LOCAL &&
            viewModel.hasApiKey && viewModel.useRandomOrg -> "Randomness: local fallback"
        viewModel.lastSource == RandomSource.LOCAL &&
            viewModel.hasApiKey && !viewModel.useRandomOrg -> {
            "Randomness: local SecureRandom (Random.org off)"
        }
        viewModel.lastSource == RandomSource.LOCAL -> "Randomness: local SecureRandom"
        else -> null
    }

    sourceText?.let { text ->
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = if (viewModel.fallbackMessage != null) {
                MaterialTheme.colorScheme.error
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            }
        )
    }
    viewModel.fallbackMessage?.let { message ->
        Text(
            text = message,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error
        )
    }
    if (viewModel.needsNetworkSettings) {
        TextButton(onClick = { openAppInfo(context) }) {
            Text("Open app info → Permissions")
        }
    }
}

private fun formatValues(values: List<Int>): String {
    val shown = values.take(60)
    val suffix = if (values.size > shown.size) " …" else ""
    return shown.joinToString(", ") + suffix
}

private fun relativeTime(timestamp: Long): String {
    if (timestamp <= 0L) return ""
    return DateUtils.getRelativeTimeSpanString(timestamp).toString()
}
