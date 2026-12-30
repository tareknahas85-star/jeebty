package com.jeebty.app.ui

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jeebty.app.data.FxRepository
import com.jeebty.app.icons.JibtiIcons
import com.jeebty.app.theme.BeirutiFont
import com.jeebty.app.theme.IbmPlexFont
import com.jeebty.app.theme.LocalJeebtyPalette
import com.jeebty.app.viewmodel.JeebtyUiState
import com.jeebty.app.viewmodel.LedgerUtils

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
    onSignOut: () -> Unit,
    onOpenFxModal: () -> Unit = {}
) {
    val p = LocalJeebtyPalette.current
    val ctx = LocalContext.current
    val fxSource by FxRepository.source.collectAsState()
    var thresholdStr by remember(state.prefs.alertThreshold) { mutableStateOf(state.prefs.alertThreshold.toString()) }
    var nameStr by remember(state.prefs.name) { mutableStateOf(state.prefs.name) }
    var editingName by remember { mutableStateOf(false) }
    val isGuest = state.prefs.account == "guest"

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 4.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Account & Sync (All-in-One HeroCard)
        item {
            HeroCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(p.teal.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = JibtiIcons.Cloud,
                            contentDescription = null,
                            tint = if (isGuest) p.gold else p.teal,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = if (isGuest) "حسابك ونسختك الاحتياطية" else state.prefs.name.ifBlank { "حساب جيبتي" },
                                fontFamily = BeirutiFont,
                                fontWeight = FontWeight.Bold,
                                fontSize = 21.sp,
                                color = p.heroForeground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (!isGuest) {
                                Icon(
                                    imageVector = JibtiIcons.Pencil,
                                    contentDescription = null,
                                    tint = p.heroForeground.copy(alpha = 0.65f),
                                    modifier = Modifier
                                        .size(14.dp)
                                        .clickable { editingName = !editingName }
                                )
                            }
                        }
                        Text(
                            text = if (isGuest) {
                                state.prefs.syncStatus.ifBlank { "محفوظ على الجهاز" }
                            } else {
                                "${state.prefs.account} · ${state.prefs.syncStatus.ifBlank { "متزامن" }}"
                            },
                            fontFamily = IbmPlexFont,
                            fontSize = 11.sp,
                            color = p.heroForeground.copy(alpha = 0.72f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                if (isGuest) {
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "سجّل دخولك لتتزامن بياناتك بين أجهزتك وتشارك ظرف مع شريكك.",
                        fontFamily = IbmPlexFont,
                        fontSize = 12.sp,
                        color = p.heroForeground.copy(alpha = 0.75f)
                    )
                    Spacer(Modifier.height(12.dp))
                    Button(
                        onClick = onGoogleAccountClick,
                        modifier = Modifier.fillMaxWidth().height(44.dp),
                        shape = RoundedCornerShape(999.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = p.primary, contentColor = p.primaryForeground)
                    ) {
                        Text("تسجيل الدخول / إنشاء حساب", fontFamily = IbmPlexFont, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                    }
                } else {
                    if (editingName) {
                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(modifier = Modifier.weight(1f)) {
                                StyledTextField(
                                    value = nameStr,
                                    onValueChange = {
                                        nameStr = it
                                        onUpdateAccountName(it)
                                    },
                                    hint = "اسمك"
                                )
                            }
                            Surface(
                                onClick = { editingName = false },
                                modifier = Modifier.size(44.dp),
                                shape = CircleShape,
                                color = p.teal.copy(alpha = 0.2f),
                                border = BorderStroke(1.dp, p.teal)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(JibtiIcons.Check, contentDescription = Tr.t("حفظ"), tint = p.teal, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = onSyncNow,
                            modifier = Modifier.weight(1f).height(42.dp),
                            shape = RoundedCornerShape(999.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = p.teal, contentColor = Color.White)
                        ) {
                            Icon(JibtiIcons.RefreshCw, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("مزامنة الآن", fontFamily = IbmPlexFont, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                        }
                        OutlinedButton(
                            onClick = onSignOut,
                            modifier = Modifier.height(42.dp),
                            shape = RoundedCornerShape(999.dp),
                            border = BorderStroke(1.dp, p.burgundy.copy(alpha = 0.7f)),
                            contentPadding = PaddingValues(horizontal = 14.dp)
                        ) {
                            Icon(JibtiIcons.LogOut, contentDescription = null, tint = p.burgundy, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(5.dp))
                            Text("خروج", fontFamily = IbmPlexFont, fontWeight = FontWeight.SemiBold, fontSize = 12.sp, color = p.burgundy)
                        }
                    }
                }
            }
        }

        // 2. Preferences (Theme, Language, Shared Envelope)
        item {
            SettingsGroupHeader("التفضيلات")
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = p.card,
                border = BorderStroke(1.dp, p.border)
            ) {
                Column {
                    SettingsBadgeRow(
                        icon = JibtiIcons.Moon,
                        iconTint = p.goldStrong,
                        title = "الوضع الغامق",
                        trailing = {
                            JeebtySwitch(checked = state.prefs.theme != "light", onCheckedChange = onToggleDarkMode)
                        }
                    )
                    Divider(color = p.border)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 11.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(p.teal.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("ع/E", fontFamily = IbmPlexFont, fontWeight = FontWeight.Bold, fontSize = 11.sp, color = p.teal)
                            }
                            Text("اللغة", fontFamily = IbmPlexFont, fontSize = 14.sp, color = p.foreground)
                        }
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(p.secondary)
                                .border(1.dp, p.border, RoundedCornerShape(999.dp))
                                .padding(2.dp),
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            listOf("ar" to "العربية", "en" to "English").forEach { (code, label) ->
                                val sel = Tr.lang == code
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(if (sel) p.primary else Color.Transparent)
                                        .clickable { Tr.set(ctx, code) }
                                        .padding(horizontal = 11.dp, vertical = 5.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = label,
                                        fontFamily = IbmPlexFont,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 11.sp,
                                        color = if (sel) p.primaryForeground else p.mutedForeground
                                    )
                                }
                            }
                        }
                    }
                    Divider(color = p.border)
                    SettingsBadgeRow(
                        icon = JibtiIcons.Users,
                        iconTint = p.teal,
                        title = "الظرف المشترك",
                        onClick = onNavigateShared,
                        trailing = {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = if (state.prefs.sharedEnabled) "مفعّل" else "اختياري",
                                    fontFamily = IbmPlexFont,
                                    fontSize = 12.sp,
                                    color = if (state.prefs.sharedEnabled) p.teal else p.mutedForeground
                                )
                                Icon(JibtiIcons.ChevronForward, contentDescription = null, tint = p.mutedForeground, modifier = Modifier.size(16.dp))
                            }
                        }
                    )
                }
            }
        }

        // 3. FX Rates & Alerts
        item {
            SettingsGroupHeader("سعر الصرف والتنبيهات")
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = p.card,
                border = BorderStroke(1.dp, p.border)
            ) {
                Column {
                    val mk = state.prefs.fxMarket
                    val of = state.prefs.fxOfficial
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onOpenFxModal)
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(14.dp),
                            color = p.secondary,
                            border = BorderStroke(1.dp, p.border)
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text("سعر السوق · دمشق", fontFamily = IbmPlexFont, fontSize = 11.sp, color = p.mutedForeground)
                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                    Text(
                                        text = if (mk != null && mk > 0) "${LedgerUtils.formatNum(mk)} ل.س" else "—",
                                        fontFamily = BeirutiFont,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 20.sp,
                                        color = p.teal,
                                        maxLines = 1
                                    )
                                }
                                Text(
                                    text = "$fxSource · ${if (mk != null) LedgerUtils.formatTimeAr(state.prefs.fxTimestamp) else "—"}",
                                    fontFamily = IbmPlexFont,
                                    fontSize = 10.sp,
                                    color = p.mutedForeground,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Surface(
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(14.dp),
                            color = p.secondary,
                            border = BorderStroke(1.dp, p.border)
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text("السعر الرسمي", fontFamily = IbmPlexFont, fontSize = 11.sp, color = p.mutedForeground)
                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                    Text(
                                        text = if (of != null && of > 0) "${LedgerUtils.formatNum(of)} ل.س" else "—",
                                        fontFamily = BeirutiFont,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 20.sp,
                                        color = p.goldStrong,
                                        maxLines = 1
                                    )
                                }
                                Text("اضغط للتعديل", fontFamily = IbmPlexFont, fontSize = 10.sp, color = p.primary)
                            }
                        }
                    }

                    Divider(color = p.border)

                    SettingsBadgeRow(
                        icon = JibtiIcons.Bell,
                        iconTint = p.primary,
                        title = "تنبيه تغيّر سعر الدولار",
                        trailing = {
                            JeebtySwitch(checked = state.prefs.rateAlerts, onCheckedChange = onToggleRateAlerts)
                        }
                    )

                    if (state.prefs.rateAlerts) {
                        Divider(color = p.border)
                        Column(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.Bottom
                            ) {
                                Box(modifier = Modifier.weight(1f)) {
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
                                OutlinedButton(
                                    onClick = onRequestNotifications,
                                    modifier = Modifier.height(47.dp),
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, p.border)
                                ) {
                                    Text("تفعيل الإشعارات", fontFamily = IbmPlexFont, fontWeight = FontWeight.SemiBold, fontSize = 12.sp, color = p.foreground)
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("تنبيه السعر بيظهر أثناء فتح جيبتي · الأسعار من", fontFamily = IbmPlexFont, fontSize = 11.sp, color = p.mutedForeground)
                                Text(
                                    text = "SYPNow",
                                    fontFamily = IbmPlexFont,
                                    fontSize = 11.sp,
                                    color = p.teal,
                                    textDecoration = TextDecoration.Underline,
                                    modifier = Modifier.clickable {
                                        ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://sypnow.com")))
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }

        // 4. Receipt reading (user's own Gemini key)
        item {
            SettingsGroupHeader("قراءة الفواتير")
            AiKeySettings()
        }

        // 5. Backup (2-Column Bento Tiles)
        item {
            SettingsGroupHeader("النسخ الاحتياطي")
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Surface(
                    onClick = onExportExcel,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(18.dp),
                    color = p.card,
                    border = BorderStroke(1.dp, p.border)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(p.primary.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(JibtiIcons.Download, contentDescription = null, tint = p.primary, modifier = Modifier.size(18.dp))
                        }
                        Text("تصدير Excel", fontFamily = BeirutiFont, fontWeight = FontWeight.Bold, fontSize = 17.sp, color = p.foreground)
                        Text("حفظ نسخة", fontFamily = IbmPlexFont, fontSize = 11.sp, color = p.mutedForeground)
                    }
                }

                Surface(
                    onClick = onPickExcelImport,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(18.dp),
                    color = p.card,
                    border = BorderStroke(1.dp, p.border)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(p.teal.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(JibtiIcons.Upload, contentDescription = null, tint = p.teal, modifier = Modifier.size(18.dp))
                        }
                        Text("استيراد Excel", fontFamily = BeirutiFont, fontWeight = FontWeight.Bold, fontSize = 17.sp, color = p.foreground)
                        Text("استعادة نسخة", fontFamily = IbmPlexFont, fontSize = 11.sp, color = p.mutedForeground)
                    }
                }
            }
        }

        // 6. App Updates & About
        item {
            SettingsExtras(state)
        }
    }
}

@Composable
private fun SettingsGroupHeader(title: String) {
    val p = LocalJeebtyPalette.current
    Text(
        text = title,
        fontFamily = BeirutiFont,
        fontWeight = FontWeight.Bold,
        fontSize = 19.sp,
        color = p.foreground,
        modifier = Modifier.padding(bottom = 6.dp, start = 2.dp)
    )
}

@Composable
private fun SettingsBadgeRow(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    onClick: (() -> Unit)? = null,
    trailing: @Composable () -> Unit
) {
    val p = LocalJeebtyPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(iconTint.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(17.dp))
            }
            Text(title, fontFamily = IbmPlexFont, fontSize = 14.sp, color = p.foreground)
        }
        trailing()
    }
}
