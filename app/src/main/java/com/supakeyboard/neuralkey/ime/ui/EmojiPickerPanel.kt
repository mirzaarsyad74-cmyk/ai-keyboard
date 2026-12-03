package com.supakeyboard.neuralkey.ime.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.supakeyboard.neuralkey.ime.mvi.KeyboardIntent
import com.supakeyboard.neuralkey.ime.mvi.KeyboardUiState
import com.supakeyboard.neuralkey.ime.theme.KeyboardTheme

private enum class EmojiStudioTab(val label: String) {
    EMOJI("😀 Emoji"),
    KAOMOJI("(◕‿◕) Kaomoji"),
    ART("🎨 Art")
}

@Composable
fun EmojiPickerPanel(
    uiState: KeyboardUiState,
    theme: KeyboardTheme,
    onIntent: (KeyboardIntent) -> Unit,
    modifier: Modifier = Modifier
) {
    var activeTab by remember { mutableStateOf(EmojiStudioTab.EMOJI) }
    var selectedFilterTag by remember { mutableStateOf("All") }

    val categories = remember(uiState.recentEmojis) {
        if (uiState.recentEmojis.isNotEmpty()) {
            listOf(EmojiCategoryData("recent", "🕒", "Recent", uiState.recentEmojis)) +
                EmojiCatalog.emojiCategories
        } else {
            EmojiCatalog.emojiCategories
        }
    }
    var selectedEmojiCatIdx by remember(categories.size) { mutableIntStateOf(0) }
    var selectedKaomojiCatIdx by remember { mutableIntStateOf(0) }

    val safeEmojiCatIdx = selectedEmojiCatIdx.coerceIn(0, categories.lastIndex)
    val safeKaomojiCatIdx = selectedKaomojiCatIdx.coerceIn(0, EmojiCatalog.kaomojiCategories.lastIndex)
    val onAccent = if (theme.accentPrimary.luminance() > 0.45f) Color(0xFF101318) else Color.White

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(theme.backgroundBrush)
            .padding(horizontal = 6.dp, vertical = 4.dp)
    ) {
        // Top Sub-Row: Category Tabs OR Quick Mood Filter
        when (activeTab) {
            EmojiStudioTab.EMOJI -> {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(34.dp)
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    categories.forEachIndexed { idx, cat ->
                        val isSelected = selectedFilterTag == "All" && idx == safeEmojiCatIdx
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (isSelected) theme.accentPrimary.copy(alpha = 0.22f) else Color.Transparent)
                                .clickable {
                                    selectedFilterTag = "All"
                                    selectedEmojiCatIdx = idx
                                }
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(text = cat.icon, fontSize = 17.sp)
                        }
                    }
                }

                // Quick Mood Filter Strip
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(28.dp)
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    EmojiCatalog.quickFilterTags.forEach { (tag, _) ->
                        val active = selectedFilterTag == tag
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (active) theme.accentPrimary else theme.keyBgColor)
                                .clickable { selectedFilterTag = tag }
                                .padding(horizontal = 9.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = tag,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Medium,
                                color = if (active) onAccent else theme.keyTextColor,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
            EmojiStudioTab.KAOMOJI -> {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(36.dp)
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    EmojiCatalog.kaomojiCategories.forEachIndexed { idx, cat ->
                        val isSelected = idx == safeKaomojiCatIdx
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (isSelected) theme.accentPrimary else theme.keyBgColor)
                                .clickable { selectedKaomojiCatIdx = idx }
                                .padding(horizontal = 10.dp, vertical = 5.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = cat.label,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (isSelected) onAccent else theme.keyTextColor,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
            EmojiStudioTab.ART -> {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(32.dp)
                        .padding(horizontal = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Tap any Emoji Art to send it right into your chat",
                        fontSize = 11.5.sp,
                        color = theme.keySecondaryTextColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // Main Content Grid
        when (activeTab) {
            EmojiStudioTab.EMOJI -> {
                val displayedEmojis = remember(selectedFilterTag, safeEmojiCatIdx, categories) {
                    if (selectedFilterTag == "All") {
                        categories[safeEmojiCatIdx].items
                    } else {
                        EmojiCatalog.quickFilterTags.firstOrNull { it.first == selectedFilterTag }?.second
                            ?: categories[safeEmojiCatIdx].items
                    }
                }
                LazyVerticalGrid(
                    columns = GridCells.Fixed(8),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    items(displayedEmojis) { emoji ->
                        Box(
                            modifier = Modifier
                                .height(38.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onIntent(KeyboardIntent.CommitEmoji(emoji)) },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(text = emoji, fontSize = 23.sp)
                        }
                    }
                }
            }
            EmojiStudioTab.KAOMOJI -> {
                val kaomojis = EmojiCatalog.kaomojiCategories[safeKaomojiCatIdx].items
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(kaomojis) { kaomoji ->
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(42.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(theme.keyBgColor)
                                .border(0.75.dp, theme.keyBorderColor, RoundedCornerShape(10.dp))
                                .clickable { onIntent(KeyboardIntent.CommitEmoji(kaomoji)) }
                                .padding(horizontal = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = kaomoji,
                                fontSize = 13.5.sp,
                                color = theme.keyTextColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
            EmojiStudioTab.ART -> {
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(EmojiCatalog.emojiArtItems.chunked(2).size) { rowIdx ->
                        val pair = EmojiCatalog.emojiArtItems.chunked(2)[rowIdx]
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            pair.forEach { item ->
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(theme.keyBgColor)
                                        .border(0.75.dp, theme.keyBorderColor, RoundedCornerShape(12.dp))
                                        .clickable { onIntent(KeyboardIntent.CommitEmoji(item.art)) }
                                        .padding(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = item.title,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = theme.accentPrimary,
                                        maxLines = 1
                                    )
                                    Text(
                                        text = item.art,
                                        fontSize = 11.5.sp,
                                        lineHeight = 14.sp,
                                        color = theme.keyTextColor
                                    )
                                }
                            }
                            if (pair.size == 1) {
                                Box(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }

        // Bottom Studio Bar: ABC | Emoji | Kaomoji | Art | GIFs | Backspace
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(38.dp)
                .padding(top = 3.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(theme.keyFunctionalBgColor)
                    .clickable { onIntent(KeyboardIntent.CloseEmojiPicker) }
                    .padding(horizontal = 11.dp, vertical = 7.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "ABC",
                    color = theme.keyFunctionalTextColor,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Row(
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                EmojiStudioTab.entries.forEach { tab ->
                    val selected = activeTab == tab
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (selected) theme.accentPrimary else theme.keyFunctionalBgColor)
                            .clickable { activeTab = tab }
                            .padding(horizontal = 9.dp, vertical = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = tab.label,
                            color = if (selected) onAccent else theme.keyFunctionalTextColor,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(theme.keyFunctionalBgColor)
                        .clickable { onIntent(KeyboardIntent.OpenGifStickerSearch()) }
                        .padding(horizontal = 9.dp, vertical = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "🎬 GIFs",
                        color = theme.keyFunctionalTextColor,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }

            Box(
                modifier = Modifier
                    .size(width = 44.dp, height = 33.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(theme.keyFunctionalBgColor)
                    .clickable { onIntent(KeyboardIntent.DeleteBackwards) },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.Backspace,
                    contentDescription = "Backspace",
                    tint = theme.keyFunctionalTextColor,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}
