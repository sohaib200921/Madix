package com.madixnexus.android.ui.screens.platform

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.madixnexus.android.core.Fmt
import com.madixnexus.android.core.dots
import com.madixnexus.android.data.KeyLabel
import com.madixnexus.android.data.Ticket
import com.madixnexus.android.data.TicketMessage
import com.madixnexus.android.ui.Every
import com.madixnexus.android.ui.LocalApp
import com.madixnexus.android.ui.RefreshOnReturn
import com.madixnexus.android.ui.components.ActionBar
import com.madixnexus.android.ui.components.Button
import com.madixnexus.android.ui.components.ChoiceRow
import com.madixnexus.android.ui.components.Composer
import com.madixnexus.android.ui.components.Confirm
import com.madixnexus.android.ui.components.EmptyState
import com.madixnexus.android.ui.components.Field
import com.madixnexus.android.ui.components.Glass
import com.madixnexus.android.ui.components.IconOrb
import com.madixnexus.android.ui.components.LocalNav
import com.madixnexus.android.ui.components.RoundIcon
import com.madixnexus.android.ui.components.Screen
import com.madixnexus.android.ui.components.Sheet
import com.madixnexus.android.ui.components.Tag
import com.madixnexus.android.ui.components.loaded
import com.madixnexus.android.ui.components.rememberRunner
import com.madixnexus.android.ui.icons.Lucide
import com.madixnexus.android.ui.nav.TicketR
import com.madixnexus.android.ui.rememberLoader
import com.madixnexus.android.ui.theme.Palette
import com.madixnexus.android.ui.theme.Theme
import kotlinx.coroutines.flow.filter

// ---------------------------------------------------------------------
// الدعم: تذاكر من صاحب الشبكة إلى فريق المنصة
// ---------------------------------------------------------------------

private val Categories = listOf(
    KeyLabel("general", "استفسار عام"), KeyLabel("billing", "الاشتراك والدفع"), KeyLabel("technical", "مشكلة تقنية"), KeyLabel("request", "طلب ميزة"),
)

internal fun ticketColor(c: Palette, status: String): Color = when (status) {
    "open" -> c.warning
    "answered" -> c.success
    else -> c.textDim
}

@Composable
fun SupportScreen() {
    val app = LocalApp.current
    val nav = LocalNav.current
    val (state, loader) = rememberLoader("support") { app.repo.tickets() }
    val load by state
    var compose by rememberSaveable { mutableStateOf(false) }

    RefreshOnReturn { loader.refresh(silent = true); app.platform.refresh(force = true) }

    Screen(
        "الدعم",
        subtitle = load.data?.items?.count { it.status != "closed" }?.takeIf { it > 0 }?.let { "${Fmt.int(it)} تذكرة مفتوحة" },
        refreshing = load.refreshing, onRefresh = { loader.refresh() }, spacing = 10.dp,
        bottomBar = { ActionBar { Button("تذكرة جديدة", { compose = true }, Modifier.weight(1f), icon = Lucide.Plus) } },
    ) {
        loaded(load, { loader.refresh() }, skeleton = 4, skeletonHeight = 84.dp) { d ->
            if (d.items.isEmpty()) item(key = "empty") { EmptyState(Lucide.LifeBuoy, "لا توجد تذاكر") }
            d.items.forEach { t -> item(key = "t${t.id}") { TicketRow(t) { nav.navigate(TicketR(t.id)) } } }
        }
    }

    if (compose) {
        NewTicketSheet(load.data?.categories?.takeIf { it.isNotEmpty() } ?: Categories, onDismiss = { compose = false }) { id ->
            compose = false
            loader.refresh(silent = true)
            app.platform.refresh(force = true)
            id?.let { nav.navigate(TicketR(it)) }
        }
    }
}

@Composable
private fun TicketRow(t: Ticket, onClick: () -> Unit) {
    val c = Theme.c
    Glass(Modifier.fillMaxWidth(), onClick = onClick, tint = if (t.unread) c.success else null) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconOrb(Lucide.MessageCircle, if (t.unread) c.success else c.primary)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(t.subject, style = Theme.t.bodyStrong, color = c.text, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(
                    listOf(t.categoryLabel, Fmt.ago(t.lastMessageAt)).filter { it.isNotBlank() }.dots(),
                    style = Theme.t.caption, color = c.textDim, maxLines = 1,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(top = 6.dp)) {
                    if (t.unread) Tag("رد جديد", c.info, solid = true)
                    Tag(t.statusLabel, ticketColor(c, t.status))
                }
            }
        }
    }
}

