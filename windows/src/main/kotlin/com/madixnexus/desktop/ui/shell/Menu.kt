package com.madixnexus.desktop.ui.shell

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
import com.madixnexus.desktop.BuildConfig
import com.madixnexus.desktop.core.Fmt
import com.madixnexus.desktop.ui.LocalApp
import com.madixnexus.desktop.ui.components.EmptyState
import com.madixnexus.desktop.ui.components.SearchBox
import com.madixnexus.desktop.ui.components.pressable
import com.madixnexus.desktop.ui.icons.Lucide
import com.madixnexus.desktop.ui.screens.more.Module
import com.madixnexus.desktop.ui.screens.more.ModuleGroup
import com.madixnexus.desktop.ui.screens.more.modulesFor
import com.madixnexus.desktop.ui.theme.Theme
import kotlinx.coroutines.launch
import java.time.LocalDateTime

/** توحيد النص للبحث في القائمة كما في الموقع: بلا تشكيل ولا تطويل، وبتوحيد الألف والتاء المربوطة والياء والهمزات */
internal fun menuNorm(s: String): String = s.lowercase()
    .replace(Regex("[ً-ْـ]"), "")
    .replace(Regex("[أإآٱ]"), "ا")
    .replace('ة', 'ه').replace('ى', 'ي').replace('ؤ', 'و').replace('ئ', 'ي')
    .replace(Regex("\\s+"), " ").trim()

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
