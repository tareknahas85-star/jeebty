package com.jeebty.app.data

import android.content.Context
import android.net.Uri
import android.util.Xml
import org.xmlpull.v1.XmlPullParser
import java.io.ByteArrayInputStream
import java.io.InputStream
import java.util.zip.ZipInputStream

data class ImportedBackup(
    val transactions: List<TransactionEntity>,
    val envelopes: List<EnvelopeEntity>,
    val debts: List<DebtEntity>,
    val rules: List<RuleEntity>
)

object XlsxImporter {
    fun importFromUri(context: Context, uri: Uri): ImportedBackup {
        val stream = context.contentResolver.openInputStream(uri)
            ?: throw IllegalStateException("Cannot open file")
        return stream.use { parseWorkbook(it) }
    }

    fun parseWorkbook(input: InputStream): ImportedBackup {
        val entries = mutableMapOf<String, ByteArray>()
        ZipInputStream(input).use { zip ->
            var entry = zip.nextEntry
            while (entry != null) {
                if (!entry.isDirectory) {
                    entries[entry.name] = zip.readBytes()
                }
                entry = zip.nextEntry
            }
        }
        val sharedStrings = entries["xl/sharedStrings.xml"]?.let { parseSharedStrings(it) } ?: emptyList()
        val rels = entries["xl/_rels/workbook.xml.rels"]?.let { parseRels(it) } ?: emptyMap()
        val sheetTargets = entries["xl/workbook.xml"]?.let { parseWorkbookSheets(it, rels) } ?: emptyMap()

        fun rowsFor(sheetName: String): List<Map<String, String>> {
            val target = sheetTargets[sheetName] ?: return emptyList()
            val bytes = entries[target] ?: return emptyList()
            val grid = parseSheet(bytes, sharedStrings)
            if (grid.isEmpty()) return emptyList()
            val headers = grid.first()
            return grid.drop(1).mapNotNull { row ->
                if (row.all { it.isBlank() }) null
                else headers.mapIndexed { idx, h -> h to row.getOrElse(idx) { "" } }.toMap()
            }
        }

        val txs = rowsFor("العمليات").mapNotNull { m ->
            val id = m["id"]?.ifBlank { null } ?: return@mapNotNull null
            val amt = m["amount"]?.toDoubleOrNull() ?: return@mapNotNull null
            TransactionEntity(
                id = id,
                kind = m["kind"] ?: "expense",
                amount = amt,
                currency = if (m["currency"] == "SYP") "SYP" else "USD",
                fx = m["fx"]?.toDoubleOrNull()?.takeIf { it > 0 } ?: (if (m["currency"] == "SYP") 0.0 else 1.0),
                toAmount = m["toAmount"]?.toDoubleOrNull() ?: 0.0,
                marketFx = m["marketFx"]?.toDoubleOrNull() ?: 0.0,
                envelopeId = m["envelopeId"] ?: "",
                fromId = m["fromId"] ?: "",
                note = m["note"] ?: "",
                date = m["date"] ?: "",
                updatedAt = m["updatedAt"] ?: "",
                deleted = m["deleted"] == "true" || m["deleted"] == "1",
                sharedId = m["sharedId"] ?: ""
            )
        }
        val envs = rowsFor("الظروف").mapNotNull { m ->
            val id = m["id"]?.ifBlank { null } ?: return@mapNotNull null
            val name = m["name"]?.ifBlank { null } ?: return@mapNotNull null
            EnvelopeEntity(
                id = id,
                name = name,
                kind = m["kind"] ?: "variable",
                budget = m["budget"]?.toDoubleOrNull() ?: 0.0,
                updatedAt = m["updatedAt"] ?: "",
                currency = if (m["currency"] == "SYP") "SYP" else "USD"
            )
        }
        val debts = rowsFor("الديون").mapNotNull { m ->
            val id = m["id"]?.ifBlank { null } ?: return@mapNotNull null
            val name = m["name"]?.ifBlank { null } ?: return@mapNotNull null
            val amt = m["amount"]?.toDoubleOrNull() ?: return@mapNotNull null
            DebtEntity(
                id = id,
                name = name,
                direction = if (m["direction"] == "owe") "owe" else "owed",
                amount = amt,
                currency = if (m["currency"] == "SYP") "SYP" else "USD",
                fx = m["fx"]?.toDoubleOrNull()?.takeIf { it > 0 } ?: 1.0,
                due = m["due"] ?: "",
                paid = m["paid"] == "true" || m["paid"] == "1",
                updatedAt = m["updatedAt"] ?: ""
            )
        }
        val rules = rowsFor("المصاريف الثابتة").mapNotNull { m ->
            val id = m["id"]?.ifBlank { null } ?: return@mapNotNull null
            val name = m["name"]?.ifBlank { null } ?: return@mapNotNull null
            val amt = m["amount"]?.toDoubleOrNull() ?: return@mapNotNull null
            RuleEntity(
                id = id,
                name = name,
                amount = amt,
                currency = if (m["currency"] == "SYP") "SYP" else "USD",
                day = (m["day"]?.toDoubleOrNull()?.toInt() ?: 1).coerceIn(1, 31),
                envelopeId = m["envelopeId"] ?: "rent",
                enabled = m["enabled"] == "true" || m["enabled"] == "1",
                createdAt = m["createdAt"] ?: "",
                updatedAt = m["updatedAt"] ?: ""
            )
        }
        if (txs.isEmpty() && envs.isEmpty() && debts.isEmpty() && rules.isEmpty() && sheetTargets.isEmpty()) {
            throw IllegalArgumentException("Invalid workbook")
        }
        return ImportedBackup(txs, envs, debts, rules)
    }

