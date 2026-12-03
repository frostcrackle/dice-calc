package io.github.frostcrackle.dicecalc.ui

import android.text.format.DateUtils
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import io.github.frostcrackle.dicecalc.MainViewModel
import io.github.frostcrackle.dicecalc.RandomSource
import io.github.frostcrackle.dicecalc.data.HistoryEntry
import io.github.frostcrackle.dicecalc.data.RollDetail
import io.github.frostcrackle.dicecalc.data.RollResult
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

@Composable
fun RollScreen(viewModel: MainViewModel) {
    val focusManager = LocalFocusManager.current
    var showBatchDialog by remember { mutableStateOf(false) }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        viewModel.refreshNetworkPermission()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
            .padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        CalculatorDisplay(viewModel)

        Button(
            onClick = {
                viewModel.roll()
                focusManager.clearFocus()
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(46.dp),
            enabled = !viewModel.isRolling && !viewModel.isBatchRolling
        ) {
            if (viewModel.isRolling) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.onPrimary
                )
            } else {
                Text("Roll", style = MaterialTheme.typography.titleMedium)
            }
        }

        OutlinedButton(
            onClick = { showBatchDialog = true },
            modifier = Modifier.fillMaxWidth(),
            enabled = !viewModel.isRolling && !viewModel.isBatchRolling
        ) {
            Text("Roll N times")
        }

        if (viewModel.isBatchRolling) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    strokeWidth = 2.dp
                )
                Text(
                    text = "Rolling ${viewModel.batchExpression.orEmpty()}…",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 8.dp)
                )
            }
        }

        if (viewModel.pinnedDice.isNotEmpty()) {
            CustomDiceRow(viewModel)
        }

        CompareRow(viewModel)

        CalculatorKeypad(viewModel)

        if (viewModel.isRolling || viewModel.isBatchRolling ||
            viewModel.result != null || viewModel.batchResults != null
        ) {
            RandomnessStatus(viewModel)
        }

        viewModel.result?.let { result ->
            if (result.details.isNotEmpty()) {
                ResultDetailsCard(result)
            }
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

    if (showBatchDialog) {
        BatchRollDialog(
            onDismiss = { showBatchDialog = false },
            onRoll = { count ->
                showBatchDialog = false
                viewModel.rollTimes(count)
            }
        )
    }

    viewModel.batchResults?.let { results ->
        BatchResultsDialog(
            expression = viewModel.batchExpression.orEmpty(),
            results = results,
            onDismiss = viewModel::clearBatchResults
        )
    }
}

