package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.Air
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.ModelState
import com.example.ui.components.DemoScreenScaffoldHeader
import com.example.ui.components.ErrorMessageBanner
import com.example.ui.components.InferenceTimeBadge
import com.example.ui.components.ModelSetupCard
import com.example.ui.components.ProbabilityBarRow
import com.example.ui.components.WarningBanner
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.OfflineRed
import com.example.ui.theme.OnlineGreen
import com.example.ui.theme.VoiceAccent
import com.example.ui.theme.WarningAmber
import com.example.viewmodel.SmartHomeRoomState
import com.example.viewmodel.SmartHomeVoiceUiState
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SmartHomeVoiceScreen(
    state: SmartHomeVoiceUiState,
    isOnline: Boolean,
    modelState: ModelState,
    onBack: () -> Unit,
    onRetryModel: () -> Unit,
    onListeningChange: (Boolean) -> Unit,
    onVoiceError: (String?) -> Unit,
    onSubmitCommand: (String) -> Unit,
    onConfirmUnlock: () -> Unit,
    onCancelUnlock: () -> Unit
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    var typedCommand by remember { mutableStateOf("") }

    val isOnDeviceSttAvailable = remember(context) {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            SpeechRecognizer.isOnDeviceRecognitionAvailable(context)
    }

    var speechRecognizer by remember { mutableStateOf<SpeechRecognizer?>(null) }

    DisposableEffect(Unit) {
        onDispose {
            try {
                speechRecognizer?.destroy()
            } catch (_: Throwable) {
            }
            speechRecognizer = null
        }
    }

    fun startOnDeviceListening() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
            !SpeechRecognizer.isOnDeviceRecognitionAvailable(context)
        ) {
            onVoiceError(
                "On-device speech recognition is unavailable on this Android version or device. Type a command below instead."
            )
            return
        }
        try {
            speechRecognizer?.destroy()
            val recognizer = SpeechRecognizer.createOnDeviceSpeechRecognizer(context)
            speechRecognizer = recognizer
            recognizer.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {
                    onListeningChange(true)
                }

                override fun onBeginningOfSpeech() = Unit
                override fun onRmsChanged(rmsdB: Float) = Unit
                override fun onBufferReceived(buffer: ByteArray?) = Unit
                override fun onEndOfSpeech() {
                    onListeningChange(false)
                }

                override fun onError(error: Int) {
                    onListeningChange(false)
                    val msg = when (error) {
                        SpeechRecognizer.ERROR_NO_MATCH -> "Didn't catch that — try speaking again or type a command."
                        SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "No speech heard — tap the mic and try again."
                        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Microphone permission is required for voice input."
                        SpeechRecognizer.ERROR_LANGUAGE_NOT_SUPPORTED,
                        SpeechRecognizer.ERROR_LANGUAGE_UNAVAILABLE ->
                            "On-device speech language pack is not installed. Type your command below instead."
                        else -> "On-device speech recognizer error ($error). You can type a command below."
                    }
                    onVoiceError(msg)
                }

                override fun onResults(results: Bundle?) {
                    onListeningChange(false)
                    val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    val best = matches?.firstOrNull()?.trim()
                    if (!best.isNullOrEmpty()) {
                        onSubmitCommand(best)
                    } else {
                        onVoiceError("No speech recognized. Please try again.")
                    }
                }

                override fun onPartialResults(partialResults: Bundle?) = Unit
                override fun onEvent(eventType: Int, params: Bundle?) = Unit
            })

            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(
                    RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                    RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
                )
                putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
            }
            onListeningChange(true)
            recognizer.startListening(intent)
        } catch (e: Throwable) {
            onListeningChange(false)
            onVoiceError(
                "Could not start on-device speech recognizer (${e.message ?: "unavailable"}). Type a command below instead."
            )
        }
    }

    fun stopOnDeviceListening() {
        try {
            speechRecognizer?.stopListening()
        } catch (_: Throwable) {
        }
        onListeningChange(false)
    }

    val recordAudioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            startOnDeviceListening()
        } else {
            onVoiceError("Microphone permission denied. You can still type smart home commands below.")
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            DemoScreenScaffoldHeader(
                title = "Smart Home Voice",
                subtitle = "On-device STT + ChoiceQuestion • 50% safety threshold",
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

            // Simulated Room Dashboard
            item {
                SimulatedRoomCard(room = state.room)
            }

            // Unlock Confirmation Guardrail Card
            if (state.pendingUnlockConfirm) {
                item {
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = OfflineRed.copy(alpha = 0.12f),
                        border = BorderStroke(1.5.dp, OfflineRed.copy(alpha = 0.55f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("unlock_confirm_card")
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Security,
                                    contentDescription = "Unlock confirmation required",
                                    tint = OfflineRed
                                )
                                Text(
                                    text = "Confirm Front Door Unlock",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Text(
                                text = "Unlocking the door is a security-sensitive action. Tap Confirm Unlock to proceed.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Button(
                                    onClick = onConfirmUnlock,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = OfflineRed,
                                        contentColor = Color.White
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("confirm_unlock_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.LockOpen,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Confirm Unlock")
                                }
                                OutlinedButton(
                                    onClick = onCancelUnlock,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("cancel_unlock_button")
                                ) {
                                    Text("Keep Locked")
                                }
                            }
                        }
                    }
                }
            }

            // Mic + Typing Control Card
            item {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        if (isOnDeviceSttAvailable) {
                            Button(
                                onClick = {
                                    if (state.isListening) {
                                        stopOnDeviceListening()
                                    } else {
                                        val hasPermission = ContextCompat.checkSelfPermission(
                                            context,
                                            Manifest.permission.RECORD_AUDIO
                                        ) == PackageManager.PERMISSION_GRANTED
                                        if (hasPermission) {
                                            startOnDeviceListening()
                                        } else {
                                            recordAudioPermissionLauncher.launch(
                                                Manifest.permission.RECORD_AUDIO
                                            )
                                        }
                                    }
                                },
                                enabled = modelState is ModelState.Ready && !state.isRunning,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (state.isListening) OfflineRed else VoiceAccent,
                                    contentColor = Color.White
                                ),
                                contentPadding = PaddingValues(vertical = 14.dp, horizontal = 24.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("voice_mic_button")
                            ) {
                                Icon(
                                    imageVector = if (state.isListening) {
                                        Icons.Filled.Stop
                                    } else {
                                        Icons.Filled.Mic
                                    },
                                    contentDescription = if (state.isListening) {
                                        "Stop listening"
                                    } else {
                                        "Start voice command"
                                    },
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = if (state.isListening) {
                                        "Listening on-device… Tap to stop"
                                    } else {
                                        "Tap to Speak (On-Device STT)"
                                    },
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        color = Color.White,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                )
                            }
                        } else {
                            Surface(
                                shape = MaterialTheme.shapes.medium,
                                color = WarningAmber.copy(alpha = 0.13f),
                                border = BorderStroke(1.dp, WarningAmber.copy(alpha = 0.4f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.MicOff,
                                        contentDescription = "On-device speech unavailable",
                                        tint = WarningAmber
                                    )
                                    Text(
                                        text = "On-device SpeechRecognizer is unavailable on this device (requires Android 12+ with an offline speech pack). Type a command below to test the exact same offline Decision Maker router.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }

                        // Type fallback / direct input
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = typedCommand,
                                onValueChange = { typedCommand = it },
                                placeholder = { Text("Or type a command (e.g. “It's hot in here”)") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                                keyboardActions = KeyboardActions(onSend = {
                                    if (typedCommand.isNotBlank()) {
                                        onSubmitCommand(typedCommand)
                                        typedCommand = ""
                                    }
                                }),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("voice_command_input")
                            )
                            FilledTonalIconButton(
                                onClick = {
                                    if (typedCommand.isNotBlank()) {
                                        onSubmitCommand(typedCommand)
                                        typedCommand = ""
                                    }
                                },
                                enabled = modelState is ModelState.Ready &&
                                    !state.isRunning &&
                                    typedCommand.isNotBlank(),
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("voice_send_button")
                            ) {
                                if (state.isRunning) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.Send,
                                        contentDescription = "Run smart home command"
                                    )
                                }
                            }
                        }

                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            listOf(
                                "Turn on the lights",
                                "Start the fan",
                                "It's too hot in here",
                                "Unlock the front door",
                                "What's the weather?"
                            ).forEach { phrase ->
                                AssistChip(
                                    onClick = { onSubmitCommand(phrase) },
                                    enabled = modelState is ModelState.Ready && !state.isRunning,
                                    label = { Text(phrase, style = MaterialTheme.typography.labelSmall) }
                                )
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

            // Heard Text + Matched Action Summary
            if (state.heardText.isNotBlank()) {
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
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Heard",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                state.inferenceMs?.let { ms ->
                                    InferenceTimeBadge(inferenceMs = ms)
                                }
                            }

                            Text(
                                text = "“${state.heardText}”",
                                style = MaterialTheme.typography.titleLarge
                            )

                            if (state.matchedActionLabel != null && state.matchedProbability != null) {
                                val pct = String.format(
                                    Locale.US,
                                    "%.1f%%",
                                    state.matchedProbability * 100f
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = if (state.needsRepeat) {
                                            WarningAmber.copy(alpha = 0.18f)
                                        } else {
                                            VoiceAccent.copy(alpha = 0.16f)
                                        }
                                    ) {
                                        Text(
                                            text = "Action: ${state.matchedActionLabel} ($pct)",
                                            style = MaterialTheme.typography.labelLarge.copy(
                                                color = if (state.needsRepeat) WarningAmber else VoiceAccent
                                            ),
                                            modifier = Modifier.padding(
                                                horizontal = 12.dp,
                                                vertical = 6.dp
                                            )
                                        )
                                    }
                                }
                            }

                            if (state.needsRepeat) {
                                WarningBanner(
                                    text = "Below 50% confidence — please repeat your command more clearly. No devices were changed."
                                )
                            } else if (!state.actionFeedback.isNullOrBlank()) {
                                Text(
                                    text = state.actionFeedback,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            // Full action probability distribution
            if (state.allProbabilities.isNotEmpty()) {
                item {
                    Text(
                        text = "Action Probabilities",
                        style = MaterialTheme.typography.titleMedium
                    )
                }

                itemsIndexed(state.allProbabilities, key = { _, item -> item.key }) { idx, item ->
                    val isTop = idx == 0
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(
                            1.dp,
                            if (isTop) VoiceAccent.copy(alpha = 0.45f)
                            else MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        ProbabilityBarRow(
                            label = item.label,
                            probability = item.probability,
                            accentColor = if (isTop && state.needsRepeat) WarningAmber else VoiceAccent,
                            isHighlighted = isTop,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }
}

@Composable
private fun SimulatedRoomCard(room: SmartHomeRoomState) {
    val fanTransition = rememberInfiniteTransition(label = "fanSpin")
    val fanAngle by fanTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "fanAngle"
    )

    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("simulated_room_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Simulated Living Room",
                style = MaterialTheme.typography.titleMedium
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                RoomDeviceTile(
                    title = "Light",
                    status = if (room.lightOn) "ON" else "OFF",
                    icon = Icons.Filled.Lightbulb,
                    isActive = room.lightOn,
                    activeColor = Color(0xFFF59E0B),
                    modifier = Modifier.weight(1f)
                )
                RoomDeviceTile(
                    title = "Fan",
                    status = if (room.fanOn) "SPINNING" else "OFF",
                    icon = Icons.Filled.Air,
                    isActive = room.fanOn,
                    activeColor = Color(0xFF0EA5E9),
                    iconRotation = if (room.fanOn) fanAngle else 0f,
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                val acColor = when {
                    room.acTempCelsius <= 20 -> Color(0xFF0284C7)
                    room.acTempCelsius >= 25 -> Color(0xFFEA580C)
                    else -> OnlineGreen
                }
                RoomDeviceTile(
                    title = "AC Setpoint",
                    status = "${room.acTempCelsius}°C",
                    icon = Icons.Filled.AcUnit,
                    isActive = true,
                    activeColor = acColor,
                    modifier = Modifier.weight(1f)
                )
                RoomDeviceTile(
                    title = "Front Door",
                    status = if (room.doorLocked) "LOCKED" else "UNLOCKED",
                    icon = if (room.doorLocked) Icons.Filled.Lock else Icons.Filled.LockOpen,
                    isActive = true,
                    activeColor = if (room.doorLocked) OnlineGreen else OfflineRed,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun RoomDeviceTile(
    title: String,
    status: String,
    icon: ImageVector,
    isActive: Boolean,
    activeColor: Color,
    iconRotation: Float = 0f,
    modifier: Modifier = Modifier
) {
    val bg by animateColorAsState(
        targetValue = if (isActive) {
            activeColor.copy(alpha = 0.13f)
        } else {
            MaterialTheme.colorScheme.surfaceContainer
        },
        label = "deviceBg"
    )
    val tint by animateColorAsState(
        targetValue = if (isActive) activeColor else MaterialTheme.colorScheme.onSurfaceVariant,
        label = "deviceTint"
    )

    Surface(
        shape = MaterialTheme.shapes.medium,
        color = bg,
        border = BorderStroke(
            1.dp,
            if (isActive) activeColor.copy(alpha = 0.35f)
            else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(tint.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = "$title $status",
                    tint = tint,
                    modifier = Modifier
                        .size(20.dp)
                        .rotate(iconRotation)
                )
            }
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = status,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        color = tint
                    )
                )
            }
        }
    }
}
