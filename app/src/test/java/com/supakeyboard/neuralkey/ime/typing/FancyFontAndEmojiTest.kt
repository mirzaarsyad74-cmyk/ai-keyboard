package com.supakeyboard.neuralkey.ime.typing

import com.supakeyboard.neuralkey.ime.ui.EmojiCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FancyFontAndEmojiTest {

    @Test
    fun fancyFontsTransformTextAndPreserveNormal() {
        assertEquals("Hello", FancyFontEngine.transform("Hello", FancyFontStyle.NORMAL))
        for (style in FancyFontStyle.entries) {
            if (style == FancyFontStyle.NORMAL) continue
            val out = FancyFontEngine.transform("Hello", style)
            assertNotEquals("Style $style should alter text", "Hello", out)
            assertTrue(out.isNotEmpty())
        }
        assertEquals("Ⓗⓔⓛⓛⓞ ①②③", FancyFontEngine.transform("Hello 123", FancyFontStyle.CIRCLED))
        assertEquals("Ｈｅｌｌｏ　１２３", FancyFontEngine.transform("Hello 123", FancyFontStyle.FULLWIDTH))
    }

    @Test
    fun emojiCatalogHasCompleteCategoriesFlagsKaomojiAndArt() {
        assertTrue(EmojiCatalog.emojiCategories.size >= 9)
        assertTrue(EmojiCatalog.allFlags.size >= 140)
        assertTrue(EmojiCatalog.emojiCategories.sumOf { it.items.size } >= 800)
        assertTrue(EmojiCatalog.kaomojiCategories.size >= 5)
        assertTrue(EmojiCatalog.kaomojiCategories.sumOf { it.items.size } >= 60)
        assertTrue(EmojiCatalog.emojiArtItems.size >= 12)
    }
}
