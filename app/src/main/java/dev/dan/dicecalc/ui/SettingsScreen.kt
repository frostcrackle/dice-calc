package dev.dan.dicecalc.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import dev.dan.dicecalc.MainViewModel

private const val RANDOM_ORG_INFO =
    "Dice Calc is completely offline by default. Using a Random.org API key is completely " +
        "optional and adds latency to each roll. If no API key is provided, the app falls back " +
        "to its own SecureRandom generator.\n\n" +
        "If you provide a key, the app uses the INTERNET permission included in the APK to contact " +
        "api.random.org. Android grants that permission at install time; no network request is " +
        "made without a saved key. The key is stored encrypted on this device.\n\n" +
        "Random.org's free Developer keys are intended for light use and have daily request and " +
        "bit limits."

@Composable
fun SettingsScreen(viewModel: MainViewModel) {
    var showInfo by remember { mutableStateOf(false) }
    var showKey by remember { mutableStateOf(false) }
    var keyDraft by remember { mutableStateOf(viewModel.apiKey) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
            .padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text("Settings", style = MaterialTheme.typography.headlineLarge)

        Card {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Random.org", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Optional online randomness",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = { showInfo = true }) {
                        Icon(Icons.Default.Info, contentDescription = "About Random.org")
                    }
                }

                Text(
                    "Paste a personal Random.org API key to use physical entropy when the " +
                        "network is available. Leave it blank to stay fully offline.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                OutlinedTextField(
                    value = keyDraft,
                    onValueChange = { keyDraft = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("API key") },
                    placeholder = {
                        Text(
                            if (viewModel.hasApiKey) {
                                "Key saved — paste a new key to replace"
                            } else {
                                "Paste your Random.org key"
                            }
                        )
                    },
                    singleLine = true,
                    visualTransformation = if (showKey) {
                        VisualTransformation.None
                    } else {
                        PasswordVisualTransformation()
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    trailingIcon = {
                        TextButton(onClick = { showKey = !showKey }) {
                            Text(if (showKey) "Hide" else "Show")
                        }
                    }
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            viewModel.saveApiKey(keyDraft)
                            keyDraft = viewModel.apiKey
                        },
                        enabled = keyDraft.trim() != viewModel.apiKey
                    ) {
                        Text("Save key")
                    }
                    if (viewModel.hasApiKey) {
                        TextButton(
                            onClick = {
                                viewModel.clearApiKey()
                                keyDraft = ""
                            }
                        ) {
                            Text("Remove")
                        }
                    }
                }

                viewModel.settingsMessage?.let { message ->
                    Text(
                        text = message,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                Text(
                    "The key is stored encrypted on this device. No network request is made " +
                        "without a saved key.",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Card(
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
            )
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text("Randomness", style = MaterialTheme.typography.titleMedium)
                Text(
                    if (viewModel.hasApiKey) {
                        "Random.org when reachable; local SecureRandom fallback."
                    } else {
                        "Local SecureRandom. The app makes no network requests."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }

    if (showInfo) {
        AlertDialog(
            onDismissRequest = { showInfo = false },
            icon = { Icon(Icons.Default.Info, contentDescription = null) },
            title = { Text("About Random.org") },
            text = { Text(RANDOM_ORG_INFO) },
            confirmButton = {
                TextButton(onClick = { showInfo = false }) {
                    Text("Got it")
                }
            }
        )
    }
}
