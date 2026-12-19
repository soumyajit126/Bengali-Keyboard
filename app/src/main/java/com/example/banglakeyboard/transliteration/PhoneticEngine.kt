package com.example.banglakeyboard.transliteration

/**
 * Scalable rule-based Bengali phonetic transliteration engine.
 * Supports:
 * - Greedy longest-match syllable & consonant cluster parsing
 * - Independent vowels vs kar signs
 * - Conjunct consonants (যুক্তবর্ণ) and automatic hasanta insertion
 * - Reph (র্), phola (্য, ্র, ্ব, ্ম), chandrabindu (^), anusvara (ng), visarga (:), khanda ta (t,,)
 * - Bengali digits (0-9 -> ০-৯) and optional Bengali danda (. -> ।)
 * - Multi-candidate generation combining dictionary matches, rule-based output, and phonetic variants
 */
class PhoneticEngine {

    /**
     * Transliterates a single Roman token (or mixed string containing spaces/punctuation)
     * into Bengali Unicode using the full rule table.
     */
    fun transliterate(input: String, convertDigits: Boolean = true, convertDanda: Boolean = false): String {
        if (input.isEmpty()) return ""
        val result = StringBuilder()
        var i = 0
        var prevWasConsonant = false
        var prevConsonantText = ""
        var prevWasRephCandidate = false

        while (i < input.length) {
            val ch = input[i]

            // Handle whitespace and punctuation boundaries
            if (ch.isWhitespace()) {
                result.append(ch)
                prevWasConsonant = false
                prevConsonantText = ""
                prevWasRephCandidate = false
                i++
                continue
            }

            // Explicit diacritics
            if (ch == '^') {
                result.append(PhoneticRules.CHANDRABINDU)
                prevWasConsonant = false
                prevConsonantText = ""
                prevWasRephCandidate = false
                i++
                continue
            }
            if (ch == ':') {
                result.append(PhoneticRules.VISARGA)
                prevWasConsonant = false
                prevConsonantText = ""
                prevWasRephCandidate = false
                i++
                continue
            }
            if (ch == ',' && i + 1 < input.length && input[i + 1] == ',') {
                result.append(PhoneticRules.HASANTA)
                prevWasConsonant = true
                prevConsonantText = PhoneticRules.HASANTA
                prevWasRephCandidate = false
                i += 2
                continue
            }
            if (ch == '`' || ch == '_') {
                result.append(PhoneticRules.ZWNJ)
                prevWasConsonant = false
                prevConsonantText = ""
                prevWasRephCandidate = false
                i++
                continue
            }
            if (convertDanda && ch == '.') {
                result.append(PhoneticRules.DANDA)
                prevWasConsonant = false
                prevConsonantText = ""
                prevWasRephCandidate = false
                i++
                continue
            }
            if (ch.isDigit()) {
                result.append(if (convertDigits) PhoneticRules.DIGITS[ch] ?: ch else ch)
                prevWasConsonant = false
                prevConsonantText = ""
                prevWasRephCandidate = false
                i++
                continue
            }
            if (!ch.isLetter()) {
                result.append(ch)
                prevWasConsonant = false
                prevConsonantText = ""
                prevWasRephCandidate = false
                i++
                continue
            }

            // Try matching a consonant token (longest first)
            val consMatch = matchToken(input, i, PhoneticRules.SORTED_CONSONANT_KEYS)
            val vowelMatch = matchToken(input, i, PhoneticRules.SORTED_VOWEL_KEYS)

            // Special handling for 'ng' at end of syllable vs 'ngo'/'nga'
            val preferConsonant = when {
                consMatch == null -> false
                vowelMatch == null -> true
                consMatch.length > vowelMatch.length -> true
                vowelMatch.length > consMatch.length -> false
                else -> true
            }

            if (preferConsonant && consMatch != null) {
                var banglaCons = PhoneticRules.CONSONANTS[consMatch]!!

                // Special case: 'w' after consonant acts as b-phola (্ব), otherwise 'ও'
                if (consMatch == "w" && prevWasConsonant && prevConsonantText !in PhoneticRules.NO_AUTO_HASANTA_TOKENS) {
                    result.append(PhoneticRules.HASANTA).append("ব")
                    prevWasConsonant = true
                    prevConsonantText = "ব"
                    prevWasRephCandidate = false
                    i += consMatch.length
                    continue
                }

                // Special case: 'y'/'Z'/'z' directly after a consonant forms y-phola (্য) when appropriate
                if ((consMatch == "Z" || (consMatch == "y" && prevWasConsonant && i > 0 && input[i - 1] != 'r' && input[i - 1] != 'y')) &&
                    prevWasConsonant && prevConsonantText !in PhoneticRules.NO_AUTO_HASANTA_TOKENS
                ) {
                    val candidateCluster = prevConsonantText + PhoneticRules.HASANTA + "য"
                    if (prevConsonantText == "র" || candidateCluster in PhoneticRules.COMMON_CLUSTERS) {
                        result.append(PhoneticRules.HASANTA).append("য")
                        prevWasConsonant = true
                        prevConsonantText = "য"
                        prevWasRephCandidate = false
                        i += consMatch.length
                        continue
                    }
                }

                // Special case: 'ng' followed by a vowel should expand to 'ঙ' (e.g. 'bongo' -> 'বঙ্গ' / 'shongi' -> 'সঙ্গী')
                if (consMatch == "ng" && i + consMatch.length < input.length) {
                    val nextChar = input[i + consMatch.length]
                    if (nextChar.lowercaseChar() in listOf('a', 'e', 'i', 'o', 'u')) {
                        banglaCons = "ঙ"
                    }
                }

                // Determine if a conjunct hasanta should join the previous consonant
                val canJoinConjunct = prevWasConsonant &&
                    prevConsonantText.isNotEmpty() &&
                    prevConsonantText !in PhoneticRules.NO_AUTO_HASANTA_TOKENS &&
                    banglaCons !in PhoneticRules.NO_AUTO_HASANTA_TOKENS &&
                    prevConsonantText != PhoneticRules.HASANTA

                if (canJoinConjunct) {
                    val pair = prevConsonantText + PhoneticRules.HASANTA + banglaCons
                    // Reph rule: previous consonant was 'r' and next is a consonant forming a cluster (e.g. kormo -> কর্ম)
                    val isReph = prevWasRephCandidate && banglaCons != "র" && banglaCons != "য়" && pair in PhoneticRules.COMMON_CLUSTERS
                    val isRPhola = banglaCons == "র" && pair in PhoneticRules.COMMON_CLUSTERS
                    if (isReph || isRPhola || pair in PhoneticRules.COMMON_CLUSTERS) {
                        result.append(PhoneticRules.HASANTA)
                    }
                }

                result.append(banglaCons)
                prevWasRephCandidate = (banglaCons == "র" && !prevWasConsonant)
                prevWasConsonant = banglaCons !in PhoneticRules.NO_AUTO_HASANTA_TOKENS
                prevConsonantText = banglaCons.lastOrNull()?.toString().orEmpty()
                i += consMatch.length
            } else if (vowelMatch != null) {
                val isLastToken = (i + vowelMatch.length == input.length) ||
                    !input[i + vowelMatch.length].isLetter()
                if (prevWasConsonant && prevConsonantText !in PhoneticRules.NO_AUTO_HASANTA_TOKENS) {
                    // Inherent 'o' at the end of a word often acts as o-kar ('ো') in colloquial words like bhalo/koro,
                    // handled via dictionary & candidates; rule engine outputs base form or o-kar for 'O'.
                    val kar = PhoneticRules.KAR_SIGNS[vowelMatch] ?: ""
                    result.append(kar)
                    // Keep natural clarity for 'oo' at end if user wants explicit ও
                    if (vowelMatch == "o" && isLastToken && prevConsonantText == "হ") {
                        // no extra change, base 'হ'
                    }
                } else {
                    result.append(PhoneticRules.INDEPENDENT_VOWELS[vowelMatch] ?: "")
                }
                prevWasConsonant = false
                prevConsonantText = ""
                prevWasRephCandidate = false
                i += vowelMatch.length
            } else {
                // Case-insensitive fallback for single uppercase letters not explicitly mapped
                val lowered = ch.lowercaseChar().toString()
                val fallbackCons = PhoneticRules.CONSONANTS[lowered]
                val fallbackVowel = PhoneticRules.INDEPENDENT_VOWELS[lowered]
                when {
                    fallbackCons != null -> {
                        result.append(fallbackCons)
                        prevWasConsonant = fallbackCons !in PhoneticRules.NO_AUTO_HASANTA_TOKENS
                        prevConsonantText = fallbackCons
                        prevWasRephCandidate = (fallbackCons == "র")
                    }
                    fallbackVowel != null -> {
                        if (prevWasConsonant && prevConsonantText !in PhoneticRules.NO_AUTO_HASANTA_TOKENS) {
                            result.append(PhoneticRules.KAR_SIGNS[lowered].orEmpty())
                        } else {
                            result.append(fallbackVowel)
                        }
                        prevWasConsonant = false
                        prevConsonantText = ""
                        prevWasRephCandidate = false
                    }
                    else -> {
                        result.append(ch)
                        prevWasConsonant = false
                        prevConsonantText = ""
                        prevWasRephCandidate = false
                    }
                }
                i++
            }
        }
        return result.toString()
    }

