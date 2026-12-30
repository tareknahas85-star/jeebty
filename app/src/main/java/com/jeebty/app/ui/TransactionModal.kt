package com.jeebty.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.jeebty.app.icons.JibtiIcons
import com.jeebty.app.theme.BeirutiFont
import com.jeebty.app.theme.IbmPlexFont
import com.jeebty.app.theme.LocalJeebtyPalette
import com.jeebty.app.viewmodel.JeebtyUiState
import com.jeebty.app.viewmodel.LedgerUtils
import com.jeebty.app.viewmodel.ModalKind

@Composable
fun TransactionModal(
    kind: ModalKind,
    state: JeebtyUiState,
    onDismiss: () -> Unit,
    onSave: (
        kind: ModalKind,
        amountStr: String,
        currency: String,
        fxStr: String,
        envelopeId: String,
        fromId: String,
        note: String,
        date: String,
        direction: String,
        dayStr: String,
        envKind: String,
        extraStr: String
    ) -> Unit
) {
    val p = LocalJeebtyPalette.current
    val sug = state.modalSuggestion
    val txs = state.transactions
    val envs = state.envelopes
    val market = state.prefs.fxMarket

    var amountStr by remember(kind, sug) { mutableStateOf(sug?.amount?.toString() ?: "") }
    var currency by remember(kind, sug, state.displayCurrency) { mutableStateOf(sug?.currency ?: state.displayCurrency) }
    var customFxStr by remember(kind, market) {
        mutableStateOf(market?.takeIf { it > 0.0 }?.let { LedgerUtils.formatNum(it).replace(",", "") } ?: "")
    }
    var envName by remember(kind, envs, sug) {
        mutableStateOf(
            envs.firstOrNull { sug != null && it.name == sug.envelope }?.name
                ?: envs.firstOrNull { it.id == "food" }?.name ?: envs.firstOrNull()?.name ?: ""
        )
    }
    var fromId by remember(kind) { mutableStateOf(LedgerUtils.POOL) }
    var fromEnvId by remember(kind, envs) { mutableStateOf(envs.firstOrNull()?.id ?: "") }
    var note by remember(kind, sug) { mutableStateOf(sug?.merchant ?: "") }
    var date by remember(kind, sug) { mutableStateOf(sug?.date?.ifBlank { null } ?: LedgerUtils.todayDateStr()) }
    var direction by remember(kind) { mutableStateOf("owed") }
    var dayStr by remember(kind) { mutableStateOf("1") }
    var envKind by remember(kind) { mutableStateOf("variable") }
    var receivedStr by remember(kind) { mutableStateOf("") }
    var exFromId by remember(kind) { mutableStateOf(LedgerUtils.POOL) }
    var exToName by remember(kind) { mutableStateOf(LedgerUtils.POOL) }

    val titles = mapOf(
        ModalKind.EXPENSE to "مصروف جديد",
        ModalKind.INCOME to "دخل جديد",
        ModalKind.DEBT to "دين جديد",
        ModalKind.ALLOCATION to "توزيع على الظروف",
        ModalKind.TRANSFER to "تحويل بين الظروف",
        ModalKind.RULE to "مصروف ثابت تلقائي",
        ModalKind.ENVELOPE to "ظرف جديد",
        ModalKind.EXCHANGE to "صرّفت عملة"
    )

    fun curLabel(c: String) = if (c == "USD") "$" else "ل.س"
    fun envNameOptions(): List<Pair<String, String>> =
        envs.distinctBy { it.name }.map { e ->
            val mine = envs.firstOrNull { it.name == e.name && it.currency == currency }
            val bal = mine?.let { LedgerUtils.walletBalance(it, txs) } ?: 0.0
            e.name to "${e.name}  (${LedgerUtils.formatMoney(bal, currency)})"
        }
    fun resolveEnvId(name: String, cur: String): String {
        val hit = envs.firstOrNull { it.name == name && it.currency == cur }
        if (hit != null) return hit.id
        val kindOf = envs.firstOrNull { it.name == name }?.kind ?: "variable"
        return "new:$name:$kindOf"
    }

    val srcCur = currency
    val dstCur = LedgerUtils.otherCurrency(currency)
    val poolBal = LedgerUtils.poolBalance(txs, currency)
    val receivedD = receivedStr.trim().replace(",", ".").toDoubleOrNull()
    val amountD = amountStr.trim().replace(",", ".").toDoubleOrNull()
    val customFxD = customFxStr.trim().replace(",", ".").toDoubleOrNull()
    val actualFx = if (kind == ModalKind.EXCHANGE) {
        when {
            amountD != null && amountD > 0 && receivedD != null && receivedD > 0 ->
                if (srcCur == "USD") receivedD / amountD else amountD / receivedD
            customFxD != null && customFxD > 0 -> customFxD
            else -> null
        }
    } else null

    fun fmtClean(v: Double): String = LedgerUtils.formatNum(v).replace(",", "")

    fun onAmountInput(v: String) {
        amountStr = v
        if (kind == ModalKind.EXCHANGE) {
            val a = v.trim().replace(",", ".").toDoubleOrNull()
            val r = customFxStr.trim().replace(",", ".").toDoubleOrNull()
            if (a != null && a > 0 && r != null && r > 0) {
                receivedStr = fmtClean(if (currency == "USD") a * r else a / r)
            }
        }
    }

    fun onExchangeRateInput(v: String) {
        customFxStr = v
        val a = amountStr.trim().replace(",", ".").toDoubleOrNull()
        val r = v.trim().replace(",", ".").toDoubleOrNull()
        if (a != null && a > 0 && r != null && r > 0) {
            receivedStr = fmtClean(if (currency == "USD") a * r else a / r)
        }
    }

    fun onExchangeReceivedInput(v: String) {
        receivedStr = v
        val a = amountStr.trim().replace(",", ".").toDoubleOrNull()
        val rec = v.trim().replace(",", ".").toDoubleOrNull()
        if (a != null && a > 0 && rec != null && rec > 0) {
            customFxStr = fmtClean(if (currency == "USD") rec / a else a / rec)
        }
    }

    fun selectCurrency(newCur: String) {
        currency = newCur
        exFromId = LedgerUtils.POOL
        exToName = LedgerUtils.POOL
        if (kind == ModalKind.EXCHANGE) {
            val a = amountStr.trim().replace(",", ".").toDoubleOrNull()
            val r = customFxStr.trim().replace(",", ".").toDoubleOrNull()
            receivedStr = if (a != null && a > 0 && r != null && r > 0) {
                fmtClean(if (newCur == "USD") a * r else a / r)
            } else ""
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.55f)),
            contentAlignment = Alignment.BottomCenter
        ) {
            Surface(
                modifier = Modifier.fillMaxWidth().widthIn(max = 520.dp),
                shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                color = p.card,
                border = BorderStroke(1.dp, p.border)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 14.dp)
                        .imePadding(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier.align(Alignment.CenterHorizontally)
                            .size(width = 40.dp, height = 4.dp).clip(CircleShape).background(p.border)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(titles[kind] ?: "", fontFamily = BeirutiFont, fontWeight = FontWeight.Bold, fontSize = 23.sp, color = p.foreground)
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.size(34.dp).clip(CircleShape).background(p.secondary)
                        ) {
                            Icon(JibtiIcons.Close, contentDescription = Tr.t("إغلاق"), tint = p.foreground, modifier = Modifier.size(18.dp))
                        }
                    }

                    if (kind == ModalKind.ALLOCATION) {
                        NoticeBox {
                            Text(
                                "دخل غير موزّع: ${LedgerUtils.formatMoney(poolBal, currency)}",
                                fontFamily = IbmPlexFont, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = p.foreground
                            )
                        }
                    }

                    if (kind != ModalKind.ENVELOPE) {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Bottom) {
                            Box(Modifier.weight(1f)) {
                                FieldContainer(if (kind == ModalKind.EXCHANGE) "المبلغ يلي صرّفتو" else "المبلغ") {
                                    StyledTextField(amountStr, ::onAmountInput, hint = "0", keyboardType = KeyboardType.Decimal)
                                }
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                Text(if (kind == ModalKind.EXCHANGE) "بعملة" else "العملة", fontFamily = IbmPlexFont, fontSize = 12.sp, color = p.mutedForeground)
                                Box(modifier = Modifier.height(47.dp), contentAlignment = Alignment.Center) {
                                    CurrencyTogglePill(currency = currency, onSelect = ::selectCurrency)
                                }
                            }
                        }
                    }

                    if (kind == ModalKind.ENVELOPE) {
                        FieldContainer("العملة") {
                            CurrencyTogglePill(currency = currency, onSelect = { currency = it })
                        }
                        FieldContainer("اسم الظرف") { StyledTextField(note, { note = it }, hint = "مثال: صحة أو سفر") }
                        FieldContainer("النوع") {
                            StyledDropdown(
                                envKind,
                                listOf("variable" to "متغيّر", "fixed" to "ثابت", "saving" to "توفير", "emergency" to "طوارئ"),
                                { envKind = it }
                            )
                        }
                    }

                    if (kind == ModalKind.TRANSFER) {
                        val srcEnvs = envs.filter { it.currency == currency }
                        FieldContainer("من ظرف") {
                            StyledDropdown(
                                selected = if (srcEnvs.any { it.id == fromEnvId }) fromEnvId else srcEnvs.firstOrNull()?.id ?: "",
                                options = srcEnvs.map { it.id to "${it.name} (${LedgerUtils.formatMoney(LedgerUtils.walletBalance(it, txs), currency)})" },
                                onSelect = { fromEnvId = it }
                            )
                        }
                    }

                    if (kind in listOf(ModalKind.EXPENSE, ModalKind.ALLOCATION, ModalKind.TRANSFER, ModalKind.RULE)) {
                        FieldContainer(if (kind == ModalKind.TRANSFER) "إلى ظرف" else "الظرف") {
                            StyledDropdown(envName, envNameOptions(), { envName = it })
                        }
                    }

                    if (kind == ModalKind.EXCHANGE) {
                        val srcOpts = listOf(LedgerUtils.POOL to "دخل غير موزّع (${LedgerUtils.formatMoney(poolBal, srcCur)})") +
                            envs.filter { it.currency == srcCur }.map { it.id to "${it.name} (${LedgerUtils.formatMoney(LedgerUtils.walletBalance(it, txs), srcCur)})" }
                        FieldContainer("من وين") { StyledDropdown(exFromId, srcOpts, { exFromId = it }) }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Box(Modifier.weight(1f)) {
                                FieldContainer("سعر الصرف الفعلي (ل.س لكل 1$)") {
                                    StyledTextField(customFxStr, ::onExchangeRateInput, hint = "مثال: 155", keyboardType = KeyboardType.Decimal)
                                }
                            }
                            Box(Modifier.weight(1f)) {
                                FieldContainer("كم استلمت فعلياً (${curLabel(dstCur)})") {
                                    StyledTextField(receivedStr, ::onExchangeReceivedInput, hint = "0", keyboardType = KeyboardType.Decimal)
                                }
                            }
                        }
                        if (market != null && market > 0) {
                            Text(
                                text = "السوق الحالي: ${LedgerUtils.formatNum(market)} ل.س · اضغط للاستخدام",
                                fontFamily = IbmPlexFont,
                                fontSize = 11.sp,
                                color = p.teal,
                                modifier = Modifier.clickable { onExchangeRateInput(fmtClean(market)) }
                            )
                        }
                        val dstOpts = listOf(LedgerUtils.POOL to "دخل غير موزّع") + envs.distinctBy { it.name }.map { it.name to it.name }
                        FieldContainer("لوين") { StyledDropdown(exToName, dstOpts, { exToName = it }) }
                        if (actualFx != null) {
                            val effectiveReceived = receivedD ?: (if (amountD != null && amountD > 0) (if (srcCur == "USD") amountD * actualFx else amountD / actualFx) else null)
                            val diff = if (market != null && market > 0 && amountD != null && effectiveReceived != null) {
                                val expected = if (srcCur == "USD") amountD * market else amountD / market
                                effectiveReceived - expected
                            } else null
                            NoticeBox(isTeal = true) {
                                Column {
                                    Text(
                                        "سعرك الفعلي: 1$ = ${LedgerUtils.formatNum(actualFx)} ل.س",
                                        fontFamily = IbmPlexFont, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = p.foreground
                                    )
                                    if (diff != null && market != null) {
                                        val good = diff >= 0
                                        Text(
                                            "عن سعر النشرة (${LedgerUtils.formatNum(market)}): ${if (good) "ربحت" else "خسرت"} ${LedgerUtils.formatMoney(kotlin.math.abs(diff), dstCur)}",
                                            fontFamily = IbmPlexFont, fontSize = 12.sp, color = if (good) p.teal else p.burgundy
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (kind in listOf(ModalKind.EXPENSE, ModalKind.INCOME, ModalKind.DEBT)) {
                        FieldContainer("سعر الصرف لهذه العملية (ل.س لكل 1$)") {
                            StyledTextField(customFxStr, { customFxStr = it }, hint = "سعر السوق أو سعرك الخاص", keyboardType = KeyboardType.Decimal)
                        }
                        if (market != null && market > 0) {
                            Text(
                                text = "السوق الحالي: ${LedgerUtils.formatNum(market)} ل.س · اضغط لإعادة التعيين",
                                fontFamily = IbmPlexFont,
                                fontSize = 11.sp,
                                color = p.teal,
                                modifier = Modifier.clickable { customFxStr = fmtClean(market) }
                            )
                        }
                    }

                    if (kind == ModalKind.DEBT) {
                        FieldContainer("الشخص") { StyledTextField(note, { note = it }, hint = "الاسم") }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Box(Modifier.weight(1f)) {
                                FieldContainer("الاتجاه") {
                                    StyledDropdown(direction, listOf("owed" to "إلي عند الناس", "owe" to "علي"), { direction = it })
                                }
                            }
                            Box(Modifier.weight(1f)) {
                                FieldContainer("تاريخ الاستحقاق") { StyledTextField(date, { date = it }, hint = "YYYY-MM-DD") }
                            }
                        }
                    }

                    if (kind == ModalKind.RULE) {
                        FieldContainer("اسم المصروف") { StyledTextField(note, { note = it }, hint = "مثال: إيجار أو نت") }
                        FieldContainer("يوم الدفع بالشهر (1-31)") { StyledTextField(dayStr, { dayStr = it }, keyboardType = KeyboardType.Number) }
                    }

                    if (kind in listOf(ModalKind.EXPENSE, ModalKind.INCOME, ModalKind.EXCHANGE)) {
                        FieldContainer(if (kind == ModalKind.INCOME) "مصدر الدخل" else "ملاحظة") {
                            StyledTextField(note, { note = it }, hint = if (kind == ModalKind.INCOME) "راتب، عمل حر..." else "تفاصيل (اختياري)")
                        }
                        FieldContainer("التاريخ") { StyledTextField(date, { date = it }, hint = "YYYY-MM-DD") }
                    }

                    if (kind == ModalKind.EXPENSE && sug != null) {
                        NoticeBox(isTeal = true) {
                            Text("راجع المبلغ والعملة قبل التأكيد؛ ما انحفظ أي مصروف بعد.", fontFamily = IbmPlexFont, fontSize = 12.sp, color = p.foreground)
                        }
                    }
                    Button(
                        onClick = {
                            val envIdForSave = when (kind) {
                                ModalKind.EXPENSE, ModalKind.ALLOCATION, ModalKind.RULE, ModalKind.TRANSFER -> resolveEnvId(envName, currency)
                                ModalKind.EXCHANGE -> if (exToName == LedgerUtils.POOL) LedgerUtils.POOL else resolveEnvId(exToName, dstCur)
                                else -> LedgerUtils.POOL
                            }
                            val fromForSave = when (kind) {
                                ModalKind.TRANSFER -> if (envs.filter { it.currency == currency }.any { it.id == fromEnvId }) fromEnvId else envs.firstOrNull { it.currency == currency }?.id ?: ""
                                ModalKind.EXCHANGE -> exFromId
                                else -> fromId
                            }
                            onSave(kind, amountStr, currency, customFxStr, envIdForSave, fromForSave, note, date, direction, dayStr, envKind, receivedStr)
                        },
                        modifier = Modifier.fillMaxWidth().height(50.dp),
                        shape = RoundedCornerShape(999.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = p.primary, contentColor = p.primaryForeground)
                    ) {
                        if (kind == ModalKind.TRANSFER || kind == ModalKind.EXCHANGE) {
                            Icon(JibtiIcons.ArrowLeftRight, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                        }
                        val btnText = when (kind) {
                            ModalKind.EXPENSE -> "أضف المصروف"
                            ModalKind.ALLOCATION -> "وزّع"
                            ModalKind.TRANSFER -> "حوّل"
                            ModalKind.EXCHANGE -> "نفّذ التصريف"
                            else -> "حفظ"
                        }
                        Text(btnText, fontFamily = BeirutiFont, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                    }
                }
            }
        }
    }
}
