package com.jeebty.app.ui

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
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
import com.jeebty.app.icons.JibtiIcons
import com.jeebty.app.theme.BeirutiFont
import com.jeebty.app.theme.IbmPlexFont
import com.jeebty.app.theme.LocalJeebtyPalette
import com.jeebty.app.viewmodel.JeebtyUiState
import com.jeebty.app.viewmodel.LedgerUtils
import com.jeebty.app.viewmodel.ModalKind
import kotlin.math.max

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun HomeScreen(
    state: JeebtyUiState,
    onCurrencyChange: (String) -> Unit,
    onOpenModal: (ModalKind) -> Unit,
    onNavigate: (String) -> Unit,
    onOpenFxModal: () -> Unit,
    onDeleteEnvelopes: (List<String>) -> Unit = {},
    onEditTx: (String, String, String, String) -> Unit = { _, _, _, _ -> },
    onDeleteTx: (String) -> Unit = {}
) {
    var editTx by remember { mutableStateOf<com.jeebty.app.data.TransactionEntity?>(null) }
    var showAllTx by remember { mutableStateOf(false) }
    editTx?.let { t ->
        TxEditDialog(t, onDismiss = { editTx = null },
            onSave = { id, a, n, d -> onEditTx(id, a, n, d); editTx = null },
            onDelete = { id -> onDeleteTx(id); editTx = null })
    }
    val p = LocalJeebtyPalette.current
    val ctx = LocalContext.current
    var deleteTarget by remember { mutableStateOf<List<com.jeebty.app.data.EnvelopeEntity>?>(null) }
    deleteTarget?.let { grp ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text("حذف ظرف ${grp.first().name}؟", fontFamily = BeirutiFont, fontWeight = FontWeight.Bold) },
            text = { Text("رح ينحذف الظرف وكل حركاته (مصاريف وتوزيعات). ما في رجعة.", fontFamily = IbmPlexFont, fontSize = 14.sp) },
            confirmButton = {
                TextButton(onClick = { onDeleteEnvelopes(grp.map { it.id }); deleteTarget = null }) {
                    Text("احذف", color = p.burgundy, fontFamily = IbmPlexFont, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = { TextButton(onClick = { deleteTarget = null }) { Text("إلغاء", fontFamily = IbmPlexFont) } }
        )
    }
    val month = LedgerUtils.currentMonthKey()
    val fxMarketForSum = state.prefs.fxMarket ?: 0.0
    val summary = remember(state.transactions, month, fxMarketForSum) { LedgerUtils.monthSummary(state.transactions, month, fxMarketForSum) }
    val usdHeld = remember(state.envelopes, state.transactions) { LedgerUtils.totalHeld(state.envelopes, state.transactions, "USD") }
    val sypHeld = remember(state.envelopes, state.transactions) { LedgerUtils.totalHeld(state.envelopes, state.transactions, "SYP") }
    val poolUsd = remember(state.transactions) { LedgerUtils.poolBalance(state.transactions, "USD") }
    val poolSyp = remember(state.transactions) { LedgerUtils.poolBalance(state.transactions, "SYP") }
    val remaining = usdHeld + (if (state.prefs.fxMarket != null && state.prefs.fxMarket > 0) sypHeld / state.prefs.fxMarket else 0.0)
    val daysLeft = remember { LedgerUtils.daysLeftInMonth() }
    val fxMarket = state.prefs.fxMarket
    val fxOfficial = state.prefs.fxOfficial
    val curr = state.displayCurrency

    val recentTxs = remember(state.transactions, month) {
        state.transactions
            .filter { !it.deleted && it.date.startsWith(month) && (it.kind == "expense" || it.kind == "income" || it.kind == "exchange") }
    }
    val shownTxs = if (showAllTx) recentTxs.take(40) else recentTxs.take(5)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, bottom = 18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenFxModal() },
                shape = RoundedCornerShape(14.dp),
                color = p.card,
                border = BorderStroke(1.dp, p.border)
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(p.teal)
                        )
                        Text(
                            text = "سعر السوق · دمشق:",
                            fontFamily = IbmPlexFont,
                            fontSize = 13.sp,
                            color = p.foreground
                        )
                        if (fxMarket != null) {
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                Text(
                                    text = "1$ = ${LedgerUtils.formatNum(fxMarket)} ل.س",
                                    fontFamily = IbmPlexFont,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 13.sp,
                                    color = p.primary
                                )
                            }
                        } else {
                            Text(
                                text = if (state.fxLoading) "عم نجيب السعر…" else "اضغط لتحديد السعر",
                                fontFamily = IbmPlexFont,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.sp,
                                color = p.primary
                            )
                        }
                    }
                    val officialText = if (fxOfficial != null && fxOfficial > 0) "${LedgerUtils.formatNum(fxOfficial)} ل.س" else "—" + ""
                    val statusText = if (fxMarket != null) {
                        val label = when {
                            !state.online -> "آخر سعر محفوظ"
                            state.prefs.fxFreshness == "fresh" -> "آخر تحديث"
                            else -> "السعر بحاجة تحديث"
                        }
                        "$label ${LedgerUtils.formatTimeAr(state.prefs.fxTimestamp)}"
                    } else if (state.fxLoading) "جاري التحديث…" else "اضغط للتحديث أو الإدخال"
                    Text(
                        text = "الرسمي: $officialText · $statusText",
                        fontFamily = IbmPlexFont,
                        fontSize = 11.sp,
                        color = p.mutedForeground
                    )
                    Text(
                        text = "المصدر: ${com.jeebty.app.data.FxRepository.source.collectAsState().value} · ليرة جديدة · الأسعار استرشادية",
                        fontFamily = IbmPlexFont,
                        fontSize = 10.sp,
                        color = p.teal,
                        textDecoration = TextDecoration.Underline,
                        modifier = Modifier.clickable {
                            ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://sypnow.com")))
                        }
                    )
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
                    Text(
                        text = "رصيدك",
                        fontFamily = IbmPlexFont,
                        fontSize = 13.sp,
                        color = p.heroForeground.copy(alpha = 0.8f)
                    )
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(p.background.copy(alpha = 0.12f))
                                .padding(3.dp),
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            listOf("SYP" to "ل.س", "USD" to "$").forEach { (code, label) ->
                                val selected = curr == code
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(if (selected) p.gold else Color.Transparent)
                                        .clickable { onCurrencyChange(code) }
                                        .padding(horizontal = 12.dp, vertical = 4.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = label,
                                        fontFamily = IbmPlexFont,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 13.sp,
                                        color = if (selected) p.hero else p.heroForeground.copy(alpha = 0.75f)
                                    )
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(6.dp))
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    val primaryText = when {
                        curr == "USD" -> LedgerUtils.formatMoney(remaining, "USD")
                        fxMarket != null -> LedgerUtils.formatMoney(remaining * fxMarket, "SYP")
                        else -> "—"
                    }
                    Text(
                        text = primaryText,
                        fontFamily = BeirutiFont,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = if (curr == "SYP") 44.sp else 54.sp,
                        lineHeight = 56.sp,
                        color = p.heroForeground
                    )
                }
                val secText = if (fxMarket != null) {
                    "≈ " + if (curr == "USD") LedgerUtils.formatMoney(remaining * fxMarket, "SYP") else LedgerUtils.formatMoney(remaining, "USD")
                } else "اضغط لتحديد سعر الصرف"
                Text(
                    text = secText,
                    fontFamily = IbmPlexFont,
                    fontSize = 13.sp,
                    color = p.heroForeground.copy(alpha = 0.78f)
                )
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Text(
                        text = "${LedgerUtils.formatMoney(usdHeld, "USD")}  ·  ${LedgerUtils.formatMoney(sypHeld, "SYP")}",
                        fontFamily = IbmPlexFont, fontSize = 12.sp, color = p.heroForeground.copy(alpha = 0.7f)
                    )
                }
                Spacer(Modifier.height(14.dp))
                Divider(color = p.heroForeground.copy(alpha = 0.16f))
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("دخل", fontFamily = IbmPlexFont, fontSize = 13.sp, color = p.heroForeground.copy(alpha = 0.75f))
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            Text(LedgerUtils.formatMoney(summary.income), fontFamily = BeirutiFont, fontWeight = FontWeight.Bold, fontSize = 21.sp, color = p.heroForeground)
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("مصروف", fontFamily = IbmPlexFont, fontSize = 13.sp, color = p.heroForeground.copy(alpha = 0.75f))
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            Text(LedgerUtils.formatMoney(summary.expense), fontFamily = BeirutiFont, fontWeight = FontWeight.Bold, fontSize = 21.sp, color = p.heroForeground)
                        }
                    }
                }
            }
        }

        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = p.card,
                border = BorderStroke(1.dp, p.border)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("فيك تصرف اليوم", fontFamily = IbmPlexFont, fontSize = 14.sp, color = p.mutedForeground)
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Text(
                            text = LedgerUtils.formatMoney(max(0.0, remaining / daysLeft)),
                            fontFamily = BeirutiFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 28.sp,
                            color = p.goldStrong
                        )
                    }
                }
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(
                    modifier = Modifier.fillMaxWidth().clickable { onOpenModal(ModalKind.EXCHANGE) },
                    shape = RoundedCornerShape(16.dp), color = p.card, border = BorderStroke(1.dp, p.gold)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 13.dp),
                        horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("صرّفت عملة؟", fontFamily = BeirutiFont, fontWeight = FontWeight.Bold, fontSize = 18.sp, color = p.foreground)
                            Text("سجّل كم دولار صرّفت وكم ليرة استلمت بسعرك الفعلي", fontFamily = IbmPlexFont, fontSize = 12.sp, color = p.mutedForeground)
                        }
                        Icon(JibtiIcons.ArrowLeftRight, contentDescription = null, tint = p.goldStrong, modifier = Modifier.size(22.dp))
                    }
                }
                if (poolUsd > 0.005 || poolSyp > 0.005) {
                    Surface(
                        modifier = Modifier.fillMaxWidth().clickable { onOpenModal(ModalKind.ALLOCATION) },
                        shape = RoundedCornerShape(16.dp), color = p.card, border = BorderStroke(1.dp, p.border)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("دخل غير موزّع · اضغط وزّعو", fontFamily = IbmPlexFont, fontSize = 13.sp, color = p.foreground)
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                Text(
                                    listOfNotNull(
                                        if (poolUsd > 0.005) LedgerUtils.formatMoney(poolUsd, "USD") else null,
                                        if (poolSyp > 0.005) LedgerUtils.formatMoney(poolSyp, "SYP") else null
                                    ).joinToString("  ·  "),
                                    fontFamily = BeirutiFont, fontWeight = FontWeight.Bold, fontSize = 17.sp, color = p.goldStrong
                                )
                            }
                        }
                    }
                }
            }
        }
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("الظروف", fontFamily = BeirutiFont, fontWeight = FontWeight.Bold, fontSize = 23.sp, color = p.foreground)
                    Text("اضغط مطوّلاً على ظرف لحذفه", fontFamily = IbmPlexFont, fontSize = 11.sp, color = p.mutedForeground)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    IconButton(onClick = { onOpenModal(ModalKind.EXCHANGE) }) {
                        Icon(JibtiIcons.ArrowLeftRight, contentDescription = "صرّفت عملة", tint = p.goldStrong, modifier = Modifier.size(20.dp))
                    }
                    IconButton(onClick = { onOpenModal(ModalKind.TRANSFER) }) {
                        Icon(JibtiIcons.ArrowLeftRight, contentDescription = "تحويل بين الظروف", tint = p.teal, modifier = Modifier.size(20.dp))
                    }
                    IconButton(onClick = { onOpenModal(ModalKind.ENVELOPE) }) {
                        Icon(JibtiIcons.Plus, contentDescription = "ظرف جديد", tint = p.teal, modifier = Modifier.size(20.dp))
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
                Column {
                    val groups = state.envelopes.groupBy { it.name.trim() }.values.toList()
                    groups.forEachIndexed { idx, grp ->
                      Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .combinedClickable(onClick = {}, onLongClick = { deleteTarget = grp })
                            .padding(horizontal = 16.dp, vertical = 13.dp)
                      ) {
                       grp.forEachIndexed { gi, env ->
                        val bal = LedgerUtils.walletBalance(env, state.transactions)
                        val spent = LedgerUtils.envelopeSpent(env.id, state.transactions, month)
                        val total = bal + spent
                        val low = total > 0 && bal / total < 0.2
                        Column(modifier = Modifier.padding(top = if (gi == 0) 0.dp else 8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    if (env.kind == "saving") {
                                        Box(Modifier.size(8.dp).clip(CircleShape).background(p.goldStrong))
                                    }
                                    if (gi == 0) Text(env.name, fontFamily = BeirutiFont, fontWeight = FontWeight.Bold, fontSize = 20.sp, color = p.foreground)
                                    Text(if (env.currency == "USD") "$" else "ل.س", fontFamily = IbmPlexFont, fontSize = 11.sp, color = p.goldStrong)
                                    if (low && env.kind == "variable") {
                                        Text("قرب يخلص", fontFamily = IbmPlexFont, fontSize = 10.sp, color = p.burgundy)
                                    }
                                }
                                if (env.kind == "fixed" && total > 0 && bal <= 0) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Icon(JibtiIcons.Check, contentDescription = null, tint = p.teal, modifier = Modifier.size(13.dp))
                                        Text("${LedgerUtils.formatMoney(spent, env.currency)} مدفوع", fontFamily = IbmPlexFont, fontSize = 13.sp, color = p.teal)
                                    }
                                } else {
                                    Text(
                                        text = if (total > 0) "${LedgerUtils.formatMoney(bal, env.currency)} من ${LedgerUtils.formatMoney(total, env.currency)}" else LedgerUtils.formatMoney(bal, env.currency),
                                        fontFamily = IbmPlexFont,
                                        fontSize = 13.sp,
                                        color = if (env.kind == "saving") p.goldStrong else p.mutedForeground
                                    )
                                }
                            }
                            if (env.kind == "variable") {
                                Spacer(Modifier.height(8.dp))
                                val frac = (max(0.0, bal) / max(1.0, total)).toFloat().coerceIn(0f, 1f)
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(9.dp))
                                        .background(p.secondary)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(frac)
                                            .fillMaxHeight()
                                            .clip(RoundedCornerShape(9.dp))
                                            .background(if (low) p.burgundy else p.primary)
                                    )
                                }
                            }
                        }
                       }
                      }
                        if (idx < groups.lastIndex) {
                            Divider(color = p.border, thickness = 1.dp)
                        }
                    }
                }
            }
        }

        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onNavigate("shared") },
                shape = RoundedCornerShape(16.dp),
                color = p.card,
                border = BorderStroke(1.dp, p.border)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("ظرف مشترك مع العيلة", fontFamily = IbmPlexFont, fontWeight = FontWeight.Medium, fontSize = 14.sp, color = p.foreground)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = if (state.prefs.sharedEnabled) "مفعّل" else "اختياري",
                            fontFamily = IbmPlexFont,
                            fontSize = 12.sp,
                            color = p.mutedForeground
                        )
                        Icon(JibtiIcons.ArrowLeft, contentDescription = null, tint = p.mutedForeground, modifier = Modifier.size(14.dp))
                    }
                }
            }
        }

        item {
            if (summary.income == 0.0) {
                NoticeBox(onClick = { onNavigate("income") }) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("أول خطوة لراتب مرتّب", fontFamily = IbmPlexFont, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = p.primary)
                        Text("ضيف دخلك ووزّعه على ظروفك.", fontFamily = IbmPlexFont, fontSize = 12.sp, color = p.mutedForeground)
                    }
                    Icon(JibtiIcons.ChevronLeft, contentDescription = "أضف أول دخل", tint = p.primary, modifier = Modifier.size(20.dp))
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("آخر الحركات", fontFamily = BeirutiFont, fontWeight = FontWeight.Bold, fontSize = 23.sp, color = p.foreground)
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        color = p.card,
                        border = BorderStroke(1.dp, p.border)
                    ) {
                        Column {
                            shownTxs.forEachIndexed { idx, tx ->
                                val title = if (tx.kind == "exchange") "تصريف" + (if (tx.note.isNotBlank()) " · ${tx.note}" else "") else tx.note.ifBlank { state.envelopes.firstOrNull { it.id == tx.envelopeId }?.name ?: "" }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { editTx = tx }
                                        .padding(horizontal = 16.dp, vertical = 12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(title, fontFamily = IbmPlexFont, fontSize = 14.sp, color = p.foreground)
                                        Text(
                                            text = "${tx.date} · ${when (tx.kind) { "income" -> "دخل"; "exchange" -> "تصريف"; else -> "مصروف" }}",
                                            fontFamily = IbmPlexFont,
                                            fontSize = 12.sp,
                                            color = p.mutedForeground
                                        )
                                    }
                                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                        Text(
                                            text = if (tx.kind == "exchange") "${LedgerUtils.formatMoney(tx.amount, tx.currency)} ← ${LedgerUtils.formatMoney(tx.toAmount, LedgerUtils.otherCurrency(tx.currency))}" else "${if (tx.kind == "income") "+" else "−"}${LedgerUtils.formatMoney(tx.amount, tx.currency)}",
                                            fontFamily = BeirutiFont,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 20.sp,
                                            color = if (tx.kind == "income") p.teal else p.foreground
                                        )
                                    }
                                }
                                if (idx < shownTxs.lastIndex) Divider(color = p.border)
                            }
                            if (recentTxs.size > 5) {
                                Divider(color = p.border)
                                TextButton(onClick = { showAllTx = !showAllTx }, modifier = Modifier.fillMaxWidth()) {
                                    Text(if (showAllTx) "عرض أقل" else "عرض كل حركات الشهر", fontFamily = IbmPlexFont, color = p.primary)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

