package com.example.banglakeyboard.ime

import com.example.banglakeyboard.data.DirectBengaliLayoutStyle
import com.example.banglakeyboard.data.InputMode

enum class KeyType {
    CHAR,
    SHIFT,
    BACKSPACE,
    ENTER,
    SPACE,
    SYMBOLS,
    LANGUAGE,
    EMOJI,
    PERIOD
}

enum class KeyboardLayer {
    ALPHA,
    SYMBOLS_1,
    SYMBOLS_2
}

enum class KeyboardPanel {
    KEYS,
    EMOJI,
    CLIPBOARD,
    VOICE
}

data class KeySpec(
    val label: String,
    val output: String = label,
    val hint: String? = null,
    val type: KeyType = KeyType.CHAR,
    val weight: Float = 1f,
    val alternatives: List<String> = emptyList()
)

object KeyboardLayouts {

    val NUMBER_ROW_EN = listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0")
        .map { KeySpec(label = it, output = it) }

    val NUMBER_ROW_BN = listOf(
        KeySpec("১", "১", hint = "1"),
        KeySpec("২", "২", hint = "2"),
        KeySpec("৩", "৩", hint = "3"),
        KeySpec("৪", "৪", hint = "4"),
        KeySpec("৫", "৫", hint = "5"),
        KeySpec("৬", "৬", hint = "6"),
        KeySpec("৭", "৭", hint = "7"),
        KeySpec("৮", "৮", hint = "8"),
        KeySpec("৯", "৯", hint = "9"),
        KeySpec("০", "০", hint = "0")
    )

    private fun phoneticHints(ch: String): String? = when (ch) {
        "q" -> "ক"
        "w" -> "ও"
        "e" -> "ে"
        "r" -> "র"
        "t" -> "ত"
        "y" -> "য়"
        "u" -> "ু"
        "i" -> "ি"
        "o" -> "অ"
        "p" -> "প"
        "a" -> "া"
        "s" -> "স"
        "d" -> "দ"
        "f" -> "ফ"
        "g" -> "গ"
        "h" -> "হ"
        "j" -> "জ"
        "k" -> "ক"
        "l" -> "ল"
        "z" -> "য"
        "x" -> "ক্স"
        "c" -> "চ"
        "v" -> "ভ"
        "b" -> "ব"
        "n" -> "ন"
        "m" -> "ম"
        else -> null
    }

    private fun enAlternatives(ch: String): List<String> = when (ch) {
        "q" -> listOf("1")
        "w" -> listOf("2")
        "e" -> listOf("3", "é", "è")
        "r" -> listOf("4")
        "t" -> listOf("5")
        "y" -> listOf("6")
        "u" -> listOf("7", "ú", "ü")
        "i" -> listOf("8", "í")
        "o" -> listOf("9", "ó", "ö")
        "p" -> listOf("0")
        "a" -> listOf("@", "á", "à", "â")
        "s" -> listOf("š", "$")
        "n" -> listOf("ñ")
        "c" -> listOf("ç")
        else -> emptyList()
    }

    private fun phoneticAlternatives(ch: String): List<String> = when (ch) {
        "a" -> listOf("আ", "া", "A")
        "i" -> listOf("ই", "ঈ", "ি", "ী", "I")
        "u" -> listOf("উ", "ঊ", "ু", "ূ", "U")
        "e" -> listOf("এ", "ঐ", "ে", "ৈ")
        "o" -> listOf("অ", "ও", "ো", "O")
        "t" -> listOf("ট", "ঠ", "থ", "ৎ", "T")
        "d" -> listOf("ড", "ঢ", "ধ", "D")
        "n" -> listOf("ণ", "ং", "ঙ", "ঞ", "N")
        "s" -> listOf("শ", "ষ", "S")
        "r" -> listOf("ড়", "ঢ়", "ঋ", "R")
        "j" -> listOf("য", "ঝ", "জ্ঞ")
        "k" -> listOf("খ", "ক্ষ")
        "g" -> listOf("ঘ", "জ্ঞ")
        "p" -> listOf("ফ")
        "b" -> listOf("ভ")
        else -> emptyList()
    }

