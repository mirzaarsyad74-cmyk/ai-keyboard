package com.supakeyboard.neuralkey.ime.keyboard

object KeyboardLayouts {

    val numberRow: List<KeyDefinition> = listOf(
        KeyDefinition("1"),
        KeyDefinition("2"),
        KeyDefinition("3"),
        KeyDefinition("4"),
        KeyDefinition("5"),
        KeyDefinition("6"),
        KeyDefinition("7"),
        KeyDefinition("8"),
        KeyDefinition("9"),
        KeyDefinition("0")
    )

    val qwertyRows: List<List<KeyDefinition>> = listOf(
        listOf(
            KeyDefinition("q", secondaryText = "1", longPressChars = listOf("1")),
            KeyDefinition("w", secondaryText = "2", longPressChars = listOf("2")),
            KeyDefinition("e", secondaryText = "3", longPressChars = listOf("3", "è", "é", "ê", "ë")),
            KeyDefinition("r", secondaryText = "4", longPressChars = listOf("4")),
            KeyDefinition("t", secondaryText = "5", longPressChars = listOf("5")),
            KeyDefinition("y", secondaryText = "6", longPressChars = listOf("6")),
            KeyDefinition("u", secondaryText = "7", longPressChars = listOf("7", "ù", "ú", "û", "ü")),
            KeyDefinition("i", secondaryText = "8", longPressChars = listOf("8", "ì", "í", "î", "ï")),
            KeyDefinition("o", secondaryText = "9", longPressChars = listOf("9", "ò", "ó", "ô", "ö")),
            KeyDefinition("p", secondaryText = "0", longPressChars = listOf("0"))
        ),
        listOf(
            KeyDefinition("", type = KeyType.SPACER, weight = 0.5f),
            KeyDefinition("a", longPressChars = listOf("@", "à", "á", "â", "ä")),
            KeyDefinition("s", longPressChars = listOf("$", "ß", "ś", "š")),
            KeyDefinition("d"),
            KeyDefinition("f"),
            KeyDefinition("g"),
            KeyDefinition("h"),
            KeyDefinition("j"),
            KeyDefinition("k"),
            KeyDefinition("l"),
            KeyDefinition("", type = KeyType.SPACER, weight = 0.5f)
        ),
        listOf(
            KeyDefinition("⇧", type = KeyType.SHIFT, weight = 1.5f, isFunctional = true),
            KeyDefinition("z"),
            KeyDefinition("x"),
            KeyDefinition("c", longPressChars = listOf("ç", "©")),
            KeyDefinition("v"),
            KeyDefinition("b"),
            KeyDefinition("n", longPressChars = listOf("ñ")),
            KeyDefinition("m"),
            KeyDefinition("⌫", type = KeyType.BACKSPACE, weight = 1.5f, isFunctional = true)
        ),
        listOf(
            KeyDefinition("?123", type = KeyType.SYMBOLS_TOGGLE, weight = 1.3f, isFunctional = true),
            KeyDefinition("😊", type = KeyType.EMOJI, weight = 0.9f, isFunctional = true),
            KeyDefinition("🌐", type = KeyType.SWITCH_IME, weight = 0.9f, isFunctional = true),
            KeyDefinition("space", type = KeyType.SPACE, weight = 4.2f),
            KeyDefinition(".", type = KeyType.PERIOD, weight = 0.9f, longPressChars = listOf(",", "?", "!", "'", "\"", ":", ";", "@", "/")),
            KeyDefinition("↵", type = KeyType.ENTER, weight = 1.8f, isFunctional = true)
        )
    )

