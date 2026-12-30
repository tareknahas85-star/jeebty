package com.jeebty.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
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
import com.jeebty.app.viewmodel.LedgerUtils

@Composable
fun GoogleMark(modifier: Modifier = Modifier.size(18.dp)) {
    Canvas(modifier = modifier) {
        val stroke = Stroke(width = size.minDimension * 0.2f, cap = StrokeCap.Butt)
        val pad = size.minDimension * 0.14f
        val arcSize = Size(size.width - pad * 2, size.height - pad * 2)
        val tl = Offset(pad, pad)
        drawArc(Color(0xFFEA4335), -145f, 105f, false, tl, arcSize, style = stroke)
        drawArc(Color(0xFFFBBC05), 145f, 70f, false, tl, arcSize, style = stroke)
        drawArc(Color(0xFF34A853), 40f, 105f, false, tl, arcSize, style = stroke)
        drawArc(Color(0xFF4285F4), -12f, 52f, false, tl, arcSize, style = stroke)
        drawLine(
            color = Color(0xFF4285F4),
            start = Offset(size.width * 0.52f, size.height * 0.5f),
            end = Offset(size.width * 0.90f, size.height * 0.5f),
            strokeWidth = size.minDimension * 0.2f
        )
    }
}

@Composable
fun SignInAccountModal(
    initialName: String,
    onDismiss: () -> Unit,
    onSubmit: (name: String, email: String, password: String, isSignUp: Boolean) -> Unit
) {
    val p = LocalJeebtyPalette.current
    var name by remember { mutableStateOf(initialName) }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var isSignUp by remember { mutableStateOf(true) }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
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
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 16.dp).imePadding(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(modifier = Modifier.align(Alignment.CenterHorizontally).size(40.dp, 4.dp).clip(CircleShape).background(p.border))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(if (isSignUp) "حساب جيبتي جديد" else "تسجيل الدخول", fontFamily = BeirutiFont, fontWeight = FontWeight.Bold, fontSize = 23.sp, color = p.foreground)
                        }
                        IconButton(onClick = onDismiss, modifier = Modifier.size(34.dp).clip(CircleShape).background(p.secondary)) {
                            Icon(JibtiIcons.Close, contentDescription = Tr.t("إغلاق"), tint = p.foreground, modifier = Modifier.size(18.dp))
                        }
                    }
                    Text("بحسابك بتتزامن بياناتك بين أجهزتك وبتقدر تشارك ظرف مع شريكك.", fontFamily = IbmPlexFont, fontSize = 13.sp, color = p.mutedForeground)
                    if (isSignUp) {
                        FieldContainer("اسمك") {
                            StyledTextField(value = name, onValueChange = { name = it }, hint = "مثال: طارق")
                        }
                    }
                    FieldContainer("البريد الإلكتروني") {
                        StyledTextField(value = email, onValueChange = { email = it }, hint = "name@gmail.com", keyboardType = KeyboardType.Email)
                    }
                    FieldContainer("كلمة السر (6 أحرف على الأقل)") {
                        StyledTextField(value = password, onValueChange = { password = it }, hint = "••••••", password = true)
                    }
                    Button(
                        onClick = { onSubmit(name, email, password, isSignUp) },
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        shape = RoundedCornerShape(999.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = p.primary, contentColor = p.primaryForeground)
                    ) {
                        Text(if (isSignUp) "إنشاء الحساب" else "دخول", fontFamily = IbmPlexFont, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                    }
                    TextButton(onClick = { isSignUp = !isSignUp }, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                        Text(if (isSignUp) "عندي حساب؟ سجّل دخول" else "ما عندي حساب؟ أنشئ حساب", fontFamily = IbmPlexFont, fontSize = 13.sp, color = p.primary)
                    }
                }
            }
        }
    }
}

