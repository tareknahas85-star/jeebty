package com.jeebty.app.ui

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jeebty.app.data.AiConfig
import com.jeebty.app.theme.IbmPlexFont
import com.jeebty.app.theme.LocalJeebtyPalette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** إدخال مفتاح Gemini الخاص بالمستخدم. المفتاح المحفوظ ما بينعرض من جديد. */
@Composable
fun AiKeySettings() {
    val p = LocalJeebtyPalette.current
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val ar = !Tr.isEn

    var saved by remember { mutableStateOf(AiConfig.hasKey(ctx)) }
    var input by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var msg by remember { mutableStateOf("") }
    var isError by remember { mutableStateOf(false) }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = p.card,
        border = BorderStroke(1.dp, p.border)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = if (saved) (if (ar) "مفتاح Gemini محفوظ على جهازك" else "Gemini key saved on this device")
                else (if (ar) "حط مفتاح Gemini تبعك" else "Add your own Gemini key"),
                fontFamily = IbmPlexFont, fontWeight = FontWeight.SemiBold, fontSize = 14.sp,
                color = if (saved) p.teal else p.foreground
            )
            Text(
                text = if (ar) "لقراءة أصناف الفاتورة من الصورة. المفتاح بيضل على جهازك، وصورة الفاتورة بتنبعت لـ Google لتنقرا."
                else "Used to read receipt items from a photo. The key stays on your device; the receipt photo is sent to Google to be read.",
                fontFamily = IbmPlexFont, fontSize = 12.sp, color = p.mutedForeground
            )

            if (saved) {
                OutlinedButton(
                    onClick = {
                        AiConfig.clearKey(ctx)
                        saved = false
                        isError = false
                        msg = if (ar) "انحذف المفتاح" else "Key removed"
                    },
                    modifier = Modifier.fillMaxWidth().height(42.dp),
                    shape = RoundedCornerShape(999.dp),
                    border = BorderStroke(1.dp, p.burgundy.copy(alpha = 0.7f))
                ) {
                    Text(if (ar) "احذف المفتاح" else "Remove key", fontFamily = IbmPlexFont, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = p.burgundy)
                }
            } else {
                StyledTextField(
                    value = input,
                    onValueChange = { input = it; msg = "" },
                    hint = if (ar) "الصق المفتاح هون" else "Paste the key here",
                    password = true
                )
                Button(
                    enabled = !busy && input.isNotBlank(),
                    onClick = {
                        scope.launch {
                            busy = true
                            msg = ""
                            val k = input.trim()
                            val res = withContext(Dispatchers.IO) { AiConfig.check(k) }
                            isError = res != AiConfig.KeyCheck.VALID
                            msg = when (res) {
                                AiConfig.KeyCheck.VALID -> {
                                    AiConfig.setKey(ctx, k)
                                    saved = true
                                    input = ""
                                    if (ar) "المفتاح شغّال وانحفظ" else "Key works and is saved"
                                }
                                AiConfig.KeyCheck.INVALID -> if (ar) "المفتاح غلط أو موقوف، تأكد منو" else "This key is wrong or disabled, check it"
                                AiConfig.KeyCheck.OFFLINE -> if (ar) "ما قدرنا نفحص المفتاح، جرّب بعد شوي" else "Couldn't check the key, try again later"
                            }
                            busy = false
                        }
                    },
                    modifier = Modifier.fillMaxWidth().height(44.dp),
                    shape = RoundedCornerShape(999.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = p.primary, contentColor = p.primaryForeground)
                ) {
                    Text(
                        text = if (busy) (if (ar) "عم نفحص…" else "Checking…") else (if (ar) "افحص واحفظ" else "Check & save"),
                        fontFamily = IbmPlexFont, fontWeight = FontWeight.SemiBold, fontSize = 13.sp
                    )
                }
                Text(
                    text = if (ar) "جيب مفتاح مجاني من Google AI Studio" else "Get a free key from Google AI Studio",
                    fontFamily = IbmPlexFont, fontSize = 12.sp, color = p.teal,
                    textDecoration = TextDecoration.Underline,
                    modifier = Modifier.clickable {
                        try { ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(AiConfig.GET_KEY_URL))) } catch (_: Exception) {}
                    }
                )
            }

            if (msg.isNotBlank()) {
                Text(msg, fontFamily = IbmPlexFont, fontSize = 12.sp, color = if (isError) p.burgundy else p.teal)
            }
        }
    }
}