@Composable
private fun BatchRollDialog(
    onDismiss: () -> Unit,
    onRoll: (Int) -> Unit
) {
    var countText by remember { mutableStateOf("10") }
    val count = countText.toIntOrNull()
    val valid = count != null && count in 1..100

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Roll N times") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "How many times? (1–100)",
                    style = MaterialTheme.typography.bodyMedium
                )
                OutlinedTextField(
                    value = countText,
                    onValueChange = { countText = it.filter(Char::isDigit).take(3) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    label = { Text("Number of rolls") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
                Text(
                    "WARNING: this can eat through your API requests and Random.org quota!!!",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    "When Random.org is enabled, the whole batch is sent as one request.",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { count?.let(onRoll) },
                enabled = valid
            ) {
                Text("Roll")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
private fun BatchResultsDialog(
    expression: String,
    results: List<RollResult>,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Rolled ${results.size} times") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    expression,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                LazyColumn(
                    modifier = Modifier.heightIn(max = 320.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    itemsIndexed(results) { index, result ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                "#${index + 1}",
                                modifier = Modifier.weight(1f),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                if (result.isBoolean) {
                                    if (result.total != 0.0) "true" else "false"
                                } else {
                                    formatNumber(result.total)
                                },
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close")
            }
        }
    )
}

@Composable
private fun CalculatorDisplay(viewModel: MainViewModel) {
    val focusManager = LocalFocusManager.current
    val result = viewModel.result

    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                "EXPRESSION",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Box(modifier = Modifier.fillMaxWidth()) {
                if (viewModel.expression.isEmpty()) {
                    Text(
                        text = "d6 + d4 + d100",
                        modifier = Modifier.align(Alignment.TopStart),
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                    )
                }
                BasicTextField(
                    value = viewModel.expression,
                    onValueChange = { newValue ->
                        val old = viewModel.expression
                        if (newValue.length == old.length + 1 &&
                            newValue.startsWith(old) &&
                            newValue.last().isDigit() &&
                            endsWithDieToken(old)
                        ) {
                            viewModel.updateExpression("$old + ${newValue.last()}")
                        } else {
                            viewModel.updateExpression(newValue)
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 44.dp, max = 108.dp),
                    textStyle = MaterialTheme.typography.headlineSmall.copy(
                        color = MaterialTheme.colorScheme.onSurface
                    ),
                    minLines = 1,
                    maxLines = 3,
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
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
            }

            HorizontalDivider(
                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)
            )

            val displayResult = when {
                viewModel.isRolling -> "…"
                result == null -> "="
                result.isBoolean -> "= ${if (result.total != 0.0) "true" else "false"}"
                else -> "= ${formatNumber(result.total)}"
            }
            Text(
                text = displayResult,
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.End,
                style = MaterialTheme.typography.displaySmall,
                fontWeight = if (result == null) FontWeight.Normal else FontWeight.Bold,
                color = if (result == null) {
                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                } else {
                    MaterialTheme.colorScheme.primary
                }
            )

            viewModel.error?.let { message ->
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}

@Composable
private fun CustomDiceRow(viewModel: MainViewModel) {
    val pinned = viewModel.pinnedDice
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        repeat(4) { index ->
            val die = pinned.getOrNull(index)
            if (die != null) {
                CustomDieKey(
                    name = die.name,
                    modifier = Modifier.weight(1f)
                ) {
                    insertToken(viewModel, "{${die.name}}")
                }
            } else {
                EmptyCustomDieKey(modifier = Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun CustomDieKey(
    name: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .height(42.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.secondaryContainer)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = name,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSecondaryContainer
        )
    }
}

@Composable
private fun EmptyCustomDieKey(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .height(42.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f)),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "—",
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f)
        )
    }
}

@Composable
private fun CompareRow(viewModel: MainViewModel) {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        listOf(">", ">=", "<", "<=").forEach { token ->
            KeyButton(
                label = token,
                kind = KeyKind.COMPARE,
                modifier = Modifier.weight(1f),
                height = 34.dp
            ) {
                insertToken(viewModel, token)
            }
        }
    }
}

@Composable
private fun CalculatorKeypad(viewModel: MainViewModel) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        KeyRow(
            listOf(
                CalcKey("7", KeyKind.NUMBER),
                CalcKey("8", KeyKind.NUMBER),
                CalcKey("9", KeyKind.NUMBER),
                CalcKey("⌫", KeyKind.ACTION)
            ),
            viewModel
        )
        KeyRow(
            listOf(
                CalcKey("4", KeyKind.NUMBER),
                CalcKey("5", KeyKind.NUMBER),
                CalcKey("6", KeyKind.NUMBER),
                CalcKey("÷", KeyKind.OPERATOR, insertText = "/")
            ),
            viewModel
        )
        KeyRow(
            listOf(
                CalcKey("1", KeyKind.NUMBER),
                CalcKey("2", KeyKind.NUMBER),
                CalcKey("3", KeyKind.NUMBER),
                CalcKey("×", KeyKind.OPERATOR, insertText = "*")
            ),
            viewModel
        )
        KeyRow(
            listOf(
                CalcKey("0", KeyKind.NUMBER),
                CalcKey("(", KeyKind.OPERATOR),
                CalcKey(")", KeyKind.OPERATOR),
                CalcKey("−", KeyKind.OPERATOR, insertText = "-")
            ),
            viewModel
        )
        KeyRow(
            listOf(
                CalcKey("d4", KeyKind.DICE),
                CalcKey("d6", KeyKind.DICE),
                CalcKey("d8", KeyKind.DICE),
                CalcKey("d10", KeyKind.DICE)
            ),
            viewModel
        )
        KeyRow(
            listOf(
                CalcKey("d12", KeyKind.DICE),
                CalcKey("d20", KeyKind.DICE),
                CalcKey("d100", KeyKind.DICE),
                CalcKey("d%", KeyKind.DICE)
            ),
            viewModel
        )
        KeyRow(
            listOf(
                CalcKey("+", KeyKind.OPERATOR),
                CalcKey("^", KeyKind.OPERATOR),
                CalcKey("=", KeyKind.OPERATOR),
                CalcKey("C", KeyKind.ACTION)
            ),
            viewModel
        )
    }
}

