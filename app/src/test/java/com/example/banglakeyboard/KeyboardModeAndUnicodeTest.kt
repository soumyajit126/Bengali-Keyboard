package com.example.banglakeyboard

import com.example.banglakeyboard.data.DirectBengaliLayoutStyle
import com.example.banglakeyboard.data.InputMode
import com.example.banglakeyboard.ime.BengaliUnicodeHelper
import com.example.banglakeyboard.ime.KeyType
import com.example.banglakeyboard.ime.KeyboardLayer
import com.example.banglakeyboard.ime.KeyboardLayouts
import com.example.banglakeyboard.transliteration.PhoneticEngine
import com.example.banglakeyboard.transliteration.SuggestionEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class KeyboardModeAndUnicodeTest {

    private fun collectAllOutputs(style: DirectBengaliLayoutStyle): Set<String> {
        val result = mutableSetOf<String>()
        val layers = listOf(KeyboardLayer.ALPHA, KeyboardLayer.SYMBOLS_1, KeyboardLayer.SYMBOLS_2)
        for (layer in layers) {
            for (shifted in listOf(false, true)) {
                val rows = KeyboardLayouts.getRows(
                    mode = InputMode.DIRECT,
                    layer = layer,
                    shifted = shifted,
                    convertPeriodToDanda = true,
                    directLayoutStyle = style,
                    spacebarSwipeEnabled = true
                )
                rows.flatten().forEach { key ->
                    if (key.type == KeyType.CHAR || key.type == KeyType.PERIOD) {
                        result.add(key.output)
                        result.addAll(key.alternatives)
                    }
                }
            }
        }
        return result
    }

    @Test
    fun modeCycleForwardAndBackwardMatchesExactOrder() {
        // Forward (swipe right): English -> Bengali Phonetic -> Direct Bengali -> English
        assertEquals(InputMode.PHONETIC, InputMode.ENGLISH.next())
        assertEquals(InputMode.DIRECT, InputMode.PHONETIC.next())
        assertEquals(InputMode.ENGLISH, InputMode.DIRECT.next())

        // Backward (swipe left): English -> Direct Bengali -> Bengali Phonetic -> English
        assertEquals(InputMode.DIRECT, InputMode.ENGLISH.previous())
        assertEquals(InputMode.PHONETIC, InputMode.DIRECT.previous())
        assertEquals(InputMode.ENGLISH, InputMode.PHONETIC.previous())
    }

    @Test
    fun modeLabelsAreClear() {
        assertEquals("EN", InputMode.ENGLISH.displayName)
        assertEquals("বাংলা (Phonetic)", InputMode.PHONETIC.displayName)
        assertEquals("বাংলা (Letters)", InputMode.DIRECT.displayName)
    }

    @Test
    fun spacebarLabelsReflectSwipeSetting() {
        val withSwipe = KeyboardLayouts.getRows(
            mode = InputMode.PHONETIC,
            layer = KeyboardLayer.ALPHA,
            shifted = false,
            convertPeriodToDanda = true,
            spacebarSwipeEnabled = true
        ).flatten().first { it.type == KeyType.SPACE }

        val withoutSwipe = KeyboardLayouts.getRows(
            mode = InputMode.PHONETIC,
            layer = KeyboardLayer.ALPHA,
            shifted = false,
            convertPeriodToDanda = true,
            spacebarSwipeEnabled = false
        ).flatten().first { it.type == KeyType.SPACE }

        assertTrue(withSwipe.label.contains("‹") && withSwipe.label.contains("›"))
        assertTrue(!withoutSwipe.label.contains("‹") && !withoutSwipe.label.contains("›"))
    }

    @Test
    fun bothDirectBengaliLayoutsCoverCompleteAlphabetAndSymbols() {
        val vowels = listOf("অ", "আ", "ই", "ঈ", "উ", "ঊ", "ঋ", "এ", "ঐ", "ও", "ঔ")
        val consonantsAndSigns = listOf(
            "ক", "খ", "গ", "ঘ", "ঙ",
            "চ", "ছ", "জ", "ঝ", "ঞ",
            "ট", "ঠ", "ড", "ঢ", "ণ",
            "ত", "থ", "দ", "ধ", "ন",
            "প", "ফ", "ব", "ভ", "ম",
            "য", "র", "ল", "শ", "ষ", "স", "হ",
            "ড়", "ঢ়", "য়", "ৎ", "ং", "ঃ", "ঁ"
        )
        val karSigns = listOf("া", "ি", "ী", "ু", "ূ", "ৃ", "ে", "ৈ", "ো", "ৌ")
        val numerals = listOf("০", "১", "২", "৩", "৪", "৫", "৬", "৭", "৮", "৯")
        val conjuncts = listOf("ক্ষ", "জ্ঞ", "ত্র", "শ্র", "ক্ত", "ন্ত", "ন্দ", "ন্ধ", "ম্প", "ম্ব", "স্ত")
        val pholas = listOf("্য", "্র", "্ব", "্ম", "র্", "্")

        for (style in DirectBengaliLayoutStyle.entries) {
            val outputs = collectAllOutputs(style)
            val missing = (vowels + consonantsAndSigns + karSigns + numerals + conjuncts + pholas)
                .filterNot { it in outputs }
            assertTrue("Style $style is missing characters: $missing", missing.isEmpty())
        }
    }

    @Test
    fun unicodeBackspaceHandlesEmojiZwjAndBengaliSafely() {
        assertEquals(0, BengaliUnicodeHelper.backspaceDeleteLength(""))
        assertEquals(2, BengaliUnicodeHelper.backspaceDeleteLength("আমি 😊"))
        assertEquals(2, BengaliUnicodeHelper.backspaceDeleteLength("র\u200D"))
        assertEquals(2, BengaliUnicodeHelper.backspaceDeleteLength("র\u200D\u09CD"))
        assertEquals(1, BengaliUnicodeHelper.backspaceDeleteLength("আমি"))
        assertEquals(1, BengaliUnicodeHelper.backspaceDeleteLength("বাংলাা"))
        assertTrue(BengaliUnicodeHelper.isBengaliChar('ক'))
        assertTrue(BengaliUnicodeHelper.isBengaliChar('।'))
        assertTrue(!BengaliUnicodeHelper.isBengaliChar('a'))
    }

    @Test
    fun englishAutocorrectFixesTyposAndPreservesValidWords() {
        val engine = SuggestionEngine()
        assertEquals("the", engine.getEnglishAutocorrect("teh"))
        assertEquals("The", engine.getEnglishAutocorrect("Teh"))
        assertEquals("receive", engine.getEnglishAutocorrect("recieve"))
        assertEquals("don't", engine.getEnglishAutocorrect("dont"))
        assertEquals("hello", engine.getEnglishAutocorrect("hellp"))
        assertNull(engine.getEnglishAutocorrect("hello"))
        assertNull(engine.getEnglishAutocorrect("a"))
    }

    @Test
    fun phoneticTransliterationCorePhrasesRemainIntact() {
        val phonetic = PhoneticEngine()
        assertEquals("আমি", phonetic.transliterate("ami"))
        assertEquals("বাংলা", phonetic.transliterate("bangla"))
        assertEquals("কেমন আছো", phonetic.transliteratePhrase("kemon acho"))
    }

    @Test
    fun emojiKeyWithEmojiExistsAcrossAllModes() {
        for (mode in InputMode.entries) {
            val rows = KeyboardLayouts.getRows(
                mode = mode,
                layer = KeyboardLayer.ALPHA,
                shifted = false,
                convertPeriodToDanda = true
            )
            val emojiKey = rows.flatten().firstOrNull { it.type == KeyType.EMOJI }
            assertTrue("Mode $mode should include an emoji key", emojiKey != null)
            assertEquals("😊", emojiKey!!.label)
            assertTrue("Emoji key should include quick-pick alternatives", emojiKey.alternatives.isNotEmpty())
        }
    }
}
