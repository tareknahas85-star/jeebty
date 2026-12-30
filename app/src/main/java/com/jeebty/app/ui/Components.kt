package com.jeebty.app.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.jeebty.app.R
import com.jeebty.app.icons.JibtiIcons
import com.jeebty.app.theme.BeirutiFont
import com.jeebty.app.theme.IbmPlexFont
import com.jeebty.app.theme.LocalJeebtyPalette
import com.jeebty.app.viewmodel.LedgerUtils
import com.jeebty.app.viewmodel.ModalKind

@Composable
fun JeebtySwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val p = LocalJeebtyPalette.current
    val trackColor by animateColorAsState(if (checked) p.primary else p.border, label = "swTrack")
    val thumbOffset by animateDpAsState(if (checked) 16.dp else 3.dp, label = "swThumb")
    Box(
        modifier = modifier
            .size(width = 39.dp, height = 24.dp)
            .clip(CircleShape)
            .background(trackColor)
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 4.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .offset(x = thumbOffset)
                .size(16.dp)
                .clip(CircleShape)
                .background(p.card)
        )
    }
}

@Composable
fun FieldContainer(label: String, content: @Composable () -> Unit) {
    val p = LocalJeebtyPalette.current
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Text(
            text = label,
            fontFamily = IbmPlexFont,
            fontSize = 12.sp,
            color = p.mutedForeground
        )
        content()
    }
}

@Composable
fun StyledTextField(
    value: String,
    onValueChange: (String) -> Unit,
    hint: String = "",
    keyboardType: KeyboardType = KeyboardType.Text,
    modifier: Modifier = Modifier,
    password: Boolean = false
) {
    val p = LocalJeebtyPalette.current
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(47.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(p.secondary)
            .border(1.dp, p.border, RoundedCornerShape(12.dp))
            .padding(horizontal = 12.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        if (value.isEmpty() && hint.isNotEmpty()) {
            Text(
                text = hint,
                fontFamily = IbmPlexFont,
                fontSize = 15.sp,
                color = p.mutedForeground
            )
        }
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = if (password) KeyboardType.Password else keyboardType),
            visualTransformation = if (password) androidx.compose.ui.text.input.PasswordVisualTransformation() else androidx.compose.ui.text.input.VisualTransformation.None,
            textStyle = TextStyle(
                fontFamily = IbmPlexFont,
                fontSize = 15.sp,
                color = p.foreground
            ),
            cursorBrush = SolidColor(p.primary),
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
fun <T> StyledDropdown(
    selected: T,
    options: List<Pair<T, String>>,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier
) {
    val p = LocalJeebtyPalette.current
    var expanded by remember { mutableStateOf(false) }
    val label = options.firstOrNull { it.first == selected }?.second ?: ""
    Box(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(47.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(p.secondary)
                .border(1.dp, p.border, RoundedCornerShape(12.dp))
                .clickable { expanded = true }
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = label,
                fontFamily = IbmPlexFont,
                fontSize = 15.sp,
                color = p.foreground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Icon(
                imageVector = JibtiIcons.ChevronForward,
                contentDescription = null,
                tint = p.mutedForeground,
                modifier = Modifier.size(16.dp)
            )
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier.background(p.card)
        ) {
            options.forEach { (value, text) ->
                DropdownMenuItem(
                    text = {
                        Text(
                            text = text,
                            fontFamily = IbmPlexFont,
                            fontSize = 14.sp,
                            color = p.foreground
                        )
                    },
                    onClick = {
                        onSelect(value)
                        expanded = false
                    }
                )
            }
        }
    }
}

@Composable
fun NoticeBox(
    isTeal: Boolean = false,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit
) {
    val p = LocalJeebtyPalette.current
    val bg = if (isTeal) p.accent else p.secondary
    val stroke = if (isTeal) p.teal else p.gold
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        shape = RoundedCornerShape(14.dp),
        color = bg,
        border = BorderStroke(1.dp, stroke)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            content = content
        )
    }
}