    val symbolsRowsPage1: List<List<KeyDefinition>> = listOf(
        listOf(
            KeyDefinition("1"),
            KeyDefinition("2"),
            KeyDefinition("3"),
            KeyDefinition("4"),
            KeyDefinition("5"),
            KeyDefinition("6"),
            KeyDefinition("7"),
            KeyDefinition("8"),
            KeyDefinition("9"),
            KeyDefinition("0")
        ),
        listOf(
            KeyDefinition("", type = KeyType.SPACER, weight = 0.5f),
            KeyDefinition("@"),
            KeyDefinition("#"),
            KeyDefinition("$"),
            KeyDefinition("%"),
            KeyDefinition("&"),
            KeyDefinition("-"),
            KeyDefinition("+"),
            KeyDefinition("("),
            KeyDefinition(")"),
            KeyDefinition("", type = KeyType.SPACER, weight = 0.5f)
        ),
        listOf(
            KeyDefinition("=\\<", type = KeyType.SYMBOLS_PAGE_TOGGLE, weight = 1.5f, isFunctional = true),
            KeyDefinition("*"),
            KeyDefinition("\""),
            KeyDefinition("'"),
            KeyDefinition(":"),
            KeyDefinition(";"),
            KeyDefinition("!"),
            KeyDefinition("?"),
            KeyDefinition("⌫", type = KeyType.BACKSPACE, weight = 1.5f, isFunctional = true)
        ),
        listOf(
            KeyDefinition("ABC", type = KeyType.SYMBOLS_TOGGLE, weight = 1.4f, isFunctional = true),
            KeyDefinition(",", type = KeyType.COMMA, weight = 1.0f),
            KeyDefinition("space", type = KeyType.SPACE, weight = 4.8f),
            KeyDefinition("/", weight = 1.0f),
            KeyDefinition("↵", type = KeyType.ENTER, weight = 1.8f, isFunctional = true)
        )
    )

    val symbolsRowsPage2: List<List<KeyDefinition>> = listOf(
        listOf(
            KeyDefinition("~"),
            KeyDefinition("`"),
            KeyDefinition("|"),
            KeyDefinition("•"),
            KeyDefinition("√"),
            KeyDefinition("π"),
            KeyDefinition("÷"),
            KeyDefinition("×"),
            KeyDefinition("¶"),
            KeyDefinition("∆")
        ),
        listOf(
            KeyDefinition("", type = KeyType.SPACER, weight = 0.5f),
            KeyDefinition("£"),
            KeyDefinition("¥"),
            KeyDefinition("€"),
            KeyDefinition("¢"),
            KeyDefinition("^"),
            KeyDefinition("°"),
            KeyDefinition("="),
            KeyDefinition("{"),
            KeyDefinition("}"),
            KeyDefinition("", type = KeyType.SPACER, weight = 0.5f)
        ),
        listOf(
            KeyDefinition("?123", type = KeyType.SYMBOLS_PAGE_TOGGLE, weight = 1.5f, isFunctional = true),
            KeyDefinition("\\"),
            KeyDefinition("["),
            KeyDefinition("]"),
            KeyDefinition("<"),
            KeyDefinition(">"),
            KeyDefinition("«"),
            KeyDefinition("»"),
            KeyDefinition("⌫", type = KeyType.BACKSPACE, weight = 1.5f, isFunctional = true)
        ),
        listOf(
            KeyDefinition("ABC", type = KeyType.SYMBOLS_TOGGLE, weight = 1.4f, isFunctional = true),
            KeyDefinition("_", weight = 1.0f),
            KeyDefinition("space", type = KeyType.SPACE, weight = 4.8f),
            KeyDefinition("…", weight = 1.0f),
            KeyDefinition("↵", type = KeyType.ENTER, weight = 1.8f, isFunctional = true)
        )
    )

    val numericKeypad: List<List<KeyDefinition>> = listOf(
        listOf(KeyDefinition("1"), KeyDefinition("2"), KeyDefinition("3"), KeyDefinition("⌫", type = KeyType.BACKSPACE, isFunctional = true)),
        listOf(KeyDefinition("4"), KeyDefinition("5"), KeyDefinition("6"), KeyDefinition("-")),
        listOf(KeyDefinition("7"), KeyDefinition("8"), KeyDefinition("9"), KeyDefinition(".")),
        listOf(
            KeyDefinition("ABC", type = KeyType.SYMBOLS_TOGGLE, isFunctional = true),
            KeyDefinition("0"),
            KeyDefinition(",", type = KeyType.COMMA),
            KeyDefinition("↵", type = KeyType.ENTER, isFunctional = true)
        )
    )

