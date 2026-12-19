package com.example.banglakeyboard.transliteration

/**
 * Scalable rule tables for Avro/Ridmik-compatible Bengali phonetic transliteration.
 * Longest-match greedy tokenization runs over [DIGITS], [CONSONANTS], [INDEPENDENT_VOWELS],
 * [KAR_SIGNS], and special diacritics.
 */
object PhoneticRules {
    const val HASANTA = "\u09CD"
    const val CHANDRABINDU = "\u0981"
    const val ANUSVARA = "\u0982"
    const val VISARGA = "\u0983"
    const val KHANDA_TA = "\u09CE"
    const val DANDA = "\u0964"
    const val ZWNJ = "\u200C"
    const val ZWJ = "\u200D"

    val DIGITS: Map<Char, String> = mapOf(
        '0' to "০", '1' to "১", '2' to "২", '3' to "৩", '4' to "৪",
        '5' to "৫", '6' to "৬", '7' to "৭", '8' to "৮", '9' to "৯"
    )

    // Independent vowels when starting a syllable or following another vowel
    val INDEPENDENT_VOWELS: Map<String, String> = mapOf(
        "o" to "অ",
        "a" to "আ",
        "aa" to "আ",
        "A" to "আ",
        "i" to "ই",
        "I" to "ঈ",
        "ee" to "ঈ",
        "ii" to "ঈ",
        "u" to "উ",
        "U" to "ঊ",
        "oo" to "উ",
        "uu" to "ঊ",
        "rri" to "ঋ",
        "ri" to "ঋ",
        "e" to "এ",
        "oi" to "ঐ",
        "OI" to "ঐ",
        "O" to "ও",
        "ou" to "ঔ",
        "OU" to "ঔ"
    )

    // Dependent vowel signs (kar) when attached directly after a consonant
    val KAR_SIGNS: Map<String, String> = mapOf(
        "o" to "",       // inherent vowel (e.g., ko -> ক, bhalo handled via 'O' / dict)
        "a" to "া",
        "aa" to "া",
        "A" to "া",
        "i" to "ি",
        "I" to "ী",
        "ee" to "ী",
        "ii" to "ী",
        "u" to "ু",
        "U" to "ূ",
        "oo" to "ূ",
        "uu" to "ূ",
        "rri" to "ৃ",
        "e" to "ে",
        "oi" to "ৈ",
        "OI" to "ৈ",
        "O" to "ো",
        "ou" to "ৌ",
        "OU" to "ৌ"
    )

    // Consonant tokens sorted longest-first during matching
    val CONSONANTS: Map<String, String> = mapOf(
        // Multi-char conjunct & special shortcuts
        "kSh" to "ক্ষ",
        "ksh" to "ক্ষ",
        "kkh" to "ক্ষ",
        "jNG" to "জ্ঞ",
        "GG" to "জ্ঞ",
        "ngg" to "ঙ্গ",
        "nch" to "ঞ্চ",
        "njh" to "ঞ্ঝ",
        "nT" to "ণ্ট",
        "nD" to "ণ্ড",
        "shch" to "শ্চ",
        "ShT" to "ষ্ট",
        "ShTh" to "ষ্ঠ",
        "chh" to "ছ",
        "t,," to KHANDA_TA,
        "NG" to "ঞ",
        "Ng" to "ঙ",
        "ng" to ANUSVARA,
        "kh" to "খ",
        "gh" to "ঘ",
        "ch" to "চ",
        "jh" to "ঝ",
        "Th" to "ঠ",
        "Dh" to "ঢ",
        "th" to "থ",
        "dh" to "ধ",
        "ph" to "ফ",
        "bh" to "ভ",
        "sh" to "শ",
        "Sh" to "ষ",
        "Rh" to "ঢ়",
        "rr" to "র",
        "k" to "ক",
        "g" to "গ",
        "c" to "চ",
        "j" to "জ",
        "J" to "য",
        "T" to "ট",
        "D" to "ড",
        "N" to "ণ",
        "t" to "ত",
        "d" to "দ",
        "n" to "ন",
        "p" to "প",
        "f" to "ফ",
        "b" to "ব",
        "v" to "ভ",
        "m" to "ম",
        "z" to "য",
        "Z" to "য",
        "r" to "র",
        "l" to "ল",
        "S" to "শ",
        "s" to "স",
        "h" to "হ",
        "R" to "ড়",
        "y" to "য়",
        "Y" to "য়",
        "w" to "ও"
    )

    // Special consonant tokens that do NOT take a following hasanta when doubled
    val NO_AUTO_HASANTA_TOKENS: Set<String> = setOf(ANUSVARA, VISARGA, KHANDA_TA, CHANDRABINDU)

    // Common valid Bengali conjunct pairs (used to insert hasanta between consecutive consonants)
    val CONJUNCT_FOLLOWERS: Set<String> = setOf(
        "য", "র", "ল", "ব", "ম", "ন", "ণ", "ত", "থ", "দ", "ধ", "ক", "খ", "গ", "ঘ",
        "চ", "ছ", "জ", "ঝ", "ট", "ঠ", "ড", "ঢ", "প", "ফ", "ভ", "শ", "ষ", "স", "হ"
    )

