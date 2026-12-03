package com.jeebty.app.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Base64
import com.jeebty.app.viewmodel.LedgerUtils
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

/** قراءة الفاتورة بـ Gemini Vision: المجموع + الأصناف + تصنيف كل صنف لظرف. */
object GeminiReceipt {
    private val ENVELOPES = listOf("أكل", "مواصلات", "إيجار", "طلعات", "توفير", "طوارئ", "فواتير", "أخرى")

    private const val PREFS = "gemini_quota"

    /** true إذا لسا في حصة يومية. */
    fun hasQuota(ctx: Context): Boolean {
        val sp = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val today = LedgerUtils.todayDateStr()
        val n = if (sp.getString("day", "") == today) sp.getInt("n", 0) else 0
        return n < AiConfig.GEMINI_DAILY_LIMIT
    }

    private fun bump(ctx: Context) {
        val sp = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val today = LedgerUtils.todayDateStr()
        val n = if (sp.getString("day", "") == today) sp.getInt("n", 0) else 0
        sp.edit().putString("day", today).putInt("n", n + 1).apply()
    }

    /** null = ما قدرنا (بلا نت/حصة/خطأ) فالمتصل بيرجع للقراءة المحلية. */
    fun analyze(ctx: Context, file: File): MediaAnalysisResult? {
        if (!hasQuota(ctx)) return null
        val b64 = encodeImage(file) ?: return null
        val prompt = """
أنت تقرأ فاتورة (قد تكون بالعربي أو الإنجليزي، بالليرة السورية أو بالدولار).
أرجع JSON فقط بهالشكل:
{"merchant": string, "currency": "SYP"|"USD", "date": "YYYY-MM-DD" أو "", "total": number,
 "items": [{"name": string, "amount": number, "category": واحد من: ${ENVELOPES.joinToString(", ")}}]}
قواعد: amount هو سعر السطر الإجمالي (الكمية × السعر) كرقم عادي بلا فواصل. total هو المجموع النهائي المكتوب بالفاتورة.
إذا ما في أصناف واضحة اترك items فاضية. لا تخترع أرقام. أسماء الأصناف بالعربي المختصر.
""".trimIndent()
        val body = JSONObject()
            .put("contents", JSONArray().put(JSONObject().put("parts", JSONArray()
                .put(JSONObject().put("text", prompt))
                .put(JSONObject().put("inline_data", JSONObject().put("mime_type", "image/jpeg").put("data", b64))))))
            .put("generationConfig", JSONObject().put("responseMimeType", "application/json").put("temperature", 0))
        return try {
            val url = URL("https://generativelanguage.googleapis.com/v1beta/models/${AiConfig.GEMINI_MODEL}:generateContent")
            val conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 15000
                readTimeout = 45000
                doOutput = true
                setRequestProperty("Content-Type", "application/json")
                setRequestProperty("x-goog-api-key", AiConfig.GEMINI_KEY)
            }
            conn.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
            if (conn.responseCode !in 200..299) { conn.disconnect(); return null }
            val text = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            conn.disconnect()
            bump(ctx)
            parse(text)
        } catch (_: Exception) {
            null
        }
    }

    private fun parse(resp: String): MediaAnalysisResult? {
        val parts = JSONObject(resp).optJSONArray("candidates")?.optJSONObject(0)
            ?.optJSONObject("content")?.optJSONArray("parts") ?: return null
        var txt = ""
        for (i in 0 until parts.length()) txt += parts.optJSONObject(i)?.optString("text", "").orEmpty()
        val j = JSONObject(txt.trim().removePrefix("```json").removeSuffix("```").trim())
        val cur = if (j.optString("currency").equals("USD", true)) "USD" else "SYP"
        val itemsIn = j.optJSONArray("items") ?: JSONArray()
        val itemsOut = JSONArray()
        var sum = 0.0
        for (i in 0 until itemsIn.length()) {
            val it = itemsIn.optJSONObject(i) ?: continue
            val amt = it.optDouble("amount", 0.0)
            if (amt <= 0.0 || amt.isNaN()) continue
            val cat = it.optString("category").let { c -> if (c in ENVELOPES) c else "أخرى" }
            itemsOut.put(JSONObject().put("name", it.optString("name").take(40)).put("amount", amt).put("category", cat))
            sum += amt
        }
        var total = j.optDouble("total", 0.0)
        if (total.isNaN() || total <= 0.0) total = sum
        if (total <= 0.0) return null
        val date = j.optString("date").takeIf { Regex("""\d{4}-\d{2}-\d{2}""").matches(it) } ?: LedgerUtils.todayDateStr()
        return MediaAnalysisResult(
            ok = true,
            amount = total,
            currency = cur,
            merchant = j.optString("merchant").take(40).ifBlank { "فاتورة" },
            envelope = itemsOut.optJSONObject(0)?.optString("category") ?: "أخرى",
            date = date,
            itemsCount = itemsOut.length().coerceAtLeast(1),
            itemsJson = itemsOut.toString()
        )
    }

    private fun encodeImage(file: File): String? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, bounds)
        if (bounds.outWidth <= 0) return null
        var sample = 1
        while (maxOf(bounds.outWidth, bounds.outHeight) / sample > 2000) sample *= 2
        val bmp = BitmapFactory.decodeFile(file.absolutePath, BitmapFactory.Options().apply { inSampleSize = sample }) ?: return null
        val out = ByteArrayOutputStream()
        bmp.compress(Bitmap.CompressFormat.JPEG, 85, out)
        return Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
    }
}
