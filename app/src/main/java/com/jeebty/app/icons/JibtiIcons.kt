package com.jeebty.app.icons

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.dp

private fun lucideIcon(name: String, paths: List<String>, strokeWidth: Float = 2f): ImageVector {
    val builder = ImageVector.Builder(
        name = name,
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    )
    val stroke = SolidColor(Color.Black)
    for (d in paths) {
        builder.addPath(
            pathData = PathParser().parsePathString(d).toNodes(),
            stroke = stroke,
            strokeLineWidth = strokeWidth,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round
        )
    }
    return builder.build()
}

object JibtiIcons {
    val House by lazy {
        lucideIcon("house", listOf(
            "M15 21v-8a1 1 0 0 0-1-1h-4a1 1 0 0 0-1 1v8",
            "M3 10a2 2 0 0 1 .709-1.528l7-6a2 2 0 0 1 2.582 0l7 6A2 2 0 0 1 21 10v9a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2z"
        ))
    }
    val Wallet by lazy {
        lucideIcon("wallet", listOf(
            "M19 7V4a1 1 0 0 0-1-1H5a2 2 0 0 0 0 4h15a1 1 0 0 1 1 1v4h-3a2 2 0 0 0 0 4h3a1 1 0 0 0 1-1v-2a1 1 0 0 0-1-1",
            "M3 5v14a2 2 0 0 0 2 2h15a1 1 0 0 0 1-1v-4"
        ))
    }
    val ChartCombined by lazy {
        lucideIcon("chart", listOf(
            "M12 16v5", "M16 14v7", "M20 10v11",
            "M22 3 L13.354 11.646 A0.5 0.5 0 0 1 12.646 11.646 L9.354 8.354 A0.5 0.5 0 0 0 8.647 8.354 L2 15",
            "M4 18v3", "M8 14v7"
        ))
    }
    val BookOpen by lazy {
        lucideIcon("book", listOf(
            "M12 7v14",
            "M3 18a1 1 0 0 1-1-1V4a1 1 0 0 1 1-1h5a4 4 0 0 1 4 4 4 4 0 0 1 4-4h5a1 1 0 0 1 1 1v13a1 1 0 0 1-1 1h-6a3 3 0 0 0-3 3 3 3 0 0 0-3-3z"
        ))
    }
    val Settings by lazy {
        lucideIcon("settings", listOf(
            "M9.671 4.136a2.34 2.34 0 0 1 4.659 0 2.34 2.34 0 0 0 3.319 1.915 2.34 2.34 0 0 1 2.33 4.033 2.34 2.34 0 0 0 0 3.831 2.34 2.34 0 0 1-2.33 4.033 2.34 2.34 0 0 0-3.319 1.915 2.34 2.34 0 0 1-4.659 0 2.34 2.34 0 0 0-3.32-1.915 2.34 2.34 0 0 1-2.33-4.033 2.34 2.34 0 0 0 0-3.831A2.34 2.34 0 0 1 6.35 6.051a2.34 2.34 0 0 0 3.319-1.915",
            "M15 12 A3 3 0 1 1 9 12 A3 3 0 1 1 15 12"
        ))
    }
    val Plus by lazy { lucideIcon("plus", listOf("M5 12h14", "M12 5v14")) }
    val Camera by lazy {
        lucideIcon("camera", listOf(
            "M13.997 4a2 2 0 0 1 1.76 1.05l.486.9A2 2 0 0 0 18.003 7H20a2 2 0 0 1 2 2v9a2 2 0 0 1-2 2H4a2 2 0 0 1-2-2V9a2 2 0 0 1 2-2h1.997a2 2 0 0 0 1.759-1.048l.489-.904A2 2 0 0 1 10.004 4z",
            "M15 13 A3 3 0 1 1 9 13 A3 3 0 1 1 15 13"
        ))
    }
    val Mic by lazy {
        lucideIcon("mic", listOf(
            "M12 19v3",
            "M19 10v2a7 7 0 0 1-14 0v-2",
            "M12 2a3 3 0 0 1 3 3v7a3 3 0 0 1-6 0V5a3 3 0 0 1 3-3z"
        ))
    }
    val Square by lazy {
        lucideIcon("square", listOf("M5 3h14a2 2 0 0 1 2 2v14a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2z"))
    }
    val Play by lazy {
        lucideIcon("play", listOf("M6 3 L20 12 L6 21 Z"))
    }
    val Save by lazy {
        lucideIcon("save", listOf(
            "M15.2 3a2 2 0 0 1 1.4.6l3.8 3.8a2 2 0 0 1 .6 1.4V19a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2z",
            "M17 21v-7a1 1 0 0 0-1-1H8a1 1 0 0 0-1 1v7",
            "M7 3v4a1 1 0 0 0 1 1h7"
        ))
    }
    val ArrowLeftRight by lazy {
        lucideIcon("transfer", listOf("M8 3 4 7l4 4", "M4 7h16", "m16 21 4-4-4-4", "M20 17H4"))
    }
    val ArrowLeft by lazy { lucideIcon("arrow-left", listOf("m12 19-7-7 7-7", "M19 12H5")) }
    val ChevronRight by lazy { lucideIcon("chevron-right", listOf("m9 18 6-6-6-6")) }
    /** سهم «كمّل»: لليسار بالعربي ولليمين بالإنكليزي. */
    val ChevronForward get() = if (com.jeebty.app.ui.Tr.isEn) ChevronRight else ChevronLeft
    val ChevronLeft by lazy { lucideIcon("chevron-left", listOf("m15 18-6-6 6-6")) }
    val Close by lazy { lucideIcon("x", listOf("M18 6 6 18", "m6 6 12 12")) }
    val Check by lazy { lucideIcon("check", listOf("M20 6 9 17l-5-5")) }
    val Cloud by lazy {
        lucideIcon("cloud", listOf("M17.5 19H9a7 7 0 1 1 6.71-9h1.79a4.5 4.5 0 1 1 0 9Z"))
    }
    val CloudOff by lazy {
        lucideIcon("cloud-off", listOf(
            "M10.94 5.274A7 7 0 0 1 15.71 10h1.79a4.5 4.5 0 0 1 4.222 6.057",
            "M18.796 18.81A4.5 4.5 0 0 1 17.5 19H9A7 7 0 0 1 5.79 5.78",
            "m2 2 20 20"
        ))
    }
    val Moon by lazy {
        lucideIcon("moon", listOf("M20.985 12.486a9 9 0 1 1-9.473-9.472c.405-.022.617.46.402.803a6 6 0 0 0 8.268 8.268c.344-.215.825-.004.803.401"))
    }
    val Bell by lazy {
        lucideIcon("bell", listOf(
            "M10.268 21a2 2 0 0 0 3.464 0",
            "M3.262 15.326A1 1 0 0 0 4 17h16a1 1 0 0 0 .74-1.673C19.41 13.956 18 12.499 18 8A6 6 0 0 0 6 8c0 4.499-1.411 5.956-2.738 7.326"
        ))
    }
    val Users by lazy {
        lucideIcon("users", listOf(
            "M16 21v-2a4 4 0 0 0-4-4H6a4 4 0 0 0-4 4v2",
            "M13 7 A4 4 0 1 1 5 7 A4 4 0 1 1 13 7",
            "M22 21v-2a4 4 0 0 0-3-3.87",
            "M16 3.13a4 4 0 0 1 0 7.75"
        ))
    }
    val Download by lazy {
        lucideIcon("download", listOf("M12 15V3", "M21 15v4a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2v-4", "m7 10 5 5 5-5"))
    }
    val Upload by lazy {
        lucideIcon("upload", listOf("M12 3v12", "m17 8-5-5-5 5", "M21 15v4a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2v-4"))
    }
    val TrendingUp by lazy {
        lucideIcon("trending-up", listOf("M16 7h6v6", "m22 7-8.5 8.5-5-5L2 17"))
    }
    val TrendingDown by lazy {
        lucideIcon("trending-down", listOf("M16 17h6v-6", "m22 17-8.5-8.5-5 5L2 7"))
    }
    val Clock by lazy {
        lucideIcon("clock", listOf("M22 12 A10 10 0 1 1 2 12 A10 10 0 1 1 22 12", "M12 6v6l4 2"))
    }
    val RefreshCw by lazy {
        lucideIcon("refresh", listOf(
            "M3 12a9 9 0 0 1 9-9 9.75 9.75 0 0 1 6.74 2.74L21 8",
            "M21 3v5h-5",
            "M21 12a9 9 0 0 1-9 9 9.75 9.75 0 0 1-6.74-2.74L3 16",
            "M8 16H3v5"
        ))
    }
    val Trash2 by lazy {
        lucideIcon("trash", listOf("M10 11v6", "M14 11v6", "M19 6v14a2 2 0 0 1-2 2H7a2 2 0 0 1-2-2V6", "M3 6h18", "M8 6V4a2 2 0 0 1 2-2h4a2 2 0 0 1 2 2v2"))
    }
    val Copy by lazy {
        lucideIcon("copy", listOf(
            "M10 8h10a2 2 0 0 1 2 2v10a2 2 0 0 1-2 2H10a2 2 0 0 1-2-2V10a2 2 0 0 1 2-2z",
            "M4 16c-1.1 0-2-.9-2-2V4c0-1.1.9-2 2-2h10c1.1 0 2 .9 2 2"
        ))
    }
    val LogOut by lazy {
        lucideIcon("logout", listOf("m16 17 5-5-5-5", "M21 12H9", "M9 21H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2h4"))
    }
    val Mail by lazy {
        lucideIcon("mail", listOf("M4 4h16c1.1 0 2 .9 2 2v12c0 1.1-.9 2-2 2H4c-1.1 0-2-.9-2-2V6c0-1.1.9-2 2-2z", "m22 6-10 7L2 6"))
    }
    val PieChart by lazy {
        lucideIcon("pie-chart", listOf("M21.21 15.89A10 10 0 1 1 8 2.83", "M22 12A10 10 0 0 0 12 2v10z"))
    }
    val Pencil by lazy {
        lucideIcon("pencil", listOf("M17 3a2.85 2.83 0 1 1 4 4L7.5 20.5 2 22l1.5-5.5Z", "m15 5 4 4"))
    }
}
