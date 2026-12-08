package eu.kanade.presentation.reader

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.yield
import org.junit.jupiter.api.Test
import kotlin.random.Random

private class FakeStore : PanelixModelStore {
    val installed = mutableSetOf("de")
    var failure = false
    var ignore = false
    var gate: CompletableDeferred<Unit>? = null
    var calls = 0

    override suspend fun downloaded(): Set<String> {
        check(!failure)
        return installed.toSet()
    }

    override suspend fun download(language: String) {
        calls++
        gate?.await()
        check(!failure)
        if (!ignore) installed.add(language)
    }

    override suspend fun delete(language: String) {
        calls++
        check(!failure)
        if (!ignore) installed.remove(language)
    }
}

private class RecoveryStore : PanelixModelStore {
    val installed = mutableSetOf<String>()
    var failNextQuery = false
    var refreshGate: CompletableDeferred<Unit>? = null
    var mutationCalls = 0

    override suspend fun downloaded(): Set<String> {
        refreshGate?.await()
        if (failNextQuery) {
            failNextQuery = false
            error("query failed")
        }
        return installed.toSet()
    }

    override suspend fun download(language: String) {
        mutationCalls++
        installed.add(language)
    }

    override suspend fun delete(language: String) {
        mutationCalls++
        installed.remove(language)
    }
}

class PanelixModelControllerTest {
    @Test
    fun `model status operations and cancellation`() = runBlocking {
        val store = FakeStore()
        val controller = PanelixModelController(store)
        check(controller.state.value.downloaded == null)
        check(controller.execute(PanelixModelAction.REFRESH))
        check(controller.state.value.downloaded == emptySet<String>())
        check(controller.execute(PanelixModelAction.DOWNLOAD, "ja"))
        check(controller.state.value.downloaded == setOf("ja"))
        store.ignore = true
        check(!controller.execute(PanelixModelAction.DELETE, "ja"))
        check(controller.state.value.failed && controller.state.value.downloaded == setOf("ja"))
        store.ignore = false
        check(controller.execute(PanelixModelAction.DELETE, "ja"))
        store.failure = true
        check(!controller.execute(PanelixModelAction.REFRESH))
        check(controller.state.value.downloaded == null && controller.state.value.failed)
        store.failure = false
        val calls = store.calls
        check(runCatching { controller.execute(PanelixModelAction.DOWNLOAD, "invalid") }.isFailure)
        check(runCatching { controller.execute(PanelixModelAction.DOWNLOAD, "en") }.isFailure)
        check(runCatching { controller.execute(PanelixModelAction.DELETE, "en") }.isFailure)
        check(store.calls == calls)
        store.gate = CompletableDeferred()
        val task = async { controller.execute(PanelixModelAction.DOWNLOAD, "ru") }
        yield()
        check(controller.state.value.busy)
        check(!controller.execute(PanelixModelAction.DELETE, "ja"))
        store.gate!!.complete(Unit)
        check(task.await())
        check(controller.state.value.downloaded == setOf("ru"))
        store.gate = CompletableDeferred()
        val canceled = launch { controller.execute(PanelixModelAction.DOWNLOAD, "ko") }
        yield()
        check(controller.state.value.busy)
        canceled.cancelAndJoin()
        check(controller.state.value == PanelixModelState())
        store.gate = null
        check(controller.execute(PanelixModelAction.REFRESH))
        val reference = mutableSetOf("ru")
        val random = Random(20261207)
        val languages = PanelixModelController.supportedLanguages.toList()
        repeat(2000) {
            val language = languages.random(random)
            when (random.nextInt(3)) {
                0 -> {
                    check(controller.execute(PanelixModelAction.DOWNLOAD, language))
                    reference.add(language)
                }
                1 -> {
                    check(controller.execute(PanelixModelAction.DELETE, language))
                    reference.remove(language)
                }
                else -> check(controller.execute(PanelixModelAction.REFRESH))
            }
            check(controller.state.value == PanelixModelState(reference.toSet()))
        }
    }

    @Test
    fun `query failure recovery and concurrent actions`() = runBlocking {
        val store = RecoveryStore()
        val controller = PanelixModelController(store)
        val random = Random(137)
        val supported = PanelixModelController.supportedLanguages.toList()
        val reference = mutableSetOf<String>()
        repeat(2000) {
            val code = supported.random(random)
            val action = if (random.nextBoolean()) PanelixModelAction.DOWNLOAD else PanelixModelAction.DELETE
            store.failNextQuery = true
            check(!controller.execute(action, code))
            check(controller.state.value == PanelixModelState(failed = true))
            if (action == PanelixModelAction.DOWNLOAD) reference.add(code) else reference.remove(code)
            check(controller.execute(PanelixModelAction.REFRESH))
            check(controller.state.value == PanelixModelState(downloaded = reference.toSet()))
        }
        repeat(100) {
            store.refreshGate = CompletableDeferred()
            val refresh = async { controller.execute(PanelixModelAction.REFRESH) }
            yield()
            check(controller.state.value.busy)
            val count = store.mutationCalls
            check(!controller.execute(PanelixModelAction.DOWNLOAD, "ja"))
            check(!controller.execute(PanelixModelAction.DELETE, "ru"))
            check(store.mutationCalls == count)
            store.refreshGate!!.complete(Unit)
            check(refresh.await())
            store.refreshGate = null
            check(controller.state.value == PanelixModelState(downloaded = reference.toSet()))
        }
    }
}
