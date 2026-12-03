package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.DemoCatalog
import com.example.data.ModelState
import com.example.ui.components.DemoScreenScaffoldHeader
import com.example.ui.components.ErrorMessageBanner
import com.example.ui.components.InferenceTimeBadge
import com.example.ui.components.ModelSetupCard
import com.example.ui.components.ProbabilityBarRow
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.ReviewAccent
import com.example.viewmodel.ReviewItemUiState
import com.example.viewmodel.ReviewStarsUiState
import java.util.Locale

@Composable
fun ReviewStarsScreen(
    state: ReviewStarsUiState,
    isOnline: Boolean,
    modelState: ModelState,
    onBack: () -> Unit,
    onRetryModel: () -> Unit,
    onAddReview: (String) -> Unit,
    onUpdateReview: (Long, String) -> Unit,
    onDeleteReview: (Long) -> Unit,
    onRunSingle: (Long) -> Unit,
    onRunAll: () -> Unit
) {
    BackHandler(onBack = onBack)

    var showAddDialog by remember { mutableStateOf(false) }
    var editingReview by remember { mutableStateOf<ReviewItemUiState?>(null) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            DemoScreenScaffoldHeader(
                title = "Review Stars",
                subtitle = "ScoreQuestion with 5-level rubric (terrible → excellent)",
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

            // Action bar card
            item {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = onRunAll,
                                enabled = modelState is ModelState.Ready &&
                                    !state.isRunningAll &&
                                    state.reviews.isNotEmpty(),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("reviews_run_all_button")
                            ) {
                                if (state.isRunningAll) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp,
                                        color = MaterialTheme.colorScheme.onPrimary
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Scoring all…")
                                } else {
                                    Icon(
                                        imageVector = Icons.Filled.PlayArrow,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Run all (${state.reviews.size})")
                                }
                            }

                            OutlinedButton(
                                onClick = { showAddDialog = true },
                                modifier = Modifier.testTag("reviews_add_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Add,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Add")
                            }
                        }

                        state.lastBatchMs?.let { totalMs ->
                            InferenceTimeBadge(
                                inferenceMs = totalMs,
                                prefix = "Total run"
                            )
                        }
                    }
                }
            }

            if (state.error != null) {
                item {
                    ErrorMessageBanner(message = state.error)
                }
            }

            items(state.reviews, key = { it.id }) { item ->
                ReviewCard(
                    item = item,
                    canRun = modelState is ModelState.Ready && !state.isRunningAll && !item.isRunning,
                    onEdit = { editingReview = item },
                    onDelete = { onDeleteReview(item.id) },
                    onRunAgain = { onRunSingle(item.id) }
                )
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }

    if (showAddDialog) {
        ReviewEditDialog(
            title = "Add review",
            initialText = "",
            confirmLabel = "Add",
            onDismiss = { showAddDialog = false },
            onConfirm = { text ->
                onAddReview(text)
                showAddDialog = false
            }
        )
    }

    editingReview?.let { target ->
        ReviewEditDialog(
            title = "Edit review",
            initialText = target.text,
            confirmLabel = "Save",
            onDismiss = { editingReview = null },
            onConfirm = { updated ->
                onUpdateReview(target.id, updated)
                editingReview = null
            }
        )
    }
}

@Composable
private fun ReviewCard(
    item: ReviewItemUiState,
    canRun: Boolean,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onRunAgain: () -> Unit
) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("review_card_${item.id}")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "“${item.text}”",
                style = MaterialTheme.typography.bodyLarge
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    IconButton(
                        onClick = onEdit,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("edit_review_${item.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Edit,
                            contentDescription = "Edit review",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("delete_review_${item.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.DeleteOutline,
                            contentDescription = "Delete review",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }

                FilledTonalButton(
                    onClick = onRunAgain,
                    enabled = canRun,
                    modifier = Modifier.testTag("run_review_${item.id}")
                ) {
                    if (item.isRunning) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Scoring…")
                    } else {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Run again")
                    }
                }
            }

            if (item.error != null) {
                ErrorMessageBanner(message = item.error)
            }

            if (item.recommendedStars != null && item.rawScore != null) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        for (star in 1..5) {
                            Icon(
                                imageVector = if (star <= item.recommendedStars) {
                                    Icons.Filled.Star
                                } else {
                                    Icons.Outlined.StarBorder
                                },
                                contentDescription = null,
                                tint = if (star <= item.recommendedStars) {
                                    ReviewAccent
                                } else {
                                    MaterialTheme.colorScheme.outline
                                },
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "${item.recommendedStars}/5",
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = ReviewAccent.copy(alpha = 0.14f)
                        ) {
                            Text(
                                text = String.format(Locale.US, "raw %.3f", item.rawScore),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    color = ReviewAccent
                                ),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                        item.inferenceMs?.let { ms ->
                            InferenceTimeBadge(inferenceMs = ms, prefix = "")
                        }
                    }
                }

                // Overall score bar
                ProbabilityBarRow(
                    label = "Expected Rubric Score",
                    probability = item.normalizedScore ?: 0f,
                    accentColor = ReviewAccent,
                    isHighlighted = true
                )

                // Per-level rubric probabilities
                if (item.levelProbabilities.isNotEmpty()) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(top = 4.dp)
                    ) {
                        item.levelProbabilities.forEachIndexed { idx, prob ->
                            val label = DemoCatalog.reviewRubricLabels.getOrElse(idx) {
                                "Level ${idx + 1}"
                            }
                            ProbabilityBarRow(
                                label = "${idx + 1}★ $label",
                                probability = prob,
                                accentColor = rubricColor(idx)
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun rubricColor(index: Int): Color = when (index) {
    0 -> Color(0xFFDC2626)
    1 -> Color(0xFFEA580C)
    2 -> Color(0xFFD97706)
    3 -> Color(0xFF0284C7)
    else -> Color(0xFF059669)
}

@Composable
private fun ReviewEditDialog(
    title: String,
    initialText: String,
    confirmLabel: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var text by remember(initialText) { mutableStateOf(initialText) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                placeholder = { Text("Write a customer review…") },
                minLines = 3,
                maxLines = 6,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("review_dialog_input")
            )
        },
        confirmButton = {
            Button(
                onClick = { if (text.isNotBlank()) onConfirm(text.trim()) },
                enabled = text.isNotBlank(),
                modifier = Modifier.testTag("review_dialog_confirm")
            ) {
                Text(confirmLabel)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
