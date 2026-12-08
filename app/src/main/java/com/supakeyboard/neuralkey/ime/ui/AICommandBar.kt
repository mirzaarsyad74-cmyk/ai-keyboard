package com.supakeyboard.neuralkey.ime.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.KeyboardHide
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ViewColumn
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.supakeyboard.neuralkey.ime.mvi.KeyboardIntent
import com.supakeyboard.neuralkey.ime.mvi.KeyboardUiState
import com.supakeyboard.neuralkey.ime.theme.KeyboardTheme
import com.supakeyboard.neuralkey.ime.typing.FancyFontStyle
import com.supakeyboard.neuralkey.ime.typing.InputFieldPolicy

/**
 * Clean, Gboard-style 48dp top toolbar.
 * Shows live word suggestions while typing, or 1-tap "Fix Grammar" & "Tone" pills when idle.
 */
@Composable
fun AICommandBar(
    uiState: KeyboardUiState,
    onIntent: (KeyboardIntent) -> Unit,
    modifier: Modifier = Modifier,
    theme: KeyboardTheme = uiState.currentTheme,
    isFoldablePosture: Boolean = false,
    inlineAutofillViews: List<android.view.View> = emptyList()
) {
    val screenWidthDp = LocalConfiguration.current.screenWidthDp
    val showSuggestions = uiState.suggestionsEnabled && !uiState.isSensitiveField &&
        InputFieldPolicy.allowsSuggestions(uiState.inputType) && uiState.suggestions.isNotEmpty()
    val pendingImage = uiState.pendingImage

    Row(
        modifier
            .fillMaxWidth()
            .height(48.dp)
            .background(theme.commandBarBg)
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        IconButton(
            onClick = { onIntent(KeyboardIntent.OpenToneMenu) },
            enabled = !uiState.isSensitiveField,
            modifier = Modifier.size(36.dp)
        ) {
            Icon(
                imageVector = Icons.Default.AutoAwesome,
                contentDescription = "Open AI Studio",
                tint = theme.accentPrimary,
                modifier = Modifier.size(20.dp)
            )
        }

        if (uiState.activeFontStyle != FancyFontStyle.NORMAL && !uiState.isSensitiveField) {
            ToolbarPill(
                text = "Aa ${uiState.activeFontStyle.label} ×",
                accent = theme.accentPrimary,
                theme = theme,
                highlighted = true,
                onClick = { onIntent(KeyboardIntent.SelectFancyFont(FancyFontStyle.NORMAL)) }
            )
        }

        if (inlineAutofillViews.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .horizontalScroll(rememberScrollState()),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                inlineAutofillViews.forEach { autofillView ->
                    androidx.compose.runtime.key(autofillView) {
                        AndroidView(
                            factory = {
                                (autofillView.parent as? android.view.ViewGroup)?.removeView(autofillView)
                                autofillView
                            },
                            modifier = Modifier.height(36.dp)
                        )
                    }
                }
            }
        } else if (pendingImage != null && !uiState.isSensitiveField) {
            PendingImageChip(
                item = pendingImage,
                theme = theme,
                onIntent = onIntent,
                modifier = Modifier.weight(1f)
            )
        } else if (showSuggestions) {
            Row(
                Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val visible = uiState.suggestions.take(3)
                visible.forEachIndexed { idx, word ->
                    if (idx > 0) {
                        Box(
                            Modifier
                                .width(1.dp)
                                .height(18.dp)
                                .background(theme.keySecondaryTextColor.copy(alpha = 0.22f))
                        )
                    }
                    Box(
                        Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clickable { onIntent(KeyboardIntent.SelectSuggestion(word)) }
                            .padding(horizontal = 4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = word,
                            color = if (idx == 1) theme.accentPrimary else theme.keyTextColor,
                            fontSize = 15.sp,
                            fontWeight = if (idx == 1) FontWeight.SemiBold else FontWeight.Normal,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        } else if (uiState.isSensitiveField) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Private field",
                    color = theme.keySecondaryTextColor,
                    fontSize = 12.sp,
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 8.dp)
                )
                IconButton(
                    onClick = { onIntent(KeyboardIntent.OpenClipboardFusion) },
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.ContentPaste,
                        contentDescription = "Clipboard",
                        tint = if (uiState.clipboardItems.isNotEmpty()) theme.accentPrimary else theme.keyFunctionalTextColor,
                        modifier = Modifier.size(17.dp)
                    )
                }
            }
        } else {
            // Human-friendly Gboard-style Quick AI & Utility Strip
            Row(
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(rememberScrollState()),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (uiState.lastAiUndoText != null) {
                    ToolbarPill(
                        text = "Undo",
                        accent = theme.accentSecondary,
                        theme = theme,
                        highlighted = true,
                        onClick = { onIntent(KeyboardIntent.UndoAiRewrite) }
                    )
                }

                val latestClip = uiState.clipboardItems.firstOrNull()?.text?.trim()
                val smartClipLabel = when {
                    latestClip.isNullOrEmpty() -> null
                    Regex("^\\d{4,8}$").matches(latestClip) -> "OTP: $latestClip"
                    Regex("^https?://\\S+$", RegexOption.IGNORE_CASE).matches(latestClip) -> "Paste Link"
                    Regex("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$").matches(latestClip) -> "Paste Email"
                    else -> null
                }
                if (smartClipLabel != null && latestClip != null) {
                    ToolbarPill(
                        text = smartClipLabel,
                        accent = theme.accentPrimary,
                        theme = theme,
                        highlighted = true,
                        onClick = { onIntent(KeyboardIntent.PasteClipboardItem(latestClip)) }
                    )
                }

                if (InputFieldPolicy.allowsSuggestions(uiState.inputType)) {
                    ToolbarPill(
                        text = "Fix Grammar",
                        accent = theme.accentPrimary,
                        theme = theme,
                        highlighted = true,
                        onClick = { onIntent(KeyboardIntent.QuickFixGrammar) }
                    )
                    ToolbarPill(
                        text = "Tone",
                        accent = theme.accentSecondary,
                        theme = theme,
                        highlighted = false,
                        onClick = { onIntent(KeyboardIntent.OpenToneMenu) }
                    )
                    ToolbarPill(
                        text = if (uiState.liveTranslateEnabled) "Live ON" else "Live",
                        accent = theme.accentPrimary,
                        theme = theme,
                        highlighted = uiState.liveTranslateEnabled,
                        onClick = { onIntent(KeyboardIntent.ToggleLiveTranslate) }
                    )
                } else if (!uiState.isAiConfigured) {
                    ToolbarPill(
                        text = "Setup AI",
                        accent = theme.accentPrimary,
                        theme = theme,
                        highlighted = false,
                        onClick = { onIntent(KeyboardIntent.OpenSettingsApp) }
                    )
                }
                ToolbarPill(
                    text = "Translate",
                    accent = theme.accentSecondary,
                    theme = theme,
                    highlighted = false,
                    onClick = { onIntent(KeyboardIntent.GoogleTranslateDraft) }
                )

                if (screenWidthDp >= 340) {
                    IconButton(
                        onClick = { onIntent(KeyboardIntent.OpenVoiceSearch) },
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = "Voice & Web Search",
                            tint = theme.keyFunctionalTextColor,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                }
            }
        }

        if (!uiState.isSensitiveField && screenWidthDp >= 340) {
            IconButton(
                onClick = { onIntent(KeyboardIntent.OpenClipboardFusion) },
                modifier = Modifier.size(30.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.ContentPaste,
                    contentDescription = "Clipboard",
                    tint = if (uiState.clipboardItems.isNotEmpty()) theme.accentPrimary else theme.keyFunctionalTextColor,
                    modifier = Modifier.size(16.dp)
                )
            }
            IconButton(
                onClick = { onIntent(KeyboardIntent.OpenVoiceAction) },
                modifier = Modifier.size(30.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Mic,
                    contentDescription = "Voice",
                    tint = theme.keyFunctionalTextColor,
                    modifier = Modifier.size(17.dp)
                )
            }
        }

        if (isFoldablePosture) {
            IconButton(
                onClick = { onIntent(KeyboardIntent.ToggleSplitLayout) },
                modifier = Modifier.size(34.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.ViewColumn,
                    contentDescription = "Toggle split keyboard",
                    tint = if (uiState.splitKeyboardOnFold) theme.accentPrimary else theme.keyFunctionalTextColor,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        IconButton(
            onClick = { onIntent(KeyboardIntent.OpenQuickSettings) },
            modifier = Modifier.size(32.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Settings,
                contentDescription = "Keyboard Settings",
                tint = theme.keyFunctionalTextColor,
                modifier = Modifier.size(18.dp)
            )
        }

        IconButton(
            onClick = { onIntent(KeyboardIntent.HideKeyboard) },
            modifier = Modifier.size(32.dp)
        ) {
            Icon(
                imageVector = Icons.Default.KeyboardHide,
                contentDescription = "Hide keyboard",
                tint = theme.keyFunctionalTextColor,
                modifier = Modifier.size(19.dp)
            )
        }
    }
}

@Composable
private fun ToolbarPill(
    text: String,
    accent: Color,
    theme: KeyboardTheme,
    highlighted: Boolean,
    onClick: () -> Unit
) {
    val bg = if (highlighted) accent.copy(alpha = 0.14f) else theme.keyBgColor
    val border = if (highlighted) accent.copy(alpha = 0.42f) else theme.keyBorderColor
    val textColor = if (highlighted) accent else theme.keyTextColor

    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .background(bg)
            .border(0.75.dp, border, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 5.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = textColor,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            softWrap = false
        )
    }
}
