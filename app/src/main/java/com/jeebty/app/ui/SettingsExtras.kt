package com.jeebty.app.ui

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jeebty.app.data.FxRepository
import com.jeebty.app.data.UpdateInfo
import com.jeebty.app.data.Updater
import com.jeebty.app.theme.BeirutiFont
import com.jeebty.app.theme.IbmPlexFont
import com.jeebty.app.theme.LocalJeebtyPalette
import com.jeebty.app.viewmodel.JeebtyUiState
import com.jeebty.app.viewmodel.LedgerUtils
import kotlinx.coroutines.launch

@Composable
private fun SectionTitle(text: String) {
    val p = LocalJeebtyPalette.current
    Text(text, fontFamily = BeirutiFont, fontWeight = FontWeight.Bold, fontSize = 23.sp, color = p.foreground, modifier = Modifier.padding(top = 6.dp))
}

@Composable
private fun InfoRow(label: String, value: String, onClick: (() -> Unit)? = null) {
    val p = LocalJeebtyPalette.current
    Row(
        modifier = Modifier.fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, fontFamily = IbmPlexFont, fontSize = 13.sp, color = p.mutedForeground)
        Text(
            value, fontFamily = IbmPlexFont, fontSize = 13.sp, fontWeight = FontWeight.Medium,
            color = if (onClick != null) p.teal else p.foreground,
            textDecoration = if (onClick != null) TextDecoration.Underline else null
        )
    }
}

