package com.jeebty.app.ui

import android.content.Context
import androidx.compose.foundation.text.ClickableText
import androidx.compose.material3.LocalTextStyle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import java.util.Locale

/** طبقة ترجمة بسيطة: الواجهة مكتوبة بالعربي، وبالإنكليزي منبدّل النص وقت العرض. */
object Tr {
    var lang by mutableStateOf("ar")
        private set

    val isEn: Boolean get() = lang == "en"

    fun init(ctx: Context) {
        lang = ctx.getSharedPreferences("jeebty_ui", Context.MODE_PRIVATE).getString("lang", "ar") ?: "ar"
    }

    fun set(ctx: Context, l: String) {
        lang = l
        ctx.getSharedPreferences("jeebty_ui", Context.MODE_PRIVATE).edit().putString("lang", l).apply()
    }

    fun t(s: String): String = if (isEn) TrDict.toEnglish(s) else s

    /** لنص كتبه المستخدم: منترجم بس إذا كان كله اسم جاهز (متل «أكل»)، وما منلعب بكلماته. */
    fun user(s: String): String = if (isEn) TrDict.exact[s] ?: s else s

    /** لغة التواريخ والأوقات حسب لغة الواجهة. */
    val locale: Locale get() = if (isEn) Locale.ENGLISH else Locale("ar", "SY")
}

/** يغطي Text الخاصة بـ material3 داخل حزمة ui: نفس التوقيع لكن مع ترجمة. */
@Composable
fun Text(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    fontSize: TextUnit = TextUnit.Unspecified,
    fontStyle: FontStyle? = null,
    fontWeight: FontWeight? = null,
    fontFamily: FontFamily? = null,
    letterSpacing: TextUnit = TextUnit.Unspecified,
    textDecoration: TextDecoration? = null,
    textAlign: TextAlign? = null,
    lineHeight: TextUnit = TextUnit.Unspecified,
    overflow: TextOverflow = TextOverflow.Clip,
    softWrap: Boolean = true,
    maxLines: Int = Int.MAX_VALUE,
    minLines: Int = 1,
    onTextLayout: (TextLayoutResult) -> Unit = {},
    style: TextStyle = LocalTextStyle.current,
    userText: Boolean = false
) {
    androidx.compose.material3.Text(
        text = if (userText) Tr.user(text) else Tr.t(text), modifier = modifier, color = color, fontSize = fontSize,
        fontStyle = fontStyle, fontWeight = fontWeight, fontFamily = fontFamily,
        letterSpacing = letterSpacing, textDecoration = textDecoration, textAlign = textAlign,
        lineHeight = lineHeight, overflow = overflow, softWrap = softWrap, maxLines = maxLines,
        minLines = minLines, onTextLayout = onTextLayout, style = style
    )
}
