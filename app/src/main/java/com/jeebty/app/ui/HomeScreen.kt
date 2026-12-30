package com.jeebty.app.ui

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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.jeebty.app.data.EnvelopeEntity
import com.jeebty.app.data.TransactionEntity
import com.jeebty.app.icons.JibtiIcons
import com.jeebty.app.theme.BeirutiFont
import com.jeebty.app.theme.IbmPlexFont
import com.jeebty.app.theme.LocalJeebtyPalette
import com.jeebty.app.viewmodel.JeebtyUiState
import com.jeebty.app.viewmodel.LedgerUtils
import com.jeebty.app.viewmodel.ModalKind
import java.util.Calendar
import kotlin.math.max
import kotlin.math.roundToInt

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun HomeScreen(
    state: JeebtyUiState,
    onCurrencyChange: (String) -> Unit,
    onOpenModal: (ModalKind) -> Unit,
    onAddExpenseForEnvelope: (String) -> Unit = {},
    onNavigate: (String) -> Unit,
    onOpenFxModal: () -> Unit,
    onDeleteEnvelopes: (List<String>) -> Unit = {},
    onEditTx: (String, String, String, String, String) -> Unit = { _, _, _, _, _ -> },
    onDeleteTx: (String) -> Unit = {}
) {
    val p = LocalJeebtyPalette.current
    var editTx by remember { mutableStateOf<TransactionEntity?>(null) }
    var showAllTx by remember { mutableStateOf(false) }
    var selectedGroup by remember { mutableStateOf<List<EnvelopeEntity>?>(null) }
    var deleteTarget by remember { mutableStateOf<List<EnvelopeEntity>?>(null) }

    editTx?.let { t ->
        TxEditDialog(
            tx = t,
            onDismiss = { editTx = null },
            onSave = { id, a, n, d, fx -> onEditTx(id, a, n, d, fx); editTx = null },
            onDelete = { id -> onDeleteTx(id); editTx = null }
        )
    }

    deleteTarget?.let { grp ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            containerColor = p.card,
            title = { Text("حذف ظرف ${grp.first().name}؟", fontFamily = BeirutiFont, fontWeight = FontWeight.Bold, color = p.foreground) },
            text = { Text("رح ينحذف الظرف وكل حركاته (مصاريف وتوزيعات). ما في رجعة.", fontFamily = IbmPlexFont, fontSize = 14.sp, color = p.mutedForeground) },
            confirmButton = {
                TextButton(onClick = { onDeleteEnvelopes(grp.map { it.id }); deleteTarget = null; selectedGroup = null }) {
                    Text("احذف", color = p.burgundy, fontFamily = IbmPlexFont, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = { TextButton(onClick = { deleteTarget = null }) { Text("إلغاء", fontFamily = IbmPlexFont, color = p.mutedForeground) } }
        )
    }

    selectedGroup?.let { grp ->
        EnvelopeDetailDialog(
            group = grp,
            transactions = state.transactions,
            onDismiss = { selectedGroup = null },
            onAddExpense = {
                val nm = grp.first().name
                selectedGroup = null
                onAddExpenseForEnvelope(nm)
            },
            onDeleteRequest = { deleteTarget = grp },
            onEditTx = { tx -> editTx = tx }
        )
    }

    val month = LedgerUtils.currentMonthKey()
    val fxMarket = state.prefs.fxMarket
    val fallbackFx = fxMarket ?: 0.0
    val curr = state.displayCurrency

    val summary = remember(state.transactions, month, curr, fallbackFx) {
        LedgerUtils.monthSummaryInCurrency(state.transactions, month, curr, fallbackFx)
    }
    val usdHeld = remember(state.envelopes, state.transactions) { LedgerUtils.totalHeld(state.envelopes, state.transactions, "USD") }
    val sypHeld = remember(state.envelopes, state.transactions) { LedgerUtils.totalHeld(state.envelopes, state.transactions, "SYP") }
    val poolUsd = remember(state.transactions) { LedgerUtils.poolBalance(state.transactions, "USD") }
    val poolSyp = remember(state.transactions) { LedgerUtils.poolBalance(state.transactions, "SYP") }

    val remainingUsd = usdHeld + (if (fxMarket != null && fxMarket > 0) sypHeld / fxMarket else 0.0)
    val remainingSyp = sypHeld + (if (fxMarket != null && fxMarket > 0) usdHeld * fxMarket else 0.0)
    val remainingInCurr = if (curr == "USD") remainingUsd else remainingSyp
    val daysLeft = remember { LedgerUtils.daysLeftInMonth() }

    val sparklineValues = remember(state.transactions, curr, fallbackFx) {
        val days = (6 downTo 0).map { offset ->
            val cal = Calendar.getInstance().apply { add(Calendar.DAY_OF_MONTH, -offset) }
            LedgerUtils.todayDateStr(cal)
        }
        val pts = days.map { day ->
            state.transactions
                .filter { !it.deleted && it.kind == "expense" && it.date == day }
                .sumOf { LedgerUtils.toDisplayCurrency(it.amount, it.currency, it.fx, curr, fallbackFx) }
        }
        if (pts.all { it == 0.0 }) listOf(1.0, 2.2, 1.6, 3.0, 2.5, 3.8, 3.2) else pts
    }

    val recentTxs = remember(state.transactions, month) {
        state.transactions
            .filter { !it.deleted && it.date.startsWith(month) && (it.kind == "expense" || it.kind == "income" || it.kind == "exchange") }
    }
    val shownTxs = if (showAllTx) recentTxs.take(40) else recentTxs.take(5)
    val envGroups = remember(state.envelopes) { state.envelopes.groupBy { it.name.trim() }.values.toList() }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 4.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Hero Balance Card
        item {
            HeroCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "رصيدك الإجمالي",
                        fontFamily = IbmPlexFont,
                        fontSize = 13.sp,
                        color = p.heroForeground.copy(alpha = 0.78f)
                    )
                    CurrencyTogglePill(
                        currency = curr,
                        onSelect = onCurrencyChange,
                        onDarkSurface = true
                    )
                }
                Spacer(Modifier.height(6.dp))
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    val primaryText = when {
                        curr == "USD" -> LedgerUtils.formatMoney(remainingUsd, "USD")
                        fxMarket != null && fxMarket > 0 -> LedgerUtils.formatMoney(remainingSyp, "SYP")
                        sypHeld != 0.0 -> LedgerUtils.formatMoney(sypHeld, "SYP")
                        else -> "—"
                    }
                    Text(
                        text = primaryText,
                        fontFamily = BeirutiFont,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = if (curr == "SYP") 38.sp else 48.sp,
                        lineHeight = 50.sp,
                        color = p.heroForeground,
                        maxLines = 1
                    )
                }
                val secText = if (fxMarket != null && fxMarket > 0) {
                    "≈ " + if (curr == "USD") LedgerUtils.formatMoney(remainingSyp, "SYP") else LedgerUtils.formatMoney(remainingUsd, "USD")
                } else "اضغط على سعر الصرف فوق للتحويل"
                Text(
                    text = secText,
                    fontFamily = IbmPlexFont,
                    fontSize = 13.sp,
                    color = p.heroForeground.copy(alpha = 0.75f),
                    modifier = Modifier.clickable { onOpenFxModal() }
                )
                Spacer(Modifier.height(4.dp))
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Text(
                        text = "${LedgerUtils.formatMoney(usdHeld, "USD")}  ·  ${LedgerUtils.formatMoney(sypHeld, "SYP")}",
                        fontFamily = IbmPlexFont,
                        fontSize = 12.sp,
                        color = p.heroForeground.copy(alpha = 0.65f)
                    )
                }
                Spacer(Modifier.height(12.dp))
                Divider(color = p.heroForeground.copy(alpha = 0.14f))
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("دخل", fontFamily = IbmPlexFont, fontSize = 12.sp, color = p.heroForeground.copy(alpha = 0.72f))
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            Text(
                                LedgerUtils.formatCompactMoney(summary.income, curr),
                                fontFamily = BeirutiFont,
                                fontWeight = FontWeight.Bold,
                                fontSize = 19.sp,
                                color = p.teal
                            )
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("مصروف", fontFamily = IbmPlexFont, fontSize = 12.sp, color = p.heroForeground.copy(alpha = 0.72f))
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            Text(
                                LedgerUtils.formatCompactMoney(summary.expense, curr),
                                fontFamily = BeirutiFont,
                                fontWeight = FontWeight.Bold,
                                fontSize = 19.sp,
                                color = p.primary
                            )
                        }
                    }
                }
            }
        }

        // 2. 2-Column Bento Metric Row
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Surface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(18.dp),
                    color = p.card,
                    border = BorderStroke(1.dp, p.border)
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text("فيك تصرف اليوم", fontFamily = IbmPlexFont, fontSize = 12.sp, color = p.mutedForeground)
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            Text(
                                text = LedgerUtils.formatCompactMoney(max(0.0, remainingInCurr / daysLeft), curr),
                                fontFamily = BeirutiFont,
                                fontWeight = FontWeight.Bold,
                                fontSize = 24.sp,
                                color = p.goldStrong,
                                maxLines = 1
                            )
                        }
                    }
                }

                Surface(
                    modifier = Modifier.weight(1f).clickable { onNavigate("report") },
                    shape = RoundedCornerShape(18.dp),
                    color = p.card,
                    border = BorderStroke(1.dp, p.border)
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text("مصروف الشهر", fontFamily = IbmPlexFont, fontSize = 12.sp, color = p.mutedForeground)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                Text(
                                    text = LedgerUtils.formatCompactMoney(summary.expense, curr),
                                    fontFamily = BeirutiFont,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 22.sp,
                                    color = p.foreground,
                                    maxLines = 1
                                )
                            }
                            MiniSparkline(
                                values = sparklineValues,
                                color = p.teal,
                                modifier = Modifier.width(44.dp).height(22.dp)
                            )
                        }
                    }
                }
            }
        }

        // 3. 4 Circular Quick Actions Row
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    QuickActionButton(
                        icon = JibtiIcons.Plus,
                        label = "جديد",
                        tint = p.foreground,
                        onClick = { onOpenModal(ModalKind.ENVELOPE) }
                    )
                    QuickActionButton(
                        icon = JibtiIcons.PieChart,
                        label = "توزيع",
                        tint = p.teal,
                        showBadge = poolUsd > 0.005 || poolSyp > 0.005,
                        onClick = { onOpenModal(ModalKind.ALLOCATION) }
                    )
                    QuickActionButton(
                        icon = JibtiIcons.ArrowLeftRight,
                        label = "تحويل",
                        tint = p.foreground,
                        onClick = { onOpenModal(ModalKind.TRANSFER) }
                    )
                    QuickActionButton(
                        icon = JibtiIcons.RefreshCw,
                        label = "تصريف",
                        tint = p.goldStrong,
                        onClick = { onOpenModal(ModalKind.EXCHANGE) }
                    )
                }

                if (poolUsd > 0.005 || poolSyp > 0.005) {
                    Surface(
                        modifier = Modifier.fillMaxWidth().clickable { onOpenModal(ModalKind.ALLOCATION) },
                        shape = RoundedCornerShape(14.dp),
                        color = p.card,
                        border = BorderStroke(1.dp, p.gold)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("دخل غير موزّع · اضغط وزّعو", fontFamily = IbmPlexFont, fontSize = 12.sp, color = p.foreground)
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                Text(
                                    listOfNotNull(
                                        if (poolUsd > 0.005) LedgerUtils.formatMoney(poolUsd, "USD") else null,
                                        if (poolSyp > 0.005) LedgerUtils.formatMoney(poolSyp, "SYP") else null
                                    ).joinToString("  ·  "),
                                    fontFamily = BeirutiFont,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 16.sp,
                                    color = p.goldStrong
                                )
                            }
                        }
                    }
                }
            }
        }

        // 4. Envelopes Header + 2x2 Bento Grid
        item {
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("الظروف", fontFamily = BeirutiFont, fontWeight = FontWeight.Bold, fontSize = 22.sp, color = p.foreground)
                Text("اضغط للتفاصيل", fontFamily = IbmPlexFont, fontSize = 11.sp, color = p.mutedForeground)
            }
        }

        items(envGroups.chunked(2).size) { rowIdx ->
            val pair = envGroups.chunked(2)[rowIdx]
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                pair.forEach { grp ->
                    BentoEnvelopeCard(
                        group = grp,
                        transactions = state.transactions,
                        month = month,
                        modifier = Modifier.weight(1f),
                        onClick = { selectedGroup = grp },
                        onLongClick = { deleteTarget = grp }
                    )
                }
                if (pair.size == 1) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }

        // 5. Shared Family Envelope Card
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
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(JibtiIcons.Users, contentDescription = null, tint = p.teal, modifier = Modifier.size(18.dp))
                        Text("ظرف مشترك مع العيلة", fontFamily = IbmPlexFont, fontWeight = FontWeight.Medium, fontSize = 14.sp, color = p.foreground)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = if (state.prefs.sharedEnabled) "مفعّل" else "اختياري",
                            fontFamily = IbmPlexFont,
                            fontSize = 12.sp,
                            color = if (state.prefs.sharedEnabled) p.teal else p.mutedForeground
                        )
                        Icon(JibtiIcons.ChevronForward, contentDescription = null, tint = p.mutedForeground, modifier = Modifier.size(15.dp))
                    }
                }
            }
        }

        // 6. Recent Transactions
        item {
            if (summary.income == 0.0 && recentTxs.isEmpty()) {
                NoticeBox(onClick = { onNavigate("income") }) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("أول خطوة لراتب مرتّب", fontFamily = IbmPlexFont, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = p.foreground)
                        Text("ضيف دخلك ووزّعه على ظروفك.", fontFamily = IbmPlexFont, fontSize = 12.sp, color = p.mutedForeground)
                    }
                    Icon(JibtiIcons.ChevronForward, contentDescription = Tr.t("أضف أول دخل"), tint = p.primary, modifier = Modifier.size(20.dp))
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("آخر الحركات", fontFamily = BeirutiFont, fontWeight = FontWeight.Bold, fontSize = 22.sp, color = p.foreground)
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        color = p.card,
                        border = BorderStroke(1.dp, p.border)
                    ) {
                        Column {
                            shownTxs.forEachIndexed { idx, tx ->
                                val title = if (tx.kind == "exchange") {
                                    Tr.t("تصريف") + (if (tx.note.isNotBlank()) " · ${tx.note}" else "")
                                } else {
                                    tx.note.ifBlank { state.envelopes.firstOrNull { it.id == tx.envelopeId }?.name ?: "" }
                                }
                                val rateNote = if (tx.fx > 1.0 && tx.kind != "transfer") {
                                    " · ${LedgerUtils.formatNum(tx.fx)}"
                                } else ""
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { editTx = tx }
                                        .padding(horizontal = 16.dp, vertical = 12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(title, fontFamily = IbmPlexFont, fontSize = 14.sp, color = p.foreground, maxLines = 1, overflow = TextOverflow.Ellipsis, userText = true)
                                        Text(
                                            text = "${tx.date} · ${when (tx.kind) { "income" -> "دخل"; "exchange" -> "تصريف"; else -> "مصروف" }}$rateNote",
                                            fontFamily = IbmPlexFont,
                                            fontSize = 11.sp,
                                            color = p.mutedForeground
                                        )
                                    }
                                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                        Text(
                                            text = if (tx.kind == "exchange") {
                                                "${LedgerUtils.formatMoney(tx.amount, tx.currency)} ${if (Tr.isEn) "→" else "←"} ${LedgerUtils.formatMoney(tx.toAmount, LedgerUtils.otherCurrency(tx.currency))}"
                                            } else {
                                                "${if (tx.kind == "income") "+" else "−"}${LedgerUtils.formatMoney(tx.amount, tx.currency)}"
                                            },
                                            fontFamily = BeirutiFont,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 19.sp,
                                            color = when (tx.kind) {
                                                "income" -> p.teal
                                                "exchange" -> p.goldStrong
                                                else -> p.foreground
                                            }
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

@Composable
private fun QuickActionButton(
    icon: ImageVector,
    label: String,
    tint: Color,
    showBadge: Boolean = false,
    onClick: () -> Unit
) {
    val p = LocalJeebtyPalette.current
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        Box {
            Surface(
                modifier = Modifier.size(48.dp),
                shape = CircleShape,
                color = p.card,
                border = BorderStroke(1.dp, p.border)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(icon, contentDescription = Tr.t(label), tint = tint, modifier = Modifier.size(20.dp))
                }
            }
            if (showBadge) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(p.primary)
                )
            }
        }
        Text(label, fontFamily = IbmPlexFont, fontSize = 12.sp, color = p.mutedForeground)
    }
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun BentoEnvelopeCard(
    group: List<EnvelopeEntity>,
    transactions: List<TransactionEntity>,
    month: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val p = LocalJeebtyPalette.current
    val primaryEnv = group.first()
    val balPrimary = LedgerUtils.walletBalance(primaryEnv, transactions)
    val spentPrimary = LedgerUtils.envelopeSpent(primaryEnv.id, transactions, month)
    val totalPrimary = balPrimary + spentPrimary
    val frac = when {
        totalPrimary > 0 -> (max(0.0, balPrimary) / totalPrimary).toFloat().coerceIn(0f, 1f)
        balPrimary > 0 -> 1f
        else -> 0f
    }
    val low = primaryEnv.kind == "variable" && totalPrimary > 0 && (balPrimary / totalPrimary) < 0.2
    val ringColor = when {
        low -> p.primary
        primaryEnv.kind == "saving" -> p.goldStrong
        else -> p.teal
    }
    val pctLabel = "${(frac * 100f).roundToInt()}%"

    Surface(
        modifier = modifier.combinedClickable(onClick = onClick, onLongClick = onLongClick),
        shape = RoundedCornerShape(18.dp),
        color = p.card,
        border = BorderStroke(1.dp, p.border)
    ) {
        Column(
            modifier = Modifier.padding(13.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = primaryEnv.name,
                    fontFamily = BeirutiFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = p.foreground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Icon(JibtiIcons.Mail, contentDescription = null, tint = ringColor, modifier = Modifier.size(16.dp))
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                BentoProgressRing(
                    fraction = frac,
                    color = ringColor,
                    trackColor = p.secondary,
                    label = pctLabel,
                    size = 48.dp,
                    strokeWidth = 5.dp
                )
                Column(horizontalAlignment = Alignment.End) {
                    group.forEach { env ->
                        val bal = LedgerUtils.walletBalance(env, transactions)
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            Text(
                                text = LedgerUtils.formatCompactMoney(bal, env.currency),
                                fontFamily = BeirutiFont,
                                fontWeight = FontWeight.Bold,
                                fontSize = if (group.size > 1) 15.sp else 18.sp,
                                color = if (low) p.primary else p.foreground,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EnvelopeDetailDialog(
    group: List<EnvelopeEntity>,
    transactions: List<TransactionEntity>,
    onDismiss: () -> Unit,
    onAddExpense: () -> Unit,
    onDeleteRequest: () -> Unit,
    onEditTx: (TransactionEntity) -> Unit
) {
    val p = LocalJeebtyPalette.current
    val ids = remember(group) { group.map { it.id }.toSet() }
    val envTxs = remember(transactions, ids) {
        transactions.filter { !it.deleted && (it.envelopeId in ids || it.fromId in ids) }.take(6)
    }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.55f))
                .clickable(onClick = onDismiss),
            contentAlignment = Alignment.BottomCenter
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 520.dp)
                    .clickable(enabled = false) {},
                shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                color = p.card,
                border = BorderStroke(1.dp, p.border)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 16.dp)
                        .navigationBarsPadding(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .size(width = 40.dp, height = 4.dp)
                            .clip(CircleShape)
                            .background(p.border)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(group.first().name, fontFamily = BeirutiFont, fontWeight = FontWeight.Bold, fontSize = 24.sp, color = p.foreground)
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.size(34.dp).clip(CircleShape).background(p.secondary)
                        ) {
                            Icon(JibtiIcons.Close, contentDescription = Tr.t("إغلاق"), tint = p.foreground, modifier = Modifier.size(18.dp))
                        }
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        group.forEach { env ->
                            val bal = LedgerUtils.walletBalance(env, transactions)
                            Surface(
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(14.dp),
                                color = p.secondary,
                                border = BorderStroke(1.dp, p.border)
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(if (env.currency == "USD") "دولار" else "ليرة", fontFamily = IbmPlexFont, fontSize = 11.sp, color = p.mutedForeground)
                                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                        Text(
                                            LedgerUtils.formatMoney(bal, env.currency),
                                            fontFamily = BeirutiFont,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 20.sp,
                                            color = p.teal
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (envTxs.isNotEmpty()) {
                        Text("آخر الحركات", fontFamily = BeirutiFont, fontWeight = FontWeight.Bold, fontSize = 17.sp, color = p.foreground)
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            color = p.background,
                            border = BorderStroke(1.dp, p.border)
                        ) {
                            Column {
                                envTxs.forEachIndexed { idx, tx ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { onDismiss(); onEditTx(tx) }
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column {
                                            Text(tx.note.ifBlank { tx.kind }, fontFamily = IbmPlexFont, fontSize = 13.sp, color = p.foreground)
                                            Text(tx.date, fontFamily = IbmPlexFont, fontSize = 11.sp, color = p.mutedForeground)
                                        }
                                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                            Text(
                                                LedgerUtils.formatMoney(tx.amount, tx.currency),
                                                fontFamily = BeirutiFont,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 16.sp,
                                                color = p.foreground
                                            )
                                        }
                                    }
                                    if (idx < envTxs.lastIndex) Divider(color = p.border)
                                }
                            }
                        }
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = onAddExpense,
                            modifier = Modifier.weight(1f).height(48.dp),
                            shape = RoundedCornerShape(999.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = p.primary, contentColor = p.primaryForeground)
                        ) {
                            Icon(JibtiIcons.Plus, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("مصروف لهذا الظرف", fontFamily = BeirutiFont, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        }
                        OutlinedButton(
                            onClick = onDeleteRequest,
                            modifier = Modifier.height(48.dp),
                            shape = RoundedCornerShape(999.dp),
                            border = BorderStroke(1.dp, p.burgundy)
                        ) {
                            Icon(JibtiIcons.Trash2, contentDescription = Tr.t("احذف"), tint = p.burgundy, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }
}
