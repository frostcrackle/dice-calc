package dev.dan.dicecalc.ui

import android.text.format.DateUtils
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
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
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Dice Calc", style = MaterialTheme.typography.headlineLarge)
        Text(
            "Standard dice, custom faces, and weighted probabilities.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        CalculatorDisplay(viewModel)
        CompareRow(viewModel)
        CalculatorKeypad(viewModel)

        Button(
            onClick = {
                viewModel.roll()
                focusManager.clearFocus()
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
            enabled = !viewModel.isRolling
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

        if (viewModel.isRolling || viewModel.result != null) {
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
            modifier = Modifier.padding(20.dp),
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
                        modifier = Modifier.align(Alignment.CenterEnd),
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                    )
                }
                BasicTextField(
                    value = viewModel.expression,
                    onValueChange = viewModel::updateExpression,
                    modifier = Modifier.fillMaxWidth(),
                    textStyle = MaterialTheme.typography.headlineSmall.copy(
                        textAlign = TextAlign.End,
                        color = MaterialTheme.colorScheme.onSurface
                    ),
                    singleLine = true,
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
                result.isBoolean -> "= ${if (result.total != 0L) "true" else "false"}"
                else -> "= ${result.total}"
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
private fun CompareRow(viewModel: MainViewModel) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(">", ">=", "<", "<=").forEach { token ->
            KeyButton(
                label = token,
                kind = KeyKind.COMPARE,
                modifier = Modifier.weight(1f),
                height = 42.dp
            ) {
                insertToken(viewModel, token)
            }
        }
    }
}

@Composable
private fun CalculatorKeypad(viewModel: MainViewModel) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        keys.forEach { key ->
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

@Composable
private fun KeyButton(
    label: String,
    kind: KeyKind,
    modifier: Modifier = Modifier,
    height: Dp = 52.dp,
    onClick: () -> Unit
) {
    val background = when (kind) {
        KeyKind.NUMBER -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
        KeyKind.DICE -> MaterialTheme.colorScheme.secondaryContainer
        KeyKind.OPERATOR -> MaterialTheme.colorScheme.tertiaryContainer
        KeyKind.ACTION -> MaterialTheme.colorScheme.errorContainer
        KeyKind.COMPARE -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
    }
    val content = when (kind) {
        KeyKind.NUMBER -> MaterialTheme.colorScheme.onSurfaceVariant
        KeyKind.DICE -> MaterialTheme.colorScheme.onSecondaryContainer
        KeyKind.OPERATOR -> MaterialTheme.colorScheme.onTertiaryContainer
        KeyKind.ACTION -> MaterialTheme.colorScheme.onErrorContainer
        KeyKind.COMPARE -> MaterialTheme.colorScheme.onSurfaceVariant
    }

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
            style = if (height < 48.dp) {
                MaterialTheme.typography.titleMedium
            } else {
                MaterialTheme.typography.titleLarge
            },
            fontWeight = FontWeight.Medium,
            color = content
        )
    }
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
    val isDice = token.startsWith("d")
    val isDigit = token.length == 1 && token[0].isDigit()
    val last = trimmed.lastOrNull()
    val afterOperator = last == null ||
        last in setOf('+', '-', '*', '/', '^', '(', '<', '>', '=', '!', ',')

    val prefix = when {
        current.isEmpty() -> ""
        isDice && !afterOperator -> "+"
        token == "(" -> if (afterOperator) "" else "*("
        token == ")" -> ""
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
                    if (entry.total != 0L) "true" else "false"
                } else {
                    entry.total.toString()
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
