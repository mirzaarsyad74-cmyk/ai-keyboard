package com.supakeyboard.neuralkey.ime.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Done
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.supakeyboard.neuralkey.ime.mvi.AICommitAction
import com.supakeyboard.neuralkey.ime.mvi.KeyboardIntent
import com.supakeyboard.neuralkey.ime.mvi.KeyboardMode
import com.supakeyboard.neuralkey.ime.theme.KeyboardTheme

@Composable
fun AIStreamingPreviewCard(
    streamingMode: KeyboardMode.AIStreamingMode,
    theme: KeyboardTheme,
    onIntent: (KeyboardIntent) -> Unit,
    modifier: Modifier = Modifier
) {
    val scrollState = rememberScrollState()
    val fullText = streamingMode.streamedText
    val revealedCharCount by animateFloatAsState(
        targetValue = fullText.length.toFloat(),
        animationSpec = tween(durationMillis = if (streamingMode.isStreaming) 120 else 300),
        label = "typewriterReveal"
    )
    val displayedText = if (streamingMode.isStreaming) fullText else fullText.take(revealedCharCount.toInt())
    val onAccent = if (theme.accentPrimary.luminance() > 0.45f) Color(0xFF101318) else Color.White
    val isMissingKeyError = streamingMode.error?.contains("Settings", ignoreCase = true) == true ||
        streamingMode.error?.contains("connect", ignoreCase = true) == true

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(theme.previewCardBg)
            .padding(10.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    if (streamingMode.isStreaming) {
                        CircularProgressIndicator(
                            color = theme.accentPrimary,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "Rewriting with ${streamingMode.modelUsed}...",
                            fontSize = 12.sp,
                            color = theme.accentPrimary,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    } else if (streamingMode.error != null) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFEF4444))
                        )
                        Text(
                            text = "Couldn't rewrite right now",
                            fontSize = 12.sp,
                            color = Color(0xFFEF4444),
                            fontWeight = FontWeight.SemiBold
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF10B981))
                        )
                        Text(
                            text = "Ready (${streamingMode.modelUsed})",
                            fontSize = 12.sp,
                            color = if (theme.isDark) Color(0xFF34D399) else Color(0xFF047857),
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(theme.keyFunctionalBgColor)
                        .clickable { onIntent(KeyboardIntent.CancelAIStreaming) },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Cancel",
                        tint = theme.keyFunctionalTextColor,
                        modifier = Modifier.size(15.dp)
                    )
                }
            }

            // Preview Text Card
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .heightIn(min = 56.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(theme.keyBgColor)
                    .border(0.75.dp, theme.keyBorderColor, RoundedCornerShape(12.dp))
                    .padding(10.dp)
                    .verticalScroll(scrollState)
            ) {
                if (streamingMode.error != null) {
                    Text(
                        text = streamingMode.error,
                        color = if (theme.isDark) Color(0xFFFCA5A5) else Color(0xFFB91C1C),
                        fontSize = 13.sp,
                        lineHeight = 18.sp
                    )
                } else if (streamingMode.streamedText.isEmpty()) {
                    Text(
                        text = "Thinking...",
                        color = theme.keySecondaryTextColor,
                        fontSize = 13.sp,
                        fontStyle = FontStyle.Italic
                    )
                } else {
                    val cursorSuffix = if (streamingMode.isStreaming) " ▌" else ""
                    Text(
                        text = displayedText + cursorSuffix,
                        color = theme.keyTextColor,
                        fontSize = 14.sp,
                        lineHeight = 20.sp
                    )
                }
            }

            // One-tap switch to another tone right inside the preview
            if (!streamingMode.isStreaming && streamingMode.error == null &&
                streamingMode.originalText.isNotBlank() &&
                streamingMode.originalText != "[Voice Recording]"
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    HUMAN_TONE_PRESETS.take(6).forEach { preset ->
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .background(theme.keyFunctionalBgColor)
                                .clickable { onIntent(KeyboardIntent.TriggerCustomPrompt(preset.instruction)) }
                                .padding(horizontal = 9.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = "${preset.emoji} ${preset.title}",
                                fontSize = 11.sp,
                                color = theme.keyFunctionalTextColor,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            // Error recovery: Connect Gemini or Retry
            AnimatedVisibility(
                visible = !streamingMode.isStreaming && streamingMode.error != null && streamingMode.canRetry,
                enter = fadeIn(animationSpec = tween(250)),
                exit = fadeOut(animationSpec = tween(150))
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (isMissingKeyError) {
                        Row(
                            modifier = Modifier
                                .weight(1.3f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(theme.accentPrimary)
                                .clickable { onIntent(KeyboardIntent.OpenSettingsApp) }
                                .padding(vertical = 9.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Settings,
                                contentDescription = null,
                                tint = onAccent,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = " Connect Gemini (Free)",
                                color = onAccent,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .testTag("ai_retry_error_button")
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (isMissingKeyError) theme.keyFunctionalBgColor else theme.accentPrimary)
                            .clickable { onIntent(KeyboardIntent.RetryAIStreaming) }
                            .padding(vertical = 9.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = null,
                            tint = if (isMissingKeyError) theme.keyFunctionalTextColor else onAccent,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = " Retry",
                            color = if (isMissingKeyError) theme.keyFunctionalTextColor else onAccent,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // Action Buttons Bar when complete
            AnimatedVisibility(
                visible = !streamingMode.isStreaming && streamingMode.error == null && streamingMode.streamedText.isNotBlank(),
                enter = scaleIn(animationSpec = tween(250)) + fadeIn(animationSpec = tween(250)),
                exit = fadeOut(animationSpec = tween(150))
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    // Apply (Replace Draft)
                    Row(
                        modifier = Modifier
                            .weight(1.4f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(theme.accentPrimary)
                            .clickable {
                                onIntent(KeyboardIntent.CommitAIResult(AICommitAction.REPLACE_DRAFT))
                            }
                            .padding(vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Done,
                            contentDescription = null,
                            tint = onAccent,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = " Apply",
                            color = onAccent,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    // Insert Below
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(theme.keyFunctionalBgColor)
                            .clickable {
                                onIntent(KeyboardIntent.CommitAIResult(AICommitAction.INSERT_BELOW))
                            }
                            .padding(vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.KeyboardArrowDown,
                            contentDescription = null,
                            tint = theme.keyFunctionalTextColor,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = " Below",
                            color = theme.keyFunctionalTextColor,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }

                    // Retry
                    if (streamingMode.canRetry) {
                        Box(
                            modifier = Modifier
                                .testTag("ai_retry_button")
                                .clip(RoundedCornerShape(10.dp))
                                .background(theme.keyFunctionalBgColor)
                                .clickable { onIntent(KeyboardIntent.RetryAIStreaming) }
                                .padding(horizontal = 11.dp, vertical = 9.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = "Try Again",
                                tint = theme.keyFunctionalTextColor,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }

                    // Copy
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(theme.keyFunctionalBgColor)
                            .clickable {
                                onIntent(KeyboardIntent.CommitAIResult(AICommitAction.COPY_TO_CLIPBOARD))
                            }
                            .padding(horizontal = 11.dp, vertical = 9.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.ContentCopy,
                            contentDescription = "Copy",
                            tint = theme.keyFunctionalTextColor,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            }
        }
    }
}