    fun getRows(
        mode: InputMode,
        layer: KeyboardLayer,
        shifted: Boolean,
        convertPeriodToDanda: Boolean,
        directLayoutStyle: DirectBengaliLayoutStyle = DirectBengaliLayoutStyle.PROBHAT,
        spacebarSwipeEnabled: Boolean = true
    ): List<List<KeySpec>> {
        val arrows = if (spacebarSwipeEnabled) "‹  " to "  ›" else "" to ""
        return when (layer) {
            KeyboardLayer.SYMBOLS_1 -> symbolsLayer1(
                bengaliDigits = mode == InputMode.DIRECT || mode == InputMode.PHONETIC,
                arrows = arrows
            )
            KeyboardLayer.SYMBOLS_2 -> symbolsLayer2(
                bengaliMode = mode == InputMode.DIRECT,
                arrows = arrows
            )
            KeyboardLayer.ALPHA -> when (mode) {
                InputMode.ENGLISH -> englishRows(shifted, arrows)
                InputMode.PHONETIC -> phoneticRows(shifted, convertPeriodToDanda, arrows)
                InputMode.DIRECT -> when (directLayoutStyle) {
                    DirectBengaliLayoutStyle.PROBHAT -> directProbhatRows(shifted, arrows)
                    DirectBengaliLayoutStyle.ALPHABETIC -> directAlphabeticRows(shifted, arrows)
                }
            }
        }
    }

    private fun englishRows(shifted: Boolean, arrows: Pair<String, String>): List<List<KeySpec>> {
        fun alphaRow(chars: String) = chars.map { c ->
            val low = c.toString()
            val disp = if (shifted) low.uppercase() else low
            KeySpec(label = disp, output = disp, type = KeyType.CHAR, alternatives = enAlternatives(low))
        }
        return listOf(
            alphaRow("qwertyuiop"),
            alphaRow("asdfghjkl"),
            listOf(KeySpec("⇧", type = KeyType.SHIFT, weight = 1.4f)) +
                alphaRow("zxcvbnm") +
                listOf(KeySpec("⌫", type = KeyType.BACKSPACE, weight = 1.4f)),
            bottomRow(
                symbolLabel = "?123",
                commaOutput = ",",
                periodOutput = ".",
                periodAlts = listOf("?", "!", ";", ":", "—", "'"),
                spaceLabel = "${arrows.first}SK · EN${arrows.second}"
            )
        )
    }

    private fun phoneticRows(
        shifted: Boolean,
        convertPeriodToDanda: Boolean,
        arrows: Pair<String, String>
    ): List<List<KeySpec>> {
        fun alphaRow(chars: String) = chars.map { c ->
            val low = c.toString()
            val disp = if (shifted) low.uppercase() else low
            KeySpec(
                label = disp,
                output = disp,
                hint = phoneticHints(low),
                type = KeyType.CHAR,
                alternatives = phoneticAlternatives(low)
            )
        }
        val periodLabel = if (convertPeriodToDanda) "।" else "."
        return listOf(
            alphaRow("qwertyuiop"),
            alphaRow("asdfghjkl"),
            listOf(KeySpec("⇧", type = KeyType.SHIFT, weight = 1.4f)) +
                alphaRow("zxcvbnm") +
                listOf(KeySpec("⌫", type = KeyType.BACKSPACE, weight = 1.4f)),
            bottomRow(
                symbolLabel = "?১২৩",
                commaOutput = ",",
                periodOutput = periodLabel,
                periodAlts = listOf(".", "।", "?", "!", ";", ":", "—"),
                spaceLabel = "${arrows.first}SK · বাংলা (Phonetic)${arrows.second}"
            )
        )
    }

