package com.jeebty.app.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jeebty.app.data.TransactionEntity
import com.jeebty.app.theme.BeirutiFont
import com.jeebty.app.theme.IbmPlexFont
import com.jeebty.app.theme.LocalJeebtyPalette

/** نافذة تعديل/حذف حركة (دخل أو مصروف). التصريف: حذف فقط. */
@Composable
fun TxEditDialog(
    tx: TransactionEntity,
    onDismiss: () -> Unit,
    onSave: (id: String, amount: String, note: String, date: String, fx: String) -> Unit,
    onDelete: (id: String) -> Unit
) {
    val p = LocalJeebtyPalette.current
    val editable = tx.kind == "income" || tx.kind == "expense"
    var amount by remember(tx.id) { mutableStateOf(com.jeebty.app.viewmodel.LedgerUtils.formatNum(tx.amount).replace(",", "")) }
    var note by remember(tx.id) { mutableStateOf(tx.note) }
    var date by remember(tx.id) { mutableStateOf(tx.date) }
    var fxStr by remember(tx.id) {
        mutableStateOf(if (tx.fx > 1.0) com.jeebty.app.viewmodel.LedgerUtils.formatNum(tx.fx).replace(",", "") else "")
    }
    var confirmDelete by remember(tx.id) { mutableStateOf(false) }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            containerColor = p.card,
            title = { Text("حذف الحركة؟", fontFamily = BeirutiFont, fontWeight = FontWeight.Bold, color = p.foreground) },
            text = { Text("رح تنحذف هالحركة وبيتغيّر رصيد الظرف. ما في رجعة.", fontFamily = IbmPlexFont, fontSize = 14.sp, color = p.mutedForeground) },
            confirmButton = {
                TextButton(onClick = { onDelete(tx.id) }) {
                    Text("احذف", color = p.burgundy, fontFamily = IbmPlexFont, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("إلغاء", fontFamily = IbmPlexFont, color = p.mutedForeground) } }
        )
        return
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = p.card,
        title = {
            Text(
                when (tx.kind) { "income" -> "تعديل الدخل"; "expense" -> "تعديل المصروف"; else -> "حذف التصريف" },
                fontFamily = BeirutiFont, fontWeight = FontWeight.Bold, color = p.foreground
            )
        },
        text = {
            if (editable) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    FieldContainer("المبلغ (${if (tx.currency == "USD") "دولار" else "ليرة"})") {
                        StyledTextField(amount, { amount = it }, keyboardType = KeyboardType.Decimal)
                    }
                    FieldContainer(if (tx.kind == "income") "مصدر الدخل" else "ملاحظة") {
                        StyledTextField(note, { note = it }, hint = if (tx.kind == "income") "راتب، عمل حر..." else "تفاصيل (اختياري)")
                    }
                    FieldContainer("سعر الصرف وقت العملية (ل.س لكل 1$)") {
                        StyledTextField(fxStr, { fxStr = it }, hint = "اختياري", keyboardType = KeyboardType.Decimal)
                    }
                    FieldContainer("التاريخ (YYYY-MM-DD)") {
                        StyledTextField(date, { date = it }, keyboardType = KeyboardType.Number)
                    }
                }
            } else {
                Text("التصريف ما بينعدّل. إذا غلطت احذفو وسجّلو من جديد.", fontFamily = IbmPlexFont, fontSize = 14.sp, color = p.mutedForeground)
            }
        },
        confirmButton = {
            if (editable) {
                TextButton(onClick = { onSave(tx.id, amount, note, date, fxStr) }) {
                    Text("حفظ", color = p.primary, fontFamily = IbmPlexFont, fontWeight = FontWeight.Bold)
                }
            }
        },
        dismissButton = {
            Row {
                TextButton(onClick = { confirmDelete = true }) {
                    Text("احذف", color = p.burgundy, fontFamily = IbmPlexFont, fontWeight = FontWeight.Bold)
                }
                TextButton(onClick = onDismiss) { Text("إلغاء", fontFamily = IbmPlexFont, color = p.mutedForeground) }
            }
        }
    )
}
