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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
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
import com.madixnexus.android.data.ChatDetail
import com.madixnexus.android.data.ChatInfo
import com.madixnexus.android.data.ChatMessage
import com.madixnexus.android.data.ChatRow
import com.madixnexus.android.data.ChatSubscriber
import com.madixnexus.android.data.InboxExtra
import com.madixnexus.android.ui.Every
import com.madixnexus.android.ui.LocalApp
import com.madixnexus.android.ui.PageResult
import com.madixnexus.android.ui.RefreshOnReturn
import com.madixnexus.android.ui.components.Button
import com.madixnexus.android.ui.components.Composer
import com.madixnexus.android.ui.components.Confirm
import com.madixnexus.android.ui.components.DayHeader
import com.madixnexus.android.ui.components.FilterChips
import com.madixnexus.android.ui.components.Glass
import com.madixnexus.android.ui.components.Hairline
import com.madixnexus.android.ui.components.InfoRow
import com.madixnexus.android.ui.components.LocalNav
import com.madixnexus.android.ui.components.RoundIcon
import com.madixnexus.android.ui.components.Screen
import com.madixnexus.android.ui.components.Sheet
import com.madixnexus.android.ui.components.Tag
import com.madixnexus.android.ui.components.Tone
import com.madixnexus.android.ui.components.dayHeads
import com.madixnexus.android.ui.components.loaded
import com.madixnexus.android.ui.components.paged
import com.madixnexus.android.ui.components.pressable
import com.madixnexus.android.ui.components.rememberRunner
import com.madixnexus.android.ui.icons.Lucide
import com.madixnexus.android.ui.nav.ChatR
import com.madixnexus.android.ui.nav.SubscriberR
import com.madixnexus.android.ui.rememberLoader
import com.madixnexus.android.ui.rememberPager
import com.madixnexus.android.ui.s
import com.madixnexus.android.ui.theme.Theme

// ---------------------------------------------------------------------
// رسائل المشتركين على واتساب المنصة: يرد المساعد الآلي، وما يحتاج شخصاً يُحوَّل لصاحب الشبكة
// ---------------------------------------------------------------------

private val Filters = listOf("waiting" to "بانتظار ردك", "open" to "المفتوحة", "all" to "الكل")

@Composable
fun InboxScreen(f: String? = null) {
    val app = LocalApp.current
    val nav = LocalNav.current
    val pager = rememberPager("inbox", listOfNotNull(f?.let { "f" to it }).toMap()) { page, p ->
        val r = app.repo.inbox(page, p.s("f").ifBlank { null })
        PageResult(r.items, r.hasMore, r.total, InboxExtra(r.filter, r.waiting))
    }
    val st by pager.state.collectAsState()
    val fl by pager.filters.collectAsState()
    val extra = st.extra as? InboxExtra
    val selected = fl.s("f").ifBlank { extra?.filter.orEmpty() }

    RefreshOnReturn { pager.refresh(silent = true); app.platform.refresh(force = true) }
    Every(20_000) { pager.refresh(silent = true) }

    Screen(
        "رسائل المشتركين",
        subtitle = extra?.waiting?.takeIf { it > 0 }?.let { "${Fmt.int(it)} بانتظار ردك" },
        refreshing = st.refreshing, onRefresh = { pager.refresh() }, spacing = 10.dp,
    ) {
        item(key = "filters") {
            FilterChips(Filters, selected, { pager.filter("f", it) }, counts = mapOf("waiting" to (extra?.waiting ?: 0)))
        }
        paged(
            st, pager::more, pager::retry, Lucide.Inbox,
            if (selected == "waiting") "لا توجد رسائل بانتظار ردك" else "لا توجد رسائل", key = { it.id },
        ) { row -> ChatCard(row) { nav.navigate(ChatR(row.id)) } }
    }
}

