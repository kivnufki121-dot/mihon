package eu.kanade.presentation.reader

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex

internal interface PanelixModelStore {
    suspend fun downloaded(): Set<String>
    suspend fun download(language: String)
    suspend fun delete(language: String)
}

internal enum class PanelixModelAction { REFRESH, DOWNLOAD, DELETE }

internal data class PanelixModelState(
    val downloaded: Set<String>? = null,
    val busy: Boolean = false,
    val failed: Boolean = false,
)

/** A single dialog's model management; no optimistic installation status. */
internal class PanelixModelController(private val store: PanelixModelStore) {
    private val lock = Mutex()
    private val mutableState = MutableStateFlow(PanelixModelState())
    val state = mutableState.asStateFlow()

    suspend fun execute(action: PanelixModelAction, language: String? = null): Boolean {
        if (action != PanelixModelAction.REFRESH) require(language in supportedLanguages)
        if (!lock.tryLock()) return false
        try {
            mutableState.value = PanelixModelState(busy = true)
            when (action) {
                PanelixModelAction.REFRESH -> Unit
                PanelixModelAction.DOWNLOAD -> store.download(checkNotNull(language))
                PanelixModelAction.DELETE -> store.delete(checkNotNull(language))
            }
            val actual = store.downloaded().intersect(supportedLanguages)
            val confirmed = when (action) {
                PanelixModelAction.REFRESH -> true
                PanelixModelAction.DOWNLOAD -> language in actual
                PanelixModelAction.DELETE -> language !in actual
            }
            mutableState.value = PanelixModelState(actual, failed = !confirmed)
            return confirmed
        } catch (e: CancellationException) {
            mutableState.value = PanelixModelState()
            throw e
        } catch (_: Exception) {
            mutableState.value = PanelixModelState(failed = true)
            return false
        } finally {
            lock.unlock()
        }
    }

    companion object {
        val supportedLanguages: Set<String> = setOf("ja", "ko", "zh", "ru", "uk")
    }
}
