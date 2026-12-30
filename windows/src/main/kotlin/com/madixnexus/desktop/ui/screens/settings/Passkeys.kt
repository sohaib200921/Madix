package com.madixnexus.desktop.ui.screens.settings

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import com.madixnexus.desktop.core.os.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.madixnexus.desktop.core.Fmt
import com.madixnexus.desktop.data.PasskeyItem
import com.madixnexus.desktop.ui.LocalApp
import com.madixnexus.desktop.ui.components.LocalNotice
import com.madixnexus.desktop.ui.components.Banner
import com.madixnexus.desktop.ui.components.Button
import com.madixnexus.desktop.ui.components.Confirm
import com.madixnexus.desktop.ui.components.Glass
import com.madixnexus.desktop.ui.components.ListRow
import com.madixnexus.desktop.ui.components.MiniAction
import com.madixnexus.desktop.ui.components.Screen
import com.madixnexus.desktop.ui.components.SectionTitle
import com.madixnexus.desktop.ui.components.Tag
import com.madixnexus.desktop.ui.components.Tone
import com.madixnexus.desktop.ui.components.findActivity
import com.madixnexus.desktop.ui.components.loaded
import com.madixnexus.desktop.ui.friendly
import com.madixnexus.desktop.ui.icons.Lucide
import com.madixnexus.desktop.ui.rememberLoader
import com.madixnexus.desktop.ui.components.rememberRunner
import com.madixnexus.desktop.ui.theme.Theme
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

/** الدخول ببصمة صاحب الحساب على أي هاتف له، بلا اسم مستخدم ولا كلمة مرور */
@Composable
fun PasskeysScreen() {
    val app = LocalApp.current
    val context = LocalContext.current
    val notice = LocalNotice.current
    val scope = rememberCoroutineScope()
    val run = rememberRunner()
    val c = Theme.c
    val (state, loader) = rememberLoader("passkeys") { app.repo.account().passkeys.orEmpty() }
    val load by state
    val supported = app.auth.keys.supported
    var asking by remember { mutableStateOf(false) }
    var delete by remember { mutableStateOf<PasskeyItem?>(null) }

    Screen("الدخول بدون كلمة مرور", refreshing = load.refreshing, onRefresh = { loader.refresh() }) {
        loaded(load, { loader.refresh() }, skeleton = 1, skeletonHeight = 320.dp) { keys ->
            val on = keys.isNotEmpty()
            item(key = "state") {
                Glass(Modifier.fillMaxWidth(), padding = PaddingValues(horizontal = 20.dp, vertical = 26.dp)) {
                    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                        Seal(on)
                        Spacer(Modifier.height(20.dp))
                        Text("بصمتك تفتح حسابك على أي هاتف لك", style = Theme.t.heading, color = c.text, textAlign = TextAlign.Center)
                        Spacer(Modifier.height(12.dp))
                        Tag(if (on) "مفعّل" else "غير مفعّل", if (on) c.success else c.textDim, icon = if (on) Lucide.Check else null)
                        if (supported) {
                            Spacer(Modifier.height(22.dp))
                            Button(
                                if (on) "إضافة مفتاح آخر" else "تفعيل", { asking = true }, Modifier.fillMaxWidth(),
                                icon = if (on) Lucide.Plus else Lucide.Fingerprint, tone = if (on) Tone.Neutral else Tone.Brand,
                            )
                        }
                    }
                }
            }
            if (!supported) item(key = "old") { Banner(Lucide.Smartphone, "يحتاج هاتفاً بنظام أندرويد 9 أو أحدث.", c.warning) }
            if (on) item(key = "title") { SectionTitle("مفاتيح المرور") }
            keys.forEach { k ->
                item(key = "k${k.id}") {
                    ListRow(
                        k.name.ifBlank { "هاتف" }, icon = Lucide.KeyRound, tint = c.success,
                        subtitle = k.lastUsedAt?.let { "آخر استخدام ${Fmt.ago(it)}" } ?: "أُضيف ${Fmt.date(k.createdAt)}",
                        meta = { if (k.synced) Tag("ينتقل مع حسابك", c.info, icon = Lucide.CloudCheck) },
                        trailing = { MiniAction(Lucide.Trash2, "حذف", c.danger) { delete = k } },
                    )
                }
            }
        }
    }

    if (asking) PasswordSheet("الدخول بدون كلمة مرور", { asking = false }) { pass, done ->
        val activity = context.findActivity() ?: return@PasswordSheet done("تعذّر فتح نافذة الهاتف.")
        scope.launch {
            try {
                if (app.auth.passkeyCreate(activity, pass)) {
                    asking = false
                    notice.show("تم. ادخل ببصمتك على أي هاتف لك.")
                    loader.refresh(silent = true)
                } else done("")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                done(e.friendly())
            }
        }
    }
    delete?.let { k ->
        Confirm("حذف مفتاح المرور؟", message = Fmt.iso(k.name), confirm = "حذف", danger = true, onDismiss = { delete = null }) {
            delete = null
            run.run(success = "تم حذف مفتاح المرور.", onDone = { loader.refresh(silent = true) }) { app.auth.passkeyDelete(k.id) }
        }
    }
}

/** البصمة في وسط حلقاتها، تضيء حين يُفعّل الدخول بها */
@Composable
private fun Seal(on: Boolean) {
    val c = Theme.c
    val tint = if (on) c.success else c.primary
    Box(Modifier.size(148.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            drawCircle(Brush.radialGradient(listOf(tint.copy(alpha = 0.22f), Color.Transparent)))
            listOf(0.98f to 0.16f, 0.80f to 0.30f).forEach { (r, a) -> drawCircle(tint.copy(alpha = a), radius = size.minDimension / 2 * r - 1.dp.toPx(), style = Stroke(1.5.dp.toPx())) }
        }
        Box(Modifier.size(86.dp).background(tint, CircleShape), contentAlignment = Alignment.Center) {
            Icon(Lucide.Fingerprint, null, tint = c.surface, modifier = Modifier.size(44.dp))
        }
    }
}
