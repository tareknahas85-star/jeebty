package com.jeebty.app.data

/** نتيجة تحليل جملة صوتية مثل: "دفعت 100 ليرة سعر خبز" */
data class VoiceResult(
    val amount: Double,
    val currency: String?,      // null = ما انذكرت عملة
    val note: String,
    val envelope: String,       // اسم الظرف المقترح
    val isIncome: Boolean
)

object VoiceParser {
    private val arabicDigits = "٠١٢٣٤٥٦٧٨٩"

    private val ones = mapOf(
        "صفر" to 0, "واحد" to 1, "وحدة" to 1, "اثنين" to 2, "ثنتين" to 2, "اتنين" to 2, "تلاتة" to 3, "ثلاثة" to 3, "تلات" to 3, "ثلاث" to 3,
        "اربعة" to 4, "أربعة" to 4, "اربع" to 4, "أربع" to 4, "خمسة" to 5, "خمس" to 5, "ستة" to 6, "ست" to 6, "سبعة" to 7, "سبع" to 7,
        "تمانية" to 8, "ثمانية" to 8, "تمان" to 8, "ثمان" to 8, "تسعة" to 9, "تسع" to 9, "عشرة" to 10, "عشر" to 10,
        "احدعش" to 11, "اطنعش" to 12, "تلطعش" to 13, "اربعطعش" to 14, "خمسطعش" to 15, "ستعش" to 16, "سبعطعش" to 17, "تمنطعش" to 18, "تسعطعش" to 19
    )
    private val tens = mapOf(
        "عشرين" to 20, "عشرون" to 20, "تلاتين" to 30, "ثلاثين" to 30, "اربعين" to 40, "أربعين" to 40, "خمسين" to 50,
        "ستين" to 60, "سبعين" to 70, "تمانين" to 80, "ثمانين" to 80, "تسعين" to 90
    )
    private val hundreds = mapOf(
        "مية" to 100, "مئة" to 100, "ميه" to 100, "ميتين" to 200, "مئتين" to 200, "تلتمية" to 300, "ثلاثمئة" to 300, "تلاتمية" to 300,
        "ربعمية" to 400, "اربعمية" to 400, "أربعمئة" to 400, "خمسمية" to 500, "خمسمئة" to 500, "ستمية" to 600, "ستمئة" to 600,
        "سبعمية" to 700, "سبعمئة" to 700, "تمنمية" to 800, "ثمانمئة" to 800, "تسعمية" to 900, "تسعمئة" to 900
    )
    private val thousands = setOf("الف", "ألف", "آلاف", "الاف")
    private val twoThousand = setOf("ألفين", "الفين")
    private val million = setOf("مليون", "ملايين")

    private val usdWords = setOf("دولار", "دولارات", "usd", "\$", "دولارين")
    private val sypWords = setOf("ليرة", "ليرات", "ل.س", "ل", "سوري", "سورية", "ليره", "syp")

    private val incomeWords = setOf("قبضت", "استلمت", "جاني", "وصلني", "اجاني", "أجاني", "قبضنا", "دخل", "راتب", "حصلت", "ربحت")
    private val filler = setOf(
        "دفعت", "صرفت", "دفع", "صرف", "سعر", "ثمن", "ب", "بـ", "من", "على", "عن", "ل", "لـ", "شريت", "اشتريت", "جبت", "مصروف", "قبضت", "استلمت",
        "جاني", "وصلني", "اجاني", "أجاني", "حصلت", "ربحت", "ثمنه", "كلفت", "تكلفة", "و", "في", "فيها", "يعني", "حوالي", "تقريبا", "تقريباً"
    )

    /** كلمة مفتاحية → اسم ظرف */
    private val categories: List<Pair<Set<String>, String>> = listOf(
        setOf("خبز", "اكل", "أكل", "غدا", "غداء", "عشا", "عشاء", "فطور", "مطعم", "سندويش", "شاورما", "فلافل", "خضرة", "خضار", "فواكه", "لحمة", "لحم", "دجاج", "بيض", "حليب", "لبن", "جبنة", "سوبرماركت", "بقالة", "ماركت", "رز", "سكر", "زيت", "شاي", "قهوة", "معجنات", "فرن", "كعك", "بسكويت", "مي", "ماء", "عصير", "حلويات") to "أكل",
        setOf("تكسي", "سرفيس", "باص", "بنزين", "مازوت", "مواصلات", "اجرة", "أجرة", "كراج", "سيارة", "تصليح", "ميكانيك", "كهربجي") to "مواصلات",
        setOf("ايجار", "إيجار", "اجار", "أجار", "اجار البيت") to "إيجار",
        setOf("سينما", "طلعة", "طلعات", "مقهى", "كافيه", "نرجيلة", "اركيلة", "أركيلة", "رحلة", "سهرة", "ملاهي", "كوفي") to "طلعات",
        setOf("توفير", "ادخار") to "توفير",
        setOf("طوارئ", "طارئ") to "طوارئ",
        setOf("كهرباء", "كهربا", "نت", "انترنت", "إنترنت", "موبايل", "رصيد", "فاتورة", "ماء", "غاز", "اشتراك") to "فواتير"
    )