    /**
     * Generates ranked Bengali candidate suggestions for a single composing Latin word.
     * Priority:
     * 1. Personal user dictionary exact matches
     * 2. Built-in high-frequency lexicon exact matches
     * 3. Rule-based phonetic transliteration
     * 4. Rule-based variants (e.g., o-kar ending, s/sh/Sh swaps, i/ee swaps)
     * 5. Built-in prefix completions
     * 6. Original raw Latin token (for effortless Bengali-English mixed typing!)
     */
    fun getCandidates(
        latinWord: String,
        personalWords: Map<String, List<String>> = emptyMap(),
        convertDigits: Boolean = true,
        limit: Int = 6
    ): List<String> {
        if (latinWord.isBlank()) return emptyList()
        val ordered = LinkedHashSet<String>()
        val lower = latinWord.lowercase()

        // 1. Personal dictionary exact matches
        personalWords[lower]?.forEach { ordered.add(it) }

        // 2. Built-in dictionary exact matches
        BengaliDictionary.lookupExact(lower).forEach { ordered.add(it) }

        // 3. Rule-based transliteration
        val rulePrimary = transliterate(latinWord, convertDigits = convertDigits)
        if (rulePrimary.isNotBlank()) ordered.add(rulePrimary)

        // 4. Colloquial ending variants (e.g., trailing 'o' -> 'ো', 'e' -> 'ে')
        if (lower.endsWith("o") && lower.length >= 2 && rulePrimary.isNotEmpty() && !rulePrimary.endsWith("ো")) {
            val lastChar = rulePrimary.last()
            if (lastChar in '\u0995'..'\u09B9') {
                ordered.add(rulePrimary + "ো")
            }
        }

        // 5. Common ambiguous consonant/vowel swaps (only first 2 productive variants)
        if (ordered.size < limit) {
            for ((src, dst) in PhoneticRules.AMBIGUOUS_REPLACEMENTS) {
                if (rulePrimary.contains(src)) {
                    val alt = rulePrimary.replaceFirst(src, dst)
                    if (alt != rulePrimary && BengaliDictionary.BENGALI_FREQUENCY.containsKey(alt)) {
                        ordered.add(alt)
                    } else if (alt != rulePrimary && ordered.size < limit - 2) {
                        ordered.add(alt)
                    }
                    if (ordered.size >= limit - 1) break
                }
            }
        }

        // 6. Prefix matches from dictionary for faster typing
        if (ordered.size < limit) {
            BengaliDictionary.lookupPrefix(lower, limit = 3).forEach { ordered.add(it) }
        }

        // Always keep raw English token near the end for smooth Bengali-English mixed typing
        val list = ordered.take((limit - 1).coerceAtLeast(1)).toMutableList()
        if (latinWord.any { it.isLetter() } && !list.contains(latinWord)) {
            list.add(latinWord)
        }
        return list.take(limit)
    }

