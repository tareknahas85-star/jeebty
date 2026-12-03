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
fun DebtsScreen(
    state: JeebtyUiState,
    onMarkPaid: (String) -> Unit
) {
    val p = LocalJeebtyPalette.current
    var filter by remember { mutableStateOf("all") }
    val today = remember { LedgerUtils.todayDateStr() }

    val openDebts = remember(state.debts) { state.debts.filter { !it.paid } }
    val owedSum = remember(openDebts) { openDebts.filter { it.direction == "owed" }.sumOf { LedgerUtils.toUsd(it.amount, it.currency, it.fx) } }
    val oweSum = remember(openDebts) { openDebts.filter { it.direction == "owe" }.sumOf { LedgerUtils.toUsd(it.amount, it.currency, it.fx) } }
    val filtered = remember(state.debts, filter) {
        state.debts.filter { filter == "all" || it.direction == filter }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, bottom = 18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                HeroCard(modifier = Modifier.weight(1f), bgColor = p.hero) {
                    Text("إلك عند الناس", fontFamily = IbmPlexFont, fontSize = 12.sp, color = p.heroForeground.copy(alpha = 0.8f))
                    Spacer(Modifier.height(4.dp))
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Text(LedgerUtils.formatMoney(owedSum), fontFamily = BeirutiFont, fontWeight = FontWeight.Bold, fontSize = 34.sp, color = p.heroForeground)
                    }
                }
                HeroCard(modifier = Modifier.weight(1f), bgColor = p.burgundy) {
                    Text("عليك", fontFamily = IbmPlexFont, fontSize = 12.sp, color = p.heroForeground.copy(alpha = 0.85f))
                    Spacer(Modifier.height(4.dp))
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Text(LedgerUtils.formatMoney(oweSum), fontFamily = BeirutiFont, fontWeight = FontWeight.Bold, fontSize = 34.sp, color = p.heroForeground)
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(999.dp))
                    .background(p.secondary)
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
                            color = if (active) p.primaryForeground else p.foreground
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
                                    .alpha(if (debt.paid) 0.5f else 1f)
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
                                        modifier = Modifier.size(42.dp).clip(CircleShape).background(p.accent),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = debt.name.firstOrNull()?.toString() ?: "؟",
                                            fontFamily = BeirutiFont,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 22.sp,
                                            color = p.primary
                                        )
                                    }
                                    Column {
                                        Text(debt.name, fontFamily = BeirutiFont, fontWeight = FontWeight.Bold, fontSize = 20.sp, color = p.foreground)
                                        Text(
                                            text = if (debt.paid) "مسدّد" else "موعده ${debt.due}",
                                            fontFamily = IbmPlexFont,
                                            fontSize = 12.sp,
                                            color = if (overdue) p.burgundy else p.mutedForeground
                                        )
                                    }
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                        Text(
                                            text = LedgerUtils.formatMoney(debt.amount, debt.currency),
                                            fontFamily = BeirutiFont,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 22.sp,
                                            color = if (debt.direction == "owe") p.burgundy else p.primary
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
