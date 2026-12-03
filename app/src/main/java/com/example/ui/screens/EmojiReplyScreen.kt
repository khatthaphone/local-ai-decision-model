package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.DemoCatalog
import com.example.data.ModelState
import com.example.ui.components.DemoScreenScaffoldHeader
import com.example.ui.components.ErrorMessageBanner
import com.example.ui.components.InferenceTimeBadge
import com.example.ui.components.ModelSetupCard
import com.example.ui.components.ProbabilityBarRow
import com.example.ui.theme.EmojiAccent
import com.example.viewmodel.EmojiReplyUiState
import kotlinx.coroutines.launch

@Composable
fun EmojiReplyScreen(
    state: EmojiReplyUiState,
    isOnline: Boolean,
    modelState: ModelState,
    onBack: () -> Unit,
    onRetryModel: () -> Unit,
    onMessageChange: (String) -> Unit,
    onSelectSample: (String) -> Unit,
    onRun: () -> Unit
) {
    BackHandler(onBack = onBack)

    val clipboardManager = LocalClipboardManager.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            DemoScreenScaffoldHeader(
                title = "Emoji Reply",
                subtitle = "ChoiceQuestion across 40 reply emojis • Top 10",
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
                        Text(
                            text = "Received message",
                            style = MaterialTheme.typography.titleMedium
                        )
                        OutlinedTextField(
                            value = state.message,
                            onValueChange = onMessageChange,
                            placeholder = { Text("Type a message someone sent you…") },
                            minLines = 2,
                            maxLines = 4,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                            keyboardActions = KeyboardActions(onDone = { onRun() }),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("emoji_message_input")
                        )

                        Button(
                            onClick = onRun,
                            enabled = modelState is ModelState.Ready && !state.isRunning,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("emoji_run_button")
                        ) {
                            if (state.isRunning) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Evaluating 40 emojis…")
                            } else {
                                Icon(
                                    imageVector = Icons.Filled.AutoAwesome,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Find Top 10 Emoji Replies")
                            }
                        }

                        Text(
                            text = "Try a sample message",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            DemoCatalog.sampleMessages.forEachIndexed { idx, sample ->
                                Surface(
                                    onClick = { onSelectSample(sample) },
                                    shape = MaterialTheme.shapes.medium,
                                    color = MaterialTheme.colorScheme.surfaceContainer,
                                    border = BorderStroke(
                                        1.dp,
                                        MaterialTheme.colorScheme.outlineVariant
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("emoji_sample_$idx")
                                ) {
                                    Text(
                                        text = "“$sample”",
                                        style = MaterialTheme.typography.bodyMedium,
                                        modifier = Modifier.padding(
                                            horizontal = 12.dp,
                                            vertical = 10.dp
                                        ),
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (state.error != null) {
                item {
                    ErrorMessageBanner(message = state.error)
                }
            }

            if (state.topResults.isNotEmpty()) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Top 10 Emoji Replies",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = "Tap any row to copy the emoji",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        state.inferenceMs?.let { ms ->
                            InferenceTimeBadge(inferenceMs = ms)
                        }
                    }
                }

                itemsIndexed(state.topResults, key = { _, item -> item.option.key }) { idx, item ->
                    val isTop = idx == 0
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = if (isTop) {
                            EmojiAccent.copy(alpha = 0.09f)
                        } else {
                            MaterialTheme.colorScheme.surface
                        },
                        border = BorderStroke(
                            1.dp,
                            if (isTop) EmojiAccent.copy(alpha = 0.45f)
                            else MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                clipboardManager.setText(AnnotatedString(item.option.emoji))
                                scope.launch {
                                    snackbarHostState.showSnackbar(
                                        "Copied ${item.option.emoji} (${item.option.key.replace('_', ' ')})"
                                    )
                                }
                            }
                            .testTag("emoji_result_${item.option.key}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                modifier = Modifier.size(48.dp)
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Text(
                                        text = item.option.emoji,
                                        fontSize = 24.sp
                                    )
                                }
                            }

                            ProbabilityBarRow(
                                label = "#${idx + 1}  ${item.option.key.replace('_', ' ')}",
                                sublabel = item.option.description,
                                probability = item.probability,
                                accentColor = EmojiAccent,
                                isHighlighted = isTop,
                                modifier = Modifier.weight(1f)
                            )

                            Icon(
                                imageVector = Icons.Filled.ContentCopy,
                                contentDescription = "Copy ${item.option.emoji}",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }
}
