package com.jeebty.app.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

object SupabaseConfig {
    const val URL = "https://yhegctognkzgbvenmavc.supabase.co"
    const val KEY = "sb_publishable_nsMBJc8vE8OwOnsw-XHQ-g_T2wc9qLP"
}

class SbException(val userMessage: String) : Exception(userMessage)

/** عميل Supabase خفيف (REST) بدون SDK */
object SupabaseClient {
    private const val PREFS = "sb_session"

    private fun prefs(ctx: Context) = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun userId(ctx: Context): String = prefs(ctx).getString("uid", "") ?: ""
    fun email(ctx: Context): String = prefs(ctx).getString("email", "") ?: ""
    fun isSignedIn(ctx: Context) = prefs(ctx).getString("refresh", "").orEmpty().isNotEmpty()
    fun clear(ctx: Context) { prefs(ctx).edit().clear().apply() }

    private fun call(
        method: String, path: String, body: String? = null,
        token: String? = null, extra: Map<String, String> = emptyMap()
    ): Pair<Int, String> {
        val c = URL(SupabaseConfig.URL + path).openConnection() as HttpURLConnection
        c.requestMethod = method
        c.connectTimeout = 15000; c.readTimeout = 30000
        c.setRequestProperty("apikey", SupabaseConfig.KEY)
        c.setRequestProperty("Authorization", "Bearer ${token ?: SupabaseConfig.KEY}")
        c.setRequestProperty("Content-Type", "application/json")
        extra.forEach { (k, v) -> c.setRequestProperty(k, v) }
        if (body != null) { c.doOutput = true; c.outputStream.use { it.write(body.toByteArray()) } }
        val code = c.responseCode
        val stream = if (code in 200..299) c.inputStream else c.errorStream
        val text = stream?.bufferedReader()?.use { it.readText() } ?: ""
        return code to text
    }

    private fun friendly(code: Int, text: String): String {
        val msg = runCatching {
            val j = JSONObject(text)
            j.optString("msg").ifEmpty { j.optString("error_description").ifEmpty { j.optString("message") } }
        }.getOrDefault("")
        return when {
            msg.contains("Invalid login", true) -> "البريد أو كلمة السر غلط"
            msg.contains("already", true) -> "هالبريد مسجّل من قبل، جرّب تسجيل الدخول"
            msg.contains("at least", true) || msg.contains("weak", true) -> "كلمة السر قصيرة (6 أحرف على الأقل)"
            msg.contains("valid email", true) || msg.contains("invalid", true) -> "البريد غير صالح"
            msg.contains("rate", true) -> "محاولات كتيرة، جرّب بعد شوي"
            msg.isNotEmpty() -> msg
            else -> "تعذّر الاتصال ($code)"
        }
    }

    private fun saveSession(ctx: Context, j: JSONObject, fallbackEmail: String) {
        val user = j.optJSONObject("user")
        prefs(ctx).edit()
            .putString("access", j.optString("access_token"))
            .putString("refresh", j.optString("refresh_token"))
            .putString("uid", user?.optString("id").orEmpty())
            .putString("email", user?.optString("email").orEmpty().ifEmpty { fallbackEmail })
            .putLong("exp", System.currentTimeMillis() + j.optLong("expires_in", 3600) * 1000 - 60_000)
            .apply()
    }

    fun signUp(ctx: Context, email: String, password: String, name: String) {
        val body = JSONObject().put("email", email).put("password", password)
            .put("data", JSONObject().put("name", name)).toString()
        val (code, text) = call("POST", "/auth/v1/signup", body)
        if (code !in 200..299) throw SbException(friendly(code, text))
        val j = JSONObject(text)
        if (j.optString("access_token").isEmpty()) throw SbException("لازم تأكيد البريد - فعّل الدخول المباشر بسوبابيس")
        saveSession(ctx, j, email)
    }

