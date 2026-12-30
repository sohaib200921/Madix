package com.madixnexus.desktop.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.madixnexus.desktop.compat.ActivityResultContracts
import com.madixnexus.desktop.compat.PickVisualMediaRequest
import com.madixnexus.desktop.compat.Uri
import com.madixnexus.desktop.compat.rememberLauncherForActivityResult
import com.madixnexus.desktop.core.net.Upload
import com.madixnexus.desktop.gfx.BitmapFactory
import com.madixnexus.desktop.ui.icons.Lucide
import com.madixnexus.desktop.ui.screens.cards.bytes
import com.madixnexus.desktop.ui.theme.Theme
import kotlinx.coroutines.launch

/**
 * صورة تُرفع مع نموذج: معاينة المختارة أو الحالية على الخادم، واختيار أخرى من الجهاز، وإزالتها.
 * [current] رابط الصورة الحالية، و[removed] أن المستخدم أزالها قبل الحفظ.
 */
@Composable
fun ImagePick(
    label: String,
    current: String?,
    picked: Upload?,
    removed: Boolean,
    onPick: (Uri) -> Unit,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier,
    height: Dp = 120.dp,
    fill: Boolean = false,
    busy: Boolean = false,
    note: String? = null,
    error: String? = null,
) {
    val c = Theme.c
    val shape = RoundedCornerShape(18.dp)
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri -> if (uri != null) onPick(uri) }
    val local = remember(picked) { picked?.let { runCatching { BitmapFactory.decodeByteArray(it.bytes, 0, it.bytes.size)?.asImageBitmap() }.getOrNull() } }
    val remote = current?.takeIf { !removed && picked == null && it.isNotBlank() }
    val scale = if (fill) ContentScale.Crop else ContentScale.Fit
    Column(modifier.fillMaxWidth()) {
        Text(label, style = Theme.t.label, color = c.textDim, modifier = Modifier.padding(start = 4.dp, bottom = 6.dp))
        Box(
            Modifier
                .fillMaxWidth()
                .height(height)
                .well(shape, if (error != null) c.danger else c.stroke)
                .pressable(enabled = !busy) { launcher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
            contentAlignment = Alignment.Center,
        ) {
            when {
                local != null -> Image(local, label, Modifier.fillMaxSize().padding(if (fill) 0.dp else 10.dp), contentScale = scale)
                remote != null -> AsyncImage(remote, label, Modifier.fillMaxSize().padding(if (fill) 0.dp else 10.dp), contentScale = scale)
                else -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Lucide.ImagePlus, null, tint = c.textFaint, modifier = Modifier.size(28.dp))
                    if (note != null) {
                        Spacer(Modifier.height(6.dp))
                        Text(note, style = Theme.t.caption, color = c.textFaint)
                    }
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ActionChip(
                if (local != null || remote != null) "تغيير" else "اختيار صورة", Lucide.ImagePlus,
                { launcher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }, enabled = !busy,
            )
            if (local != null || remote != null) ActionChip("إزالة", Lucide.Trash2, onRemove, tint = c.danger, enabled = !busy)
        }
        if (error != null) Text(error, style = Theme.t.caption, color = c.danger, modifier = Modifier.padding(start = 6.dp, top = 6.dp))
    }
}

/** اختيار صور من الجهاز ([limit] معاً). [onPicked] تستدعي done بعد قراءتها */
@Composable
fun rememberPhotoSource(limit: Int = 1, onPicked: (uris: List<Uri>, done: () -> Unit) -> Unit): () -> Unit {
    val picked by rememberUpdatedState(onPicked)
    val one = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri -> if (uri != null) picked(listOf(uri)) {} }
    val many = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris -> if (uris.isNotEmpty()) picked(uris) {} }
    return remember(limit) { { if (limit > 1) many.launch(arrayOf("image/*")) else one.launch(PickVisualMediaRequest()) } }
}

/** زر كبير لمصدر الصورة يسهل لمسه */
@Composable
fun PhotoTile(icon: ImageVector, label: String, modifier: Modifier = Modifier, busy: Boolean = false, enabled: Boolean = true, onClick: () -> Unit) {
    val c = Theme.c
    val shape = RoundedCornerShape(18.dp)
    Column(
        modifier.height(104.dp).glass(shape).clip(shape).pressable(enabled = enabled && !busy, onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
    ) {
        if (busy) CircularProgressIndicator(Modifier.size(24.dp), color = c.primary, strokeWidth = 2.dp)
        else IconOrb(icon, if (enabled) c.primary else c.textFaint, size = 44.dp)
        Spacer(Modifier.height(8.dp))
        Text(label, style = Theme.t.label, color = if (enabled) c.text else c.textFaint)
    }
}
