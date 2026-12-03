package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ImageSearch
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import com.example.ui.theme.CameraAccent
import com.example.viewmodel.CameraClassifierUiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CameraClassifierScreen(
    state: CameraClassifierUiState,
    isOnline: Boolean,
    modelState: ModelState,
    onBack: () -> Unit,
    onRetryModel: () -> Unit,
    onPhotoSelected: (Uri) -> Unit,
    onAddOption: (String) -> Unit,
    onRemoveOption: (String) -> Unit,
    onRunAgain: () -> Unit
) {
    BackHandler(onBack = onBack)

    var newOptionText by remember { mutableStateOf("") }
    var photoPickerError by remember { mutableStateOf<String?>(null) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            DemoScreenScaffoldHeader(
                title = "Camera Classifier",
                subtitle = "Zero-shot photo classification • Live editable labels",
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
                                    .height(220.dp)
                                    .clip(MaterialTheme.shapes.medium)
                                    .background(MaterialTheme.colorScheme.surfaceContainer)
                            ) {
                                Image(
                                    bitmap = prepared.previewBitmap.asImageBitmap(),
                                    contentDescription = "Selected photo for classification",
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
                                    .height(150.dp)
                                    .clip(MaterialTheme.shapes.medium)
                                    .background(CameraAccent.copy(alpha = 0.08f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.ImageSearch,
                                        contentDescription = null,
                                        tint = CameraAccent,
                                        modifier = Modifier.size(38.dp)
                                    )
                                    Text(
                                        text = "Take or pick a photo to classify offline",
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
                    }
                }
            }

            // Editable options card
            item {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Classification Options (${state.options.size})",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "Add or remove labels live, then tap Run again.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = newOptionText,
                                onValueChange = { newOptionText = it },
                                placeholder = { Text("Add option (e.g. Headphones)") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                                keyboardActions = KeyboardActions(onDone = {
                                    if (newOptionText.isNotBlank()) {
                                        onAddOption(newOptionText)
                                        newOptionText = ""
                                    }
                                }),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("camera_add_option_input")
                            )
                            FilledTonalIconButton(
                                onClick = {
                                    if (newOptionText.isNotBlank()) {
                                        onAddOption(newOptionText)
                                        newOptionText = ""
                                    }
                                },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("camera_add_option_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Add,
                                    contentDescription = "Add classification option"
                                )
                            }
                        }

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            state.options.forEach { option ->
                                InputChip(
                                    selected = false,
                                    onClick = { onRemoveOption(option) },
                                    label = { Text(option) },
                                    trailingIcon = {
                                        Icon(
                                            imageVector = Icons.Filled.Close,
                                            contentDescription = "Remove $option",
                                            modifier = Modifier.size(16.dp)
                                        )
                                    },
                                    modifier = Modifier.testTag("camera_option_chip_$option")
                                )
                            }
                        }

                        Button(
                            onClick = onRunAgain,
                            enabled = state.image != null &&
                                state.options.size >= 2 &&
                                modelState is ModelState.Ready &&
                                !state.isRunning,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("camera_run_again_button")
                        ) {
                            if (state.isRunning) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Classifying photo…")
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

            val displayError = photoPickerError ?: state.error
            if (displayError != null) {
                item {
                    ErrorMessageBanner(message = displayError)
                }
            }

            if (state.results.isNotEmpty()) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Probabilities (Highest First)",
                            style = MaterialTheme.typography.titleMedium
                        )
                        state.inferenceMs?.let { ms ->
                            InferenceTimeBadge(inferenceMs = ms)
                        }
                    }
                }

                itemsIndexed(state.results, key = { _, item -> item.key }) { idx, item ->
                    val isTop = idx == 0
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = if (isTop) {
                            CameraAccent.copy(alpha = 0.09f)
                        } else {
                            MaterialTheme.colorScheme.surface
                        },
                        border = BorderStroke(
                            1.dp,
                            if (isTop) CameraAccent.copy(alpha = 0.45f)
                            else MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        ProbabilityBarRow(
                            label = if (isTop) "★  ${item.label}" else item.label,
                            probability = item.probability,
                            accentColor = CameraAccent,
                            isHighlighted = isTop,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }
}
