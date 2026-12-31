package com.jeebty.app

import com.jeebty.app.data.JeebtyDatabase
import com.jeebty.app.data.SyncMerge
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class SyncMergeTest {
    private data class Row(val id: String, val at: String, val value: String = "", val deleted: Boolean = false)

    private fun plan(local: List<Row>, remote: List<Row>) = SyncMerge.plan(local, remote, { it.id }, { SyncMerge.millis(it.at) })

    @Test fun sameMomentInAnyFormat() {
        val t = SyncMerge.millis("2026-12-05T10:00:00Z")
        listOf("2026-12-05T10:00:00+00:00", "2026-12-05T10:00:00.000Z", "2026-12-05T10:00:00.000000+00:00",
            "2026-12-05T13:00:00+03:00", "2026-12-05 10:00:00+00", "2026-12-05T10:00:00").forEach { assertEquals(it, t, SyncMerge.millis(it)) }
        assertTrue(SyncMerge.millis("2026-12-05T10:00:00.5+00:00") > SyncMerge.millis("2026-12-05T10:00:00Z"))
        assertEquals(0L, SyncMerge.millis(""))
        assertEquals(0L, SyncMerge.millis("2026-12-01"))
    }

    @Test fun newestWinsBothWays() {
        val p = plan(
            listOf(Row("a", "2026-12-05T10:00:00Z", "local"), Row("b", "2026-12-01T10:00:00Z", "local"), Row("same", "2026-12-05T10:00:00.120Z")),
            listOf(Row("a", "2026-12-04T10:00:00+00:00", "server"), Row("b", "2026-12-02T10:00:00+00:00", "server"), Row("same", "2026-12-05T10:00:00.12+00:00"))
        )
        assertEquals(listOf("a"), p.toPush.map { it.id })
        assertEquals(listOf("b"), p.toApply.map { it.id })
    }

    @Test fun missingRowsGoToTheOtherSide() {
        val p = plan(listOf(Row("guest", "2026-12-05T10:00:00Z")), listOf(Row("cloud", "2026-11-01T10:00:00Z")))
        assertEquals(listOf("guest"), p.toPush.map { it.id })
        assertEquals(listOf("cloud"), p.toApply.map { it.id })
    }

    @Test fun deletionsTravelAndStayDeleted() {
        val gone = Row("food", "2026-12-06T10:00:00Z", deleted = true)
        // محذوف عنا والسيرفر لسا عندو القديم: منرفع الحذف
        assertEquals(listOf(gone), plan(listOf(gone), listOf(Row("food", "2026-12-05T10:00:00Z"))).toPush)
        // محذوف بالسيرفر وعنا القديم: مننزّل الحذف وما منرجّع الظرف
        val p = plan(listOf(Row("food", SyncMerge.SEED_DATE)), listOf(gone))
        assertEquals(emptyList<Row>(), p.toPush)
        assertEquals(listOf(gone), p.toApply)
    }

    @Test fun oneCopyPerRowIsPushed() {
        val live = Row("x", "2026-12-07T10:00:00Z", "live")
        assertEquals(listOf(live), plan(listOf(Row("x", "2026-12-05T10:00:00Z", deleted = true), Row("x", "2026-12-06T10:00:00Z", deleted = true), live), emptyList()).toPush)
    }

    @Test fun readyMadeEnvelopesNeverWin() {
        assertEquals(6, JeebtyDatabase.DEFAULT_ENVELOPES.size)
        JeebtyDatabase.DEFAULT_ENVELOPES.forEach {
            assertEquals(0L, SyncMerge.millis(it.updatedAt))
            assertTrue(SyncMerge.isUntouchedSeed(it.id, it.name, it.kind, it.budget, it.currency, it.updatedAt))
            // النسخ القديمة نزّلتهن بهالتاريخ، والسيرفر بيرجّعو بشكل تاني
            assertTrue(SyncMerge.isUntouchedSeed(it.id, it.name, it.kind, it.budget, it.currency, "2026-12-01T00:00:00+00:00"))
            assertFalse(SyncMerge.isUntouchedSeed(it.id, it.name, it.kind, 50.0, it.currency, "2026-12-01T00:00:00Z"))
            assertFalse(SyncMerge.isUntouchedSeed(it.id, it.name, it.kind, it.budget, it.currency, "2026-12-09T00:00:00Z"))
        }
    }

    @Test fun everyPageIsFetched() {
        val server = (1..2503).toList()
        for (serverCap in listOf(100, 1000, 5000)) {
            val got = SyncMerge.fetchAll(1000) { offset, limit -> server.drop(offset).take(minOf(limit, serverCap)) }
            assertEquals(server, got)
        }
        assertEquals(emptyList<Int>(), SyncMerge.fetchAll(1000) { _, _ -> emptyList<Int>() })
    }

    @Test fun brokenPageStopsEverything() {
        try {
            SyncMerge.fetchAll(1000) { offset, _ -> if (offset == 0) listOf(1, 2) else throw IllegalStateException("offline") }
            fail("لازم يوقف")
        } catch (e: IllegalStateException) {
            assertEquals("offline", e.message)
        }
    }
}
