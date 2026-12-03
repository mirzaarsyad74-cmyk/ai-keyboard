package com.supakeyboard.neuralkey.ime.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.CompareArrows
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.BorderOuter
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EmojiEmotions
import androidx.compose.material.icons.rounded.FontDownload
import androidx.compose.material.icons.rounded.Gesture
import androidx.compose.material.icons.rounded.GifBox
import androidx.compose.material.icons.rounded.Height
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.LooksOne
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Mood
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PhonelinkSetup
import androidx.compose.material.icons.rounded.PictureInPictureAlt
import androidx.compose.material.icons.rounded.Preview
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SpaceBar
import androidx.compose.material.icons.rounded.Spellcheck
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.ViewColumn
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.supakeyboard.neuralkey.ime.mvi.KeyboardIntent
import com.supakeyboard.neuralkey.ime.mvi.KeyboardUiState
import com.supakeyboard.neuralkey.ime.mvi.OneHandedMode
import com.supakeyboard.neuralkey.ime.theme.KeyboardTheme
import com.supakeyboard.neuralkey.ime.theme.KeyboardThemes
import kotlin.math.roundToInt

private data class QuickSettingTile(
    val id: String,
    val label: String,
    val icon: ImageVector,
    val isActive: Boolean,
    val onClick: () -> Unit
)

