package com.madixnexus.android.ui.shell

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DrawerState
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.focus.focusTarget
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.madixnexus.android.BuildConfig
import com.madixnexus.android.core.Fmt
import com.madixnexus.android.ui.LocalApp
import com.madixnexus.android.ui.components.EmptyState
import com.madixnexus.android.ui.components.SearchBox
import com.madixnexus.android.ui.components.pressable
import com.madixnexus.android.ui.icons.Lucide
import com.madixnexus.android.ui.screens.more.Module
import com.madixnexus.android.ui.screens.more.ModuleGroup
import com.madixnexus.android.ui.screens.more.ProfileCard
import com.madixnexus.android.ui.screens.more.modulesFor
import com.madixnexus.android.ui.theme.Theme
import kotlinx.coroutines.launch
import java.time.LocalDateTime

/** توحيد النص للبحث في القائمة كما في الموقع: بلا تشكيل ولا تطويل، وبتوحيد الألف والتاء المربوطة والياء والهمزات */
internal fun menuNorm(s: String): String = s.lowercase()
    .replace(Regex("[ً-ْـ]"), "")
    .replace(Regex("[أإآٱ]"), "ا")
    .replace('ة', 'ه').replace('ى', 'ي').replace('ؤ', 'و').replace('ئ', 'ي')
    .replace(Regex("\\s+"), " ").trim()

/** أقسام المجموعات التي تطابق كل الكلمات في اسم القسم أو اسم مجموعته */
internal fun menuFilter(groups: List<ModuleGroup>, words: List<String>): List<ModuleGroup> =
    if (words.isEmpty()) groups
    else groups.mapNotNull { g ->
        val gn = menuNorm(g.title)
        g.items.filter { m -> "${menuNorm(m.label)} $gn".let { hay -> words.all { it in hay } } }
            .takeIf { it.isNotEmpty() }?.let { ModuleGroup(g.title, it) }
    }

/**
 * القائمة الجانبية: أقسام التطبيق في مجموعات تنطوي وتنفتح، مع بحث فيها، كقائمة الموقع.
 * تُختار بدل صفحة "المزيد" من الإعدادات، وتتذكر المجموعات المطوية.
 */
@Composable
fun SideMenu(drawer: DrawerState, tabs: List<Tab>, onOpen: (Any) -> Unit, onSettings: () -> Unit) {
    val app = LocalApp.current
    val scope = rememberCoroutineScope()
    val s by app.session.state.collectAsState()
    val status by app.platform.status.collectAsState()
    val c = Theme.c
    val groups = remember(s.user, s.features, c, tabs) { modulesFor(s, c, tabs) }
    var query by rememberSaveable { mutableStateOf("") }
    val words = remember(query) { menuNorm(query).split(' ').filter { it.isNotEmpty() } }
    val shown = remember(groups, words) { menuFilter(groups, words) }
    fun count(m: Module): Int = when (m.badge) {
        "inbox" -> status?.inboxWaiting ?: 0
        "support" -> status?.supportUnread ?: 0
        else -> 0
    }
    val focus = LocalFocusManager.current
    var searching by remember { mutableStateOf(false) }
    // بعد إغلاق القائمة يُمسح البحث ويُترك حقله، فلا تبقى لوحة المفاتيح فوق الصفحة
    LaunchedEffect(drawer) {
        snapshotFlow { drawer.isClosed && !drawer.isAnimationRunning }.collect { closed ->
            if (closed) {
                if (searching) focus.clearFocus()
                query = ""
            }
        }
    }

    ModalDrawerSheet(
        modifier = Modifier.width(318.dp),
        drawerShape = RoundedCornerShape(topEnd = 28.dp, bottomEnd = 28.dp),
        drawerContainerColor = c.surface,
        drawerContentColor = c.text,
        drawerTonalElevation = 0.dp,
        windowInsets = WindowInsets(0),
    ) {
        // تنقل القائمة التركيز إليها حين تُفتح: يأخذه إطارها لا حقل البحث، كي لا تظهر لوحة المفاتيح وحدها
        Column(Modifier.fillMaxSize().focusTarget()) {
            ProfileCard(s, Modifier.statusBarsPadding().padding(start = 12.dp, end = 12.dp, top = 12.dp), onClick = onSettings)
            SearchBox(
                query, { query = it },
                Modifier.onFocusChanged { searching = it.hasFocus }.padding(start = 12.dp, end = 12.dp, top = 12.dp, bottom = 4.dp),
                label = "ابحث في القائمة",
                onSubmit = { shown.firstOrNull()?.items?.firstOrNull()?.let { onOpen(it.route) } },
            )
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 8.dp, vertical = 6.dp)) {
                shown.forEach { g ->
                    // أثناء البحث تظهر كل النتائج ولو كانت مجموعتها مطوية
                    val open = words.isNotEmpty() || g.title !in s.menuClosed
                    GroupTitle(g.title, open, enabled = words.isEmpty()) {
                        val closed = if (open) s.menuClosed + g.title else s.menuClosed - g.title
                        scope.launch { app.session.setMenuClosed(closed) }
                    }
                    AnimatedVisibility(open, enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
                        Column {
                            g.items.forEach { m -> MenuRow(m, count(m), words) { onOpen(m.route) } }
                        }
                    }
                }
                if (shown.isEmpty()) EmptyState(Lucide.Search, "لا توجد صفحة بهذا الاسم")
            }
            MenuFooter()
        }
    }
}