    fun signIn(ctx: Context, email: String, password: String) {
        val body = JSONObject().put("email", email).put("password", password).toString()
        val (code, text) = call("POST", "/auth/v1/token?grant_type=password", body)
        if (code !in 200..299) throw SbException(friendly(code, text))
        saveSession(ctx, JSONObject(text), email)
    }

    /** يرجّع توكن صالح (يجدّده إذا انتهى) */
    fun token(ctx: Context): String {
        val p = prefs(ctx)
        val access = p.getString("access", "").orEmpty()
        if (access.isNotEmpty() && System.currentTimeMillis() < p.getLong("exp", 0)) return access
        val refresh = p.getString("refresh", "").orEmpty()
        if (refresh.isEmpty()) throw SbException("سجّل دخولك من جديد")
        val (code, text) = call("POST", "/auth/v1/token?grant_type=refresh_token", JSONObject().put("refresh_token", refresh).toString())
        if (code !in 200..299) { clear(ctx); throw SbException("انتهت الجلسة، سجّل دخولك من جديد") }
        saveSession(ctx, JSONObject(text), email(ctx))
        return prefs(ctx).getString("access", "").orEmpty()
    }

    // ---------- records ----------
    data class Rec(val kind: String, val id: String, val data: JSONObject, val updatedAt: String, val deleted: Boolean)

    fun pushRecords(ctx: Context, recs: List<Rec>) {
        if (recs.isEmpty()) return
        val uid = userId(ctx); val tk = token(ctx)
        recs.chunked(200).forEach { chunk ->
            val arr = JSONArray()
            chunk.forEach {
                arr.put(JSONObject().put("user_id", uid).put("id", it.id).put("kind", it.kind)
                    .put("data", it.data).put("updated_at", it.updatedAt).put("deleted", it.deleted))
            }
            val (code, text) = call("POST", "/rest/v1/records?on_conflict=user_id,kind,id", arr.toString(), tk,
                mapOf("Prefer" to "resolution=merge-duplicates,return=minimal"))
            if (code !in 200..299) throw SbException("فشل رفع البيانات: ${friendly(code, text)}")
        }
    }

    fun pullRecords(ctx: Context): List<Rec> {
        val tk = token(ctx)
        return SyncMerge.fetchAll(1000) { offset, limit ->
            val (code, text) = call("GET", "/rest/v1/records?select=id,kind,data,updated_at,deleted&order=kind.asc,id.asc&limit=$limit&offset=$offset", null, tk)
            if (code !in 200..299) throw SbException("فشل جلب البيانات: ${friendly(code, text)}")
            val arr = JSONArray(text)
            (0 until arr.length()).map {
                val o = arr.getJSONObject(it)
                Rec(o.getString("kind"), o.getString("id"), o.optJSONObject("data") ?: JSONObject(),
                    o.optString("updated_at"), o.optBoolean("deleted"))
            }
        }
    }

    // ---------- shared envelope ----------
    data class SharedInfo(val id: String, val name: String, val budget: Double, val currency: String, val code: String)
    data class SharedExp(val id: String, val userId: String, val amount: Double, val currency: String, val note: String, val spentOn: String)
    data class SharedMember(val userId: String, val name: String)

    private fun genCode(): String {
        val chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        return "JIBTI-" + (1..5).map { chars.random() }.joinToString("")
    }

    fun createShared(ctx: Context, name: String, budget: Double, currency: String, myName: String): SharedInfo {
        val tk = token(ctx); val uid = userId(ctx)
        val code = genCode()
        val body = JSONObject().put("name", name).put("budget", budget).put("currency", currency)
            .put("invite_code", code).put("owner_id", uid).toString()
        val (c1, t1) = call("POST", "/rest/v1/shared_envelopes", body, tk, mapOf("Prefer" to "return=representation"))
        if (c1 !in 200..299) throw SbException("تعذّر إنشاء الظرف: ${friendly(c1, t1)}")
        val e = JSONArray(t1).getJSONObject(0)
        val id = e.getString("id")
        val (c2, t2) = call("POST", "/rest/v1/shared_members",
            JSONObject().put("envelope_id", id).put("user_id", uid).put("display_name", myName).toString(), tk,
            mapOf("Prefer" to "return=minimal"))
        if (c2 !in 200..299) throw SbException("تعذّر إضافتك للظرف: ${friendly(c2, t2)}")
        return SharedInfo(id, name, budget, currency, code)
    }

