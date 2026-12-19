package com.madixnexus.desktop.compat

/** ذاكرة مؤقتة بحد للحجم، الأقدم استعمالاً يخرج أولاً (بديل android.util.LruCache) */
open class LruCache<K : Any, V : Any>(private var max: Int) {
    private val map = LinkedHashMap<K, V>(0, 0.75f, true)
    private var size = 0

    protected open fun sizeOf(key: K, value: V): Int = 1

    @Synchronized
    fun get(key: K): V? = map[key]

    @Synchronized
    fun put(key: K, value: V): V? {
        val old = map.put(key, value)
        size += sizeOf(key, value)
        if (old != null) size -= sizeOf(key, old)
        trimToSize(max)
        return old
    }

    @Synchronized
    fun remove(key: K): V? = map.remove(key)?.also { size -= sizeOf(key, it) }

    @Synchronized
    fun trimToSize(target: Int) {
        val it = map.entries.iterator()
        while (size > target && it.hasNext()) {
            val e = it.next()
            size -= sizeOf(e.key, e.value)
            it.remove()
        }
    }

    @Synchronized
    fun evictAll() { map.clear(); size = 0 }

    fun maxSize(): Int = max
    @Synchronized fun size(): Int = size
}
