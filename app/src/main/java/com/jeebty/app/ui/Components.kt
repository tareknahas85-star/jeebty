package com.jeebty.app.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jeebty.app.R
import com.jeebty.app.icons.JibtiIcons
import com.jeebty.app.theme.BeirutiFont
import com.jeebty.app.theme.IbmPlexFont
import com.jeebty.app.theme.LocalJeebtyPalette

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
                imageVector = JibtiIcons.ChevronLeft,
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
fun HeroCard(
    modifier: Modifier = Modifier,
    bgColor: Color = LocalJeebtyPalette.current.hero,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = bgColor,
        shadowElevation = 2.dp
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 22.dp, vertical = 20.dp),
            content = content
        )
    }
}

@Composable
fun JeebtyHeader(
    title: String,
    subtitle: String,
    onBrandClick: () -> Unit
) {
    val p = LocalJeebtyPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 20.dp, bottom = 14.dp, start = 20.dp, end = 20.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontFamily = BeirutiFont,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 31.sp,
                lineHeight = 36.sp,
                color = p.primary
            )
            Text(
                text = subtitle,
                fontFamily = IbmPlexFont,
                fontSize = 12.sp,
                color = p.mutedForeground
            )
        }
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(12.dp))
                .clickable(onClick = onBrandClick)
                .padding(4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Image(
                painter = painterResource(R.drawable.jeebty_logo_mark),
                contentDescription = "جيبتي",
                modifier = Modifier.size(40.dp)
            )
            Text(
                text = "جيبتي",
                fontFamily = BeirutiFont,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 25.sp,
                color = p.primary
            )
        }
    }
}

data class NavTabItem(val route: String, val label: String, val icon: ImageVector)

@Composable
fun JeebtyBottomDock(
    currentRoute: String,
    showComposer: Boolean,
    primaryLabel: String,
    isRecording: Boolean,
    onPrimaryClick: () -> Unit,
    onScanClick: () -> Unit,
    onMicClick: () -> Unit,
    onNavigate: (String) -> Unit
) {
    val p = LocalJeebtyPalette.current
    val tabs = remember {
        listOf(
            NavTabItem("home", "الرئيسية", JibtiIcons.House),
            NavTabItem("income", "الدخل", JibtiIcons.Wallet),
            NavTabItem("report", "التقرير", JibtiIcons.ChartCombined),
            NavTabItem("debts", "الديون", JibtiIcons.BookOpen),
            NavTabItem("settings", "إعدادات", JibtiIcons.Settings),
        )
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(p.background)
            .navigationBarsPadding()
    ) {
        Divider(color = p.border, thickness = 1.dp)
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            if (showComposer) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = onPrimaryClick,
                        modifier = Modifier
                            .weight(1f)
                            .height(51.dp),
                        shape = RoundedCornerShape(999.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = p.primary,
                            contentColor = p.primaryForeground
                        )
                    ) {
                        Icon(JibtiIcons.Plus, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = primaryLabel,
                            fontFamily = BeirutiFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 17.sp
                        )
                    }
                    Surface(
                        onClick = onScanClick,
                        modifier = Modifier.size(51.dp),
                        shape = CircleShape,
                        color = p.secondary,
                        border = BorderStroke(1.dp, p.gold)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(JibtiIcons.Camera, contentDescription = "تصوير فاتورة", tint = p.primary, modifier = Modifier.size(21.dp))
                        }
                    }
                    Surface(
                        onClick = onMicClick,
                        modifier = Modifier.size(51.dp),
                        shape = CircleShape,
                        color = if (isRecording) p.burgundy else p.secondary,
                        border = BorderStroke(1.dp, if (isRecording) p.burgundy else p.gold)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (isRecording) JibtiIcons.Square else JibtiIcons.Mic,
                                contentDescription = if (isRecording) "إيقاف التسجيل" else "تسجيل صوتي",
                                tint = if (isRecording) Color.White else p.primary,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                tabs.forEach { tab ->
                    val active = currentRoute == tab.route
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .height(47.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (active) p.secondary else Color.Transparent)
                            .clickable { onNavigate(tab.route) },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = tab.icon,
                            contentDescription = tab.label,
                            tint = if (active) p.primary else p.mutedForeground,
                            modifier = Modifier.size(19.dp)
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
            }
        }
    }
}
