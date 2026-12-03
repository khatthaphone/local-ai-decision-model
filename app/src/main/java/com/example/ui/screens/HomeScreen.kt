package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddReaction
import androidx.compose.material.icons.filled.AirplanemodeActive
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.StarRate
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.ModelState
import com.example.ui.components.ModelSetupCard
import com.example.ui.components.StatusBanner
import com.example.ui.theme.CameraAccent
import com.example.ui.theme.ChecklistAccent
import com.example.ui.theme.EmojiAccent
import com.example.ui.theme.ReviewAccent
import com.example.ui.theme.VoiceAccent
import com.example.viewmodel.DemoScreen

private data class DemoCardItem(
    val screen: DemoScreen,
    val title: String,
    val subtitle: String,
    val badge: String,
    val icon: ImageVector,
    val accentColor: Color,
    val testTag: String
)

private val HomeDemoCards = listOf(
    DemoCardItem(
        screen = DemoScreen.EmojiReply,
        title = "Emoji Reply",
        subtitle = "Top 10 from 40 replies",
        badge = "Choice",
        icon = Icons.Filled.AddReaction,
        accentColor = EmojiAccent,
        testTag = "demo_card_emoji_reply"
    ),
    DemoCardItem(
        screen = DemoScreen.CameraClassifier,
        title = "Camera Classifier",
        subtitle = "Live editable labels",
        badge = "Vision",
        icon = Icons.Filled.PhotoCamera,
        accentColor = CameraAccent,
        testTag = "demo_card_camera_classifier"
    ),
    DemoCardItem(
        screen = DemoScreen.SmartHomeVoice,
        title = "Smart Home Voice",
        subtitle = "On-device room control",
        badge = "Voice",
        icon = Icons.Filled.Mic,
        accentColor = VoiceAccent,
        testTag = "demo_card_smart_home_voice"
    ),
    DemoCardItem(
        screen = DemoScreen.ReviewStars,
        title = "Review Stars",
        subtitle = "5-level star rubric",
        badge = "Score",
        icon = Icons.Filled.StarRate,
        accentColor = ReviewAccent,
        testTag = "demo_card_review_stars"
    ),
    DemoCardItem(
        screen = DemoScreen.PhotoChecklist,
        title = "Photo Checklist",
        subtitle = "Yes / No visual checks",
        badge = "Boolean",
        icon = Icons.Filled.Checklist,
        accentColor = ChecklistAccent,
        testTag = "demo_card_photo_checklist"
    )
)

@Composable
fun HomeScreen(
    isOnline: Boolean,
    modelState: ModelState,
    onRetryModel: () -> Unit,
    onOpenDemo: (DemoScreen) -> Unit
) {
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            StatusBanner(
                isOnline = isOnline,
                modelState = modelState,
                onRetry = onRetryModel,
                includeStatusBarPadding = true
            )
        }
    ) { innerPadding ->
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .navigationBarsPadding(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(span = { GridItemSpan(2) }) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = MaterialTheme.shapes.extraLarge,
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    Brush.linearGradient(
                                        colors = listOf(
                                            MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                                            MaterialTheme.colorScheme.secondary.copy(alpha = 0.08f),
                                            Color.Transparent
                                        )
                                    )
                                )
                                .padding(20.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(
                                                horizontal = 10.dp,
                                                vertical = 4.dp
                                            ),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.AirplanemodeActive,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Text(
                                                text = "AIRPLANE MODE READY",
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    color = MaterialTheme.colorScheme.primary,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = "Decide Offline",
                                    style = MaterialTheme.typography.displaySmall
                                )
                                Text(
                                    text = "On-device MediaPipe Decision Maker powered by EmbeddingGemma-2. Zero cloud calls, zero login.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    ModelSetupCard(
                        modelState = modelState,
                        isOnline = isOnline,
                        onRetry = onRetryModel
                    )
                }
            }

            items(HomeDemoCards, key = { it.screen.name }) { item ->
                DemoGridCard(
                    item = item,
                    onClick = { onOpenDemo(item.screen) }
                )
            }
        }
    }
}

@Composable
private fun DemoGridCard(
    item: DemoCardItem,
    onClick: () -> Unit
) {
    Card(
        onClick = onClick,
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier
            .fillMaxWidth()
            .height(166.dp)
            .testTag(item.testTag)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(item.accentColor.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = item.icon,
                        contentDescription = item.title,
                        tint = item.accentColor,
                        modifier = Modifier.size(26.dp)
                    )
                }

                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = item.accentColor.copy(alpha = 0.12f)
                ) {
                    Text(
                        text = item.badge.uppercase(),
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = item.accentColor,
                            fontWeight = FontWeight.Bold
                        ),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 2
                )
                Text(
                    text = item.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
        }
    }
}