    fun joinShared(ctx: Context, code: String, myName: String): SharedInfo {
        val tk = token(ctx)
        val (c, t) = call("POST", "/rest/v1/rpc/join_shared",
            JSONObject().put("code", code.trim().uppercase()).put("dname", myName).toString(), tk)
        if (c !in 200..299) throw SbException(if (t.contains("not found", true) || c == 404 || t.contains("invalid", true)) "الكود غير صحيح" else friendly(c, t))
        val id = t.trim().trim('"')
        return fetchShared(ctx, id) ?: throw SbException("الكود غير صحيح")
    }

    fun fetchShared(ctx: Context, id: String): SharedInfo? {
        val (c, t) = call("GET", "/rest/v1/shared_envelopes?id=eq.$id&select=id,name,budget,currency,invite_code", null, token(ctx))
        if (c !in 200..299) return null
        val a = JSONArray(t); if (a.length() == 0) return null
        val o = a.getJSONObject(0)
        return SharedInfo(o.getString("id"), o.getString("name"), o.optDouble("budget"), o.optString("currency", "USD"), o.optString("invite_code"))
    }

    fun mySharedEnvelopeId(ctx: Context): String? {
        val (c, t) = call("GET", "/rest/v1/shared_members?user_id=eq.${userId(ctx)}&select=envelope_id&limit=1", null, token(ctx))
        if (c !in 200..299) return null
        val a = JSONArray(t); return if (a.length() == 0) null else a.getJSONObject(0).getString("envelope_id")
    }

    fun members(ctx: Context, envId: String): List<SharedMember> {
        val (c, t) = call("GET", "/rest/v1/shared_members?envelope_id=eq.$envId&select=user_id,display_name", null, token(ctx))
        if (c !in 200..299) return emptyList()
        val a = JSONArray(t)
        return (0 until a.length()).map { SharedMember(a.getJSONObject(it).getString("user_id"), a.getJSONObject(it).optString("display_name")) }
    }

    fun expenses(ctx: Context, envId: String): List<SharedExp> {
        val (c, t) = call("GET", "/rest/v1/shared_expenses?envelope_id=eq.$envId&select=id,user_id,amount,currency,note,spent_on&order=created_at.desc&limit=500", null, token(ctx))
        if (c !in 200..299) return emptyList()
        val a = JSONArray(t)
        return (0 until a.length()).map {
            val o = a.getJSONObject(it)
            SharedExp(o.getString("id"), o.getString("user_id"), o.optDouble("amount"), o.optString("currency"), o.optString("note"), o.optString("spent_on"))
        }
    }

    fun updateBudget(ctx: Context, envId: String, budget: Double) {
        val (c, t) = call("PATCH", "/rest/v1/shared_envelopes?id=eq.$envId", JSONObject().put("budget", budget).toString(), token(ctx), mapOf("Prefer" to "return=minimal"))
        if (c !in 200..299) throw SbException("تعذّر تعديل الميزانية: ${friendly(c, t)}")
    }

    fun addExpense(ctx: Context, id: String, envId: String, amount: Double, currency: String, note: String, spentOn: String) {
        val body = JSONObject().put("id", id).put("envelope_id", envId).put("user_id", userId(ctx)).put("amount", amount)
            .put("currency", currency).put("note", note).put("spent_on", spentOn).toString()
        val (c, t) = call("POST", "/rest/v1/shared_expenses", body, token(ctx), mapOf("Prefer" to "return=minimal"))
        if (c !in 200..299) throw SbException("تعذّر تسجيل المصروف: ${friendly(c, t)}")
    }
}
