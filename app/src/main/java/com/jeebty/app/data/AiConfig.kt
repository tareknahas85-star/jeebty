package com.jeebty.app.data

import android.content.Context
import java.net.HttpURLConnection
import java.net.URL

/**
 * إعدادات قراءة الفواتير بـ Gemini.
 * ما في أي مفتاح جوا التطبيق: كل مستخدم بيحط مفتاحو من الإعدادات، وبينحفظ على جهازو بس
 * (مستثنى من نسخ أندرويد الاحتياطي، شوف res/xml/backup_rules.xml).
 * لا تحط مفتاح هون أبداً: أي ثابت بالكود بيقدر أي حدا يستخرجو من الـ APK.
 */
object AiConfig {
    const val GEMINI_MODEL = "gemini-3.5-flash-lite"
    const val API_BASE = "https://generativelanguage.googleapis.com/v1beta/models/"
    const val GET_KEY_URL = "https://aistudio.google.com/apikey"

    private const val PREFS = "jeebty_ai"

    enum class KeyCheck { VALID, INVALID, OFFLINE }

    fun key(ctx: Context): String =
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString("gemini_key", "").orEmpty()

    fun hasKey(ctx: Context): Boolean = key(ctx).isNotEmpty()

    fun setKey(ctx: Context, key: String) {
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString("gemini_key", key.trim()).apply()
    }

    fun clearKey(ctx: Context) {
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().remove("gemini_key").apply()
    }

    /** فحص المفتاح عند Google بلا استهلاك حصة. لازم ينطلب من خيط خلفي. */
    fun check(key: String): KeyCheck {
        // الهيدر ما بيقبل رموز غير ASCII (متل نص عربي ملصوق بالغلط)
        if (key.isBlank() || key.any { it.code !in 33..126 }) return KeyCheck.INVALID
        return try {
            val conn = (URL(API_BASE + GEMINI_MODEL).openConnection() as HttpURLConnection).apply {
                connectTimeout = 12000
                readTimeout = 12000
                setRequestProperty("x-goog-api-key", key)
            }
            val code = conn.responseCode
            conn.disconnect()
            when (code) {
                in 200..299 -> KeyCheck.VALID
                400, 401, 403 -> KeyCheck.INVALID
                else -> KeyCheck.OFFLINE
            }
        } catch (_: Exception) {
            KeyCheck.OFFLINE
        }
    }
}
