package eu.kanade.presentation.reader

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import org.junit.jupiter.api.Test
import kotlin.random.Random

class PanelixChapterBatchTest {
    @Test
    fun `batch invariants and cancellation`() = runBlocking {
        val status = PanelixChapterStatus.entries
        val random = Random(20261207)
        repeat(2000) {
            val count = random.nextInt(1, 51)
            val budget = random.nextInt(1, 301)
            val inputs = List(count) { random.nextInt(0, 5) to random.nextInt(1, 101) }
            val expected = mutableListOf<PanelixChapterPageResult>()
            var retained = 0
            for ((i, input) in inputs.withIndex()) {
                val (kind, size) = input
                val entry = when {
                    kind == 0 -> PanelixChapterPageResult(i, status[2])
                    kind == 1 -> PanelixChapterPageResult(i, status[1])
                    kind == 2 -> PanelixChapterPageResult(i, status[3])
                    retained + size > budget -> PanelixChapterPageResult(i, status[4])
                    else -> {
                        retained += size
                        PanelixChapterPageResult(i, status[0], "x".repeat(size))
                    }
                }
                expected.add(entry)
                if (entry.status == status[4]) break
            }
            val progress = mutableListOf<Int>()
            val called = mutableListOf<Int>()
            val result = panelixTranslateChapterBatch(
                (0 until count).toList(),
                budget,
                onProgress = { done, total ->
                    check(total == count)
                    progress.add(done)
                },
            ) { i ->
                called.add(i)
                val (kind, size) = inputs[i]
                when (kind) {
                    0 -> null
                    1 -> " "
                    2 -> error("OCR failed")
                    else -> "x".repeat(size)
                }
            }
            check(result.pages == expected)
            check(result.retainedCharacters == retained)
            check(result.unattempted == count - expected.size)
            check(called == expected.map { it.index })
            check(progress == (1..expected.size).toList())
        }
        repeat(100) {
            val entered = CompletableDeferred<Unit>()
            val release = CompletableDeferred<Unit>()
            var completed = false
            var progress = 0
            val called = mutableListOf<Int>()
            val job = launch {
                panelixTranslateChapterBatch(listOf(0, 1, 2), onProgress = { _, _ -> progress++ }) { i ->
                    called.add(i)
                    withContext(NonCancellable) {
                        entered.complete(Unit)
                        release.await()
                        "late"
                    }
                }
                completed = true
            }
            entered.await()
            job.cancel()
            release.complete(Unit)
            job.join()
            check(!completed && progress == 0 && called == listOf(0))
        }
        val invalid = listOf(emptyList(), listOf(-1), listOf(2, 1), listOf(1, 1), (0..50).toList())
        for (indices in invalid) {
            check(
                runCatching { panelixTranslateChapterBatch(indices) { error("should not call") } }
                    .exceptionOrNull() is IllegalArgumentException,
            )
        }
        for (budget in listOf(0, -1, 250001)) {
            check(
                runCatching { panelixTranslateChapterBatch(listOf(0), budget) { error("should not call") } }
                    .exceptionOrNull() is IllegalArgumentException,
            )
        }
        val exact = panelixTranslateChapterBatch(listOf(1, 3, 5), 3) {
            when (it) {
                1 -> "abc"
                3 -> " "
                else -> "x"
            }
        }
        check(exact.retainedCharacters == 3 && exact.pages.map { it.status } == listOf(status[0], status[1], status[4]))
    }
}