    // Consonants that naturally form a cluster when typed consecutively in Bengali Latin transliteration
    val COMMON_CLUSTERS: Set<String> = setOf(
        "ক্ক", "ক্ট", "ক্ত", "ক্র", "ক্ল", "ক্ষ", "ক্স", "ক্ম", "ক্য", "ক্ব",
        "গ্ধ", "গ্ন", "গ্ম", "গ্য", "গ্র", "গ্ল", "গ্ব",
        "ঘ্ন", "ঘ্য", "ঘ্র",
        "ঙ্ক", "ঙ্ক্ষ", "ঙ্খ", "ঙ্গ", "ঙ্ঘ",
        "চ্চ", "চ্ছ", "চ্ছ্ব", "চ্ঞ", "চ্য",
        "জ্জ", "জ্ঝ", "জ্ঞ", "জ্ব", "জ্য", "জ্র",
        "ঞ্চ", "ঞ্ছ", "ঞ্জ", "ঞ্ঝ",
        "ট্ট", "ট্ব", "ট্ম", "ট্য", "ট্র",
        "ড্ড", "ড্য", "ড্র",
        "ণ্ট", "ণ্ঠ", "ণ্ড", "ণ্ণ", "ণ্ম", "ণ্য", "ণ্ব",
        "ত্ত", "ত্ত্ব", "ত্থ", "ত্ন", "ত্ম", "ত্য", "ত্র", "ত্ব",
        "থ্য", "থ্র", "থ্ব",
        "দ্দ", "দ্ধ", "দ্ব", "দ্ভ", "দ্ম", "দ্য", "দ্র",
        "ধ্ন", "ধ্ম", "ধ্য", "ধ্র", "ধ্ব",
        "ন্ট", "ন্ঠ", "ন্ড", "ন্ত", "ন্ত্ব", "ন্ত্র", "ন্থ", "ন্দ", "ন্দ্ব", "ন্দ্র", "ন্ধ", "ন্ন", "ন্ব", "ন্ম", "ন্য", "ন্স", "ন্র",
        "প্ট", "প্ত", "প্ন", "প্প", "প্য", "প্র", "প্ল", "প্স",
        "ফ্র", "ফ্ল", "ফ্য",
        "ব্জ", "ব্দ", "ব্ধ", "ব্ব", "ব্য", "ব্র", "ব্ল",
        "ভ্য", "ভ্র", "ভ্ল",
        "ম্ন", "ম্প", "ম্ফ", "ম্ব", "ম্ভ", "ম্ভ্র", "ম্ম", "ম্য", "ম্র", "ম্ল",
        "ল্ক", "ল্গ", "ল্ট", "ল্ড", "ল্প", "ল্ফ", "ল্ব", "ল্ম", "ল্য", "ল্ল",
        "শ্চ", "শ্ছ", "শ্ন", "শ্ব", "শ্ম", "শ্য", "শ্র", "শ্ল",
        "ষ্ক", "ষ্ক্র", "ষ্ট", "ষ্ঠ", "ষ্ণ", "ষ্প", "ষ্ফ", "ষ্ব", "ষ্ম", "ষ্য",
        "স্ক", "স্ক্র", "স্খ", "স্ট", "স্ত", "স্থ", "স্ন", "স্প", "স্ফ", "স্ব", "স্ম", "স্য", "স্র", "স্ল",
        "হ্ণ", "হ্ন", "হ্ব", "হ্ম", "হ্য", "হ্র", "হ্ল",
        // Reph common forms
        "র্ক", "র্খ", "র্গ", "র্ঘ", "র্চ", "র্জ", "র্ট", "র্ড", "র্ণ", "র্ত", "র্থ", "র্দ", "র্ধ", "র্ন", "র্প", "র্ব", "র্ভ", "র্ম", "র্য", "র্ল", "র্শ", "র্ষ", "র্স", "র্হ"
    )

    // Ordered token keys (longest first) for greedy scanning
    val SORTED_CONSONANT_KEYS: List<String> = CONSONANTS.keys.sortedByDescending { it.length }
    val SORTED_VOWEL_KEYS: List<String> = INDEPENDENT_VOWELS.keys.sortedByDescending { it.length }

    // Direct Bengali alternate characters for long-press popups
    val PHONETIC_VARIANTS: Map<String, List<String>> = mapOf(
        "o" to listOf("অ", "ও", "া"),
        "a" to listOf("আ", "া", "অ"),
        "i" to listOf("ই", "ঈ", "ি", "ী"),
        "u" to listOf("উ", "ঊ", "ু", "ূ"),
        "e" to listOf("এ", "ৈ", "ে", "ঐ"),
        "s" to listOf("স", "শ", "ষ"),
        "t" to listOf("ত", "ট", "থ", "ঠ", "ৎ"),
        "d" to listOf("দ", "ড", "ধ", "ঢ"),
        "n" to listOf("ন", "ণ", "ং", "ঙ", "ঞ"),
        "r" to listOf("র", "ড়", "ঢ়", "ঋ"),
        "j" to listOf("জ", "য", "ঝ"),
        "k" to listOf("ক", "খ", "ক্ষ"),
        "g" to listOf("গ", "ঘ", "জ্ঞ"),
        "p" to listOf("প", "ফ"),
        "b" to listOf("ব", "ভ"),
        "y" to listOf("য়", "য", "্য"),
        "z" to listOf("য", "জ", "্য"),
        "." to listOf("।", ".", "?", "!", ",", ":", ";", "—")
    )

    // Alternative rule outputs to enrich candidate chips for ambiguous Roman tokens
    val AMBIGUOUS_REPLACEMENTS: List<Pair<String, String>> = listOf(
        "স" to "শ",
        "শ" to "স",
        "শ" to "ষ",
        "ন" to "ণ",
        "ত" to "ট",
        "দ" to "ড",
        "থ" to "ঠ",
        "ধ" to "ঢ",
        "ি" to "ী",
        "ী" to "ি",
        "ু" to "ূ",
        "ূ" to "ু",
        "জ" to "য",
        "র" to "ড়"
    )
}
