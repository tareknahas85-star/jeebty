package com.jeebty.app.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jeebty.app.icons.JibtiIcons
import com.jeebty.app.theme.BeirutiFont
import com.jeebty.app.theme.IbmPlexFont
import com.jeebty.app.theme.LocalJeebtyPalette
import com.jeebty.app.viewmodel.JeebtyUiState
import com.jeebty.app.viewmodel.LedgerUtils

@Composable
fun SharedScreen(
    state: JeebtyUiState,
    onToggleShared: (Boolean) -> Unit,
    onCreateShared: (name: String, budget: String) -> Unit,
    onJoinShared: (code: String, memberName: String) -> Unit,
    onUpdateBudget: (budget: String) -> Unit,
    onAddSharedExpense: (amount: String, currency: String, note: String) -> Unit,
    onCopiedToast: () -> Unit
) {
    val p = LocalJeebtyPalette.current
    val ctx = LocalContext.current
    val shared = state.sharedEnvelope
    var envName by remember { mutableStateOf("ظرف العيلة") }
    var budgetStr by remember(shared?.budget) { mutableStateOf(shared?.budget?.let { LedgerUtils.formatNum(it).replace(",", "") } ?: "300") }
    var joinCode by remember { mutableStateOf("") }
    var partnerName by remember { mutableStateOf("") }
    var expAmount by remember { mutableStateOf("") }
    var expCurr by remember { mutableStateOf("USD") }
    var expNote by remember { mutableStateOf("") }

    val month = remember { LedgerUtils.currentMonthKey() }
    val sharedExpenses = remember(state.transactions, shared, month) {
        if (shared == null) emptyList()
        else state.transactions.filter { !it.deleted && it.sharedId == shared.id && it.date.startsWith(month) }
    }
    val curr = state.displayCurrency
    val fallbackFx = state.prefs.fxMarket ?: 0.0
    val spentSum = remember(sharedExpenses, curr, fallbackFx) {
        sharedExpenses.sumOf { LedgerUtils.toDisplayCurrency(it.amount, it.currency, it.fx, curr, fallbackFx) }
    }
    val budgetDisplay = if (curr == "USD") shared?.budget ?: 0.0 else (shared?.budget ?: 0.0) * fallbackFx

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, bottom = 18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            NoticeBox {
                Icon(JibtiIcons.Users, contentDescription = null, tint = p.primary, modifier = Modifier.size(24.dp))
                Text("ظرف اختياري، منفصل عن ظروفك الخاصة.", fontFamily = IbmPlexFont, fontSize = 13.sp, color = p.foreground)
            }
        }

        item {
            Surface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp), color = p.card, border = BorderStroke(1.dp, p.border)) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("تفعيل الظرف المشترك", fontFamily = IbmPlexFont, fontSize = 14.sp, color = p.foreground)
                    JeebtySwitch(checked = state.prefs.sharedEnabled, onCheckedChange = onToggleShared)
                }
            }
        }

        if (state.prefs.sharedEnabled) {
            if (shared == null) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        FieldContainer("اسم الظرف") { StyledTextField(envName, { envName = it }, hint = "ظرف العيلة") }
                        FieldContainer("الميزانية الشهرية بالدولار") {
                            StyledTextField(budgetStr, { budgetStr = it }, hint = "300", keyboardType = KeyboardType.Decimal)
                        }
                        Button(
                            onClick = { onCreateShared(envName, budgetStr) },
                            modifier = Modifier.fillMaxWidth().height(48.dp),
                            shape = RoundedCornerShape(999.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = p.primary, contentColor = p.primaryForeground)
                        ) {
                            Icon(JibtiIcons.Users, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("إنشاء ظرف للعيلة", fontFamily = IbmPlexFont, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                        }
                        Divider(color = p.border, modifier = Modifier.padding(vertical = 4.dp))
                        Text("أو انضم برمز دعوة", fontFamily = BeirutiFont, fontWeight = FontWeight.Bold, fontSize = 20.sp, color = p.foreground)
                        FieldContainer("رمز الدعوة") { StyledTextField(joinCode, { joinCode = it }, hint = "JIBTI-XXXXXXXX") }
                        FieldContainer("اسم الشريك (اختياري)") { StyledTextField(partnerName, { partnerName = it }, hint = "اسم عضو العيلة") }
                        OutlinedButton(
                            onClick = { onJoinShared(joinCode, partnerName) },
                            modifier = Modifier.fillMaxWidth().height(46.dp),
                            shape = RoundedCornerShape(999.dp),
                            border = BorderStroke(1.dp, p.primary)
                        ) {
                            Text("انضمام للظرف", fontFamily = IbmPlexFont, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = p.primary)
                        }
                    }
                }
            } else {
                item {
                    HeroCard {
                        Text("${shared.name} · الباقي", fontFamily = IbmPlexFont, fontSize = 13.sp, color = p.heroForeground.copy(alpha = 0.8f))
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            Text(
                                LedgerUtils.formatMoney(budgetDisplay - spentSum, curr),
                                fontFamily = BeirutiFont,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = if (curr == "SYP") 36.sp else 44.sp,
                                color = p.heroForeground
                            )
                        }
                        Text("الميزانية ${LedgerUtils.formatMoney(budgetDisplay, curr)}", fontFamily = IbmPlexFont, fontSize = 13.sp, color = p.heroForeground.copy(alpha = 0.78f))
                    }
                }

                item {
                    Text("الأعضاء", fontFamily = BeirutiFont, fontWeight = FontWeight.Bold, fontSize = 21.sp, color = p.foreground)
                    Spacer(Modifier.height(6.dp))
                    Surface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp), color = p.card, border = BorderStroke(1.dp, p.border)) {
                        Column {
                            state.sharedMembers.forEachIndexed { idx, m ->
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(m.displayName, fontFamily = IbmPlexFont, fontSize = 14.sp, color = p.foreground)
                                    Text(if (m.isOwner) "صاحب الظرف" else "شريك", fontFamily = IbmPlexFont, fontSize = 12.sp, color = p.teal)
                                }
                                if (idx < state.sharedMembers.lastIndex) Divider(color = p.border)
                            }
                        }
                    }
                }

                item {
                    NoticeBox {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("رمز دعوة الشريك", fontFamily = IbmPlexFont, fontSize = 12.sp, color = p.mutedForeground)
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                Text(shared.inviteCode, fontFamily = IbmPlexFont, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = p.primary)
                            }
                        }
                        IconButton(onClick = {
                            val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            cm.setPrimaryClip(ClipData.newPlainText("invite", shared.inviteCode))
                            onCopiedToast()
                        }) {
                            Icon(JibtiIcons.Copy, contentDescription = Tr.t("نسخ رمز الدعوة"), tint = p.primary, modifier = Modifier.size(18.dp))
                        }
                    }
                }

                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        FieldContainer("الميزانية الشهرية بالدولار") {
                            StyledTextField(budgetStr, { budgetStr = it }, hint = "300", keyboardType = KeyboardType.Decimal)
                        }
                        OutlinedButton(
                            onClick = { onUpdateBudget(budgetStr) },
                            modifier = Modifier.fillMaxWidth().height(44.dp),
                            shape = RoundedCornerShape(999.dp),
                            border = BorderStroke(1.dp, p.border)
                        ) {
                            Icon(JibtiIcons.Check, contentDescription = null, tint = p.primary, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("حفظ الميزانية", fontFamily = IbmPlexFont, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = p.primary)
                        }
                    }
                }

                item {
                    Text("مصروف مشترك جديد", fontFamily = BeirutiFont, fontWeight = FontWeight.Bold, fontSize = 21.sp, color = p.foreground)
                    Spacer(Modifier.height(6.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Box(Modifier.weight(1f)) {
                                FieldContainer("المبلغ") {
                                    StyledTextField(expAmount, { expAmount = it }, hint = "0", keyboardType = KeyboardType.Decimal)
                                }
                            }
                            Box(Modifier.weight(1f)) {
                                FieldContainer("العملة") {
                                    StyledDropdown(expCurr, listOf("USD" to "دولار", "SYP" to "ليرة جديدة"), { expCurr = it })
                                }
                            }
                        }
                        FieldContainer("الوصف") { StyledTextField(expNote, { expNote = it }, hint = "تفاصيل المصروف") }
                        Button(
                            onClick = {
                                onAddSharedExpense(expAmount, expCurr, expNote)
                                expAmount = ""
                                expNote = ""
                            },
                            modifier = Modifier.fillMaxWidth().height(48.dp),
                            shape = RoundedCornerShape(999.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = p.primary, contentColor = p.primaryForeground)
                        ) {
                            Icon(JibtiIcons.Plus, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("أضف للظرف المشترك", fontFamily = IbmPlexFont, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                        }
                    }
                }

                item {
                    Text("مصاريف الظرف المشترك", fontFamily = BeirutiFont, fontWeight = FontWeight.Bold, fontSize = 21.sp, color = p.foreground)
                    Spacer(Modifier.height(6.dp))
                    Surface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp), color = p.card, border = BorderStroke(1.dp, p.border)) {
                        if (sharedExpenses.isEmpty()) {
                            Text("ما في مصاريف مشتركة بهالشهر.", fontFamily = IbmPlexFont, fontSize = 13.sp, color = p.mutedForeground, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(22.dp))
                        } else {
                            Column {
                                sharedExpenses.forEachIndexed { idx, tx ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column {
                                            Text(tx.note.ifBlank { shared.name }, fontFamily = IbmPlexFont, fontSize = 14.sp, color = p.foreground)
                                            Text(tx.date, fontFamily = IbmPlexFont, fontSize = 12.sp, color = p.mutedForeground)
                                        }
                                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                            Text(LedgerUtils.formatMoney(tx.amount, tx.currency), fontFamily = BeirutiFont, fontWeight = FontWeight.Bold, fontSize = 20.sp, color = p.primary)
                                        }
                                    }
                                    if (idx < sharedExpenses.lastIndex) Divider(color = p.border)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
