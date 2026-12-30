package com.jeebty.app.viewmodel

import com.jeebty.app.data.EnvelopeEntity
import com.jeebty.app.data.RuleEntity
import com.jeebty.app.data.TransactionEntity
import com.jeebty.app.ui.Tr
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

object LedgerUtils {
    private val enUsFormat = NumberFormat.getNumberInstance(Locale.US).apply {
        maximumFractionDigits = 2
        isGroupingUsed = true
    }

    fun formatNum(value: Double): String {
        val clean = if (kotlin.math.abs(value) < 0.005) 0.0 else value
        return enUsFormat.format(clean)
    }

    fun formatMoney(amount: Double, currency: String = "USD"): String {
        return "${formatNum(amount)}${if (currency == "USD") "$" else " ل.س"}"
    }

    fun formatCompactMoney(amount: Double, currency: String = "USD"): String {
        val a = kotlin.math.abs(amount)
        val sign = if (amount < -0.005) "-" else ""
        if (a >= 1_000_000) return "$sign${formatNum(a / 1_000_000)}M${if (currency == "USD") "$" else ""}"
        if (a >= 10_000 && currency == "SYP") return "$sign${formatNum(a / 1_000)}K"
        return formatMoney(amount, currency)
    }

    fun toUsd(amount: Double, currency: String, fx: Double): Double {
        if (currency == "USD") return amount
        if (fx <= 0.0 || fx.isNaN()) return 0.0   // ما في سعر صرف لهالعملية: ما منحوّلها بشكل غلط
        return amount / fx
    }

    /** تحويل المبلغ للّيرة السورية باستخدام سعر الصرف المسجّل للعملية أولاً، ثم السعر الاحتياطي. */
    fun toSyp(amount: Double, currency: String, fx: Double, fallbackFx: Double = 0.0): Double {
        if (currency == "SYP") return amount
        val rate = if (fx > 1.0 && !fx.isNaN()) fx else fallbackFx
        return if (rate > 0.0 && !rate.isNaN()) amount * rate else 0.0
    }

    fun toDisplayCurrency(
        amount: Double,
        currency: String,
        fx: Double,
        displayCurrency: String,
        fallbackFx: Double = 0.0
    ): Double {
        if (displayCurrency == "USD") {
            val rate = if (fx > 0.0 && !fx.isNaN()) fx else fallbackFx
            return toUsd(amount, currency, rate)
        }
        return toSyp(amount, currency, fx, fallbackFx)
    }

    fun currentMonthKey(cal: Calendar = Calendar.getInstance()): String {
        val y = cal.get(Calendar.YEAR)
        val m = cal.get(Calendar.MONTH) + 1
        return String.format(Locale.US, "%04d-%02d", y, m)
    }

    fun todayDateStr(cal: Calendar = Calendar.getInstance()): String {
        val y = cal.get(Calendar.YEAR)
        val m = cal.get(Calendar.MONTH) + 1
        val d = cal.get(Calendar.DAY_OF_MONTH)
        return String.format(Locale.US, "%04d-%02d-%02d", y, m, d)
    }

    fun daysLeftInMonth(cal: Calendar = Calendar.getInstance()): Int {
        val maxDay = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
        val today = cal.get(Calendar.DAY_OF_MONTH)
        return (maxDay - today + 1).coerceAtLeast(1)
    }

