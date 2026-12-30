package com.jeebty.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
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
import com.jeebty.app.viewmodel.ModalKind

@Composable
fun IncomeScreen(
    state: JeebtyUiState,
    onOpenModal: (ModalKind) -> Unit,
    onToggleRule: (String, Boolean) -> Unit,
    onEditTx: (String, String, String, String, String) -> Unit = { _, _, _, _, _ -> },
    onDeleteTx: (String) -> Unit = {}
) {
    var editTx by remember { mutableStateOf<com.jeebty.app.data.TransactionEntity?>(null) }
    editTx?.let { t ->
        TxEditDialog(t, onDismiss = { editTx = null },
            onSave = { id, a, n, d, fx -> onEditTx(id, a, n, d, fx); editTx = null },
            onDelete = { id -> onDeleteTx(id); editTx = null })
    }
    val p = LocalJeebtyPalette.current
    val month = LedgerUtils.currentMonthKey()
    val curr = state.displayCurrency
    val fallbackFx = state.prefs.fxMarket ?: 0.0
    val totalIncome = remember(state.transactions, month, curr, fallbackFx) {
        LedgerUtils.monthSummaryInCurrency(state.transactions, month, curr, fallbackFx).income
    }
    val totalIncomeOther = remember(state.transactions, month, curr, fallbackFx) {
        LedgerUtils.monthSummaryInCurrency(state.transactions, month, LedgerUtils.otherCurrency(curr), fallbackFx).income
    }
    val poolUsdI = remember(state.transactions) { LedgerUtils.poolBalance(state.transactions, "USD") }
    val poolSypI = remember(state.transactions) { LedgerUtils.poolBalance(state.transactions, "SYP") }
    val unallocated = poolUsdI + (if ((state.prefs.fxMarket ?: 0.0) > 0) poolSypI / state.prefs.fxMarket!! else 0.0)
    val sources = remember(state.transactions, month) {
        state.transactions.filter { !it.deleted && it.kind == "income" && it.date.startsWith(month) }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, bottom = 18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            HeroCard {
                Text("إجمالي هالشهر", fontFamily = IbmPlexFont, fontSize = 13.sp, color = p.heroForeground.copy(alpha = 0.8f))
                Spacer(Modifier.height(4.dp))
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Text(
                        text = LedgerUtils.formatMoney(totalIncome, curr),
                        fontFamily = BeirutiFont,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = if (curr == "SYP") 38.sp else 48.sp,
                        lineHeight = 50.sp,
                        color = p.heroForeground
                    )
                }
                Text(
                    text = if (totalIncomeOther > 0 || fallbackFx > 0) "≈ ${LedgerUtils.formatMoney(totalIncomeOther, LedgerUtils.otherCurrency(curr))}" else "بالدولار",
                    fontFamily = IbmPlexFont,
                    fontSize = 13.sp,
                    color = p.heroForeground.copy(alpha = 0.78f)
                )
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("المصادر", fontFamily = BeirutiFont, fontWeight = FontWeight.Bold, fontSize = 23.sp, color = p.foreground)
                Text("${sources.size} مصادر", fontFamily = IbmPlexFont, fontSize = 12.sp, color = p.mutedForeground)
            }
        }

        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = p.card,
                border = BorderStroke(1.dp, p.border)
            ) {
                if (sources.isEmpty()) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(JibtiIcons.Wallet, contentDescription = null, tint = p.mutedForeground, modifier = Modifier.size(30.dp))
                        Text("لسا ما ضفت دخل هالشهر", fontFamily = IbmPlexFont, fontSize = 14.sp, color = p.mutedForeground)
                    }
                } else {
                    Column {
                        sources.forEachIndexed { idx, tx ->
                            Row(
                                modifier = Modifier.fillMaxWidth().clickable { editTx = tx }.padding(horizontal = 16.dp, vertical = 13.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(tx.note.ifBlank { "دخل" }, userText = true, fontFamily = BeirutiFont, fontWeight = FontWeight.Bold, fontSize = 20.sp, color = p.foreground)
                                    Text("وصل ${tx.date}", fontFamily = IbmPlexFont, fontSize = 12.sp, color = p.mutedForeground)
                                }
                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                    Text(LedgerUtils.formatMoney(tx.amount, tx.currency), fontFamily = BeirutiFont, fontWeight = FontWeight.Bold, fontSize = 25.sp, color = p.primary)
                                }
                            }
                            if (idx < sources.lastIndex) Divider(color = p.border)
                        }
                    }
                }
            }
        }

        if (unallocated > 0.01) {
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = p.secondary,
                    border = BorderStroke(1.dp, p.gold)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("وصلك", fontFamily = BeirutiFont, fontWeight = FontWeight.Bold, fontSize = 20.sp, color = p.primary)
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                Text(listOfNotNull(if (poolUsdI > 0.005) LedgerUtils.formatMoney(poolUsdI, "USD") else null, if (poolSypI > 0.005) LedgerUtils.formatMoney(poolSypI, "SYP") else null).joinToString(" + "), fontFamily = BeirutiFont, fontWeight = FontWeight.ExtraBold, fontSize = 20.sp, color = p.primary)
                            }
                            if (!Tr.isEn) Text("— وزّعهم على الظروف", fontFamily = BeirutiFont, fontWeight = FontWeight.Bold, fontSize = 20.sp, color = p.primary)
                        }
                        Spacer(Modifier.height(6.dp))
                        Text("توفير، مصروف، أو احتياط للشهر الجاي.", fontFamily = IbmPlexFont, fontSize = 12.sp, color = p.mutedForeground)
                        Spacer(Modifier.height(14.dp))
                        Button(
                            onClick = { onOpenModal(ModalKind.ALLOCATION) },
                            modifier = Modifier.fillMaxWidth().height(48.dp),
                            shape = RoundedCornerShape(999.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = p.gold, contentColor = p.hero)
                        ) {
                            Icon(JibtiIcons.ArrowLeftRight, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("وزّع", fontFamily = BeirutiFont, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                        }
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("مصاريف ثابتة تلقائية", fontFamily = BeirutiFont, fontWeight = FontWeight.Bold, fontSize = 23.sp, color = p.foreground)
                IconButton(onClick = { onOpenModal(ModalKind.RULE) }) {
                    Icon(JibtiIcons.Plus, contentDescription = Tr.t("أضف مصروف ثابت"), tint = p.teal, modifier = Modifier.size(20.dp))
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
                if (state.rules.isEmpty()) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "الإيجار، النت، والاشتراكات…",
                            fontFamily = IbmPlexFont,
                            fontSize = 14.sp,
                            color = p.mutedForeground,
                            textAlign = TextAlign.Center
                        )
                        TextButton(onClick = { onOpenModal(ModalKind.RULE) }) {
                            Text("ضيف مصروف ثابت", fontFamily = IbmPlexFont, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = p.primary)
                        }
                    }
                } else {
                    Column {
                        state.rules.forEachIndexed { idx, rule ->
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 13.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(rule.name, fontFamily = BeirutiFont, fontWeight = FontWeight.Bold, fontSize = 20.sp, color = p.foreground)
                                    Text("كل شهر يوم ${rule.day}", fontFamily = IbmPlexFont, fontSize = 12.sp, color = p.mutedForeground)
                                }
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                        Text(LedgerUtils.formatMoney(rule.amount, rule.currency), fontFamily = BeirutiFont, fontWeight = FontWeight.Bold, fontSize = 22.sp, color = p.primary)
                                    }
                                    JeebtySwitch(checked = rule.enabled, onCheckedChange = { onToggleRule(rule.id, it) })
                                }
                            }
                            if (idx < state.rules.lastIndex) Divider(color = p.border)
                        }
                    }
                }
            }
        }
    }
}
