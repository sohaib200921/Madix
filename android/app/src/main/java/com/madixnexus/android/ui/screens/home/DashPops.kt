package com.madixnexus.android.ui.screens.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.madixnexus.android.core.Fmt
import com.madixnexus.android.core.dots
import com.madixnexus.android.data.DashDetails
import com.madixnexus.android.data.Dashboard
import com.madixnexus.android.ui.components.BarChart
import com.madixnexus.android.ui.components.Button
import com.madixnexus.android.ui.components.EmptyState
import com.madixnexus.android.ui.components.ErrorState
import com.madixnexus.android.ui.components.FitText
import com.madixnexus.android.ui.components.Hairline
import com.madixnexus.android.ui.components.Sheet
import com.madixnexus.android.ui.components.Skeleton
import com.madixnexus.android.ui.components.Tag
import com.madixnexus.android.ui.components.Tone
import com.madixnexus.android.ui.components.glass
import com.madixnexus.android.ui.components.pageWiderThan
import com.madixnexus.android.ui.components.pressable
import com.madixnexus.android.ui.icons.Lucide
import com.madixnexus.android.ui.nav.CardsR
import com.madixnexus.android.ui.nav.ControlR
import com.madixnexus.android.ui.nav.GenerateR
import com.madixnexus.android.ui.nav.RouterR
import com.madixnexus.android.ui.nav.RoutersR
import com.madixnexus.android.ui.nav.SalesR
import com.madixnexus.android.ui.nav.SessionsR
import com.madixnexus.android.ui.nav.SubscriberR
import com.madixnexus.android.ui.nav.SubscribersR
import com.madixnexus.android.ui.theme.Theme
import com.madixnexus.android.ui.theme.hex
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import kotlin.math.max

// ---------------------------------------------------------------------
// نوافذ بطاقات لوحة التحكم كما في الموقع (2.7.0): الضغط على بطاقة يفتح تفاصيلها، وزر الصفحة الكاملة في أسفلها.
// ---------------------------------------------------------------------

/** النوافذ: المتصلون، حركة الإنترنت، الأجهزة، المشتركون، الكروت، المال */
internal enum class DashPop(val title: String, val icon: ImageVector) {
    Online("المتصلون الآن", Lucide.Activity),
    Traffic("حركة الإنترنت", Lucide.ArrowUpDown),
    Routers("أجهزة MikroTik", Lucide.Router),
    Subs("المشتركون", Lucide.Users),
    Cards("الكروت", Lucide.Ticket),
    Money("المال اليوم", Lucide.Wallet),
}

/** السرعة نصاً واحداً: 465 Mbps */
private fun speed(bps: Long?): String = Fmt.rate(bps).let { (v, u) -> Fmt.ltr("$v $u") }

private class Kpi(val label: String, val value: String, val color: Color? = null, val foot: String? = null, val onClick: (() -> Unit)? = null)

