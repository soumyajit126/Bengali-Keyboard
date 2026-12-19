package com.example.banglakeyboard

import com.example.banglakeyboard.speech.BengaliTextPostProcessor
import com.example.banglakeyboard.transliteration.PhoneticEngine
import com.example.banglakeyboard.transliteration.SuggestionEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PhoneticEngineTest {
    private val engine = PhoneticEngine()
    private val suggestions = SuggestionEngine(engine)

    @Test
    fun testRequiredPhraseExamples() {
        assertEquals("আমি", engine.transliteratePhrase("ami"))
        assertEquals("তুমি", engine.transliteratePhrase("tumi"))
        assertEquals("বাংলা", engine.transliteratePhrase("bangla"))
        assertEquals("ভালো", engine.transliteratePhrase("bhalo"))
        assertEquals("আমার", engine.transliteratePhrase("amar"))
        assertEquals("কেমন আছো", engine.transliteratePhrase("kemon acho"))
        assertEquals("ধন্যবাদ", engine.transliteratePhrase("dhonnobad"))
        assertEquals("ভালোবাসা", engine.transliteratePhrase("bhalobasha"))
        assertEquals("শুভ সকাল", engine.transliteratePhrase("shubho shokal"))
    }

    @Test
    fun testRuleBasedConjunctsAndKarSigns() {
        assertEquals("ক", engine.transliterate("k"))
        assertEquals("কা", engine.transliterate("ka"))
        assertEquals("কি", engine.transliterate("ki"))
        assertEquals("কু", engine.transliterate("ku"))
        assertEquals("কে", engine.transliterate("ke"))
        assertEquals("কৈ", engine.transliterate("koi"))
        assertEquals("ক্ষ", engine.transliterate("ksh"))
        assertEquals("প্র", engine.transliterate("pr"))
        assertEquals("ত্র", engine.transliterate("tr"))
        assertEquals("১২৩৪", engine.transliterate("1234", convertDigits = true))
        assertEquals("1234", engine.transliterate("1234", convertDigits = false))
    }

    @Test
    fun testCandidatesIncludePersonalDictionaryAndEnglishToken() {
        val personal = mapOf("soumyajit" to listOf("সৌম্যজিৎ"))
        val cands = engine.getCandidates("soumyajit", personalWords = personal)
        assertEquals("সৌম্যজিৎ", cands.first())
        assertTrue(cands.contains("soumyajit"))
    }

    @Test
    fun testContextAwareBigramSuggestions() {
        val next = suggestions.getNextWordPredictions("কেমন")
        assertTrue(next.contains("আছো"))
        assertTrue(next.contains("আছেন"))
    }

    @Test
    fun testVoicePostProcessorPunctuationAndCommands() {
        assertEquals(
            "আজকে আমার কলেজ যেতে হবে।",
            BengaliTextPostProcessor.formatFinal("আজকে আমার কলেজ যেতে হবে", autoPunctuation = true, addTrailingDanda = true)
        )
        assertEquals(
            "তুমি কেমন আছো?",
            BengaliTextPostProcessor.formatFinal("তুমি কেমন আছো", autoPunctuation = true, addTrailingDanda = true)
        )
        assertEquals(
            "হ্যাঁ, আমি বাংলায় কথা বলছি।",
            BengaliTextPostProcessor.formatFinal("হ্যাঁ কমা আমি বাংলায় কথা বলছি দাঁড়ি", autoPunctuation = true, addTrailingDanda = false)
        )
    }
}
