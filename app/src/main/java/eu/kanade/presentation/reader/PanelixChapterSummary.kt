package eu.kanade.presentation.reader

/** Bounded chapter-wide counters; no translated text or per-page failure history is retained. */
internal data class PanelixChapterSummary(
    val totalPages: Int,
    val translated: Int = 0,
    val empty: Int = 0,
    val unavailable: Int = 0,
    val failed: Int = 0,
    val oversizedIndex: Int? = null,
) {
    private val finalized = translated.toLong() + empty + unavailable + failed

    init {
        require(totalPages > 0)
        require(listOf(translated, empty, unavailable, failed).all { it >= 0 })
        require(finalized <= totalPages.toLong())
        require(oversizedIndex == null || (oversizedIndex.toLong() == finalized && oversizedIndex < totalPages))
    }

    val processed: Int get() = finalized.toInt()
    val complete: Boolean get() = processed == totalPages
    val nextIndex: Int? get() = processed.takeIf { !complete && oversizedIndex == null }
    val needsRetry: Int get() = unavailable + failed

    fun advance(result: PanelixChapterBatchResult): PanelixChapterSummary {
        val start = checkNotNull(nextIndex) { "Chapter processing already ended" }
        val step = panelixChapterContinuation(totalPages, start, result)
        val updated = copy(
            translated = translated + result.pages.count { it.status == PanelixChapterStatus.TRANSLATED },
            empty = empty + result.pages.count { it.status == PanelixChapterStatus.EMPTY },
            unavailable = unavailable + result.pages.count { it.status == PanelixChapterStatus.UNAVAILABLE },
            failed = failed + result.pages.count { it.status == PanelixChapterStatus.FAILED },
            oversizedIndex = step.oversizedIndex,
        )
        check(updated.nextIndex == step.nextIndex)
        return updated
    }
}
