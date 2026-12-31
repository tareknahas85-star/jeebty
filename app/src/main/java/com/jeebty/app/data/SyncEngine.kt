package com.jeebty.app.data

import android.content.Context
import org.json.JSONObject

/** مزامنة آخر-تعديل-يغلب (LWW) بين Room وجدول records بسوبابيس */
object SyncEngine {

    suspend fun sync(ctx: Context, dao: JeebtyDao): String {
        // التنزيل أول: إذا فشل بيوقف هون وما منرفع شي
        val remote = SupabaseClient.pullRecords(ctx)
        val plan = SyncMerge.plan(collectLocal(ctx, dao), remote, { it.kind + ":" + it.id }, ::changedAt)
        var applied = 0
        val env = mutableListOf<EnvelopeEntity>(); val tx = mutableListOf<TransactionEntity>()
        val debts = mutableListOf<DebtEntity>(); val rules = mutableListOf<RuleEntity>()
        val delEnv = mutableListOf<String>()
        val delDebts = mutableListOf<String>()
        for (r in plan.toApply) {
            val d = r.data
            if (r.kind == "envelope" && r.deleted) { delEnv += r.id; continue }
            if (r.kind == "debt" && r.deleted) { delDebts += r.id; continue }
            try {
                when (r.kind) {
                    "envelope" -> env += EnvelopeEntity(r.id, d.getString("name"), d.optString("kind", "variable"), d.optDouble("budget", 0.0), r.updatedAt, d.optString("currency", "USD"))
                    "tx" -> tx += TransactionEntity(r.id, d.getString("kind"), d.optDouble("amount"), d.optString("currency", "USD"), d.optDouble("fx", 1.0),
                        d.optString("envelopeId"), d.optString("fromId"), d.optString("note"), d.optString("date"), r.updatedAt, r.deleted,
                        d.optString("sharedId"), d.optDouble("toAmount", 0.0), d.optDouble("marketFx", 0.0))
                    "debt" -> debts += DebtEntity(r.id, d.getString("name"), d.optString("direction", "owe"), d.optDouble("amount"), d.optString("currency", "USD"),
                        d.optDouble("fx", 1.0), d.optString("due"), d.optBoolean("paid"), r.updatedAt)
                    "rule" -> rules += RuleEntity(r.id, d.getString("name"), d.optDouble("amount"), d.optString("currency", "USD"), d.optInt("day", 1),
                        d.optString("envelopeId"), d.optBoolean("enabled", true), d.optString("createdAt", r.updatedAt), r.updatedAt)
                }
                applied++
            } catch (_: Exception) { }
        }
        if (delEnv.isNotEmpty()) dao.deleteEnvelopes(delEnv)
        if (delDebts.isNotEmpty()) dao.deleteDebts(delDebts)
        if (env.isNotEmpty()) dao.upsertEnvelopes(env)
        if (tx.isNotEmpty()) dao.upsertTransactions(tx)
        if (debts.isNotEmpty()) dao.upsertDebts(debts)
        if (rules.isNotEmpty()) dao.upsertRules(rules)
        SupabaseClient.pushRecords(ctx, plan.toPush)
        return "رفع ${plan.toPush.size} · نزّل $applied"
    }

    private fun changedAt(r: SupabaseClient.Rec): Long {
        val seed = r.kind == "envelope" && !r.deleted && SyncMerge.isUntouchedSeed(r.id, r.data.optString("name"),
            r.data.optString("kind"), r.data.optDouble("budget", 0.0), r.data.optString("currency", "USD"), r.updatedAt)
        return SyncMerge.millis(if (seed) SyncMerge.SEED_DATE else r.updatedAt)
    }

    private fun tombPrefs(ctx: Context) = ctx.getSharedPreferences("jeebty_tomb", Context.MODE_PRIVATE)

    fun addTombstones(ctx: Context, ids: List<String>, nowIso: String) {
        val p = tombPrefs(ctx)
        val set = (p.getStringSet("env", emptySet()) ?: emptySet()).toMutableSet()
        ids.forEach { set.add("$it|$nowIso") }
        p.edit().putStringSet("env", set).apply()
    }