@Composable
private fun KeyRow(keys: List<CalcKey>, viewModel: MainViewModel) {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        keys.forEach { key ->
            if (key.label == "⌫") {
                RepeatKeyButton(
                    label = key.label,
                    kind = key.kind,
                    modifier = Modifier.weight(1f)
                ) {
                    val current = viewModel.expression
                    if (current.isEmpty()) {
                        false
                    } else {
                        viewModel.updateExpression(current.dropLast(1))
                        true
                    }
                }
            } else {
                KeyButton(
                    label = key.label,
                    kind = key.kind,
                    modifier = Modifier.weight(1f)
                ) {
                    if (key.label == "C") {
                        viewModel.clear()
                    } else {
                        insertToken(viewModel, key.insertText)
                    }
                }
            }
        }
    }
}

@Composable
private fun KeyButton(
    label: String,
    kind: KeyKind,
    modifier: Modifier = Modifier,
    height: Dp = 42.dp,
    onClick: () -> Unit
) {
    val background = keyBackground(kind)
    val content = keyContentColor(kind)

    Box(
        modifier = modifier
            .height(height)
            .clip(RoundedCornerShape(16.dp))
            .background(background)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = when {
                height < 40.dp -> MaterialTheme.typography.titleSmall
                height < 48.dp -> MaterialTheme.typography.titleMedium
                else -> MaterialTheme.typography.titleLarge
            },
            fontWeight = FontWeight.Medium,
            color = content
        )
    }
}

