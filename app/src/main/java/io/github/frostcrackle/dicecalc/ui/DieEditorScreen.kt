package io.github.frostcrackle.dicecalc.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import io.github.frostcrackle.dicecalc.data.CustomDie
import io.github.frostcrackle.dicecalc.data.DieFace

private data class FaceDraft(
    val value: String,
    val weight: String
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DieEditorScreen(
    initial: CustomDie,
    onDismiss: () -> Unit,
    onSave: (CustomDie) -> String?
) {
    var name by rememberSaveable(initial.id) { mutableStateOf(initial.name) }
    var drafts by remember(initial.id) {
        mutableStateOf(initial.faces.map { FaceDraft(it.value.toString(), it.weight.toString()) })
    }
    var error by remember(initial.id) { mutableStateOf<String?>(null) }
    var nameError by remember(initial.id) { mutableStateOf<String?>(null) }

    fun attemptSave(): String? {
        val trimmedName = name.trim()
        if (trimmedName.isEmpty()) return "Name required"
        if (drafts.isEmpty()) return "Add at least one face."
        val faces = mutableListOf<DieFace>()
        drafts.forEachIndexed { index, draft ->
            val value = draft.value.trim().toIntOrNull()
                ?: return "Face ${index + 1} needs a whole-number value."
            val weight = draft.weight.trim().toIntOrNull()
                ?: return "Face ${index + 1} needs a whole-number weight."
            if (weight < 1) return "Face ${index + 1} needs a weight of at least 1."
            faces.add(DieFace(value, weight))
        }
        return onSave(initial.copy(name = trimmedName, faces = faces))
    }

    BackHandler(onBack = onDismiss)

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(if (initial.name.isBlank()) "New die" else "Edit die")
                },
                navigationIcon = {
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    TextButton(
                        onClick = {
                            val problem = attemptSave()
                            if (problem == "Name required") {
                                nameError = "Name required"
                                error = null
                            } else {
                                nameError = null
                                error = problem
                            }
                        }
                    ) {
                        Text("Save")
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    nameError?.let { message ->
                        Text(
                            text = message,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                    OutlinedTextField(
                        value = name,
                        onValueChange = {
                            name = it
                            if (nameError != null && it.isNotBlank()) {
                                nameError = null
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Name") },
                        supportingText = { Text("Use it in an expression as 2{Name}.") },
                        singleLine = true,
                        isError = nameError != null
                    )
                }
            }

            item {
                Text(
                    text = "Faces",
                    style = MaterialTheme.typography.titleMedium
                )
            }

            itemsIndexed(drafts) { index, draft ->
                FaceRow(
                    index = index,
                    draft = draft,
                    canDelete = drafts.size > 1,
                    onChange = { changed ->
                        drafts = drafts.toMutableList().also { it[index] = changed }
                    },
                    onDelete = {
                        drafts = drafts.filterIndexed { i, _ -> i != index }
                    }
                )
            }

            item {
                OutlinedButton(
                    onClick = {
                        if (drafts.size < 1000) {
                            drafts = drafts + FaceDraft("", "1")
                        }
                    }
                ) {
                    Icon(Icons.Default.Add, contentDescription = null)
                    Text("Add face")
                }
            }

            item {
                val totalWeight = drafts.sumOf {
                    it.weight.trim().toIntOrNull()?.takeIf { weight -> weight > 0 } ?: 0
                }
                Text(
                    text = "${drafts.size} faces · total weight $totalWeight",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            item {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                    )
                ) {
                    Text(
                        text = "Weight is relative. A face with weight 3 is three times as likely as weight 1. Values can be negative.",
                        modifier = Modifier.padding(16.dp),
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }

            error?.let { message ->
                item {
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
            }
        }
    }
}

@Composable
private fun FaceRow(
    index: Int,
    draft: FaceDraft,
    canDelete: Boolean,
    onChange: (FaceDraft) -> Unit,
    onDelete: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        OutlinedTextField(
            value = draft.value,
            onValueChange = { onChange(draft.copy(value = it)) },
            modifier = Modifier.weight(1f),
            label = { Text("Value") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text)
        )
        OutlinedTextField(
            value = draft.weight,
            onValueChange = { onChange(draft.copy(weight = it)) },
            modifier = Modifier.width(104.dp),
            label = { Text("Weight") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
        )
        IconButton(
            onClick = onDelete,
            enabled = canDelete
        ) {
            Icon(Icons.Default.Delete, contentDescription = "Remove face ${index + 1}")
        }
    }
}