@Composable
private fun ChatCard(r: ChatRow, onClick: () -> Unit) {
    val c = Theme.c
    val (badge, tint) = when {
        r.mine -> "بانتظار ردك" to c.danger
        r.mode == "human" && r.status == "open" -> (if (r.handler == "network") "معك" else "مع فريق المنصة") to c.info
        r.status == "closed" -> "مغلقة" to c.textDim
        else -> "مع المساعد الآلي" to c.primary
    }
    Glass(Modifier.fillMaxWidth(), onClick = onClick, tint = if (r.mine) c.danger else null) {
        Row(verticalAlignment = Alignment.Top) {
            Box(Modifier.size(44.dp).clip(CircleShape).background(c.success.copy(alpha = 0.14f)), contentAlignment = Alignment.Center) {
                Text(r.name.take(1).ifBlank { "#" }, style = Theme.t.title, color = c.success)
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(r.name, style = Theme.t.bodyStrong, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                    Spacer(Modifier.width(8.dp))
                    Text(Fmt.ago(r.lastAt), style = Theme.t.caption, color = c.textFaint, maxLines = 1)
                }
                Text(
                    r.lastMessage.ifBlank { "—" }, style = Theme.t.body.copy(textDirection = TextDirection.Content), color = c.textDim,
                    maxLines = 2, overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Tag(badge, tint, solid = r.mine)
                    if (r.waExpired && r.status == "open") Tag("مرّ 24 ساعة", c.warning, icon = Lucide.Clock)
                    Spacer(Modifier.weight(1f))
                    if (r.unread > 0) {
                        Box(Modifier.clip(CircleShape).background(c.danger).padding(horizontal = 8.dp, vertical = 2.dp), contentAlignment = Alignment.Center) {
                            Text(if (r.unread > 99) "99+" else r.unread.toString(), style = Theme.t.caption, color = Color.White)
                        }
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------------
// المحادثة
// ---------------------------------------------------------------------

@Composable
fun ChatScreen(id: Long) {
    val app = LocalApp.current
    val nav = LocalNav.current
    val session by app.session.state.collectAsState()
    val (state, loader) = rememberLoader("chat:$id") { app.repo.chat(id) }
    val load by state
    val run = rememberRunner()
    val list = rememberLazyListState()
    var input by rememberSaveable { mutableStateOf("") }
    var info by remember { mutableStateOf(false) }
    var closing by remember { mutableStateOf(false) }
    val d = load.data

    suspend fun poll() {
        val cur = loader.state.value.data ?: return
        runCatching { app.repo.chatPoll(id, cur.messages.lastOrNull()?.id ?: 0) }.onSuccess { p ->
            loader.patch { x ->
                x.copy(
                    messages = (x.messages + p.messages).distinctBy { it.id },
                    chat = x.chat.copy(mode = p.mode, handler = p.handler, status = p.status, needsHuman = p.needsHuman, waExpired = p.waExpired),
                )
            }
        }
    }

    Every(4_000, key = id, enabled = d != null) { poll() }
    // آخر الرسائل ظاهرة دائماً: عند الفتح ووصول رسالة جديدة
    LaunchedEffect(d?.messages?.size) {
        val n = list.layoutInfo.totalItemsCount
        if (n > 0) list.animateScrollToItem(n - 1)
    }

    fun mode(to: String) = run.run("mode") {
        app.repo.chatMode(id, to).also { loader.refresh(silent = true); app.platform.refresh(force = true) }
    }

    fun send() {
        val text = input.trim()
        if (text.isEmpty()) return
        run.run("reply", onDone = {
            input = ""
            loader.refresh(silent = true)
            app.platform.refresh(force = true)
        }) { app.repo.chatReply(id, text) }
    }

    Screen(
        d?.chat?.name ?: "المحادثة",
        subtitle = d?.chat?.let { listOf(it.channelLabel, Fmt.ltr(it.phone)).filter { s -> s.isNotBlank() }.joinToString(" · ") },
        state = list,
        refreshing = load.refreshing, onRefresh = { loader.refresh() },
        actions = { if (d != null) RoundIcon(Lucide.Info, { info = true }) },
        spacing = 10.dp,
        bottomPadding = if (d?.chat?.waExpired == true) 190.dp else 110.dp,
        bottomBar = if (d != null) ({
            Composer(
                input, { input = it.take(4000) }, enabled = true, busy = run.isBusy("reply"), placeholder = "اكتب ردك",
                header = if (d.chat.waExpired) ({
                    NoticeBar(Lucide.TriangleAlert, Theme.c.warning, "مرّ أكثر من 24 ساعة على آخر رسالة منه؛ واتساب لا يسمح بالرد الحر حتى يراسلنا من جديد.")
                }) else null,
            ) { send() }
        }) else null,
    ) {
        loaded(load, { loader.refresh() }, skeleton = 4, skeletonHeight = 80.dp) { x ->
            item(key = "state") {
                StateCard(x.chat, busy = run.busy != null && run.busy != "reply", onTake = { mode("human") }, onBot = { mode("bot") }, onClose = { closing = true })
            }
            val heads = dayHeads(x.messages, { it.id }) { it.at }
            x.messages.forEach { m ->
                item(key = "m${m.id}") {
                    Column {
                        if (m.id in heads) DayHeader(m.at, top = 4.dp)
                        Message(m)
                    }
                }
            }
        }
    }

    if (info && d != null) {
        ChatInfoSheet(d, session.can("subscribers.view"), onDismiss = { info = false }) { sid ->
            info = false
            nav.navigate(SubscriberR(sid))
        }
    }
    if (closing) {
        Confirm(
            "إغلاق المحادثة؟", "يرد المساعد الآلي على رسالة المشترك التالية.", confirm = "إغلاق", icon = Lucide.CircleCheck,
            onDismiss = { closing = false },
        ) {
            closing = false
            run.run("close", onDone = { app.platform.refresh(force = true); nav.popBackStack() }) { app.repo.chatClose(id) }
        }
    }
}

/** حالة المحادثة: مع شخص أو مع المساعد الآلي، وأزرار الاستلام والإعادة والإغلاق */
@Composable
private fun StateCard(chat: ChatInfo, busy: Boolean, onTake: () -> Unit, onBot: () -> Unit, onClose: () -> Unit) {
    val c = Theme.c
    val human = chat.mode == "human"
    val waiting = chat.needsHuman && chat.status == "open"
    Glass(Modifier.fillMaxWidth(), tint = if (waiting) c.danger else null) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(42.dp).clip(CircleShape).background((if (human) c.info else c.primary).copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center,
            ) { Icon(if (human) Lucide.UserCheck else Lucide.Bot, null, tint = if (human) c.info else c.primary, modifier = Modifier.size(20.dp)) }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(if (human) "مع شخص" else "مع المساعد الآلي", style = Theme.t.bodyStrong, color = c.text)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(top = 4.dp)) {
                    if (waiting) Tag("بانتظار رد", c.danger, solid = true)
                    if (chat.status == "closed") Tag("مغلقة", c.textDim)
                    if (human && chat.handler.isNotBlank()) Tag(if (chat.handler == "network") "معك" else "مع فريق المنصة", c.info)
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            if (human) {
                Button("إعادتها للمساعد الآلي", onBot, Modifier.weight(1f), icon = Lucide.Bot, tone = Tone.Neutral, height = 44.dp, enabled = !busy)
            } else {
                Button("استلام المحادثة", onTake, Modifier.weight(1f), icon = Lucide.UserCheck, height = 44.dp, enabled = !busy)
            }
            if (chat.status == "open") {
                Button("إغلاق", onClose, Modifier.weight(0.6f), icon = Lucide.CircleCheck, tone = Tone.Neutral, height = 44.dp, enabled = !busy)
            }
        }
    }
}

/** رسالة: المشترك في جهة، والمساعد الآلي وصاحب الشبكة وفريق المنصة في الجهة الأخرى، والملاحظات في الوسط */
@Composable
private fun Message(m: ChatMessage) {
    val c = Theme.c
    if (m.role == "note") {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
            Row(
                Modifier.widthIn(max = 340.dp).clip(RoundedCornerShape(14.dp)).background(c.surfaceHigh).padding(horizontal = 12.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Lucide.Info, null, tint = c.textDim, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(6.dp))
                Text(m.body, style = Theme.t.caption, color = c.textDim, modifier = Modifier.weight(1f, fill = false))
                Spacer(Modifier.width(8.dp))
                Text(Fmt.time(m.at), style = Theme.t.caption, color = c.textFaint)
            }
        }
        return
    }
    val subscriber = m.role == "user"
    val staff = m.role == "staff"
    val label = when (m.role) {
        "user" -> "المشترك"
        "bot" -> "المساعد الآلي"
        else -> listOfNotNull(m.sender.takeIf { it.isNotBlank() && m.side != "admin" }, if (m.side == "network") "صاحب الشبكة" else "فريق المنصة").joinToString(" · ")
    }
    val shape = if (subscriber) RoundedCornerShape(topStart = 6.dp, topEnd = 20.dp, bottomEnd = 20.dp, bottomStart = 20.dp)
    else RoundedCornerShape(topStart = 20.dp, topEnd = 6.dp, bottomEnd = 20.dp, bottomStart = 20.dp)
    val bg = when {
        subscriber -> c.surface
        staff -> c.primary
        else -> c.primary.copy(alpha = if (c.dark) 0.18f else 0.10f)
    }
    val fg = if (staff) Color.White else c.text
    Row(Modifier.fillMaxWidth(), horizontalArrangement = if (subscriber) Arrangement.Start else Arrangement.End) {
        Column(
            Modifier.padding(start = if (subscriber) 0.dp else 44.dp, end = if (subscriber) 44.dp else 0.dp),
            horizontalAlignment = if (subscriber) Alignment.Start else Alignment.End,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)) {
                if (m.role == "bot") {
                    Icon(Lucide.Bot, null, tint = c.primary, modifier = Modifier.size(13.dp))
                    Spacer(Modifier.width(4.dp))
                }
                Text("$label · ${Fmt.time(m.at)}", style = Theme.t.caption, color = c.textFaint, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Box(
                Modifier.widthIn(max = 320.dp).clip(shape).background(bg)
                    .then(if (subscriber) Modifier.border(1.dp, c.stroke, shape) else Modifier)
                    .padding(horizontal = 15.dp, vertical = 11.dp),
            ) {
                SelectionContainer {
                    Text(m.body, style = Theme.t.body.copy(textDirection = TextDirection.Content), color = fg)
                }
            }
        }
    }
}

@Composable
private fun ChatInfoSheet(d: ChatDetail, canOpen: Boolean, onDismiss: () -> Unit, onSubscriber: (Long) -> Unit) {
    val c = Theme.c
    Sheet("بيانات المحادثة", onDismiss) {
        InfoRow(d.chat.channelLabel.ifBlank { "واتساب" }, d.chat.phone, mono = true)
        if (d.chat.waName.isNotBlank()) InfoRow("الاسم في واتساب", d.chat.waName)
        InfoRow("بدأت", Fmt.dateTime(d.chat.createdAt))
        Spacer(Modifier.height(14.dp))
        Text("المشترك", style = Theme.t.label, color = c.textDim, modifier = Modifier.padding(start = 4.dp, bottom = 8.dp))
        if (d.subscribers.isEmpty()) {
            Text("لم يُعرف المشترك من رقمه.", style = Theme.t.body, color = c.textDim, modifier = Modifier.padding(start = 4.dp))
        }
        d.subscribers.forEachIndexed { i, s ->
            if (i > 0) Hairline(Modifier.padding(vertical = 6.dp))
            SubscriberLine(s, if (canOpen) ({ onSubscriber(s.id) }) else null)
        }
    }
}

@Composable
private fun SubscriberLine(s: ChatSubscriber, onClick: (() -> Unit)?) {
    val app = LocalApp.current
    val session by app.session.state.collectAsState()
    val c = Theme.c
    val tint = when (s.state) {
        "suspended", "expired" -> c.danger
        "expiring" -> c.warning
        "new" -> c.info
        else -> c.success
    }
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).then(if (onClick != null) Modifier.pressable(onClick = onClick) else Modifier).padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(s.name, style = Theme.t.bodyStrong, color = if (onClick != null) c.primary else c.text)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 4.dp)) {
                Text(s.plan, style = Theme.t.caption, color = c.textDim)
                Tag(s.stateLabel, tint)
            }
            Text(
                "ينتهي: ${Fmt.dateTime(s.expiresAt)}" + if (s.balance > 0) " · مستحق ${Fmt.money(s.balance, session.network?.currency ?: "₪")}" else "",
                style = Theme.t.caption, color = c.textDim, modifier = Modifier.padding(top = 4.dp),
            )
        }
        if (onClick != null) Icon(Lucide.ChevronLeft, null, tint = c.textFaint, modifier = Modifier.size(18.dp))
    }
}
