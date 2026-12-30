package com.jeebty.app.data

import android.content.Context
import android.content.Intent
import android.os.Environment
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

object XlsxExporter {
    fun exportAndShare(
        context: Context,
        dateStr: String,
        transactions: List<TransactionEntity>,
        envelopes: List<EnvelopeEntity>,
        debts: List<DebtEntity>,
        rules: List<RuleEntity>
    ): File {
        val fileName = "جيبتي-$dateStr.xlsx"
        val cacheDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(cacheDir, fileName)
        writeWorkbook(file, transactions, envelopes, debts, rules)

        val dlDir = context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS)
        if (dlDir != null) {
            dlDir.mkdirs()
            val copy = File(dlDir, fileName)
            file.copyTo(copy, overwrite = true)
        }

        try {
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(shareIntent, com.jeebty.app.ui.Tr.t("تصدير نسخة جيبتي Excel")).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
        } catch (_: Exception) {
        }
        return file
    }

    fun writeWorkbook(
        file: File,
        transactions: List<TransactionEntity>,
        envelopes: List<EnvelopeEntity>,
        debts: List<DebtEntity>,
        rules: List<RuleEntity>
    ) {
        val sheets = listOf(
            "العمليات" to buildTxRows(transactions),
            "الظروف" to buildEnvRows(envelopes),
            "الديون" to buildDebtRows(debts),
            "المصاريف الثابتة" to buildRuleRows(rules)
        )
        ZipOutputStream(FileOutputStream(file)).use { zip ->
            putEntry(zip, "[Content_Types].xml", contentTypesXml(sheets.size))
            putEntry(zip, "_rels/.rels", rootRelsXml())
            putEntry(zip, "xl/workbook.xml", workbookXml(sheets.map { it.first }))
            putEntry(zip, "xl/_rels/workbook.xml.rels", workbookRelsXml(sheets.size))
            sheets.forEachIndexed { idx, (_, rows) ->
                putEntry(zip, "xl/worksheets/sheet${idx + 1}.xml", sheetXml(rows))
            }
        }
    }

    private fun buildTxRows(list: List<TransactionEntity>): List<List<Any>> {
        val header = listOf("id", "kind", "amount", "currency", "fx", "envelopeId", "fromId", "note", "date", "updatedAt", "deleted", "sharedId", "toAmount", "marketFx")
        val body = list.map {
            listOf(it.id, it.kind, it.amount, it.currency, it.fx, it.envelopeId, it.fromId, it.note, it.date, it.updatedAt, it.deleted, it.sharedId, it.toAmount, it.marketFx)
        }
        return listOf(header) + body
    }

    private fun buildEnvRows(list: List<EnvelopeEntity>): List<List<Any>> {
        val header = listOf("id", "name", "kind", "budget", "updatedAt", "currency")
        val body = list.map { listOf(it.id, it.name, it.kind, it.budget, it.updatedAt, it.currency) }
        return listOf(header) + body
    }

    private fun buildDebtRows(list: List<DebtEntity>): List<List<Any>> {
        val header = listOf("id", "name", "direction", "amount", "currency", "fx", "due", "paid", "updatedAt")
        val body = list.map { listOf(it.id, it.name, it.direction, it.amount, it.currency, it.fx, it.due, it.paid, it.updatedAt) }
        return listOf(header) + body
    }

    private fun buildRuleRows(list: List<RuleEntity>): List<List<Any>> {
        val header = listOf("id", "name", "amount", "currency", "day", "envelopeId", "enabled", "createdAt", "updatedAt")
        val body = list.map { listOf(it.id, it.name, it.amount, it.currency, it.day, it.envelopeId, it.enabled, it.createdAt, it.updatedAt) }
        return listOf(header) + body
    }

    private fun putEntry(zip: ZipOutputStream, name: String, content: String) {
        zip.putNextEntry(ZipEntry(name))
        zip.write(content.toByteArray(Charsets.UTF_8))
        zip.closeEntry()
    }

    private fun esc(s: String): String = s
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")

    private fun colRef(colIdx: Int): String {
        var n = colIdx + 1
        val sb = StringBuilder()
        while (n > 0) {
            val rem = (n - 1) % 26
            sb.append(('A'.code + rem).toChar())
            n = (n - 1) / 26
        }
        return sb.reverse().toString()
    }

    private fun sheetXml(rows: List<List<Any>>): String {
        val sb = StringBuilder()
        sb.append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        sb.append("""<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main"><sheetData>""")
        rows.forEachIndexed { rIdx, row ->
            val rNum = rIdx + 1
            sb.append("""<row r="$rNum">""")
            row.forEachIndexed { cIdx, v ->
                val ref = "${colRef(cIdx)}$rNum"
                when (v) {
                    is Number -> sb.append("""<c r="$ref" t="n"><v>$v</v></c>""")
                    is Boolean -> sb.append("""<c r="$ref" t="b"><v>${if (v) 1 else 0}</v></c>""")
                    else -> sb.append("""<c r="$ref" t="inlineStr"><is><t>${esc(v.toString())}</t></is></c>""")
                }
            }
            sb.append("</row>")
        }
        sb.append("</sheetData></worksheet>")
        return sb.toString()
    }

    private fun contentTypesXml(count: Int): String {
        val overrides = (1..count).joinToString("") {
            """<Override PartName="/xl/worksheets/sheet$it.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>"""
        }
        return """<?xml version="1.0" encoding="UTF-8" standalone="yes"?><Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types"><Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/><Default Extension="xml" ContentType="application/xml"/><Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>$overrides</Types>"""
    }

    private fun rootRelsXml() =
        """<?xml version="1.0" encoding="UTF-8" standalone="yes"?><Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships"><Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/></Relationships>"""

    private fun workbookXml(names: List<String>): String {
        val s = names.mapIndexed { idx, name ->
            """<sheet name="${esc(name)}" sheetId="${idx + 1}" r:id="rId${idx + 1}"/>"""
        }.joinToString("")
        return """<?xml version="1.0" encoding="UTF-8" standalone="yes"?><workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships"><sheets>$s</sheets></workbook>"""
    }

    private fun workbookRelsXml(count: Int): String {
        val rels = (1..count).joinToString("") {
            """<Relationship Id="rId$it" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet$it.xml"/>"""
        }
        return """<?xml version="1.0" encoding="UTF-8" standalone="yes"?><Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">$rels</Relationships>"""
    }
}