    val phoneKeypad: List<List<KeyDefinition>> = listOf(
        listOf(KeyDefinition("1"), KeyDefinition("2"), KeyDefinition("3")),
        listOf(KeyDefinition("4"), KeyDefinition("5"), KeyDefinition("6")),
        listOf(KeyDefinition("7"), KeyDefinition("8"), KeyDefinition("9")),
        listOf(KeyDefinition("*"), KeyDefinition("0"), KeyDefinition("#")),
        listOf(
            KeyDefinition("ABC", type = KeyType.SYMBOLS_TOGGLE, weight = 1.0f, isFunctional = true),
            KeyDefinition("+", weight = 1.0f),
            KeyDefinition("⌫", type = KeyType.BACKSPACE, weight = 1.0f, isFunctional = true)
        )
    )

    val azertyRows: List<List<KeyDefinition>> = listOf(
        listOf(
            KeyDefinition("a", secondaryText = "1", longPressChars = listOf("1", "à", "â")),
            KeyDefinition("z", secondaryText = "2", longPressChars = listOf("2")),
            KeyDefinition("e", secondaryText = "3", longPressChars = listOf("3", "é", "è", "ê", "ë")),
            KeyDefinition("r", secondaryText = "4", longPressChars = listOf("4")),
            KeyDefinition("t", secondaryText = "5", longPressChars = listOf("5")),
            KeyDefinition("y", secondaryText = "6", longPressChars = listOf("6")),
            KeyDefinition("u", secondaryText = "7", longPressChars = listOf("7", "ù", "û", "ü")),
            KeyDefinition("i", secondaryText = "8", longPressChars = listOf("8", "î", "ï")),
            KeyDefinition("o", secondaryText = "9", longPressChars = listOf("9", "ô")),
            KeyDefinition("p", secondaryText = "0", longPressChars = listOf("0"))
        ),
        listOf(
            KeyDefinition("q"), KeyDefinition("s"), KeyDefinition("d"), KeyDefinition("f"), KeyDefinition("g"),
            KeyDefinition("h"), KeyDefinition("j"), KeyDefinition("k"), KeyDefinition("l"), KeyDefinition("m")
        ),
        listOf(
            KeyDefinition("⇧", type = KeyType.SHIFT, weight = 1.5f, isFunctional = true),
            KeyDefinition("w"), KeyDefinition("x"), KeyDefinition("c", longPressChars = listOf("ç")),
            KeyDefinition("v"), KeyDefinition("b"), KeyDefinition("n"),
            KeyDefinition("⌫", type = KeyType.BACKSPACE, weight = 1.5f, isFunctional = true)
        ),
        qwertyRows[3]
    )

    val qwertzRows: List<List<KeyDefinition>> = listOf(
        listOf(
            KeyDefinition("q", secondaryText = "1", longPressChars = listOf("1")),
            KeyDefinition("w", secondaryText = "2", longPressChars = listOf("2")),
            KeyDefinition("e", secondaryText = "3", longPressChars = listOf("3")),
            KeyDefinition("r", secondaryText = "4", longPressChars = listOf("4")),
            KeyDefinition("t", secondaryText = "5", longPressChars = listOf("5")),
            KeyDefinition("z", secondaryText = "6", longPressChars = listOf("6")),
            KeyDefinition("u", secondaryText = "7", longPressChars = listOf("7", "ü")),
            KeyDefinition("i", secondaryText = "8", longPressChars = listOf("8")),
            KeyDefinition("o", secondaryText = "9", longPressChars = listOf("9", "ö")),
            KeyDefinition("p", secondaryText = "0", longPressChars = listOf("0"))
        ),
        qwertyRows[1].map {
            if (it.primaryText == "a") it.copy(longPressChars = listOf("ä", "@"))
            else if (it.primaryText == "s") it.copy(longPressChars = listOf("ß", "$"))
            else it
        },
        listOf(
            KeyDefinition("⇧", type = KeyType.SHIFT, weight = 1.5f, isFunctional = true),
            KeyDefinition("y"), KeyDefinition("x"), KeyDefinition("c"), KeyDefinition("v"),
            KeyDefinition("b"), KeyDefinition("n"), KeyDefinition("m"),
            KeyDefinition("⌫", type = KeyType.BACKSPACE, weight = 1.5f, isFunctional = true)
        ),
        qwertyRows[3]
    )