    private fun normalize(s: String): String {
        val sb = StringBuilder()
        for (c in s) {
            val i = arabicDigits.indexOf(c)
            sb.append(if (i >= 0) ('0' + i) else c)
        }
        return sb.toString().replace("،", ",").replace("٫", ".").replace("٬", ",")
            .replace("ـ", "").replace(Regex("[\\u064B-\\u0652]"), "").trim()
    }

    /** يستخرج الرقم من الكلمات: "خمسين ألف" "ميتين" "ألف وخمسمية" */
    private fun wordsToNumber(tokens: List<String>, start: Int): Pair<Double, Int>? {
        var i = start
        var total = 0.0
        var current = 0.0
        var found = false
        while (i < tokens.size) {
            val t = tokens[i].removePrefix("و")
            val w = if (tokens[i] in ones || tokens[i] in tens || tokens[i] in hundreds) tokens[i] else t
            when {
                w in twoThousand -> { total += (if (current == 0.0) 2.0 else current) * 1000; current = 0.0; found = true }
                w in thousands -> { total += (if (current == 0.0) 1.0 else current) * 1000; current = 0.0; found = true }
                w in million -> { total += (if (current == 0.0) 1.0 else current) * 1_000_000; current = 0.0; found = true }
                w in hundreds -> { current += hundreds[w]!!; found = true }
                w in tens -> { current += tens[w]!!; found = true }
                w in ones -> { current += ones[w]!!; found = true }
                else -> break
            }
            i++
        }
        if (!found) return null
        return (total + current) to i
    }

    fun parse(raw: String): VoiceResult? {
        val text = normalize(raw)
        if (text.isBlank()) return null
        if (EnglishVoice.matches(text)) return EnglishVoice.parse(text)
        val tokens = text.split(Regex("\\s+")).filter { it.isNotBlank() }.toMutableList()

        var amount: Double? = null
        var currency: String? = null
        val used = BooleanArray(tokens.size)

        // 1) أرقام بالأحرف الرقمية (مع "ألف" بعدها اختياري)
        val numRe = Regex("^(\\d{1,3}(?:,\\d{3})+|\\d+)(?:\\.(\\d+))?([\\\$]?)$")
        for ((idx, tk) in tokens.withIndex()) {
            val m = numRe.find(tk.replace("‏", "")) ?: continue
            var v = (m.groupValues[1].replace(",", "") + (if (m.groupValues[2].isNotEmpty()) "." + m.groupValues[2] else "")).toDoubleOrNull() ?: continue
            used[idx] = true
            if (m.groupValues[3] == "\$") currency = "USD"
            var j = idx + 1
            if (j < tokens.size && tokens[j] in thousands) { v *= 1000; used[j] = true }
            else if (j < tokens.size && tokens[j] in million) { v *= 1_000_000; used[j] = true }
            amount = v
            break
        }
        // 2) أرقام بالكلمات
        if (amount == null) {
            var i = 0
            while (i < tokens.size) {
                val r = wordsToNumber(tokens, i)
                if (r != null) {
                    amount = r.first
                    for (k in i until r.second) used[k] = true
                    break
                }
                i++
            }
        }
        if (amount == null || amount <= 0.0) return null

        // 3) العملة
        for ((idx, tk) in tokens.withIndex()) {
            val clean = tk.trim('.', ',')
            if (clean in usdWords || clean.startsWith("دولار")) { currency = "USD"; used[idx] = true }
            else if (clean in sypWords && clean != "ل" || clean.startsWith("ليرة") || clean.startsWith("ليرات")) { currency = "SYP"; used[idx] = true }
        }

        val isIncome = tokens.any { it in incomeWords }

        // 4) الوصف = الكلمات المتبقية بدون الحشو
        val noteTokens = tokens.filterIndexed { i, t -> !used[i] && t !in filler }
        val note = noteTokens.joinToString(" ").trim()

        // 5) التصنيف
        var env = "أخرى"
        outer@ for (t in noteTokens) {
            val bare = t.removePrefix("ال").removePrefix("لل")
            for ((words, name) in categories) {
                if (t in words || bare in words) { env = name; break@outer }
            }
        }
        return VoiceResult(amount, currency, note, env, isIncome)
    }
}
