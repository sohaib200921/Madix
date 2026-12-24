package com.madixnexus.android.ui.components

import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.madixnexus.android.core.net.Upload
import com.madixnexus.android.ui.icons.Lucide
import com.madixnexus.android.ui.theme.Theme
import kotlinx.coroutines.launch

/**
 * صورة تُرفع مع نموذج: معاينة المختارة أو الحالية على الخادم، واختيار أخرى من الهاتف، وإزالتها.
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
                .clip(shape)
                .background(c.surfaceHigh)
                .border(1.dp, if (error != null) c.danger else c.stroke, shape)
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
