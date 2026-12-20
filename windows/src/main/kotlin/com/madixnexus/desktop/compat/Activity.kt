package com.madixnexus.desktop.compat

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import com.madixnexus.desktop.core.os.Dialogs
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.awt.FileDialog
import java.io.File
import javax.swing.JFileChooser
import javax.swing.SwingUtilities

/** الملف المختار من القرص (يقابل Uri في الأندرويد) */
typealias Uri = File

/** عقد اختيار: نافذة ويندوز الأصلية تأخذ [I] وترجع [O] */
interface PickContract<I, O> {
    fun pick(input: I): O
}

/** أنواع الملفات بامتداداتها: يقابل أنواع MIME التي تطلبها الشاشات */
private val MimeExt = mapOf(
    "image/jpeg" to listOf("jpg", "jpeg"), "image/png" to listOf("png"), "image/webp" to listOf("webp"),
    "image/gif" to listOf("gif"), "image/bmp" to listOf("bmp"),
    "application/pdf" to listOf("pdf"),
    "text/csv" to listOf("csv"), "text/comma-separated-values" to listOf("csv"), "text/tab-separated-values" to listOf("tsv"),
    "text/plain" to listOf("txt", "csv", "tsv"),
    "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet" to listOf("xlsx"),
    "application/vnd.ms-excel" to listOf("xls", "csv"),
    "application/gzip" to listOf("gz"), "application/x-gzip" to listOf("gz"), "application/sql" to listOf("sql"),
    "text/html" to listOf("html", "htm"), "text/css" to listOf("css"), "application/javascript" to listOf("js"),
)
private val Images = listOf("png", "jpg", "jpeg", "webp", "gif", "bmp")

private fun extensions(types: Array<String>): List<String> {
    if (types.isEmpty() || types.any { it == "*/*" }) return emptyList()
    return types.flatMap { t -> if (t == "image/*") Images else MimeExt[t].orEmpty() }.distinct()
}

object ActivityResultContracts {
    class OpenDocument : PickContract<Array<String>, Uri?> {
        override fun pick(input: Array<String>): Uri? = Dialogs.open("اختيار ملف", extensions(input))
    }

    class GetContent : PickContract<String, Uri?> {
        override fun pick(input: String): Uri? = Dialogs.open("اختيار ملف", extensions(arrayOf(input)))
    }

    class OpenMultipleDocuments : PickContract<Array<String>, List<Uri>> {
        override fun pick(input: Array<String>): List<Uri> = onEdt {
            val d = FileDialog(Dialogs.frame, "اختيار ملفات", FileDialog.LOAD)
            d.isMultipleMode = true
            val ext = extensions(input)
            if (ext.isNotEmpty()) d.setFilenameFilter { _, name -> ext.any { name.endsWith(".$it", true) } }
            d.isVisible = true
            d.files.orEmpty().filter { it.isFile }
        }
    }

    /** اختيار مجلد: نافذة المجلدات في ويندوز (JFileChooser بمظهر النظام) */
    class OpenDocumentTree : PickContract<Uri?, Uri?> {
        override fun pick(input: Uri?): Uri? = onEdt {
            val ch = JFileChooser(input)
            ch.fileSelectionMode = JFileChooser.DIRECTORIES_ONLY
            ch.dialogTitle = "اختيار مجلد"
            if (ch.showOpenDialog(Dialogs.frame) == JFileChooser.APPROVE_OPTION) ch.selectedFile?.takeIf { it.isDirectory } else null
        }
    }

    class PickVisualMedia : PickContract<PickVisualMediaRequest, Uri?> {
        override fun pick(input: PickVisualMediaRequest): Uri? = Dialogs.open("اختيار صورة", Images)

        object ImageOnly
    }
}

class PickVisualMediaRequest(@Suppress("UNUSED_PARAMETER") type: Any = ActivityResultContracts.PickVisualMedia.ImageOnly)

private fun <T> onEdt(block: () -> T): T {
    if (SwingUtilities.isEventDispatchThread()) return block()
    var out: Result<T>? = null
    SwingUtilities.invokeAndWait { out = runCatching(block) }
    return out!!.getOrThrow()
}

class PickLauncher<I, O>(private val contract: PickContract<I, O>, private val scope: CoroutineScope, private val onResult: () -> (O) -> Unit) {
    fun launch(input: I) {
        scope.launch {
            val r = withContext(Dispatchers.IO) { contract.pick(input) }
            onResult()(r)
        }
    }
}

@Composable
fun <I, O> rememberLauncherForActivityResult(contract: PickContract<I, O>, onResult: (O) -> Unit): PickLauncher<I, O> {
    val scope = rememberCoroutineScope()
    val latest = rememberUpdatedState(onResult)
    return remember(contract::class) { PickLauncher(contract, scope) { latest.value } }
}
