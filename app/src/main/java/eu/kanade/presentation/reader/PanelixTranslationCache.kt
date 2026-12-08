package eu.kanade.presentation.reader

/** Main-thread, page-dialog-scoped LRU; retains no bitmaps or files. */
internal class PanelixTranslationCache<T>(
    private val maxEntries: Int = 3,
    private val maxWeight: Long = 120_000L,
    private val allowCaching: () -> Boolean = { true },
    private val weigh: (T) -> Long,
) {
    init {
        require(maxEntries > 0 && maxWeight > 0)
    }

    private data class Entry<T>(val value: T, val weight: Long)
    private val entries = LinkedHashMap<Pair<String, String>, Entry<T>>(16, 0.75f, true)
    private var totalWeight = 0L

    fun get(source: String, target: String): T? {
        if (!allowCaching()) {
            clear()
            return null
        }
        return entries[source to target]?.value
    }

    fun put(source: String, target: String, value: T) {
        if (!allowCaching()) {
            clear()
            return
        }
        val weight = weigh(value)
        require(weight > 0)
        val key = source to target
        entries.remove(key)?.let { totalWeight -= it.weight }
        if (weight > maxWeight) return
        while (entries.size >= maxEntries || totalWeight > maxWeight - weight) {
            val iterator = entries.entries.iterator()
            val oldest = iterator.next()
            totalWeight -= oldest.value.weight
            iterator.remove()
        }
        entries[key] = Entry(value, weight)
        totalWeight += weight
    }

    fun clear() {
        entries.clear()
        totalWeight = 0L
    }
}
