package com.jeebty.app

import android.content.Context
import android.content.ContextWrapper
import android.content.SharedPreferences
import com.jeebty.app.data.*
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.runBlocking
import org.json.JSONArray
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import java.net.ServerSocket
import java.net.URLDecoder
import java.time.OffsetDateTime
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import kotlin.concurrent.thread

class FakePrefs : SharedPreferences {
    val m = HashMap<String, Any?>()
    override fun getAll(): MutableMap<String, *> = m
    override fun getString(k: String?, d: String?) = m[k] as String? ?: d
    @Suppress("UNCHECKED_CAST") override fun getStringSet(k: String?, d: MutableSet<String>?) = m[k] as MutableSet<String>? ?: d
    override fun getInt(k: String?, d: Int) = m[k] as Int? ?: d
    override fun getLong(k: String?, d: Long) = m[k] as Long? ?: d
    override fun getFloat(k: String?, d: Float) = m[k] as Float? ?: d
    override fun getBoolean(k: String?, d: Boolean) = m[k] as Boolean? ?: d
    override fun contains(k: String?) = m.containsKey(k)
    override fun registerOnSharedPreferenceChangeListener(l: SharedPreferences.OnSharedPreferenceChangeListener?) {}
    override fun unregisterOnSharedPreferenceChangeListener(l: SharedPreferences.OnSharedPreferenceChangeListener?) {}
    override fun edit(): SharedPreferences.Editor = Ed()
    inner class Ed : SharedPreferences.Editor {
        private fun put(k: String?, v: Any?): SharedPreferences.Editor { m[k!!] = v; return this }
        override fun putString(k: String?, v: String?) = put(k, v)
        override fun putStringSet(k: String?, v: MutableSet<String>?) = put(k, v)
        override fun putInt(k: String?, v: Int) = put(k, v)
        override fun putLong(k: String?, v: Long) = put(k, v)
        override fun putFloat(k: String?, v: Float) = put(k, v)
        override fun putBoolean(k: String?, v: Boolean) = put(k, v)
        override fun remove(k: String?): SharedPreferences.Editor { m.remove(k); return this }
        override fun clear(): SharedPreferences.Editor { m.clear(); return this }
        override fun commit() = true
        override fun apply() {}
    }
}

class FakeCtx : ContextWrapper(null) {
    private val all = HashMap<String, FakePrefs>()
    override fun getSharedPreferences(n: String?, mode: Int): SharedPreferences = all.getOrPut(n!!) { FakePrefs() }
}

class FakeDao : JeebtyDao {
    val env = LinkedHashMap<String, EnvelopeEntity>(); val tx = LinkedHashMap<String, TransactionEntity>()
    val debt = LinkedHashMap<String, DebtEntity>(); val rule = LinkedHashMap<String, RuleEntity>()
    override fun observeEnvelopes(): Flow<List<EnvelopeEntity>> = emptyFlow()
    override suspend fun getEnvelopesOnce() = env.values.toList()
    override suspend fun upsertEnvelopes(items: List<EnvelopeEntity>) { items.forEach { env[it.id] = it } }
    override suspend fun upsertEnvelope(item: EnvelopeEntity) { env[item.id] = item }
    override fun observeTransactions(): Flow<List<TransactionEntity>> = emptyFlow()
    override suspend fun getTransactionsOnce() = tx.values.toList()
    override suspend fun upsertTransaction(item: TransactionEntity) { tx[item.id] = item }
    override suspend fun upsertTransactions(items: List<TransactionEntity>) { items.forEach { tx[it.id] = it } }
    override suspend fun deleteEnvelopes(ids: List<String>) { ids.forEach { env.remove(it) } }
    override suspend fun softDeleteTxForEnvelopes(ids: List<String>, now: String) {}
    override suspend fun getDebtsOnce() = debt.values.toList()
    override suspend fun getRulesOnce() = rule.values.toList()
    override fun observeDebts(): Flow<List<DebtEntity>> = emptyFlow()
    override suspend fun upsertDebt(item: DebtEntity) { debt[item.id] = item }
    override suspend fun upsertDebts(items: List<DebtEntity>) { items.forEach { debt[it.id] = it } }
    override suspend fun deleteDebt(id: String) { debt.remove(id) }
    override suspend fun deleteDebts(ids: List<String>) { ids.forEach { debt.remove(it) } }
    override fun observeRules(): Flow<List<RuleEntity>> = emptyFlow()
    override suspend fun upsertRule(item: RuleEntity) { rule[item.id] = item }
    override suspend fun upsertRules(items: List<RuleEntity>) { items.forEach { rule[it.id] = it } }
    override fun observeJobs(): Flow<List<JobEntity>> = emptyFlow()
    override suspend fun getJobById(id: String): JobEntity? = null
    override suspend fun upsertJob(item: JobEntity) {}
    override suspend fun deleteJob(id: String) {}
    override fun observeSharedEnvelope(): Flow<SharedEnvelopeEntity?> = emptyFlow()
    override suspend fun upsertSharedEnvelope(item: SharedEnvelopeEntity) {}
    override fun observeSharedMembers(): Flow<List<SharedMemberEntity>> = emptyFlow()
    override suspend fun upsertSharedMember(item: SharedMemberEntity) {}
    override fun observePrefs(): Flow<UserPrefsEntity?> = emptyFlow()
    override suspend fun getPrefsOnce(): UserPrefsEntity? = null
    override suspend fun upsertPrefs(prefs: UserPrefsEntity) {}
}

