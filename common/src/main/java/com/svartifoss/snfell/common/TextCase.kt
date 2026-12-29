package com.svartifoss.snfell.common

/**
 * How the title/artist text should be cased on screen, independent of whatever case the playing
 * app actually reports.
 *
 * Deliberately not folded into a face's composition or into [WatchTypography.TextSpec]'s
 * consumers directly - it lives beside the other per-element typography controls and is applied
 * the same way: a default of [NORMAL] preserves whatever a face already does to its own text (a
 * curated face that hardcodes `.uppercase()` for a micro-caps look keeps that look untouched),
 * and only a value the user actually chose overrides it. [apply] runs last, after any such
 * face-authored transform, so the user's choice is always the final word.
 */
enum class TextCase(val preferenceValue: String) {
    NORMAL("normal"),
    UPPERCASE("uppercase"),
    LOWERCASE("lowercase"),
    TITLE_CASE("title_case"),
    /** Only the first letter capital: "Like a sentence". */
    SENTENCE("sentence"),
    /** Every other letter capital, starting low: "aLtErNaTiNg". */
    ALTERNATING("alternating"),
    /** Each letter in the other case: "sWAP". */
    INVERTED("inverted");

    fun apply(text: String): String = when (this) {
        NORMAL -> text
        UPPERCASE -> text.uppercase()
        LOWERCASE -> text.lowercase()
        TITLE_CASE -> text.lowercase().replace(TITLE_CASE_WORD_START) { match ->
            match.groupValues[1] + match.groupValues[2] + match.groupValues[3].uppercase()
        }
        SENTENCE -> text.lowercase().let { lower ->
            val first = lower.indexOfFirst(Char::isLetter)
            if (first < 0) lower
            else lower.substring(0, first) + lower.substring(first, first + 1).uppercase() +
                    lower.substring(first + 1)
        }
        ALTERNATING -> buildString(text.length) {
            var upper = false
            for (character in text) {
                if (character.isLetter()) {
                    append(if (upper) character.uppercaseChar() else character.lowercaseChar())
                    upper = !upper
                } else {
                    append(character)
                }
            }
        }
        INVERTED -> buildString(text.length) {
            for (character in text) {
                append(when {
                    character.isUpperCase() -> character.lowercaseChar()
                    character.isLowerCase() -> character.uppercaseChar()
                    else -> character
                })
            }
        }
    }

    companion object {
        private val TITLE_CASE_WORD_START = Regex("""(^|\s+)([^\p{L}\s]*)(\p{L})""")

        fun fromPreference(value: String?): TextCase =
                entries.firstOrNull { it.preferenceValue == value } ?: NORMAL
    }
}
