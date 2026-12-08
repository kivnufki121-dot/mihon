package eu.kanade.presentation.reader

import kotlinx.coroutines.runBlocking
import org.junit.jupiter.api.Test
import kotlin.random.Random

class PanelixChapterContinuationTest {
    @Test
    fun `chapter continuation and malformed results`() = runBlocking {
        val random = Random(20261208)
        repeat(2000) {
            val total = random.nextInt(1, 351)
            val budget = random.nextInt(1, 151)
            val kind = List(total) { random.nextInt(0, 5) }
            val sizes = List(total) { random.nextInt(1, budget + 1) }
            var cursor: Int? = 0
            val completed = mutableListOf<Int>()
            val retries = mutableListOf<Int>()
            val translated = mutableListOf<Int>()
            while (cursor != null) {
                val start = cursor
                val range = panelixChapterRange(total, start)
                check(range.size in 1..50)
                val result = panelixTranslateChapterBatch(range, budget) { index ->
                    when (kind[index]) {
                        0 -> null
                        1 -> error("failed")
                        2 -> " "
                        else -> "x".repeat(sizes[index])
                    }
                }
                val continuation = panelixChapterContinuation(total, start, result)
                check(continuation.oversizedIndex == null)
                result.pages.forEach { page ->
                    if (page.status != PanelixChapterStatus.LIMIT_REACHED) completed.add(page.index)
                    if (page.status == PanelixChapterStatus.TRANSLATED) translated.add(page.index)
                }
                retries.addAll(continuation.retryIndices)
                val next = continuation.nextIndex
                check(next == null || next > start)
                cursor = next
            }
            check(completed == (0 until total).toList())
            check(retries == (0 until total).filter { kind[it] in 0..1 })
            check(translated == (0 until total).filter { kind[it] >= 3 })
        }
        val oversized = panelixTranslateChapterBatch(panelixChapterRange(3, 0), 2) { "abc" }
        check(panelixChapterContinuation(3, 0, oversized) == PanelixChapterContinuation(null, emptyList(), 0))
        val lastRange = panelixChapterRange(Int.MAX_VALUE, Int.MAX_VALUE - 3)
        check(lastRange == listOf(Int.MAX_VALUE - 3, Int.MAX_VALUE - 2, Int.MAX_VALUE - 1))
        val final = panelixTranslateChapterBatch(lastRange, 10) { "a" }
        check(panelixChapterContinuation(Int.MAX_VALUE, lastRange.first(), final).nextIndex == null)
        val malformed = listOf(
            PanelixChapterBatchResult(emptyList(), 3, 0),
            PanelixChapterBatchResult(listOf(PanelixChapterPageResult(1, PanelixChapterStatus.EMPTY)), 3, 0),
            PanelixChapterBatchResult(listOf(PanelixChapterPageResult(0, PanelixChapterStatus.EMPTY)), 3, 0),
            PanelixChapterBatchResult(
                listOf(
                    PanelixChapterPageResult(0, PanelixChapterStatus.LIMIT_REACHED),
                    PanelixChapterPageResult(1, PanelixChapterStatus.EMPTY),
                ),
                3,
                0,
            ),
        )
        malformed.forEach {
            check(runCatching { panelixChapterContinuation(3, 0, it) }.exceptionOrNull() is IllegalArgumentException)
        }
        check(runCatching { panelixChapterRange(0, 0) }.exceptionOrNull() is IllegalArgumentException)
        check(runCatching { panelixChapterRange(3, 3) }.exceptionOrNull() is IllegalArgumentException)
    }
}
