package eu.kanade.presentation.reader

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

internal enum class PanelixChapterStatus { TRANSLATED, EMPTY, UNAVAILABLE, FAILED, LIMIT_REACHED }

internal data class PanelixChapterPageResult(
    val index: Int,
    val status: PanelixChapterStatus,
    val text: String? = null,
)

internal data class PanelixChapterBatchResult(
    val pages: List<PanelixChapterPageResult>,
    val requested: Int,
    val retainedCharacters: Int,
) {
    val unattempted: Int get() = requested - pages.size
}

/** A bounded range of one chapter, processed serially. Null means the page is not ready. */
internal suspend fun panelixTranslateChapterBatch(
    indices: List<Int>,
    maxCharacters: Int = 250_000,
    onProgress: (completed: Int, requested: Int) -> Unit = { _, _ -> },
    translate: suspend (index: Int) -> String?,
): PanelixChapterBatchResult {
    require(indices.size in 1..50 && maxCharacters in 1..250_000)
    val snapshot = indices.toList()
    require(snapshot.all { it >= 0 } && snapshot.zipWithNext().all { (a, b) -> a < b })
    val pages = ArrayList<PanelixChapterPageResult>(snapshot.size)
    var retained = 0
    for (index in snapshot) {
        currentCoroutineContext().ensureActive()
        val entry = try {
            val text = translate(index)
            currentCoroutineContext().ensureActive()
            when {
                text == null -> PanelixChapterPageResult(index, PanelixChapterStatus.UNAVAILABLE)
                text.isBlank() -> PanelixChapterPageResult(index, PanelixChapterStatus.EMPTY)
                text.length > maxCharacters - retained -> PanelixChapterPageResult(
                    index,
                    PanelixChapterStatus.LIMIT_REACHED,
                )
                else -> {
                    retained += text.length
                    PanelixChapterPageResult(index, PanelixChapterStatus.TRANSLATED, text)
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            currentCoroutineContext().ensureActive()
            PanelixChapterPageResult(index, PanelixChapterStatus.FAILED)
        }
        currentCoroutineContext().ensureActive()
        pages.add(entry)
        onProgress(pages.size, snapshot.size)
        if (entry.status == PanelixChapterStatus.LIMIT_REACHED) break
    }
    currentCoroutineContext().ensureActive()
    return PanelixChapterBatchResult(pages.toList(), snapshot.size, retained)
}
