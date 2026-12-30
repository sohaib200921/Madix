package com.madixnexus.desktop.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import com.madixnexus.desktop.compat.LruCache
import com.madixnexus.desktop.core.Picked
import com.madixnexus.desktop.core.Share
import com.madixnexus.desktop.core.os.LocalContext
import com.madixnexus.desktop.ui.icons.Lucide
import com.madixnexus.desktop.ui.theme.Theme
import kotlin.math.pow
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** صورة من بايتاتها، تُفك خارج خيط الواجهة بالحجم اللازم للعرض فقط ([edge] لأطول ضلع) */
@Composable
fun rememberPhoto(bytes: ByteArray?, edge: Int): ImageBitmap? {
    val image by produceState<ImageBitmap?>(null, bytes, edge) {
        value = bytes?.let { b -> withContext(Dispatchers.Default) { Picked.preview(b, edge)?.asImageBitmap() } }
    }
    return image
}

/** صور الصفحة المجلوبة من الخادم: تبقى ما دامت الصفحة مفتوحة فلا تُجلب مع كل تمرير */
class PhotoShelf : ViewModel() {
    val bytes = object : LruCache<String, ByteArray>(12 * 1024 * 1024) {
        override fun sizeOf(key: String, value: ByteArray): Int = value.size
    }
}

/**
 * صورة مصغّرة تُجلب من الخادم برمز الدخول (لا رابط عام لها)، ولمسها يفتحها كاملة.
 * عند التعذّر يعيد اللمس المحاولة.
 */
@Composable
fun RemotePhoto(key: String, name: String, modifier: Modifier = Modifier, load: suspend () -> ByteArray) {
    val c = Theme.c
    val shelf: PhotoShelf = viewModel(key = "photos") { PhotoShelf() }
    val shape = RoundedCornerShape(16.dp)
    var bytes by remember(key) { mutableStateOf(shelf.bytes.get(key)) }
    var failed by remember(key) { mutableStateOf(false) }
    var attempt by remember(key) { mutableIntStateOf(0) }
    var open by rememberSaveable(key) { mutableStateOf(false) }
    LaunchedEffect(key, attempt) {
        if (bytes != null) return@LaunchedEffect
        failed = false
        try {
            bytes = load().also { shelf.bytes.put(key, it) }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            failed = true
        }
    }
    val image = rememberPhoto(bytes, 720)
    Box(
        modifier.well(shape)
            .pressable(enabled = image != null || failed) { if (failed) attempt++ else open = true },
        contentAlignment = Alignment.Center,
    ) {
        when {
            image != null -> Image(image, name, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            failed -> Icon(Lucide.ImageOff, "إعادة المحاولة", tint = c.textFaint, modifier = Modifier.size(28.dp))
            else -> CircularProgressIndicator(Modifier.size(22.dp), color = c.primary, strokeWidth = 2.dp)
        }
    }
    bytes?.takeIf { open }?.let { PhotoView(it, name) { open = false } }
}

/** صورة بملء الشاشة: تكبير بإصبعين أو بلمستين، وسحب وهي مكبّرة، ومشاركة */
@Composable
fun PhotoView(bytes: ByteArray, name: String, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val image = rememberPhoto(bytes, 2048)
    Dialog(onDismiss, ClearDialog) {
        var scale by remember { mutableFloatStateOf(1f) }
        var offset by remember { mutableStateOf(Offset.Zero) }
        var size by remember { mutableStateOf(IntSize.Zero) }
        // حافة الصورة لا تبتعد عن حافة الشاشة
        fun bound(o: Offset, s: Float): Offset {
            val x = size.width * (s - 1f) / 2f
            val y = size.height * (s - 1f) / 2f
            return Offset(o.x.coerceIn(-x, x), o.y.coerceIn(-y, y))
        }
        Box(
            Modifier
                .fillMaxSize()
                .background(Color(0xF505070D))
                .onSizeChanged { size = it }
                .pointerInput(Unit) {
                    detectTapGestures(
                        onDoubleTap = { p ->
                            if (scale > 1f) {
                                scale = 1f
                                offset = Offset.Zero
                            } else {
                                scale = 2.6f
                                offset = bound(Offset(size.width / 2f - p.x, size.height / 2f - p.y) * 1.6f, 2.6f)
                            }
                        },
                    )
                }
                // عجلة الماوس تكبّر حول المؤشر
                .pointerInput(Unit) {
                    awaitPointerEventScope {
                        while (true) {
                            val e = awaitPointerEvent()
                            val change = e.changes.firstOrNull()?.takeIf { e.type == PointerEventType.Scroll && it.scrollDelta.y != 0f } ?: continue
                            val next = (scale * 1.18f.pow(-change.scrollDelta.y.coerceIn(-3f, 3f))).coerceIn(1f, 6f)
                            val from = change.position - Offset(size.width / 2f, size.height / 2f)
                            offset = bound(from - (from - offset) * (next / scale), next)
                            scale = next
                            change.consume()
                        }
                    }
                }
                .pointerInput(Unit) {
                    detectTransformGestures { _, pan, zoom, _ ->
                        scale = (scale * zoom).coerceIn(1f, 6f)
                        offset = bound(offset + pan, scale)
                    }
                },
            contentAlignment = Alignment.Center,
        ) {
            if (image != null) {
                Image(
                    image, name, contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize().graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                        translationX = offset.x
                        translationY = offset.y
                    },
                )
            } else {
                CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp)
            }
            Row(Modifier.align(Alignment.TopCenter).fillMaxWidth().statusBarsPadding().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                Overlay(Lucide.X, "إغلاق", onDismiss)
                Overlay(Lucide.Share2, "مشاركة") { Share.file(context, name, bytes, "image/jpeg") }
            }
        }
    }
}

/** زر دائري فوق صورة: خلفيته داكنة شفافة في الوضعين */
@Composable
internal fun Overlay(icon: ImageVector, label: String, onClick: () -> Unit) {
    Box(
        Modifier.size(44.dp).clip(CircleShape).background(Color(0x99101828)).border(1.dp, Color.White.copy(alpha = 0.22f), CircleShape).pressable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Icon(icon, label, tint = Color.White, modifier = Modifier.size(20.dp)) }
}
