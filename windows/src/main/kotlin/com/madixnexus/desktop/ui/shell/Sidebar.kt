package com.madixnexus.desktop.ui.shell

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.madixnexus.desktop.BuildConfig
import com.madixnexus.desktop.core.Fmt
import com.madixnexus.desktop.ui.LocalApp
import com.madixnexus.desktop.ui.components.Confirm
import com.madixnexus.desktop.ui.icons.Lucide
import com.madixnexus.desktop.ui.nav.RoutersR
import com.madixnexus.desktop.ui.nav.SessionsR
import com.madixnexus.desktop.ui.theme.Brand
import com.madixnexus.desktop.ui.theme.Theme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDate

/** عرض القائمة الجانبية على الكمبيوتر */
val SidebarWidth = 286.dp

/**
 * القائمة الجانبية الدائمة، كقائمة الموقع: بطاقة الشبكة بأرقام حية، بحث في الصفحات،
 * صفحات الشبكة الأساسية، ثم «الأقسام» تُطوى وتُفتح، وأسفلها الموظف والإصدار والخروج.
 */
@Composable
fun Sidebar(
    groups: List<NavGroup>,
    active: NavItem?,
    stats: NavStats,
    onOpen: (NavItem) -> Unit,
    onAccount: () -> Unit,
    searchFocus: FocusRequester,
    modifier: Modifier = Modifier,
) {
    val app = LocalApp.current
    val scope = rememberCoroutineScope()
    val s by app.session.state.collectAsState()
    val status by app.platform.status.collectAsState()
    val c = Theme.c
    val field = rememberTextFieldState()
    val query = field.text.toString()
    val words = remember(query) { menuNorm(query).split(' ').filter { it.isNotEmpty() } }
    val shown = remember(groups, words) { navFilter(groups, words) }
    // الأقسام المفتوحة: القسم الذي فيه الصفحة الحالية يُفتح وحده، ويبقى ما فتحه المستخدم مفتوحاً
    var opened by remember { mutableStateOf(emptySet<String>()) }
    val activeGroup = remember(groups, active) { groups.firstOrNull { g -> active != null && active in g.items }?.title }
    // كما في الموقع: عند فتح صفحة يبقى قسمها وحده مفتوحاً
    LaunchedEffect(activeGroup) { opened = setOfNotNull(activeGroup) }
    var logout by remember { mutableStateOf(false) }

    // فتح صفحة يمسح البحث كي تعود القائمة كاملة
    val go: (NavItem) -> Unit = { m -> onOpen(m); field.clearText() }

    fun count(m: NavItem): Int = when (m.badge) {
        "inbox" -> status?.inboxWaiting ?: 0
        "support" -> status?.supportUnread ?: 0
        "alerts" -> stats.unread ?: 0
        "down" -> stats.down
        else -> 0
    }

    Column(
        modifier
            .width(SidebarWidth)
            .fillMaxHeight()
            .background(c.surface),
    ) {
        BrandCard(s.network?.name.orEmpty(), s.network?.logo.orEmpty(), stats, s.can("sessions.view"), s.can("routers.view"), onOpen = { r ->
            groups.flatMap { it.items }.firstOrNull { it.route == r }?.let(onOpen)
        })
        PageSearch(
            field, searchFocus,
            onSubmit = { bestMatch(shown, query)?.let(go) },
            onClear = { field.clearText() },
        )
        Column(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 10.dp, vertical = 4.dp),
        ) {
            var deptLabel = false
            shown.forEach { g ->
                when {
                    g.title == null -> g.items.forEach { m -> NavRow(m, m == active, count(m), words, stats, onClick = { go(m) }) }

                    !g.dept -> {
                        val open = words.isNotEmpty() || g.title !in s.menuClosed
                        GroupTitle(g.title, open, enabled = words.isEmpty()) {
                            val closed = if (open) s.menuClosed + g.title else s.menuClosed - g.title
                            scope.launch { app.session.setMenuClosed(closed) }
                        }
                        AnimatedVisibility(open, enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
                            Column { g.items.forEach { m -> NavRow(m, m == active, count(m), words, stats, onClick = { go(m) }) } }
                        }
                    }

                    else -> {
                        if (!deptLabel) {
                            deptLabel = true
                            SectionLabel("الأقسام")
                        }
                        val single = g.items.size == 1 && words.isEmpty()
                        if (single) {
                            // قسم بصفحة واحدة: سطر مباشر باسم القسم، كما في الموقع
                            val m = g.items.first()
                            NavRow(m.copy(label = g.title, icon = g.icon ?: m.icon), m == active, count(m), words, stats, onClick = { go(m) })
                        } else {
                            val open = words.isNotEmpty() || g.title in opened
                            val alerts = g.items.sumOf { count(it) } > 0
                            DeptRow(g, open, current = g.title == activeGroup, alerts = alerts) {
                                opened = if (open) opened - g.title else opened + g.title
                            }
                            AnimatedVisibility(open, enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
                                Column(Modifier.padding(start = 14.dp)) {
                                    g.items.forEach { m -> NavRow(m, m == active, count(m), words, stats, branch = true, onClick = { go(m) }) }
                                }
                            }
                        }
                    }
                }
            }
            if (shown.isEmpty()) {
                Column(Modifier.fillMaxWidth().padding(vertical = 28.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Lucide.Search, null, tint = c.textFaint, modifier = Modifier.size(22.dp))
                    Spacer(Modifier.height(8.dp))
                    Text("لا توجد صفحة بهذا الاسم", style = Theme.t.body, color = c.textDim)
                }
            }
            Spacer(Modifier.height(10.dp))
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(c.stroke))
        UserFoot(s.user?.name.orEmpty(), if (s.user?.isOwner == true) "المالك" else s.user?.username.orEmpty(), onAccount = onAccount, onLogout = { logout = true })
    }

    if (logout) Confirm("تسجيل الخروج؟", confirm = "خروج", danger = true, icon = Lucide.LogOut, onDismiss = { logout = false }) {
        logout = false
        scope.launch { app.auth.logout(); app.lock.reset() }
    }
}

