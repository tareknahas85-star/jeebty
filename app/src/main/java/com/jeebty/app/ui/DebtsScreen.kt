package com.jeebty.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jeebty.app.data.DebtEntity
import com.jeebty.app.icons.JibtiIcons
import com.jeebty.app.theme.BeirutiFont
import com.jeebty.app.theme.IbmPlexFont
import com.jeebty.app.theme.LocalJeebtyPalette
import com.jeebty.app.viewmodel.JeebtyUiState
import com.jeebty.app.viewmodel.LedgerUtils

@Composable
fun DebtsScreen(
    state: JeebtyUiState,
    onMarkPaid: (String) -> Unit,
    onEditDebt: (id: String, name: String, direction: String, amountStr: String, currency: String, fxStr: String, due: String, paid: Boolean) -> Unit = { _, _, _, _, _, _, _, _ -> },
    onDeleteDebt: (String) -> Unit = {}
) {
    val p = LocalJeebtyPalette.current
    var filter by remember { mutableStateOf("all") }
    var editingDebt by remember { mutableStateOf<DebtEntity?>(null) }
    val today = remember { LedgerUtils.todayDateStr() }
    val curr = state.displayCurrency
    val fallbackFx = state.prefs.fxMarket ?: 0.0

    editingDebt?.let { debt ->
        DebtEditDialog(
            debt = debt,
            onDismiss = { editingDebt = null },
            onSave = { id, name, dir, amt, cur, fx, due, paid ->
                onEditDebt(id, name, dir, amt, cur, fx, due, paid)
                editingDebt = null
            },
            onDelete = { id ->
                onDeleteDebt(id)
                editingDebt = null
            }
        )
    }

    val openDebts = remember(state.debts) { state.debts.filter { !it.paid } }
    val owedSum = remember(openDebts, curr, fallbackFx) {
        openDebts.filter { it.direction == "owed" }.sumOf { LedgerUtils.toDisplayCurrency(it.amount, it.currency, it.fx, curr, fallbackFx) }
    }
    val oweSum = remember(openDebts, curr, fallbackFx) {
        openDebts.filter { it.direction == "owe" }.sumOf { LedgerUtils.toDisplayCurrency(it.amount, it.currency, it.fx, curr, fallbackFx) }
    }
    val filtered = remember(state.debts, filter) {
        state.debts.filter { filter == "all" || it.direction == filter }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 4.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                HeroCard(modifier = Modifier.weight(1f), bgColor = p.hero, accentBorder = p.teal) {
                    Text("إلك عند الناس", fontFamily = IbmPlexFont, fontSize = 12.sp, color = p.heroForeground.copy(alpha = 0.8f))
                    Spacer(Modifier.height(4.dp))
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Text(
                            LedgerUtils.formatCompactMoney(owedSum, curr),
                            fontFamily = BeirutiFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 30.sp,
                            color = p.teal,
                            maxLines = 1
                        )
                    }
                }
                HeroCard(modifier = Modifier.weight(1f), bgColor = p.hero, accentBorder = p.burgundy) {
                    Text("عليك", fontFamily = IbmPlexFont, fontSize = 12.sp, color = p.heroForeground.copy(alpha = 0.85f))
                    Spacer(Modifier.height(4.dp))
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Text(
                            LedgerUtils.formatCompactMoney(oweSum, curr),
                            fontFamily = BeirutiFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 30.sp,
                            color = p.burgundy,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(999.dp))
                    .background(p.card)
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                listOf("all" to "الكل", "owed" to "إلي", "owe" to "علي").forEach { (key, label) ->
                    val active = filter == key
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(40.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(if (active) p.primary else Color.Transparent)
                            .clickable { filter = key },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            fontFamily = IbmPlexFont,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.sp,
                            color = if (active) p.primaryForeground else p.mutedForeground
                        )
                    }
                }
            }
        }

        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = p.card,
                border = BorderStroke(1.dp, p.border)
            ) {
                if (filtered.isEmpty()) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(JibtiIcons.BookOpen, contentDescription = null, tint = p.mutedForeground, modifier = Modifier.size(30.dp))
                        Text("دفتر الديون فاضي", fontFamily = IbmPlexFont, fontSize = 14.sp, color = p.mutedForeground)
                        Text("إلك أو عليك، سجّلهم حتى ما تنساهم.", fontFamily = IbmPlexFont, fontSize = 12.sp, color = p.mutedForeground, textAlign = TextAlign.Center)
                    }
                } else {
                    Column {
                        filtered.forEachIndexed { idx, debt ->
                            val overdue = !debt.paid && debt.due.isNotBlank() && debt.due < today
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { editingDebt = debt }
                                    .alpha(if (debt.paid) 0.55f else 1f)
                                    .padding(horizontal = 16.dp, vertical = 13.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Box(
                                        modifier = Modifier.size(42.dp).clip(CircleShape).background(p.secondary),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = debt.name.firstOrNull()?.toString() ?: "؟",
                                            fontFamily = BeirutiFont,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 22.sp,
                                            color = if (debt.direction == "owe") p.burgundy else p.teal
                                        )
                                    }
                                    Column {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Text(debt.name, fontFamily = BeirutiFont, fontWeight = FontWeight.Bold, fontSize = 19.sp, color = p.foreground)
                                            Icon(JibtiIcons.Pencil, contentDescription = null, tint = p.mutedForeground, modifier = Modifier.size(13.dp))
                                        }
                                        val fxTag = if (debt.fx > 1.0) " · ${LedgerUtils.formatNum(debt.fx)}" else ""
                                        Text(
                                            text = (if (debt.paid) "مسدّد" else if (debt.due.isNotBlank()) "موعده ${debt.due}" else "مفتوح") + fxTag,
                                            fontFamily = IbmPlexFont,
                                            fontSize = 11.sp,
                                            color = if (overdue) p.burgundy else p.mutedForeground
                                        )
                                    }
                                }
                                Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                        Text(
                                            text = LedgerUtils.formatMoney(debt.amount, debt.currency),
                                            fontFamily = BeirutiFont,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 21.sp,
                                            color = if (debt.direction == "owe") p.burgundy else p.teal
                                        )
                                    }
                                    OutlinedButton(
                                        onClick = { onMarkPaid(debt.id) },
                                        enabled = !debt.paid,
                                        shape = RoundedCornerShape(999.dp),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                                        modifier = Modifier.height(28.dp),
                                        border = BorderStroke(1.dp, p.border)
                                    ) {
                                        Icon(JibtiIcons.Check, contentDescription = null, tint = p.teal, modifier = Modifier.size(12.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(
                                            text = when {
                                                debt.paid -> "مسدّد"
                                                debt.direction == "owed" -> "تم الدفع"
                                                else -> "دفعت"
                                            },
                                            fontFamily = IbmPlexFont,
                                            fontSize = 11.sp,
                                            color = p.teal
                                        )
                                    }
                                }
                            }
                            if (idx < filtered.lastIndex) Divider(color = p.border)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DebtEditDialog(
    debt: DebtEntity,
    onDismiss: () -> Unit,
    onSave: (id: String, name: String, direction: String, amountStr: String, currency: String, fxStr: String, due: String, paid: Boolean) -> Unit,
    onDelete: (id: String) -> Unit
) {
    val p = LocalJeebtyPalette.current
    var name by remember(debt.id) { mutableStateOf(debt.name) }
    var direction by remember(debt.id) { mutableStateOf(debt.direction) }
    var amountStr by remember(debt.id) { mutableStateOf(LedgerUtils.formatNum(debt.amount).replace(",", "")) }
    var currency by remember(debt.id) { mutableStateOf(debt.currency) }
    var fxStr by remember(debt.id) {
        mutableStateOf(if (debt.fx > 1.0) LedgerUtils.formatNum(debt.fx).replace(",", "") else "")
    }
    var due by remember(debt.id) { mutableStateOf(debt.due) }
    var paid by remember(debt.id) { mutableStateOf(debt.paid) }
    var confirmDelete by remember(debt.id) { mutableStateOf(false) }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            containerColor = p.card,
            title = { Text("حذف الدين؟", fontFamily = BeirutiFont, fontWeight = FontWeight.Bold, color = p.foreground) },
            text = { Text("رح ينحذف هالدين نهائياً. ما في رجعة.", fontFamily = IbmPlexFont, fontSize = 14.sp, color = p.mutedForeground) },
            confirmButton = {
                TextButton(onClick = { onDelete(debt.id) }) {
                    Text("احذف", color = p.burgundy, fontFamily = IbmPlexFont, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) {
                    Text("إلغاء", fontFamily = IbmPlexFont, color = p.mutedForeground)
                }
            }
        )
        return
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = p.card,
        title = { Text("تعديل الدين", fontFamily = BeirutiFont, fontWeight = FontWeight.Bold, color = p.foreground) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                FieldContainer("الشخص") {
                    StyledTextField(name, { name = it }, hint = "الاسم")
                }
                FieldContainer("الاتجاه") {
                    StyledDropdown(direction, listOf("owed" to "إلي عند الناس", "owe" to "علي"), { direction = it })
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Bottom) {
                    Box(Modifier.weight(1f)) {
                        FieldContainer("المبلغ") {
                            StyledTextField(amountStr, { amountStr = it }, keyboardType = KeyboardType.Decimal)
                        }
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text("العملة", fontFamily = IbmPlexFont, fontSize = 12.sp, color = p.mutedForeground)
                        Box(modifier = Modifier.height(47.dp), contentAlignment = Alignment.Center) {
                            CurrencyTogglePill(currency = currency, onSelect = { currency = it }, compact = true)
                        }
                    }
                }
                FieldContainer("سعر الصرف وقت الدين (ل.س لكل 1$)") {
                    StyledTextField(fxStr, { fxStr = it }, hint = "اختياري", keyboardType = KeyboardType.Decimal)
                }
                FieldContainer("تاريخ الاستحقاق (YYYY-MM-DD)") {
                    StyledTextField(due, { due = it }, hint = "YYYY-MM-DD", keyboardType = KeyboardType.Number)
                }
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("تم التسديد", fontFamily = IbmPlexFont, fontSize = 14.sp, color = p.foreground)
                    JeebtySwitch(checked = paid, onCheckedChange = { paid = it })
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(debt.id, name, direction, amountStr, currency, fxStr, due, paid) }) {
                Text("حفظ", color = p.primary, fontFamily = IbmPlexFont, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            Row {
                TextButton(onClick = { confirmDelete = true }) {
                    Text("احذف", color = p.burgundy, fontFamily = IbmPlexFont, fontWeight = FontWeight.Bold)
                }
                TextButton(onClick = onDismiss) {
                    Text("إلغاء", fontFamily = IbmPlexFont, color = p.mutedForeground)
                }
            }
        }
    )
}