/** local stand-in for the records table: 1000-row cap, +00:00 dates, whole batch refused on a repeated key */
class FakeServer {
    val rows = LinkedHashMap<String, JSONObject>()
    var pushedRows = 0; var gets = 0; var failGetFrom = Int.MAX_VALUE
    private val ss = ServerSocket(18099, 50, java.net.InetAddress.getByName("127.0.0.1"))
    private val fmt = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss[.SSSSSS]xxx")
    init { thread(isDaemon = true) { while (!ss.isClosed) try { serve(ss.accept()) } catch (_: java.net.SocketException) { } } }
    fun stop() = ss.close()
    fun norm(s: String) = OffsetDateTime.parse(s).withOffsetSameInstant(ZoneOffset.UTC).let {
        if (it.nano == 0) it.format(DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ssxxx")) else it.format(DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss.SSSSSSxxx")) }
    fun put(kind: String, id: String, at: String, deleted: Boolean = false, data: JSONObject = JSONObject()) {
        rows["$kind:$id"] = JSONObject().put("kind", kind).put("id", id).put("data", data).put("updated_at", norm(at)).put("deleted", deleted)
    }
    private fun serve(s: java.net.Socket) = s.use {
        val inp = s.getInputStream().buffered()
        fun line(): String { val sb = StringBuilder(); while (true) { val c = inp.read(); if (c < 0 || c == 10) break; if (c != 13) sb.append(c.toChar()) }; return sb.toString() }
        val (method, path) = line().split(" ").let { p -> p[0] to p[1] }
        var len = 0
        while (true) { val h = line(); if (h.isEmpty()) break; if (h.startsWith("Content-Length:", true)) len = h.substringAfter(":").trim().toInt() }
        val buf = ByteArray(len); var n = 0; while (n < len) n += inp.read(buf, n, len - n)
        val (code, body) = try { handle(method, path, String(buf)) } catch (e: Exception) { 400 to JSONObject().put("message", e.toString()).toString() }
        val b = body.toByteArray()
        s.getOutputStream().apply { write("HTTP/1.1 $code X\r\nContent-Type: application/json\r\nContent-Length: ${b.size}\r\nConnection: close\r\n\r\n".toByteArray()); write(b); flush() }
    }
    private fun handle(method: String, path: String, body: String): Pair<Int, String> {
        check(path.startsWith("/rest/v1/records?")) { path }
        val q = path.substringAfter("?").split("&").associate { it.substringBefore("=") to URLDecoder.decode(it.substringAfter("="), "UTF-8") }
        if (method == "GET") {
            if (++gets >= failGetFrom) return 503 to "{\"message\":\"down\"}"
            val list = if (q["order"] == "kind.asc,id.asc") rows.values.sortedWith(compareBy({ it.getString("kind") }, { it.getString("id") })) else rows.values.toList()
            val page = list.drop(q["offset"]?.toInt() ?: 0).take(minOf(1000, q["limit"]!!.toInt()))
            return 200 to JSONArray(page).toString()
        }
        val arr = JSONArray(body); val seen = HashSet<String>()
        val batch = (0 until arr.length()).map { arr.getJSONObject(it) }
        batch.forEach { check(seen.add(it.getString("kind") + ":" + it.getString("id"))) { "ON CONFLICT cannot affect row a second time" }; norm(it.getString("updated_at")) }
        batch.forEach { put(it.getString("kind"), it.getString("id"), it.getString("updated_at"), it.getBoolean("deleted"), it.getJSONObject("data")); pushedRows++ }
        return 201 to ""
    }
}