@Composable
internal fun DashPopSheet(
    pop: DashPop,
    d: Dashboard,
    x: DashDetails?,
    error: String?,
    onRetry: () -> Unit,
    currency: String,
    can: (String) -> Boolean,
    onGo: (Any) -> Unit,
    onDismiss: () -> Unit,
) {
    val c = Theme.c
    val loading: @Composable () -> Unit = { if (error == null) Loading() else ErrorState(error, onRetry) }
    fun go(route: Any) {
        onDismiss()
        onGo(route)
    }
    Sheet(pop.title, onDismiss) {
        val k = d.kpi
        when (pop) {
            DashPop.Online -> {
                val peak = d.online24.maxOfOrNull { it.value }?.toLong() ?: 0L
                Kpis(
                    listOf(
                        Kpi("الآن", Fmt.int(k.online)), Kpi("Hot Spot", Fmt.int(k.onlineHotspot)),
                        Kpi("PPP", Fmt.int(k.onlinePpp)), Kpi("الذروة", Fmt.int(peak)),
                    ),
                )
                Section("المتصلون خلال 24 ساعة") {
                    Bars(d.online24.map { it.value }, d.online24.map { it.hour }) { Fmt.int(it.toLong()) }
                }
                Foot(listOfNotNull(if (can("sessions.view")) Triple("عرض المتصلين", Lucide.Activity, SessionsR()) else null), ::go)
            }
            DashPop.Traffic -> {
                if (x == null) {
                    loading()
                    return@Sheet
                }
                val now = Fmt.now().toLocalTime()
                val hm = DateTimeFormatter.ofPattern("HH:mm")
                val rows = x.live
                Kpis(
                    listOf(
                        Kpi("تنزيل", speed(x.rx)), Kpi("رفع", speed(x.tx)),
                        Kpi("ذروة آخر ساعة", speed(rows.maxOfOrNull { it.rx } ?: 0)),
                    ),
                )
                Section("التنزيل خلال آخر ساعة") {
                    Bars(rows.map { it.rx.toDouble() }, rows.map { now.minusMinutes(it.ago.toLong()).format(hm) }) { speed(it.toLong()) }
                }
                val busiest = x.routers.filter { it.status == "online" && it.rx + it.tx > 0 }.sortedByDescending { it.rx }.take(5)
                if (busiest.isNotEmpty()) {
                    Section("الأعلى حركة") {
                        busiest.forEachIndexed { i, r ->
                            if (i > 0) Hairline()
                            Line(dot = c.success, name = r.name, sub = null, onClick = if (can("routers.view")) ({ go(RouterR(r.id)) }) else null) {
                                Text(Fmt.ltr("↓ ${Fmt.rate(r.rx).let { (v, u) -> "$v $u" }}   ↑ ${Fmt.rate(r.tx).let { (v, u) -> "$v $u" }}"), style = Theme.t.label, color = c.textDim, maxLines = 1)
                            }
                        }
                    }
                }
                Foot(listOf(Triple("غرفة التحكم", Lucide.Monitor, ControlR)), ::go)
            }
            DashPop.Routers -> {
                if (x == null) {
                    loading()
                    return@Sheet
                }
                val online = x.routers.count { it.status == "online" }
                val down = x.routers.size - online
                Kpis(
                    listOf(
                        Kpi("متصل", Fmt.int(online), c.success), Kpi("منقطع", Fmt.int(down), if (down > 0) c.danger else null),
                        Kpi("المستخدمون", Fmt.int(x.routers.sumOf { it.users })),
                    ),
                )
                Spacer(Modifier.height(12.dp))
                if (x.routers.isEmpty()) {
                    EmptyState(Lucide.Router, "لا توجد أجهزة MikroTik.")
                } else {
                    x.routers.forEachIndexed { i, r ->
                        if (i > 0) Hairline()
                        val up = r.status == "online"
                        val state = if (up) r.cpu?.let { "CPU ${Fmt.ltr("$it%")}" } else "منقطع ${Fmt.ago(r.lastSeen)}"
                        Line(
                            dot = if (up) c.success else c.danger, name = r.name,
                            sub = listOfNotNull(r.area?.takeIf { it.isNotBlank() }, state).dots(),
                            onClick = if (can("routers.view")) ({ go(RouterR(r.id)) }) else null,
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(Fmt.int(r.users), style = Theme.t.bodyStrong, color = c.text)
                                Spacer(Modifier.width(5.dp))
                                Icon(Lucide.Users, null, tint = c.textFaint, modifier = Modifier.size(14.dp))
                            }
                        }
                    }
                }
                Foot(listOfNotNull(if (can("routers.view")) Triple("كل أجهزة MikroTik", Lucide.Router, RoutersR()) else null), ::go)
            }
            DashPop.Subs -> {
                Kpis(
                    listOf(
                        Kpi("فعّال", Fmt.int(k.subsActive), onClick = { go(SubscribersR("active")) }),
                        Kpi("ينتهي قريباً", Fmt.int(k.subsExpiring), if (k.subsExpiring > 0) c.warning else null, onClick = { go(SubscribersR("expiring")) }),
                        Kpi("منتهي", Fmt.int(k.subsExpired), if (k.subsExpired > 0) c.danger else null, onClick = { go(SubscribersR("expired")) }),
                        Kpi("الإجمالي", Fmt.int(k.subsTotal), onClick = { go(SubscribersR()) }),
                    ),
                )
                Section("اشتراكات تنتهي قريباً") {
                    when {
                        x == null -> loading()
                        x.expiring.isEmpty() -> EmptyState(Lucide.CalendarClock, "لا توجد بيانات")
                        else -> x.expiring.forEachIndexed { i, s ->
                            if (i > 0) Hairline()
                            val left = Fmt.parse(s.expiresAt)?.let { ChronoUnit.SECONDS.between(Fmt.now(), it) }
                            Line(
                                dot = null, name = s.name,
                                sub = listOfNotNull(s.plan?.takeIf { it.isNotBlank() }, s.phone?.takeIf { it.isNotBlank() }?.let { Fmt.ltr(it) }).dots(),
                                onClick = { go(SubscriberR(s.id)) },
                            ) {
                                if (left == null || left <= 0) Tag("منتهي", c.danger) else Tag(Fmt.duration(left), c.warning)
                            }
                        }
                    }
                }
                Foot(listOf(Triple("كل المشتركين", Lucide.Users, SubscribersR())), ::go)
            }
            DashPop.Cards -> {
                Kpis(
                    listOf(
                        Kpi("النشطة", Fmt.int(k.cardsActive), onClick = { go(CardsR(status = "active", title = "الكروت النشطة")) }),
                        Kpi("المتاحة", Fmt.int(k.cardsAvailable), onClick = { go(CardsR(status = "new", title = "الكروت المتاحة")) }),
                        Kpi("غير مستخدمة", Fmt.int(k.cardsSold), onClick = { go(CardsR(status = "sold", title = "الكروت المباعة")) }),
                        Kpi("فُعّلت اليوم", Fmt.int(k.activatedToday)),
                    ),
                )
                val stock = x?.stock.orEmpty()
                if (x == null) {
                    Section("مخزون الباقات") { loading() }
                } else if (stock.isNotEmpty()) {
                    Section("مخزون الباقات") {
                        stock.forEachIndexed { i, s ->
                            if (i > 0) Hairline()
                            val low = s.lowStock > 0 && s.available <= s.lowStock
                            Row(
                                Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).pressable { go(CardsR(status = "new", category = s.id, title = s.name)) }
                                    .padding(vertical = 10.dp, horizontal = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(Modifier.size(12.dp).clip(CircleShape).background(hex(s.color, c.primary)))
                                Spacer(Modifier.width(10.dp))
                                Text(s.name, style = Theme.t.bodyStrong, color = c.text, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Tag("${Fmt.int(s.available)} متاحة", if (low) c.danger else c.success)
                            }
                        }
                    }
                }
                val generate = can("cards.generate")
                Foot(
                    listOfNotNull(
                        Triple("كل الكروت", Lucide.Ticket, CardsR()),
                        if (generate) Triple("توليد كروت", Lucide.WandSparkles, GenerateR()) else null,
                    ),
                    ::go,
                )
            }
            DashPop.Money -> {
                val m = x?.money
                Kpis(
                    listOf(
                        Kpi("مبيعات الكروت", Fmt.money(m?.salesToday ?: k.salesToday, currency), foot = m?.let { "${Fmt.int(it.salesQtyToday)} كرت" }),
                        Kpi("المحصّل", Fmt.money(m?.collectedToday ?: k.collectedToday, currency)),
                        Kpi("ذمم مستحقة", Fmt.money(m?.debts ?: k.debts, currency), if ((m?.debts ?: k.debts) > 0) c.danger else null),
                    ),
                )
                Section("مبيعات آخر أسبوعين") {
                    when {
                        x == null -> loading()
                        m == null -> EmptyState(Lucide.ChartColumn, "لا توجد بيانات")
                        else -> Bars(m.days.map { it.value }, m.days.map { Fmt.dayMonth(it.date) }) { Fmt.money(it, currency) }
                    }
                }
                Foot(listOfNotNull(if (can("sales.view")) Triple("المبيعات", Lucide.Wallet, SalesR()) else null), ::go)
            }
        }
    }
}

