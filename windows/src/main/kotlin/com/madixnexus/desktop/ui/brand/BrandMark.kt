package com.madixnexus.desktop.ui.brand

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.loadSvgPainter
import com.madixnexus.desktop.core.os.MadixRes

/** شعار Madix Nexus المتجهي (نفس رسم الأندرويد) */
@Composable
fun brandMark(): Painter {
    val density = LocalDensity.current
    return remember(density) { loadSvgPainter(MadixRes.bytes("/img/brand_mark.svg").inputStream(), density) }
}
