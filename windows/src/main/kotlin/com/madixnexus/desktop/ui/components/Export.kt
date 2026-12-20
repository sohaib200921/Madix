package com.madixnexus.desktop.ui.components

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.madixnexus.desktop.core.Share
import com.madixnexus.desktop.core.net.Download
import com.madixnexus.desktop.core.os.Context
import com.madixnexus.desktop.core.os.LocalContext
import com.madixnexus.desktop.data.Repo
import com.madixnexus.desktop.ui.LocalApp
import com.madixnexus.desktop.ui.friendly
import com.madixnexus.desktop.ui.icons.Lucide
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/** تنزيل ملف من الخادم (Excel أو CSV) ثم مشاركته */
class Exporter internal constructor(
    private val scope: CoroutineScope,
    private val context: Context,
    private val repo: Repo,
    private val notice: NoticeState,
) {
    var busy by mutableStateOf(false)
        private set

    fun export(path: String, query: Map<String, Any?>, csv: Boolean) = launch { repo.download(path, query + format(csv)) }

    /** تصدير بطلب POST: تحديد بأرقام كثيرة لا يتسع لها الرابط */
    fun exportPost(path: String, body: Map<String, Any?>, csv: Boolean) = launch { repo.download(path, body = body + format(csv)) }

    private fun format(csv: Boolean) = "format" to if (csv) "csv" else null

    private fun launch(download: suspend () -> Download) {
        if (busy) return
        busy = true
        scope.launch {
            try {
                val d = download()
                Share.file(context, d.name, d.bytes, d.mime)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                notice.error(e.friendly())
            } finally {
                busy = false
            }
        }
    }
}

@Composable
fun rememberExporter(): Exporter {
    val app = LocalApp.current
    val context = LocalContext.current
    val notice = LocalNotice.current
    val scope = rememberCoroutineScope()
    return remember(app, context, notice, scope) { Exporter(scope, context, app.repo, notice) }
}

/** اختيار صيغة الملف */
@Composable
fun ExportSheet(title: String, onDismiss: () -> Unit, onPick: (csv: Boolean) -> Unit) {
    Sheet(title, onDismiss) {
        Button("Excel", { onPick(false) }, Modifier.fillMaxWidth(), icon = Lucide.FileSpreadsheet)
        Spacer(Modifier.height(10.dp))
        Button("CSV", { onPick(true) }, Modifier.fillMaxWidth(), icon = Lucide.FileText, tone = Tone.Neutral)
    }
}
