package com.jeebty.app.ui

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jeebty.app.R
import com.jeebty.app.data.UpdateInfo
import com.jeebty.app.data.Updater
import com.jeebty.app.icons.JibtiIcons
import com.jeebty.app.theme.BeirutiFont
import com.jeebty.app.theme.IbmPlexFont
import com.jeebty.app.theme.LocalJeebtyPalette
import com.jeebty.app.viewmodel.JeebtyUiState
import kotlinx.coroutines.launch

@Composable
fun SettingsExtras(state: JeebtyUiState) {
    val p = LocalJeebtyPalette.current
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val ar = !Tr.isEn
    val curVer = remember { Updater.currentVersion(ctx) }

    var checking by remember { mutableStateOf(false) }
    var updateMsg by remember { mutableStateOf("") }
    var info by remember { mutableStateOf<UpdateInfo?>(null) }
    var progress by remember { mutableStateOf(-1) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            text = "التطبيق والتحديث",
            fontFamily = BeirutiFont,
            fontWeight = FontWeight.Bold,
            fontSize = 19.sp,
            color = p.foreground,
            modifier = Modifier.padding(start = 2.dp)
        )

        // Update Card
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = p.card,
            border = BorderStroke(1.dp, p.border)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(p.primary.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(JibtiIcons.RefreshCw, contentDescription = null, tint = p.primary, modifier = Modifier.size(16.dp))
                        }
                        Column {
                            Text("تحديث التطبيق", fontFamily = IbmPlexFont, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = p.foreground)
                            Text("الإصدار $curVer", fontFamily = IbmPlexFont, fontSize = 11.sp, color = p.mutedForeground)
                        }
                    }

                    if (info == null) {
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
                                    } catch (_: Exception) {
                                        updateMsg = if (ar) "تعذّر التحقق، تأكد من الإنترنت" else "Couldn't check, check your internet"
                                    }
                                    checking = false
                                }
                            },
                            shape = RoundedCornerShape(999.dp),
                            border = BorderStroke(1.dp, p.border),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                            modifier = Modifier.height(34.dp)
                        ) {
                            Text(
                                text = if (checking) (if (ar) "…" else "…") else "تحقق",
                                fontFamily = IbmPlexFont,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 12.sp,
                                color = p.primary
                            )
                        }
                    }
                }

                if (updateMsg.isNotBlank()) {
                    Text(updateMsg, fontFamily = IbmPlexFont, fontSize = 12.sp, color = p.mutedForeground)
                }

                val inf = info
                if (inf != null) {
                    Divider(color = p.border)
                    Text(
                        text = (if (ar) "نسخة جديدة متوفرة: " else "New version available: ") + inf.version,
                        fontFamily = IbmPlexFont,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp,
                        color = p.teal
                    )
                    if (inf.notes.isNotBlank()) {
                        Text(inf.notes.take(360), fontFamily = IbmPlexFont, fontSize = 12.sp, color = p.mutedForeground)
                    }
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
                        modifier = Modifier.fillMaxWidth().height(44.dp),
                        shape = RoundedCornerShape(999.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = p.primary, contentColor = p.primaryForeground)
                    ) {
                        Text(
                            text = if (progress >= 0) "${if (ar) "عم ينزّل" else "Downloading"} $progress%" else if (ar) "نزّل وثبّت التحديث" else "Download & install",
                            fontFamily = IbmPlexFont,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp
                        )
                    }
                }
            }
        }

        // Unified About & Developer Footer Card
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = p.card,
            border = BorderStroke(1.dp, p.border)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Image(
                        painter = painterResource(R.drawable.jeebty_logo_mark),
                        contentDescription = Tr.t("جيبتي"),
                        modifier = Modifier.size(38.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(if (ar) "جيبتي · Jeebty" else "Jeebty", fontFamily = BeirutiFont, fontWeight = FontWeight.Bold, fontSize = 18.sp, color = p.foreground)
                        Text("v$curVer · ${if (ar) "تطوير: طارق نحاس" else "Built by Tarek Nahas"}", fontFamily = IbmPlexFont, fontSize = 11.sp, color = p.mutedForeground)
                    }
                }

                Text(
                    text = if (ar) "دفتر مصاريف بالليرة والدولار، بظروف، وسعر صرف حي، وبدون إعلانات."
                    else "A lira & dollar expense tracker with envelopes, live exchange rates and no ads.",
                    fontFamily = IbmPlexFont,
                    fontSize = 12.sp,
                    color = p.mutedForeground
                )

                Divider(color = p.border)

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { ctx.startActivity(Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:tareknahas@live.com"))) },
                        modifier = Modifier.weight(1f).height(38.dp),
                        shape = RoundedCornerShape(999.dp),
                        border = BorderStroke(1.dp, p.border),
                        contentPadding = PaddingValues(horizontal = 10.dp)
                    ) {
                        Icon(JibtiIcons.Mail, contentDescription = null, tint = p.teal, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("البريد", fontFamily = IbmPlexFont, fontSize = 12.sp, color = p.foreground)
                    }
                    OutlinedButton(
                        onClick = { ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(Updater.REPO_URL))) },
                        modifier = Modifier.weight(1f).height(38.dp),
                        shape = RoundedCornerShape(999.dp),
                        border = BorderStroke(1.dp, p.border),
                        contentPadding = PaddingValues(horizontal = 10.dp)
                    ) {
                        Icon(JibtiIcons.Cloud, contentDescription = null, tint = p.goldStrong, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("GitHub", fontFamily = IbmPlexFont, fontSize = 12.sp, color = p.foreground)
                    }
                }
            }
        }
    }
}
