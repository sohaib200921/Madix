package com.madixnexus.android.ui.screens.assistant

import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.edit
import com.madixnexus.android.data.SearchItem
import com.madixnexus.android.ui.LocalApp
import com.madixnexus.android.ui.components.EmptyState
import com.madixnexus.android.ui.components.ErrorState
import com.madixnexus.android.ui.components.Glass
import com.madixnexus.android.ui.components.Grid
import com.madixnexus.android.ui.components.IconOrb
import com.madixnexus.android.ui.components.LocalNav
import com.madixnexus.android.ui.components.Screen
import com.madixnexus.android.ui.components.SectionTitle
import com.madixnexus.android.ui.components.Skeleton
import com.madixnexus.android.ui.components.Tag
import com.madixnexus.android.ui.components.TileShape
import com.madixnexus.android.ui.components.pressable
import com.madixnexus.android.ui.friendly
import com.madixnexus.android.ui.icons.Lucide
import com.madixnexus.android.ui.nav.routeFor
import com.madixnexus.android.ui.theme.Palette
import com.madixnexus.android.ui.theme.Theme
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay

// ---------------------------------------------------------------------
// البحث الشامل: المشتركون والكروت وأجهزة MikroTik والمواقع والأجهزة
// ---------------------------------------------------------------------

/** ترتيب أنواع النتائج كما تُعرض */
private val KindOrder = listOf("subscriber", "card", "router", "site", "device", "unit")

private fun kindTitle(type: String): String = when (type) {
    "subscriber" -> "المشتركون"
    "card" -> "الكروت"
    "router" -> "أجهزة MikroTik"
    "site" -> "الأبراج والمواقع"
    "device" -> "الأجهزة"
    "unit" -> "الأجهزة المرقّمة"
    else -> "نتائج"
}

private fun kindIcon(type: String): ImageVector = when (type) {
    "subscriber" -> Lucide.User
    "card" -> Lucide.Ticket
    "router" -> Lucide.Router
    "site" -> Lucide.RadioTower
    "device" -> Lucide.Smartphone
    "unit" -> Lucide.Barcode
    else -> Lucide.Search
}

private fun kindColor(p: Palette, type: String): Color = when (type) {
    "subscriber" -> p.primary
    "card" -> p.accent
    "router" -> p.info
    "site" -> p.violet
    "device" -> p.warning
    "unit" -> p.success
    else -> p.textDim
}

/** أيقونات الإجراءات السريعة كما يسميها الخادم */
private fun actionIcon(name: String): ImageVector = when (name) {
    "user-plus" -> Lucide.UserPlus
    "wand-sparkles" -> Lucide.WandSparkles
    "shopping-cart" -> Lucide.ShoppingCart
    "scan-line" -> Lucide.ScanLine
    "router" -> Lucide.Router
    "layers" -> Lucide.Layers
    "package" -> Lucide.Package
    "store" -> Lucide.Store
    "wrench" -> Lucide.Wrench
    "user-cog" -> Lucide.UserCog
    "send" -> Lucide.Send
    else -> Lucide.Zap
}

private fun actionColor(p: Palette, name: String): Color = when (name) {
    "user-plus" -> p.primary
    "wand-sparkles" -> p.violet
    "shopping-cart" -> p.success
    "scan-line" -> p.accent
    "router", "layers" -> p.info
    "package" -> p.primary
    "store" -> p.warning
    "wrench" -> p.danger
    "send" -> p.success
    else -> p.textDim
}

/** آخر عمليات البحث لكل حساب على هذا الجهاز */
private object Recents {
    private const val MAX = 8
    private fun prefs(context: Context) = context.getSharedPreferences("search_recent", Context.MODE_PRIVATE)

    fun load(context: Context, key: String): List<String> =
        prefs(context).getString(key, null)?.split('\n')?.filter { it.isNotBlank() }.orEmpty()

    fun add(context: Context, key: String, term: String): List<String> {
        val next = (listOf(term) + load(context, key).filterNot { it.equals(term, ignoreCase = true) }).take(MAX)
        prefs(context).edit { putString(key, next.joinToString("\n")) }
        return next
    }

    fun clear(context: Context, key: String) = prefs(context).edit { remove(key) }
}

