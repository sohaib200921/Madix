package com.madixnexus.desktop.ui

import com.madixnexus.desktop.ui.notify.Toast
import com.madixnexus.desktop.ui.notify.Toaster

/** ويندوز في الاختبارات: ما ظهر من إشعارات، الجديد بالوسم نفسه يحل محل القديم */
internal class FakeToaster(@Volatile var on: Boolean = true) : Toaster {
    private val all = LinkedHashMap<String, Toast>()
    val shown: List<Toast> @Synchronized get() = all.values.toList()

    override suspend fun allowed() = on

    @Synchronized
    private fun put(list: List<Toast>) = list.forEach { all[it.tag] = it }

    @Synchronized
    private fun drop(tags: List<String>?) {
        if (tags == null) all.clear() else tags.forEach { all.remove(it) }
    }

    override suspend fun show(list: List<Toast>) = put(list)
    override suspend fun remove(tags: List<String>) = drop(tags)
    override suspend fun clear() = drop(null)
}