    fun formatArabicMonthYear(monthKey: String): String {
        val parts = monthKey.split("-")
        val y = parts.getOrNull(0)?.toIntOrNull() ?: return monthKey
        val m = parts.getOrNull(1)?.toIntOrNull() ?: return monthKey
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, y)
            set(Calendar.MONTH, m - 1)
            set(Calendar.DAY_OF_MONTH, 15)
        }
        val sdf = SimpleDateFormat("LLLL yyyy", Tr.locale)
        return sdf.format(cal.time)
    }

    fun formatArabicMonthOnly(monthKey: String): String {
        val parts = monthKey.split("-")
        val y = parts.getOrNull(0)?.toIntOrNull() ?: return monthKey
        val m = parts.getOrNull(1)?.toIntOrNull() ?: return monthKey
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, y)
            set(Calendar.MONTH, m - 1)
            set(Calendar.DAY_OF_MONTH, 15)
        }
        return SimpleDateFormat("LLLL", Tr.locale).format(cal.time)
    }

    fun formatTimeAr(isoTimestamp: String?): String {
        return try {
            val instant = if (!isoTimestamp.isNullOrBlank()) java.time.Instant.parse(isoTimestamp) else java.time.Instant.now()
            val sdf = SimpleDateFormat("hh:mm a", Tr.locale)
            sdf.format(Date.from(instant))
        } catch (_: Exception) {
            SimpleDateFormat("hh:mm", Locale.US).format(Date())
        }
    }

    data class MonthSummary(val income: Double, val expense: Double)

    fun monthSummary(txs: List<TransactionEntity>, month: String, fallbackFx: Double = 0.0): MonthSummary {
        return monthSummaryInCurrency(txs, month, "USD", fallbackFx)
    }

    fun monthSummaryInCurrency(
        txs: List<TransactionEntity>,
        month: String,
        displayCurrency: String,
        fallbackFx: Double = 0.0
    ): MonthSummary {
        var inc = 0.0
        var exp = 0.0
        for (t in txs) {
            if (t.deleted || !t.date.startsWith(month)) continue
            val converted = toDisplayCurrency(t.amount, t.currency, t.fx, displayCurrency, fallbackFx)
            if (t.kind == "income") inc += converted
            else if (t.kind == "expense") exp += converted
        }
        return MonthSummary(inc, exp)
    }

    fun envelopeBalance(env: EnvelopeEntity, txs: List<TransactionEntity>, month: String): Double {
        var bal = env.budget
        for (t in txs) {
            if (t.deleted || !t.date.startsWith(month)) continue
            val usd = toUsd(t.amount, t.currency, t.fx)
            when (t.kind) {
                "allocation" -> if (t.envelopeId == env.id) bal += usd
                "transfer" -> {
                    if (t.envelopeId == env.id) bal += usd
                    if (t.fromId == env.id) bal -= usd
                }
                "expense" -> if (t.envelopeId == env.id) bal -= usd
            }
        }
        return bal
    }

    fun envelopeSpent(envId: String, txs: List<TransactionEntity>, month: String): Double {
        var sum = 0.0
        for (t in txs) {
            if (!t.deleted && t.kind == "expense" && t.envelopeId == envId && t.date.startsWith(month)) {
                sum += t.amount
            }
        }
        return sum
    }

    fun unallocatedIncome(txs: List<TransactionEntity>, month: String): Double {
        var total = 0.0
        for (t in txs) {
            if (t.deleted || !t.date.startsWith(month)) continue
            val usd = toUsd(t.amount, t.currency, t.fx)
            if (t.kind == "income") total += usd
            else if (t.kind == "allocation") total -= usd
        }
        return total
    }

    fun dueDateForRule(rule: RuleEntity, month: String, today: String): String? {
        if (!rule.enabled) return null
        val parts = month.split("-")
        val y = parts.getOrNull(0)?.toIntOrNull() ?: return null
        val m = parts.getOrNull(1)?.toIntOrNull() ?: return null
        val cal = Calendar.getInstance().apply { set(y, m - 1, 1) }
        val maxDay = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
        val clamped = rule.day.coerceIn(1, maxDay)
        val due = String.format(Locale.US, "%s-%02d", month, clamped)
        val createdDate = rule.createdAt.take(10)
        return if (due <= today && due >= createdDate) due else null
    }

    fun lastNMonths(count: Int, fromMonth: String = currentMonthKey()): List<String> {
        val parts = fromMonth.split("-")
        val y = parts.getOrNull(0)?.toIntOrNull() ?: 2026
        val m = parts.getOrNull(1)?.toIntOrNull() ?: 12
        return (0 until count).map { offset ->
            val cal = Calendar.getInstance().apply {
                set(Calendar.YEAR, y)
                set(Calendar.MONTH, m - 1 - offset)
                set(Calendar.DAY_OF_MONTH, 1)
            }
            currentMonthKey(cal)
        }
    }

    fun prevMonthKey(month: String): String {
        return lastNMonths(2, month).last()
    }

    // ===== المحافظ (رصيد تراكمي لكل ظرف بعملته) + التصريف =====
    const val POOL = "pool"

    fun otherCurrency(c: String) = if (c == "USD") "SYP" else "USD"

    /** رصيد الظرف بعملته (تراكمي، مو شهري). */
    fun walletBalance(env: EnvelopeEntity, txs: List<TransactionEntity>): Double {
        var bal = env.budget
        for (t in txs) {
            if (t.deleted) continue
            when (t.kind) {
                "allocation" -> if (t.envelopeId == env.id) bal += t.amount
                "transfer" -> {
                    if (t.envelopeId == env.id) bal += t.amount
                    if (t.fromId == env.id) bal -= t.amount
                }
                "expense" -> if (t.envelopeId == env.id) bal -= t.amount
                "exchange" -> {
                    if (t.fromId == env.id) bal -= t.amount
                    if (t.envelopeId == env.id) bal += t.toAmount
                }
            }
        }
        return bal
    }

    /** الدخل غير الموزّع بعملة معيّنة (تراكمي). */
    fun poolBalance(txs: List<TransactionEntity>, currency: String): Double {
        var total = 0.0
        for (t in txs) {
            if (t.deleted) continue
            when (t.kind) {
                "income" -> if (t.currency == currency) total += t.amount
                "allocation" -> if (t.currency == currency) total -= t.amount
                "exchange" -> {
                    if (t.fromId == POOL && t.currency == currency) total -= t.amount
                    if (t.envelopeId == POOL && otherCurrency(t.currency) == currency) total += t.toAmount
                }
            }
        }
        return total
    }

    /** إجمالي ما تملكه بعملة: الظروف + غير الموزّع. */
    fun totalHeld(envs: List<EnvelopeEntity>, txs: List<TransactionEntity>, currency: String): Double =
        envs.filter { it.currency == currency }.sumOf { walletBalance(it, txs) } + poolBalance(txs, currency)

    /** فرق التصريف عن سعر النشرة بعملة المبلغ المستلم (موجب = ربحت). */
    fun exchangeDiff(t: TransactionEntity): Double {
        if (t.kind != "exchange" || t.marketFx <= 0.0) return 0.0
        val expected = if (t.currency == "USD") t.amount * t.marketFx else t.amount / t.marketFx
        return t.toAmount - expected
    }

    fun envelopeName(envId: String, envs: List<EnvelopeEntity>, currency: String): String =
        if (envId == POOL) "دخل غير موزّع (${if (currency == "USD") "$" else "ل.س"})"
        else envs.firstOrNull { it.id == envId }?.name ?: ""
}