    /**
     * MODE C (Layout 1: Probhat-inspired Direct Bengali Letter Layout)
     * Complete access to all 11 স্বরবর্ণ, 39 ব্যঞ্জনবর্ণ/signs, 10 কার চিহ্ন,
     * hasanta (্), ফলা (্য ্র ্ব ্ম ্ল), রেফ (র্), and common যুক্তাক্ষর.
     */
    private fun directProbhatRows(shifted: Boolean, arrows: Pair<String, String>): List<List<KeySpec>> {
        if (!shifted) {
            val row1 = listOf(
                KeySpec("দ", "দ", hint = "ধ", alternatives = listOf("ধ", "দ্দ", "দ্ধ", "দ্র")),
                KeySpec("ূ", "ূ", hint = "ঊ", alternatives = listOf("ঊ", "ু", "উ", "ৃ", "ঋ")),
                KeySpec("ী", "ী", hint = "ঈ", alternatives = listOf("ঈ", "ি", "ই")),
                KeySpec("র", "র", hint = "ড়", alternatives = listOf("ড়", "ঢ়", "র্", "্র", "র‍্য")),
                KeySpec("ট", "ট", hint = "ঠ", alternatives = listOf("ঠ", "ট্ট", "ট্র")),
                KeySpec("ে", "ে", hint = "এ", alternatives = listOf("এ", "ৈ", "ঐ")),
                KeySpec("ু", "ু", hint = "উ", alternatives = listOf("উ", "ূ", "ঊ")),
                KeySpec("ি", "ি", hint = "ই", alternatives = listOf("ই", "ী", "ঈ")),
                KeySpec("ো", "ো", hint = "ও", alternatives = listOf("ও", "ৌ", "ঔ")),
                KeySpec("প", "প", hint = "ফ", alternatives = listOf("ফ", "প্র", "প্ল", "প্ত"))
            )
            val row2 = listOf(
                KeySpec("া", "া", hint = "আ", alternatives = listOf("আ", "অ")),
                KeySpec("স", "স", hint = "শ", alternatives = listOf("শ", "ষ", "স্ত", "স্থ", "স্ক", "স্ব")),
                KeySpec("ড", "ড", hint = "ঢ", alternatives = listOf("ঢ", "ড্র", "ড্ড")),
                KeySpec("ত", "ত", hint = "থ", alternatives = listOf("থ", "ৎ", "ত্র", "ত্ত", "ত্ম")),
                KeySpec("গ", "গ", hint = "ঘ", alternatives = listOf("ঘ", "গ্র", "গ্ধ", "গ্ন")),
                KeySpec("হ", "হ", hint = "ঃ", alternatives = listOf("ঃ", "হ্ন", "হ্ম", "হ্য")),
                KeySpec("জ", "জ", hint = "ঝ", alternatives = listOf("ঝ", "জ্ঞ", "জ্ব", "জ্জ")),
                KeySpec("ক", "ক", hint = "খ", alternatives = listOf("খ", "ক্ষ", "ক্ত", "ক্র", "ক্য")),
                KeySpec("ল", "ল", hint = "ল্ল", alternatives = listOf("ল্ল", "ল্প", "ল্ক", "ল্য"))
            )
            val row3 = listOf(
                KeySpec("⇧", type = KeyType.SHIFT, weight = 1.4f),
                KeySpec("য়", "য়", hint = "য", alternatives = listOf("য", "্য", "য়")),
                KeySpec("শ", "শ", hint = "ষ", alternatives = listOf("ষ", "শ্র", "শ্চ", "শ্ব")),
                KeySpec("চ", "চ", hint = "ছ", alternatives = listOf("ছ", "চ্চ", "চ্ছ")),
                KeySpec("অ", "অ", hint = "আ", alternatives = listOf("আ", "ই", "ঈ", "উ", "ঊ", "ঋ", "এ", "ঐ", "ও", "ঔ")),
                KeySpec("ব", "ব", hint = "ভ", alternatives = listOf("ভ", "ব্র", "্ব", "ব্য", "ব্দ")),
                KeySpec("ন", "ন", hint = "ণ", alternatives = listOf("ণ", "ন্ত", "ন্দ", "ন্ধ", "ন্ন", "ন্য")),
                KeySpec("ম", "ম", hint = "ং", alternatives = listOf("ং", "ঁ", "ম্প", "ম্ব", "ম্ম", "্ম")),
                KeySpec("⌫", type = KeyType.BACKSPACE, weight = 1.4f)
            )
            val row4 = bottomRow(
                symbolLabel = "যুক্ত/১২৩",
                commaOutput = "্",
                commaLabel = "্",
                commaAlts = listOf(",", "্য", "্র", "্ব", "্ম", "র্", "ঁ", "ং", "ঃ", "ৎ", "়"),
                periodOutput = "।",
                periodAlts = listOf(".", "?", "!", ",", ":", ";", "—"),
                spaceLabel = "${arrows.first}SK · বাংলা (Letters)${arrows.second}"
            )
            return listOf(row1, row2, row3, row4)
        } else {
            val row1 = listOf(
                KeySpec("ধ", "ধ", alternatives = listOf("ধ্য", "ধ্র", "ধ্ব")),
                KeySpec("ঊ", "ঊ"),
                KeySpec("ঈ", "ঈ"),
                KeySpec("ড়", "ড়", hint = "ঢ়", alternatives = listOf("ঢ়", "র্", "্র")),
                KeySpec("ঠ", "ঠ"),
                KeySpec("ঐ", "ঐ", hint = "ৈ", alternatives = listOf("ৈ", "এ")),
                KeySpec("উ", "উ", alternatives = listOf("ু")),
                KeySpec("ই", "ই", alternatives = listOf("ি")),
                KeySpec("ঔ", "ঔ", hint = "ৌ", alternatives = listOf("ৌ", "ও")),
                KeySpec("ফ", "ফ", alternatives = listOf("ফ্র", "ফ্ল"))
            )
            val row2 = listOf(
                KeySpec("আ", "আ"),
                KeySpec("ষ", "ষ", alternatives = listOf("ষ্ট", "ষ্ঠ", "ষ্ণ", "ষ্ক")),
                KeySpec("ঢ", "ঢ"),
                KeySpec("থ", "থ", hint = "ৎ", alternatives = listOf("ৎ")),
                KeySpec("ঘ", "ঘ", alternatives = listOf("ঘ্র", "ঘ্ন")),
                KeySpec("ঃ", "ঃ", hint = "হ", alternatives = listOf("হ")),
                KeySpec("ঝ", "ঝ", hint = "ঞ", alternatives = listOf("ঞ", "ঞ্জ", "ঞ্চ")),
                KeySpec("খ", "খ", hint = "ক্ষ", alternatives = listOf("ক্ষ")),
                KeySpec("ঙ", "ঙ", hint = "ঙ্গ", alternatives = listOf("ঙ্গ", "ঙ্ক"))
            )
            val row3 = listOf(
                KeySpec("⇧", type = KeyType.SHIFT, weight = 1.4f),
                KeySpec("য", "য", hint = "্য", alternatives = listOf("্য", "য়")),
                KeySpec("ঋ", "ঋ", hint = "ৃ", alternatives = listOf("ৃ")),
                KeySpec("ছ", "ছ"),
                KeySpec("ঞ", "ঞ", hint = "জ্ঞ", alternatives = listOf("জ্ঞ")),
                KeySpec("ভ", "ভ", alternatives = listOf("ভ্র", "ভ্য")),
                KeySpec("ণ", "ণ", alternatives = listOf("ণ্ড", "ণ্ট", "ণ্ণ")),
                KeySpec("ঁ", "ঁ", hint = "ং", alternatives = listOf("ং", "ঃ")),
                KeySpec("⌫", type = KeyType.BACKSPACE, weight = 1.4f)
            )
            val row4 = bottomRow(
                symbolLabel = "যুক্ত/১২৩",
                commaOutput = "ো",
                commaLabel = "ো",
                commaAlts = listOf("ে", "ৈ", "ৌ", "ৃ", "্", ","),
                periodOutput = "?",
                periodAlts = listOf("।", ".", "!", ","),
                spaceLabel = "${arrows.first}SK · বাংলা (Shift)${arrows.second}"
            )
            return listOf(row1, row2, row3, row4)
        }
    }

