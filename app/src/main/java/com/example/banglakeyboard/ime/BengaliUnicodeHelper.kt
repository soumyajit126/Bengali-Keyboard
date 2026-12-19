package com.example.banglakeyboard.ime

/**
 * Unicode-aware helpers for Bengali conjuncts, vowel signs (কার), phola/reph, ZWJ/ZWNJ,
 * and UTF-16 surrogate pairs (emojis).
 */
object BengaliUnicodeHelper {
    private const val HASANTA = '\u09CD'
    private const val ZWJ = '\u200D'
    private const val ZWNJ = '\u200C'

    /**
     * Computes how many UTF-16 code units should be deleted by a single Backspace tap
     * so emojis never split into broken surrogates and dangling ZWJ/ZWNJ joiners are cleaned up.
     *
     * For Bengali conjuncts (e.g. ক + ্ + ত = ক্ত), deleting the last consonant removes 'ত'
     * along with the dangling trailing hasanta only if the user backspaces again, OR keeps editing
     * predictable and fast:
     *   - Emoji surrogate pair -> 2
     *   - Trailing ZWJ/ZWNJ + preceding char -> 2 (or 3 if preceding is surrogate pair)
     *   - Single Bengali char / vowel sign / combining mark -> 1
     */
    fun backspaceDeleteLength(textBeforeCursor: String): Int {
        if (textBeforeCursor.isEmpty()) return 0
        val lastIdx = textBeforeCursor.length - 1
        val last = textBeforeCursor[lastIdx]

        // 1. UTF-16 surrogate pair (e.g. emoji)
        if (last.isLowSurrogate() && lastIdx > 0 && textBeforeCursor[lastIdx - 1].isHighSurrogate()) {
            return 2
        }

        // 2. Trailing zero-width joiner / non-joiner — remove joiner and character before it together
        if ((last == ZWJ || last == ZWNJ) && lastIdx > 0) {
            val prev = textBeforeCursor[lastIdx - 1]
            return if (prev.isLowSurrogate() && lastIdx > 1 && textBeforeCursor[lastIdx - 2].isHighSurrogate()) 3 else 2
        }

        // 3. Explicit hasanta immediately after ZWJ/ZWNJ (e.g., র‍্য sequences like র + ZWJ + ্ + য)
        if (last == HASANTA && lastIdx > 0 && (textBeforeCursor[lastIdx - 1] == ZWJ || textBeforeCursor[lastIdx - 1] == ZWNJ)) {
            return 2
        }

        return 1
    }

    /**
     * Returns whether the character immediately before the cursor is a Bengali Unicode character.
     */
    fun isBengaliChar(ch: Char): Boolean {
        return ch in '\u0980'..'\u09FF' || ch == '\u0964' || ch == '\u0965'
    }
}
