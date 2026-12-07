package eu.kanade.presentation.reader

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test
import kotlin.random.Random

class PanelixTranslationCacheTest {
    @Test
    fun `private mode invalidates old results and never stores new ones`() {
        var incognito = false
        var weighed = 0
        val cache = PanelixTranslationCache<String>(allowCaching = { !incognito }) {
            weighed++
            it.length.toLong()
        }
        cache.put("ja", "ru", "public")
        assertEquals("public", cache.get("ja", "ru"))
        incognito = true
        assertNull(cache.get("ja", "ru"))
        cache.put("ja", "ru", "private")
        assertEquals(1, weighed)
        incognito = false
        assertNull(cache.get("ja", "ru"))
        cache.put("ja", "ru", "new")
        assertEquals("new", cache.get("ja", "ru"))
        incognito = true
        cache.put("ja", "en", "private write before read")
        incognito = false
        assertNull(cache.get("ja", "ru"))
        assertNull(cache.get("ja", "en"))
        assertEquals(2, weighed)
    }

    @Test
    fun `language pairs are isolated and access updates eviction order`() {
        val cache = PanelixTranslationCache<String>(2, 100L) { it.length.toLong() }
        cache.put("ja", "ru", "first")
        cache.put("ja", "en", "second")
        assertEquals("first", cache.get("ja", "ru"))
        cache.put("ko", "ru", "third")
        assertNull(cache.get("ja", "en"))
        assertEquals("first", cache.get("ja", "ru"))
        assertEquals("third", cache.get("ko", "ru"))
        cache.clear()
        assertNull(cache.get("ja", "ru"))
        assertNull(cache.get("ko", "ru"))
    }

    @Test
    fun `oversized replacements invalidate old results without overflowing the budget`() {
        val cache = PanelixTranslationCache<Long>(3, Long.MAX_VALUE) { it }
        cache.put("ja", "ru", Long.MAX_VALUE)
        cache.put("ja", "en", 1L)
        assertNull(cache.get("ja", "ru"))
        assertEquals(1L, cache.get("ja", "en"))
        val bounded = PanelixTranslationCache<Long>(3, 10L) { it }
        bounded.put("ja", "ru", 5L)
        bounded.put("ja", "ru", 11L)
        assertNull(bounded.get("ja", "ru"))
        assertThrows(IllegalArgumentException::class.java) { bounded.put("ja", "ru", 0L) }
    }

    @Test
    fun `mixed operations agree with independent reference model`() {
        val random = Random(20261207)
        repeat(200) {
            val limit = random.nextInt(1, 7)
            val budget = random.nextLong(1, 151)
            val cache = PanelixTranslationCache<Long>(limit, budget) { it }
            val reference = mutableListOf<Pair<Pair<String, String>, Long>>()
            repeat(250) {
                val key = random.nextInt(5).toString() to random.nextInt(3).toString()
                when (random.nextInt(10)) {
                    0 -> {
                        cache.clear()
                        reference.clear()
                    }
                    in 1..4 -> {
                        val entry = reference.firstOrNull { it.first == key }
                        assertEquals(entry?.second, cache.get(key.first, key.second))
                        if (entry != null) {
                            reference.remove(entry)
                            reference.add(entry)
                        }
                    }
                    else -> {
                        val value = random.nextLong(1, 201)
                        cache.put(key.first, key.second, value)
                        reference.removeAll { it.first == key }
                        if (value <= budget) {
                            reference.add(key to value)
                            while (reference.size > limit || reference.sumOf { it.second } > budget) {
                                reference.removeAt(0)
                            }
                        }
                    }
                }
            }
            for (s in 0..4) {
                for (t in 0..2) {
                    val key = s.toString() to t.toString()
                    assertEquals(
                        reference.firstOrNull { it.first == key }?.second,
                        cache.get(key.first, key.second),
                    )
                }
            }
        }
    }
}
