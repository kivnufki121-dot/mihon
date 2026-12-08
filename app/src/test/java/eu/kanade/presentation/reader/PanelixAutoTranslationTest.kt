package eu.kanade.presentation.reader

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import kotlinx.coroutines.yield
import org.junit.jupiter.api.Test
import kotlin.random.Random

class PanelixAutoTranslationTest {
    @Test
    fun `automatic mode only uses installed models`() = runBlocking {
        val languages = listOf("ja", "ko", "zh", "en", "ru", "uk")
        val random = Random(20261207)
        repeat(2000) {
            val source = languages.random(random)
            val target = languages.random(random)
            val models = languages.filter { random.nextBoolean() }.toSet()
            var calls = 0
            var queries = 0
            val result = panelixAutoTranslate(
                source,
                target,
                installed = {
                    queries++
                    models
                },
                settleMillis = 0,
            ) {
                calls++
                "translated"
            }
            val available = source == target ||
                ((source == "en" || source in models) && (target == "en" || target in models))
            check(result == if (available) PanelixAutoResult.Ready("translated") else PanelixAutoResult.MissingModels)
            check(calls == if (available) 1 else 0)
            check(queries == if (source == target) 0 else 1)
        }
    }

    @Test
    fun `cancelled requests never return old results and failures are explicit`() = runBlocking {
        check(
            panelixAutoTranslate("ja", "ru", { error("query") }, 0) { error("must not run") } ==
                PanelixAutoResult.Failed,
        )
        check(
            panelixAutoTranslate("ja", "ja", { error("must not query") }, 0) { error("ocr") } ==
                PanelixAutoResult.Failed,
        )
        repeat(100) {
            var published = false
            val entered = CompletableDeferred<Unit>()
            val release = CompletableDeferred<Unit>()
            val task = launch {
                val result = panelixAutoTranslate("ja", "ru", { setOf("ja", "ru") }, 0) {
                    withContext(NonCancellable) {
                        entered.complete(Unit)
                        release.await()
                        "obsolete"
                    }
                }
                published = result is PanelixAutoResult.Ready
            }
            entered.await()
            task.cancel()
            release.complete(Unit)
            task.join()
            check(!published)
        }
        var called = false
        val task = launch {
            panelixAutoTranslate("en", "ru", { setOf("ru") }, 10_000) { called = true }
        }
        yield()
        task.cancelAndJoin()
        check(!called)
    }
}