/** أفضل نتيجة لـ Enter في بحث القائمة: الاسم المطابق تماماً، ثم ما يبدأ بالبحث، ثم أول نتيجة */
internal fun bestMatch(groups: List<NavGroup>, query: String): NavItem? {
    val q = menuNorm(query)
    val all = groups.flatMap { it.items }
    return all.firstOrNull { menuNorm(it.label) == q } ?: all.firstOrNull { menuNorm(it.label).startsWith(q) } ?: all.firstOrNull()
}

/** اسم الشبكة كما في الموقع: «شبكة X» إلا إن بدأ الاسم بها */
internal fun networkTitle(name: String): String {
    val n = name.trim()
    if (n.isEmpty()) return "Madix Nexus"
    return if (Regex("^(شبكة|network\\b|MADIX NEXUS$)", RegexOption.IGNORE_CASE).containsMatchIn(n)) n else "شبكة $n"
}

@Composable
private fun BrandCard(name: String, logo: String, stats: NavStats, online: Boolean, routers: Boolean, onOpen: (Any) -> Unit) {
    val c = Theme.c
    val shape = RoundedCornerShape(18.dp)
    Column(
        Modifier
            .padding(start = 12.dp, end = 12.dp, top = 12.dp)
            .fillMaxWidth()
            .clip(shape)
            .background(c.bg)
            .border(1.dp, c.stroke, shape)
            .padding(12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(Brush.linearGradient(listOf(Brand.Electric, Color(0xFF3B82F6)))),
                contentAlignment = Alignment.Center,
            ) {
                if (logo.isNotBlank()) AsyncImage(logo, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                else Text(networkTitle(name).take(1).uppercase(), style = Theme.t.title, color = Color.White)
            }
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(networkTitle(name), style = Theme.t.heading, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    "MADIX NEXUS",
                    style = Theme.t.caption.copy(
                        brush = Brush.linearGradient(listOf(Brand.Electric, Brand.Cyan)), fontWeight = FontWeight.Bold,
                        letterSpacing = 1.6.sp, textDirection = TextDirection.Ltr,
                    ),
                )
            }
        }
        if (online || routers) {
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (online) {
                    Stat(stats.online?.let { Fmt.int(it) } ?: "—", "متصل", dot = c.success, onClick = { onOpen(SessionsR()) })
                }
                if (routers) {
                    val down = stats.down
                    Stat(
                        stats.routersTotal?.let { "${stats.routersOnline ?: 0}/$it" } ?: "—", "الأجهزة",
                        dot = when {
                            (stats.routersTotal ?: 0) == 0 -> c.textFaint
                            down > 0 -> c.danger
                            else -> c.success
                        },
                        onClick = { onOpen(RoutersR()) },
                    )
                    val (v, u) = rate(stats.bps)
                    Stat(v, u, dot = null, ltrLabel = true, onClick = { onOpen(RoutersR()) })
                }
            }
        }
    }
}

