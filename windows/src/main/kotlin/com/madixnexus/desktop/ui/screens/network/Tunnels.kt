package com.madixnexus.desktop.ui.screens.network

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import com.madixnexus.desktop.core.AppJson
import com.madixnexus.desktop.core.Fmt
import com.madixnexus.desktop.core.Share
import com.madixnexus.desktop.core.os.LocalContext
import com.madixnexus.desktop.data.TunnelRow
import com.madixnexus.desktop.data.TunnelScript
import com.madixnexus.desktop.ui.Every
import com.madixnexus.desktop.ui.LocalApp
import com.madixnexus.desktop.ui.RefreshOnReturn
import com.madixnexus.desktop.ui.components.ActionChip
import com.madixnexus.desktop.ui.components.Banner
import com.madixnexus.desktop.ui.components.Button
import com.madixnexus.desktop.ui.components.Confirm
import com.madixnexus.desktop.ui.components.EmptyState
import com.madixnexus.desktop.ui.components.Field
import com.madixnexus.desktop.ui.components.Figures
import com.madixnexus.desktop.ui.components.LocalNav
import com.madixnexus.desktop.ui.components.MiniAction
import com.madixnexus.desktop.ui.components.RoundIcon
import com.madixnexus.desktop.ui.components.Screen
import com.madixnexus.desktop.ui.components.Sheet
import com.madixnexus.desktop.ui.components.Tag
import com.madixnexus.desktop.ui.components.Tone
import com.madixnexus.desktop.ui.components.loaded
import com.madixnexus.desktop.ui.components.pressable
import com.madixnexus.desktop.ui.components.rememberCopy
import com.madixnexus.desktop.ui.components.rememberRunner
import com.madixnexus.desktop.ui.friendly
import com.madixnexus.desktop.ui.icons.Lucide
import com.madixnexus.desktop.ui.nav.RouterFormR
import com.madixnexus.desktop.ui.nav.RouterR
import com.madixnexus.desktop.ui.rememberLoader
import com.madixnexus.desktop.ui.screens.cards.bytes
import com.madixnexus.desktop.ui.theme.Theme
import kotlinx.serialization.serializer

// ---------------------------------------------------------------------
// الأنفاق الآمنة: ربط أجهزة MikroTik بلا عنوان IP عام
// ---------------------------------------------------------------------

@Composable
fun TunnelsScreen() {
    val app = LocalApp.current
    val nav = LocalNav.current
    val c = Theme.c
    val run = rememberRunner()
    val (state, loader) = rememberLoader("tunnels") { app.repo.tunnels() }
    val load by state
    var create by remember { mutableStateOf(false) }
    var open by remember { mutableStateOf<Pair<TunnelRow?, TunnelScript?>?>(null) }
    var remove by remember { mutableStateOf<TunnelRow?>(null) }
    Every(15_000) { loader.tick() }
    RefreshOnReturn { loader.refresh(silent = true) }

    Screen(
        "الأنفاق الآمنة", refreshing = load.refreshing, onRefresh = { loader.refresh() },
        actions = { if (load.data?.available == true) RoundIcon(Lucide.Plus, { create = true }, tint = c.primary, label = "إضافة") },
    ) {
        loaded(load, { loader.refresh() }, skeletonHeight = 100.dp) { d ->
            if (!d.available) {
                item(key = "na") { EmptyState(Lucide.Waypoints, "الأنفاق الآمنة غير متاحة على هذا الخادم") }
                return@loaded
            }
            val list = d.items.distinctBy { it.id }
            val on = list.count { it.connected }
            item(key = "figures") {
                Figures(
                    Triple(Fmt.int(list.size), "الأنفاق", c.primary),
                    Triple(Fmt.int(on), "متصل", c.success),
                    Triple(Fmt.int(list.size - on), "غير متصل", if (list.size > on) c.danger else c.textFaint),
                )
            }
            if (list.isEmpty()) item(key = "empty") { EmptyState(Lucide.Waypoints, "لا توجد أنفاق") }
            list.forEach { t ->
                item(key = "t${t.id}") {
                    TunnelCard(
                        t,
                        onOpen = { open = t to null },
                        onRemove = { remove = t },
                        onRouter = { t.routerId?.let { nav.navigate(RouterR(it)) } ?: nav.navigate(RouterFormR(host = t.address, name = t.name)) },
                    )
                }
            }
        }
    }

    if (create) {
        var name by remember { mutableStateOf("") }
        Sheet("نفق جديد", { create = false }) {
            Field(name, { name = it.take(100) }, "اسم جهاز MikroTik", icon = Lucide.Router, error = run.err("name"))
            Spacer(Modifier.height(16.dp))
            Button("إنشاء", {
                run.run("create", success = "تم إنشاء النفق.", onDone = { r ->
                    create = false
                    loader.refresh(silent = true)
                    val ts = runCatching { AppJson.decodeFromJsonElement(TunnelScript.serializer(), r.raw) }.getOrNull()
                    if (ts != null && ts.script.isNotBlank()) open = null to ts
                }) { app.repo.tunnelCreate(name.trim()) }
            }, Modifier.fillMaxWidth(), icon = Lucide.Waypoints, loading = run.isBusy("create"), enabled = name.isNotBlank())
        }
    }
    open?.let { (row, initial) ->
        val tid = row?.id ?: initial?.id ?: 0L
        TunnelScriptSheet(tid, row, initial, onDismiss = { open = null })
    }
    remove?.let { t ->
        Confirm("حذف النفق ${Fmt.iso(t.name)}؟", confirm = "حذف", danger = true, icon = Lucide.Trash2, onDismiss = { remove = null }) {
            remove = null
            run.run("remove", onDone = { loader.patch { d -> d.copy(items = d.items.filterNot { it.id == t.id }) } }) { app.repo.tunnelDelete(t.id) }
        }
    }
}

