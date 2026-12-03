package io.github.frostcrackle.dicecalc.ui

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import io.github.frostcrackle.dicecalc.MainViewModel
import io.github.frostcrackle.dicecalc.data.AppPalette
import io.github.frostcrackle.dicecalc.data.ThemeMode

private const val RANDOM_ORG_INFO =
    "Dice Calc is completely offline by default. Using a Random.org API key is completely " +
        "optional and adds latency to each roll. If no API key is provided, or if Random.org is " +
        "switched off, the app uses its own SecureRandom generator.\n\n" +
        "If you provide a key and leave Random.org on, the app uses the INTERNET permission " +
        "included in the APK to contact api.random.org. Android grants that permission at " +
        "install time; no network request is made while Random.org is off. The key is stored " +
        "encrypted on this device and is kept when you turn Random.org off.\n\n" +
        "On GrapheneOS the Network permission can be switched off in App info → Permissions. " +
        "Dice Calc checks it before an online roll and offers a shortcut to App info. Stock " +
        "Android has no per-app INTERNET toggle; there, only a network failure can be detected.\n\n" +
        "Random.org's free Developer keys are intended for light use and have daily request and " +
        "bit limits."

@Composable
fun SettingsScreen(viewModel: MainViewModel) {
    var showInfo by remember { mutableStateOf(false) }
    var showKey by remember { mutableStateOf(false) }
    var keyDraft by remember { mutableStateOf(viewModel.apiKey) }
    var paletteMenuExpanded by remember { mutableStateOf(false) }
    val context = LocalContext.current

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
        Text("Settings", style = MaterialTheme.typography.headlineLarge)

        Card {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Appearance", style = MaterialTheme.typography.titleMedium)
                Text(
                    "Theme mode",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ThemeMode.entries.forEach { mode ->
                        FilterChip(
                            selected = viewModel.themeMode == mode,
                            onClick = { viewModel.updateThemeMode(mode) },
                            label = { Text(mode.label()) }
                        )
                    }
                }
                Text(
                    "Color palette",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Box {
                    OutlinedButton(
                        onClick = { paletteMenuExpanded = true },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(
                            modifier = Modifier
                                .size(20.dp)
                                .background(palettePreview(viewModel.palette), CircleShape)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            viewModel.palette.label(),
                            modifier = Modifier.weight(1f),
                            textAlign = TextAlign.Start
                        )
                        Text("▾")
                    }
                    DropdownMenu(
                        expanded = paletteMenuExpanded,
                        onDismissRequest = { paletteMenuExpanded = false }
                    ) {
                        AppPalette.entries.forEach { palette ->
                            val available = palette != AppPalette.MATERIAL_YOU ||
                                Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
                            DropdownMenuItem(
                                text = {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Box(
                                            modifier = Modifier
                                                .size(20.dp)
                                                .background(palettePreview(palette), CircleShape)
                                        )
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Column {
                                            Text(palette.label())
                                            if (!available) {
                                                Text(
                                                    "Needs Android 12 or newer",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                    }
                                },
                                onClick = {
                                    if (available) {
                                        viewModel.updatePalette(palette)
                                        paletteMenuExpanded = false
                                    }
                                },
                                enabled = available
                            )
                        }
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "OLED black background",
                            style = MaterialTheme.typography.bodyLarge
                        )
                        Text(
                            "Pure void. Only the background changes; accent and button colors stay the same.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = viewModel.oledBlack,
                        onCheckedChange = viewModel::updateOledBlack
                    )
                }
            }
        }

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
                        "network is available. Leave it blank — or turn Random.org off below — " +
                        "to use local randomness.",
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

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "Use Random.org",
                            style = MaterialTheme.typography.titleSmall
                        )
                        Text(
                            if (viewModel.hasApiKey) {
                                "Keep the key saved, but use local randomness instead."
                            } else {
                                "Save a key first; this is off until then."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = viewModel.useRandomOrg && viewModel.hasApiKey,
                        onCheckedChange = viewModel::updateUseRandomOrg,
                        enabled = viewModel.hasApiKey
                    )
                }

                Text(
                    "The key is stored encrypted on this device. No network request is made " +
                        "while Random.org is off.",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (viewModel.hasApiKey && viewModel.useRandomOrg && !viewModel.networkPermissionGranted) {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.errorContainer
                )
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        "Network access is off",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onErrorContainer
                    )
                    Text(
                        "Dice Calc can't reach Random.org until you allow network access. " +
                            "On GrapheneOS, open App info → Permissions → Network.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onErrorContainer
                    )
                    Button(onClick = { openAppInfo(context) }) {
                        Text("Open app info")
                    }
                }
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
                    when {
                        !viewModel.hasApiKey -> {
                            "Local SecureRandom. The app makes no network requests."
                        }
                        !viewModel.useRandomOrg -> {
                            "Local SecureRandom. The key is saved, but Random.org is off."
                        }
                        else -> {
                            "Random.org when reachable; local SecureRandom fallback."
                        }
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Text("About", style = MaterialTheme.typography.titleMedium)

        Card {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text("Dice Calc", style = MaterialTheme.typography.titleLarge)
                Text(
                    "Roll standard or customized dice. Works offline.",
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

    if (viewModel.networkPermissionPrompt) {
        AlertDialog(
            onDismissRequest = viewModel::dismissNetworkPermissionPrompt,
            title = { Text("Network access is off") },
            text = {
                Text(
                    "Dice Calc can't reach Random.org until you allow network access. " +
                        "On GrapheneOS, open App info → Permissions → Network. " +
                        "The key stays saved; rolls use local randomness meanwhile."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.dismissNetworkPermissionPrompt()
                        openAppInfo(context)
                    }
                ) {
                    Text("Open app info")
                }
            },
            dismissButton = {
                TextButton(onClick = viewModel::dismissNetworkPermissionPrompt) {
                    Text("Not now")
                }
            }
        )
    }
}

private fun ThemeMode.label(): String = when (this) {
    ThemeMode.SYSTEM -> "System"
    ThemeMode.LIGHT -> "Light"
    ThemeMode.DARK -> "Dark"
}

private fun AppPalette.label(): String = when (this) {
    AppPalette.MINT -> "Mint"
    AppPalette.OCEAN -> "Ocean"
    AppPalette.EMBER -> "Ember"
    AppPalette.GRAPE -> "Grape"
    AppPalette.SLATE -> "Slate"
    AppPalette.MATERIAL_YOU -> "Material You"
}

private fun palettePreview(palette: AppPalette): Color = when (palette) {
    AppPalette.MINT -> Color(0xFF006C4C)
    AppPalette.OCEAN -> Color(0xFF0061A4)
    AppPalette.EMBER -> Color(0xFF8F4C00)
    AppPalette.GRAPE -> Color(0xFF6750A4)
    AppPalette.SLATE -> Color(0xFF4F616E)
    AppPalette.MATERIAL_YOU -> Color(0xFF7D5260)
}