@Composable
private fun RowScope.Stat(value: String, label: String, dot: Color?, ltrLabel: Boolean = false, onClick: () -> Unit) {
    val c = Theme.c
    val hover = remember { MutableInteractionSource() }
    val hovered by hover.collectIsHoveredAsState()
    Column(
        Modifier
            .weight(1f)
            .clip(RoundedCornerShape(12.dp))
            .background(if (hovered) c.surfaceHigh else c.surface)
            .border(1.dp, c.stroke, RoundedCornerShape(12.dp))
            .hoverable(hover)
            .clickable(onClick = onClick)
            .pointerHoverIcon(PointerIcon.Hand)
            .padding(horizontal = 9.dp, vertical = 7.dp),
    ) {
        Text(value, style = Theme.t.bodyStrong.copy(fontSize = 16.sp, textDirection = TextDirection.Ltr), color = c.text, maxLines = 1)
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (dot != null) {
                Box(Modifier.size(6.dp).clip(CircleShape).background(dot))
                Spacer(Modifier.width(4.dp))
            }
            Text(label, style = Theme.t.caption.copy(textDirection = if (ltrLabel) TextDirection.Ltr else TextDirection.Content), color = c.textDim, maxLines = 1)
        }
    }
}

@Composable
private fun PageSearch(field: TextFieldState, focus: FocusRequester, onSubmit: () -> Unit, onClear: () -> Unit) {
    val query = field.text
    val c = Theme.c
    var focused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(14.dp)
    Row(
        Modifier
            .padding(start = 12.dp, end = 12.dp, top = 10.dp, bottom = 6.dp)
            .fillMaxWidth()
            .height(42.dp)
            .clip(shape)
            .background(c.bg)
            .border(1.dp, if (focused) c.primary.copy(alpha = 0.6f) else c.stroke, shape)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Lucide.Search, null, tint = c.textFaint, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(8.dp))
        Box(Modifier.weight(1f)) {
            if (query.isEmpty()) Text("ابحث عن صفحة...", style = Theme.t.body, color = c.textFaint, maxLines = 1)
            BasicTextField(
                state = field,
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focus)
                    .onFocusChanged { focused = it.isFocused }
                    .onPreviewKeyEvent { e ->
                        if (e.type == KeyEventType.KeyDown && e.key == Key.Escape && query.isNotEmpty()) {
                            onClear()
                            true
                        } else false
                    },
                lineLimits = TextFieldLineLimits.SingleLine,
                textStyle = Theme.t.body.copy(color = c.text),
                cursorBrush = SolidColor(c.primary),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                onKeyboardAction = { onSubmit() },
            )
        }
        if (query.isNotEmpty()) {
            Icon(
                Lucide.X, "مسح", tint = c.textDim,
                modifier = Modifier.size(16.dp).clip(CircleShape).clickable(onClick = onClear).pointerHoverIcon(PointerIcon.Hand),
            )
        } else {
            // اختصار فتح البحث (في الموقع «/»)
            Text(
                "Ctrl K", style = Theme.t.caption.copy(fontWeight = FontWeight.Bold, textDirection = TextDirection.Ltr, fontSize = 10.sp), color = c.textDim, textAlign = TextAlign.Center,
                modifier = Modifier
                    .defaultMinSize(minWidth = 20.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(c.surface)
                    .border(1.dp, c.stroke, RoundedCornerShape(6.dp))
                    .padding(horizontal = 5.dp, vertical = 1.dp),
            )
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text, style = Theme.t.label, color = Theme.c.textDim,
        modifier = Modifier.fillMaxWidth().padding(start = 12.dp, end = 12.dp, top = 16.dp, bottom = 6.dp),
    )
}

@Composable
private fun GroupTitle(title: String, open: Boolean, enabled: Boolean, onToggle: () -> Unit) {
    val c = Theme.c
    val turn by animateFloatAsState(if (open) 0f else 90f, label = "chevron")
    Row(
        Modifier
            .fillMaxWidth()
            .padding(top = 12.dp, bottom = 2.dp)
            .clip(RoundedCornerShape(10.dp))
            .then(if (enabled) Modifier.clickable(onClick = onToggle).pointerHoverIcon(PointerIcon.Hand) else Modifier)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, style = Theme.t.label, color = c.textDim, modifier = Modifier.weight(1f))
        if (enabled) Icon(Lucide.ChevronDown, null, tint = c.textFaint, modifier = Modifier.size(15.dp).rotate(turn))
    }
}

