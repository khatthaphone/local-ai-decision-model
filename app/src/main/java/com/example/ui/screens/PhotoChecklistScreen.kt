package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ModelState
import com.example.ui.components.DemoScreenScaffoldHeader
import com.example.ui.components.ErrorMessageBanner
import com.example.ui.components.InferenceTimeBadge
import com.example.ui.components.ModelSetupCard
import com.example.ui.components.PhotoSourceButtons
import com.example.ui.components.ProbabilityBarRow
import com.example.ui.theme.ChecklistAccent
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.OfflineRed
import com.example.ui.theme.OnlineGreen
import com.example.viewmodel.ChecklistStatementUiState
import com.example.viewmodel.PhotoChecklistUiState
import java.util.Locale

@Composable
fun PhotoChecklistScreen(
    state: PhotoChecklistUiState,
    isOnline: Boolean,
    modelState: ModelState,
    onBack: () -> Unit,
    onRetryModel: () -> Unit,
    onPhotoSelected: (Uri) -> Unit,
    onAddStatement: (String) -> Unit,
    onUpdateStatement: (Long, String) -> Unit,
    onRemoveStatement: (Long) -> Unit,
    onRunChecklist: () -> Unit
) {
    BackHandler(onBack = onBack)

    var newStatementText by remember { mutableStateOf("") }
    var photoPickerError by remember { mutableStateOf<String?>(null) }
    var editingItem by remember { mutableStateOf<ChecklistStatementUiState?>(null) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            DemoScreenScaffoldHeader(
                title = "Photo Checklist",
                subtitle = "One BooleanQuestion per yes/no statement",
                isOnline = isOnline,
                modelState = modelState,
                onBack = onBack,
                onRetryModel = onRetryModel
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .navigationBarsPadding(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (modelState !is ModelState.Ready) {
                item {
                    ModelSetupCard(
                        modelState = modelState,
                        isOnline = isOnline,
                        onRetry = onRetryModel
                    )
                }
            }

            // Photo Card
            item {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        val prepared = state.image
                        if (prepared != null) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(210.dp)
                                    .clip(MaterialTheme.shapes.medium)
                                    .background(MaterialTheme.colorScheme.surfaceContainer)
                            ) {
                                Image(
                                    bitmap = prepared.previewBitmap.asImageBitmap(),
                                    contentDescription = "Photo to inspect with checklist",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = Color.Black.copy(alpha = 0.65f),
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .padding(10.dp)
                                ) {
                                    Text(
                                        text = "${prepared.width}×${prepared.height} RGB",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            color = Color.White
                                        ),
                                        modifier = Modifier.padding(
                                            horizontal = 10.dp,
                                            vertical = 4.dp
                                        )
                                    )
                                }
                            }
                        } else {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(145.dp)
                                    .clip(MaterialTheme.shapes.medium)
                                    .background(ChecklistAccent.copy(alpha = 0.08f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.FactCheck,
                                        contentDescription = null,
                                        tint = ChecklistAccent,
                                        modifier = Modifier.size(38.dp)
                                    )
                                    Text(
                                        text = "Take or pick a photo to run Yes/No checks",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        PhotoSourceButtons(
                            onPhotoReady = { uri ->
                                photoPickerError = null
                                onPhotoSelected(uri)
                            },
                            onError = { msg -> photoPickerError = msg },
                            enabled = !state.isRunning
                        )

                        Button(
                            onClick = onRunChecklist,
                            enabled = state.image != null &&
                                state.items.isNotEmpty() &&
                                modelState is ModelState.Ready &&
                                !state.isRunning,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("checklist_run_button")
                        ) {
                            if (state.isRunning) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Evaluating checklist…")
                            } else {
                                Icon(
                                    imageVector = Icons.Filled.Refresh,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(stringResource(R.string.action_run_again))
                            }
                        }
                    }
                }
            }

            // Add statement input
            item {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Yes / No Statements (${state.items.size})",
                                style = MaterialTheme.typography.titleMedium
                            )
                            state.totalInferenceMs?.let { ms ->
                                InferenceTimeBadge(inferenceMs = ms, prefix = "Total")
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = newStatementText,
                                onValueChange = { newStatementText = it },
                                placeholder = { Text("Add yes/no statement…") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                                keyboardActions = KeyboardActions(onDone = {
                                    if (newStatementText.isNotBlank()) {
                                        onAddStatement(newStatementText)
                                        newStatementText = ""
                                    }
                                }),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("checklist_add_input")
                            )
                            FilledTonalIconButton(
                                onClick = {
                                    if (newStatementText.isNotBlank()) {
                                        onAddStatement(newStatementText)
                                        newStatementText = ""
                                    }
                                },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("checklist_add_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Add,
                                    contentDescription = "Add checklist statement"
                                )
                            }
                        }
                    }
                }
            }

            val displayError = photoPickerError ?: state.error
            if (displayError != null) {
                item {
                    ErrorMessageBanner(message = displayError)
                }
            }

            items(state.items, key = { it.id }) { item ->
                ChecklistStatementCard(
                    item = item,
                    onEdit = { editingItem = item },
                    onDelete = { onRemoveStatement(item.id) }
                )
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }

    editingItem?.let { target ->
        var text by remember(target.id) { mutableStateOf(target.statement) }
        AlertDialog(
            onDismissRequest = { editingItem = null },
            title = { Text("Edit statement") },
            text = {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    singleLine = false,
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (text.isNotBlank()) {
                            onUpdateStatement(target.id, text.trim())
                            editingItem = null
                        }
                    },
                    enabled = text.isNotBlank()
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { editingItem = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun ChecklistStatementCard(
    item: ChecklistStatementUiState,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val isYes = item.isYes
    val probYes = item.yesProbability
    val statusAccent = when (isYes) {
        true -> OnlineGreen
        false -> OfflineRed
        null -> ChecklistAccent
    }

    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            1.dp,
            if (isYes != null) statusAccent.copy(alpha = 0.4f)
            else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("checklist_item_${item.id}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = item.statement,
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.weight(1f)
                )

                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (isYes != null) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = statusAccent.copy(alpha = 0.15f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = if (isYes) Icons.Filled.CheckCircle else Icons.Filled.Cancel,
                                    contentDescription = if (isYes) "Yes" else "No",
                                    tint = statusAccent,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = if (isYes) "YES" else "NO",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        color = statusAccent
                                    )
                                )
                            }
                        }
                    }

                    IconButton(
                        onClick = onEdit,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Edit,
                            contentDescription = "Edit statement",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.DeleteOutline,
                            contentDescription = "Delete statement",
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            if (probYes != null) {
                ProbabilityBarRow(
                    label = String.format(Locale.US, "Yes probability (%.1f%% yes)", probYes * 100f),
                    probability = probYes,
                    accentColor = statusAccent,
                    isHighlighted = isYes == true
                )
                item.inferenceMs?.let { ms ->
                    InferenceTimeBadge(inferenceMs = ms, prefix = "Check")
                }
            }
        }
    }
}