/** تمييز ما يطابق البحث داخل النص */
private fun highlight(text: String, term: String, color: Color): AnnotatedString = buildAnnotatedString {
    append(text)
    if (term.isBlank()) return@buildAnnotatedString
    var from = 0
    while (true) {
        val i = text.indexOf(term, from, ignoreCase = true)
        if (i < 0) break
        addStyle(SpanStyle(color = color, fontWeight = FontWeight.Bold), i, i + term.length)
        from = i + term.length
    }
}

@Composable
fun SearchScreen() {
    val app = LocalApp.current
    val nav = LocalNav.current
    val c = Theme.c
    val context = LocalContext.current
    val keyboard = LocalSoftwareKeyboardController.current
    val s by app.session.state.collectAsState()
    val recentKey = "${s.tenant}:${s.user?.id ?: 0}"
    var q by rememberSaveable { mutableStateOf("") }
    var results by remember { mutableStateOf<List<SearchItem>?>(null) }
    var searched by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var nonce by remember { mutableIntStateOf(0) }
    var actions by remember { mutableStateOf<List<SearchItem>>(emptyList()) }
    var recents by remember(recentKey) { mutableStateOf(Recents.load(context, recentKey)) }
    val focus = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        actions = runCatching { app.repo.searchActions().actions }.getOrDefault(emptyList())
    }
    LaunchedEffect(Unit) {
        delay(120)
        val _ = runCatching { focus.requestFocus() }
    }

    val term = q.trim()
    LaunchedEffect(term, nonce) {
        if (term.isEmpty()) {
            results = null
            error = null
            loading = false
            return@LaunchedEffect
        }
        loading = true
        delay(280)
        try {
            results = app.repo.search(term).items
            searched = term
            error = null
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            error = e.friendly()
        }
        loading = false
    }

    fun open(item: SearchItem) {
        val route = routeFor(item.url) ?: return
        if (term.isNotEmpty()) recents = Recents.add(context, recentKey, term)
        keyboard?.hide()
        nav.navigate(route)
    }

    // الإجراءات التي لها شاشة في التطبيق فقط
    val quick = remember(actions) { actions.mapNotNull { a -> routeFor(a.url)?.let { a to it } } }

    Screen("بحث", largeTitle = false, spacing = 0.dp) {
        item(key = "field") {
            SearchField(q, { q = it.take(60) }, focus, loading, Modifier.padding(top = 4.dp, bottom = 16.dp)) {
                results?.firstOrNull()?.let { open(it) }
            }
        }
        if (term.isEmpty()) {
            if (recents.isNotEmpty()) {
                item(key = "recent-title") {
                    SectionTitle("عمليات البحث الأخيرة") {
                        Text(
                            "مسح", style = Theme.t.label, color = c.textDim,
                            modifier = Modifier.clip(RoundedCornerShape(8.dp)).pressable(haptic = false) {
                                Recents.clear(context, recentKey)
                                recents = emptyList()
                            }.padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                }
                items(recents, key = { "recent:$it" }) { r ->
                    RecentRow(r, Modifier.padding(bottom = 2.dp), onFill = { q = r }) { q = r }
                }
                item(key = "recent-gap") { Spacer(Modifier.height(14.dp)) }
            }
            if (quick.isNotEmpty()) {
                item(key = "quick-title") { SectionTitle("إجراءات سريعة") }
                item(key = "quick") {
                    Grid(quick, columns = 2, spacing = 10) { (a, route), m ->
                        QuickTile(a.title, actionIcon(a.icon), actionColor(c, a.icon), m) {
                            keyboard?.hide()
                            nav.navigate(route)
                        }
                    }
                }
            }
            return@Screen
        }
        val err = error
        val list = results
        when {
            err != null && list == null -> item(key = "error") { ErrorState(err, { nonce++ }) }
            list == null -> items(3, key = { "sk$it" }) { Skeleton(Modifier.padding(bottom = 10.dp), height = 66.dp) }
            list.isEmpty() -> item(key = "empty") { EmptyState(Lucide.Search, "لا نتائج") }
            else -> {
                val groups = list.groupBy { it.type }.toList().sortedBy { (t, _) -> KindOrder.indexOf(t).let { if (it < 0) 99 else it } }
                groups.forEach { (type, rows) ->
                    item(key = "h:$type") {
                        SectionTitle(kindTitle(type), Modifier.padding(top = 2.dp)) { Tag(rows.size.toString(), kindColor(c, type)) }
                    }
                    items(rows, key = { "r:$type:${it.url}" }) { r ->
                        ResultRow(r, searched, Modifier.padding(bottom = 8.dp)) { open(r) }
                    }
                    item(key = "g:$type") { Spacer(Modifier.height(8.dp)) }
                }
            }
        }
    }
}

/** حقل البحث: كبير، يُركَّز عليه عند الفتح، ومؤشر أثناء البحث */
@Composable
private fun SearchField(value: String, onChange: (String) -> Unit, focus: FocusRequester, busy: Boolean, modifier: Modifier, onSubmit: () -> Unit) {
    val c = Theme.c
    var focused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(20.dp)
    Row(
        modifier
            .fillMaxWidth()
            .height(58.dp)
            .clip(shape)
            .background(c.surfaceHigh)
            .border(if (focused) 1.5.dp else 1.dp, if (focused) c.primary else c.stroke, shape)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Lucide.Search, null, tint = if (focused) c.primary else c.textFaint, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(12.dp))
        Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
            if (value.isEmpty()) Text("بحث", style = Theme.t.body, color = c.textFaint, maxLines = 1)
            @Suppress("DEPRECATION") // حقل بالقيمة؛ النقل إلى TextFieldState في HANDOFF (مطبّات معروفة)
            BasicTextField(
                value = value,
                onValueChange = onChange,
                singleLine = true,
                textStyle = Theme.t.body.copy(color = c.text, fontSize = Theme.t.body.fontSize * 1.08f, textDirection = TextDirection.Content),
                cursorBrush = SolidColor(c.primary),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search, autoCorrectEnabled = false),
                keyboardActions = KeyboardActions(onSearch = { onSubmit() }),
                modifier = Modifier.fillMaxWidth().focusRequester(focus).onFocusChanged { focused = it.isFocused },
            )
        }
        AnimatedVisibility(busy, enter = fadeIn(), exit = fadeOut()) {
            CircularProgressIndicator(Modifier.padding(start = 8.dp).size(18.dp), color = c.primary, strokeWidth = 2.dp)
        }
        if (value.isNotEmpty() && !busy) {
            Box(
                Modifier.padding(start = 6.dp).size(30.dp).clip(CircleShape).pressable(haptic = false) { onChange("") },
                contentAlignment = Alignment.Center,
            ) { Icon(Lucide.X, null, tint = c.textFaint, modifier = Modifier.size(17.dp)) }
        }
    }
}