class SyncE2ETest {
    private lateinit var srv: FakeServer
    @Before fun up() { assertEquals("http://127.0.0.1:18099", SupabaseConfig.URL); srv = FakeServer() }
    @After fun down() { srv.stop() }

    private fun phone(seedDate: String? = null): Pair<FakeCtx, FakeDao> {
        val c = FakeCtx()
        c.getSharedPreferences("sb_session", 0).edit().putString("access", "a").putString("refresh", "r").putString("uid", "u").putLong("exp", Long.MAX_VALUE).apply()
        val d = FakeDao()
        JeebtyDatabase.DEFAULT_ENVELOPES.forEach { d.env[it.id] = if (seedDate == null) it else it.copy(updatedAt = seedDate) }
        return c to d
    }
    private fun envData(name: String, budget: Double) = JSONObject().put("name", name).put("kind", "variable").put("budget", budget).put("currency", "USD")
    private fun txData(a: Double) = JSONObject().put("kind", "expense").put("amount", a).put("currency", "USD").put("fx", 1.0).put("envelopeId", "food").put("date", "2026-12-05")
    private fun sync(p: Pair<FakeCtx, FakeDao>) = runBlocking { SyncEngine.sync(p.first, p.second) }
    private fun tx(id: String, at: String, a: Double = 5.0) = TransactionEntity(id, "expense", a, "USD", 1.0, "food", date = "2026-12-05", updatedAt = at)

    private fun fillCloud() {
        // a budget from a restored backup, dated before the old seed date
        srv.put("envelope", "food", "2026-11-20T08:00:00Z", data = envData("أكل", 120.0))
        srv.put("envelope", "outings", "2026-12-10T08:00:00Z", deleted = true)
        srv.put("envelope", "own", "2026-12-06T08:00:00Z", data = envData("سفر", 0.0))
        for (i in 1..2503) srv.put("tx", "t%05d".format(i), "2026-12-05T10:00:00Z", data = txData(i.toDouble()))
    }

    private fun newPhone(seedDate: String?) {
        fillCloud()
        val p = phone(seedDate); sync(p)
        assertEquals("cloud budget kept", 120.0, srv.rows["envelope:food"]!!.getJSONObject("data").getDouble("budget"), 0.0)
        assertTrue("cloud deletion kept", srv.rows["envelope:outings"]!!.getBoolean("deleted"))
        assertEquals(120.0, p.second.env["food"]!!.budget, 0.0)
        assertNull(p.second.env["outings"]); assertNotNull(p.second.env["own"])
        assertEquals("all records", 2503, p.second.tx.size)
        assertEquals("second sync is quiet", "رفع 0 · نزّل 0", sync(p))
    }
    @Test fun newPhoneGetsEverything() = newPhone(null)
    @Test fun installWithOldSeedDate() = newPhone("2026-12-01T00:00:00Z")

    @Test fun moreThanOnePageArrives() {
        for (i in 1..2503) srv.put("tx", "t%05d".format(i), "2026-12-05T10:00:00Z", data = txData(1.0))
        val p = phone(); sync(p); assertEquals(2503, p.second.tx.size)
    }

