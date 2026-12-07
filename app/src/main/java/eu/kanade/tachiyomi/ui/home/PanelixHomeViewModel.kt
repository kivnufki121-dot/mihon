package eu.kanade.tachiyomi.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.binding
import dev.zacsweers.metrox.viewmodel.ViewModelKey
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import tachiyomi.domain.history.interactor.GetHistory
import tachiyomi.domain.history.interactor.GetNextChapters
import tachiyomi.domain.history.model.HistoryWithRelations
import tachiyomi.domain.library.model.LibraryManga
import tachiyomi.domain.manga.interactor.GetLibraryManga

@Inject
@ViewModelKey
@ContributesIntoMap(AppScope::class, binding = binding<ViewModel>())
class PanelixHomeViewModel(
    getHistory: GetHistory,
    getLibraryManga: GetLibraryManga,
    private val getNextChapters: GetNextChapters,
) : ViewModel() {
    val state = combine(getHistory.subscribe(""), getLibraryManga.subscribe()) { history, library ->
        State(
            history = history.sortedByDescending { it.readAt }.distinctBy { it.mangaId }.take(12),
            library = library.distinctBy { it.manga.id }.sortedByDescending { it.manga.favoriteAt }.take(12),
            isLoading = false,
        )
    }
        .catch { emit(State(isLoading = false, hasError = true)) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), State())

    suspend fun nextChapter(item: HistoryWithRelations) =
        getNextChapters.await(item.mangaId, item.chapterId, onlyUnread = false).firstOrNull()

    data class State(
        val history: List<HistoryWithRelations> = emptyList(),
        val library: List<LibraryManga> = emptyList(),
        val isLoading: Boolean = true,
        val hasError: Boolean = false,
    )
}
