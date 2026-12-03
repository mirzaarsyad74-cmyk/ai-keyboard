package com.supakeyboard.neuralkey.ime.typing

import androidx.compose.runtime.Immutable

@Immutable
enum class FancyFontStyle(val label: String) {
    NORMAL("Normal"),
    SERIF_BOLD("Bold"),
    SERIF_ITALIC("Italic"),
    SERIF_BOLD_ITALIC("Bold Italic"),
    SANS_BOLD("Sans Bold"),
    SCRIPT_BOLD("Cursive"),
    FRAKTUR_BOLD("Gothic"),
    DOUBLE_STRUCK("Outline"),
    MONOSPACE("Typewriter"),
    SMALL_CAPS("Tiny Caps"),
    CIRCLED("Bubbles"),
    SQUARED("Squares"),
    FULLWIDTH("Wide"),
    UPSIDE_DOWN("Upside Down")
}

object FancyFontEngine {

    private val SMALL_CAPS_MAP = mapOf(
        'a' to 'ᴀ', 'b' to 'ʙ', 'c' to 'ᴄ', 'd' to 'ᴅ', 'e' to 'ᴇ', 'f' to 'ғ',
        'g' to 'ɢ', 'h' to 'ʜ', 'i' to 'ɪ', 'j' to 'ᴊ', 'k' to 'ᴋ', 'l' to 'ʟ',
        'm' to 'ᴍ', 'n' to 'ɴ', 'o' to 'ᴏ', 'p' to 'ᴘ', 'q' to 'ǫ', 'r' to 'ʀ',
        's' to 's', 't' to 'ᴛ', 'u' to 'ᴜ', 'v' to 'ᴠ', 'w' to 'ᴡ', 'x' to 'x',
        'y' to 'ʏ', 'z' to 'ᴢ'
    )

    private val UPSIDE_DOWN_MAP: Map<Char, String> = mapOf(
        'a' to "ɐ", 'b' to "q", 'c' to "ɔ", 'd' to "p", 'e' to "ǝ", 'f' to "ɟ",
        'g' to "ƃ", 'h' to "ɥ", 'i' to "ᴉ", 'j' to "ɾ", 'k' to "ʞ", 'l' to "l",
        'm' to "ɯ", 'n' to "u", 'o' to "o", 'p' to "d", 'q' to "b", 'r' to "ɹ",
        's' to "s", 't' to "ʇ", 'u' to "n", 'v' to "ʌ", 'w' to "ʍ", 'x' to "x",
        'y' to "ʎ", 'z' to "z",
        'A' to "∀", 'B' to "𐐒", 'C' to "Ɔ", 'D' to "ᗡ", 'E' to "Ǝ", 'F' to "Ⅎ",
        'G' to "פ", 'H' to "H", 'I' to "I", 'J' to "ſ", 'K' to "ʞ", 'L' to "˥",
        'M' to "W", 'N' to "N", 'O' to "O", 'P' to "Ԁ", 'Q' to "Q", 'R' to "ᴚ",
        'S' to "S", 'T' to "┴", 'U' to "∩", 'V' to "Λ", 'W' to "M", 'X' to "X",
        'Y' to "⅄", 'Z' to "Z",
        '1' to "Ɩ", '2' to "ᄅ", '3' to "Ɛ", '4' to "ㄣ", '5' to "ϛ",
        '6' to "9", '7' to "ㄥ", '8' to "8", '9' to "6", '0' to "0",
        '.' to "˙", ',' to "'", '?' to "¿", '!' to "¡"
    )

    private fun codePointStr(cp: Int): String = String(Character.toChars(cp))

    fun transform(input: String, style: FancyFontStyle): String {
        if (style == FancyFontStyle.NORMAL || input.isEmpty()) return input
        val sb = StringBuilder(input.length * 2)
        for (ch in input) {
            sb.append(transformChar(ch, style))
        }
        return if (style == FancyFontStyle.UPSIDE_DOWN && input.length > 1) {
            sb.reverse().toString()
        } else {
            sb.toString()
        }
    }

    fun transformChar(ch: Char, style: FancyFontStyle): String {
        if (style == FancyFontStyle.NORMAL) return ch.toString()
        return when (style) {
            FancyFontStyle.NORMAL -> ch.toString()
            FancyFontStyle.SERIF_BOLD -> mapRange(ch, 0x1D400, 0x1D41A, 0x1D7CE)
            FancyFontStyle.SERIF_ITALIC -> when (ch) {
                'h' -> "ℎ"
                else -> mapRange(ch, 0x1D434, 0x1D44E, null)
            }
            FancyFontStyle.SERIF_BOLD_ITALIC -> mapRange(ch, 0x1D468, 0x1D482, null)
            FancyFontStyle.SANS_BOLD -> mapRange(ch, 0x1D5D4, 0x1D5EE, 0x1D7EC)
            FancyFontStyle.SCRIPT_BOLD -> mapRange(ch, 0x1D4D0, 0x1D4EA, null)
            FancyFontStyle.FRAKTUR_BOLD -> mapRange(ch, 0x1D56C, 0x1D586, null)
            FancyFontStyle.DOUBLE_STRUCK -> when (ch) {
                'C' -> "ℂ"
                'H' -> "ℍ"
                'N' -> "ℕ"
                'P' -> "ℙ"
                'Q' -> "ℚ"
                'R' -> "ℝ"
                'Z' -> "ℤ"
                else -> mapRange(ch, 0x1D538, 0x1D552, 0x1D7D8)
            }
            FancyFontStyle.MONOSPACE -> mapRange(ch, 0x1D670, 0x1D68A, 0x1D7F6)
            FancyFontStyle.SMALL_CAPS -> {
                val lower = ch.lowercaseChar()
                SMALL_CAPS_MAP[lower]?.toString() ?: ch.toString()
            }
            FancyFontStyle.CIRCLED -> when (ch) {
                in 'A'..'Z' -> codePointStr(0x24B6 + (ch - 'A'))
                in 'a'..'z' -> codePointStr(0x24D0 + (ch - 'a'))
                '0' -> "⓪"
                in '1'..'9' -> codePointStr(0x2460 + (ch - '1'))
                else -> ch.toString()
            }
            FancyFontStyle.SQUARED -> when (ch) {
                in 'A'..'Z' -> codePointStr(0x1F130 + (ch - 'A'))
                in 'a'..'z' -> codePointStr(0x1F130 + (ch - 'a'))
                else -> ch.toString()
            }
            FancyFontStyle.FULLWIDTH -> when (ch) {
                ' ' -> "\u3000"
                in '!'..'~' -> codePointStr(0xFF01 + (ch - '!'))
                else -> ch.toString()
            }
            FancyFontStyle.UPSIDE_DOWN -> UPSIDE_DOWN_MAP[ch] ?: ch.toString()
        }
    }

    private fun mapRange(ch: Char, upperStart: Int, lowerStart: Int, digitStart: Int?): String {
        return when (ch) {
            in 'A'..'Z' -> codePointStr(upperStart + (ch - 'A'))
            in 'a'..'z' -> codePointStr(lowerStart + (ch - 'a'))
            in '0'..'9' -> if (digitStart != null) codePointStr(digitStart + (ch - '0')) else ch.toString()
            else -> ch.toString()
        }
    }

    fun preview(style: FancyFontStyle): String = transform("Fancy Text 123", style)
}
