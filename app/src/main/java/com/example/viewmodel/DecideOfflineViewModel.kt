package com.example.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.DecideOfflineApplication
import com.example.data.DemoCatalog
import com.example.data.EmojiOption
import com.example.data.ImagePreprocessor
import com.example.data.ModelState
import com.example.data.PreparedRgbImage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

enum class DemoScreen {
    Home,
    EmojiReply,
    CameraClassifier,
    SmartHomeVoice,
    ReviewStars,
    PhotoChecklist
}

data class LabeledProbability(
    val key: String,
    val label: String,
    val probability: Float
)

data class EmojiProbability(
    val option: EmojiOption,
    val probability: Float
)

data class EmojiReplyUiState(
    val message: String = "",
    val topResults: List<EmojiProbability> = emptyList(),
    val inferenceMs: Long? = null,
    val isRunning: Boolean = false,
    val error: String? = null
)

data class CameraClassifierUiState(
    val image: PreparedRgbImage? = null,
    val options: List<String> = DemoCatalog.defaultCameraOptions,
    val results: List<LabeledProbability> = emptyList(),
    val inferenceMs: Long? = null,
    val isRunning: Boolean = false,
    val error: String? = null
)

data class SmartHomeRoomState(
    val lightOn: Boolean = false,
    val fanOn: Boolean = false,
    val acTempCelsius: Int = 22,
    val doorLocked: Boolean = true
)

data class SmartHomeVoiceUiState(
    val heardText: String = "",
    val isListening: Boolean = false,
    val matchedActionKey: String? = null,
    val matchedActionLabel: String? = null,
    val matchedProbability: Float? = null,
    val allProbabilities: List<LabeledProbability> = emptyList(),
    val inferenceMs: Long? = null,
    val isRunning: Boolean = false,
    val needsRepeat: Boolean = false,
    val pendingUnlockConfirm: Boolean = false,
    val room: SmartHomeRoomState = SmartHomeRoomState(),
    val actionFeedback: String? = null,
    val error: String? = null
)

data class ReviewItemUiState(
    val id: Long,
    val text: String,
    val recommendedStars: Int? = null,
    val rawScore: Float? = null,
    val normalizedScore: Float? = null,
    val levelProbabilities: List<Float> = emptyList(),
    val inferenceMs: Long? = null,
    val isRunning: Boolean = false,
    val error: String? = null
)

data class ReviewStarsUiState(
    val reviews: List<ReviewItemUiState> = DemoCatalog.defaultReviews.map {
        ReviewItemUiState(id = it.id, text = it.text)
    },
    val isRunningAll: Boolean = false,
    val lastBatchMs: Long? = null,
    val error: String? = null
)

data class ChecklistStatementUiState(
    val id: Long,
    val statement: String,
    val isYes: Boolean? = null,
    val yesProbability: Float? = null,
    val inferenceMs: Long? = null
)

data class PhotoChecklistUiState(
    val image: PreparedRgbImage? = null,
    val items: List<ChecklistStatementUiState> = DemoCatalog.defaultChecklistStatements.mapIndexed { idx, text ->
        ChecklistStatementUiState(id = idx.toLong() + 1L, statement = text)
    },
    val totalInferenceMs: Long? = null,
    val isRunning: Boolean = false,
    val error: String? = null
)

class DecideOfflineViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as DecideOfflineApplication
    private val modelManager = app.modelManager

    val isOnline: StateFlow<Boolean> = app.connectivityMonitor.isOnline
    val modelState: StateFlow<ModelState> = modelManager.modelState

    private val _currentScreen = MutableStateFlow(DemoScreen.Home)
    val currentScreen: StateFlow<DemoScreen> = _currentScreen.asStateFlow()

    private val _emojiState = MutableStateFlow(EmojiReplyUiState())
    val emojiState: StateFlow<EmojiReplyUiState> = _emojiState.asStateFlow()

    private val _cameraState = MutableStateFlow(CameraClassifierUiState())
    val cameraState: StateFlow<CameraClassifierUiState> = _cameraState.asStateFlow()

    private val _voiceState = MutableStateFlow(SmartHomeVoiceUiState())
    val voiceState: StateFlow<SmartHomeVoiceUiState> = _voiceState.asStateFlow()

    private val _reviewsState = MutableStateFlow(ReviewStarsUiState())
    val reviewsState: StateFlow<ReviewStarsUiState> = _reviewsState.asStateFlow()

    private val _checklistState = MutableStateFlow(PhotoChecklistUiState())
    val checklistState: StateFlow<PhotoChecklistUiState> = _checklistState.asStateFlow()

    private var nextReviewId = 100L
    private var nextChecklistId = 100L

    fun navigateTo(screen: DemoScreen) {
        _currentScreen.value = screen
    }

    fun navigateBack() {
        _currentScreen.value = DemoScreen.Home
    }

    fun retryModelSetup() {
        modelManager.retry()
    }

    // =========================================================================
    // DEMO 1: EMOJI REPLY
    // =========================================================================

    fun updateEmojiMessage(text: String) {
        _emojiState.update { it.copy(message = text, error = null) }
    }

    fun selectSampleMessage(sample: String) {
        _emojiState.update { it.copy(message = sample, error = null) }
        if (modelState.value is ModelState.Ready) {
            runEmojiReply()
        }
    }

    fun runEmojiReply() {
        val msg = _emojiState.value.message.trim()
        if (msg.isEmpty()) {
            _emojiState.update { it.copy(error = "Type or pick a received message first.") }
            return
        }
        if (modelState.value !is ModelState.Ready) {
            _emojiState.update { it.copy(error = "Wait for the on-device model to finish loading.") }
            return
        }
        viewModelScope.launch {
            _emojiState.update { it.copy(isRunning = true, error = null) }
            try {
                val timed = modelManager.evaluateChoice(msg, DemoCatalog.emojiChoiceQuestion)
                val ranked = timed.value.probabilities.entries
                    .mapNotNull { (key, prob) ->
                        DemoCatalog.emojiByKey[key]?.let { option ->
                            EmojiProbability(option = option, probability = prob.coerceIn(0f, 1f))
                        }
                    }
                    .sortedByDescending { it.probability }
                    .take(10)

                _emojiState.update {
                    it.copy(
                        topResults = ranked,
                        inferenceMs = timed.inferenceMs,
                        isRunning = false,
                        error = null
                    )
                }
            } catch (e: Throwable) {
                _emojiState.update {
                    it.copy(
                        isRunning = false,
                        error = e.message ?: "Emoji inference failed."
                    )
                }
            }
        }
    }

    // =========================================================================
    // DEMO 2: CAMERA CLASSIFIER
    // =========================================================================

    fun onCameraPhotoSelected(uri: Uri) {
        viewModelScope.launch {
            _cameraState.update { it.copy(isRunning = true, error = null) }
            try {
                val prepared = ImagePreprocessor.prepareFromUri(app, uri)
                _cameraState.update { it.copy(image = prepared, results = emptyList(), error = null) }
                if (modelState.value is ModelState.Ready) {
                    runCameraClassifierInternal(prepared)
                } else {
                    _cameraState.update {
                        it.copy(
                            isRunning = false,
                            error = "Photo ready! Tap 'Run again' once the model is ready."
                        )
                    }
                }
            } catch (e: Throwable) {
                _cameraState.update {
                    it.copy(isRunning = false, error = e.message ?: "Failed to load image.")
                }
            }
        }
    }

    fun addCameraOption(option: String) {
        val cleaned = option.trim()
        if (cleaned.isEmpty()) return
        _cameraState.update { state ->
            if (state.options.any { it.equals(cleaned, ignoreCase = true) }) {
                state
            } else {
                state.copy(options = state.options + cleaned, error = null)
            }
        }
    }

    fun removeCameraOption(option: String) {
        _cameraState.update { state ->
            state.copy(
                options = state.options.filterNot { it == option },
                error = null
            )
        }
    }

    fun runCameraClassifier() {
        val currentImage = _cameraState.value.image
        if (currentImage == null) {
            _cameraState.update { it.copy(error = "Take or pick a photo first.") }
            return
        }
        if (modelState.value !is ModelState.Ready) {
            _cameraState.update { it.copy(error = "Wait for the on-device model to finish loading.") }
            return
        }
        viewModelScope.launch {
            runCameraClassifierInternal(currentImage)
        }
    }

    private suspend fun runCameraClassifierInternal(image: PreparedRgbImage) {
        val options = _cameraState.value.options
        if (options.size < 2) {
            _cameraState.update {
                it.copy(isRunning = false, error = "Add at least 2 options to classify.")
            }
            return
        }
        _cameraState.update { it.copy(isRunning = true, error = null) }
        try {
            val timed = modelManager.evaluateImageChoice(
                image = image,
                options = options,
                instructions = "What is the main subject shown in this photo?"
            )
            val ranked = options.map { opt ->
                LabeledProbability(
                    key = opt,
                    label = opt,
                    probability = (timed.value.probabilities[opt] ?: 0f).coerceIn(0f, 1f)
                )
            }.sortedByDescending { it.probability }

            _cameraState.update {
                it.copy(
                    results = ranked,
                    inferenceMs = timed.inferenceMs,
                    isRunning = false,
                    error = null
                )
            }
        } catch (e: Throwable) {
            _cameraState.update {
                it.copy(
                    isRunning = false,
                    error = e.message ?: "Image classification failed."
                )
            }
        }
    }

    // =========================================================================
    // DEMO 3: SMART HOME VOICE
    // =========================================================================

    fun setVoiceListening(listening: Boolean) {
        _voiceState.update {
            it.copy(
                isListening = listening,
                error = if (listening) null else it.error
            )
        }
    }

    fun setVoiceError(message: String?) {
        _voiceState.update { it.copy(isListening = false, error = message) }
    }

    fun processSmartHomeCommand(transcript: String) {
        val cleaned = transcript.trim()
        if (cleaned.isEmpty()) {
            _voiceState.update { it.copy(error = "Speak or type a smart home command.") }
            return
        }
        if (modelState.value !is ModelState.Ready) {
            _voiceState.update {
                it.copy(
                    heardText = cleaned,
                    error = "Wait for the on-device model to finish loading."
                )
            }
            return
        }

        viewModelScope.launch {
            _voiceState.update {
                it.copy(
                    heardText = cleaned,
                    isListening = false,
                    isRunning = true,
                    pendingUnlockConfirm = false,
                    needsRepeat = false,
                    error = null
                )
            }
            try {
                val timed = modelManager.evaluateChoice(cleaned, DemoCatalog.smartHomeQuestion)
                val actionMap = DemoCatalog.smartHomeActions.associateBy { it.key }
                val ranked = timed.value.probabilities.entries
                    .map { (k, p) ->
                        LabeledProbability(
                            key = k,
                            label = actionMap[k]?.label ?: k,
                            probability = p.coerceIn(0f, 1f)
                        )
                    }
                    .sortedByDescending { it.probability }

                val top = ranked.firstOrNull()
                val topKey = top?.key ?: timed.value.selectedKey
                val topProb = top?.probability ?: timed.value.confidence
                val topLabel = actionMap[topKey]?.label ?: topKey

                if (topProb < 0.50f) {
                    _voiceState.update {
                        it.copy(
                            matchedActionKey = topKey,
                            matchedActionLabel = topLabel,
                            matchedProbability = topProb,
                            allProbabilities = ranked,
                            inferenceMs = timed.inferenceMs,
                            isRunning = false,
                            needsRepeat = true,
                            pendingUnlockConfirm = false,
                            actionFeedback = "Confidence is below 50% — please repeat your command."
                        )
                    }
                } else if (topKey == "unlock door") {
                    _voiceState.update {
                        it.copy(
                            matchedActionKey = topKey,
                            matchedActionLabel = topLabel,
                            matchedProbability = topProb,
                            allProbabilities = ranked,
                            inferenceMs = timed.inferenceMs,
                            isRunning = false,
                            needsRepeat = false,
                            pendingUnlockConfirm = true,
                            actionFeedback = "Security check: tap Confirm Unlock to open the front door."
                        )
                    }
                } else {
                    val currentRoom = _voiceState.value.room
                    val (updatedRoom, feedback) = applyRoomAction(currentRoom, topKey)
                    _voiceState.update {
                        it.copy(
                            matchedActionKey = topKey,
                            matchedActionLabel = topLabel,
                            matchedProbability = topProb,
                            allProbabilities = ranked,
                            inferenceMs = timed.inferenceMs,
                            isRunning = false,
                            needsRepeat = false,
                            pendingUnlockConfirm = false,
                            room = updatedRoom,
                            actionFeedback = feedback
                        )
                    }
                }
            } catch (e: Throwable) {
                _voiceState.update {
                    it.copy(
                        isRunning = false,
                        error = e.message ?: "Voice command classification failed."
                    )
                }
            }
        }
    }

    fun confirmUnlockDoor() {
        _voiceState.update { state ->
            state.copy(
                room = state.room.copy(doorLocked = false),
                pendingUnlockConfirm = false,
                actionFeedback = "Front door unlocked after confirmation."
            )
        }
    }

    fun cancelUnlockDoor() {
        _voiceState.update { state ->
            state.copy(
                pendingUnlockConfirm = false,
                actionFeedback = "Unlock cancelled — front door stays locked."
            )
        }
    }

    private fun applyRoomAction(
        room: SmartHomeRoomState,
        actionKey: String
    ): Pair<SmartHomeRoomState, String> {
        return when (actionKey) {
            "light on" -> room.copy(lightOn = true) to "Room lights turned ON."
            "light off" -> room.copy(lightOn = false) to "Room lights turned OFF."
            "fan on" -> room.copy(fanOn = true) to "Ceiling fan started."
            "fan off" -> room.copy(fanOn = false) to "Ceiling fan stopped."
            "AC cooler" -> {
                val next = (room.acTempCelsius - 2).coerceAtLeast(16)
                room.copy(acTempCelsius = next) to "AC lowered to ${next}°C."
            }
            "AC warmer" -> {
                val next = (room.acTempCelsius + 2).coerceAtMost(30)
                room.copy(acTempCelsius = next) to "AC raised to ${next}°C."
            }
            "lock door" -> room.copy(doorLocked = true) to "Front door locked securely."
            else -> room to "No smart home device change triggered."
        }
    }

    // =========================================================================
    // DEMO 4: REVIEW STARS
    // =========================================================================

    fun addReview(text: String) {
        val cleaned = text.trim()
        if (cleaned.isEmpty()) return
        val newId = nextReviewId++
        _reviewsState.update { state ->
            state.copy(
                reviews = listOf(ReviewItemUiState(id = newId, text = cleaned)) + state.reviews,
                error = null
            )
        }
    }

    fun updateReview(id: Long, newText: String) {
        _reviewsState.update { state ->
            state.copy(
                reviews = state.reviews.map { item ->
                    if (item.id == id) {
                        item.copy(
                            text = newText,
                            recommendedStars = null,
                            rawScore = null,
                            normalizedScore = null,
                            levelProbabilities = emptyList(),
                            inferenceMs = null,
                            error = null
                        )
                    } else {
                        item
                    }
                }
            )
        }
    }

    fun deleteReview(id: Long) {
        _reviewsState.update { state ->
            state.copy(reviews = state.reviews.filterNot { it.id == id })
        }
    }

    fun runSingleReview(id: Long) {
        val target = _reviewsState.value.reviews.find { it.id == id } ?: return
        if (target.text.isBlank()) return
        if (modelState.value !is ModelState.Ready) {
            _reviewsState.update { it.copy(error = "Wait for the on-device model to finish loading.") }
            return
        }
        viewModelScope.launch {
            _reviewsState.update { state ->
                state.copy(
                    error = null,
                    reviews = state.reviews.map {
                        if (it.id == id) it.copy(isRunning = true, error = null) else it
                    }
                )
            }
            try {
                val timed = modelManager.evaluateScore(target.text, DemoCatalog.reviewScoreQuestion)
                val res = timed.value
                val (stars, normalized) = scoreToStarsAndFraction(res.expectedScore, 5)
                _reviewsState.update { state ->
                    state.copy(
                        reviews = state.reviews.map {
                            if (it.id == id) {
                                it.copy(
                                    recommendedStars = stars,
                                    rawScore = res.expectedScore,
                                    normalizedScore = normalized,
                                    levelProbabilities = res.probabilities,
                                    inferenceMs = timed.inferenceMs,
                                    isRunning = false,
                                    error = null
                                )
                            } else {
                                it
                            }
                        }
                    )
                }
            } catch (e: Throwable) {
                _reviewsState.update { state ->
                    state.copy(
                        reviews = state.reviews.map {
                            if (it.id == id) {
                                it.copy(isRunning = false, error = e.message ?: "Scoring failed.")
                            } else {
                                it
                            }
                        }
                    )
                }
            }
        }
    }

    fun runAllReviews() {
        val currentList = _reviewsState.value.reviews.filter { it.text.isNotBlank() }
        if (currentList.isEmpty()) return
        if (modelState.value !is ModelState.Ready) {
            _reviewsState.update { it.copy(error = "Wait for the on-device model to finish loading.") }
            return
        }
        viewModelScope.launch {
            _reviewsState.update { state ->
                state.copy(
                    isRunningAll = true,
                    error = null,
                    reviews = state.reviews.map { it.copy(isRunning = true, error = null) }
                )
            }
            try {
                var totalMs = 0L
                val updatedMap = HashMap<Long, ReviewItemUiState>()
                for (review in currentList) {
                    val timed = modelManager.evaluateScore(review.text, DemoCatalog.reviewScoreQuestion)
                    totalMs += timed.inferenceMs
                    val res = timed.value
                    val (stars, normalized) = scoreToStarsAndFraction(res.expectedScore, 5)
                    val updatedItem = review.copy(
                        recommendedStars = stars,
                        rawScore = res.expectedScore,
                        normalizedScore = normalized,
                        levelProbabilities = res.probabilities,
                        inferenceMs = timed.inferenceMs,
                        isRunning = false,
                        error = null
                    )
                    updatedMap[review.id] = updatedItem
                    _reviewsState.update { state ->
                        state.copy(
                            reviews = state.reviews.map { updatedMap[it.id] ?: it }
                        )
                    }
                }
                _reviewsState.update { state ->
                    state.copy(
                        isRunningAll = false,
                        lastBatchMs = totalMs,
                        reviews = state.reviews.map { it.copy(isRunning = false) }
                    )
                }
            } catch (e: Throwable) {
                _reviewsState.update { state ->
                    state.copy(
                        isRunningAll = false,
                        error = e.message ?: "Batch scoring failed.",
                        reviews = state.reviews.map { it.copy(isRunning = false) }
                    )
                }
            }
        }
    }

    private fun scoreToStarsAndFraction(rawScore: Float, levels: Int): Pair<Int, Float> {
        return if (rawScore <= 1.0001f) {
            val frac = rawScore.coerceIn(0f, 1f)
            val stars = (1 + (frac * (levels - 1)).roundToInt()).coerceIn(1, levels)
            stars to frac
        } else {
            val maxIndex = (levels - 1).toFloat()
            val frac = (rawScore / maxIndex).coerceIn(0f, 1f)
            val stars = (1 + rawScore.roundToInt()).coerceIn(1, levels)
            stars to frac
        }
    }

    // =========================================================================
    // DEMO 5: PHOTO CHECKLIST
    // =========================================================================

    fun onChecklistPhotoSelected(uri: Uri) {
        viewModelScope.launch {
            _checklistState.update { it.copy(isRunning = true, error = null) }
            try {
                val prepared = ImagePreprocessor.prepareFromUri(app, uri)
                _checklistState.update { state ->
                    state.copy(
                        image = prepared,
                        totalInferenceMs = null,
                        items = state.items.map {
                            it.copy(isYes = null, yesProbability = null, inferenceMs = null)
                        },
                        error = null
                    )
                }
                if (modelState.value is ModelState.Ready) {
                    runPhotoChecklistInternal(prepared)
                } else {
                    _checklistState.update {
                        it.copy(
                            isRunning = false,
                            error = "Photo ready! Tap 'Run checklist' once the model is ready."
                        )
                    }
                }
            } catch (e: Throwable) {
                _checklistState.update {
                    it.copy(isRunning = false, error = e.message ?: "Failed to load image.")
                }
            }
        }
    }

    fun addChecklistStatement(text: String) {
        val cleaned = text.trim()
        if (cleaned.isEmpty()) return
        val newId = nextChecklistId++
        _checklistState.update { state ->
            state.copy(
                items = state.items + ChecklistStatementUiState(id = newId, statement = cleaned),
                error = null
            )
        }
    }

    fun updateChecklistStatement(id: Long, text: String) {
        _checklistState.update { state ->
            state.copy(
                items = state.items.map {
                    if (it.id == id) {
                        it.copy(statement = text, isYes = null, yesProbability = null, inferenceMs = null)
                    } else {
                        it
                    }
                }
            )
        }
    }

    fun removeChecklistStatement(id: Long) {
        _checklistState.update { state ->
            state.copy(items = state.items.filterNot { it.id == id })
        }
    }

    fun runPhotoChecklist() {
        val currentImage = _checklistState.value.image
        if (currentImage == null) {
            _checklistState.update { it.copy(error = "Take or pick a photo first.") }
            return
        }
        if (modelState.value !is ModelState.Ready) {
            _checklistState.update { it.copy(error = "Wait for the on-device model to finish loading.") }
            return
        }
        viewModelScope.launch {
            runPhotoChecklistInternal(currentImage)
        }
    }

    private suspend fun runPhotoChecklistInternal(image: PreparedRgbImage) {
        val statements = _checklistState.value.items.filter { it.statement.isNotBlank() }
        if (statements.isEmpty()) {
            _checklistState.update {
                it.copy(isRunning = false, error = "Add at least one yes/no statement.")
            }
            return
        }

        _checklistState.update { it.copy(isRunning = true, error = null) }
        try {
            var totalMs = 0L
            for (item in statements) {
                val timed = modelManager.evaluateImageBoolean(image, item.statement)
                totalMs += timed.inferenceMs
                val boolResult = timed.value
                _checklistState.update { state ->
                    state.copy(
                        totalInferenceMs = totalMs,
                        items = state.items.map { current ->
                            if (current.id == item.id) {
                                current.copy(
                                    isYes = boolResult.value,
                                    yesProbability = boolResult.probabilityTrue.coerceIn(0f, 1f),
                                    inferenceMs = timed.inferenceMs
                                )
                            } else {
                                current
                            }
                        }
                    )
                }
            }
            _checklistState.update { it.copy(isRunning = false, totalInferenceMs = totalMs) }
        } catch (e: Throwable) {
            _checklistState.update {
                it.copy(
                    isRunning = false,
                    error = e.message ?: "Checklist evaluation failed."
                )
            }
        }
    }
}