@Composable
private fun RepeatKeyButton(
    label: String,
    kind: KeyKind,
    modifier: Modifier = Modifier,
    onDelete: () -> Boolean
) {
    val scope = rememberCoroutineScope()
    var repeatJob by remember { mutableStateOf<Job?>(null) }
    val background = keyBackground(kind)
    val content = keyContentColor(kind)

    Box(
        modifier = modifier
            .height(42.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(background)
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = {
                        if (onDelete()) {
                            repeatJob?.cancel()
                            repeatJob = scope.launch {
                                delay(750)
                                repeat(9) {
                                    delay(333)
                                    if (!onDelete()) return@launch
                                }
                                while (isActive) {
                                    delay(100)
                                    if (!onDelete()) return@launch
                                }
                            }
                        }
                        tryAwaitRelease()
                        repeatJob?.cancel()
                        repeatJob = null
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Medium,
            color = content
        )
    }
}

@Composable
private fun keyBackground(kind: KeyKind) = when (kind) {
    KeyKind.NUMBER -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
    KeyKind.DICE -> MaterialTheme.colorScheme.secondaryContainer
    KeyKind.OPERATOR -> MaterialTheme.colorScheme.tertiaryContainer
    KeyKind.ACTION -> MaterialTheme.colorScheme.errorContainer
    KeyKind.COMPARE -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
}

@Composable
private fun keyContentColor(kind: KeyKind) = when (kind) {
    KeyKind.NUMBER -> MaterialTheme.colorScheme.onSurfaceVariant
    KeyKind.DICE -> MaterialTheme.colorScheme.onSecondaryContainer
    KeyKind.OPERATOR -> MaterialTheme.colorScheme.onTertiaryContainer
    KeyKind.ACTION -> MaterialTheme.colorScheme.onErrorContainer
    KeyKind.COMPARE -> MaterialTheme.colorScheme.onSurfaceVariant
}

private enum class KeyKind {
    NUMBER,
    DICE,
    OPERATOR,
    ACTION,
    COMPARE
}

private data class CalcKey(
    val label: String,
    val kind: KeyKind,
    val insertText: String = label
)

private fun insertToken(viewModel: MainViewModel, token: String) {
    val current = viewModel.expression
    if (token == "C") {
        viewModel.clear()
        return
    }
    if (token == "⌫") {
        viewModel.updateExpression(current.dropLast(1))
        return
    }

    val trimmed = current.trimEnd()
    val isDice = token.startsWith("d") || token.startsWith("{")
    val isDigit = token.length == 1 && token[0].isDigit()
    val last = trimmed.lastOrNull()
    val afterOperator = last == null ||
        last in setOf('+', '-', '*', '/', '^', '(', '<', '>', '=', '!', ',')
    val usesTrailingCount = isDice && endsWithStandaloneNumber(current)
    val digitAfterDie = isDigit && !afterOperator && endsWithDieToken(current)

    val prefix = when {
        current.isEmpty() -> ""
        usesTrailingCount -> ""
        isDice && !afterOperator -> "+"
        token == "(" -> if (afterOperator) "" else "*("
        token == ")" -> ""
        digitAfterDie -> " + "
        isDigit -> ""
        else -> if (current.endsWith(" ")) "" else " "
    }
    val suffix = when {
        token == "(" || token == ")" || isDigit || isDice -> ""
        else -> " "
    }
    val next = current + prefix + token + suffix
    if (next.length <= 1000) {
        viewModel.updateExpression(next)
    }
}

private fun endsWithStandaloneNumber(text: String): Boolean {
    val trimmed = text.trimEnd()
    var index = trimmed.length - 1
    if (index < 0 || !trimmed[index].isDigit()) return false
    while (index >= 0 && trimmed[index].isDigit()) index--
    if (index < 0) return true
    val preceding = trimmed[index]
    return preceding != 'd' && preceding != 'D' && !preceding.isLetter()
}

private fun endsWithDieToken(text: String): Boolean {
    val trimmed = text.trimEnd()
    if (trimmed.endsWith("}")) return true
    if (trimmed.endsWith("%")) {
        return trimmed.length >= 2 &&
            (trimmed[trimmed.length - 2] == 'd' || trimmed[trimmed.length - 2] == 'D')
    }
    var index = trimmed.length - 1
    if (index < 0 || !trimmed[index].isDigit()) return false
    while (index >= 0 && trimmed[index].isDigit()) index--
    return index >= 0 && (trimmed[index] == 'd' || trimmed[index] == 'D')
}

@Composable
private fun ResultDetailsCard(result: RollResult) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("Dice results", style = MaterialTheme.typography.titleMedium)
            result.details.forEach { detail ->
                DetailRow(detail)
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
                modifier = Modifier.weight(1f)
            )
            Text(
                text = detail.subtotal.toString(),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold
            )
        }
        Text(
            text = formatValues(detail.values),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun RandomnessStatus(viewModel: MainViewModel) {
    val context = LocalContext.current
    val sourceText = when {
        (viewModel.isRolling || viewModel.isBatchRolling) &&
            viewModel.hasApiKey && viewModel.useRandomOrg -> {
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
                text = if (entry.isBoolean) {
                    if (entry.total != 0.0) "true" else "false"
                } else {
                    formatNumber(entry.total)
                },
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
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