    fun addDebtTombstones(ctx: Context, ids: List<String>, nowIso: String) {
        val p = tombPrefs(ctx)
        val set = (p.getStringSet("debt", emptySet()) ?: emptySet()).toMutableSet()
        ids.forEach { set.add("$it|$nowIso") }
        p.edit().putStringSet("debt", set).apply()
    }

    /** يسحب الظرف المشترك وأعضاءه ومصاريفه من السيرفر ويخزّنها محلياً */
    suspend fun syncShared(ctx: Context, dao: JeebtyDao) {
        val envId = SupabaseClient.mySharedEnvelopeId(ctx) ?: return
        val info = SupabaseClient.fetchShared(ctx, envId) ?: return
        val me = SupabaseClient.userId(ctx)
        val now = java.time.Instant.now().toString()
        val members = SupabaseClient.members(ctx, envId)
        dao.upsertSharedEnvelope(SharedEnvelopeEntity(info.id, info.name, info.budget, info.code, me, now))
        members.forEach { dao.upsertSharedMember(SharedMemberEntity(it.userId, info.id, it.name, false)) }
        val names = members.associate { it.userId to it.name }
        val fx = dao.getPrefsOnce()?.fxMarket ?: 1.0
        val txs = SupabaseClient.expenses(ctx, envId).map {
            TransactionEntity(id = it.id, kind = "expense", amount = it.amount, currency = it.currency, fx = fx,
                envelopeId = "shared", note = (it.note.ifBlank { info.name }) + (if (it.userId != me) " · ${names[it.userId] ?: ""}" else ""),
                date = it.spentOn.take(10), updatedAt = now, sharedId = info.id)
        }
        if (txs.isNotEmpty()) dao.upsertTransactions(txs)
    }

    private suspend fun collectLocal(ctx: Context, dao: JeebtyDao): List<SupabaseClient.Rec> {
        val out = mutableListOf<SupabaseClient.Rec>()
        (tombPrefs(ctx).getStringSet("env", emptySet()) ?: emptySet()).forEach {
            val (id, ts) = it.split("|", limit = 2).let { x -> x[0] to x.getOrElse(1) { "" } }
            out += SupabaseClient.Rec("envelope", id, JSONObject(), ts, true)
        }
        (tombPrefs(ctx).getStringSet("debt", emptySet()) ?: emptySet()).forEach {
            val (id, ts) = it.split("|", limit = 2).let { x -> x[0] to x.getOrElse(1) { "" } }
            out += SupabaseClient.Rec("debt", id, JSONObject(), ts, true)
        }
        dao.getEnvelopesOnce().forEach {
            out += SupabaseClient.Rec("envelope", it.id, JSONObject().put("name", it.name).put("kind", it.kind).put("budget", it.budget).put("currency", it.currency), it.updatedAt, false)
        }
        dao.getTransactionsOnce().filter { it.sharedId.isEmpty() }.forEach {
            out += SupabaseClient.Rec("tx", it.id, JSONObject().put("kind", it.kind).put("amount", it.amount).put("currency", it.currency).put("fx", it.fx)
                .put("envelopeId", it.envelopeId).put("fromId", it.fromId).put("note", it.note).put("date", it.date).put("sharedId", it.sharedId)
                .put("toAmount", it.toAmount).put("marketFx", it.marketFx), it.updatedAt, it.deleted)
        }
        dao.getDebtsOnce().forEach {
            out += SupabaseClient.Rec("debt", it.id, JSONObject().put("name", it.name).put("direction", it.direction).put("amount", it.amount)
                .put("currency", it.currency).put("fx", it.fx).put("due", it.due).put("paid", it.paid), it.updatedAt, false)
        }
        dao.getRulesOnce().forEach {
            out += SupabaseClient.Rec("rule", it.id, JSONObject().put("name", it.name).put("amount", it.amount).put("currency", it.currency)
                .put("day", it.day).put("envelopeId", it.envelopeId).put("enabled", it.enabled).put("createdAt", it.createdAt), it.updatedAt, false)
        }
        return out
    }
}