    @Test fun guestDataUploads() {
        val p = phone()
        p.second.tx["g1"] = tx("g1", "2026-12-20T10:00:00.123Z")
        p.second.debt["d1"] = DebtEntity("d1", "سامر", "owe", 10.0, "USD", 1.0, "", false, "2026-12-20T10:00:00.123Z")
        p.second.rule["r1"] = RuleEntity("r1", "نت", 5.0, "USD", 1, "rent", true, "2026-12-20T10:00:00Z", "2026-12-20T10:00:00Z")
        sync(p)
        assertEquals(setOf("tx:g1", "debt:d1", "rule:r1") + JeebtyDatabase.DEFAULT_ENVELOPES.map { "envelope:" + it.id }, srv.rows.keys.toSet())
        assertEquals("رفع 0 · نزّل 0", sync(p))
    }

    @Test fun guestDataJoinsExistingAccount() {
        srv.put("tx", "c1", "2026-12-05T10:00:00Z", data = txData(9.0))
        val p = phone(); p.second.tx["g1"] = tx("g1", "2026-12-20T10:00:00Z"); sync(p)
        assertEquals(setOf("c1", "g1"), p.second.tx.keys.toSet()); assertNotNull(srv.rows["tx:g1"]); assertNotNull(srv.rows["tx:c1"])
    }

    @Test fun onlyTheEditedRowUploads() {
        for (i in 1..300) srv.put("tx", "t$i", "2026-12-05T10:00:00Z", data = txData(1.0))
        val p = phone(); sync(p); srv.pushedRows = 0
        p.second.tx["t7"] = tx("t7", "2026-12-21T10:00:00Z", 77.0)
        sync(p)
        assertEquals(1, srv.pushedRows); assertEquals(77.0, srv.rows["tx:t7"]!!.getJSONObject("data").getDouble("amount"), 0.0)
    }

    @Test fun deletionsUploadAndReachAnotherPhone() {
        val a = phone(); a.second.debt["d1"] = DebtEntity("d1", "سامر", "owe", 10.0, "USD", 1.0, "", false, "2026-12-20T10:00:00Z"); sync(a)
        val b = phone(); sync(b); assertNotNull(b.second.debt["d1"])
        a.second.env.remove("food"); SyncEngine.addTombstones(a.first, listOf("food"), "2026-12-21T10:00:00Z")
        a.second.debt.remove("d1"); SyncEngine.addDebtTombstones(a.first, listOf("d1"), "2026-12-21T10:00:00Z")
        sync(a)
        assertTrue(srv.rows["envelope:food"]!!.getBoolean("deleted")); assertTrue(srv.rows["debt:d1"]!!.getBoolean("deleted"))
        sync(b); assertNull(b.second.env["food"]); assertNull(b.second.debt["d1"])
        assertNull(a.second.env["food"])
    }

    @Test fun failedDownloadUploadsNothing() {
        fillCloud(); srv.failGetFrom = 2
        val p = phone(); p.second.tx["g1"] = tx("g1", "2026-12-20T10:00:00Z")
        try { sync(p); fail("should stop") } catch (_: SbException) { }
        assertEquals(0, srv.pushedRows); assertEquals(setOf("g1"), p.second.tx.keys.toSet())
        srv.failGetFrom = Int.MAX_VALUE; sync(p)
        assertEquals(2504, p.second.tx.size); assertNotNull(srv.rows["tx:g1"])
    }

    @Test fun restoredBackupBeatsAnEarlierDeletion() {
        srv.put("tx", "t1", "2026-12-20T10:00:00Z", deleted = true, data = txData(4.0))
        val p = phone(); sync(p)
        p.second.tx["t1"] = tx("t1", "2026-12-21T10:00:00Z") // importExcel stamps the restore time
        sync(p); assertFalse(srv.rows["tx:t1"]!!.getBoolean("deleted")); assertFalse(p.second.tx["t1"]!!.deleted)
    }
}
