package com.madixnexus.android.ui.screens.network

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.madixnexus.android.core.Fmt
import com.madixnexus.android.data.IdName
import com.madixnexus.android.data.SessionRow
import com.madixnexus.android.data.SessionsPage
import com.madixnexus.android.ui.LocalApp
import com.madixnexus.android.ui.PageResult
import com.madixnexus.android.ui.components.Confirm
import com.madixnexus.android.ui.components.FilterChips
import com.madixnexus.android.ui.components.LocalNav
import com.madixnexus.android.ui.components.Picker
import com.madixnexus.android.ui.components.Screen
import com.madixnexus.android.ui.components.SearchBox
import com.madixnexus.android.ui.components.paged
import com.madixnexus.android.ui.components.rememberRunner
import com.madixnexus.android.ui.icons.Lucide
import com.madixnexus.android.ui.l
import com.madixnexus.android.ui.rememberPager
import com.madixnexus.android.ui.s

/** المتصلون الآن: بحث، فلترة حسب الخدمة والجهاز، وقطع الاتصال */
@Composable
fun SessionsScreen(router: Long?) {
    val app = LocalApp.current
    val nav = LocalNav.current
    val s by app.session.state.collectAsState()
    val run = rememberRunner()
    val pager = rememberPager("sessions:$router", mapOf("router" to router)) { page, f ->
        val r = app.repo.sessions(page, f.s("q"), f.s("service"), f.l("router"))
        PageResult(r.items, r.hasMore, r.total, r)
    }
    val st by pager.state.collectAsState()
    val f by pager.filters.collectAsState()
    val extra = st.extra as? SessionsPage
    var disconnect by remember { mutableStateOf<SessionRow?>(null) }
    val canDisconnect = s.can("sessions.disconnect")

    Screen(
        "المتصلون", subtitle = extra?.let { "${it.total} جلسة · ${it.hotspot} هوتسبوت · ${it.ppp} PPPoE" },
        refreshing = st.refreshing, onRefresh = { pager.refresh() },
    ) {
        item(key = "filters") {
            Column {
                SearchBox(f.s("q"), { pager.filter("q", it, debounce = true) })
                Spacer(Modifier.height(10.dp))
                FilterChips(
                    listOf("" to "الكل", "hotspot" to "هوتسبوت", "ppp" to "PPPoE"), f.s("service"), { pager.filter("service", it) },
                    counts = extra?.let { mapOf("hotspot" to it.hotspot, "ppp" to it.ppp) } ?: emptyMap(),
                )
                val routers = extra?.routers.orEmpty()
                if (routers.size > 1) {
                    Spacer(Modifier.height(10.dp))
                    Picker(
                        "جهاز MikroTik", routers, routers.firstOrNull { it.id == f.l("router") }, IdName::name, { pager.filter("router", it.id) },
                        icon = Lucide.Router, allowNone = "كل الأجهزة", onNone = { pager.filter("router", null) },
                    )
                }
            }
        }
        paged(st, pager::more, pager::retry, Lucide.Users, "لا يوجد متصلون", key = { it.id }) { row ->
            SessionCard(row, onOpen = sessionTarget(row)?.let { t -> { nav.navigate(t) } }, onDisconnect = if (canDisconnect) ({ disconnect = row }) else null)
        }
    }

    disconnect?.let { row ->
        Confirm("قطع اتصال ${Fmt.ltr(row.username)}؟", confirm = "قطع", danger = true, icon = Lucide.Unplug, onDismiss = { disconnect = null }) {
            disconnect = null
            run.run(onDone = { pager.patch { list -> list.filterNot { it.id == row.id } } }) { app.repo.disconnect(row.id) }
        }
    }
}

/** سجل الجلسات المنتهية */
@Composable
fun HistoryScreen(q: String?) {
    val app = LocalApp.current
    val nav = LocalNav.current
    val pager = rememberPager("history:$q", mapOf("q" to (q ?: ""))) { page, f ->
        val r = app.repo.history(page, f.s("q"), f.s("service"), f.l("router"))
        PageResult(r.items, r.hasMore, r.total, r.routers)
    }
    val st by pager.state.collectAsState()
    val f by pager.filters.collectAsState()
    @Suppress("UNCHECKED_CAST") val routers = (st.extra as? List<IdName>).orEmpty()

    Screen("سجل الجلسات", subtitle = if (st.total > 0) "${st.total} جلسة" else null, refreshing = st.refreshing, onRefresh = { pager.refresh() }) {
        item(key = "filters") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SearchBox(f.s("q"), { pager.filter("q", it, debounce = true) })
                Row { FilterChips(listOf("" to "الكل", "hotspot" to "هوتسبوت", "ppp" to "PPPoE"), f.s("service"), { pager.filter("service", it) }) }
                if (routers.size > 1) {
                    Picker(
                        "جهاز MikroTik", routers, routers.firstOrNull { it.id == f.l("router") }, IdName::name, { pager.filter("router", it.id) },
                        icon = Lucide.Router, allowNone = "كل الأجهزة", onNone = { pager.filter("router", null) },
                    )
                }
            }
        }
        paged(st, pager::more, pager::retry, Lucide.History, "لا توجد جلسات", key = { it.id }) { row ->
            SessionCard(row, onOpen = sessionTarget(row)?.let { t -> { nav.navigate(t) } }, onDisconnect = null, history = true)
        }
    }
}