@Composable
fun CurrencyTogglePill(
    currency: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    onDarkSurface: Boolean = false
) {
    val p = LocalJeebtyPalette.current
    val bg = if (onDarkSurface) Color.White.copy(alpha = 0.08f) else p.secondary
    val stroke = if (onDarkSurface) Color.White.copy(alpha = 0.16f) else p.border
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Row(
            modifier = modifier
                .clip(RoundedCornerShape(999.dp))
                .background(bg)
                .border(1.dp, stroke, RoundedCornerShape(999.dp))
                .padding(if (compact) 2.dp else 3.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            listOf("SYP" to "ل.س", "USD" to "$").forEach { (code, label) ->
                val selected = currency == code
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(if (selected) p.primary else Color.Transparent)
                        .clickable { onSelect(code) }
                        .padding(
                            horizontal = if (compact) 8.dp else 12.dp,
                            vertical = if (compact) 4.dp else 5.dp
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        fontFamily = IbmPlexFont,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = if (compact) 11.sp else 12.sp,
                        color = when {
                            selected -> p.primaryForeground
                            onDarkSurface -> Color.White.copy(alpha = 0.78f)
                            else -> p.mutedForeground
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun BentoProgressRing(
    fraction: Float,
    color: Color,
    trackColor: Color,
    label: String,
    size: Dp = 54.dp,
    strokeWidth: Dp = 5.dp,
    modifier: Modifier = Modifier
) {
    val clamped = fraction.coerceIn(0f, 1f)
    Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = strokeWidth.toPx()
            val inset = strokePx / 2f
            val arcSize = Size(this.size.width - strokePx, this.size.height - strokePx)
            drawArc(
                color = trackColor,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
            if (clamped > 0.01f) {
                drawArc(
                    color = color,
                    startAngle = -90f,
                    sweepAngle = 360f * clamped,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                )
            }
        }
        Text(
            text = label,
            fontFamily = IbmPlexFont,
            fontWeight = FontWeight.SemiBold,
            fontSize = 11.sp,
            color = color
        )
    }
}

@Composable
fun MiniSparkline(
    values: List<Double>,
    color: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val pts = if (values.size >= 2) values else listOf(0.2, 0.5, 0.35, 0.8, 0.65)
        val minV = pts.minOrNull() ?: 0.0
        val maxV = (pts.maxOrNull() ?: 1.0).let { if (it <= minV) minV + 1.0 else it }
        val w = size.width
        val h = size.height
        val padY = h * 0.14f
        val usableH = (h - padY * 2f).coerceAtLeast(1f)
        val stepX = w / (pts.size - 1).coerceAtLeast(1)

        val linePath = Path()
        val fillPath = Path()
        pts.forEachIndexed { idx, v ->
            val x = idx * stepX
            val norm = ((v - minV) / (maxV - minV)).toFloat().coerceIn(0f, 1f)
            val y = h - padY - norm * usableH
            if (idx == 0) {
                linePath.moveTo(x, y)
                fillPath.moveTo(x, h)
                fillPath.lineTo(x, y)
            } else {
                linePath.lineTo(x, y)
                fillPath.lineTo(x, y)
            }
        }
        fillPath.lineTo(w, h)
        fillPath.close()

        drawPath(
            path = fillPath,
            brush = Brush.verticalGradient(listOf(color.copy(alpha = 0.28f), color.copy(alpha = 0f)))
        )
        drawPath(
            path = linePath,
            color = color,
            style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}

@Composable
fun HeroCard(
    modifier: Modifier = Modifier,
    bgColor: Color = LocalJeebtyPalette.current.hero,
    accentBorder: Color = LocalJeebtyPalette.current.glow,
    content: @Composable ColumnScope.() -> Unit
) {
    val p = LocalJeebtyPalette.current
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = bgColor,
        border = BorderStroke(
            1.2.dp,
            Brush.verticalGradient(listOf(accentBorder.copy(alpha = 0.72f), p.border))
        ),
        shadowElevation = 4.dp
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(accentBorder.copy(alpha = 0.14f), Color.Transparent)
                    )
                )
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 18.dp),
                content = content
            )
        }
    }
}

