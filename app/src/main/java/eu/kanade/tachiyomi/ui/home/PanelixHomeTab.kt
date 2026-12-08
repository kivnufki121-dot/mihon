package eu.kanade.tachiyomi.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.zacsweers.metrox.viewmodel.metroViewModel
import eu.kanade.presentation.manga.components.MangaCover
import eu.kanade.presentation.util.formatChapterNumber
import eu.kanade.tachiyomi.R
import eu.kanade.tachiyomi.ui.main.MainActivity
import eu.kanade.tachiyomi.ui.reader.ReaderActivity
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import mihon.app.di.appGraph
import mihon.core.navigation.DownloadQueueRoute
import mihon.core.navigation.GlobalSearchRoute
import mihon.core.navigation.LocalNavigator
import mihon.core.navigation.MangaRoute
import tachiyomi.domain.history.model.HistoryWithRelations
import tachiyomi.domain.manga.model.asMangaCover
import tachiyomi.presentation.core.components.material.Scaffold
import tachiyomi.presentation.core.util.collectAsState

@Composable
fun PanelixHomeTab(
    onBrowse: () -> Unit,
    onLibrary: () -> Unit,
    onHistory: () -> Unit,
    onUpdates: () -> Unit,
) {
    val context = LocalContext.current
    val navigator = LocalNavigator.current
    val viewModel = metroViewModel<PanelixHomeViewModel>()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val incognito by remember { context.appGraph.basePreferences.incognitoMode }.collectAsState()
    val history = if (incognito) emptyList() else state.history
    val featured = history.firstOrNull()
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    val noChapter = stringResource(R.string.panelix_no_chapter)
    val loadError = stringResource(R.string.panelix_load_error)

    fun resume(item: HistoryWithRelations) {
        scope.launch {
            try {
                val chapter = viewModel.nextChapter(item)
                if (chapter != null) {
                    context.startActivity(ReaderActivity.newIntent(context, chapter.mangaId, chapter.id))
                } else {
                    snackbar.showSnackbar(noChapter)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                snackbar.showSnackbar(loadError)
            }
        }
    }

    LaunchedEffect(Unit) { (context as? MainActivity)?.ready = true }

    Scaffold(snackbarHost = { SnackbarHost(snackbar) }) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "PANELIX",
                        color = MaterialTheme.colorScheme.primary,
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Black,
                    )
                    TextButton(onClick = { navigator.push(GlobalSearchRoute()) }) {
                        Text(stringResource(R.string.panelix_search))
                    }
                }
            }
            if (state.isLoading) {
                item {
                    Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
            }
            if (state.hasError) {
                item { Text(loadError, Modifier.padding(horizontal = 16.dp)) }
            }
            item {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
                        .clip(MaterialTheme.shapes.extraLarge)
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    MaterialTheme.colorScheme.surfaceContainerHighest,
                                    MaterialTheme.colorScheme.surfaceContainerLow,
                                ),
                            ),
                        )
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    if (featured != null) {
                        MangaCover.Book(
                            data = featured.coverData,
                            modifier = Modifier.width(160.dp),
                            contentDescription = featured.title,
                            onClick = { navigator.push(MangaRoute(featured.mangaId)) },
                        )
                        Text(
                            featured.title,
                            style = MaterialTheme.typography.headlineSmall,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Button(onClick = { resume(featured) }, modifier = Modifier.fillMaxWidth()) {
                            Text(stringResource(R.string.panelix_continue))
                        }
                    } else {
                        Text(stringResource(R.string.panelix_welcome), style = MaterialTheme.typography.headlineSmall)
                        Text(stringResource(R.string.panelix_welcome_body), style = MaterialTheme.typography.bodyMedium)
                        Button(onClick = onBrowse, modifier = Modifier.fillMaxWidth()) {
                            Text(stringResource(R.string.panelix_catalog))
                        }
                        OutlinedButton(onClick = onLibrary, modifier = Modifier.fillMaxWidth()) {
                            Text(stringResource(R.string.panelix_library))
                        }
                    }
                }
            }
            if (history.isNotEmpty()) {
                item {
                    PanelixSectionHeader(stringResource(R.string.panelix_continue), onHistory)
                    LazyRow(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        items(history, key = { it.mangaId }) { entry ->
                            Column(Modifier.width(116.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                MangaCover.Book(
                                    data = entry.coverData,
                                    modifier = Modifier.fillMaxWidth(),
                                    contentDescription = entry.title,
                                    onClick = { resume(entry) },
                                )
                                Text(
                                    entry.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (entry.chapterNumber >= 0) {
                                    Text(
                                        stringResource(
                                            R.string.panelix_chapter,
                                            formatChapterNumber(entry.chapterNumber),
                                        ),
                                        style = MaterialTheme.typography.bodySmall,
                                    )
                                }
                            }
                        }
                    }
                }
            }
            if (state.library.isNotEmpty()) {
                item {
                    PanelixSectionHeader(stringResource(R.string.panelix_library), onLibrary)
                    LazyRow(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        items(state.library, key = { it.manga.id }) { entry ->
                            Column(Modifier.width(116.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                MangaCover.Book(
                                    data = entry.manga.asMangaCover(),
                                    modifier = Modifier.fillMaxWidth(),
                                    contentDescription = entry.manga.title,
                                    onClick = { navigator.push(MangaRoute(entry.manga.id)) },
                                )
                                if (entry.totalChapters > 0) {
                                    LinearProgressIndicator(
                                        progress = {
                                            (entry.readCount.toFloat() / entry.totalChapters).coerceIn(0f, 1f)
                                        },
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                }
                                Text(
                                    entry.manga.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
            item {
                Column(
                    Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(onClick = onUpdates, modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.panelix_updates))
                    }
                    OutlinedButton(
                        onClick = { navigator.push(DownloadQueueRoute) },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(stringResource(R.string.panelix_downloads))
                    }
                    OutlinedButton(onClick = onHistory, modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.panelix_history))
                    }
                }
            }
        }
    }
}

@Composable
private fun PanelixSectionHeader(title: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
        TextButton(onClick = onClick) { Text(stringResource(R.string.panelix_see_all)) }
    }
}
