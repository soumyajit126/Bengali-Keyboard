package com.example.banglakeyboard.transliteration

/**
 * Context-aware suggestion engine unifying:
 * - Text shortcut expansions (e.g. dhn -> ধন্যবাদ)
 * - Personal user dictionary words
 * - Bengali phonetic candidates (in PHONETIC mode)
 * - English prefix completions & lightweight offline typo autocorrect (in ENGLISH mode)
 * - Bigram next-word predictions when composing buffer is empty
 */
class SuggestionEngine(
    private val phoneticEngine: PhoneticEngine = PhoneticEngine()
) {
    companion object {
        private val ENGLISH_AUTOCORRECT_MAP: Map<String, String> = mapOf(
            "teh" to "the",
            "hte" to "the",
            "adn" to "and",
            "taht" to "that",
            "waht" to "what",
            "woudl" to "would",
            "coudl" to "could",
            "shoudl" to "should",
            "recieve" to "receive",
            "beleive" to "believe",
            "thnaks" to "thanks",
            "thnak" to "thank",
            "hellp" to "hello",
            "helo" to "hello",
            "todya" to "today",
            "tommorow" to "tomorrow",
            "tmrw" to "tomorrow",
            "dont" to "don't",
            "cant" to "can't",
            "wont" to "won't",
            "didnt" to "didn't",
            "isnt" to "isn't",
            "im" to "I'm",
            "ive" to "I've",
            "youre" to "you're",
            "freind" to "friend",
            "mornign" to "morning",
            "nigth" to "night",
            "mesage" to "message",
            "phoen" to "phone",
            "keybaord" to "keyboard",
            "benglai" to "Bengali",
            "banglaa" to "Bangla"
        )
    }

    fun getSuggestionsForPhonetic(
        composingText: String,
        personalWords: Map<String, List<String>>,
        shortcuts: Map<String, String>,
        previousWord: String?,
        convertDigits: Boolean = true,
        limit: Int = 6
    ): List<String> {
        if (composingText.isEmpty()) {
            return getNextWordPredictions(previousWord, limit)
        }
        val lower = composingText.lowercase()
        val result = LinkedHashSet<String>()
        shortcuts[lower]?.let { result.add(it) }
        phoneticEngine.getCandidates(
            latinWord = composingText,
            personalWords = personalWords,
            convertDigits = convertDigits,
            limit = limit
        ).forEach { result.add(it) }
        return result.take(limit)
    }

    fun getSuggestionsForDirectBengali(
        currentWord: String,
        shortcuts: Map<String, String>,
        previousWord: String?,
        limit: Int = 6
    ): List<String> {
        if (currentWord.isEmpty()) {
            return getNextWordPredictions(previousWord, limit)
        }
        val result = LinkedHashSet<String>()
        shortcuts[currentWord]?.let { result.add(it) }
        BengaliDictionary.ENTRIES
            .asSequence()
            .filter { it.bengali.startsWith(currentWord) && it.bengali != currentWord }
            .sortedByDescending { it.frequency }
            .map { it.bengali }
            .distinct()
            .take(limit)
            .forEach { result.add(it) }
        if (result.isEmpty()) {
            return getNextWordPredictions(previousWord, limit)
        }
        return result.take(limit)
    }

    fun getSuggestionsForEnglish(
        composingText: String,
        shortcuts: Map<String, String>,
        previousWord: String?,
        autocorrectEnabled: Boolean = true,
        limit: Int = 6
    ): List<String> {
        if (composingText.isEmpty()) {
            return getNextWordPredictions(previousWord, limit)
        }
        val lower = composingText.lowercase()
        val result = LinkedHashSet<String>()
        shortcuts[lower]?.let { result.add(it) }
        if (autocorrectEnabled) {
            getEnglishAutocorrect(composingText)?.let { result.add(it) }
        }
        result.add(composingText)
        BengaliDictionary.lookupEnglishPrefix(lower, limit = limit).forEach { result.add(it) }
        // Also surface top Bengali match for effortless mixed typing
        BengaliDictionary.lookupExact(lower).firstOrNull()?.let { result.add(it) }
        return result.take(limit)
    }

    /**
     * Returns an offline typo correction for English words when unambiguous.
     */
    fun getEnglishAutocorrect(word: String): String? {
        if (word.length < 2) return null
        val lower = word.lowercase()
        if (BengaliDictionary.ENGLISH_WORDS.contains(lower)) return null

        val mapped = ENGLISH_AUTOCORRECT_MAP[lower]
        if (mapped != null) {
            return if (word.first().isUpperCase() && mapped.first().isLowerCase()) {
                mapped.replaceFirstChar { it.uppercase() }
            } else {
                mapped
            }
        }

        // Adjacent transposition or single-char typo check against built-in English lexicon
        if (lower.length >= 4) {
            val best = BengaliDictionary.ENGLISH_WORDS.firstOrNull { candidate ->
                kotlin.math.abs(candidate.length - lower.length) <= 1 &&
                    isEditDistanceOneOrSwap(lower, candidate)
            }
            if (best != null) {
                return if (word.first().isUpperCase()) {
                    best.replaceFirstChar { it.uppercase() }
                } else {
                    best
                }
            }
        }
        return null
    }

    fun getNextWordPredictions(previousWord: String?, limit: Int = 6): List<String> {
        val clean = previousWord?.trim()?.trimEnd('।', '.', ',', '!', '?')
        if (!clean.isNullOrEmpty()) {
            BengaliDictionary.NEXT_WORD_BIGRAMS[clean]?.let { return it.take(limit) }
            BengaliDictionary.NEXT_WORD_BIGRAMS[clean.lowercase()]?.let { return it.take(limit) }
        }
        return listOf("আমি", "তুমি", "কেমন", "ভালো", "ধন্যবাদ", "বাংলা")
    }

    private fun isEditDistanceOneOrSwap(a: String, b: String): Boolean {
        if (a == b) return false
        val lenA = a.length
        val lenB = b.length
        if (lenA == lenB) {
            val diffs = mutableListOf<Int>()
            for (i in 0 until lenA) {
                if (a[i] != b[i]) diffs.add(i)
                if (diffs.size > 2) return false
            }
            return diffs.size == 1 || (diffs.size == 2 &&
                diffs[1] == diffs[0] + 1 &&
                a[diffs[0]] == b[diffs[1]] &&
                a[diffs[1]] == b[diffs[0]])
        }
        val shorter = if (lenA < lenB) a else b
        val longer = if (lenA < lenB) b else a
        var i = 0
        var j = 0
        var skipped = false
        while (i < shorter.length && j < longer.length) {
            if (shorter[i] == longer[j]) {
                i++
                j++
            } else if (!skipped) {
                skipped = true
                j++
            } else {
                return false
            }
        }
        return true
    }
}