@Composable
private fun NavRow(m: NavItem, selected: Boolean, badge: Int, words: List<String>, stats: NavStats, branch: Boolean = false, onClick: () -> Unit) {
    val c = Theme.c
    val hover = remember { MutableInteractionSource() }
    val hovered by hover.collectIsHoveredAsState()
    val label = remember(m.label, words, c) {
        highlight(m.label, words, SpanStyle(color = c.primary, fontWeight = FontWeight.Bold, background = c.primary.copy(alpha = 0.12f)))
    }
    val shape = RoundedCornerShape(12.dp)
    // الصفحة الحالية تظهر في القائمة ولو كانت في آخرها (بعد انفتاح قسمها)
    val reveal = remember { BringIntoViewRequester() }
    LaunchedEffect(selected) {
        if (selected) {
            delay(320)
            reveal.bringIntoView()
        }
    }
    val bg = when {
        selected -> Brush.linearGradient(listOf(Brand.Electric, Color(0xFF3B6FF0)))
        hovered -> SolidColor(c.surfaceHigh)
        else -> SolidColor(Color.Transparent)
    }
    Row(
        Modifier
            .fillMaxWidth()
            .bringIntoViewRequester(reveal)
            .padding(vertical = 1.dp)
            .clip(shape)
            .background(bg)
            .hoverable(hover)
            .clickable(onClick = onClick)
            .pointerHoverIcon(PointerIcon.Hand)
            .padding(horizontal = 8.dp, vertical = if (branch) 4.dp else 5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val box = if (branch) 28.dp else 32.dp
        Box(
            Modifier
                .size(box)
                .clip(RoundedCornerShape(9.dp))
                .background(if (selected) Color.White.copy(alpha = 0.18f) else c.primary.copy(alpha = if (c.dark) 0.14f else 0.07f)),
            contentAlignment = Alignment.Center,
        ) { Icon(m.icon, null, tint = if (selected) Color.White else c.primary, modifier = Modifier.size(if (branch) 15.dp else 17.dp)) }
        Spacer(Modifier.width(10.dp))
        Text(
            label, style = if (selected) Theme.t.bodyStrong else Theme.t.body, color = if (selected) Color.White else c.text,
            maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f),
        )
        when {
            m.badge == "ai" -> Chip("AI", if (selected) Color.White else c.primary)
            m.badge == "online" -> stats.online?.let { Text(Fmt.int(it), style = Theme.t.label.copy(textDirection = TextDirection.Ltr), color = if (selected) Color.White else c.textDim) }
            badge > 0 -> Chip(if (badge > 99) "99+" else Fmt.int(badge), c.danger, solid = true)
        }
    }
}

@Composable
private fun DeptRow(g: NavGroup, open: Boolean, current: Boolean, alerts: Boolean, onToggle: () -> Unit) {
    val c = Theme.c
    val hover = remember { MutableInteractionSource() }
    val hovered by hover.collectIsHoveredAsState()
    val turn by animateFloatAsState(if (open) 0f else 90f, label = "dept")
    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 1.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (hovered) c.surfaceHigh else Color.Transparent)
            .hoverable(hover)
            .clickable(onClick = onToggle)
            .pointerHoverIcon(PointerIcon.Hand)
            .padding(horizontal = 8.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(32.dp).clip(RoundedCornerShape(9.dp)).background(c.primary.copy(alpha = if (c.dark) 0.14f else 0.07f)),
            contentAlignment = Alignment.Center,
        ) { Icon(g.icon ?: Lucide.Layers, null, tint = c.primary, modifier = Modifier.size(17.dp)) }
        Spacer(Modifier.width(10.dp))
        Text(
            g.title.orEmpty(), style = if (current) Theme.t.bodyStrong else Theme.t.body, color = if (current) c.primary else c.text,
            maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f),
        )
        if (alerts) {
            Box(Modifier.size(7.dp).clip(CircleShape).background(c.danger))
            Spacer(Modifier.width(8.dp))
        }
        Text(Fmt.int(g.items.size), style = Theme.t.label.copy(textDirection = TextDirection.Ltr), color = c.textDim)
        Spacer(Modifier.width(8.dp))
        Icon(Lucide.ChevronDown, null, tint = c.textFaint, modifier = Modifier.size(15.dp).rotate(turn))
    }
}

