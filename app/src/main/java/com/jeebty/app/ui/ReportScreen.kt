package com.jeebty.app.ui

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jeebty.app.data.EnvelopeEntity
import com.jeebty.app.icons.JibtiIcons
import com.jeebty.app.theme.BeirutiFont
import com.jeebty.app.theme.IbmPlexFont
import com.jeebty.app.theme.LocalJeebtyPalette
import com.jeebty.app.viewmodel.JeebtyUiState
import com.jeebty.app.viewmodel.LedgerUtils
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun ReportScreen(
    state: JeebtyUiState,
    onCurrencyChange: (String) -> Unit,
    onSelectMonth: (String) -> Unit,
    onExportExcel: () -> Unit
) {
    val p = LocalJeebtyPalette.current
    val ctx = LocalContext.current
    val curr = state.displayCurrency
    val fallbackFx = state.prefs.fxMarket ?: 0.0
    val currentMonth = remember { LedgerUtils.currentMonthKey() }
    val monthOptions = remember(currentMonth, Tr.lang) {
        LedgerUtils.lastNMonths(60, currentMonth).map { it to LedgerUtils.formatArabicMonthYear(it) }
    }
    // الفترة المختارة: 1 / 3 / 6 / 12 شهر، أو all، أو custom
    var period by rememberSaveable { mutableStateOf("1") }
    var customFrom by rememberSaveable { mutableStateOf(LedgerUtils.lastNMonths(3, currentMonth).last()) }
    var customTo by rememberSaveable { mutableStateOf(currentMonth) }

    val months: List<String> = remember(period, customFrom, customTo, state.transactions) {
        when (period) {
            "all" -> {
                val first = state.transactions.filter { !it.deleted }.minOfOrNull { it.date.take(7) } ?: currentMonth
                val n = LedgerUtils.lastNMonths(120, currentMonth).indexOf(first).let { if (it < 0) 0 else it } + 1
                LedgerUtils.lastNMonths(n, currentMonth)
            }
            "custom" -> {
                val a = minOf(customFrom, customTo); val b = maxOf(customFrom, customTo)
                LedgerUtils.lastNMonths(120, b).filter { it >= a }
            }
            else -> LedgerUtils.lastNMonths(period.toInt(), currentMonth)
        }
    }
    val monthSet = remember(months) { months.toSet() }
    val isPresetN = period in listOf("1", "3", "6", "12")
    val periodLabel = when (period) {
        "1" -> "هالشهر"; "3" -> "آخر 3 شهور"; "6" -> "آخر 6 شهور"; "12" -> "آخر سنة"; "all" -> "كل الفترة"; else -> "الفترة المختارة"
    }
    val summary = remember(state.transactions, monthSet, curr, fallbackFx) {
        val parts = monthSet.map { LedgerUtils.monthSummaryInCurrency(state.transactions, it, curr, fallbackFx) }
        LedgerUtils.MonthSummary(parts.sumOf { it.income }, parts.sumOf { it.expense })
    }
    val diff = summary.income - summary.expense
    val prevSet = remember(months, isPresetN) {
        if (!isPresetN) emptySet() else {
            val oldest = months.last()
            LedgerUtils.lastNMonths(months.size, LedgerUtils.prevMonthKey(oldest)).toSet()
        }
    }

    val breakdown = remember(state.envelopes, state.transactions, monthSet, prevSet, curr, fallbackFx) {
        val groups = state.envelopes.groupBy { it.name }.map { (nm, list) -> Triple(nm, list.first().kind, list.map { it.id }) } +
            Triple("مشترك", "variable", listOf("shared"))
        groups.map { (nm, kd, ids) ->
            val spent = state.transactions.filter { !it.deleted && it.kind == "expense" && it.envelopeId in ids && it.date.take(7) in monthSet }
                .sumOf { LedgerUtils.toDisplayCurrency(it.amount, it.currency, it.fx, curr, fallbackFx) }
            val prev = state.transactions.filter { !it.deleted && it.kind == "expense" && it.envelopeId in ids && it.date.take(7) in prevSet }
                .sumOf { LedgerUtils.toDisplayCurrency(it.amount, it.currency, it.fx, curr, fallbackFx) }
            Triple(EnvelopeEntity(ids.first(), nm, kd, 0.0, ""), spent, prev)
        }
    }
    val changed = remember(breakdown) { breakdown.filter { it.third > 0 && abs((it.second - it.third) / it.third * 100.0).roundToInt() > 0 } }
    val chartColors = listOf(p.teal, p.primary, p.gold, Color(0xFF6366F1), Color(0xFF34D399), p.mutedForeground)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, bottom = 18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("1" to "شهر", "3" to "3 شهور", "6" to "6 شهور", "12" to "سنة", "all" to "الكل", "custom" to "مخصص").forEach { (key, label) ->
                        val sel = period == key
                        Surface(
                            onClick = { period = key },
                            shape = RoundedCornerShape(999.dp),
                            color = if (sel) p.primary else p.card,
                            border = BorderStroke(1.dp, if (sel) p.primary else p.border)
                        ) {
                            Text(
                                label,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                                fontFamily = IbmPlexFont, fontWeight = FontWeight.SemiBold, fontSize = 13.sp,
                                color = if (sel) p.primaryForeground else p.foreground
                            )
                        }
                    }
                }
                if (period == "custom") {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Box(Modifier.weight(1f)) { FieldContainer("من") { StyledDropdown(selected = customFrom, options = monthOptions, onSelect = { customFrom = it }) } }
                        Box(Modifier.weight(1f)) { FieldContainer("إلى") { StyledDropdown(selected = customTo, options = monthOptions, onSelect = { customTo = it }) } }
                    }
                }
            }
        }

        item {
            HeroCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("صرفت · $periodLabel", fontFamily = IbmPlexFont, fontSize = 13.sp, color = p.heroForeground.copy(alpha = 0.8f))
                    CurrencyTogglePill(currency = curr, onSelect = onCurrencyChange, onDarkSurface = true)
                }
                Spacer(Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Text(
                            LedgerUtils.formatMoney(summary.expense, curr),
                            fontFamily = BeirutiFont,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = if (curr == "SYP") 36.sp else 44.sp,
                            color = p.heroForeground
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.padding(bottom = 8.dp)) {
                        Text(if (Tr.isEn) "of" else "من", fontFamily = BeirutiFont, fontSize = 20.sp, color = p.heroForeground.copy(alpha = 0.6f))
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            Text(
                                LedgerUtils.formatCompactMoney(summary.income, curr),
                                fontFamily = BeirutiFont,
                                fontWeight = FontWeight.Bold,
                                fontSize = 20.sp,
                                color = p.heroForeground.copy(alpha = 0.78f)
                            )
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                Surface(shape = RoundedCornerShape(999.dp), color = if (diff >= 0) p.teal else p.burgundy) {
                    Row(modifier = Modifier.padding(horizontal = 16.dp, vertical = 5.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(if (diff >= 0) "وفّرت" else "تجاوزت الدخل بـ", fontFamily = BeirutiFont, fontWeight = FontWeight.Bold, fontSize = 17.sp, color = Color.White)
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            Text(LedgerUtils.formatMoney(abs(diff), curr), fontFamily = BeirutiFont, fontWeight = FontWeight.ExtraBold, fontSize = 17.sp, color = Color.White)
                        }
                    }
                }
            }
        }

        item {
            Text("وين راحت المصاري", fontFamily = BeirutiFont, fontWeight = FontWeight.Bold, fontSize = 23.sp, color = p.foreground, modifier = Modifier.padding(top = 4.dp))
            Spacer(Modifier.height(8.dp))
            Surface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp), color = p.card, border = BorderStroke(1.dp, p.border)) {
                if (summary.expense > 0) {
                    Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth().height(16.dp).clip(RoundedCornerShape(999.dp)),
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            breakdown.forEachIndexed { idx, (_, spent, _) ->
                                if (spent > 0) {
                                    Box(modifier = Modifier.weight(spent.toFloat()).fillMaxHeight().background(chartColors[idx % chartColors.size]))
                                }
                            }
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            breakdown.chunked(2).forEachIndexed { rowIdx, pair ->
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    pair.forEachIndexed { colIdx, (env, spent, _) ->
                                        val color = chartColors[(rowIdx * 2 + colIdx) % chartColors.size]
                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                Box(Modifier.size(8.dp).clip(CircleShape).background(color))
                                                Text(env.name, fontFamily = IbmPlexFont, fontSize = 12.sp, color = p.mutedForeground)
                                            }
                                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                                Text(LedgerUtils.formatMoney(spent, curr), fontFamily = BeirutiFont, fontWeight = FontWeight.Bold, fontSize = if (curr == "SYP") 17.sp else 20.sp, color = p.foreground)
                                            }
                                        }
                                    }
                                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                                }
                            }
                        }
                    }
                } else {
                    Column(modifier = Modifier.fillMaxWidth().padding(28.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(JibtiIcons.ChartCombined, contentDescription = null, tint = p.mutedForeground, modifier = Modifier.size(30.dp))
                        Text("ما في مصاريف مسجّلة بهالفترة", fontFamily = IbmPlexFont, fontSize = 14.sp, color = p.mutedForeground)
                    }
                }
            }
        }

        item {
            Text("ملاحظات ذكية", fontFamily = BeirutiFont, fontWeight = FontWeight.Bold, fontSize = 23.sp, color = p.foreground, modifier = Modifier.padding(top = 4.dp))
            Spacer(Modifier.height(8.dp))
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (changed.isNotEmpty()) {
                    changed.forEach { (env, spent, prev) ->
                        val up = spent > prev
                        val pct = abs((spent - prev) / prev * 100.0).roundToInt()
                        NoticeBox(isTeal = !up) {
                            Icon(if (up) JibtiIcons.TrendingUp else JibtiIcons.TrendingDown, contentDescription = null, tint = if (up) p.burgundy else p.teal, modifier = Modifier.size(17.dp))
                            Text("صرفك على ${env.name} ${if (up) "زاد" else "نزل"} $pct% عن الفترة السابقة.", fontFamily = IbmPlexFont, fontSize = 13.sp, color = p.foreground)
                        }
                    }
                } else {
                    NoticeBox(isTeal = true) {
                        val msg = if (summary.income > 0) {
                            val pct = (summary.expense / summary.income * 100.0).roundToInt()
                            "صرفت $pct% من دخلك ($periodLabel). ${if (diff >= 0) "باقي معك ${LedgerUtils.formatMoney(diff, curr)}" else "راجع توزيع ظروفك."}"
                        } else "لما تضيف دخلك ومصاريفك، بتظهر هون ملاحظات من أرقامك الفعلية."
                        Text(msg, fontFamily = IbmPlexFont, fontSize = 13.sp, color = p.foreground)
                    }
                }

                val pct1m = state.fxChangePct1m
                if (pct1m != null) {
                    NoticeBox {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "سعر الدولار ${if (pct1m >= 0) "طلع" else "نزل"} ${String.format(java.util.Locale.US, "%.1f", abs(pct1m))}% خلال آخر شهر.",
                                fontFamily = IbmPlexFont,
                                fontSize = 13.sp,
                                color = p.foreground
                            )
                            Text(
                                text = "SYPNow",
                                fontFamily = IbmPlexFont,
                                fontSize = 13.sp,
                                color = p.teal,
                                textDecoration = TextDecoration.Underline,
                                modifier = Modifier.clickable {
                                    ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://sypnow.com")))
                                }
                            )
                        }
                    }
                }
                NoticeBox {
                    Text("كل عملية محسوبة بسعر الصرف المسجّل وقتها؛ تغيّر سعر اليوم ما بيغيّر تقريرك القديم.", fontFamily = IbmPlexFont, fontSize = 13.sp, color = p.foreground)
                }
            }
        }

        item {
            Text("حسب الشهر", fontFamily = BeirutiFont, fontWeight = FontWeight.Bold, fontSize = 23.sp, color = p.foreground, modifier = Modifier.padding(top = 4.dp))
            Spacer(Modifier.height(8.dp))
            val shownMonths = remember(months) { (if (months.size == 1) LedgerUtils.lastNMonths(3, months.first()) else months.take(12)).reversed() }
            val summaries = remember(state.transactions, shownMonths, curr, fallbackFx) {
                shownMonths.map { it to LedgerUtils.monthSummaryInCurrency(state.transactions, it, curr, fallbackFx) }
            }
            val maxExp = remember(summaries) { (summaries.maxOfOrNull { it.second.expense } ?: 1.0).coerceAtLeast(1.0) }
            Surface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp), color = p.card, border = BorderStroke(1.dp, p.border)) {
                Row(modifier = Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    summaries.forEach { (mKey, mSum) ->
                        val frac = (mSum.expense / maxExp).toFloat().coerceIn(0.05f, 1f)
                        Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                Text(LedgerUtils.formatCompactMoney(mSum.expense, curr), fontFamily = BeirutiFont, fontWeight = FontWeight.Bold, fontSize = if (summaries.size > 6 || curr == "SYP") 12.sp else 19.sp, color = p.teal, maxLines = 1)
                            }
                            Box(modifier = Modifier.height(92.dp).padding(vertical = 10.dp), contentAlignment = Alignment.BottomCenter) {
                                Box(modifier = Modifier.width(20.dp).fillMaxHeight().clip(RoundedCornerShape(9.dp)).background(p.secondary), contentAlignment = Alignment.BottomCenter) {
                                    Box(modifier = Modifier.fillMaxWidth().fillMaxHeight(if (mSum.expense <= 0) 0f else frac).clip(RoundedCornerShape(9.dp)).background(p.primary))
                                }
                            }
                            Text(LedgerUtils.formatArabicMonthOnly(mKey), fontFamily = IbmPlexFont, fontSize = 12.sp, color = p.mutedForeground)
                        }
                    }
                }
            }
        }

        item {
            Spacer(Modifier.height(6.dp))
            Button(
                onClick = onExportExcel,
                modifier = Modifier.fillMaxWidth().height(50.dp),
                shape = RoundedCornerShape(999.dp),
                colors = ButtonDefaults.buttonColors(containerColor = p.primary, contentColor = p.primaryForeground)
            ) {
                Icon(JibtiIcons.Download, contentDescription = null, tint = p.gold, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("تصدير Excel", fontFamily = IbmPlexFont, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
            }
        }
    }
}
