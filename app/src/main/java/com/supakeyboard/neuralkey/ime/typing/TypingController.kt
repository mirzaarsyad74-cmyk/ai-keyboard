package com.supakeyboard.neuralkey.ime.typing

/** Small editor boundary keeps corrections testable without an Android service. */
interface TypingEditor {
    fun beforeCursor(limit: Int): String
    fun afterCursor(limit: Int): String
    fun hasSelection(): Boolean
    fun commit(text: String)
    fun deleteBefore(length: Int)
    fun deleteSelection()
    fun batch(block: () -> Unit)
}

class TypingController(
    private val engine: () -> SuggestionEngine?,
    private val secondaryEngine: () -> SuggestionEngine?
) {
    constructor(engine: () -> SuggestionEngine?) : this(engine, { null })
    private data class Undo(
        val original: String,
        val replacement: String,
        val before: String,
        val after: String,
        val learnedWord: String? = null,
        val previousWord: String? = null,
        val usedSecondary: Boolean = false
    )
    private var undo: Undo? = null
    private var keepOriginalOnce: String? = null

    private fun targetEngineFor(word: String?): Pair<SuggestionEngine?, Boolean> {
        val primary = engine()
        val secondary = secondaryEngine()
        if (word != null && secondary != null && secondary.containsWord(word) && primary?.containsWord(word) != true) {
            return secondary to true
        }
        return primary to false
    }

    fun currentWord(editor: TypingEditor): String? {
        if (editor.hasSelection()) return null
        val after = editor.afterCursor(1).firstOrNull()
        if (after != null && (after.isLetterOrDigit() || after in "_@'’./")) return null
        // Reject whole URL/email/code tokens instead of correcting a fragment within them.
        val token = editor.beforeCursor(128).takeLastWhile { !it.isWhitespace() }
            .trimStart('(', '[', '{', '"', '“')
        return token.takeIf { SuggestionEngine.isWord(it) }
    }

    /**
     * Extracts the completed word immediately preceding the current word (or preceding trailing spaces).
     * Used for contextual bigram next-word prediction and Key Memory learning.
     */
    fun previousWord(editor: TypingEditor): String? {
        if (editor.hasSelection()) return null
        val before = editor.beforeCursor(128)
        val withoutCurrent = if (before.lastOrNull()?.isWhitespace() == true) {
            before.trimEnd()
        } else {
            before.dropLastWhile { !it.isWhitespace() }.trimEnd()
        }
        if (withoutCurrent.isEmpty()) return null
        val rawPrev = withoutCurrent.takeLastWhile { !it.isWhitespace() }
            .trim('(', ')', '[', ']', '{', '}', '"', '“', '”', ',', '.', ';', ':')
        return rawPrev.takeIf { SuggestionEngine.isWord(it) }
    }

    fun type(editor: TypingEditor, text: String, autoCorrect: Boolean, learnMemory: Boolean = true) {
        undo = null
        val word = if (text == " ") currentWord(editor) else null
        val prev = if (text == " ") previousWord(editor) else null
        val primary = engine()
        val secondary = secondaryEngine()
        val corrected = if (autoCorrect && word != null) {
            word.takeUnless { it == keepOriginalOnce }?.let { w ->
                val knownInPrimary = primary?.containsWord(w) == true
                val knownInSecondary = secondary?.containsWord(w) == true
                when {
                    knownInPrimary && !knownInSecondary -> primary?.correction(w)
                    knownInSecondary -> null // Valid word in mixed secondary language: preserve as-typed
                    else -> primary?.correction(w) ?: secondary?.correction(w)
                }
            }
        } else null
        keepOriginalOnce = null
        if (word != null && corrected != null && word != corrected) {
            val (targetEngine, usedSec) = targetEngineFor(corrected)
            editor.batch {
                editor.deleteBefore(word.length)
                editor.commit(corrected + text)
            }
            if (learnMemory) targetEngine?.recordWord(corrected, prev)
            undo = Undo(word, corrected + text, editor.beforeCursor(128), editor.afterCursor(32), corrected, prev, usedSec)
        } else {
            editor.commit(text)
            if (learnMemory && word != null && text == " ") {
                val (targetEngine, _) = targetEngineFor(word)
                targetEngine?.recordWord(word, prev)
            }
        }
    }

    fun choose(editor: TypingEditor, suggestion: String, candidates: List<String>, learnMemory: Boolean = true): Boolean {
        if (editor.hasSelection() || suggestion !in candidates) return false
        val word = currentWord(editor)
        val prev = previousWord(editor)
        val (targetEngine, _) = targetEngineFor(suggestion)
        if (word != null) {
            undo = null
            editor.batch {
                editor.deleteBefore(word.length)
                editor.commit(suggestion + " ")
            }
            if (learnMemory) targetEngine?.recordWord(suggestion, prev)
            return true
        }
        // Support selecting a slash command candidate when typing '/'
        val rawToken = editor.beforeCursor(32).takeLastWhile { !it.isWhitespace() }
        if (rawToken.startsWith("/") && suggestion.startsWith("/")) {
            undo = null
            editor.batch {
                editor.deleteBefore(rawToken.length)
                editor.commit(suggestion + " ")
            }
            return true
        }
        // Support selecting a next-word prediction directly after whitespace
        val after = editor.afterCursor(1).firstOrNull()
        val beforeLast = editor.beforeCursor(1).firstOrNull()
        val atWordBoundaryAfterSpace = beforeLast?.isWhitespace() == true &&
            prev != null && (after == null || after.isWhitespace())
        if (atWordBoundaryAfterSpace) {
            undo = null
            editor.commit(suggestion + " ")
            if (learnMemory) targetEngine?.recordWord(suggestion, prev)
            return true
        }
        // Support selecting a sentence-starter / predicted suggestion at start or after punctuation
        val before = editor.beforeCursor(8)
        val atSentenceOrBoundary = (after == null || after.isWhitespace()) &&
            (before.isEmpty() || before.last().isWhitespace() || before.last() in ".!?,;:")
        if (atSentenceOrBoundary) {
            undo = null
            val needsSpace = before.isNotEmpty() && before.last() in ".!?,;:"
            editor.commit((if (needsSpace) " " else "") + suggestion + " ")
            if (learnMemory) targetEngine?.recordWord(suggestion, prev)
            return true
        }
        return false
    }

    /**
     * Commits the top decoded word for a continuous Neural Trail Glide gesture
     * and returns the decoded candidate list.
     */
    fun glide(editor: TypingEditor, rawPath: String, learnMemory: Boolean = true): List<String> {
        val prev = previousWord(editor)
        val primary = engine()
        val secondary = secondaryEngine()
        val primaryCandidates = primary?.decodeGlidePath(rawPath, prev).orEmpty()
        val secondaryCandidates = secondary?.decodeGlidePath(rawPath, prev).orEmpty()
        val candidates = if (secondaryCandidates.isEmpty()) {
            primaryCandidates
        } else {
            (primaryCandidates.take(2) + secondaryCandidates.take(2)).distinct().take(3)
        }
        val best = primaryCandidates.firstOrNull() ?: secondaryCandidates.firstOrNull() ?: return emptyList()
        undo = null
        val beforeChar = editor.beforeCursor(1).firstOrNull()
        val needsLeadingSpace = beforeChar != null && !beforeChar.isWhitespace() && beforeChar !in "([{\"'“"
        val toCommit = (if (needsLeadingSpace) " " else "") + best + " "
        editor.commit(toCommit)
        val (targetEngine, _) = targetEngineFor(best)
        if (learnMemory) targetEngine?.recordWord(best, prev)
        return candidates
    }

    fun backspace(editor: TypingEditor) {
        val previous = undo
        undo = null
        if (editor.hasSelection()) {
            editor.deleteSelection()
        } else if (previous != null && editor.beforeCursor(128) == previous.before &&
            editor.afterCursor(32) == previous.after) {
            editor.batch {
                editor.deleteBefore(previous.replacement.length)
                editor.commit(previous.original)
            }
            val undoEngine = if (previous.usedSecondary) secondaryEngine() ?: engine() else engine()
            previous.learnedWord?.let { undoEngine?.unlearnWord(it, previous.previousWord) }
            undoEngine?.recordWord(previous.original, previous.previousWord, force = true)
            keepOriginalOnce = previous.original
        } else {
            val before = editor.beforeCursor(2)
            // deleteSurroundingText uses UTF-16 units; don't split an emoji surrogate pair.
            val count = if (before.length == 2 && Character.isSurrogatePair(before[0], before[1])) 2 else 1
            editor.deleteBefore(count)
        }
    }

    fun selectionChanged(editor: TypingEditor) {
        undo?.let {
            if (editor.hasSelection() || editor.beforeCursor(128) != it.before || editor.afterCursor(32) != it.after) reset()
        }
    }

    fun reset() { undo = null; keepOriginalOnce = null }
}
