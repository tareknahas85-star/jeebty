package com.jeebty.app.data

/** الجمل الإنكليزية مثل: "I paid a hundred lira for bread". أسماء الظروف بترجع بالعربي لأنها هيك مخزّنة. */
internal object EnglishVoice {
    private val small = ("zero one two three four five six seven eight nine ten eleven twelve thirteen fourteen fifteen " +
        "sixteen seventeen eighteen nineteen").split(" ").withIndex().associate { it.value to it.index.toDouble() }
    private val tens = "twenty thirty forty fifty sixty seventy eighty ninety".split(" ").withIndex().associate { it.value to (it.index + 2) * 10.0 }
    private val scales = mapOf("thousand" to 1_000.0, "grand" to 1_000.0, "k" to 1_000.0, "million" to 1_000_000.0)

    private val usd = setOf("$", "usd", "dollar", "dollars", "buck", "bucks")
    private val syp = setOf("lira", "liras", "lire", "syp", "pound", "pounds", "syrian")
    private val income = setOf("received", "earned", "salary", "income", "wage", "wages", "paycheck", "bonus")
    private val incomePhrase = Regex("\\b(?:got paid|was paid|paid me|gave me|sent me|i made)\\b")
    private val filler = ("i i've we a an the and for on of to in at from with my me us some about around just was were is it this that " +
        "paid pay spent spend bought buy got get gave sent made cost costs received earned add log record expense today yesterday").split(" ").toSet()

    private val categories = listOf(
        "أكل" to "bread food lunch dinner breakfast restaurant sandwich shawarma falafel vegetables fruit fruits meat chicken eggs milk cheese supermarket groceries grocery market rice sugar oil tea coffee bakery pizza water juice sweets snack snacks",
        "مواصلات" to "taxi cab bus fuel gas petrol gasoline diesel transport fare parking car uber train ticket",
        "إيجار" to "rent",
        "طلعات" to "cinema movie movies cafe outing trip party hookah shisha concert",
        "توفير" to "saving savings",
        "طوارئ" to "emergency doctor hospital medicine pharmacy",
        "فواتير" to "electricity internet phone mobile bill bills subscription wifi"
    ).flatMap { (env, words) -> words.split(" ").map { it to env } }.toMap()

    fun matches(text: String) = text.any { it in 'a'..'z' || it in 'A'..'Z' } && text.none { it in '\u0621'..'\u064A' }

    fun parse(text: String): VoiceResult? {
        // "$100" و "100$" و "5k" و "twenty-five" بتصير كلمات منفصلة
        val tokens = text.replace('’', '\'').replace(Regex("(?<=\\d),(?=\\d{3})"), "").replace("$", " $ ")
            .replace(Regex("(?<=\\d)[kK]\\b"), " k").replace(Regex("(?<=[A-Za-z])-(?=[A-Za-z])"), " ")
            .split(Regex("\\s+")).map { it.trim('.', ',', '!', '?', ';', ':', '"') }.filter { it.isNotEmpty() }
        val low = tokens.map { it.lowercase() }
        val (amount, range) = amount(low) ?: return null
        if (amount <= 0.0) return null
        val currency = low.firstNotNullOfOrNull { if (it in usd) "USD" else if (it in syp) "SYP" else null }

        val rest = tokens.filterIndexed { i, _ -> i !in range && low[i] !in usd && low[i] !in syp && low[i] !in filler }
        val env = rest.firstNotNullOfOrNull { categories[it.lowercase()] } ?: "أخرى"
        val isIncome = low.any { it in income } || incomePhrase.containsMatchIn(low.joinToString(" "))
        return VoiceResult(amount, currency, rest.joinToString(" "), env, isIncome)
    }

    /** أول رقم بالجملة (أرقام أو كلمات) ومكانه. */
    private fun amount(t: List<String>): Pair<Double, IntRange>? {
        val start = t.indexOfFirst { it.toNum() != null || it in small || it in tens || it == "hundred" || it in scales }
        if (start < 0) return null
        var total = 0.0; var cur = 0.0; var i = start
        while (i < t.size) {
            val w = t[i]
            val n = w.toNum()
            when {
                n != null -> if (i == start) cur = n else break
                w in small -> cur += small.getValue(w)
                w in tens -> cur += tens.getValue(w)
                w == "hundred" -> cur = (if (cur == 0.0) 1.0 else cur) * 100
                w in scales -> { total += (if (cur == 0.0) 1.0 else cur) * scales.getValue(w); cur = 0.0 }
                w == "and" && i + 1 < t.size && (t[i + 1] in small || t[i + 1] in tens) -> {}
                else -> break
            }
            i++
        }
        return (total + cur) to (start until i)
    }

    private fun String.toNum() = if (firstOrNull()?.isDigit() == true) toDoubleOrNull() else null
}
