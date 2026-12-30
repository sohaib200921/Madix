// أيقونات Lucide (ترخيص ISC) بنغمتين: خط رفيع، وظل خافت داخل الأشكال المغلقة.
// كل مسار بصيغة SVG، وحرفه الأول قبل بدايته يحدد رسمه: T خط وداخله ظل، G ظل بلا خط، F مصمت، وبلا حرف خط فقط.
@file:Suppress("unused", "SpellCheckingInspection")

package com.madixnexus.desktop.ui.icons

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

private const val Line = 1.75f
private const val Shade = 0.2f

private fun lucide(name: String, vararg paths: String): ImageVector = ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f).apply {
    val ink = SolidColor(Color.Black)
    // الظلال أولاً كي تبقى كل الخطوط فوقها
    for (p in paths) if (p[0] == 'T' || p[0] == 'G') addPath(pathData = addPathNodes(p.substring(1)), fill = ink, fillAlpha = Shade)
    for (p in paths) if (p[0] != 'G') {
        addPath(
            pathData = addPathNodes(if (p[0] == 'T' || p[0] == 'F') p.substring(1) else p),
            fill = if (p[0] == 'F') ink else null,
            stroke = ink, strokeLineWidth = Line,
            strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round,
        )
    }
}.build()

/** أيقونة ممتلئة للقسم المفتوح في الشريط: [body] مصمت، و[holes] تُفرَّغ منه، وحولها [lines] */
private fun filled(name: String, body: String, holes: String = "", vararg lines: String): ImageVector = ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f).apply {
    val ink = SolidColor(Color.Black)
    addPath(pathData = addPathNodes(body + holes), pathFillType = PathFillType.EvenOdd, fill = ink)
    for (p in listOf(body, *lines)) {
        addPath(pathData = addPathNodes(p), stroke = ink, strokeLineWidth = Line, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
    }
}.build()

object Lucide {
    val HouseFill: ImageVector by lazy { filled("HouseFill", "M9 21H5a2 2 0 0 1-2-2v-9a2 2 0 0 1 .709-1.528l7-5.999a2 2 0 0 1 2.582 0l7 5.999A2 2 0 0 1 21 10v9a2 2 0 0 1-2 2h-4v-6a1 1 0 0 0-1-1h-4a1 1 0 0 0-1 1Z") }
    val NetworkFill: ImageVector by lazy { filled("NetworkFill", "M17 16H21A1 1 0 0 1 22 17V21A1 1 0 0 1 21 22H17A1 1 0 0 1 16 21V17A1 1 0 0 1 17 16ZM3 16H7A1 1 0 0 1 8 17V21A1 1 0 0 1 7 22H3A1 1 0 0 1 2 21V17A1 1 0 0 1 3 16ZM10 2H14A1 1 0 0 1 15 3V7A1 1 0 0 1 14 8H10A1 1 0 0 1 9 7V3A1 1 0 0 1 10 2Z", "", "M5 16v-3a1 1 0 0 1 1-1h12a1 1 0 0 1 1 1v3", "M12 12V8") }
    val TicketFill: ImageVector by lazy { filled("TicketFill", "M2 9a3 3 0 0 1 0 6v2a2 2 0 0 0 2 2h16a2 2 0 0 0 2-2v-2a3 3 0 0 1 0-6V7a2 2 0 0 0-2-2H4a2 2 0 0 0-2 2Z", "M12.2 6.6h1.6v2.4h-1.6ZM12.2 10.8h1.6v2.4h-1.6ZM12.2 15h1.6v2.4h-1.6Z") }
    val UsersFill: ImageVector by lazy { filled("UsersFill", "M16 21v-2a4 4 0 0 0-4-4H6a4 4 0 0 0-4 4v2ZM5 7a4 4 0 1 0 8 0a4 4 0 1 0 -8 0Z", "", "M22 21v-2a4 4 0 0 0-3-3.87", "M16 3.13a4 4 0 0 1 0 7.75") }
    val ShoppingCartFill: ImageVector by lazy { filled("ShoppingCartFill", "M5.12 7h16l-1.65 7.43a2 2 0 0 1-1.95 1.57H8.71a2 2 0 0 1-2-1.58ZM7 21a1 1 0 1 0 2 0a1 1 0 1 0 -2 0ZM18 21a1 1 0 1 0 2 0a1 1 0 1 0 -2 0Z", "", "M2.05 2.05h2L5.12 7") }
    val LayoutGridFill: ImageVector by lazy { filled("LayoutGridFill", "M4 3H9A1 1 0 0 1 10 4V9A1 1 0 0 1 9 10H4A1 1 0 0 1 3 9V4A1 1 0 0 1 4 3ZM15 3H20A1 1 0 0 1 21 4V9A1 1 0 0 1 20 10H15A1 1 0 0 1 14 9V4A1 1 0 0 1 15 3ZM15 14H20A1 1 0 0 1 21 15V20A1 1 0 0 1 20 21H15A1 1 0 0 1 14 20V15A1 1 0 0 1 15 14ZM4 14H9A1 1 0 0 1 10 15V20A1 1 0 0 1 9 21H4A1 1 0 0 1 3 20V15A1 1 0 0 1 4 14Z") }
    val ChevronsUpDown: ImageVector by lazy { lucide("ChevronsUpDown", "m7 15 5 5 5-5", "m7 9 5-5 5 5") }
    val Heart: ImageVector by lazy { lucide("Heart", "TM19 14c1.49-1.46 3-3.21 3-5.5A5.5 5.5 0 0 0 16.5 3c-1.76 0-3 .5-4.5 2-1.5-1.5-2.74-2-4.5-2A5.5 5.5 0 0 0 2 8.5c0 2.3 1.5 4.05 3 5.5l7 7Z") }
    val HeartFill: ImageVector by lazy { lucide("HeartFill", "FM19 14c1.49-1.46 3-3.21 3-5.5A5.5 5.5 0 0 0 16.5 3c-1.76 0-3 .5-4.5 2-1.5-1.5-2.74-2-4.5-2A5.5 5.5 0 0 0 2 8.5c0 2.3 1.5 4.05 3 5.5l7 7Z") }
    val LayoutDashboard: ImageVector by lazy { lucide("LayoutDashboard", "TM4 3H9A1 1 0 0 1 10 4V11A1 1 0 0 1 9 12H4A1 1 0 0 1 3 11V4A1 1 0 0 1 4 3Z", "TM15 3H20A1 1 0 0 1 21 4V7A1 1 0 0 1 20 8H15A1 1 0 0 1 14 7V4A1 1 0 0 1 15 3Z", "TM15 12H20A1 1 0 0 1 21 13V20A1 1 0 0 1 20 21H15A1 1 0 0 1 14 20V13A1 1 0 0 1 15 12Z", "TM4 16H9A1 1 0 0 1 10 17V20A1 1 0 0 1 9 21H4A1 1 0 0 1 3 20V17A1 1 0 0 1 4 16Z") }
    val Router: ImageVector by lazy { lucide("Router", "TM4 14H20A2 2 0 0 1 22 16V20A2 2 0 0 1 20 22H4A2 2 0 0 1 2 20V16A2 2 0 0 1 4 14Z", "M6.01 18H6", "M10.01 18H10", "M15 10v4", "M17.84 7.17a4 4 0 0 0-5.66 0", "M20.66 4.34a8 8 0 0 0-11.31 0") }
    val Server: ImageVector by lazy { lucide("Server", "TM4 2H20A2 2 0 0 1 22 4V8A2 2 0 0 1 20 10H4A2 2 0 0 1 2 8V4A2 2 0 0 1 4 2Z", "TM4 14H20A2 2 0 0 1 22 16V20A2 2 0 0 1 20 22H4A2 2 0 0 1 2 20V16A2 2 0 0 1 4 14Z", "M6 6L6.01 6", "M6 18L6.01 18") }
    val Wifi: ImageVector by lazy { lucide("Wifi", "GM12 20.4 2 8.82a15 15 0 0 1 20 0Z", "M12 20h.01", "M2 8.82a15 15 0 0 1 20 0", "M5 12.859a10 10 0 0 1 14 0", "M8.5 16.429a5 5 0 0 1 7 0") }
    val WifiOff: ImageVector by lazy { lucide("WifiOff", "M12 20h.01", "M8.5 16.429a5 5 0 0 1 7 0", "M5 12.859a10 10 0 0 1 5.17-2.69", "M19 12.859a10 10 0 0 0-2.007-1.523", "M2 8.82a15 15 0 0 1 4.177-2.643", "M22 8.82a15 15 0 0 0-11.288-3.764", "m2 2 20 20") }
    val Users: ImageVector by lazy { lucide("Users", "TM16 21v-2a4 4 0 0 0-4-4H6a4 4 0 0 0-4 4v2", "TM5 7a4 4 0 1 0 8 0a4 4 0 1 0 -8 0Z", "M22 21v-2a4 4 0 0 0-3-3.87", "M16 3.13a4 4 0 0 1 0 7.75") }
    val User: ImageVector by lazy { lucide("User", "TM19 21v-2a4 4 0 0 0-4-4H9a4 4 0 0 0-4 4v2", "TM8 7a4 4 0 1 0 8 0a4 4 0 1 0 -8 0Z") }
    val UserPlus: ImageVector by lazy { lucide("UserPlus", "TM16 21v-2a4 4 0 0 0-4-4H6a4 4 0 0 0-4 4v2", "TM5 7a4 4 0 1 0 8 0a4 4 0 1 0 -8 0Z", "M19 8L19 14", "M22 11L16 11") }
    val UserCheck: ImageVector by lazy { lucide("UserCheck", "TM16 21v-2a4 4 0 0 0-4-4H6a4 4 0 0 0-4 4v2", "TM5 7a4 4 0 1 0 8 0a4 4 0 1 0 -8 0Z", "M16 11 L18 13 L22 9") }
    val UserX: ImageVector by lazy { lucide("UserX", "TM16 21v-2a4 4 0 0 0-4-4H6a4 4 0 0 0-4 4v2", "TM5 7a4 4 0 1 0 8 0a4 4 0 1 0 -8 0Z", "M17 8L22 13", "M22 8L17 13") }
    val UserCog: ImageVector by lazy { lucide("UserCog", "GM6 15h5a5.6 5.6 0 0 0-.7 6H2v-2a4 4 0 0 1 4-4Z", "TM15 15a3 3 0 1 0 6 0a3 3 0 1 0 -6 0Z", "TM5 7a4 4 0 1 0 8 0a4 4 0 1 0 -8 0Z", "M10 15H6a4 4 0 0 0-4 4v2", "m21.7 16.4-.9-.3", "m15.2 13.9-.9-.3", "m16.6 18.7.3-.9", "m19.1 12.2.3-.9", "m19.6 18.7-.4-1", "m16.8 12.3-.4-1", "m14.3 16.6 1-.4", "m20.7 13.8 1-.4") }
    val CreditCard: ImageVector by lazy { lucide("CreditCard", "TM4 5H20A2 2 0 0 1 22 7V17A2 2 0 0 1 20 19H4A2 2 0 0 1 2 17V7A2 2 0 0 1 4 5Z", "M2 10L22 10") }
    val Ticket: ImageVector by lazy { lucide("Ticket", "TM2 9a3 3 0 0 1 0 6v2a2 2 0 0 0 2 2h16a2 2 0 0 0 2-2v-2a3 3 0 0 1 0-6V7a2 2 0 0 0-2-2H4a2 2 0 0 0-2 2Z", "M13 5v2", "M13 17v2", "M13 11v2") }
    val Layers: ImageVector by lazy { lucide("Layers", "TM12.83 2.18a2 2 0 0 0-1.66 0L2.6 6.08a1 1 0 0 0 0 1.83l8.58 3.91a2 2 0 0 0 1.66 0l8.58-3.9a1 1 0 0 0 0-1.83z", "M2 12a1 1 0 0 0 .58.91l8.6 3.91a2 2 0 0 0 1.65 0l8.58-3.9A1 1 0 0 0 22 12", "M2 17a1 1 0 0 0 .58.91l8.6 3.91a2 2 0 0 0 1.65 0l8.58-3.9A1 1 0 0 0 22 17") }
    val Tags: ImageVector by lazy { lucide("Tags", "m15 5 6.3 6.3a2.4 2.4 0 0 1 0 3.4L17 19", "TM9.586 5.586A2 2 0 0 0 8.172 5H3a1 1 0 0 0-1 1v5.172a2 2 0 0 0 .586 1.414L8.29 18.29a2.426 2.426 0 0 0 3.42 0l3.58-3.58a2.426 2.426 0 0 0 0-3.42z", "FM6 9.5a0.5 0.5 0 1 0 1 0a0.5 0.5 0 1 0 -1 0Z") }
    val Tag: ImageVector by lazy { lucide("Tag", "TM12.586 2.586A2 2 0 0 0 11.172 2H4a2 2 0 0 0-2 2v7.172a2 2 0 0 0 .586 1.414l8.704 8.704a2.426 2.426 0 0 0 3.42 0l6.58-6.58a2.426 2.426 0 0 0 0-3.42z", "FM7 7.5a0.5 0.5 0 1 0 1 0a0.5 0.5 0 1 0 -1 0Z") }
    val Printer: ImageVector by lazy { lucide("Printer", "TM6 18H4a2 2 0 0 1-2-2v-5a2 2 0 0 1 2-2h16a2 2 0 0 1 2 2v5a2 2 0 0 1-2 2h-2", "TM6 9V3a1 1 0 0 1 1-1h10a1 1 0 0 1 1 1v6", "M7 14H17A1 1 0 0 1 18 15V21A1 1 0 0 1 17 22H7A1 1 0 0 1 6 21V15A1 1 0 0 1 7 14Z") }
    val ScanLine: ImageVector by lazy { lucide("ScanLine", "GM5 3h14a2 2 0 0 1 2 2v14a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2Z", "M3 7V5a2 2 0 0 1 2-2h2", "M17 3h2a2 2 0 0 1 2 2v2", "M21 17v2a2 2 0 0 1-2 2h-2", "M7 21H5a2 2 0 0 1-2-2v-2", "M7 12h10") }
    val Route: ImageVector by lazy { lucide("Route", "TM3 19a3 3 0 1 0 6 0a3 3 0 1 0 -6 0Z", "M9 19h8.5a3.5 3.5 0 0 0 0-7h-11a3.5 3.5 0 0 1 0-7H15", "TM15 5a3 3 0 1 0 6 0a3 3 0 1 0 -6 0Z") }
    val Crosshair: ImageVector by lazy { lucide("Crosshair", "TM2 12a10 10 0 1 0 20 0a10 10 0 1 0 -20 0Z", "M22 12h-4", "M6 12H2", "M12 6V2", "M12 22v-4") }
    val ListOrdered: ImageVector by lazy { lucide("ListOrdered", "M10 12h11", "M10 18h11", "M10 6h11", "M4 10h2", "M4 6h1v4", "M6 18H4c0-1 2-2 2-3s-1-1.5-2-1") }
    val Search: ImageVector by lazy { lucide("Search", "TM3 11a8 8 0 1 0 16 0a8 8 0 1 0 -16 0Z", "m21 21-4.3-4.3") }
    val Shield: ImageVector by lazy { lucide("Shield", "TM20 13c0 5-3.5 7.5-7.66 8.95a1 1 0 0 1-.67-.01C7.5 20.5 4 18 4 13V6a1 1 0 0 1 1-1c2 0 4.5-1.2 6.24-2.72a1.17 1.17 0 0 1 1.52 0C14.51 3.81 17 5 19 5a1 1 0 0 1 1 1z") }
    val ShieldCheck: ImageVector by lazy { lucide("ShieldCheck", "TM20 13c0 5-3.5 7.5-7.66 8.95a1 1 0 0 1-.67-.01C7.5 20.5 4 18 4 13V6a1 1 0 0 1 1-1c2 0 4.5-1.2 6.24-2.72a1.17 1.17 0 0 1 1.52 0C14.51 3.81 17 5 19 5a1 1 0 0 1 1 1z", "m9 12 2 2 4-4") }
    val ShieldAlert: ImageVector by lazy { lucide("ShieldAlert", "TM20 13c0 5-3.5 7.5-7.66 8.95a1 1 0 0 1-.67-.01C7.5 20.5 4 18 4 13V6a1 1 0 0 1 1-1c2 0 4.5-1.2 6.24-2.72a1.17 1.17 0 0 1 1.52 0C14.51 3.81 17 5 19 5a1 1 0 0 1 1 1z", "M12 8v4", "M12 16h.01") }
    val ShieldBan: ImageVector by lazy { lucide("ShieldBan", "TM20 13c0 5-3.5 7.5-7.66 8.95a1 1 0 0 1-.67-.01C7.5 20.5 4 18 4 13V6a1 1 0 0 1 1-1c2 0 4.5-1.2 6.24-2.72a1.17 1.17 0 0 1 1.52 0C14.51 3.81 17 5 19 5a1 1 0 0 1 1 1z", "m4.243 5.21 14.39 12.472") }
    val KeyRound: ImageVector by lazy { lucide("KeyRound", "TM2.586 17.414A2 2 0 0 0 2 18.828V21a1 1 0 0 0 1 1h3a1 1 0 0 0 1-1v-1a1 1 0 0 1 1-1h1a1 1 0 0 0 1-1v-1a1 1 0 0 1 1-1h.172a2 2 0 0 0 1.414-.586l.814-.814a6.5 6.5 0 1 0-4-4z", "FM16 7.5a0.5 0.5 0 1 0 1 0a0.5 0.5 0 1 0 -1 0Z") }
    val Lock: ImageVector by lazy { lucide("Lock", "TM5 11H19A2 2 0 0 1 21 13V20A2 2 0 0 1 19 22H5A2 2 0 0 1 3 20V13A2 2 0 0 1 5 11Z", "M7 11V7a5 5 0 0 1 10 0v4") }
    val LockOpen: ImageVector by lazy { lucide("LockOpen", "TM5 11H19A2 2 0 0 1 21 13V20A2 2 0 0 1 19 22H5A2 2 0 0 1 3 20V13A2 2 0 0 1 5 11Z", "M7 11V7a5 5 0 0 1 9.9-1") }
    val Settings: ImageVector by lazy { lucide("Settings", "TM12.22 2h-.44a2 2 0 0 0-2 2v.18a2 2 0 0 1-1 1.73l-.43.25a2 2 0 0 1-2 0l-.15-.08a2 2 0 0 0-2.73.73l-.22.38a2 2 0 0 0 .73 2.73l.15.1a2 2 0 0 1 1 1.72v.51a2 2 0 0 1-1 1.74l-.15.09a2 2 0 0 0-.73 2.73l.22.38a2 2 0 0 0 2.73.73l.15-.08a2 2 0 0 1 2 0l.43.25a2 2 0 0 1 1 1.73V20a2 2 0 0 0 2 2h.44a2 2 0 0 0 2-2v-.18a2 2 0 0 1 1-1.73l.43-.25a2 2 0 0 1 2 0l.15.08a2 2 0 0 0 2.73-.73l.22-.39a2 2 0 0 0-.73-2.73l-.15-.08a2 2 0 0 1-1-1.74v-.5a2 2 0 0 1 1-1.74l.15-.09a2 2 0 0 0 .73-2.73l-.22-.38a2 2 0 0 0-2.73-.73l-.15.08a2 2 0 0 1-2 0l-.43-.25a2 2 0 0 1-1-1.73V4a2 2 0 0 0-2-2z", "M9 12a3 3 0 1 0 6 0a3 3 0 1 0 -6 0Z") }
    val SlidersHorizontal: ImageVector by lazy { lucide("SlidersHorizontal", "M21 4L14 4", "M10 4L3 4", "M21 12L12 12", "M8 12L3 12", "M21 20L16 20", "M12 20L3 20", "M14 2L14 6", "M8 10L8 14", "M16 18L16 22") }
    val ChartColumn: ImageVector by lazy { lucide("ChartColumn", "GM8 14 13 5 18 9V17H8Z", "M3 3v16a2 2 0 0 0 2 2h16", "M18 17V9", "M13 17V5", "M8 17v-3") }
    val ChartLine: ImageVector by lazy { lucide("ChartLine", "GM7 13 10 10 14 14 19 9V21H7Z", "M3 3v16a2 2 0 0 0 2 2h16", "m19 9-5 5-4-4-3 3") }
    val ChartPie: ImageVector by lazy { lucide("ChartPie", "GM21.21 15.89A10 10 0 1 1 8 2.83L12 12Z", "M21 12c.552 0 1.005-.449.95-.998a10 10 0 0 0-8.953-8.951c-.55-.055-.998.398-.998.95v8a1 1 0 0 0 1 1z", "M21.21 15.89A10 10 0 1 1 8 2.83") }
    val FileText: ImageVector by lazy { lucide("FileText", "TM15 2H6a2 2 0 0 0-2 2v16a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V7Z", "M14 2v4a2 2 0 0 0 2 2h4", "M10 9H8", "M16 13H8", "M16 17H8") }
    val FileSpreadsheet: ImageVector by lazy { lucide("FileSpreadsheet", "TM15 2H6a2 2 0 0 0-2 2v16a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V7Z", "M14 2v4a2 2 0 0 0 2 2h4", "M8 13h2", "M14 13h2", "M8 17h2", "M14 17h2") }
    val Download: ImageVector by lazy { lucide("Download", "TM21 15v4a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2v-4", "M7 10 L12 15 L17 10", "M12 15L12 3") }
    val Upload: ImageVector by lazy { lucide("Upload", "TM21 15v4a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2v-4", "M17 8 L12 3 L7 8", "M12 3L12 15") }
    val Plus: ImageVector by lazy { lucide("Plus", "M5 12h14", "M12 5v14") }
    val Pencil: ImageVector by lazy { lucide("Pencil", "TM21.174 6.812a1 1 0 0 0-3.986-3.987L3.842 16.174a2 2 0 0 0-.5.83l-1.321 4.352a.5.5 0 0 0 .623.622l4.353-1.32a2 2 0 0 0 .83-.497z", "m15 5 4 4") }
    val Trash2: ImageVector by lazy { lucide("Trash2", "M3 6h18", "TM19 6v14c0 1-1 2-2 2H7c-1 0-2-1-2-2V6", "M8 6V4c0-1 1-2 2-2h4c1 0 2 1 2 2v2", "M10 11L10 17", "M14 11L14 17") }
    val Eye: ImageVector by lazy { lucide("Eye", "TM2.062 12.348a1 1 0 0 1 0-.696 10.75 10.75 0 0 1 19.876 0 1 1 0 0 1 0 .696 10.75 10.75 0 0 1-19.876 0", "M9 12a3 3 0 1 0 6 0a3 3 0 1 0 -6 0Z") }
    val EyeOff: ImageVector by lazy { lucide("EyeOff", "M10.733 5.076a10.744 10.744 0 0 1 11.205 6.575 1 1 0 0 1 0 .696 10.747 10.747 0 0 1-1.444 2.49", "M14.084 14.158a3 3 0 0 1-4.242-4.242", "M17.479 17.499a10.75 10.75 0 0 1-15.417-5.151 1 1 0 0 1 0-.696 10.75 10.75 0 0 1 4.446-5.143", "m2 2 20 20") }
    val Copy: ImageVector by lazy { lucide("Copy", "TM10 8H20A2 2 0 0 1 22 10V20A2 2 0 0 1 20 22H10A2 2 0 0 1 8 20V10A2 2 0 0 1 10 8Z", "M4 16c-1.1 0-2-.9-2-2V4c0-1.1.9-2 2-2h10c1.1 0 2 .9 2 2") }
    val Check: ImageVector by lazy { lucide("Check", "M20 6 9 17l-5-5") }
    val X: ImageVector by lazy { lucide("X", "M18 6 6 18", "m6 6 12 12") }
    val CircleX: ImageVector by lazy { lucide("CircleX", "TM2 12a10 10 0 1 0 20 0a10 10 0 1 0 -20 0Z", "m15 9-6 6", "m9 9 6 6") }
    val CircleCheck: ImageVector by lazy { lucide("CircleCheck", "TM2 12a10 10 0 1 0 20 0a10 10 0 1 0 -20 0Z", "m9 12 2 2 4-4") }
    val TriangleAlert: ImageVector by lazy { lucide("TriangleAlert", "Tm21.73 18-8-14a2 2 0 0 0-3.48 0l-8 14A2 2 0 0 0 4 21h16a2 2 0 0 0 1.73-3", "M12 9v4", "M12 17h.01") }
    val Info: ImageVector by lazy { lucide("Info", "TM2 12a10 10 0 1 0 20 0a10 10 0 1 0 -20 0Z", "M12 16v-4", "M12 8h.01") }
    val Bell: ImageVector by lazy { lucide("Bell", "M10.268 21a2 2 0 0 0 3.464 0", "TM3.262 15.326A1 1 0 0 0 4 17h16a1 1 0 0 0 .74-1.673C19.41 13.956 18 12.499 18 8A6 6 0 0 0 6 8c0 4.499-1.411 5.956-2.738 7.326") }
    val LogOut: ImageVector by lazy { lucide("LogOut", "TM9 21H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2h4", "M16 17 L21 12 L16 7", "M21 12L9 12") }
    val LogIn: ImageVector by lazy { lucide("LogIn", "TM15 3h4a2 2 0 0 1 2 2v14a2 2 0 0 1-2 2h-4", "M10 17 L15 12 L10 7", "M15 12L3 12") }
    val Menu: ImageVector by lazy { lucide("Menu", "M4 12L20 12", "M4 6L20 6", "M4 18L20 18") }
    val ChevronDown: ImageVector by lazy { lucide("ChevronDown", "m6 9 6 6 6-6") }
    val ChevronLeft: ImageVector by lazy { lucide("ChevronLeft", "m15 18-6-6 6-6") }
    val ChevronRight: ImageVector by lazy { lucide("ChevronRight", "m9 18 6-6-6-6") }
    val ChevronUp: ImageVector by lazy { lucide("ChevronUp", "m18 15-6-6-6 6") }
    val EllipsisVertical: ImageVector by lazy { lucide("EllipsisVertical", "M11 12a1 1 0 1 0 2 0a1 1 0 1 0 -2 0Z", "M11 5a1 1 0 1 0 2 0a1 1 0 1 0 -2 0Z", "M11 19a1 1 0 1 0 2 0a1 1 0 1 0 -2 0Z") }
    val RefreshCw: ImageVector by lazy { lucide("RefreshCw", "M3 12a9 9 0 0 1 9-9 9.75 9.75 0 0 1 6.74 2.74L21 8", "M21 3v5h-5", "M21 12a9 9 0 0 1-9 9 9.75 9.75 0 0 1-6.74-2.74L3 16", "M8 16H3v5") }
    val RotateCcw: ImageVector by lazy { lucide("RotateCcw", "M3 12a9 9 0 1 0 9-9 9.75 9.75 0 0 0-6.74 2.74L3 8", "M3 3v5h5") }
    val Power: ImageVector by lazy { lucide("Power", "M12 2v10", "M18.4 6.6a9 9 0 1 1-12.77.04") }
    val Plug: ImageVector by lazy { lucide("Plug", "M12 22v-5", "M9 8V2", "M15 8V2", "TM18 8v5a4 4 0 0 1-4 4h-4a4 4 0 0 1-4-4V8Z") }
    val Unplug: ImageVector by lazy { lucide("Unplug", "m19 5 3-3", "m2 22 3-3", "TM6.3 20.3a2.4 2.4 0 0 0 3.4 0L12 18l-6-6-2.3 2.3a2.4 2.4 0 0 0 0 3.4Z", "M7.5 13.5 10 11", "M10.5 16.5 13 14", "Tm12 6 6 6 2.3-2.3a2.4 2.4 0 0 0 0-3.4l-2.6-2.6a2.4 2.4 0 0 0-3.4 0Z") }
    val Activity: ImageVector by lazy { lucide("Activity", "M22 12h-2.48a2 2 0 0 0-1.93 1.46l-2.35 8.36a.25.25 0 0 1-.48 0L9.24 2.18a.25.25 0 0 0-.48 0l-2.35 8.36A2 2 0 0 1 4.49 12H2") }
    val Cpu: ImageVector by lazy { lucide("Cpu", "TM6 4H18A2 2 0 0 1 20 6V18A2 2 0 0 1 18 20H6A2 2 0 0 1 4 18V6A2 2 0 0 1 6 4Z", "M10 9H14A1 1 0 0 1 15 10V14A1 1 0 0 1 14 15H10A1 1 0 0 1 9 14V10A1 1 0 0 1 10 9Z", "M15 2v2", "M15 20v2", "M2 15h2", "M2 9h2", "M20 15h2", "M20 9h2", "M9 2v2", "M9 20v2") }
    val MemoryStick: ImageVector by lazy { lucide("MemoryStick", "M6 19v-3", "M10 19v-3", "M14 19v-3", "M18 19v-3", "M8 11V9", "M16 11V9", "M12 11V9", "M2 15h20", "TM2 7a2 2 0 0 1 2-2h16a2 2 0 0 1 2 2v1.1a2 2 0 0 0 0 3.837V17a2 2 0 0 1-2 2H4a2 2 0 0 1-2-2v-5.1a2 2 0 0 0 0-3.837Z") }
    val HardDrive: ImageVector by lazy { lucide("HardDrive", "M22 12L2 12", "TM5.45 5.11 2 12v6a2 2 0 0 0 2 2h16a2 2 0 0 0 2-2v-6l-3.45-6.89A2 2 0 0 0 16.76 4H7.24a2 2 0 0 0-1.79 1.11z", "M6 16L6.01 16", "M10 16L10.01 16") }
    val Thermometer: ImageVector by lazy { lucide("Thermometer", "TM14 4v10.54a4 4 0 1 1-4 0V4a2 2 0 0 1 4 0Z") }
    val Zap: ImageVector by lazy { lucide("Zap", "TM4 14a1 1 0 0 1-.78-1.63l9.9-10.2a.5.5 0 0 1 .86.46l-1.92 6.02A1 1 0 0 0 13 10h7a1 1 0 0 1 .78 1.63l-9.9 10.2a.5.5 0 0 1-.86-.46l1.92-6.02A1 1 0 0 0 11 14z") }
    val Clock: ImageVector by lazy { lucide("Clock", "TM2 12a10 10 0 1 0 20 0a10 10 0 1 0 -20 0Z", "M12 6 L12 12 L16 14") }
    val Calendar: ImageVector by lazy { lucide("Calendar", "M8 2v4", "M16 2v4", "TM5 4H19A2 2 0 0 1 21 6V20A2 2 0 0 1 19 22H5A2 2 0 0 1 3 20V6A2 2 0 0 1 5 4Z", "M3 10h18") }
    val CalendarClock: ImageVector by lazy { lucide("CalendarClock", "GM5 4h14a2 2 0 0 1 2 2v2.6A8 8 0 0 0 8.6 19.6V22H5a2 2 0 0 1-2-2V6a2 2 0 0 1 2-2Z", "M21 7.5V6a2 2 0 0 0-2-2H5a2 2 0 0 0-2 2v14a2 2 0 0 0 2 2h3.5", "M16 2v4", "M8 2v4", "M3 10h5", "M17.5 17.5 16 16.3V14", "M10 16a6 6 0 1 0 12 0a6 6 0 1 0 -12 0Z") }
    val Timer: ImageVector by lazy { lucide("Timer", "M10 2L14 2", "M12 14L15 11", "TM4 14a8 8 0 1 0 16 0a8 8 0 1 0 -16 0Z") }
    val Gauge: ImageVector by lazy { lucide("Gauge", "m12 14 4-4", "TM3.34 19a10 10 0 1 1 17.32 0") }
    val Globe: ImageVector by lazy { lucide("Globe", "TM2 12a10 10 0 1 0 20 0a10 10 0 1 0 -20 0Z", "M12 2a14.5 14.5 0 0 0 0 20 14.5 14.5 0 0 0 0-20", "M2 12h20") }
    val Link: ImageVector by lazy { lucide("Link", "M10 13a5 5 0 0 0 7.54.54l3-3a5 5 0 0 0-7.07-7.07l-1.72 1.71", "M14 11a5 5 0 0 0-7.54-.54l-3 3a5 5 0 0 0 7.07 7.07l1.71-1.71") }
    val Network: ImageVector by lazy { lucide("Network", "TM17 16H21A1 1 0 0 1 22 17V21A1 1 0 0 1 21 22H17A1 1 0 0 1 16 21V17A1 1 0 0 1 17 16Z", "TM3 16H7A1 1 0 0 1 8 17V21A1 1 0 0 1 7 22H3A1 1 0 0 1 2 21V17A1 1 0 0 1 3 16Z", "TM10 2H14A1 1 0 0 1 15 3V7A1 1 0 0 1 14 8H10A1 1 0 0 1 9 7V3A1 1 0 0 1 10 2Z", "M5 16v-3a1 1 0 0 1 1-1h12a1 1 0 0 1 1 1v3", "M12 12V8") }
    val Cable: ImageVector by lazy { lucide("Cable", "TM17 21v-2a1 1 0 0 1-1-1v-1a2 2 0 0 1 2-2h2a2 2 0 0 1 2 2v1a1 1 0 0 1-1 1", "M19 15V6.5a1 1 0 0 0-7 0v11a1 1 0 0 1-7 0V9", "M21 21v-2h-4", "M3 5h4V3", "TM7 5a1 1 0 0 1 1 1v1a2 2 0 0 1-2 2H4a2 2 0 0 1-2-2V6a1 1 0 0 1 1-1V3") }
    val Signal: ImageVector by lazy { lucide("Signal", "GM2 20L22 4V20Z", "M2 20h.01", "M7 20v-4", "M12 20v-8", "M17 20V8", "M22 4v16") }
    val Smartphone: ImageVector by lazy { lucide("Smartphone", "TM7 2H17A2 2 0 0 1 19 4V20A2 2 0 0 1 17 22H7A2 2 0 0 1 5 20V4A2 2 0 0 1 7 2Z", "M12 18h.01") }
    val Laptop: ImageVector by lazy { lucide("Laptop", "TM20 16V7a2 2 0 0 0-2-2H6a2 2 0 0 0-2 2v9m16 0H4m16 0 1.28 2.55a1 1 0 0 1-.9 1.45H3.62a1 1 0 0 1-.9-1.45L4 16") }
    val Monitor: ImageVector by lazy { lucide("Monitor", "TM4 3H20A2 2 0 0 1 22 5V15A2 2 0 0 1 20 17H4A2 2 0 0 1 2 15V5A2 2 0 0 1 4 3Z", "M8 21L16 21", "M12 17L12 21") }
    val Ban: ImageVector by lazy { lucide("Ban", "TM2 12a10 10 0 1 0 20 0a10 10 0 1 0 -20 0Z", "m4.9 4.9 14.2 14.2") }
    val Wallet: ImageVector by lazy { lucide("Wallet", "GM3 5a2 2 0 0 0 2 2h15a1 1 0 0 1 1 1v12a1 1 0 0 1-1 1H5a2 2 0 0 1-2-2Z", "M19 7V4a1 1 0 0 0-1-1H5a2 2 0 0 0 0 4h15a1 1 0 0 1 1 1v4h-3a2 2 0 0 0 0 4h3a1 1 0 0 0 1-1v-2a1 1 0 0 0-1-1", "M3 5v14a2 2 0 0 0 2 2h15a1 1 0 0 0 1-1v-4") }
    val Banknote: ImageVector by lazy { lucide("Banknote", "TM4 6H20A2 2 0 0 1 22 8V16A2 2 0 0 1 20 18H4A2 2 0 0 1 2 16V8A2 2 0 0 1 4 6Z", "M10 12a2 2 0 1 0 4 0a2 2 0 1 0 -4 0Z", "M6 12h.01M18 12h.01") }
    val Receipt: ImageVector by lazy { lucide("Receipt", "TM4 2v20l2-1 2 1 2-1 2 1 2-1 2 1 2-1 2 1V2l-2 1-2-1-2 1-2-1-2 1-2-1-2 1Z", "M16 8h-6a2 2 0 1 0 0 4h4a2 2 0 1 1 0 4H8", "M12 17.5v-11") }
    val Store: ImageVector by lazy { lucide("Store", "m2 7 4.41-4.41A2 2 0 0 1 7.83 2h8.34a2 2 0 0 1 1.42.59L22 7", "TM4 12v8a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2v-8", "M15 22v-4a2 2 0 0 0-2-2h-2a2 2 0 0 0-2 2v4", "M2 7h20", "TM22 7v3a2 2 0 0 1-2 2a2.7 2.7 0 0 1-1.59-.63.7.7 0 0 0-.82 0A2.7 2.7 0 0 1 16 12a2.7 2.7 0 0 1-1.59-.63.7.7 0 0 0-.82 0A2.7 2.7 0 0 1 12 12a2.7 2.7 0 0 1-1.59-.63.7.7 0 0 0-.82 0A2.7 2.7 0 0 1 8 12a2.7 2.7 0 0 1-1.59-.63.7.7 0 0 0-.82 0A2.7 2.7 0 0 1 4 12a2 2 0 0 1-2-2V7") }
    val MapPin: ImageVector by lazy { lucide("MapPin", "TM20 10c0 4.993-5.539 10.193-7.399 11.799a1 1 0 0 1-1.202 0C9.539 20.193 4 14.993 4 10a8 8 0 0 1 16 0", "M9 10a3 3 0 1 0 6 0a3 3 0 1 0 -6 0Z") }
    val Map: ImageVector by lazy { lucide("Map", "TM14.106 5.553a2 2 0 0 0 1.788 0l3.659-1.83A1 1 0 0 1 21 4.619v12.764a1 1 0 0 1-.553.894l-4.553 2.277a2 2 0 0 1-1.788 0l-4.212-2.106a2 2 0 0 0-1.788 0l-3.659 1.83A1 1 0 0 1 3 19.381V6.618a1 1 0 0 1 .553-.894l4.553-2.277a2 2 0 0 1 1.788 0z", "M15 5.764v15", "M9 3.236v15") }
    val Building2: ImageVector by lazy { lucide("Building2", "TM6 22V4a2 2 0 0 1 2-2h8a2 2 0 0 1 2 2v18Z", "M6 12H4a2 2 0 0 0-2 2v6a2 2 0 0 0 2 2h2", "M18 9h2a2 2 0 0 1 2 2v9a2 2 0 0 1-2 2h-2", "M10 6h4", "M10 10h4", "M10 14h4", "M10 18h4") }
    val History: ImageVector by lazy { lucide("History", "GM3 12a9 9 0 1 0 18 0a9 9 0 1 0-18 0Z", "M3 12a9 9 0 1 0 9-9 9.75 9.75 0 0 0-6.74 2.74L3 8", "M3 3v5h5", "M12 7v5l4 2") }
    val List: ImageVector by lazy { lucide("List", "M3 12h.01", "M3 18h.01", "M3 6h.01", "M8 12h13", "M8 18h13", "M8 6h13") }
    val ListChecks: ImageVector by lazy { lucide("ListChecks", "m3 17 2 2 4-4", "m3 7 2 2 4-4", "M13 6h8", "M13 12h8", "M13 18h8") }
    val Filter: ImageVector by lazy { lucide("Filter", "TM22 3 L2 3 L10 12.46 L10 19 L14 21 L14 12.46 L22 3Z") }
    val Sun: ImageVector by lazy { lucide("Sun", "TM8 12a4 4 0 1 0 8 0a4 4 0 1 0 -8 0Z", "M12 2v2", "M12 20v2", "m4.93 4.93 1.41 1.41", "m17.66 17.66 1.41 1.41", "M2 12h2", "M20 12h2", "m6.34 17.66-1.41 1.41", "m19.07 4.93-1.41 1.41") }
    val Moon: ImageVector by lazy { lucide("Moon", "TM12 3a6 6 0 0 0 9 9 9 9 0 1 1-9-9Z") }
    val SunMoon: ImageVector by lazy { lucide("SunMoon", "TM12 8a2.83 2.83 0 0 0 4 4 4 4 0 1 1-4-4", "M12 2v2", "M12 20v2", "m4.9 4.9 1.4 1.4", "m17.7 17.7 1.4 1.4", "M2 12h2", "M20 12h2", "m6.3 17.7-1.4 1.4", "m19.1 4.9-1.4 1.4") }
    val QrCode: ImageVector by lazy { lucide("QrCode", "TM4 3H7A1 1 0 0 1 8 4V7A1 1 0 0 1 7 8H4A1 1 0 0 1 3 7V4A1 1 0 0 1 4 3Z", "TM17 3H20A1 1 0 0 1 21 4V7A1 1 0 0 1 20 8H17A1 1 0 0 1 16 7V4A1 1 0 0 1 17 3Z", "TM4 16H7A1 1 0 0 1 8 17V20A1 1 0 0 1 7 21H4A1 1 0 0 1 3 20V17A1 1 0 0 1 4 16Z", "M21 16h-3a2 2 0 0 0-2 2v3", "M21 21v.01", "M12 7v3a2 2 0 0 1-2 2H7", "M3 12h.01", "M12 3h.01", "M12 16v.01", "M16 12h1", "M21 12v.01", "M12 21v-1") }
    val Image: ImageVector by lazy { lucide("Image", "TM5 3H19A2 2 0 0 1 21 5V19A2 2 0 0 1 19 21H5A2 2 0 0 1 3 19V5A2 2 0 0 1 5 3Z", "M7 9a2 2 0 1 0 4 0a2 2 0 1 0 -4 0Z", "m21 15-3.086-3.086a2 2 0 0 0-2.828 0L6 21") }
    val Type: ImageVector by lazy { lucide("Type", "M4 7 L4 4 L20 4 L20 7", "M9 20L15 20", "M12 4L12 20") }
    val Move: ImageVector by lazy { lucide("Move", "M12 2v20", "m15 19-3 3-3-3", "m19 9 3 3-3 3", "M2 12h20", "m5 9-3 3 3 3", "m9 5 3-3 3 3") }
    val Grid3x3: ImageVector by lazy { lucide("Grid3x3", "TM5 3H19A2 2 0 0 1 21 5V19A2 2 0 0 1 19 21H5A2 2 0 0 1 3 19V5A2 2 0 0 1 5 3Z", "M3 9h18", "M3 15h18", "M9 3v18", "M15 3v18") }
    val Scissors: ImageVector by lazy { lucide("Scissors", "TM3 6a3 3 0 1 0 6 0a3 3 0 1 0 -6 0Z", "M8.12 8.12 12 12", "M20 4 8.12 15.88", "TM3 18a3 3 0 1 0 6 0a3 3 0 1 0 -6 0Z", "M14.8 14.8 20 20") }
    val Save: ImageVector by lazy { lucide("Save", "TM15.2 3a2 2 0 0 1 1.4.6l3.8 3.8a2 2 0 0 1 .6 1.4V19a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2z", "M17 21v-7a1 1 0 0 0-1-1H8a1 1 0 0 0-1 1v7", "M7 3v4a1 1 0 0 0 1 1h7") }
    val Send: ImageVector by lazy { lucide("Send", "TM14.536 21.686a.5.5 0 0 0 .937-.024l6.5-19a.496.496 0 0 0-.635-.635l-19 6.5a.5.5 0 0 0-.024.937l7.93 3.18a2 2 0 0 1 1.112 1.11z", "m21.854 2.147-10.94 10.939") }
    val Terminal: ImageVector by lazy { lucide("Terminal", "M4 17 L10 11 L4 5", "M12 19L20 19") }
    val Wrench: ImageVector by lazy { lucide("Wrench", "TM14.7 6.3a1 1 0 0 0 0 1.4l1.6 1.6a1 1 0 0 0 1.4 0l3.77-3.77a6 6 0 0 1-7.94 7.94l-6.91 6.91a2.12 2.12 0 0 1-3-3l6.91-6.91a6 6 0 0 1 7.94-7.94l-3.76 3.76z") }
    val Database: ImageVector by lazy { lucide("Database", "GM3 5V19A9 3 0 0 0 21 19V5A9 3 0 0 1 3 5Z", "M3 5a9 3 0 1 0 18 0a9 3 0 1 0 -18 0Z", "M3 5V19A9 3 0 0 0 21 19V5", "M3 12A9 3 0 0 0 21 12") }
    val Archive: ImageVector by lazy { lucide("Archive", "TM3 3H21A1 1 0 0 1 22 4V7A1 1 0 0 1 21 8H3A1 1 0 0 1 2 7V4A1 1 0 0 1 3 3Z", "TM4 8v11a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V8", "M10 12h4") }
    val Package: ImageVector by lazy { lucide("Package", "TM11 21.73a2 2 0 0 0 2 0l7-4A2 2 0 0 0 21 16V8a2 2 0 0 0-1-1.73l-7-4a2 2 0 0 0-2 0l-7 4A2 2 0 0 0 3 8v8a2 2 0 0 0 1 1.73z", "M12 22V12", "m3.3 7 7.703 4.734a2 2 0 0 0 1.994 0L20.7 7", "m7.5 4.27 9 5.15") }
    val Box: ImageVector by lazy { lucide("Box", "TM21 8a2 2 0 0 0-1-1.73l-7-4a2 2 0 0 0-2 0l-7 4A2 2 0 0 0 3 8v8a2 2 0 0 0 1 1.73l7 4a2 2 0 0 0 2 0l7-4A2 2 0 0 0 21 16Z", "m3.3 7 8.7 5 8.7-5", "M12 22V12") }
    val Boxes: ImageVector by lazy { lucide("Boxes", "TM2.97 12.92A2 2 0 0 0 2 14.63v3.24a2 2 0 0 0 .97 1.71l3 1.8a2 2 0 0 0 2.06 0L12 19v-5.5l-5-3-4.03 2.42Z", "m7 16.5-4.74-2.85", "m7 16.5 5-3", "M7 16.5v5.17", "TM12 13.5V19l3.97 2.38a2 2 0 0 0 2.06 0l3-1.8a2 2 0 0 0 .97-1.71v-3.24a2 2 0 0 0-.97-1.71L17 10.5l-5 3Z", "m17 16.5-5-3", "m17 16.5 4.74-2.85", "M17 16.5v5.17", "TM7.97 4.42A2 2 0 0 0 7 6.13v4.37l5 3 5-3V6.13a2 2 0 0 0-.97-1.71l-3-1.8a2 2 0 0 0-2.06 0l-3 1.8Z", "M12 8 7.26 5.15", "m12 8 4.74-2.85", "M12 13.5V8") }
    val Hash: ImageVector by lazy { lucide("Hash", "M4 9L20 9", "M4 15L20 15", "M10 3L8 21", "M16 3L14 21") }
    val Phone: ImageVector by lazy { lucide("Phone", "TM22 16.92v3a2 2 0 0 1-2.18 2 19.79 19.79 0 0 1-8.63-3.07 19.5 19.5 0 0 1-6-6 19.79 19.79 0 0 1-3.07-8.67A2 2 0 0 1 4.11 2h3a2 2 0 0 1 2 1.72 12.84 12.84 0 0 0 .7 2.81 2 2 0 0 1-.45 2.11L8.09 9.91a16 16 0 0 0 6 6l1.27-1.27a2 2 0 0 1 2.11-.45 12.84 12.84 0 0 0 2.81.7A2 2 0 0 1 22 16.92z") }
    val MessageCircle: ImageVector by lazy { lucide("MessageCircle", "TM7.9 20A9 9 0 1 0 4 16.1L2 22Z") }
    val FileDown: ImageVector by lazy { lucide("FileDown", "TM15 2H6a2 2 0 0 0-2 2v16a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V7Z", "M14 2v4a2 2 0 0 0 2 2h4", "M12 18v-6", "m9 15 3 3 3-3") }
    val FileUp: ImageVector by lazy { lucide("FileUp", "TM15 2H6a2 2 0 0 0-2 2v16a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V7Z", "M14 2v4a2 2 0 0 0 2 2h4", "M12 12v6", "m15 15-3-3-3 3") }
    val ToggleLeft: ImageVector by lazy { lucide("ToggleLeft", "M8 6H16A6 6 0 0 1 22 12V12A6 6 0 0 1 16 18H8A6 6 0 0 1 2 12V12A6 6 0 0 1 8 6Z", "M6 12a2 2 0 1 0 4 0a2 2 0 1 0 -4 0Z") }
    val Sparkles: ImageVector by lazy { lucide("Sparkles", "TM9.937 15.5A2 2 0 0 0 8.5 14.063l-6.135-1.582a.5.5 0 0 1 0-.962L8.5 9.936A2 2 0 0 0 9.937 8.5l1.582-6.135a.5.5 0 0 1 .963 0L14.063 8.5A2 2 0 0 0 15.5 9.937l6.135 1.581a.5.5 0 0 1 0 .964L15.5 14.063a2 2 0 0 0-1.437 1.437l-1.582 6.135a.5.5 0 0 1-.963 0z", "M20 3v4", "M22 5h-4", "M4 17v2", "M5 18H3") }
    val Shuffle: ImageVector by lazy { lucide("Shuffle", "m18 14 4 4-4 4", "m18 2 4 4-4 4", "M2 18h1.973a4 4 0 0 0 3.3-1.7l5.454-8.6a4 4 0 0 1 3.3-1.7H22", "M2 6h1.972a4 4 0 0 1 3.6 2.2", "M22 18h-6.041a4 4 0 0 1-3.3-1.8l-.359-.45") }
    val ArrowUp: ImageVector by lazy { lucide("ArrowUp", "m5 12 7-7 7 7", "M12 19V5") }
    val ArrowDown: ImageVector by lazy { lucide("ArrowDown", "M12 5v14", "m19 12-7 7-7-7") }
    val ArrowUpDown: ImageVector by lazy { lucide("ArrowUpDown", "m21 16-4 4-4-4", "M17 20V4", "m3 8 4-4 4 4", "M7 4v16") }
    val TrendingUp: ImageVector by lazy { lucide("TrendingUp", "M22 7 L13.5 15.5 L8.5 10.5 L2 17", "M16 7 L22 7 L22 13") }
    val TrendingDown: ImageVector by lazy { lucide("TrendingDown", "M22 17 L13.5 8.5 L8.5 13.5 L2 7", "M16 17 L22 17 L22 11") }
    val CircleDot: ImageVector by lazy { lucide("CircleDot", "TM2 12a10 10 0 1 0 20 0a10 10 0 1 0 -20 0Z", "M11 12a1 1 0 1 0 2 0a1 1 0 1 0 -2 0Z") }
    val WandSparkles: ImageVector by lazy { lucide("WandSparkles", "Tm21.64 3.64-1.28-1.28a1.21 1.21 0 0 0-1.72 0L2.36 18.64a1.21 1.21 0 0 0 0 1.72l1.28 1.28a1.2 1.2 0 0 0 1.72 0L21.64 5.36a1.2 1.2 0 0 0 0-1.72", "m14 7 3 3", "M5 6v4", "M19 14v4", "M10 2v2", "M7 8H3", "M21 16h-4", "M11 3H9") }
    val LayoutTemplate: ImageVector by lazy { lucide("LayoutTemplate", "TM4 3H20A1 1 0 0 1 21 4V9A1 1 0 0 1 20 10H4A1 1 0 0 1 3 9V4A1 1 0 0 1 4 3Z", "TM4 14H11A1 1 0 0 1 12 15V20A1 1 0 0 1 11 21H4A1 1 0 0 1 3 20V15A1 1 0 0 1 4 14Z", "TM17 14H20A1 1 0 0 1 21 15V20A1 1 0 0 1 20 21H17A1 1 0 0 1 16 20V15A1 1 0 0 1 17 14Z") }
    val MousePointer2: ImageVector by lazy { lucide("MousePointer2", "TM4.037 4.688a.495.495 0 0 1 .651-.651l16 6.5a.5.5 0 0 1-.063.947l-6.124 1.58a2 2 0 0 0-1.438 1.435l-1.579 6.126a.5.5 0 0 1-.947.063z") }
    val ClipboardList: ImageVector by lazy { lucide("ClipboardList", "TM9 2H15A1 1 0 0 1 16 3V5A1 1 0 0 1 15 6H9A1 1 0 0 1 8 5V3A1 1 0 0 1 9 2Z", "TM16 4h2a2 2 0 0 1 2 2v14a2 2 0 0 1-2 2H6a2 2 0 0 1-2-2V6a2 2 0 0 1 2-2h2", "M12 11h4", "M12 16h4", "M8 11h.01", "M8 16h.01") }
    val CircleUser: ImageVector by lazy { lucide("CircleUser", "TM2 12a10 10 0 1 0 20 0a10 10 0 1 0 -20 0Z", "M9 10a3 3 0 1 0 6 0a3 3 0 1 0 -6 0Z", "M7 20.662V19a2 2 0 0 1 2-2h6a2 2 0 0 1 2 2v1.662") }
    val Coins: ImageVector by lazy { lucide("Coins", "TM2 8a6 6 0 1 0 12 0a6 6 0 1 0 -12 0Z", "TM18.09 10.37A6 6 0 1 1 10.34 18", "M7 6h1v4", "m16.71 13.88.7.71-2.82 2.82") }
    val Percent: ImageVector by lazy { lucide("Percent", "M19 5L5 19", "TM4 6.5a2.5 2.5 0 1 0 5 0a2.5 2.5 0 1 0 -5 0Z", "TM15 17.5a2.5 2.5 0 1 0 5 0a2.5 2.5 0 1 0 -5 0Z") }
    val FileCheck: ImageVector by lazy { lucide("FileCheck", "TM15 2H6a2 2 0 0 0-2 2v16a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V7Z", "M14 2v4a2 2 0 0 0 2 2h4", "m9 15 2 2 4-4") }
    val Folder: ImageVector by lazy { lucide("Folder", "TM20 20a2 2 0 0 0 2-2V8a2 2 0 0 0-2-2h-7.9a2 2 0 0 1-1.69-.9L9.6 3.9A2 2 0 0 0 7.93 3H4a2 2 0 0 0-2 2v13a2 2 0 0 0 2 2Z") }
    val Play: ImageVector by lazy { lucide("Play", "TM6 3 L20 12 L6 21 L6 3Z") }
    val Pause: ImageVector by lazy { lucide("Pause", "TM15 4H17A1 1 0 0 1 18 5V19A1 1 0 0 1 17 20H15A1 1 0 0 1 14 19V5A1 1 0 0 1 15 4Z", "TM7 4H9A1 1 0 0 1 10 5V19A1 1 0 0 1 9 20H7A1 1 0 0 1 6 19V5A1 1 0 0 1 7 4Z") }
    val Square: ImageVector by lazy { lucide("Square", "M5 3H19A2 2 0 0 1 21 5V19A2 2 0 0 1 19 21H5A2 2 0 0 1 3 19V5A2 2 0 0 1 5 3Z") }
    val SquareCheck: ImageVector by lazy { lucide("SquareCheck", "TM5 3H19A2 2 0 0 1 21 5V19A2 2 0 0 1 19 21H5A2 2 0 0 1 3 19V5A2 2 0 0 1 5 3Z", "m9 12 2 2 4-4") }
    val Binary: ImageVector by lazy { lucide("Binary", "M16 14H16A2 2 0 0 1 18 16V18A2 2 0 0 1 16 20H16A2 2 0 0 1 14 18V16A2 2 0 0 1 16 14Z", "M8 4H8A2 2 0 0 1 10 6V8A2 2 0 0 1 8 10H8A2 2 0 0 1 6 8V6A2 2 0 0 1 8 4Z", "M6 20h4", "M14 10h4", "M6 14h2v6", "M14 4h2v6") }
    val ArrowRightLeft: ImageVector by lazy { lucide("ArrowRightLeft", "m16 3 4 4-4 4", "M20 7H4", "m8 21-4-4 4-4", "M4 17h16") }
    val ExternalLink: ImageVector by lazy { lucide("ExternalLink", "M15 3h6v6", "M10 14 21 3", "M18 13v6a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V8a2 2 0 0 1 2-2h6") }
    val House: ImageVector by lazy { lucide("House", "M15 21v-8a1 1 0 0 0-1-1h-4a1 1 0 0 0-1 1v8", "TM3 10a2 2 0 0 1 .709-1.528l7-5.999a2 2 0 0 1 2.582 0l7 5.999A2 2 0 0 1 21 10v9a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2z") }
    val AlignLeft: ImageVector by lazy { lucide("AlignLeft", "M15 12H3", "M17 18H3", "M21 6H3") }
    val AlignCenter: ImageVector by lazy { lucide("AlignCenter", "M17 12H7", "M19 18H5", "M21 6H3") }
    val AlignRight: ImageVector by lazy { lucide("AlignRight", "M21 12H9", "M21 18H7", "M21 6H3") }
    val Bold: ImageVector by lazy { lucide("Bold", "M6 12h9a4 4 0 0 1 0 8H7a1 1 0 0 1-1-1V5a1 1 0 0 1 1-1h7a4 4 0 0 1 0 8") }
    val Minus: ImageVector by lazy { lucide("Minus", "M5 12h14") }
    val Volume2: ImageVector by lazy { lucide("Volume2", "TM11 4.702a.705.705 0 0 0-1.203-.498L6.413 7.587A1.4 1.4 0 0 1 5.416 8H3a1 1 0 0 0-1 1v6a1 1 0 0 0 1 1h2.416a1.4 1.4 0 0 1 .997.413l3.383 3.384A.705.705 0 0 0 11 19.298z", "M16 9a5 5 0 0 1 0 6", "M19.364 18.364a9 9 0 0 0 0-12.728") }
    val VolumeX: ImageVector by lazy { lucide("VolumeX", "TM11 4.702a.705.705 0 0 0-1.203-.498L6.413 7.587A1.4 1.4 0 0 1 5.416 8H3a1 1 0 0 0-1 1v6a1 1 0 0 0 1 1h2.416a1.4 1.4 0 0 1 .997.413l3.383 3.384A.705.705 0 0 0 11 19.298z", "M22 9L16 15", "M16 9L22 15") }
    val Maximize2: ImageVector by lazy { lucide("Maximize2", "M15 3 L21 3 L21 9", "M9 21 L3 21 L3 15", "M21 3L14 10", "M3 21L10 14") }
    val Minimize2: ImageVector by lazy { lucide("Minimize2", "M4 14 L10 14 L10 20", "M20 10 L14 10 L14 4", "M14 10L21 3", "M3 21L10 14") }
    val Calculator: ImageVector by lazy { lucide("Calculator", "TM6 2H18A2 2 0 0 1 20 4V20A2 2 0 0 1 18 22H6A2 2 0 0 1 4 20V4A2 2 0 0 1 6 2Z", "M8 6L16 6", "M16 14L16 18", "M16 10h.01", "M12 10h.01", "M8 10h.01", "M12 14h.01", "M8 14h.01", "M12 18h.01", "M8 18h.01") }
    val ZoomIn: ImageVector by lazy { lucide("ZoomIn", "TM3 11a8 8 0 1 0 16 0a8 8 0 1 0 -16 0Z", "M21 21L16.65 16.65", "M11 8L11 14", "M8 11L14 11") }
    val ZoomOut: ImageVector by lazy { lucide("ZoomOut", "TM3 11a8 8 0 1 0 16 0a8 8 0 1 0 -16 0Z", "M21 21L16.65 16.65", "M8 11L14 11") }
    val Undo2: ImageVector by lazy { lucide("Undo2", "M9 14 4 9l5-5", "M4 9h10.5a5.5 5.5 0 0 1 5.5 5.5a5.5 5.5 0 0 1-5.5 5.5H11") }
    val Redo2: ImageVector by lazy { lucide("Redo2", "m15 14 5-5-5-5", "M20 9H9.5A5.5 5.5 0 0 0 4 14.5A5.5 5.5 0 0 0 9.5 20H13") }
    val RotateCw: ImageVector by lazy { lucide("RotateCw", "M21 12a9 9 0 1 1-9-9c2.52 0 4.93 1 6.74 2.74L21 8", "M21 3v5h-5") }
    val ListFilter: ImageVector by lazy { lucide("ListFilter", "M3 6h18", "M7 12h10", "M10 18h4") }
    val CalendarDays: ImageVector by lazy { lucide("CalendarDays", "M8 2v4", "M16 2v4", "TM5 4H19A2 2 0 0 1 21 6V20A2 2 0 0 1 19 22H5A2 2 0 0 1 3 20V6A2 2 0 0 1 5 4Z", "M3 10h18", "M8 14h.01", "M12 14h.01", "M16 14h.01", "M8 18h.01", "M12 18h.01", "M16 18h.01") }
    val BadgeCheck: ImageVector by lazy { lucide("BadgeCheck", "TM3.85 8.62a4 4 0 0 1 4.78-4.77 4 4 0 0 1 6.74 0 4 4 0 0 1 4.78 4.78 4 4 0 0 1 0 6.74 4 4 0 0 1-4.77 4.78 4 4 0 0 1-6.75 0 4 4 0 0 1-4.78-4.77 4 4 0 0 1 0-6.76Z", "m9 12 2 2 4-4") }
    val CircleAlert: ImageVector by lazy { lucide("CircleAlert", "TM2 12a10 10 0 1 0 20 0a10 10 0 1 0 -20 0Z", "M12 8L12 12", "M12 16L12.01 16") }
    val CircleHelp: ImageVector by lazy { lucide("CircleHelp", "TM2 12a10 10 0 1 0 20 0a10 10 0 1 0 -20 0Z", "M9.09 9a3 3 0 0 1 5.83 1c0 2-3 3-3 3", "M12 17h.01") }
    val Hourglass: ImageVector by lazy { lucide("Hourglass", "M5 22h14", "M5 2h14", "TM17 22v-4.172a2 2 0 0 0-.586-1.414L12 12l-4.414 4.414A2 2 0 0 0 7 17.828V22", "TM7 2v4.172a2 2 0 0 0 .586 1.414L12 12l4.414-4.414A2 2 0 0 0 17 6.172V2") }
    val Flame: ImageVector by lazy { lucide("Flame", "TM8.5 14.5A2.5 2.5 0 0 0 11 12c0-1.38-.5-2-1-3-1.072-2.143-.224-4.054 2-6 .5 2.5 2 4.9 4 6.5 2 1.6 3 3.5 3 5.5a7 7 0 1 1-14 0c0-1.153.433-2.294 1-3a2.5 2.5 0 0 0 2.5 2.5z") }
    val Rss: ImageVector by lazy { lucide("Rss", "M4 11a9 9 0 0 1 9 9", "M4 4a16 16 0 0 1 16 16", "M4 19a1 1 0 1 0 2 0a1 1 0 1 0 -2 0Z") }
    val Radio: ImageVector by lazy { lucide("Radio", "M4.9 19.1C1 15.2 1 8.8 4.9 4.9", "M7.8 16.2c-2.3-2.3-2.3-6.1 0-8.5", "M10 12a2 2 0 1 0 4 0a2 2 0 1 0 -4 0Z", "M16.2 7.8c2.3 2.3 2.3 6.1 0 8.5", "M19.1 4.9C23 8.8 23 15.1 19.1 19") }
    val RadioTower: ImageVector by lazy { lucide("RadioTower", "M4.9 16.1C1 12.2 1 5.8 4.9 1.9", "M7.8 4.7a6.14 6.14 0 0 0-.8 7.5", "TM10 9a2 2 0 1 0 4 0a2 2 0 1 0 -4 0Z", "M16.2 4.8c2 2 2.26 5.11.8 7.47", "M19.1 1.9a9.96 9.96 0 0 1 0 14.1", "M9.5 18h5", "Tm8 22 4-11 4 11") }
    val EthernetPort: ImageVector by lazy { lucide("EthernetPort", "Tm15 20 3-3h2a2 2 0 0 0 2-2V6a2 2 0 0 0-2-2H4a2 2 0 0 0-2 2v9a2 2 0 0 0 2 2h2l3 3z", "M6 8v1", "M10 8v1", "M14 8v1", "M18 8v1") }
    val Waypoints: ImageVector by lazy { lucide("Waypoints", "TM9.5 4.5a2.5 2.5 0 1 0 5 0a2.5 2.5 0 1 0 -5 0Z", "m10.2 6.3-3.9 3.9", "TM2 12a2.5 2.5 0 1 0 5 0a2.5 2.5 0 1 0 -5 0Z", "M7 12h10", "TM17 12a2.5 2.5 0 1 0 5 0a2.5 2.5 0 1 0 -5 0Z", "m13.8 17.7 3.9-3.9", "TM9.5 19.5a2.5 2.5 0 1 0 5 0a2.5 2.5 0 1 0 -5 0Z") }
    val SatelliteDish: ImageVector by lazy { lucide("SatelliteDish", "TM4 10a7.31 7.31 0 0 0 10 10Z", "m9 15 3-3", "M17 13a6 6 0 0 0-6-6", "TM21 13A10 10 0 0 0 11 3") }
    val Split: ImageVector by lazy { lucide("Split", "M16 3h5v5", "M8 3H3v5", "M12 22v-8.3a4 4 0 0 0-1.172-2.872L3 3", "m15 9 6-6") }
    val Merge: ImageVector by lazy { lucide("Merge", "m8 6 4-4 4 4", "M12 2v10.3a4 4 0 0 1-1.172 2.872L4 22", "m20 22-5-5") }
    val Link2: ImageVector by lazy { lucide("Link2", "M9 17H7A5 5 0 0 1 7 7h2", "M15 7h2a5 5 0 1 1 0 10h-2", "M8 12L16 12") }
    val Link2Off: ImageVector by lazy { lucide("Link2Off", "M9 17H7A5 5 0 0 1 7 7", "M15 7h2a5 5 0 0 1 4 8", "M8 12L12 12", "M2 2L22 22") }
    val GripVertical: ImageVector by lazy { lucide("GripVertical", "M8 12a1 1 0 1 0 2 0a1 1 0 1 0 -2 0Z", "M8 5a1 1 0 1 0 2 0a1 1 0 1 0 -2 0Z", "M8 19a1 1 0 1 0 2 0a1 1 0 1 0 -2 0Z", "M14 12a1 1 0 1 0 2 0a1 1 0 1 0 -2 0Z", "M14 5a1 1 0 1 0 2 0a1 1 0 1 0 -2 0Z", "M14 19a1 1 0 1 0 2 0a1 1 0 1 0 -2 0Z") }
    val CopyPlus: ImageVector by lazy { lucide("CopyPlus", "M15 12L15 18", "M12 15L18 15", "TM10 8H20A2 2 0 0 1 22 10V20A2 2 0 0 1 20 22H10A2 2 0 0 1 8 20V10A2 2 0 0 1 10 8Z", "M4 16c-1.1 0-2-.9-2-2V4c0-1.1.9-2 2-2h10c1.1 0 2 .9 2 2") }
    val FilePlus2: ImageVector by lazy { lucide("FilePlus2", "TM4 22h14a2 2 0 0 0 2-2V7l-5-5H6a2 2 0 0 0-2 2v4", "M14 2v4a2 2 0 0 0 2 2h4", "M3 15h6", "M6 12v6") }
    val ClipboardCopy: ImageVector by lazy { lucide("ClipboardCopy", "TM9 2H15A1 1 0 0 1 16 3V5A1 1 0 0 1 15 6H9A1 1 0 0 1 8 5V3A1 1 0 0 1 9 2Z", "TM8 4H6a2 2 0 0 0-2 2v14a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2v-2", "M16 4h2a2 2 0 0 1 2 2v4", "M21 14H11", "m15 10-4 4 4 4") }
    val ShoppingCart: ImageVector by lazy { lucide("ShoppingCart", "GM5.1 7h16l-1.6 7.5a2 2 0 0 1-2 1.6H8.7a2 2 0 0 1-2-1.6Z", "M7 21a1 1 0 1 0 2 0a1 1 0 1 0 -2 0Z", "M18 21a1 1 0 1 0 2 0a1 1 0 1 0 -2 0Z", "M2.05 2.05h2l2.66 12.42a2 2 0 0 0 2 1.58h9.78a2 2 0 0 0 1.95-1.57l1.65-7.43H5.12") }
    val HandCoins: ImageVector by lazy { lucide("HandCoins", "M11 15h2a2 2 0 1 0 0-4h-3c-.6 0-1.1.2-1.4.6L3 17", "m7 21 1.6-1.4c.3-.4.8-.6 1.4-.6h4c1.1 0 2.1-.4 2.8-1.2l4.6-4.4a2 2 0 0 0-2.75-2.91l-4.2 3.9", "m2 16 6 6", "TM13.1 9a2.9 2.9 0 1 0 5.8 0a2.9 2.9 0 1 0 -5.8 0Z", "TM3 5a3 3 0 1 0 6 0a3 3 0 1 0 -6 0Z") }
    val ReceiptText: ImageVector by lazy { lucide("ReceiptText", "TM4 2v20l2-1 2 1 2-1 2 1 2-1 2 1 2-1 2 1V2l-2 1-2-1-2 1-2-1-2 1-2-1-2 1Z", "M14 8H8", "M16 12H8", "M13 16H8") }
    val BadgePercent: ImageVector by lazy { lucide("BadgePercent", "TM3.85 8.62a4 4 0 0 1 4.78-4.77 4 4 0 0 1 6.74 0 4 4 0 0 1 4.78 4.78 4 4 0 0 1 0 6.74 4 4 0 0 1-4.77 4.78 4 4 0 0 1-6.75 0 4 4 0 0 1-4.78-4.77 4 4 0 0 1 0-6.76Z", "m15 9-6 6", "M9 9h.01", "M15 15h.01") }
    val CloudDownload: ImageVector by lazy { lucide("CloudDownload", "M12 13v8l-4-4", "m12 21 4-4", "TM4.393 15.269A7 7 0 1 1 15.71 8h1.79a4.5 4.5 0 0 1 2.436 8.284") }
    val CloudUpload: ImageVector by lazy { lucide("CloudUpload", "M12 13v8", "TM4 14.899A7 7 0 1 1 15.71 8h1.79a4.5 4.5 0 0 1 2.5 8.242", "m8 17 4-4 4 4") }
    val ServerCog: ImageVector by lazy { lucide("ServerCog", "TM9 12a3 3 0 1 0 6 0a3 3 0 1 0 -6 0Z", "TM4.5 10H4a2 2 0 0 1-2-2V4a2 2 0 0 1 2-2h16a2 2 0 0 1 2 2v4a2 2 0 0 1-2 2h-.5", "TM4.5 14H4a2 2 0 0 0-2 2v4a2 2 0 0 0 2 2h16a2 2 0 0 0 2-2v-4a2 2 0 0 0-2-2h-.5", "M6 6h.01", "M6 18h.01", "m15.7 13.4-.9-.3", "m9.2 10.9-.9-.3", "m10.6 15.7.3-.9", "m13.6 15.7-.4-1", "m10.8 9.3-.4-1", "m8.3 13.6 1-.4", "m14.7 10.8 1-.4", "m13.4 8.3-.3.9") }
    val FileCode2: ImageVector by lazy { lucide("FileCode2", "TM4 22h14a2 2 0 0 0 2-2V7l-5-5H6a2 2 0 0 0-2 2v4", "M14 2v4a2 2 0 0 0 2 2h4", "m5 12-3 3 3 3", "m9 18 3-3-3-3") }
    val CodeXml: ImageVector by lazy { lucide("CodeXml", "m18 16 4-4-4-4", "m6 8-4 4 4 4", "m14.5 4-5 16") }
    val SquareTerminal: ImageVector by lazy { lucide("SquareTerminal", "m7 11 2-2-2-2", "M11 13h4", "TM5 3H19A2 2 0 0 1 21 5V19A2 2 0 0 1 19 21H5A2 2 0 0 1 3 19V5A2 2 0 0 1 5 3Z") }
    val Warehouse: ImageVector by lazy { lucide("Warehouse", "TM22 8.35V20a2 2 0 0 1-2 2H4a2 2 0 0 1-2-2V8.35A2 2 0 0 1 3.26 6.5l8-3.2a2 2 0 0 1 1.48 0l8 3.2A2 2 0 0 1 22 8.35Z", "M6 18h12", "M6 14h12", "M6 10H18V22H6Z") }
    val PackagePlus: ImageVector by lazy { lucide("PackagePlus", "M16 16h6", "M19 13v6", "TM21 10V8a2 2 0 0 0-1-1.73l-7-4a2 2 0 0 0-2 0l-7 4A2 2 0 0 0 3 8v8a2 2 0 0 0 1 1.73l7 4a2 2 0 0 0 2 0l2-1.14", "m7.5 4.27 9 5.15", "M3.29 7 L12 12 L20.71 7", "M12 22L12 12") }
    val PackageMinus: ImageVector by lazy { lucide("PackageMinus", "M16 16h6", "TM21 10V8a2 2 0 0 0-1-1.73l-7-4a2 2 0 0 0-2 0l-7 4A2 2 0 0 0 3 8v8a2 2 0 0 0 1 1.73l7 4a2 2 0 0 0 2 0l2-1.14", "m7.5 4.27 9 5.15", "M3.29 7 L12 12 L20.71 7", "M12 22L12 12") }
    val ArrowLeftRight: ImageVector by lazy { lucide("ArrowLeftRight", "M8 3 4 7l4 4", "M4 7h16", "m16 21 4-4-4-4", "M20 17H4") }
    val Barcode: ImageVector by lazy { lucide("Barcode", "M3 5v14", "M8 5v14", "M12 5v14", "M17 5v14", "M21 5v14") }
    val ScanBarcode: ImageVector by lazy { lucide("ScanBarcode", "GM5 3h14a2 2 0 0 1 2 2v14a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2Z", "M3 7V5a2 2 0 0 1 2-2h2", "M17 3h2a2 2 0 0 1 2 2v2", "M21 17v2a2 2 0 0 1-2 2h-2", "M7 21H5a2 2 0 0 1-2-2v-2", "M8 7v10", "M12 7v10", "M17 7v10") }
    val ArrowDownToLine: ImageVector by lazy { lucide("ArrowDownToLine", "M12 17V3", "m6 11 6 6 6-6", "M19 21H5") }
    val ArrowUpFromLine: ImageVector by lazy { lucide("ArrowUpFromLine", "m18 9-6-6-6 6", "M12 3v14", "M5 21h14") }
    val Fingerprint: ImageVector by lazy { lucide("Fingerprint", "M12 10a2 2 0 0 0-2 2c0 1.02-.1 2.51-.26 4", "M14 13.12c0 2.38 0 6.38-1 8.88", "M17.29 21.02c.12-.6.43-2.3.5-3.02", "M2 12a10 10 0 0 1 18-6", "M2 16h.01", "M21.8 16c.2-2 .131-5.354 0-6", "M5 19.5C5.5 18 6 15 6 12a6 6 0 0 1 .34-2", "M8.65 22c.21-.66.45-1.32.57-2", "M9 6.8a6 6 0 0 1 9 5.2v2") }
    val Bot: ImageVector by lazy { lucide("Bot", "M12 8V4H8", "TM6 8H18A2 2 0 0 1 20 10V18A2 2 0 0 1 18 20H6A2 2 0 0 1 4 18V10A2 2 0 0 1 6 8Z", "M2 14h2", "M20 14h2", "M15 13v2", "M9 13v2") }
    val MonitorSmartphone: ImageVector by lazy { lucide("MonitorSmartphone", "GM4 4h12a2 2 0 0 1 2 2v2h-2a2 2 0 0 0-2 2v5H4a2 2 0 0 1-2-2V6a2 2 0 0 1 2-2Z", "M18 8V6a2 2 0 0 0-2-2H4a2 2 0 0 0-2 2v7a2 2 0 0 0 2 2h8", "M10 19v-3.96 3.15", "M7 19h5", "TM18 12H20A2 2 0 0 1 22 14V20A2 2 0 0 1 20 22H18A2 2 0 0 1 16 20V14A2 2 0 0 1 18 12Z") }
    val Building: ImageVector by lazy { lucide("Building", "TM6 2H18A2 2 0 0 1 20 4V20A2 2 0 0 1 18 22H6A2 2 0 0 1 4 20V4A2 2 0 0 1 6 2Z", "M9 22v-4h6v4", "M8 6h.01", "M16 6h.01", "M12 6h.01", "M12 10h.01", "M12 14h.01", "M16 10h.01", "M16 14h.01", "M8 10h.01", "M8 14h.01") }
    val Crown: ImageVector by lazy { lucide("Crown", "TM11.562 3.266a.5.5 0 0 1 .876 0L15.39 8.87a1 1 0 0 0 1.516.294L21.183 5.5a.5.5 0 0 1 .798.519l-2.834 10.246a1 1 0 0 1-.956.734H5.81a1 1 0 0 1-.957-.734L2.02 6.02a.5.5 0 0 1 .798-.519l4.276 3.664a1 1 0 0 0 1.516-.294z", "M5 21h14") }
    val Target: ImageVector by lazy { lucide("Target", "TM2 12a10 10 0 1 0 20 0a10 10 0 1 0 -20 0Z", "M6 12a6 6 0 1 0 12 0a6 6 0 1 0 -12 0Z", "M10 12a2 2 0 1 0 4 0a2 2 0 1 0 -4 0Z") }
    val Gift: ImageVector by lazy { lucide("Gift", "TM4 8h16a1 1 0 0 1 1 1v2a1 1 0 0 1-1 1H4a1 1 0 0 1-1-1V9a1 1 0 0 1 1-1Z", "M12 8v13", "TM19 12v7a2 2 0 0 1-2 2H7a2 2 0 0 1-2-2v-7", "TM7.5 8a2.5 2.5 0 0 1 0-5A4.8 8 0 0 1 12 8a4.8 8 0 0 1 4.5-5 2.5 2.5 0 0 1 0 5") }
    val LayoutGrid: ImageVector by lazy { lucide("LayoutGrid", "TM4 3H9A1 1 0 0 1 10 4V9A1 1 0 0 1 9 10H4A1 1 0 0 1 3 9V4A1 1 0 0 1 4 3Z", "TM15 3H20A1 1 0 0 1 21 4V9A1 1 0 0 1 20 10H15A1 1 0 0 1 14 9V4A1 1 0 0 1 15 3Z", "TM15 14H20A1 1 0 0 1 21 15V20A1 1 0 0 1 20 21H15A1 1 0 0 1 14 20V15A1 1 0 0 1 15 14Z", "TM4 14H9A1 1 0 0 1 10 15V20A1 1 0 0 1 9 21H4A1 1 0 0 1 3 20V15A1 1 0 0 1 4 14Z") }
    val ScanFace: ImageVector by lazy { lucide("ScanFace", "GM5 3h14a2 2 0 0 1 2 2v14a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2Z", "M3 7V5a2 2 0 0 1 2-2h2", "M17 3h2a2 2 0 0 1 2 2v2", "M21 17v2a2 2 0 0 1-2 2h-2", "M7 21H5a2 2 0 0 1-2-2v-2", "M8 14s1.5 2 4 2 4-2 4-2", "M9 9h.01", "M15 9h.01") }
    val AppWindow: ImageVector by lazy { lucide("AppWindow", "TM4 4H20A2 2 0 0 1 22 6V18A2 2 0 0 1 20 20H4A2 2 0 0 1 2 18V6A2 2 0 0 1 4 4Z", "M10 4v4", "M2 8h20", "M6 4v4") }
    val Key: ImageVector by lazy { lucide("Key", "m15.5 7.5 2.3 2.3a1 1 0 0 0 1.4 0l2.1-2.1a1 1 0 0 0 0-1.4L19 4", "m21 2-9.6 9.6", "TM2 15.5a5.5 5.5 0 1 0 11 0a5.5 5.5 0 1 0 -11 0Z") }
    val Palette: ImageVector by lazy { lucide("Palette", "FM13 6.5a0.5 0.5 0 1 0 1 0a0.5 0.5 0 1 0 -1 0Z", "FM17 10.5a0.5 0.5 0 1 0 1 0a0.5 0.5 0 1 0 -1 0Z", "FM8 7.5a0.5 0.5 0 1 0 1 0a0.5 0.5 0 1 0 -1 0Z", "FM6 12.5a0.5 0.5 0 1 0 1 0a0.5 0.5 0 1 0 -1 0Z", "TM12 2C6.5 2 2 6.5 2 12s4.5 10 10 10c.926 0 1.648-.746 1.648-1.688 0-.437-.18-.835-.437-1.125-.29-.289-.438-.652-.438-1.125a1.64 1.64 0 0 1 1.668-1.668h1.996c3.051 0 5.555-2.503 5.555-5.554C21.965 6.012 17.461 2 12 2z") }
    val Brush: ImageVector by lazy { lucide("Brush", "Tm9.06 11.9 8.07-8.06a2.85 2.85 0 1 1 4.03 4.03l-8.06 8.08", "TM7.07 14.94c-1.66 0-3 1.35-3 3.02 0 1.33-2.5 1.52-2 2.02 1.08 1.1 2.49 2.02 4 2.02 2.2 0 4-1.8 4-4.04a3.01 3.01 0 0 0-3-3.02z") }
    val Mail: ImageVector by lazy { lucide("Mail", "TM4 4H20A2 2 0 0 1 22 6V18A2 2 0 0 1 20 20H4A2 2 0 0 1 2 18V6A2 2 0 0 1 4 4Z", "m22 7-8.97 5.7a1.94 1.94 0 0 1-2.06 0L2 7") }
    val CalendarPlus: ImageVector by lazy { lucide("CalendarPlus", "GM5 4h14a2 2 0 0 1 2 2v7h-5a3 3 0 0 0-3 3v6H5a2 2 0 0 1-2-2V6a2 2 0 0 1 2-2Z", "M8 2v4", "M16 2v4", "M21 13V6a2 2 0 0 0-2-2H5a2 2 0 0 0-2 2v14a2 2 0 0 0 2 2h8", "M3 10h18", "M16 19h6", "M19 16v6") }
    val Megaphone: ImageVector by lazy { lucide("Megaphone", "Tm3 11 18-5v12L3 14v-3z", "M11.6 16.8a3 3 0 1 1-5.8-1.6") }
    val Film: ImageVector by lazy { lucide("Film", "TM5 3H19A2 2 0 0 1 21 5V19A2 2 0 0 1 19 21H5A2 2 0 0 1 3 19V5A2 2 0 0 1 5 3Z", "M7 3v18", "M3 7.5h4", "M3 12h18", "M3 16.5h4", "M17 3v18", "M17 7.5h4", "M17 16.5h4") }
    val MousePointerClick: ImageVector by lazy { lucide("MousePointerClick", "M14 4.1 12 6", "m5.1 8-2.9-.8", "m6 12-1.9 2", "M7.2 2.2 8 5.1", "TM9.037 9.69a.498.498 0 0 1 .653-.653l11 4.5a.5.5 0 0 1-.074.949l-4.349 1.041a1 1 0 0 0-.74.739l-1.04 4.35a.5.5 0 0 1-.95.074z") }
    val BellOff: ImageVector by lazy { lucide("BellOff", "M10.268 21a2 2 0 0 0 3.464 0", "TM17 17H4a1 1 0 0 1-.74-1.673C4.59 13.956 6 12.499 6 8a6 6 0 0 1 .258-1.742", "M8.668 3.01A6 6 0 0 1 18 8c0 2.687.77 4.653 1.707 6.05", "m2 2 20 20") }
    val Pin: ImageVector by lazy { lucide("Pin", "M12 17v5", "TM9 10.76a2 2 0 0 1-1.11 1.79l-1.78.9A2 2 0 0 0 5 15.24V16a1 1 0 0 0 1 1h12a1 1 0 0 0 1-1v-.76a2 2 0 0 0-1.11-1.79l-1.78-.9A2 2 0 0 1 15 10.76V7a1 1 0 0 1 1-1 2 2 0 0 0 0-4H8a2 2 0 0 0 0 4 1 1 0 0 1 1 1z") }
    val Rocket: ImageVector by lazy { lucide("Rocket", "TM4.5 16.5c-1.5 1.26-2 5-2 5s3.74-.5 5-2c.71-.84.7-2.13-.09-2.91a2.18 2.18 0 0 0-2.91-.09z", "Tm12 15-3-3a22 22 0 0 1 2-3.95A12.88 12.88 0 0 1 22 2c0 2.72-.78 7.5-6 11a22.35 22.35 0 0 1-4 2z", "TM9 12H4s.55-3.03 2-4c1.62-1.08 5 0 5 0", "M12 15v5s3.03-.55 4-2c1.08-1.62 0-5 0-5") }
    val Fuel: ImageVector by lazy { lucide("Fuel", "M14 13h2a2 2 0 0 1 2 2v2a2 2 0 0 0 4 0v-6.998a2 2 0 0 0-.59-1.42L18 5", "TM14 21V5a2 2 0 0 0-2-2H5a2 2 0 0 0-2 2v16", "M2 21h13", "M3 9h11") }
    val BatteryCharging: ImageVector by lazy { lucide("BatteryCharging", "GM4 7h12a2 2 0 0 1 2 2v6a2 2 0 0 1-2 2H4a2 2 0 0 1-2-2V9a2 2 0 0 1 2-2Z", "m11 7-3 5h4l-3 5", "M14.856 6H16a2 2 0 0 1 2 2v8a2 2 0 0 1-2 2h-2.935", "M22 14v-4", "M5.14 18H4a2 2 0 0 1-2-2V8a2 2 0 0 1 2-2h2.936") }
    val Handshake: ImageVector by lazy { lucide("Handshake", "GM3 4H11L13 3H20L21 14L19 14.5L16 18L13.5 20.3L8.5 20.5L2 14Z", "m11 17 2 2a1 1 0 1 0 3-3", "m14 14 2.5 2.5a1 1 0 1 0 3-3l-3.88-3.88a3 3 0 0 0-4.24 0l-.88.88a1 1 0 1 1-3-3l2.81-2.81a5.79 5.79 0 0 1 7.06-.87l.47.28a2 2 0 0 0 1.42.25L21 4", "m21 3 1 11h-2", "M3 3 2 14l6.5 6.5a1 1 0 1 0 3-3", "M3 4h8") }
    val Scale: ImageVector by lazy { lucide("Scale", "M12 3v18", "m19 8 3 8a5 5 0 0 1-6 0zV7", "M3 7h1a17 17 0 0 0 8-2 17 17 0 0 0 8 2h1", "m5 8 3 8a5 5 0 0 1-6 0zV7", "M7 21h10") }
    val Ellipsis: ImageVector by lazy { lucide("Ellipsis", "M11 12a1 1 0 1 0 2 0a1 1 0 1 0 -2 0Z", "M18 12a1 1 0 1 0 2 0a1 1 0 1 0 -2 0Z", "M4 12a1 1 0 1 0 2 0a1 1 0 1 0 -2 0Z") }
    val Truck: ImageVector by lazy { lucide("Truck", "GM15 8h3l4 5v5h-7Z", "TM14 18V6a2 2 0 0 0-2-2H4a2 2 0 0 0-2 2v11a1 1 0 0 0 1 1h2", "M15 18H9", "M19 18h2a1 1 0 0 0 1-1v-3.65a1 1 0 0 0-.22-.624l-3.48-4.35A1 1 0 0 0 17.52 8H14", "TM15 18a2 2 0 1 0 4 0a2 2 0 1 0 -4 0Z", "TM5 18a2 2 0 1 0 4 0a2 2 0 1 0 -4 0Z") }
    val CircleDollarSign: ImageVector by lazy { lucide("CircleDollarSign", "TM2 12a10 10 0 1 0 20 0a10 10 0 1 0 -20 0Z", "M16 8h-6a2 2 0 1 0 0 4h4a2 2 0 1 1 0 4H8", "M12 18V6") }
    val Landmark: ImageVector by lazy { lucide("Landmark", "M10 18v-7", "TM11.119 2.205a2 2 0 0 1 1.762 0l7.84 3.846A.5.5 0 0 1 20.5 7h-17a.5.5 0 0 1-.22-.949z", "M14 18v-7", "M18 18v-7", "M3 22h18", "M6 18v-7") }
    val MessageSquare: ImageVector by lazy { lucide("MessageSquare", "TM22 17a2 2 0 0 1-2 2H6.828a2 2 0 0 0-1.414.586l-2.202 2.202A.71.71 0 0 1 2 21.286V5a2 2 0 0 1 2-2h16a2 2 0 0 1 2 2z") }
    val Brain: ImageVector by lazy { lucide("Brain", "M12 18V5", "M15 13a4.17 4.17 0 01-3-4 4.17 4.17 0 01-3 4", "M17.707 6.294A3 3 0 1012 5a3 3 0 10-5.707 1.294", "M17.996 5.125a4 4 0 012.526 5.77", "M18 18a4 4 0 002-7.465", "M19.967 17.482a4 4 0 11-7.967.517 4 4 0 11-7.967-.517", "M6 18a4 4 0 01-2-7.465", "M6.004 5.125a4 4 0 00-2.526 5.77") }
    val BotMessageSquare: ImageVector by lazy { lucide("BotMessageSquare", "M12 6V2H8", "M15 11v2", "M2 12h2", "M20 12h2", "TM20 16a2 2 0 0 1-2 2H8.828a2 2 0 0 0-1.414.586l-2.202 2.202A.71.71 0 0 1 4 20.286V8a2 2 0 0 1 2-2h12a2 2 0 0 1 2 2z", "M9 11v2") }
    val Hammer: ImageVector by lazy { lucide("Hammer", "Tm15 12-9.373 9.373a1 1 0 0 1-3.001-3L12 9", "m18 15 4-4", "m21.5 11.5-1.914-1.914A2 2 0 0 1 19 8.172v-.344a2 2 0 0 0-.586-1.414l-1.657-1.657A6 6 0 0 0 12.516 3H9l1.243 1.243A6 6 0 0 1 12 8.485V10l2 2h1.172a2 2 0 0 1 1.414.586L18.5 14.5") }
    val HardHat: ImageVector by lazy { lucide("HardHat", "M10 10V5a1 1 0 0 1 1-1h2a1 1 0 0 1 1 1v5", "M14 6a6 6 0 0 1 6 6v3", "M4 15v-3a6 6 0 0 1 6-6", "TM3 15H21A1 1 0 0 1 22 16V18A1 1 0 0 1 21 19H3A1 1 0 0 1 2 18V16A1 1 0 0 1 3 15Z") }
    val CableCar: ImageVector by lazy { lucide("CableCar", "M10 3h.01", "M14 2h.01", "m2 9 20-5", "M12 12V6.5", "TM7 12H17A3 3 0 0 1 20 15V19A3 3 0 0 1 17 22H7A3 3 0 0 1 4 19V15A3 3 0 0 1 7 12Z", "M9 12v5", "M15 12v5", "M4 17h16") }
    val CirclePlay: ImageVector by lazy { lucide("CirclePlay", "M9 9.003a1 1 0 0 1 1.517-.859l4.997 2.997a1 1 0 0 1 0 1.718l-4.997 2.997A1 1 0 0 1 9 14.996z", "TM2 12a10 10 0 1 0 20 0a10 10 0 1 0 -20 0Z") }
    val CircleStop: ImageVector by lazy { lucide("CircleStop", "TM2 12a10 10 0 1 0 20 0a10 10 0 1 0 -20 0Z", "M10 9H14A1 1 0 0 1 15 10V14A1 1 0 0 1 14 15H10A1 1 0 0 1 9 14V10A1 1 0 0 1 10 9Z") }
    val ListTodo: ImageVector by lazy { lucide("ListTodo", "M13 5h8", "M13 12h8", "M13 19h8", "m3 17 2 2 4-4", "TM4 4H8A1 1 0 0 1 9 5V9A1 1 0 0 1 8 10H4A1 1 0 0 1 3 9V5A1 1 0 0 1 4 4Z") }
    val UserRoundCheck: ImageVector by lazy { lucide("UserRoundCheck", "GM2 21a8 8 0 0 1 13.3-6L11 21Z", "M2 21a8 8 0 0 1 13.292-6", "TM5 8a5 5 0 1 0 10 0a5 5 0 1 0 -10 0Z", "m16 19 2 2 4-4") }
    val Camera: ImageVector by lazy { lucide("Camera", "TM13.997 4a2 2 0 0 1 1.76 1.05l.486.9A2 2 0 0 0 18.003 7H20a2 2 0 0 1 2 2v9a2 2 0 0 1-2 2H4a2 2 0 0 1-2-2V9a2 2 0 0 1 2-2h1.997a2 2 0 0 0 1.759-1.048l.489-.904A2 2 0 0 1 10.004 4z", "M9 13a3 3 0 1 0 6 0a3 3 0 1 0 -6 0Z") }
    val Table: ImageVector by lazy { lucide("Table", "M12 3v18", "TM5 3H19A2 2 0 0 1 21 5V19A2 2 0 0 1 19 21H5A2 2 0 0 1 3 19V5A2 2 0 0 1 5 3Z", "M3 9h18", "M3 15h18") }
    val ImagePlus: ImageVector by lazy { lucide("ImagePlus", "M16 5h6", "M19 2v6", "TM21 11.5V19a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2h7.5", "m21 15-3.086-3.086a2 2 0 0 0-2.828 0L6 21", "M7 9a2 2 0 1 0 4 0a2 2 0 1 0 -4 0Z") }
    val Ruler: ImageVector by lazy { lucide("Ruler", "TM21.3 15.3a2.4 2.4 0 0 1 0 3.4l-2.6 2.6a2.4 2.4 0 0 1-3.4 0L2.7 8.7a2.41 2.41 0 0 1 0-3.4l2.6-2.6a2.41 2.41 0 0 1 3.4 0Z", "m14.5 12.5 2-2", "m11.5 9.5 2-2", "m8.5 6.5 2-2", "m17.5 15.5 2-2") }
    val Cookie: ImageVector by lazy { lucide("Cookie", "TM12 2a10 10 0 1 0 10 10 4 4 0 0 1-5-5 4 4 0 0 1-5-5", "M8.5 8.5v.01", "M16 15.5v.01", "M12 12v.01", "M11 17v.01", "M7 14v.01") }
    val SwatchBook: ImageVector by lazy { lucide("SwatchBook", "TM11 17a4 4 0 0 1-8 0V5a2 2 0 0 1 2-2h4a2 2 0 0 1 2 2Z", "TM16.7 13H19a2 2 0 0 1 2 2v4a2 2 0 0 1-2 2H7", "M 7 17h.01", "m11 8 2.3-2.3a2.4 2.4 0 0 1 3.404.004L18.6 7.6a2.4 2.4 0 0 1 .026 3.434L9.9 19.8") }
    val PanelLeft: ImageVector by lazy { lucide("PanelLeft", "M5 3H19A2 2 0 0 1 21 5V19A2 2 0 0 1 19 21H5A2 2 0 0 1 3 19V5A2 2 0 0 1 5 3Z", "M15 3v18") }
    val PanelTop: ImageVector by lazy { lucide("PanelTop", "M5 3H19A2 2 0 0 1 21 5V19A2 2 0 0 1 19 21H5A2 2 0 0 1 3 19V5A2 2 0 0 1 5 3Z", "M3 9h18") }
    val Blend: ImageVector by lazy { lucide("Blend", "TM2 9a7 7 0 1 0 14 0a7 7 0 1 0 -14 0Z", "TM8 15a7 7 0 1 0 14 0a7 7 0 1 0 -14 0Z") }
    val Share2: ImageVector by lazy { lucide("Share2", "TM15 5a3 3 0 1 0 6 0a3 3 0 1 0 -6 0Z", "TM3 12a3 3 0 1 0 6 0a3 3 0 1 0 -6 0Z", "TM15 19a3 3 0 1 0 6 0a3 3 0 1 0 -6 0Z", "M8.59 13.51L15.42 17.49", "M15.41 6.51L8.59 10.49") }
    val Inbox: ImageVector by lazy { lucide("Inbox", "M22 12L16 12L14 15L10 15L8 12L2 12", "TM5.45 5.11 2 12v6a2 2 0 0 0 2 2h16a2 2 0 0 0 2-2v-6l-3.45-6.89A2 2 0 0 0 16.76 4H7.24a2 2 0 0 0-1.79 1.11z") }
    val LifeBuoy: ImageVector by lazy { lucide("LifeBuoy", "TM2 12a10 10 0 1 0 20 0a10 10 0 1 0 -20 0Z", "M8 12a4 4 0 1 0 8 0a4 4 0 1 0 -8 0Z", "m4.93 4.93 4.24 4.24", "m14.83 9.17 4.24-4.24", "m14.83 14.83 4.24 4.24", "m9.17 14.83-4.24 4.24") }
    val Paperclip: ImageVector by lazy { lucide("Paperclip", "m21.44 11.05-9.19 9.19a6 6 0 0 1-8.49-8.49l8.57-8.57A4 4 0 1 1 18 8.84l-8.59 8.57a2 2 0 0 1-2.83-2.83l8.49-8.48") }
    val BatteryLow: ImageVector by lazy { lucide("BatteryLow", "M22 14v-4", "M6 14v-4", "TM4 6H16A2 2 0 0 1 18 8V16A2 2 0 0 1 16 18H4A2 2 0 0 1 2 16V8A2 2 0 0 1 4 6Z") }
    val Cloud: ImageVector by lazy { lucide("Cloud", "TM17.5 19H9a7 7 0 1 1 6.71-9h1.79a4.5 4.5 0 1 1 0 9") }
    val CloudCheck: ImageVector by lazy { lucide("CloudCheck", "m17 15-5.5 5.5L9 18", "TM5.516 16.07A7 7 0 1 1 15.71 8h1.79a4.5 4.5 0 0 1 3.501 7.327") }
    val CloudOff: ImageVector by lazy { lucide("CloudOff", "GM17.5 19H9a7 7 0 1 1 6.71-9h1.79a4.5 4.5 0 1 1 0 9Z", "M10.94 5.274A7 7 0 0 1 15.71 10h1.79a4.5 4.5 0 0 1 4.222 6.057", "M18.796 18.81A4.5 4.5 0 0 1 17.5 19H9A7 7 0 0 1 5.79 5.78", "m2 2 20 20") }
    val MapPinCheck: ImageVector by lazy { lucide("MapPinCheck", "TM19.43 12.935c.357-.967.57-1.955.57-2.935a8 8 0 0 0-16 0c0 4.993 5.539 10.193 7.399 11.799a1 1 0 0 0 1.202 0 32 32 0 0 0 .813-.728", "M9 10a3 3 0 1 0 6 0a3 3 0 1 0 -6 0Z", "m16 18 2 2 4-4") }
    val ImageOff: ImageVector by lazy { lucide("ImageOff", "GM5 3H19A2 2 0 0 1 21 5V19A2 2 0 0 1 19 21H5A2 2 0 0 1 3 19V5A2 2 0 0 1 5 3Z", "M2 2 22 22", "M10.41 10.41a2 2 0 1 1-2.83-2.83", "M13.5 13.5 6 21", "M18 12 21 15", "M3.59 3.59A2 2 0 0 0 3 5v14a2 2 0 0 0 2 2h14c.55 0 1.052-.22 1.41-.59", "M21 15V5a2 2 0 0 0-2-2H9") }
    val Images: ImageVector by lazy { lucide("Images", "m22 11-1.296-1.296a2.4 2.4 0 0 0-3.408 0L11 16", "M4 8a2 2 0 0 0-2 2v10a2 2 0 0 0 2 2h10a2 2 0 0 0 2-2", "FM12 7a1 1 0 1 0 2 0a1 1 0 1 0 -2 0Z", "TM10 2H20A2 2 0 0 1 22 4V14A2 2 0 0 1 20 16H10A2 2 0 0 1 8 14V4A2 2 0 0 1 10 2Z") }
    val NotebookPen: ImageVector by lazy { lucide("NotebookPen", "TM13.4 2H6a2 2 0 0 0-2 2v16a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2v-7.4", "M2 6h4", "M2 10h4", "M2 14h4", "M2 18h4", "M21.378 5.626a1 1 0 1 0-3.004-3.004l-5.01 5.012a2 2 0 0 0-.506.854l-.837 2.87a.5.5 0 0 0 .62.62l2.87-.837a2 2 0 0 0 .854-.506z") }
    val BellRing: ImageVector by lazy { lucide("BellRing", "M10.268 21a2 2 0 0 0 3.464 0", "M22 8c0-2.3-.8-4.3-2-6", "TM3.262 15.326A1 1 0 0 0 4 17h16a1 1 0 0 0 .74-1.673C19.41 13.956 18 12.499 18 8A6 6 0 0 0 6 8c0 4.499-1.411 5.956-2.738 7.326", "M4 2C2.8 3.7 2 5.7 2 8") }
    val ClipboardPlus: ImageVector by lazy { lucide("ClipboardPlus", "TM9 2H15A1 1 0 0 1 16 3V5A1 1 0 0 1 15 6H9A1 1 0 0 1 8 5V3A1 1 0 0 1 9 2Z", "TM16 4h2a2 2 0 0 1 2 2v14a2 2 0 0 1-2 2H6a2 2 0 0 1-2-2V6a2 2 0 0 1 2-2h2", "M9 14h6", "M12 17v-6") }
    val ClipboardPaste: ImageVector by lazy { lucide("ClipboardPaste", "GM6 4H18A2 2 0 0 1 20 6V20A2 2 0 0 1 18 22H6A2 2 0 0 1 4 20V6A2 2 0 0 1 6 4Z", "TM9 2H15A1 1 0 0 1 16 3V5A1 1 0 0 1 15 6H9A1 1 0 0 1 8 5V3A1 1 0 0 1 9 2Z", "M12 14h8", "M16 4h2a2 2 0 0 1 2 2v2.37", "m17 17 3-3-3-3", "M8 4H6a2 2 0 0 0-2 2v14a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2v-.37") }
    val LocateFixed: ImageVector by lazy { lucide("LocateFixed", "M2 12H5", "M19 12H22", "M12 2V5", "M12 19V22", "TM5 12a7 7 0 1 0 14 0a7 7 0 1 0 -14 0Z", "FM9.5 12a2.5 2.5 0 1 0 5 0a2.5 2.5 0 1 0 -5 0Z") }
    val MapPinPlus: ImageVector by lazy { lucide("MapPinPlus", "TM19.914 11.105A7 7 0 0 0 20 10a8 8 0 0 0-16 0c0 4.993 5.539 10.193 7.399 11.799a1 1 0 0 0 1.202 0 32 32 0 0 0 .824-.738", "M9 10a3 3 0 1 0 6 0a3 3 0 1 0 -6 0Z", "M16 18h6", "M19 15v6") }
    val MapPinOff: ImageVector by lazy { lucide("MapPinOff", "GM20 10c0 4.993-5.539 10.193-7.399 11.799a1 1 0 0 1-1.202 0C9.539 20.193 4 14.993 4 10a8 8 0 0 1 16 0Z", "M12.75 7.09a3 3 0 0 1 2.16 2.16", "M17.072 17.072c-1.634 2.17-3.527 3.912-4.471 4.727a1 1 0 0 1-1.202 0C9.539 20.193 4 14.993 4 10a8 8 0 0 1 1.432-4.568", "m2 2 20 20", "M8.475 2.818A8 8 0 0 1 20 10c0 1.183-.31 2.377-.81 3.533", "M9.13 9.13a3 3 0 0 0 3.74 3.74") }
}