@Composable
fun JeebtyHeader(
    title: String,
    subtitle: String,
    isHome: Boolean,
    fxMarket: Double?,
    fxLoading: Boolean,
    displayCurrency: String,
    isSettings: Boolean,
    onBrandClick: () -> Unit,
    onFxClick: () -> Unit,
    onCurrencyChange: (String) -> Unit,
    onSettingsClick: () -> Unit
) {
    val p = LocalJeebtyPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 14.dp, bottom = 10.dp, start = 18.dp, end = 18.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (isHome) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = onBrandClick)
                    .padding(vertical = 2.dp, horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Image(
                    painter = painterResource(R.drawable.jeebty_logo_mark),
                    contentDescription = Tr.t("جيبتي"),
                    modifier = Modifier.size(34.dp)
                )
                Text(
                    text = "جيبتي",
                    fontFamily = BeirutiFont,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 25.sp,
                    color = p.foreground
                )
            }
        } else {
            Column(modifier = Modifier.weight(1f, fill = false)) {
                Text(
                    text = title,
                    fontFamily = BeirutiFont,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 24.sp,
                    lineHeight = 28.sp,
                    color = p.foreground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    fontFamily = IbmPlexFont,
                    fontSize = 11.sp,
                    color = p.mutedForeground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Surface(
                onClick = onFxClick,
                shape = RoundedCornerShape(999.dp),
                color = p.card,
                border = BorderStroke(1.dp, p.border)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(if (fxMarket != null) p.teal else p.gold)
                    )
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Text(
                            text = when {
                                fxMarket != null -> "1$=${LedgerUtils.formatNum(fxMarket)}"
                                fxLoading -> "…"
                                else -> "سعر الصرف"
                            },
                            fontFamily = IbmPlexFont,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 11.sp,
                            color = p.foreground,
                            maxLines = 1
                        )
                    }
                }
            }

            CurrencyTogglePill(
                currency = displayCurrency,
                onSelect = onCurrencyChange,
                compact = true
            )

            Surface(
                onClick = onSettingsClick,
                modifier = Modifier.size(34.dp),
                shape = CircleShape,
                color = if (isSettings) p.primary.copy(alpha = 0.16f) else p.card,
                border = BorderStroke(1.dp, if (isSettings) p.primary else p.border)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = JibtiIcons.Settings,
                        contentDescription = Tr.t("الإعدادات"),
                        tint = if (isSettings) p.primary else p.mutedForeground,
                        modifier = Modifier.size(17.dp)
                    )
                }
            }
        }
    }
}

data class NavTabItem(val route: String, val label: String, val icon: ImageVector)

@Composable
fun JeebtyBottomDock(
    currentRoute: String,
    isRecording: Boolean,
    onFabClick: () -> Unit,
    onNavigate: (String) -> Unit
) {
    val p = LocalJeebtyPalette.current
    val rightTabs = remember {
        listOf(
            NavTabItem("home", "الرئيسية", JibtiIcons.House),
            NavTabItem("report", "التقرير", JibtiIcons.ChartCombined)
        )
    }
    val leftTabs = remember {
        listOf(
            NavTabItem("income", "الدخل", JibtiIcons.Wallet),
            NavTabItem("debts", "الديون", JibtiIcons.BookOpen)
        )
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .padding(top = 14.dp),
            color = p.card,
            border = BorderStroke(1.dp, p.border)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(62.dp)
                    .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                rightTabs.forEach { tab ->
                    BottomNavItem(tab = tab, active = currentRoute == tab.route, onClick = { onNavigate(tab.route) })
                }
                Spacer(modifier = Modifier.width(68.dp))
                leftTabs.forEach { tab ->
                    BottomNavItem(tab = tab, active = currentRoute == tab.route, onClick = { onNavigate(tab.route) })
                }
            }
        }

        Surface(
            onClick = onFabClick,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .size(56.dp),
            shape = CircleShape,
            color = if (isRecording) p.burgundy else p.primary,
            shadowElevation = 8.dp,
            border = BorderStroke(3.dp, p.background)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = if (isRecording) JibtiIcons.Square else JibtiIcons.Plus,
                    contentDescription = Tr.t(if (isRecording) "إيقاف التسجيل" else "إضافة سريعة"),
                    tint = Color.White,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
    }
}

