package com.madixnexus.desktop

import com.madixnexus.desktop.core.os.Context
import java.nio.file.Files

/** مجلد تطبيق مؤقت واحد للاختبارات كلها (بدل سياق تطبيق الأندرويد) */
object TestContext {
    val app: Context by lazy { Context(Files.createTempDirectory("madix-test").toFile().apply { deleteOnExit() }) }
}