@Composable
private fun Chip(text: String, tint: Color, solid: Boolean = false) {
    Text(
        text, style = Theme.t.caption.copy(textDirection = TextDirection.Ltr, fontWeight = FontWeight.Bold),
        color = if (solid) Color.White else tint, textAlign = TextAlign.Center,
        modifier = Modifier
            .padding(start = 6.dp)
            .defaultMinSize(minWidth = 22.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(if (solid) tint else tint.copy(alpha = 0.14f))
            .padding(horizontal = 6.dp, vertical = 1.dp),
    )
}

@Composable
private fun UserFoot(name: String, role: String, onAccount: () -> Unit, onLogout: () -> Unit) {
    val c = Theme.c
    val hover = remember { MutableInteractionSource() }
    val hovered by hover.collectIsHoveredAsState()
    Column(Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Row(
                Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (hovered) c.surfaceHigh else Color.Transparent)
                    .hoverable(hover)
                    .clickable(onClick = onAccount)
                    .pointerHoverIcon(PointerIcon.Hand)
                    .padding(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    Modifier.size(36.dp).clip(CircleShape).background(c.success.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center,
                ) { Text(initials(name), style = Theme.t.label.copy(fontWeight = FontWeight.Bold), color = c.success) }
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(name.ifBlank { "—" }, style = Theme.t.bodyStrong, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    if (role.isNotBlank()) Text(role, style = Theme.t.caption, color = c.textDim, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            Spacer(Modifier.width(6.dp))
            LogoutButton(onLogout)
        }
        Row(
            Modifier.fillMaxWidth().padding(start = 6.dp, end = 6.dp, top = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Lucide.Calendar, null, tint = c.textFaint, modifier = Modifier.size(13.dp))
                Spacer(Modifier.width(6.dp))
                Text(LocalDate.now().toString(), style = Theme.t.caption.copy(textDirection = TextDirection.Ltr), color = c.textFaint)
            }
            Text(
                BuildConfig.VERSION_NAME, style = Theme.t.caption.copy(textDirection = TextDirection.Ltr), color = c.textDim,
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(c.surfaceHigh)
                    .border(1.dp, c.stroke, RoundedCornerShape(10.dp))
                    .padding(horizontal = 8.dp, vertical = 2.dp),
            )
        }
    }
}

@Composable
private fun LogoutButton(onClick: () -> Unit) {
    val c = Theme.c
    val hover = remember { MutableInteractionSource() }
    val hovered by hover.collectIsHoveredAsState()
    Box(
        Modifier
            .size(38.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (hovered) c.danger.copy(alpha = 0.10f) else Color.Transparent)
            .border(1.dp, c.stroke, RoundedCornerShape(12.dp))
            .hoverable(hover)
            .clickable(onClick = onClick)
            .pointerHoverIcon(PointerIcon.Hand),
        contentAlignment = Alignment.Center,
    ) { Icon(Lucide.LogOut, "تسجيل الخروج", tint = if (hovered) c.danger else c.textDim, modifier = Modifier.size(17.dp)) }
}

/** أول حرفين من الاسم كما في صورة الموظف في الموقع */
internal fun initials(name: String): String {
    val parts = name.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
    return when {
        parts.isEmpty() -> "M"
        parts.size == 1 -> parts[0].take(2)
        else -> "${parts[0].first()}${parts[1].first()}"
    }
}

/** السرعة للعرض كما في الموقع: Kbps تحت الميغا، Gbps من الألف ميغا */
internal fun rate(bps: Long?): Pair<String, String> {
    val b = bps ?: return "—" to "Mbps"
    fun trim(v: Double, digits: Int): String =
        String.format(java.util.Locale.US, "%.${digits}f", v).trimEnd('0').trimEnd('.')
    return when {
        b < 1_000_000 -> Math.round(b / 1000.0).toString() to "Kbps"
        b < 1_000_000_000 -> {
            val m = b / 1_000_000.0
            (if (m < 100) trim(m, 1) else Math.round(m).toString()) to "Mbps"
        }
        else -> trim(b / 1_000_000_000.0, 2) to "Gbps"
    }
}