@Composable
private fun GroupTitle(title: String, open: Boolean, enabled: Boolean, onToggle: () -> Unit) {
    val c = Theme.c
    val turn by animateFloatAsState(if (open) 0f else 90f, label = "chevron")
    Row(
        Modifier
            .fillMaxWidth()
            .padding(top = 6.dp)
            .clip(RoundedCornerShape(12.dp))
            .pressable(enabled = enabled, haptic = false, scaleTo = 1f, onClick = onToggle)
            .padding(horizontal = 10.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, style = Theme.t.label, color = c.textDim, modifier = Modifier.weight(1f))
        if (enabled) Icon(Lucide.ChevronDown, null, tint = c.textFaint, modifier = Modifier.size(16.dp).rotate(turn))
    }
}

@Composable
private fun MenuRow(m: Module, badge: Int, words: List<String>, onClick: () -> Unit) {
    val c = Theme.c
    val label = remember(m.label, words, c) { highlight(m.label, words, SpanStyle(color = c.primary, fontWeight = FontWeight.Bold, background = c.primary.copy(alpha = 0.12f))) }
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .pressable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(Brush.linearGradient(listOf(m.tint.copy(alpha = 0.24f), m.tint.copy(alpha = 0.07f))))
                .border(1.dp, m.tint.copy(alpha = 0.22f), RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center,
        ) { Icon(m.icon, null, tint = m.tint, modifier = Modifier.size(18.dp)) }
        Spacer(Modifier.width(12.dp))
        Text(label, style = Theme.t.body, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
        if (m.badge == "ai") Chip("AI", c.accent)
        if (badge > 0) Chip(if (badge > 99) "99+" else Fmt.int(badge), c.danger, solid = true)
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

/** تاريخ اليوم وإصدار التطبيق أسفل القائمة، كما في الموقع */
@Composable
private fun MenuFooter() {
    val c = Theme.c
    Row(
        Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Lucide.Calendar, null, tint = c.textFaint, modifier = Modifier.size(14.dp))
            Spacer(Modifier.width(6.dp))
            Text(Fmt.date(LocalDateTime.now()), style = Theme.t.caption.copy(textDirection = TextDirection.Ltr), color = c.textFaint)
        }
        Text(
            "الإصدار ${BuildConfig.VERSION_NAME}", style = Theme.t.caption, color = c.textDim,
            modifier = Modifier.clip(RoundedCornerShape(10.dp)).background(c.surfaceHigh).border(1.dp, c.stroke, RoundedCornerShape(10.dp))
                .padding(horizontal = 8.dp, vertical = 2.dp),
        )
    }
}

/** تمييز الكلمات المطابقة في اسم القسم؛ لا تمييز إن غيّر التوحيد طول النص (كالتشكيل) فلا تتطابق المواضع */
internal fun highlight(text: String, words: List<String>, style: SpanStyle): AnnotatedString {
    val n = menuNorm(text)
    if (words.isEmpty() || n.length != text.length) return AnnotatedString(text)
    val marks = words.mapNotNull { w -> n.indexOf(w).takeIf { it >= 0 }?.let { it until it + w.length } }.sortedBy { it.first }
    return buildAnnotatedString {
        var at = 0
        marks.forEach { r ->
            val from = maxOf(r.first, at)
            if (r.last + 1 <= from) return@forEach
            append(text.substring(at, from))
            withStyle(style) { append(text.substring(from, r.last + 1)) }
            at = r.last + 1
        }
        append(text.substring(at))
    }
}
