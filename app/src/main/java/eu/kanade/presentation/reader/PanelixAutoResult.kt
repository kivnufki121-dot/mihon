package eu.kanade.presentation.reader

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive

internal sealed interface PanelixAutoResult<out T> {
    data object Waiting : PanelixAutoResult<Nothing>
    data object Working : PanelixAutoResult<Nothing>
    data object MissingModels : PanelixAutoResult<Nothing>
    data object Failed : PanelixAutoResult<Nothing>
    data class Ready<T>(val value: T) : PanelixAutoResult<T>
}

internal suspend fun <T> panelixAutoTranslate(
    source: String,
    target: String,
    installed: suspend () -> Set<String>,
    settleMillis: Long = 650L,
    translate: suspend () -> T,
): PanelixAutoResult<T> {
    require(settleMillis >= 0)
    return try {
        delay(settleMillis)
        currentCoroutineContext().ensureActive()
        if (source != target) {
            val required = setOf(source, target) - "en"
            val available = installed()
            currentCoroutineContext().ensureActive()
            if (!available.containsAll(required)) return PanelixAutoResult.MissingModels
        }
        val result = translate()
        currentCoroutineContext().ensureActive()
        PanelixAutoResult.Ready(result)
    } catch (e: CancellationException) {
        throw e
    } catch (_: Exception) {
        currentCoroutineContext().ensureActive()
        PanelixAutoResult.Failed
    }
}
