package com.jeebty.app.data

import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import com.jeebty.app.viewmodel.LedgerUtils
import java.io.File

data class MediaAnalysisResult(
    val ok: Boolean,
    val amount: Double? = null,
    val currency: String = "SYP",
    val merchant: String = "",
    val envelope: String = "أكل",
    val date: String = LedgerUtils.todayDateStr(),
    val itemsCount: Int = 1,
    val itemsJson: String = "",
    val error: String = ""
)

object MediaAnalyzer {
    private val amountRegex = Regex("""(?<!\d)(\d{1,7}(?:[.,]\d{1,2})?)(?:\s*(?:\$|USD|دولار|ل\.س|SYP|ليرة))?""")

    fun analyzeReceipt(file: File, originalNameHint: String = ""): MediaAnalysisResult {
        if (!file.exists() || file.length() <= 0L) {
            return MediaAnalysisResult(
                ok = false,
                error = "تعذّر التحليل. الصورة غير مقروءة؛ فيك تعيد المحاولة."
            )
        }
        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, opts)
        if (opts.outWidth <= 0 || opts.outHeight <= 0) {
            return MediaAnalysisResult(
                ok = false,
                error = "تعذّر التحليل. الملف مو صورة صالحة؛ فيك تعيد المحاولة."
            )
        }
        val hintText = originalNameHint.ifBlank { file.nameWithoutExtension }
        val match = amountRegex.find(hintText)
        val parsedAmt = match?.groupValues?.getOrNull(1)?.replace(",", ".")?.toDoubleOrNull()
            ?.takeIf { it > 0.0 && !hintText.startsWith("receipt_") }
        val isUsd = hintText.contains("$") || hintText.contains("USD", ignoreCase = true) || hintText.contains("دولار")
        val merchant = if (originalNameHint.isNotBlank() && !originalNameHint.startsWith("receipt_")) {
            originalNameHint.substringBeforeLast(".").take(32)
        } else {
            "فاتورة مصوّرة (${opts.outWidth}×${opts.outHeight})"
        }
        return MediaAnalysisResult(
            ok = true,
            amount = parsedAmt,
            currency = if (isUsd) "USD" else "SYP",
            merchant = merchant,
            envelope = "أكل",
            date = LedgerUtils.todayDateStr(),
            itemsCount = 1
        )
    }

    fun analyzeVoice(file: File): MediaAnalysisResult {
        if (!file.exists() || file.length() <= 0L) {
            return MediaAnalysisResult(
                ok = false,
                error = "تعذّر التحليل. التسجيل غير موجود؛ فيك تعيد المحاولة."
            )
        }
        val secs = try {
            val mmr = MediaMetadataRetriever()
            mmr.setDataSource(file.absolutePath)
            val durMs = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
            mmr.release()
            ((durMs + 500L) / 1000L).coerceAtLeast(1L)
        } catch (_: Exception) {
            1L
        }
        return MediaAnalysisResult(
            ok = true,
            amount = null,
            currency = "SYP",
            merchant = "تسجيل صوتي ($secs ثانية)",
            envelope = "أكل",
            date = LedgerUtils.todayDateStr(),
            itemsCount = 1
        )
    }
}