/** أرقام النافذة: الأول بارز بعرض كامل على الهاتف والبقية في صف تحته، والقابل للضغط يفتح القائمة المصفّاة */
@Composable
private fun Kpis(items: List<Kpi>) {
    if (pageWiderThan(600.dp)) {
        KpiRow(items, first = true)
        return
    }
    KpiCell(items.first(), main = true, Modifier.fillMaxWidth(), big = true)
    if (items.size > 1) {
        Spacer(Modifier.height(8.dp))
        KpiRow(items.drop(1), first = false)
    }
}

@Composable
private fun KpiRow(items: List<Kpi>, first: Boolean) {
    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items.forEachIndexed { i, k -> KpiCell(k, main = first && i == 0, Modifier.weight(1f).fillMaxHeight()) }
    }
}

@Composable
private fun KpiCell(k: Kpi, main: Boolean, modifier: Modifier, big: Boolean = false) {
    val c = Theme.c
    val shape = RoundedCornerShape(20.dp)
    Column(
        modifier
            .glass(shape, tint = if (main) c.primary else Color.Unspecified, shade = false)
            .clip(shape)
            .then(if (k.onClick != null) Modifier.pressable(onClick = k.onClick) else Modifier)
            .padding(horizontal = if (big) 16.dp else 12.dp, vertical = if (big) 12.dp else 10.dp),
    ) {
        Text(k.label, style = if (big) Theme.t.label else Theme.t.caption, color = c.textDim, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Spacer(Modifier.height(4.dp))
        FitText(k.value, if (big) Theme.t.display else Theme.t.heading, k.color ?: c.text)
        if (k.foot != null) Text(k.foot, style = Theme.t.caption, color = c.textFaint, maxLines = 1)
    }
}

@Composable
private fun Section(title: String, content: @Composable () -> Unit) {
    val c = Theme.c
    Spacer(Modifier.height(18.dp))
    Text(title, style = Theme.t.label, color = c.textDim, modifier = Modifier.padding(start = 2.dp, bottom = 8.dp))
    content()
}

@Composable
private fun Bars(values: List<Double>, labels: List<String>, format: (Double) -> String) {
    if (values.isEmpty() || values.max() <= 0) {
        EmptyState(Lucide.ChartColumn, "لا توجد بيانات")
        return
    }
    BarChart(values, labels, color = Theme.c.primary, height = 150.dp, highlightLast = false, format = format)
}

@Composable
private fun Line(dot: Color?, name: String, sub: String?, onClick: (() -> Unit)?, end: @Composable () -> Unit) {
    val c = Theme.c
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).then(if (onClick != null) Modifier.pressable(onClick = onClick) else Modifier)
            .padding(vertical = 10.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (dot != null) {
            Box(Modifier.size(8.dp).clip(CircleShape).background(Theme.c.mark(dot)))
            Spacer(Modifier.width(10.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(name, style = Theme.t.bodyStrong, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (!sub.isNullOrBlank()) Text(sub, style = Theme.t.caption, color = c.textDim, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Spacer(Modifier.width(10.dp))
        end()
    }
}

@Composable
private fun Loading() {
    Spacer(Modifier.height(10.dp))
    Skeleton(Modifier.fillMaxWidth(), height = 140.dp)
}

/** أزرار الصفحة الكاملة أسفل النافذة؛ الأخير هو الأساسي */
@Composable
private fun Foot(links: List<Triple<String, ImageVector, Any>>, go: (Any) -> Unit) {
    if (links.isEmpty()) return
    Spacer(Modifier.height(20.dp))
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        links.forEachIndexed { i, (label, icon, route) ->
            Button(
                label, { go(route) }, Modifier.weight(1f), icon = icon,
                tone = if (i == links.lastIndex) Tone.Brand else Tone.Neutral, height = 48.dp,
            )
        }
    }
}
