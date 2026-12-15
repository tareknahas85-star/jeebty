package com.jeebty.app.ui

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jeebty.app.icons.JibtiIcons
import com.jeebty.app.theme.BeirutiFont
import com.jeebty.app.theme.IbmPlexFont
import com.jeebty.app.theme.LocalJeebtyPalette
import com.jeebty.app.viewmodel.JeebtyUiState

@Composable
fun SettingsScreen(
    state: JeebtyUiState,
    onToggleDarkMode: (Boolean) -> Unit,
    onToggleRateAlerts: (Boolean) -> Unit,
    onThresholdChange: (Double) -> Unit,
    onNavigateShared: () -> Unit,
    onExportExcel: () -> Unit,
    onPickExcelImport: () -> Unit,
    onRequestNotifications: () -> Unit,
    onGoogleAccountClick: () -> Unit,
    onUpdateAccountName: (String) -> Unit,
    onSyncNow: () -> Unit,
    onMergeGuest: () -> Unit,
    onSignOut: () -> Unit
) {
    val p = LocalJeebtyPalette.current
    val ctx = LocalContext.current
    var thresholdStr by remember(state.prefs.alertThreshold) { mutableStateOf(state.prefs.alertThreshold.toString()) }
    var nameStr by remember(state.prefs.name) { mutableStateOf(state.prefs.name) }
    val isGuest = state.prefs.account == "guest"

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, bottom = 18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            HeroCard {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Icon(JibtiIcons.Cloud, contentDescription = null, tint = p.gold, modifier = Modifier.size(26.dp))
                    Column {
                        Text(
                            text = if (isGuest) "حسابك ونسختك الاحتياطية" else state.prefs.name.ifBlank { "حساب جيبتي" },
                            fontFamily = BeirutiFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 22.sp,
                            color = p.heroForeground
                        )
                        Text(
                            text = state.prefs.syncStatus.ifBlank { "محفوظ على الجهاز" },
                            fontFamily = IbmPlexFont,
                            fontSize = 12.sp,
                            color = p.heroForeground.copy(alpha = 0.78f)
                        )
                    }
                }
            }
        }

        item {
            if (isGuest) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("بياناتك محفوظة على جهازك. سجّل دخولك لتتزامن بين أجهزتك وتشارك ظرف مع شريكك (الصوت والكاميرا والتصريف شغالين من دون حساب).", fontFamily = IbmPlexFont, fontSize = 13.sp, color = p.mutedForeground)
                    Button(
                        onClick = onGoogleAccountClick,
                        modifier = Modifier.fillMaxWidth().height(46.dp),
                        shape = RoundedCornerShape(999.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = p.primary, contentColor = p.primaryForeground)
                    ) {
                        Text("تسجيل الدخول / إنشاء حساب", fontFamily = IbmPlexFont, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    FieldContainer("اسمك") {
                        StyledTextField(
                            value = nameStr,
                            onValueChange = {
                                nameStr = it
                                onUpdateAccountName(it)
                            },
                            hint = "اسمك"
                        )
                    }
                    OutlinedButton(
                        onClick = onSyncNow,
                        modifier = Modifier.fillMaxWidth().height(46.dp),
                        shape = RoundedCornerShape(999.dp),
                        border = BorderStroke(1.dp, p.border)
                    ) {
                        Icon(JibtiIcons.Cloud, contentDescription = null, tint = p.primary, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("مزامنة الآن", fontFamily = IbmPlexFont, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = p.primary)
                    }
                }
            }
        }

        item {
            Text("على كيفك", fontFamily = BeirutiFont, fontWeight = FontWeight.Bold, fontSize = 23.sp, color = p.foreground, modifier = Modifier.padding(top = 6.dp))
        }

        item {
            Surface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp), color = p.card, border = BorderStroke(1.dp, p.border)) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Icon(JibtiIcons.Moon, contentDescription = null, tint = p.goldStrong, modifier = Modifier.size(19.dp))
                            Text("الوضع الغامق", fontFamily = IbmPlexFont, fontSize = 14.sp, color = p.foreground)
                        }
                        JeebtySwitch(checked = state.prefs.theme != "light", onCheckedChange = onToggleDarkMode)
                    }
                    Divider(color = p.border)
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Icon(JibtiIcons.Bell, contentDescription = null, tint = p.goldStrong, modifier = Modifier.size(19.dp))
                            Text("تنبيه تغيّر سعر الدولار", fontFamily = IbmPlexFont, fontSize = 14.sp, color = p.foreground)
                        }
                        JeebtySwitch(checked = state.prefs.rateAlerts, onCheckedChange = onToggleRateAlerts)
                    }
                    if (state.prefs.rateAlerts) {
                        Divider(color = p.border)
                        Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                            FieldContainer("نسبة التغيّر للتنبيه (%)") {
                                StyledTextField(
                                    value = thresholdStr,
                                    onValueChange = {
                                        thresholdStr = it
                                        it.toDoubleOrNull()?.takeIf { v -> v > 0 }?.let(onThresholdChange)
                                    },
                                    keyboardType = KeyboardType.Decimal
                                )
                            }
                        }
                    }
                    Divider(color = p.border)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onNavigateShared)
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Icon(JibtiIcons.Users, contentDescription = null, tint = p.goldStrong, modifier = Modifier.size(19.dp))
                            Text("الظرف المشترك", fontFamily = IbmPlexFont, fontSize = 14.sp, color = p.foreground)
                        }
                        Icon(JibtiIcons.ChevronLeft, contentDescription = null, tint = p.mutedForeground, modifier = Modifier.size(17.dp))
                    }
                }
            }
        }
        item { SettingsExtras(state) }

        item {
            Text("نسخة احتياطية", fontFamily = BeirutiFont, fontWeight = FontWeight.Bold, fontSize = 23.sp, color = p.foreground, modifier = Modifier.padding(top = 6.dp))
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = onExportExcel,
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    shape = RoundedCornerShape(999.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = p.primary, contentColor = p.primaryForeground)
                ) {
                    Icon(JibtiIcons.Download, contentDescription = null, tint = p.gold, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("تصدير Excel", fontFamily = IbmPlexFont, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                }
                OutlinedButton(
                    onClick = onPickExcelImport,
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    shape = RoundedCornerShape(999.dp),
                    border = BorderStroke(1.dp, p.border)
                ) {
                    Icon(JibtiIcons.Upload, contentDescription = null, tint = p.primary, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("استيراد نسخة Excel", fontFamily = IbmPlexFont, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, color = p.primary)
                }
            }
        }

        item {
            Text("التنبيهات والأسعار", fontFamily = BeirutiFont, fontWeight = FontWeight.Bold, fontSize = 23.sp, color = p.foreground, modifier = Modifier.padding(top = 6.dp))
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = onRequestNotifications,
                    modifier = Modifier.fillMaxWidth().height(46.dp),
                    shape = RoundedCornerShape(999.dp),
                    border = BorderStroke(1.dp, p.border)
                ) {
                    Text("السماح بالتنبيهات", fontFamily = IbmPlexFont, fontWeight = FontWeight.Medium, fontSize = 14.sp, color = p.foreground)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("تنبيه السعر بيظهر أثناء فتح جيبتي. الأسعار من", fontFamily = IbmPlexFont, fontSize = 12.sp, color = p.mutedForeground)
                    Text(
                        text = "SYPNow",
                        fontFamily = IbmPlexFont,
                        fontSize = 12.sp,
                        color = p.teal,
                        textDecoration = TextDecoration.Underline,
                        modifier = Modifier.clickable {
                            ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://sypnow.com")))
                        }
                    )
                }
                if (!isGuest) {
                    Spacer(Modifier.height(4.dp))
                    OutlinedButton(
                        onClick = onSignOut,
                        modifier = Modifier.fillMaxWidth().height(46.dp),
                        shape = RoundedCornerShape(999.dp),
                        border = BorderStroke(1.dp, p.burgundy)
                    ) {
                        Icon(JibtiIcons.LogOut, contentDescription = null, tint = p.burgundy, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("تسجيل الخروج", fontFamily = IbmPlexFont, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = p.burgundy)
                    }
                }
            }
        }
    }
}
