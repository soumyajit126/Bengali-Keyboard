package com.example.banglakeyboard.speech

/**
 * Normalizes raw ASR transcript output into natural Bengali sentence formatting.
 * Handles explicit Bengali spoken punctuation cues and optional auto-danda at endpoints.
 */
object BengaliTextPostProcessor {

    private val punctuationReplacements = listOf(
        Regex("\\s*(দাঁড়ি|দাড়ি|dari|full stop)\\s*", RegexOption.IGNORE_CASE) to "। ",
        Regex("\\s*(কমা|comma)\\s*", RegexOption.IGNORE_CASE) to ", ",
        Regex("\\s*(প্রশ্নবোধক চিহ্ন|প্রশ্নবোধক|question mark)\\s*", RegexOption.IGNORE_CASE) to "? ",
        Regex("\\s*(বিস্ময়সূচক চিহ্ন|বিস্ময়সূচক|exclamation mark)\\s*", RegexOption.IGNORE_CASE) to "! ",
        Regex("\\s*(নতুন লাইন|new line)\\s*", RegexOption.IGNORE_CASE) to "\n"
    )

    fun formatPartial(raw: String): String {
        return raw.replace(Regex("\\s+"), " ").trimStart()
    }

    fun formatFinal(
        raw: String,
        autoPunctuation: Boolean = true,
        addTrailingDanda: Boolean = false
    ): String {
        var text = raw.trim().replace(Regex("\\s+"), " ")
        if (text.isEmpty()) return ""

        if (autoPunctuation) {
            for ((pattern, replacement) in punctuationReplacements) {
                text = pattern.replace(text, replacement)
            }
            text = text
                .replace(Regex("\\s+([।,?!])"), "$1")
                .replace(Regex("([।,?!])([^\\s\\n])"), "$1 $2")
                .replace(Regex("\\s+"), " ")
                .trim()
        }

        if (addTrailingDanda && text.isNotEmpty()) {
            val last = text.last()
            val endsWithPunctuation = last in listOf('।', '.', '?', '!', ',', ':', ';', '\n')
            val isQuestion = listOf("কি", "কী", "কেমন", "কোথায়", "কখন", "কেন", "কত", "কোন")
                .any { text.contains(Regex("(^|\\s)$it(\\s|$)")) }
            if (!endsWithPunctuation) {
                text += if (isQuestion) "?" else "।"
            }
        }
        return text
    }
}
