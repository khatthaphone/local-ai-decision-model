package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.screens.CameraClassifierScreen
import com.example.ui.screens.EmojiReplyScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.PhotoChecklistScreen
import com.example.ui.screens.ReviewStarsScreen
import com.example.ui.screens.SmartHomeVoiceScreen
import com.example.ui.theme.DecideOfflineTheme
import com.example.viewmodel.DecideOfflineViewModel
import com.example.viewmodel.DemoScreen

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            DecideOfflineTheme {
                DecideOfflineRoot()
            }
        }
    }
}

@Composable
private fun DecideOfflineRoot(
    viewModel: DecideOfflineViewModel = viewModel()
) {
    val isOnline by viewModel.isOnline.collectAsStateWithLifecycle()
    val modelState by viewModel.modelState.collectAsStateWithLifecycle()
    val currentScreen by viewModel.currentScreen.collectAsStateWithLifecycle()

    val emojiState by viewModel.emojiState.collectAsStateWithLifecycle()
    val cameraState by viewModel.cameraState.collectAsStateWithLifecycle()
    val voiceState by viewModel.voiceState.collectAsStateWithLifecycle()
    val reviewsState by viewModel.reviewsState.collectAsStateWithLifecycle()
    val checklistState by viewModel.checklistState.collectAsStateWithLifecycle()

    Crossfade(
        targetState = currentScreen,
        animationSpec = tween(durationMillis = 200),
        label = "screenTransition"
    ) { screen ->
        when (screen) {
            DemoScreen.Home -> HomeScreen(
                isOnline = isOnline,
                modelState = modelState,
                onRetryModel = viewModel::retryModelSetup,
                onOpenDemo = viewModel::navigateTo
            )

            DemoScreen.EmojiReply -> EmojiReplyScreen(
                state = emojiState,
                isOnline = isOnline,
                modelState = modelState,
                onBack = viewModel::navigateBack,
                onRetryModel = viewModel::retryModelSetup,
                onMessageChange = viewModel::updateEmojiMessage,
                onSelectSample = viewModel::selectSampleMessage,
                onRun = viewModel::runEmojiReply
            )

            DemoScreen.CameraClassifier -> CameraClassifierScreen(
                state = cameraState,
                isOnline = isOnline,
                modelState = modelState,
                onBack = viewModel::navigateBack,
                onRetryModel = viewModel::retryModelSetup,
                onPhotoSelected = viewModel::onCameraPhotoSelected,
                onAddOption = viewModel::addCameraOption,
                onRemoveOption = viewModel::removeCameraOption,
                onRunAgain = viewModel::runCameraClassifier
            )

            DemoScreen.SmartHomeVoice -> SmartHomeVoiceScreen(
                state = voiceState,
                isOnline = isOnline,
                modelState = modelState,
                onBack = viewModel::navigateBack,
                onRetryModel = viewModel::retryModelSetup,
                onListeningChange = viewModel::setVoiceListening,
                onVoiceError = viewModel::setVoiceError,
                onSubmitCommand = viewModel::processSmartHomeCommand,
                onConfirmUnlock = viewModel::confirmUnlockDoor,
                onCancelUnlock = viewModel::cancelUnlockDoor
            )

            DemoScreen.ReviewStars -> ReviewStarsScreen(
                state = reviewsState,
                isOnline = isOnline,
                modelState = modelState,
                onBack = viewModel::navigateBack,
                onRetryModel = viewModel::retryModelSetup,
                onAddReview = viewModel::addReview,
                onUpdateReview = viewModel::updateReview,
                onDeleteReview = viewModel::deleteReview,
                onRunSingle = viewModel::runSingleReview,
                onRunAll = viewModel::runAllReviews
            )

            DemoScreen.PhotoChecklist -> PhotoChecklistScreen(
                state = checklistState,
                isOnline = isOnline,
                modelState = modelState,
                onBack = viewModel::navigateBack,
                onRetryModel = viewModel::retryModelSetup,
                onPhotoSelected = viewModel::onChecklistPhotoSelected,
                onAddStatement = viewModel::addChecklistStatement,
                onUpdateStatement = viewModel::updateChecklistStatement,
                onRemoveStatement = viewModel::removeChecklistStatement,
                onRunChecklist = viewModel::runPhotoChecklist
            )
        }
    }
}