@Composable
private fun TunnelCard(t: TunnelRow, onOpen: () -> Unit, onRemove: () -> Unit, onRouter: () -> Unit) {
    val c = Theme.c
    val (text, color) = when {
        t.connected -> "متصل" to c.success
        t.handshake != null -> "انقطع ${Fmt.ago(t.handshake)}" to c.warning
        else -> "لم يتصل بعد" to c.textDim
    }
    LiveRow(
        t.name, Lucide.Waypoints, color, mono = false,
        subtitle = t.address,
        onClick = onOpen,
        actions = {
            MiniAction(Lucide.SquareTerminal, "أوامر جهاز MikroTik", c.primary, onClick = onOpen)
            MiniAction(Lucide.Trash2, "حذف", c.danger, onClick = onRemove)
        },
        tags = {
            Tag(text, color)
            if (t.rx > 0 || t.tx > 0) {
                Tag(Fmt.bytes(t.rx), c.accent, icon = Lucide.ArrowDown)
                Tag(Fmt.bytes(t.tx), c.violet, icon = Lucide.ArrowUp)
            }
            if (t.router != null) Tag(t.router, c.info, Modifier.clip(RoundedCornerShape(8.dp)).pressable(onClick = onRouter), icon = Lucide.Router)
            else ActionChip("إضافة جهاز MikroTik", Lucide.Plus, onRouter)
        },
    )
}

/** أوامر النفق لجهاز MikroTik: نسخ، ملف .rsc، ومفاتيح جديدة */
@Composable
private fun TunnelScriptSheet(id: Long, row: TunnelRow?, initial: TunnelScript?, onDismiss: () -> Unit) {
    val app = LocalApp.current
    val nav = LocalNav.current
    val c = Theme.c
    val run = rememberRunner()
    val copy = rememberCopy()
    val context = LocalContext.current
    var script by remember { mutableStateOf(initial) }
    var error by remember { mutableStateOf<String?>(null) }
    var regen by remember { mutableStateOf(false) }
    var reload by remember { mutableIntStateOf(0) }

    // يُعاد التحميل بعد انتهاء أي إجراء جارٍ (مفاتيح جديدة) حتى لا يُرفض الطلب لانشغال المنفّذ
    LaunchedEffect(id, reload) {
        if (script != null && reload == 0) return@LaunchedEffect
        error = null
        run.fetch("load", onError = { error = it.friendly() }, block = { app.repo.tunnelScript(id) }) { script = it }
    }

    val s = script
    Sheet(Fmt.iso(s?.name ?: row?.name ?: "النفق"), onDismiss) {
        when {
            s == null && error != null -> Banner(Lucide.CircleX, error.orEmpty(), c.danger)
            s == null -> Row(Modifier.fillMaxWidth().padding(vertical = 30.dp), horizontalArrangement = Arrangement.Center) {
                CircularProgressIndicator(Modifier.size(22.dp), color = c.primary, strokeWidth = 2.dp)
            }
            else -> {
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(c.surfaceHigh).pressable { copy(s.address) }
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("أوامر RouterOS 7 · Terminal", style = Theme.t.caption, color = c.textDim)
                        Text(s.address, style = Theme.t.mono.copy(textDirection = TextDirection.Ltr), color = c.text)
                    }
                    MiniAction(Lucide.Copy, "نسخ", c.primary) { copy(s.address) }
                }
                Spacer(Modifier.height(12.dp))
                CodeBox(s.script, maxHeight = 300)
                Spacer(Modifier.height(12.dp))
                Button("نسخ الأوامر", { copy(s.script) }, Modifier.fillMaxWidth(), icon = Lucide.Copy)
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        "ملف .rsc", { Share.file(context, "madix-tunnel-${s.address.replace('.', '-')}.rsc", s.script.toByteArray(), "text/plain") },
                        Modifier.weight(1f), icon = Lucide.FileDown, tone = Tone.Neutral, height = 46.dp,
                    )
                    Button(
                        "مفاتيح جديدة", { regen = true }, Modifier.weight(1f), icon = Lucide.KeyRound, tone = Tone.Neutral, height = 46.dp,
                        loading = run.isBusy("regen"), enabled = run.busy == null,
                    )
                }
                if (row != null && row.routerId == null) {
                    Spacer(Modifier.height(10.dp))
                    Button(
                        "إضافة جهاز MikroTik", { onDismiss(); nav.navigate(RouterFormR(host = s.address, name = s.name)) },
                        Modifier.fillMaxWidth(), icon = Lucide.Plus, tone = Tone.Neutral, height = 46.dp,
                    )
                }
            }
        }
    }
    if (regen) {
        Confirm("إنشاء مفاتيح جديدة للنفق؟", confirm = "إنشاء", icon = Lucide.KeyRound, onDismiss = { regen = false }) {
            regen = false
            run.run("regen", onDone = { reload++ }) { app.repo.tunnelRegenerate(id) }
        }
    }
}
