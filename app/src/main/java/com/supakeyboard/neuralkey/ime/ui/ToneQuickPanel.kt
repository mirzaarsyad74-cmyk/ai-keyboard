package com.supakeyboard.neuralkey.ime.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.supakeyboard.neuralkey.ime.mvi.KeyboardIntent
import com.supakeyboard.neuralkey.ime.mvi.KeyboardUiState
import com.supakeyboard.neuralkey.ime.theme.KeyboardTheme

data class TonePreset(
    val emoji: String,
    val title: String,
    val subtitle: String,
    val instruction: String
)

val HUMAN_TONE_PRESETS = listOf(
    TonePreset(
        emoji = "✅",
        title = "Fix Grammar",
        subtitle = "Spelling & punctuation",
        instruction = "Fix all spelling, grammar, and punctuation mistakes in this message while keeping the exact meaning and casual/formal tone intact."
    ),
    TonePreset(
        emoji = "✨",
        title = "Polish & Natural",
        subtitle = "Smoother wording",
        instruction = "Polish this message so it reads naturally, smoothly, and clearly while keeping the same meaning."
    ),
    TonePreset(
        emoji = "😊",
        title = "Friendly & Warm",
        subtitle = "Kind, upbeat vibe",
        instruction = "Rewrite this message in a warm, friendly, and approachable tone."
    ),
    TonePreset(
        emoji = "😎",
        title = "Casual & Chill",
        subtitle = "Relaxed everyday chat",
        instruction = "Rewrite this message in a natural, relaxed, casual texting tone."
    ),
    TonePreset(
        emoji = "🤝",
        title = "Polite & Kind",
        subtitle = "Courteous & respectful",
        instruction = "Rewrite this message to be polite, respectful, and considerate while keeping the main point clear."
    ),
    TonePreset(
        emoji = "💼",
        title = "Professional",
        subtitle = "Work & email ready",
        instruction = "Rewrite this message in a clear, polite, professional tone suitable for work or email."
    ),
    TonePreset(
        emoji = "✂️",
        title = "Short & Clear",
        subtitle = "Trim extra words",
        instruction = "Make this message shorter, clearer, and straight to the point without losing the key details."
    ),
    TonePreset(
        emoji = "💬",
        title = "More Confident",
        subtitle = "Clear & assertive",
        instruction = "Rewrite this message to sound confident, direct, and clear without being rude."
    )
)

@Composable
fun ToneQuickPanel(
    uiState: KeyboardUiState,
    theme: KeyboardTheme,
    onIntent: (KeyboardIntent) -> Unit,
    modifier: Modifier = Modifier
) {
    var customInstruction by remember { mutableStateOf("") }
    val onAccent = if (theme.accentPrimary.luminance() > 0.45f) Color(0xFF101318) else Color.White

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(theme.previewCardBg)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = theme.accentPrimary,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "Writing Assistant",
                    color = theme.keyTextColor,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!uiState.isAiConfigured) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(theme.accentPrimary.copy(alpha = 0.15f))
                            .clickable { onIntent(KeyboardIntent.OpenSettingsApp) }
                            .padding(horizontal = 7.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = "Connect Gemini",
                            color = theme.accentPrimary,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(theme.keyFunctionalBgColor)
                        .clickable { onIntent(KeyboardIntent.OpenAIMenu) }
                        .padding(horizontal = 8.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = "More Tools",
                        color = theme.keyFunctionalTextColor,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium
                    )
                }

                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(theme.keyFunctionalBgColor)
                        .clickable { onIntent(KeyboardIntent.CloseToneMenu) }
                        .padding(horizontal = 9.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Keyboard,
                        contentDescription = "Back to Keyboard",
                        tint = theme.keyFunctionalTextColor,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "Keys",
                        color = theme.keyFunctionalTextColor,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }

        if (!uiState.isAiConfigured) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(theme.accentPrimary.copy(alpha = 0.12f))
                    .border(1.dp, theme.accentPrimary.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
                    .clickable { onIntent(KeyboardIntent.OpenSettingsApp) }
                    .padding(horizontal = 10.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Tap here to connect your free Google Gemini key (30 sec setup)",
                    color = theme.keyTextColor,
                    fontSize = 11.5.sp,
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    imageVector = Icons.Rounded.Settings,
                    contentDescription = null,
                    tint = theme.accentPrimary,
                    modifier = Modifier.size(16.dp)
                )
            }
        }

        // 2-Column Clean Tone Grid
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            items(HUMAN_TONE_PRESETS) { preset ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(theme.keyBgColor)
                        .border(0.75.dp, theme.keyBorderColor, RoundedCornerShape(12.dp))
                        .clickable { onIntent(KeyboardIntent.TriggerCustomPrompt(preset.instruction)) }
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(text = preset.emoji, fontSize = 17.sp)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = preset.title,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = theme.keyTextColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = preset.subtitle,
                            fontSize = 10.sp,
                            color = theme.keySecondaryTextColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // Simple Custom Ask Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(theme.keyBgColor)
                .border(0.75.dp, theme.keyBorderColor, RoundedCornerShape(12.dp))
                .padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            BasicTextField(
                value = customInstruction,
                onValueChange = { customInstruction = it },
                textStyle = TextStyle(color = theme.keyTextColor, fontSize = 12.sp),
                cursorBrush = SolidColor(theme.accentPrimary),
                singleLine = true,
                modifier = Modifier
                    .weight(1f)
                    .padding(vertical = 4.dp),
                decorationBox = { innerTextField ->
                    if (customInstruction.isEmpty()) {
                        Text(
                            text = "Or ask Gemini (e.g. 'Reply saying I'll be 10 mins late')...",
                            color = theme.keySecondaryTextColor,
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    innerTextField()
                }
            )

            if (customInstruction.isNotBlank()) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(theme.accentPrimary)
                        .clickable {
                            onIntent(KeyboardIntent.TriggerCustomPrompt(customInstruction.trim()))
                            customInstruction = ""
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Send,
                        contentDescription = "Send",
                        tint = onAccent,
                        modifier = Modifier.size(13.dp)
                    )
                }
            }
        }
    }
}
