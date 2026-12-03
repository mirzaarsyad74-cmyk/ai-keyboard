package com.supakeyboard.neuralkey.ime.typing

import org.junit.Assert.*
import org.junit.Test

class TypingControllerTest {
    private val engine = SuggestionEngine(listOf("hello", "help", "world", "keyboard", "meeting", "meetings"))
    private val controller = TypingController { engine }

    @Test fun correctsOnSpaceAndBackspaceRestoresOriginal() {
        val editor = Editor("Please recieve")
        controller.type(editor, " ", true)
        assertEquals("Please receive ", editor.text)
        controller.backspace(editor)
        assertEquals("Please recieve", editor.text)
    }
    @Test fun undoThenSpaceHonorsTheOriginalSpelling() {
        val editor = Editor("teh")
        controller.type(editor, " ", true)
        controller.backspace(editor)
        controller.type(editor, " ", true)
        assertEquals("teh ", editor.text)
    }
    @Test fun correctionKeepsCapitalization() {
        val editor = Editor("Thsi")
        controller.type(editor, " ", true)
        assertEquals("This ", editor.text)
    }
    @Test fun disabledCorrectionCommitsLiteralText() {
        val editor = Editor("teh")
        controller.type(editor, " ", false)
        assertEquals("teh ", editor.text)
    }
    @Test fun normalTypingAfterCorrectionCancelsUndo() {
        val editor = Editor("teh")
        controller.type(editor, " ", true)
        controller.type(editor, "x", true)
        controller.backspace(editor)
        assertEquals("the ", editor.text)
    }
    @Test fun cursorMovementDoesNotUndoOrReplaceAnotherWord() {
        val editor = Editor("hello teh")
        controller.type(editor, " ", true)
        editor.cursor = 3
        controller.selectionChanged(editor)
        controller.backspace(editor)
        assertEquals("helo the ", editor.text)
    }
    @Test fun suggestionsReplaceOnlyCurrentWordAndAddSpace() {
        val editor = Editor("say hell")
        assertTrue(controller.choose(editor, "hello", listOf("hell", "hello", "help")))
        assertEquals("say hello ", editor.text)
    }
    @Test fun cannotApplySuggestionInsideWordOrToSelectedText() {
        val editor = Editor("hello")
        editor.cursor = 3
        assertNull(controller.currentWord(editor))
        assertFalse(controller.choose(editor, "help", listOf("hello", "help")))
        editor.cursor = 5
        editor.selectionStart = 0
        assertFalse(controller.choose(editor, "help", listOf("hello", "help")))
        assertEquals("hello", editor.text)
    }
    @Test fun selectedTextIsDeletedInsteadOfTextBeforeIt() {
        val editor = Editor("hello world")
        editor.selectionStart = 6
        controller.backspace(editor)
        assertEquals("hello ", editor.text)
    }
    @Test fun deletesEmojiWithoutLeavingHalfSurrogate() {
        val editor = Editor("hello 😀")
        controller.backspace(editor)
        assertEquals("hello ", editor.text)
    }
    @Test fun emailUrlAndIdentifiersRemainLiteral() {
        for (value in listOf("user@teh", "https://teh", "www.teh", "user_teh", "a1teh", "Slovák")) {
            val editor = Editor(value)
            controller.type(editor, " ", true)
            assertEquals(value + " ", editor.text)
        }
    }
    @Test fun focusResetPreventsUndoLeakingToAnotherEditor() {
        val editor = Editor("teh")
        controller.type(editor, " ", true)
        controller.reset()
        controller.backspace(editor)
        assertEquals("the", editor.text)
    }
    @Test fun rejectsCandidateNotOfferedByKeyboard() {
        val editor = Editor("hell")
        assertFalse(controller.choose(editor, "unrelated", engine.suggestions("hell")))
        assertEquals("hell", editor.text)
    }

    @Test fun nextWordSuggestionCanBeChosenDirectlyAfterSpace() {
        val editor = Editor("thank ")
        val nextCandidates = engine.nextWordSuggestions("thank")
        assertTrue("you" in nextCandidates)
        assertTrue(controller.choose(editor, "you", nextCandidates))
        assertEquals("thank you ", editor.text)
    }

    @Test fun typingSpaceLearnsBigramIntoKeyMemory() {
        val localEngine = SuggestionEngine(listOf("hello", "world"))
        val localController = TypingController { localEngine }
        val editor = Editor("hello supakey")
        localController.type(editor, " ", true)
        assertEquals("hello supakey ", editor.text)
        assertTrue("supakey" in localEngine.nextWordSuggestions("hello"))
    }

    @Test fun mixedTwoLanguagesPreserveBothEnglishAndMalayWords() {
        val enEngine = SuggestionEngine(listOf("hello", "the", "tea", "want", "eat"))
        val msEngine = SuggestionEngine(
            listOf("saya", "nak", "makan", "teh", "selamat"),
            locale = java.util.Locale.forLanguageTag("ms")
        )
        val mixedController = TypingController(
            engine = { enEngine },
            secondaryEngine = { msEngine }
        )

        val editor = Editor("saya nak teh")
        mixedController.type(editor, " ", true)
        // "teh" is valid Malay (tea) so EN+MS mixed mode must NOT auto-correct it to English "the"
        assertEquals("saya nak teh ", editor.text)

        // Real English typo still auto-corrects
        val typoEditor = Editor("recieve")
        mixedController.type(typoEditor, " ", true)
        assertEquals("receive ", typoEditor.text)
    }

    @Test fun choosingPredictedNextWordWorksAfterPunctuationAndNewline() {
        val editorAfterPeriod = Editor("Hello. ")
        assertTrue(controller.choose(editorAfterPeriod, "Thanks", listOf("I", "The", "Thanks")))
        assertEquals("Hello. Thanks ", editorAfterPeriod.text)

        val editorAfterNewline = Editor("Hi\n")
        assertTrue(controller.choose(editorAfterNewline, "I", listOf("I", "The", "Thanks")))
        assertEquals("Hi\nI ", editorAfterNewline.text)
    }

    private class Editor(var text: String) : TypingEditor {
        var cursor = text.length
        var selectionStart: Int? = null
        override fun beforeCursor(limit: Int) = text.take(cursor).takeLast(limit)
        override fun afterCursor(limit: Int) = text.drop(cursor).take(limit)
        // Only a selection explicitly moved behind the cursor counts in this fake.
        override fun hasSelection() = selectionStart != null && selectionStart != cursor
        override fun commit(text: String) {
            val start = if (hasSelection()) selectionStart!! else cursor
            this.text = this.text.take(start) + text + this.text.drop(cursor)
            cursor = start + text.length
            selectionStart = null
        }
        override fun deleteBefore(length: Int) {
            val start = (cursor - length).coerceAtLeast(0)
            text = text.removeRange(start, cursor)
            cursor = start
            selectionStart = null
        }
        override fun deleteSelection() { commit("") }
        override fun batch(block: () -> Unit) { block() }
    }
}