    /**
     * MODE C (Layout 2: বর্ণমালা / Alphabetical Bengali Letter Layout)
     * Primary layer displays consonants in classic ক-বর্গ, চ-বর্গ, ট-বর্গ, ত-বর্গ, প-বর্গ order.
     * Shift layer displays all 11 স্বরবর্ণ + all 10 কার চিহ্ন + ফলা/রেফ/হসন্ত.
     */
    private fun directAlphabeticRows(shifted: Boolean, arrows: Pair<String, String>): List<List<KeySpec>> {
        if (!shifted) {
            val row1 = listOf(
                KeySpec("ক", "ক", hint = "খ", alternatives = listOf("খ", "ক্ষ", "ক্ত", "ক্র")),
                KeySpec("গ", "গ", hint = "ঘ", alternatives = listOf("ঘ", "ঙ্গ", "গ্র")),
                KeySpec("চ", "চ", hint = "ছ", alternatives = listOf("ছ", "চ্চ", "চ্ছ")),
                KeySpec("জ", "জ", hint = "ঝ", alternatives = listOf("ঝ", "জ্ঞ", "ঞ্জ")),
                KeySpec("ট", "ট", hint = "ঠ", alternatives = listOf("ঠ", "ট্ট", "ট্র")),
                KeySpec("ড", "ড", hint = "ঢ", alternatives = listOf("ঢ", "ড়", "ঢ়")),
                KeySpec("ণ", "ণ", hint = "ন", alternatives = listOf("ণ্ড", "ণ্ট", "ন্ন")),
                KeySpec("ত", "ত", hint = "থ", alternatives = listOf("থ", "ৎ", "ত্র", "ত্ত")),
                KeySpec("দ", "দ", hint = "ধ", alternatives = listOf("ধ", "ন্দ", "দ্ধ")),
                KeySpec("ন", "ন", hint = "ন্ত", alternatives = listOf("ন্ত", "ন্দ", "ন্ধ", "ন্য"))
            )
            val row2 = listOf(
                KeySpec("প", "প", hint = "ফ", alternatives = listOf("ফ", "প্র", "প্ল")),
                KeySpec("ব", "ব", hint = "ভ", alternatives = listOf("ভ", "্ব", "ব্র", "ব্য")),
                KeySpec("ম", "ম", hint = "ং", alternatives = listOf("ং", "ম্প", "ম্ব", "্ম")),
                KeySpec("য", "য", hint = "য়", alternatives = listOf("য়", "্য")),
                KeySpec("র", "র", hint = "র্", alternatives = listOf("র্", "্র", "ড়", "ঢ়")),
                KeySpec("ল", "ল", hint = "ল্ল", alternatives = listOf("ল্ল", "ল্প", "্ল")),
                KeySpec("শ", "শ", hint = "ষ", alternatives = listOf("ষ", "স", "শ্র")),
                KeySpec("স", "স", hint = "স্ত", alternatives = listOf("স্ত", "স্থ", "স্ক")),
                KeySpec("হ", "হ", hint = "ঃ", alternatives = listOf("ঃ", "হ্ন", "হ্ম"))
            )
            val row3 = listOf(
                KeySpec("⇧", type = KeyType.SHIFT, weight = 1.35f),
                KeySpec("া", "া", hint = "আ"),
                KeySpec("ি", "ি", hint = "ই"),
                KeySpec("ী", "ী", hint = "ঈ"),
                KeySpec("ু", "ু", hint = "উ"),
                KeySpec("ূ", "ূ", hint = "ঊ"),
                KeySpec("ে", "ে", hint = "এ"),
                KeySpec("ো", "ো", hint = "ও"),
                KeySpec("⌫", type = KeyType.BACKSPACE, weight = 1.35f)
            )
            val row4 = bottomRow(
                symbolLabel = "যুক্ত/১২৩",
                commaOutput = "্",
                commaLabel = "্",
                commaAlts = listOf("্য", "্র", "্ব", "্ম", "র্", "ঁ", "ং", "ঃ", "ৎ", ","),
                periodOutput = "।",
                periodAlts = listOf(".", "?", "!", ",", ":", ";", "—"),
                spaceLabel = "${arrows.first}SK · বাংলা (বর্ণমালা)${arrows.second}"
            )
            return listOf(row1, row2, row3, row4)
        } else {
            val row1 = listOf("অ", "আ", "ই", "ঈ", "উ", "ঊ", "ঋ", "এ", "ঐ", "ও")
                .map { KeySpec(it, it, alternatives = if (it == "ও") listOf("ঔ", "ৌ") else emptyList()) }
            val row2 = listOf("ঔ", "খ", "ঘ", "ঙ", "ছ", "ঝ", "ঞ", "ঠ", "ঢ", "থ")
                .map { KeySpec(it, it) }
            val row3 = listOf(
                KeySpec("⇧", type = KeyType.SHIFT, weight = 1.35f),
                KeySpec("ধ", "ধ"),
                KeySpec("ফ", "ফ"),
                KeySpec("ভ", "ভ"),
                KeySpec("ষ", "ষ"),
                KeySpec("ড়", "ড়"),
                KeySpec("ঢ়", "ঢ়"),
                KeySpec("য়", "য়"),
                KeySpec("⌫", type = KeyType.BACKSPACE, weight = 1.35f)
            )
            val row4 = bottomRow(
                symbolLabel = "যুক্ত/১২৩",
                commaOutput = "ৃ",
                commaLabel = "ৃ",
                commaAlts = listOf("ৈ", "ৌ", "ঁ", "ং", "ঃ", "ৎ", "্"),
                periodOutput = "?",
                periodAlts = listOf("।", ".", "!", ","),
                spaceLabel = "${arrows.first}SK · স্বরবর্ণ${arrows.second}"
            )
            return listOf(row1, row2, row3, row4)
        }
    }

