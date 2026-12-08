package eu.kanade.presentation.reader

internal data class PanelixChapterContinuation(
    val nextIndex: Int?,
    val retryIndices: List<Int>,
    val oversizedIndex: Int? = null,
)

internal fun panelixChapterRange(totalPages: Int, startIndex: Int): List<Int> {
    require(totalPages > 0 && startIndex in 0 until totalPages)
    val size = minOf(50, totalPages - startIndex)
    return List(size) { startIndex + it }
}

/** Continue a chapter without treating an unprocessed memory-limit page as translated. */
internal fun panelixChapterContinuation(
    totalPages: Int,
    startIndex: Int,
    result: PanelixChapterBatchResult,
): PanelixChapterContinuation {
    val requested = panelixChapterRange(totalPages, startIndex)
    require(result.requested == requested.size && result.pages.isNotEmpty())
    require(result.pages.map { it.index } == requested.take(result.pages.size))
    require(result.pages.dropLast(1).none { it.status == PanelixChapterStatus.LIMIT_REACHED })
    val last = result.pages.last()
    val limited = last.status == PanelixChapterStatus.LIMIT_REACHED
    require(limited || result.unattempted == 0)
    val retry = result.pages.filter {
        it.status == PanelixChapterStatus.FAILED || it.status == PanelixChapterStatus.UNAVAILABLE
    }.map { it.index }
    // A single page that cannot fit a fresh budget must not create an infinite retry loop.
    if (limited && result.pages.size == 1) {
        return PanelixChapterContinuation(null, retry, oversizedIndex = last.index)
    }
    val next = if (limited) last.index else last.index + 1
    return PanelixChapterContinuation(next.takeIf { it < totalPages }, retry)
}