@Composable
fun QuickSettingsPanel(
    uiState: KeyboardUiState,
    theme: KeyboardTheme,
    onIntent: (KeyboardIntent) -> Unit,
    modifier: Modifier = Modifier
) {
    val tiles = listOf(
        QuickSettingTile(
            id = "floating",
            label = "Floating",
            icon = Icons.Rounded.PictureInPictureAlt,
            isActive = uiState.isFloatingMode,
            onClick = { onIntent(KeyboardIntent.ToggleFloatingMode) }
        ),
        QuickSettingTile(
            id = "height",
            label = "Resize (${(uiState.keyboardHeightScale * 100).roundToInt()}%)",
            icon = Icons.Rounded.Height,
            isActive = true,
            onClick = { onIntent(KeyboardIntent.OpenResizeMode) }
        ),
        QuickSettingTile(
            id = "text_edit",
            label = "Text edit",
            icon = Icons.Rounded.Edit,
            isActive = true,
            onClick = { onIntent(KeyboardIntent.OpenTextEditMode) }
        ),
        QuickSettingTile(
            id = "theme",
            label = "Theme",
            icon = Icons.Rounded.Keyboard,
            isActive = true,
            onClick = { onIntent(KeyboardIntent.OpenQuickThemePicker) }
        ),
        QuickSettingTile(
            id = "font",
            label = if (uiState.activeFontStyle.name == "NORMAL") "Font" else uiState.activeFontStyle.label,
            icon = Icons.Rounded.FontDownload,
            isActive = uiState.activeFontStyle.name != "NORMAL",
            onClick = { onIntent(KeyboardIntent.OpenFancyFontPanel) }
        ),
        QuickSettingTile(
            id = "auto_cap",
            label = "Auto capital",
            icon = Icons.Rounded.TextFields,
            isActive = uiState.autoCapitalizeEnabled,
            onClick = { onIntent(KeyboardIntent.ToggleAutoCapitalize) }
        ),
        QuickSettingTile(
            id = "vibrate",
            label = "Vibrate",
            icon = Icons.Rounded.Vibration,
            isActive = uiState.hapticEnabled,
            onClick = { onIntent(KeyboardIntent.ToggleVibrate) }
        ),
        QuickSettingTile(
            id = "clipboard",
            label = "Clipboard",
            icon = Icons.Rounded.ContentPaste,
            isActive = true,
            onClick = { onIntent(KeyboardIntent.OpenClipboardFusion) }
        ),
        QuickSettingTile(
            id = "number_row",
            label = "Number row",
            icon = Icons.Rounded.LooksOne,
            isActive = uiState.showNumberRow,
            onClick = { onIntent(KeyboardIntent.ToggleNumberRow) }
        ),
        QuickSettingTile(
            id = "key_border",
            label = "Key border",
            icon = Icons.Rounded.BorderOuter,
            isActive = uiState.showKeyBorders,
            onClick = { onIntent(KeyboardIntent.ToggleKeyBorders) }
        ),
        QuickSettingTile(
            id = "suggestion",
            label = "Suggestion",
            icon = Icons.Rounded.Lightbulb,
            isActive = uiState.suggestionsEnabled,
            onClick = { onIntent(KeyboardIntent.ToggleSuggestions) }
        ),
        QuickSettingTile(
            id = "double_space",
            label = "Double-space .",
            icon = Icons.Rounded.SpaceBar,
            isActive = uiState.doubleSpacePeriodEnabled,
            onClick = { onIntent(KeyboardIntent.ToggleDoubleSpacePeriod) }
        ),
        QuickSettingTile(
            id = "fix_grammar",
            label = "Fix grammar",
            icon = Icons.Rounded.CheckCircleOutline,
            isActive = uiState.isAiConfigured,
            onClick = { onIntent(KeyboardIntent.QuickFixGrammar) }
        ),
        QuickSettingTile(
            id = "split_keyboard",
            label = "Split keys",
            icon = Icons.Rounded.ViewColumn,
            isActive = uiState.forceSplitKeyboard,
            onClick = { onIntent(KeyboardIntent.ToggleSplitLayout) }
        ),
        QuickSettingTile(
            id = "one_handed",
            label = when (uiState.oneHandedMode) {
                OneHandedMode.OFF -> "One-handed"
                OneHandedMode.LEFT -> "Left hand"
                OneHandedMode.RIGHT -> "Right hand"
            },
            icon = Icons.Rounded.PhonelinkSetup,
            isActive = uiState.oneHandedMode != OneHandedMode.OFF,
            onClick = { onIntent(KeyboardIntent.CycleOneHandedMode) }
        ),
        QuickSettingTile(
            id = "autocorrect",
            label = "Auto correct",
            icon = Icons.Rounded.Spellcheck,
            isActive = uiState.autoCorrectionEnabled,
            onClick = { onIntent(KeyboardIntent.ToggleAutoCorrect) }
        ),
        QuickSettingTile(
            id = "swipe",
            label = "Swipe type",
            icon = Icons.Rounded.Gesture,
            isActive = uiState.glideTypingEnabled,
            onClick = { onIntent(KeyboardIntent.ToggleGlideTyping) }
        ),
        QuickSettingTile(
            id = "next_word",
            label = "Next-word AI",
            icon = Icons.Rounded.ChatBubbleOutline,
            isActive = uiState.nextWordPredictionEnabled,
            onClick = { onIntent(KeyboardIntent.ToggleNextWordPrediction) }
        ),
        QuickSettingTile(
            id = "key_memory",
            label = "Learn words",
            icon = Icons.Rounded.Memory,
            isActive = uiState.keyMemoryEnabled,
            onClick = { onIntent(KeyboardIntent.ToggleKeyMemory) }
        ),
        QuickSettingTile(
            id = "key_popup",
            label = "Key popup",
            icon = Icons.Rounded.Preview,
            isActive = uiState.showKeyPreviewPopup,
            onClick = { onIntent(KeyboardIntent.ToggleKeyPreviewPopup) }
        ),
        QuickSettingTile(
            id = "emoji_key",
            label = "Emoji key",
            icon = Icons.Rounded.EmojiEmotions,
            isActive = uiState.showEmojiKey,
            onClick = { onIntent(KeyboardIntent.ToggleEmojiKey) }
        ),
        QuickSettingTile(
            id = "emoji_panel",
            label = "Emoji",
            icon = Icons.Rounded.Mood,
            isActive = true,
            onClick = { onIntent(KeyboardIntent.OpenEmojiPicker) }
        ),
        QuickSettingTile(
            id = "gif_search",
            label = "Search GIF",
            icon = Icons.Rounded.GifBox,
            isActive = true,
            onClick = { onIntent(KeyboardIntent.OpenGifStickerSearch()) }
        ),
        QuickSettingTile(
            id = "sound",
            label = "Key sound",
            icon = Icons.AutoMirrored.Rounded.VolumeUp,
            isActive = uiState.soundEnabled,
            onClick = { onIntent(KeyboardIntent.ToggleSound) }
        ),
        QuickSettingTile(
            id = "translate",
            label = "Translate",
            icon = Icons.Rounded.Translate,
            isActive = uiState.isAiConfigured,
            onClick = { onIntent(KeyboardIntent.OpenAIMenu) }
        ),
        QuickSettingTile(
            id = "arena",
            label = "Model Arena",
            icon = Icons.AutoMirrored.Rounded.CompareArrows,
            isActive = uiState.isAiConfigured,
            onClick = { onIntent(KeyboardIntent.OpenModelArena) }
        ),
        QuickSettingTile(
            id = "language",
            label = "Languages",
            icon = Icons.Rounded.Language,
            isActive = uiState.enabledLanguageCodes.size > 1 || uiState.activeLanguageCode != "en",
            onClick = { onIntent(KeyboardIntent.OpenLanguagePicker) }
        ),
        QuickSettingTile(
            id = "voice",
            label = "Voice AI",
            icon = Icons.Rounded.Mic,
            isActive = true,
            onClick = { onIntent(KeyboardIntent.OpenVoiceAction) }
        ),
        QuickSettingTile(
            id = "more_ai",
            label = "Tone & AI",
            icon = Icons.Rounded.AutoFixHigh,
            isActive = true,
            onClick = { onIntent(KeyboardIntent.OpenToneMenu) }
        ),
        QuickSettingTile(
            id = "ai_tools",
            label = "AI Studio",
            icon = Icons.Rounded.Tune,
            isActive = true,
            onClick = { onIntent(KeyboardIntent.OpenAIMenu) }
        ),
        QuickSettingTile(
            id = "all_settings",
            label = "All settings",
            icon = Icons.Rounded.Settings,
            isActive = true,
            onClick = { onIntent(KeyboardIntent.OpenSettingsApp) }
        )
    )

    val circleBg = if (theme.isDark) Color(0xFF2D2F34) else Color.White
    val inactiveCircleBg = if (theme.isDark) Color(0xFF26282C) else theme.keyFunctionalBgColor
    val inactiveTint = theme.keySecondaryTextColor.copy(alpha = 0.6f)

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(theme.previewCardBg)
            .padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        // Header Bar matching screenshot: <   Keyboard Settings   [Palette] [Settings]
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = { onIntent(KeyboardIntent.CloseQuickSettings) },
                modifier = Modifier.size(38.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back to keyboard",
                    tint = theme.keyTextColor,
                    modifier = Modifier.size(21.dp)
                )
            }

            Text(
                text = "Keyboard Settings",
                color = theme.keyTextColor,
                fontSize = 15.5.sp,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )

            IconButton(
                onClick = { onIntent(KeyboardIntent.OpenQuickThemePicker) },
                modifier = Modifier.size(36.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Palette,
                    contentDescription = "Themes",
                    tint = theme.accentPrimary,
                    modifier = Modifier.size(20.dp)
                )
            }

            IconButton(
                onClick = { onIntent(KeyboardIntent.OpenSettingsApp) },
                modifier = Modifier.size(36.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Settings,
                    contentDescription = "All Settings",
                    tint = theme.accentPrimary,
                    modifier = Modifier.size(21.dp)
                )
            }
        }

        // 4-Column Circular Tile Grid
        LazyVerticalGrid(
            columns = GridCells.Fixed(4),
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .testTag("quick_settings_grid"),
            contentPadding = PaddingValues(vertical = 4.dp, horizontal = 2.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            items(tiles, key = { it.id }) { tile ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(onClick = tile.onClick)
                        .padding(vertical = 3.dp, horizontal = 2.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .background(if (tile.isActive) circleBg else inactiveCircleBg)
                            .then(
                                if (!theme.isDark && tile.isActive) {
                                    Modifier.border(1.dp, theme.keyBorderColor, CircleShape)
                                } else {
                                    Modifier
                                }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = tile.icon,
                            contentDescription = tile.label,
                            tint = if (tile.isActive) theme.accentPrimary else inactiveTint,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = tile.label,
                        color = if (tile.isActive) theme.keyTextColor else theme.keySecondaryTextColor,
                        fontSize = 11.5.sp,
                        lineHeight = 14.sp,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
fun QuickThemePanel(
    uiState: KeyboardUiState,
    theme: KeyboardTheme,
    onIntent: (KeyboardIntent) -> Unit,
    modifier: Modifier = Modifier
) {
    val onAccent = if (theme.accentPrimary.luminance() > 0.45f) Color(0xFF101318) else Color.White

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(theme.previewCardBg)
            .padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = { onIntent(KeyboardIntent.CloseQuickThemePicker) },
                modifier = Modifier.size(38.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back",
                    tint = theme.keyTextColor,
                    modifier = Modifier.size(21.dp)
                )
            }
            Text(
                text = "Choose Theme",
                color = theme.keyTextColor,
                fontSize = 15.5.sp,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f)
            )
            IconButton(
                onClick = { onIntent(KeyboardIntent.CloseQuickSettings) },
                modifier = Modifier.size(36.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = "Done",
                    tint = theme.accentPrimary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            contentPadding = PaddingValues(vertical = 4.dp)
        ) {
            items(KeyboardThemes.allThemes, key = { it.id }) { item ->
                val selected = item.id.equals(uiState.currentTheme.id, ignoreCase = true)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(theme.keyBgColor)
                        .border(
                            width = if (selected) 1.5.dp else 0.75.dp,
                            color = if (selected) theme.accentPrimary else theme.keyBorderColor,
                            shape = RoundedCornerShape(12.dp)
                        )
                        .clickable { onIntent(KeyboardIntent.SelectTheme(item.id)) }
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(item.backgroundBrush)
                            .border(0.75.dp, item.keyBorderColor, RoundedCornerShape(8.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(item.emoji, fontSize = 16.sp)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = item.name,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = theme.keyTextColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = item.description,
                            fontSize = 10.5.sp,
                            color = theme.keySecondaryTextColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (selected) {
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .clip(CircleShape)
                                .background(theme.accentPrimary),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = "Selected",
                                tint = onAccent,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun QuickLanguagePanel(
    uiState: KeyboardUiState,
    theme: KeyboardTheme,
    onIntent: (KeyboardIntent) -> Unit,
    modifier: Modifier = Modifier
) {
    val onAccent = if (theme.accentPrimary.luminance() > 0.45f) Color(0xFF101318) else Color.White
    val allSpecs = com.supakeyboard.neuralkey.ime.typing.KeyboardLanguageCatalog
        .allLanguages(uiState.customLanguages)
    val enabledSpecs = allSpecs.filter { it.code in uiState.enabledLanguageCodes || it.code == "en" }
    val availableSpecs = allSpecs.filter { it.code != "en" && it.code !in uiState.enabledLanguageCodes }
    val activeSpec = com.supakeyboard.neuralkey.ime.typing.KeyboardLanguageCatalog
        .find(uiState.activeLanguageCode, uiState.customLanguages)
    val mixedSpec = uiState.secondaryLanguageCode
        ?.takeIf { it.isNotBlank() && !it.equals(uiState.activeLanguageCode, ignoreCase = true) }
        ?.let { com.supakeyboard.neuralkey.ime.typing.KeyboardLanguageCatalog.findOrNull(it, uiState.customLanguages) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(theme.previewCardBg)
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(42.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = { onIntent(KeyboardIntent.CloseLanguagePicker) },
                modifier = Modifier.size(36.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back",
                    tint = theme.keyTextColor
                )
            }
            Text(
                text = "Languages & Dictionaries",
                color = theme.keyTextColor,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f)
            )
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(theme.accentPrimary)
                    .clickable { onIntent(KeyboardIntent.OpenLanguageSettings) }
                    .padding(horizontal = 9.dp, vertical = 5.dp)
            ) {
                Text("Add / Download", color = onAccent, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
        }

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .testTag("quick_language_list"),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            contentPadding = PaddingValues(vertical = 2.dp)
        ) {
            if (mixedSpec != null) {
                item(key = "active_mix_banner") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(theme.accentPrimary.copy(alpha = 0.16f))
                            .border(1.dp, theme.accentPrimary.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Mixed: ${activeSpec.flag} ${activeSpec.displayName} + ${mixedSpec.flag} ${mixedSpec.displayName}",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = theme.accentPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "Single",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = theme.accentPrimary,
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .clickable { onIntent(KeyboardIntent.ToggleMixedLanguage(mixedSpec.code)) }
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }
            items(enabledSpecs, key = { "enabled_${it.code}" }) { spec ->
                val selected = uiState.activeLanguageCode.equals(spec.code, ignoreCase = true)
                val isMixed = mixedSpec?.code.equals(spec.code, ignoreCase = true)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(theme.keyBgColor)
                        .border(
                            width = if (selected || isMixed) 1.5.dp else 0.75.dp,
                            color = if (selected || isMixed) theme.accentPrimary else theme.keyBorderColor,
                            shape = RoundedCornerShape(12.dp)
                        )
                        .clickable { onIntent(KeyboardIntent.SelectLanguage(spec.code)) }
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(spec.flag, fontSize = 20.sp)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(spec.nativeName, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, color = theme.keyTextColor)
                        Text(spec.displayName, fontSize = 11.sp, color = theme.keySecondaryTextColor)
                    }
                    if (!selected) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(
                                    if (isMixed) theme.accentPrimary
                                    else theme.accentPrimary.copy(alpha = 0.14f)
                                )
                                .clickable { onIntent(KeyboardIntent.ToggleMixedLanguage(spec.code)) }
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = if (isMixed) "Mixed ✓" else "+ Mix",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isMixed) onAccent else theme.accentPrimary
                            )
                        }
                    }
                    if (selected) {
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .clip(CircleShape)
                                .background(theme.accentPrimary),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Check, contentDescription = "Active", tint = onAccent, modifier = Modifier.size(14.dp))
                        }
                    }
                }
            }

            if (availableSpecs.isNotEmpty()) {
                item(key = "add_language_header") {
                    Text(
                        text = "ADD A LANGUAGE",
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = theme.keySecondaryTextColor,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)
                    )
                }
                items(availableSpecs, key = { "avail_${it.code}" }) { spec ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(theme.keyBgColor.copy(alpha = 0.72f))
                            .border(0.75.dp, theme.keyBorderColor, RoundedCornerShape(12.dp))
                            .clickable { onIntent(KeyboardIntent.EnableLanguage(spec.code)) }
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(spec.flag, fontSize = 19.sp)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(spec.displayName, fontSize = 13.sp, fontWeight = FontWeight.Medium, color = theme.keyTextColor)
                            Text(spec.nativeName, fontSize = 11.sp, color = theme.keySecondaryTextColor)
                        }
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(theme.accentPrimary.copy(alpha = 0.16f))
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = "Add ${spec.displayName}",
                                tint = theme.accentPrimary,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "Add",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = theme.accentPrimary
                            )
                        }
                    }
                }
            }
        }
    }
}