    private fun symbolsLayer1(bengaliDigits: Boolean, arrows: Pair<String, String>): List<List<KeySpec>> {
        val nums = if (bengaliDigits) listOf("১", "২", "৩", "৪", "৫", "৬", "৭", "৮", "৯", "০")
        else listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0")
        val row1 = nums.map { KeySpec(it, it) }
        val row2 = listOf("@", "#", "৳", "₹", "_", "&", "-", "+", "(", ")")
            .map { KeySpec(it, it, alternatives = if (it == "৳") listOf("$", "€", "£") else emptyList()) }
        val row3 = listOf(KeySpec(if (bengaliDigits) "যুক্ত" else "=<", type = KeyType.SYMBOLS, weight = 1.4f)) +
            listOf("*", "\"", "'", ":", ";", "!", "?").map { KeySpec(it, it) } +
            listOf(KeySpec("⌫", type = KeyType.BACKSPACE, weight = 1.4f))
        val row4 = bottomRow(
            symbolLabel = "ABC",
            commaOutput = ",",
            periodOutput = if (bengaliDigits) "।" else ".",
            periodAlts = listOf(".", "।", "…", "/"),
            spaceLabel = "${arrows.first}Symbols${arrows.second}"
        )
        return listOf(row1, row2, row3, row4)
    }