    /**
     * Convenience helper for multi-word phrase transliteration (e.g. "kemon acho" -> "কেমন আছো").
     * Uses dictionary exact match for each word first, then falls back to [transliterate].
     */
    fun transliteratePhrase(phrase: String): String {
        if (phrase.isBlank()) return phrase
        val regex = Regex("([A-Za-z0-9^:,`']+)|([^A-Za-z0-9^:,`']+)")
        return regex.findAll(phrase).joinToString("") { match ->
            val token = match.value
            if (token.any { it.isLetterOrDigit() }) {
                val dict = BengaliDictionary.lookupExact(token.lowercase()).firstOrNull()
                dict ?: transliterate(token)
            } else {
                token
            }
        }
    }

    private fun matchToken(input: String, index: Int, sortedKeys: List<String>): String? {
        for (key in sortedKeys) {
            if (index + key.length <= input.length &&
                input.regionMatches(index, key, 0, key.length, ignoreCase = false)
            ) {
                return key
            }
        }
        // Fallback case-insensitive check for multi-char keys when user didn't hold shift
        for (key in sortedKeys) {
            if (key.length >= 2 && index + key.length <= input.length &&
                input.regionMatches(index, key, 0, key.length, ignoreCase = true)
            ) {
                return key
            }
        }
        return null
    }
}
