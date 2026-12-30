package com.jeebty.app

import com.jeebty.app.ui.TrDict
import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.File

class TranslationTest {
    private val arabic = Regex("[\\u0621-\\u064A]")

    /** كل النصوص الحرفية بالملف؛ ${...} بتصير 5، والنصوص يلي جواتها بتنقرا لحالها. */
    private fun literals(src: String): List<String> {
        val out = mutableListOf<String>()
        fun code(from: Int, inTemplate: Boolean): Int {
            var i = from; var depth = 0
            while (i < src.length) {
                when {
                    src.startsWith("//", i) -> i = src.indexOf('\n', i).let { if (it < 0) src.length else it }
                    src.startsWith("/*", i) -> i = src.indexOf("*/", i) + 2
                    src.startsWith("\"\"\"", i) -> i = src.indexOf("\"\"\"", i + 3) + 3
                    src[i] == '\'' -> i = src.indexOf('\'', i + if (src[i + 1] == '\\') 3 else 2) + 1
                    src[i] == '"' -> {
                        val sb = StringBuilder(); i++
                        while (src[i] != '"') {
                            if (src[i] == '\\') { sb.append(src[i + 1]); i += 2 }
                            else if (src.startsWith("\${", i)) { sb.append('5'); i = code(i + 2, true) }
                            else if (src[i] == '$' && src[i + 1].isLetter()) { sb.append('5'); i++; while (src[i].isLetterOrDigit()) i++ }
                            else sb.append(src[i++])
                        }
                        i++; out += sb.toString()
                    }
                    inTemplate && src[i] == '}' && depth == 0 -> return i + 1
                    else -> { if (src[i] == '{') depth++ else if (src[i] == '}') depth--; i++ }
                }
            }
            return i
        }
        code(0, false)
        return out
    }

    @Test fun everyScreenTextHasEnglish() {
        val skip = setOf("TrDict.kt", "VoiceParser.kt", "EnglishVoice.kt", "XlsxImporter.kt", "XlsxExporter.kt", "GeminiReceipt.kt")
        val keep = setOf("العربية", "ع/E")
        val files = File("src/main/java").walk().filter { it.extension == "kt" && it.name !in skip }.toList()
        assert(files.size > 15)
        val missing = files.flatMap { f ->
            // نصوص جاهزة بالكود بلغتين: if (ar) "..." else "..."
            literals(f.readText().replace(Regex("if \\(ar\\) \"[^\"]*\""), "")).filter { it !in keep && arabic.containsMatchIn(TrDict.toEnglish(it)) }
                .map { "${f.name}: $it  =>  ${TrDict.toEnglish(it)}" }
        }
        assertEquals("", missing.joinToString("\n"))
    }

    @Test fun sentences() {
        assertEquals("Added to the envelope", TrDict.toEnglish("توزّع المبلغ على الظرف"))
        assertEquals("Spending on Food is up 37% vs previous period.", TrDict.toEnglish("صرفك على أكل زاد 37% عن الفترة السابقة."))
        assertEquals("Compared with the market rate (142.5): you gained 50 SYP", TrDict.toEnglish("عن سعر النشرة (142.5): ربحت 50 ل.س"))
        assertEquals("Recorded 100 SYP · Food (bread)", TrDict.toEnglish("انسجّل 100 ل.س · أكل (bread)"))
        assertEquals("Food (342.9$)", TrDict.toEnglish("أكل (342.9$)"))
        assertEquals("متوزّعين", TrDict.toEnglish("متوزّعين"))
    }
}