@Composable
private fun RowScope.BottomNavItem(
    tab: NavTabItem,
    active: Boolean,
    onClick: () -> Unit
) {
    val p = LocalJeebtyPalette.current
    Column(
        modifier = Modifier
            .weight(1f)
            .fillMaxHeight()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = tab.icon,
            contentDescription = Tr.t(tab.label),
            tint = if (active) p.primary else p.mutedForeground,
            modifier = Modifier.size(20.dp)
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = tab.label,
            fontFamily = IbmPlexFont,
            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
            fontSize = 11.sp,
            color = if (active) p.primary else p.mutedForeground,
            maxLines = 1
        )
    }
}

@Composable
fun QuickAddSheet(
    currentRoute: String,
    onDismiss: () -> Unit,
    onOpenModal: (ModalKind) -> Unit,
    onScanClick: () -> Unit,
    onMicClick: () -> Unit
) {
    val p = LocalJeebtyPalette.current
    val (primaryKind, primaryLabel) = when (currentRoute) {
        "income" -> ModalKind.INCOME to "دخل جديد"
        "debts" -> ModalKind.DEBT to "دين جديد"
        else -> ModalKind.EXPENSE to "مصروف جديد"
    }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.55f))
                .clickable(onClick = onDismiss),
            contentAlignment = Alignment.BottomCenter
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 520.dp)
                    .clickable(enabled = false) {},
                shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp),
                color = p.card,
                border = BorderStroke(1.dp, p.border)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 16.dp)
                        .navigationBarsPadding(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .size(width = 40.dp, height = 4.dp)
                            .clip(CircleShape)
                            .background(p.border)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("إضافة سريعة", fontFamily = BeirutiFont, fontWeight = FontWeight.Bold, fontSize = 22.sp, color = p.foreground)
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.size(34.dp).clip(CircleShape).background(p.secondary)
                        ) {
                            Icon(JibtiIcons.Close, contentDescription = Tr.t("إغلاق"), tint = p.foreground, modifier = Modifier.size(18.dp))
                        }
                    }

                    Button(
                        onClick = { onDismiss(); onOpenModal(primaryKind) },
                        modifier = Modifier.fillMaxWidth().height(50.dp),
                        shape = RoundedCornerShape(999.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = p.primary, contentColor = p.primaryForeground)
                    ) {
                        Icon(JibtiIcons.Plus, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(primaryLabel, fontFamily = BeirutiFont, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Surface(
                            onClick = { onDismiss(); onScanClick() },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(16.dp),
                            color = p.secondary,
                            border = BorderStroke(1.dp, p.border)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier.size(36.dp).clip(CircleShape).background(p.teal.copy(alpha = 0.16f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(JibtiIcons.Camera, contentDescription = null, tint = p.teal, modifier = Modifier.size(18.dp))
                                }
                                Text("مسح فاتورة", fontFamily = IbmPlexFont, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = p.foreground)
                            }
                        }

                        Surface(
                            onClick = { onDismiss(); onMicClick() },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(16.dp),
                            color = p.secondary,
                            border = BorderStroke(1.dp, p.border)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier.size(36.dp).clip(CircleShape).background(p.gold.copy(alpha = 0.18f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(JibtiIcons.Mic, contentDescription = null, tint = p.goldStrong, modifier = Modifier.size(18.dp))
                                }
                                Text("أمر صوتي", fontFamily = IbmPlexFont, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = p.foreground)
                            }
                        }
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(
                            Triple(ModalKind.EXPENSE, "مصروف", p.primary),
                            Triple(ModalKind.INCOME, "دخل", p.teal),
                            Triple(ModalKind.EXCHANGE, "تصريف", p.goldStrong),
                            Triple(ModalKind.DEBT, "دين", p.burgundy)
                        ).forEach { (kind, label, tint) ->
                            Surface(
                                onClick = { onDismiss(); onOpenModal(kind) },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp),
                                color = p.background,
                                border = BorderStroke(1.dp, p.border)
                            ) {
                                Column(
                                    modifier = Modifier.padding(vertical = 10.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(tint))
                                    Spacer(Modifier.height(4.dp))
                                    Text(label, fontFamily = IbmPlexFont, fontWeight = FontWeight.Medium, fontSize = 12.sp, color = p.foreground)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
