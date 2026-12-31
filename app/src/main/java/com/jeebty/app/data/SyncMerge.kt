package com.jeebty.app.data

import java.time.LocalDateTime
import java.time.OffsetDateTime
import java.time.ZoneOffset

/** قرارات المزامنة لحالها، بلا شبكة ولا قاعدة بيانات، مشان تنفحص بالاختبارات */
object SyncMerge {
    /** تاريخ الظروف الجاهزة: قديم عن قصد، مشان ما تغلب بيانات اليوزر أبداً */
    const val SEED_DATE = "1970-01-01T00:00:00Z"

    /** التاريخ يلي كانت الظروف الجاهزة تنزل فيه لحد 2.0.6 */
    private const val OLD_SEED_DATE = "2026-12-01T00:00:00Z"

    /** وقت حقيقي للمقارنة: Z و +00:00 وعدد خانات الكسر ما بيفرقو. بلا تاريخ مفهوم = أقدم شي */
    fun millis(iso: String): Long {
        val s = iso.trim().replace(' ', 'T').let { if (Regex("T.*[+-]\\d\\d$").containsMatchIn(it)) "$it:00" else it }
        return runCatching { OffsetDateTime.parse(s).toInstant().toEpochMilli() }
            .recoverCatching { LocalDateTime.parse(s).toInstant(ZoneOffset.UTC).toEpochMilli() }
            .getOrDefault(0L)
    }

    /** ظرف جاهز ما لمسو اليوزر (من أي نسخة)، فما إلو وزن قدام أي بيانات تانية */
    fun isUntouchedSeed(id: String, name: String, kind: String, budget: Double, currency: String, updatedAt: String): Boolean {
        val at = millis(updatedAt)
        if (at != millis(SEED_DATE) && at != millis(OLD_SEED_DATE)) return false
        return JeebtyDatabase.DEFAULT_ENVELOPES.any {
            it.id == id && it.name == name && it.kind == kind && it.budget == budget && it.currency == currency
        }
    }

    class Plan<T>(val toPush: List<T>, val toApply: List<T>)

    /** الأحدث بيغلب: منرفع يلي أحدث عنا أو ناقص بالسيرفر، ومننزّل يلي أحدث بالسيرفر أو ناقص عنا */
    fun <T> plan(local: List<T>, remote: List<T>, key: (T) -> String, at: (T) -> Long): Plan<T> {
        val mine = newestByKey(local, key, at)
        val theirs = newestByKey(remote, key, at)
        return Plan(
            toPush = mine.filter { (k, v) -> theirs[k].let { it == null || at(v) > at(it) } }.values.toList(),
            toApply = theirs.filter { (k, v) -> mine[k].let { it == null || at(v) > at(it) } }.values.toList()
        )
    }

    private fun <T> newestByKey(items: List<T>, key: (T) -> String, at: (T) -> Long): Map<String, T> {
        val out = LinkedHashMap<String, T>()
        for (i in items) {
            val old = out[key(i)]
            if (old == null || at(i) >= at(old)) out[key(i)] = i
        }
        return out
    }

    /** بيجيب دفعة ورا دفعة لحد ما ترجع دفعة فاضية، مهما كان حد السيرفر بالطلب الواحد */
    fun <T> fetchAll(pageSize: Int, fetchPage: (offset: Int, limit: Int) -> List<T>): List<T> {
        val out = mutableListOf<T>()
        while (true) {
            val page = fetchPage(out.size, pageSize)
            if (page.isEmpty()) return out
            out += page
        }
    }
}