@Composable
fun FxRateModal(
    currentMarket: Double?,
    currentOfficial: Double?,
    loading: Boolean,
    onDismiss: () -> Unit,
    onRefreshLive: () -> Unit,
    onSaveManual: (marketStr: String, officialStr: String) -> Unit
) {
    val p = LocalJeebtyPalette.current
    var marketStr by remember(currentMarket) { mutableStateOf(currentMarket?.let { LedgerUtils.formatNum(it).replace(",", "") } ?: "") }
    var officialStr by remember(currentOfficial) { mutableStateOf(currentOfficial?.takeIf { it > 0 }?.let { LedgerUtils.formatNum(it).replace(",", "") } ?: "") }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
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
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 16.dp).imePadding(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(modifier = Modifier.align(Alignment.CenterHorizontally).size(40.dp, 4.dp).clip(CircleShape).background(p.border))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("سعر صرف الدولار", fontFamily = BeirutiFont, fontWeight = FontWeight.Bold, fontSize = 23.sp, color = p.foreground)
                        IconButton(onClick = onDismiss, modifier = Modifier.size(34.dp).clip(CircleShape).background(p.secondary)) {
                            Icon(JibtiIcons.Close, contentDescription = Tr.t("إغلاق"), tint = p.foreground, modifier = Modifier.size(18.dp))
                        }
                    }
                    OutlinedButton(
                        onClick = onRefreshLive,
                        enabled = !loading,
                        modifier = Modifier.fillMaxWidth().height(46.dp),
                        shape = RoundedCornerShape(999.dp),
                        border = BorderStroke(1.dp, p.gold)
                    ) {
                        Icon(JibtiIcons.RefreshCw, contentDescription = null, tint = p.primary, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(if (loading) "عم نجيب السعر من SYPNow…" else "تحديث مباشر من SYPNow", fontFamily = IbmPlexFont, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = p.primary)
                    }
                    FieldContainer("سعر السوق · دمشق (ل.س جديدة لكل 1$)") {
                        StyledTextField(value = marketStr, onValueChange = { marketStr = it }, hint = "مثال: 110", keyboardType = KeyboardType.Decimal)
                    }
                    FieldContainer("السعر الرسمي (اختياري)") {
                        StyledTextField(value = officialStr, onValueChange = { officialStr = it }, hint = "مثال: 110", keyboardType = KeyboardType.Decimal)
                    }
                    Button(
                        onClick = { onSaveManual(marketStr, officialStr) },
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        shape = RoundedCornerShape(999.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = p.primary, contentColor = p.primaryForeground)
                    ) {
                        Text("حفظ السعر", fontFamily = IbmPlexFont, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                    }
                }
            }
        }
    }
}

@Composable
fun ScanSourceDialog(
    onDismiss: () -> Unit,
    onTakePhoto: () -> Unit,
    onPickGallery: () -> Unit
) {
    val p = LocalJeebtyPalette.current
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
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
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(modifier = Modifier.align(Alignment.CenterHorizontally).size(40.dp, 4.dp).clip(CircleShape).background(p.border))
                    Text("إضافة صورة فاتورة", fontFamily = BeirutiFont, fontWeight = FontWeight.Bold, fontSize = 22.sp, color = p.foreground)
                    Button(
                        onClick = { onDismiss(); onTakePhoto() },
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        shape = RoundedCornerShape(999.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = p.primary, contentColor = p.primaryForeground)
                    ) {
                        Icon(JibtiIcons.Camera, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("التقاط صورة بالكاميرا", fontFamily = IbmPlexFont, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                    }
                    OutlinedButton(
                        onClick = { onDismiss(); onPickGallery() },
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        shape = RoundedCornerShape(999.dp),
                        border = BorderStroke(1.dp, p.border)
                    ) {
                        Icon(JibtiIcons.Upload, contentDescription = null, tint = p.primary, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("اختيار صورة من المعرض", fontFamily = IbmPlexFont, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, color = p.primary)
                    }
                }
            }
        }
    }
}