    val arabicRows: List<List<KeyDefinition>> = listOf(
        listOf("ض", "ص", "ث", "ق", "ف", "غ", "ع", "ه", "خ", "ح", "ج").map { KeyDefinition(it) },
        listOf("ش", "س", "ي", "ب", "ل", "ا", "ت", "ن", "م", "ك", "ط").map { KeyDefinition(it) },
        listOf(
            KeyDefinition("ئ"), KeyDefinition("ء"), KeyDefinition("ؤ"), KeyDefinition("ر"),
            KeyDefinition("لا"), KeyDefinition("ى"), KeyDefinition("ة"), KeyDefinition("و"),
            KeyDefinition("ز"), KeyDefinition("ظ"),
            KeyDefinition("⌫", type = KeyType.BACKSPACE, weight = 1.4f, isFunctional = true)
        ),
        listOf(
            KeyDefinition("?123", type = KeyType.SYMBOLS_TOGGLE, weight = 1.3f, isFunctional = true),
            KeyDefinition("😊", type = KeyType.EMOJI, weight = 0.9f, isFunctional = true),
            KeyDefinition("🌐", type = KeyType.SWITCH_IME, weight = 0.9f, isFunctional = true),
            KeyDefinition("space", type = KeyType.SPACE, weight = 4.2f),
            KeyDefinition("،", type = KeyType.CHARACTER, weight = 0.9f, longPressChars = listOf(".", "؟", "!")),
            KeyDefinition("↵", type = KeyType.ENTER, weight = 1.8f, isFunctional = true)
        )
    )

    val russianRows: List<List<KeyDefinition>> = listOf(
        listOf("й", "ц", "у", "к", "е", "н", "г", "ш", "щ", "з", "х").map { KeyDefinition(it) },
        listOf("ф", "ы", "в", "а", "п", "р", "о", "л", "д", "ж", "э").map { KeyDefinition(it) },
        listOf(
            KeyDefinition("⇧", type = KeyType.SHIFT, weight = 1.3f, isFunctional = true),
            KeyDefinition("я"), KeyDefinition("ч"), KeyDefinition("с"), KeyDefinition("м"),
            KeyDefinition("и"), KeyDefinition("т"), KeyDefinition("ь"), KeyDefinition("б"), KeyDefinition("ю"),
            KeyDefinition("⌫", type = KeyType.BACKSPACE, weight = 1.3f, isFunctional = true)
        ),
        qwertyRows[3]
    )

    fun forScript(script: com.supakeyboard.neuralkey.ime.typing.KeyboardScriptLayout): List<List<KeyDefinition>> {
        return when (script) {
            com.supakeyboard.neuralkey.ime.typing.KeyboardScriptLayout.QWERTY -> qwertyRows
            com.supakeyboard.neuralkey.ime.typing.KeyboardScriptLayout.AZERTY -> azertyRows
            com.supakeyboard.neuralkey.ime.typing.KeyboardScriptLayout.QWERTZ -> qwertzRows
            com.supakeyboard.neuralkey.ime.typing.KeyboardScriptLayout.ARABIC -> arabicRows
            com.supakeyboard.neuralkey.ime.typing.KeyboardScriptLayout.RUSSIAN -> russianRows
        }
    }
}
