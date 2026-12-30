package com.jeebty.app.ui

import android.graphics.BitmapFactory
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jeebty.app.data.AiConfig
import com.jeebty.app.icons.JibtiIcons
import com.jeebty.app.theme.BeirutiFont
import com.jeebty.app.theme.IbmPlexFont
import com.jeebty.app.theme.LocalJeebtyPalette
import com.jeebty.app.viewmodel.ExpenseSuggestion
import com.jeebty.app.viewmodel.JeebtyUiState
import com.jeebty.app.viewmodel.LedgerUtils

@Composable
fun ScanScreen(
    state: JeebtyUiState,
    onPickImage: () -> Unit,
    onDeleteJob: (String) -> Unit,
    onRetryJob: (String) -> Unit,
    onTogglePlayVoice: (String) -> Unit,
    onReviewJob: (ExpenseSuggestion, String) -> Unit,
    onOpenSignIn: () -> Unit,
    onAddItems: (String) -> Unit = {},
    onOpenAiSettings: () -> Unit = {}
) {
    val p = LocalJeebtyPalette.current
    val ctx = LocalContext.current
    val hasAiKey = remember { AiConfig.hasKey(ctx) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, bottom = 18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(210.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(p.secondary)
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawRoundRect(
                        color = p.gold,
                        cornerRadius = CornerRadius(20.dp.toPx()),
                        style = Stroke(
                            width = 1.5.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(16f, 12f))
                        )
                    )
                }
                Column(
                    modifier = Modifier.fillMaxSize().padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(JibtiIcons.Camera, contentDescription = null, tint = p.primary, modifier = Modifier.size(38.dp))
                    Spacer(Modifier.height(10.dp))
                    Text("صوّر فاتورتك", fontFamily = BeirutiFont, fontWeight = FontWeight.Bold, fontSize = 23.sp, color = p.primary)
                    Spacer(Modifier.height(12.dp))
                    Button(
                        onClick = onPickImage,
                        modifier = Modifier.height(44.dp),
                        shape = RoundedCornerShape(999.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = p.primary, contentColor = p.primaryForeground)
                    ) {
                        Icon(JibtiIcons.Camera, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("التقاط أو اختيار صورة", fontFamily = IbmPlexFont, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                    }
                }
            }
        }
        if (!hasAiKey) {
            item {
                NoticeBox(onClick = onOpenAiSettings) {
                    Text("لقراءة أصناف الفاتورة تلقائياً، حط مفتاح Gemini تبعك من الإعدادات. اضغط هون.", fontFamily = IbmPlexFont, fontSize = 12.sp, color = p.foreground)
                }
            }
        }
        item {
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("الفواتير والتسجيلات", fontFamily = BeirutiFont, fontWeight = FontWeight.Bold, fontSize = 23.sp, color = p.foreground)
                Text("${state.jobs.size}", fontFamily = IbmPlexFont, fontSize = 12.sp, color = p.mutedForeground)
            }
        }

        if (state.jobs.isEmpty()) {
            item {
                Text(
                    text = "ما في فاتورة أو تسجيل بالانتظار.",
                    fontFamily = IbmPlexFont,
                    fontSize = 14.sp,
                    color = p.mutedForeground,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 28.dp)
                )
            }
        } else {
            items(state.jobs.size, key = { state.jobs[it].id }) { idx ->
                val job = state.jobs[idx]
                val isPlaying = state.playingJobId == job.id
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = p.card,
                    border = BorderStroke(1.dp, p.border)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (job.kind == "receipt") {
                                val bmp = remember(job.filePath) { BitmapFactory.decodeFile(job.filePath)?.asImageBitmap() }
                                if (bmp != null) {
                                    Image(
                                        bitmap = bmp,
                                        contentDescription = Tr.t("صورة الفاتورة"),
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.size(64.dp).clip(RoundedCornerShape(12.dp))
                                    )
                                } else {
                                    Box(modifier = Modifier.size(48.dp).clip(CircleShape).background(p.accent), contentAlignment = Alignment.Center) {
                                        Icon(JibtiIcons.Camera, contentDescription = null, tint = p.primary, modifier = Modifier.size(22.dp))
                                    }
                                }
                            } else {
                                Surface(
                                    onClick = { onTogglePlayVoice(job.id) },
                                    modifier = Modifier.size(48.dp),
                                    shape = CircleShape,
                                    color = if (isPlaying) p.burgundy else p.accent
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = if (isPlaying) JibtiIcons.Square else JibtiIcons.Play,
                                            contentDescription = Tr.t(if (isPlaying) "إيقاف" else "تشغيل التسجيل"),
                                            tint = if (isPlaying) p.heroForeground else p.primary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }

                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Icon(
                                        imageVector = if (job.status == "ready") JibtiIcons.Check else JibtiIcons.Clock,
                                        contentDescription = null,
                                        tint = if (job.status == "error") p.burgundy else p.teal,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Text(
                                        text = when (job.status) {
                                            "ready" -> if (job.kind == "receipt" && job.resultAmount == null) "انحفظت الصورة" else "قرأنا " + if (job.kind == "receipt") "الفاتورة" else "التسجيل"
                                            "processing" -> "عم نحلّل…"
                                            "error" -> "تعذّر التحليل"
                                            else -> "بالانتظار"
                                        },
                                        fontFamily = IbmPlexFont,
                                        fontSize = 13.sp,
                                        color = if (job.status == "error") p.burgundy else p.teal
                                    )
                                }
                                if (job.status == "ready") {
                                    if (job.resultAmount != null && job.resultAmount > 0.0) {
                                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                            Text(
                                                text = LedgerUtils.formatMoney(job.resultAmount, job.resultCurrency ?: "SYP"),
                                                fontFamily = BeirutiFont,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 30.sp,
                                                color = p.primary
                                            )
                                        }
                                    }
                                    Text(
                                        text = "${job.resultMerchant.orEmpty()} · ${job.resultItemsCount} أصناف",
                                        fontFamily = IbmPlexFont,
                                        fontSize = 12.sp,
                                        color = p.mutedForeground
                                    )
                                }
                            }

                            IconButton(onClick = { onDeleteJob(job.id) }) {
                                Icon(JibtiIcons.Trash2, contentDescription = Tr.t("حذف الملف"), tint = p.mutedForeground, modifier = Modifier.size(18.dp))
                            }
                        }

                        if (job.status == "ready" && (job.resultAmount == null || job.resultAmount <= 0.0)) {
                            NoticeBox {
                                Text("ما قدرنا نقرأ مبلغ واضح؛ أدخله يدويًا عند المراجعة.", fontFamily = IbmPlexFont, fontSize = 12.sp, color = p.foreground)
                            }
                        }

                        val itemsArr = remember(job.resultItemsJson) {
                            try { org.json.JSONArray(job.resultItemsJson) } catch (_: Exception) { org.json.JSONArray() }
                        }
                        if (job.status == "ready" && itemsArr.length() > 0) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                for (i in 0 until itemsArr.length()) {
                                    val it = itemsArr.getJSONObject(i)
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text("${it.optString("name")} · ${it.optString("category")}", fontFamily = IbmPlexFont, fontSize = 12.sp, color = p.foreground, modifier = Modifier.weight(1f))
                                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                            Text(LedgerUtils.formatMoney(it.optDouble("amount", 0.0), job.resultCurrency ?: "SYP"), fontFamily = IbmPlexFont, fontSize = 12.sp, color = p.mutedForeground)
                                        }
                                    }
                                }
                            }
                            Button(
                                onClick = { onAddItems(job.id) },
                                modifier = Modifier.fillMaxWidth().height(44.dp),
                                shape = RoundedCornerShape(999.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = p.primary, contentColor = p.primaryForeground)
                            ) {
                                Text("أضف الأصناف (${itemsArr.length()})", fontFamily = IbmPlexFont, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                            }
                        }

                        if (job.status == "ready") {
                            Button(
                                onClick = {
                                    onReviewJob(
                                        ExpenseSuggestion(
                                            amount = job.resultAmount,
                                            currency = job.resultCurrency ?: "SYP",
                                            merchant = job.resultMerchant.orEmpty(),
                                            envelope = job.resultEnvelope.orEmpty(),
                                            date = job.resultDate.orEmpty()
                                        ),
                                        job.id
                                    )
                                },
                                modifier = Modifier.fillMaxWidth().height(44.dp),
                                shape = RoundedCornerShape(999.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = p.primary, contentColor = p.primaryForeground)
                            ) {
                                Text("راجع وأضف المصروف", fontFamily = IbmPlexFont, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                            }
                        } else if (job.status == "error") {
                            if (job.error.isNotBlank()) {
                                Text(job.error, fontFamily = IbmPlexFont, fontSize = 12.sp, color = p.burgundy)
                            }
                            OutlinedButton(
                                onClick = { onRetryJob(job.id) },
                                modifier = Modifier.fillMaxWidth().height(42.dp),
                                shape = RoundedCornerShape(999.dp),
                                border = BorderStroke(1.dp, p.border)
                            ) {
                                Icon(JibtiIcons.RefreshCw, contentDescription = null, tint = p.primary, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("إعادة المحاولة", fontFamily = IbmPlexFont, fontWeight = FontWeight.Medium, fontSize = 13.sp, color = p.primary)
                            }
                        }
                    }
                }
            }
        }
    }
}