    private fun parseSharedStrings(bytes: ByteArray): List<String> {
        val list = mutableListOf<String>()
        val parser = Xml.newPullParser().apply { setInput(ByteArrayInputStream(bytes), "UTF-8") }
        var inSi = false
        val sb = StringBuilder()
        while (parser.eventType != XmlPullParser.END_DOCUMENT) {
            when (parser.eventType) {
                XmlPullParser.START_TAG -> {
                    if (parser.name == "si") { inSi = true; sb.setLength(0) }
                    else if (inSi && parser.name == "t") { sb.append(parser.nextText()) }
                }
                XmlPullParser.END_TAG -> if (parser.name == "si") { inSi = false; list.add(sb.toString()) }
            }
            parser.next()
        }
        return list
    }

    private fun parseRels(bytes: ByteArray): Map<String, String> {
        val map = mutableMapOf<String, String>()
        val parser = Xml.newPullParser().apply { setInput(ByteArrayInputStream(bytes), "UTF-8") }
        while (parser.eventType != XmlPullParser.END_DOCUMENT) {
            if (parser.eventType == XmlPullParser.START_TAG && parser.name == "Relationship") {
                val id = parser.getAttributeValue(null, "Id")
                val target = parser.getAttributeValue(null, "Target")?.removePrefix("/")
                if (id != null && target != null) {
                    map[id] = if (target.startsWith("xl/")) target else "xl/$target"
                }
            }
            parser.next()
        }
        return map
    }

    private fun parseWorkbookSheets(bytes: ByteArray, rels: Map<String, String>): Map<String, String> {
        val map = mutableMapOf<String, String>()
        val parser = Xml.newPullParser().apply { setInput(ByteArrayInputStream(bytes), "UTF-8") }
        while (parser.eventType != XmlPullParser.END_DOCUMENT) {
            if (parser.eventType == XmlPullParser.START_TAG && parser.name == "sheet") {
                val name = parser.getAttributeValue(null, "name")
                val rId = parser.getAttributeValue("http://schemas.openxmlformats.org/officeDocument/2006/relationships", "id")
                    ?: parser.getAttributeValue(null, "r:id")
                val target = rels[rId]
                if (name != null && target != null) map[name] = target
            }
            parser.next()
        }
        return map
    }

    private fun parseSheet(bytes: ByteArray, shared: List<String>): List<List<String>> {
        val rows = mutableListOf<List<String>>()
        val parser = Xml.newPullParser().apply { setInput(ByteArrayInputStream(bytes), "UTF-8") }
        var curRow = mutableListOf<String>()
        var cellType = ""
        var colIdx = 0
        while (parser.eventType != XmlPullParser.END_DOCUMENT) {
            when (parser.eventType) {
                XmlPullParser.START_TAG -> when (parser.name) {
                    "row" -> curRow = mutableListOf()
                    "c" -> {
                        cellType = parser.getAttributeValue(null, "t") ?: ""
                        colIdx = refToColIndex(parser.getAttributeValue(null, "r") ?: "")
                        while (curRow.size <= colIdx) curRow.add("")
                    }
                    "v" -> {
                        val raw = parser.nextText()
                        val valStr = when (cellType) {
                            "s" -> shared.getOrElse(raw.toIntOrNull() ?: -1) { "" }
                            "b" -> if (raw == "1") "true" else "false"
                            else -> raw
                        }
                        if (colIdx < curRow.size) curRow[colIdx] = valStr
                    }
                    "t" -> if (cellType == "inlineStr" && colIdx < curRow.size) {
                        curRow[colIdx] = parser.nextText()
                    }
                }
                XmlPullParser.END_TAG -> if (parser.name == "row") rows.add(curRow)
            }
            parser.next()
        }
        return rows
    }

    private fun refToColIndex(ref: String): Int {
        var col = 0
        for (ch in ref) {
            if (ch in 'A'..'Z') col = col * 26 + (ch - 'A' + 1)
            else break
        }
        return (col - 1).coerceAtLeast(0)
    }
}