@Composable
fun SettingsExtras(state: JeebtyUiState) {
    val p = LocalJeebtyPalette.current
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val source by FxRepository.source.collectAsState()
    val ar = !Tr.isEn

    var checking by remember { mutableStateOf(false) }
    var updateMsg by remember { mutableStateOf("") }
    var info by remember { mutableStateOf<UpdateInfo?>(null) }
    var progress by remember { mutableStateOf(-1) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // ── سعر الصرف
        SectionTitle("سعر الصرف")
        Surface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp), color = p.card, border = BorderStroke(1.dp, p.border)) {
            Column {
                val mk = state.prefs.fxMarket
                InfoRow("سعر السوق · دمشق", if (mk != null && mk > 0) "${LedgerUtils.formatNum(mk)} ل.س" else "—")
                Divider(color = p.border)
                val of = state.prefs.fxOfficial
                InfoRow("الرسمي", if (of != null && of > 0) "${LedgerUtils.formatNum(of)} ل.س" else "—")
                Divider(color = p.border)
                InfoRow("المصدر", source)
                Divider(color = p.border)
                InfoRow("آخر تحديث", if (mk != null) LedgerUtils.formatTimeAr(state.prefs.fxTimestamp) else "—")
            }
        }

        // ── اللغة
        SectionTitle("اللغة")
        Surface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp), color = p.card, border = BorderStroke(1.dp, p.border)) {
            Row(modifier = Modifier.fillMaxWidth().padding(10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("ar" to "العربية", "en" to "English").forEach { (code, label) ->
                    val sel = Tr.lang == code
                    Button(
                        onClick = { Tr.set(ctx, code) },
                        modifier = Modifier.weight(1f).height(44.dp),
                        shape = RoundedCornerShape(999.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (sel) p.primary else p.card,
                            contentColor = if (sel) p.primaryForeground else p.foreground
                        ),
                        border = if (sel) null else BorderStroke(1.dp, p.border)
                    ) { Text(label, fontFamily = IbmPlexFont, fontWeight = FontWeight.SemiBold, fontSize = 14.sp) }
                }
            }
        }

        // ── التحديث
        SectionTitle("التحديث")
        Surface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp), color = p.card, border = BorderStroke(1.dp, p.border)) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    (if (ar) "نسختك الحالية: " else "Current version: ") + Updater.currentVersion(ctx),
                    fontFamily = IbmPlexFont, fontSize = 13.sp, color = p.foreground
                )
                if (updateMsg.isNotBlank()) {
                    Text(updateMsg, fontFamily = IbmPlexFont, fontSize = 12.sp, color = p.mutedForeground)
                }
                val inf = info
                if (inf != null) {
                    Text(
                        (if (ar) "نسخة جديدة متوفرة: " else "New version available: ") + inf.version,
                        fontFamily = IbmPlexFont, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = p.primary
                    )
                    if (inf.notes.isNotBlank()) Text(inf.notes.take(400), fontFamily = IbmPlexFont, fontSize = 12.sp, color = p.mutedForeground)
                    Button(
                        enabled = progress < 0,
                        onClick = {
                            scope.launch {
                                progress = 0
                                try {
                                    val f = Updater.download(ctx, inf) { progress = it }
                                    progress = -1
                                    updateMsg = if (Updater.install(ctx, f)) "" else (if (ar) "فعّل «السماح بالتثبيت من هالتطبيق» ورجّع اضغط تحديث" else "Enable \"Allow from this source\" then tap Update again")
                                } catch (e: Exception) {
                                    progress = -1
                                    updateMsg = (if (ar) "تعذّر التنزيل: " else "Download failed: ") + (e.message ?: "")
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth().height(46.dp),
                        shape = RoundedCornerShape(999.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = p.primary, contentColor = p.primaryForeground)
                    ) {
                        Text(if (progress >= 0) "${if (ar) "عم ينزّل" else "Downloading"} $progress%" else if (ar) "نزّل وثبّت التحديث" else "Download & install", fontFamily = IbmPlexFont, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                    }
                } else {
                    OutlinedButton(
                        enabled = !checking,
                        onClick = {
                            scope.launch {
                                checking = true
                                updateMsg = ""
                                try {
                                    val r = Updater.check(ctx)
                                    info = r
                                    if (r == null) updateMsg = if (ar) "أنت على آخر نسخة" else "You're on the latest version"
                                } catch (e: Exception) {
                                    updateMsg = if (ar) "تعذّر التحقق، تأكد من الإنترنت" else "Couldn't check, check your internet"
                                }
                                checking = false
                            }
                        },
                        modifier = Modifier.fillMaxWidth().height(46.dp),
                        shape = RoundedCornerShape(999.dp),
                        border = BorderStroke(1.dp, p.border)
                    ) {
                        Text(if (checking) (if (ar) "عم نتحقق…" else "Checking…") else if (ar) "تحقق من التحديثات" else "Check for updates", fontFamily = IbmPlexFont, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = p.primary)
                    }
                }
            }
        }

        // ── عن التطبيق
        SectionTitle("عن التطبيق")
        Surface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp), color = p.card, border = BorderStroke(1.dp, p.border)) {
            Column {
                InfoRow("التطبيق", if (ar) "جيبتي · Jeebty" else "Jeebty")
                Divider(color = p.border)
                InfoRow("الإصدار", Updater.currentVersion(ctx))
                Divider(color = p.border)
                InfoRow("الكود المفتوح", "GitHub") { ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(Updater.REPO_URL))) }
                Divider(color = p.border)
                Text(
                    if (ar) "جيبتي: دفتر مصاريف بالليرة والدولار، بظروف، وسعر صرف حي، وبدون إعلانات."
                    else "Jeebty: a lira & dollar expense tracker with envelopes, live exchange rates and no ads.",
                    fontFamily = IbmPlexFont, fontSize = 12.sp, color = p.mutedForeground,
                    modifier = Modifier.padding(16.dp)
                )
            }
        }

        // ── معلوماتي
        SectionTitle("معلوماتي")
        Surface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp), color = p.card, border = BorderStroke(1.dp, p.border)) {
            Column {
                InfoRow("المطوّر", if (ar) "طارق نحاس" else "Tarek Nahas")
                Divider(color = p.border)
                InfoRow("البريد", "tareknahas@live.com") { ctx.startActivity(Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:tareknahas@live.com"))) }
                Divider(color = p.border)
                InfoRow("GitHub", "tareknahas85-star") { ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/tareknahas85-star"))) }
            }
        }
    }
}