    private fun symbolsLayer2(bengaliMode: Boolean, arrows: Pair<String, String>): List<List<KeySpec>> {
        if (bengaliMode) {
            // Dedicated Bengali conjunct (যুক্তাক্ষর), ফলা & রেফ panel!
            val row1 = listOf("ক্ষ", "জ্ঞ", "ত্র", "শ্র", "ক্ত", "ন্ত", "ন্দ", "ন্ধ", "ম্প", "ম্ব").map { KeySpec(it, it) }
            val row2 = listOf("স্ত", "স্থ", "স্ক", "ষ্ট", "ষ্ঠ", "ল্প", "ল্ল", "ন্ন", "ম্ম", "ত্ত").map { KeySpec(it, it) }
            val row3 = listOf(KeySpec("১২৩", type = KeyType.SYMBOLS, weight = 1.4f)) +
                listOf("্য", "্র", "্ব", "্ম", "র্", "ৎ", "ঃ").map { KeySpec(it, it) } +
                listOf(KeySpec("⌫", type = KeyType.BACKSPACE, weight = 1.4f))
            val row4 = bottomRow(
                symbolLabel = "কখ",
                commaOutput = "ঁ",
                commaLabel = "ঁ",
                commaAlts = listOf("ং", "ঃ", "়", "্", "৷"),
                periodOutput = "।",
                periodAlts = listOf("৷", ".", "?", "!", "—"),
                spaceLabel = "${arrows.first}যুক্তাক্ষর ও ফলা${arrows.second}"
            )
            return listOf(row1, row2, row3, row4)
        }

        val row1 = listOf("~", "`", "|", "•", "√", "π", "÷", "×", "¶", "∆").map { KeySpec(it, it) }
        val row2 = listOf("£", "¢", "€", "¥", "^", "°", "=", "{", "}", "\\").map { KeySpec(it, it) }
        val row3 = listOf(KeySpec("?123", type = KeyType.SYMBOLS, weight = 1.4f)) +
            listOf("%", "©", "®", "™", "✓", "[", "]").map { KeySpec(it, it) } +
            listOf(KeySpec("⌫", type = KeyType.BACKSPACE, weight = 1.4f))
        val row4 = bottomRow(
            symbolLabel = "ABC",
            commaOutput = "<",
            periodOutput = ">",
            periodAlts = listOf("।", ".", "—", "…"),
            spaceLabel = "${arrows.first}More${arrows.second}"
        )
        return listOf(row1, row2, row3, row4)
    }

    private fun bottomRow(
        symbolLabel: String,
        commaOutput: String,
        commaLabel: String = commaOutput,
        commaAlts: List<String> = emptyList(),
        periodOutput: String,
        periodAlts: List<String> = emptyList(),
        spaceLabel: String
    ): List<KeySpec> = listOf(
        KeySpec(symbolLabel, type = KeyType.SYMBOLS, weight = 1.35f),
        KeySpec(commaLabel, output = commaOutput, type = KeyType.CHAR, weight = 0.85f, alternatives = commaAlts),
        KeySpec(
            label = "😊",
            output = "😊",
            type = KeyType.EMOJI,
            weight = 0.9f,
            alternatives = listOf("😂", "❤️", "🙏", "👍", "🥰", "😭", "🔥")
        ),
        KeySpec(spaceLabel, output = " ", type = KeyType.SPACE, weight = 3.7f),
        KeySpec(periodOutput, output = periodOutput, type = KeyType.PERIOD, weight = 0.85f, alternatives = periodAlts),
        KeySpec("↵", type = KeyType.ENTER, weight = 1.35f)
    )
}