@Composable
private fun NewTicketSheet(categories: List<KeyLabel>, onDismiss: () -> Unit, onDone: (Long?) -> Unit) {
    val app = LocalApp.current
    val run = rememberRunner()
    var subject by rememberSaveable { mutableStateOf("") }
    var category by rememberSaveable { mutableStateOf("general") }
    var body by rememberSaveable { mutableStateOf("") }
    Sheet("تذكرة دعم", onDismiss) {
        Field(subject, { subject = it.take(160) }, "العنوان", icon = Lucide.MessageCircle, error = run.err("subject"))
        Spacer(Modifier.height(12.dp))
        ChoiceRow("التصنيف", categories, categories.firstOrNull { it.key == category }, KeyLabel::label, { category = it.key })
        run.err("category")?.let { Text(it, style = Theme.t.caption, color = Theme.c.danger, modifier = Modifier.padding(start = 4.dp, top = 6.dp)) }
        Spacer(Modifier.height(12.dp))
        Field(body, { body = it.take(5000) }, "التفاصيل", singleLine = false, minLines = 5, error = run.err("body"))
        Spacer(Modifier.height(18.dp))
        Button(
            "إرسال", { run.run("open", onDone = { onDone(it.newId) }) { app.repo.ticketOpen(subject.trim(), category, body.trim()) } },
            Modifier.fillMaxWidth(), icon = Lucide.Send, loading = run.isBusy("open"), enabled = subject.isNotBlank() && body.isNotBlank(),
        )
    }
}

// ---------------------------------------------------------------------
// التذكرة
// ---------------------------------------------------------------------

@Composable
fun TicketScreen(id: Long) {
    val app = LocalApp.current
    val nav = LocalNav.current
    val (state, loader) = rememberLoader("ticket:$id") { app.repo.ticket(id) }
    val load by state
    val run = rememberRunner()
    val list = rememberLazyListState()
    var input by rememberSaveable { mutableStateOf("") }
    var closing by remember { mutableStateOf(false) }
    val d = load.data
    val open = d != null && d.ticket.status != "closed"

    // رد الدعم يظهر دون مغادرة الشاشة
    Every(30_000, key = id, enabled = d != null) { loader.refresh(silent = true) }
    LaunchedEffect(d?.messages?.size) {
        val n = list.layoutInfo.totalItemsCount
        if (n > 0) list.animateScrollToItem(n - 1)
    }

    Screen(
        "التذكرة",
        subtitle = d?.ticket?.let { "#${it.id} · ${it.categoryLabel}" },
        state = list,
        refreshing = load.refreshing, onRefresh = { loader.refresh() },
        actions = { if (open) RoundIcon(Lucide.CircleCheck, { closing = true }) },
        spacing = 12.dp,
        bottomPadding = if (open) 110.dp else 40.dp,
        bottomBar = if (open) ({
            Composer(input, { input = it.take(5000) }, enabled = true, busy = run.isBusy("reply"), placeholder = "اكتب ردك") {
                val text = input.trim()
                if (text.isNotEmpty()) {
                    run.run("reply", onDone = {
                        input = ""
                        loader.refresh(silent = true)
                    }) { app.repo.ticketReply(id, text) }
                }
            }
        }) else null,
    ) {
        loaded(load, { loader.refresh() }, skeleton = 3, skeletonHeight = 110.dp) { x ->
            item(key = "status") {
                Column {
                    Text(x.ticket.subject, style = Theme.t.title, color = Theme.c.text)
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Tag(x.ticket.statusLabel, ticketColor(Theme.c, x.ticket.status), solid = x.ticket.status != "closed")
                        Text("فُتحت ${Fmt.dateTime(x.ticket.createdAt)}", style = Theme.t.caption, color = Theme.c.textDim)
                    }
                }
            }
            x.messages.forEach { m -> item(key = "m${m.id}") { ThreadMessage(m) } }
        }
    }

    if (closing) {
        Confirm("إغلاق التذكرة؟", confirm = "إغلاق التذكرة", icon = Lucide.CircleCheck, onDismiss = { closing = false }) {
            closing = false
            run.run("close", onDone = { app.platform.refresh(force = true); nav.popBackStack() }) { app.repo.ticketClose(id) }
        }
    }
}

/** رسالة في التذكرة: رسائل الحساب في جهة وردود الدعم في الأخرى */
@Composable
private fun ThreadMessage(m: TicketMessage) {
    val c = Theme.c
    val shape = if (m.mine) RoundedCornerShape(topStart = 20.dp, topEnd = 6.dp, bottomEnd = 20.dp, bottomStart = 20.dp)
    else RoundedCornerShape(topStart = 6.dp, topEnd = 20.dp, bottomEnd = 20.dp, bottomStart = 20.dp)
    Row(Modifier.fillMaxWidth(), horizontalArrangement = if (m.mine) Arrangement.End else Arrangement.Start) {
        Column(
            Modifier.padding(start = if (m.mine) 40.dp else 0.dp, end = if (m.mine) 0.dp else 40.dp),
            horizontalAlignment = if (m.mine) Alignment.End else Alignment.Start,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)) {
                if (!m.mine) {
                    Box(Modifier.size(6.dp).clip(RoundedCornerShape(3.dp)).background(c.success))
                    Spacer(Modifier.width(6.dp))
                }
                Text(dots(m.sender, Fmt.dateTime(m.at)), style = Theme.t.caption, color = c.textFaint, maxLines = 1)
            }
            Box(
                Modifier.widthIn(max = 330.dp).clip(shape).background(if (m.mine) c.primary else c.surface)
                    .then(if (m.mine) Modifier else Modifier.border(1.dp, c.stroke, shape))
                    .padding(horizontal = 15.dp, vertical = 12.dp),
            ) {
                SelectionContainer {
                    Text(m.body, style = Theme.t.body.copy(textDirection = TextDirection.Content), color = if (m.mine) Color.White else c.text)
                }
            }
        }
    }
}
