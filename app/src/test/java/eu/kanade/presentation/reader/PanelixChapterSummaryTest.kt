package eu.kanade.presentation.reader

import kotlinx.coroutines.runBlocking
import org.junit.jupiter.api.Test
import kotlin.random.Random

class PanelixChapterSummaryTest {
    @Test
    fun `summary matches independent chapter outcomes without retaining text`() = runBlocking {
        val random = Random(20261209)
        repeat(2000) {
            val total = random.nextInt(1, 351)
            val budget = random.nextInt(1, 151)
            val outcomes = List(total) { random.nextInt(4) }
            val sizes = List(total) { random.nextInt(1, budget + 1) }
            var summary = PanelixChapterSummary(total)
            while (summary.nextIndex != null) {
                val start = checkNotNull(summary.nextIndex)
                val result = panelixTranslateChapterBatch(panelixChapterRange(total, start), budget) { index ->
                    when (outcomes[index]) {
                        0 -> "x".repeat(sizes[index])
                        1 -> " "
                        2 -> null
                        else -> error("OCR error")
                    }
                }
                summary = summary.advance(result)
                check(summary.processed > start)
                val prefix = outcomes.take(summary.processed)
                check(summary.translated == prefix.count { it == 0 })
                check(summary.empty == prefix.count { it == 1 })
                check(summary.unavailable == prefix.count { it == 2 })
                check(summary.failed == prefix.count { it == 3 })
                check(summary.needsRetry == prefix.count { it >= 2 })
            }
            check(summary.complete && summary.processed == total)
        }
        val blocked = PanelixChapterSummary(3).advance(
            panelixTranslateChapterBatch(listOf(0, 1, 2), 1) { "xx" },
        )
        check(blocked.oversizedIndex == 0 && blocked.processed == 0 && blocked.nextIndex == null && !blocked.complete)
        val done = PanelixChapterSummary(Int.MAX_VALUE, translated = Int.MAX_VALUE - 1).advance(
            panelixTranslateChapterBatch(listOf(Int.MAX_VALUE - 1), 1) { "x" },
        )
        check(done.complete && done.translated == Int.MAX_VALUE)
        check(runCatching { PanelixChapterSummary(Int.MAX_VALUE, translated = Int.MAX_VALUE, failed = 1) }.isFailure)
        check(runCatching { PanelixChapterSummary(3, oversizedIndex = 1) }.isFailure)
        check(runCatching { done.advance(PanelixChapterBatchResult(emptyList(), 1, 0)) }.isFailure)
    }
}