@Composable
private fun RecentRow(text: String, modifier: Modifier, onFill: () -> Unit, onClick: () -> Unit) {
    val c = Theme.c
    Row(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .pressable(haptic = false, onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Lucide.History, null, tint = c.textFaint, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(12.dp))
        Text(text, style = Theme.t.body, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
        Box(Modifier.size(30.dp).clip(CircleShape).pressable(haptic = false, onClick = onFill), contentAlignment = Alignment.Center) {
            Icon(Lucide.ArrowUp, null, tint = c.textFaint, modifier = Modifier.size(16.dp))
        }
    }
}

@Composable
private fun QuickTile(label: String, icon: ImageVector, tint: Color, modifier: Modifier, onClick: () -> Unit) {
    val c = Theme.c
    Row(
        modifier
            .clip(TileShape)
            .background(c.surface)
            .border(1.dp, c.stroke, TileShape)
            .pressable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconOrb(icon, tint, size = 36.dp, iconSize = 17.dp)
        Spacer(Modifier.width(10.dp))
        Text(label, style = Theme.t.label, color = c.text, maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun ResultRow(item: SearchItem, term: String, modifier: Modifier, onClick: () -> Unit) {
    val c = Theme.c
    val tint = kindColor(c, item.type)
    Glass(modifier.fillMaxWidth(), onClick = onClick, shape = TileShape, padding = PaddingValues(horizontal = 14.dp, vertical = 12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconOrb(kindIcon(item.type), tint, size = 42.dp, iconSize = 20.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(highlight(item.title, term, tint), style = Theme.t.bodyStrong, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                val sub = item.sub
                if (!sub.isNullOrBlank()) {
                    Text(highlight(sub, term, tint), style = Theme.t.caption, color = c.textDim, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            Icon(Lucide.ChevronLeft, null, tint = c.textFaint, modifier = Modifier.size(18.dp))
        }
    }
}
