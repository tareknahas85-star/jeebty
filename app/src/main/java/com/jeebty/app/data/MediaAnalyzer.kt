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
    /** بلا Gemini ما منقدر نقرا الصورة: منترك المبلغ فاضي ليدخلو المستخدم، وما منخمّن شي. */
    fun analyzeReceipt(file: File): MediaAnalysisResult {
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
        return MediaAnalysisResult(
            ok = true,
            amount = null,
            currency = "SYP",
            merchant = "فاتورة مصوّرة",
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
