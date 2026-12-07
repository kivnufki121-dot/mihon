package eu.kanade.presentation.reader

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.R
import eu.kanade.tachiyomi.source.model.Page
import eu.kanade.tachiyomi.ui.reader.model.ReaderPage
import kotlinx.coroutines.launch

/** Foreground-only review of one bounded range; closing this dialog cancels work and drops text. */
@Composable
internal fun PanelixChapterDialog(
    pages: List<ReaderPage>,
    initialSource: PanelixSourceLanguage,
    initialTarget: String,
    onDismiss: () -> Unit,
) {
    if (pages.isEmpty()) return
    val scope = rememberCoroutineScope()
    var source by remember { mutableStateOf(initialSource) }
    var target by remember { mutableStateOf(initialTarget) }
    var completed by remember { mutableStateOf(0) }
    var requested by remember { mutableStateOf(0) }
    var running by remember { mutableStateOf(false) }
    var result by remember { mutableStateOf<PanelixAutoResult<PanelixChapterBatchResult>?>(null) }
    var summary by remember { mutableStateOf(PanelixChapterSummary(pages.size)) }
    var openedPage by remember { mutableStateOf<Int?>(null) }
    val current = (result as? PanelixAutoResult.Ready)?.value
    val languageLocked = running || summary.processed > 0 || current != null

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.panelix_chapter_title)) },
        text = {
            Column(
                modifier = Modifier.heightIn(max = 440.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(stringResource(R.string.panelix_chapter_notice))
                Text(stringResource(R.string.panelix_chapter_total, pages.size))
                if (!languageLocked) {
                    Row {
                        PanelixLanguageMenu(
                            label = stringResource(R.string.panelix_auto_from),
                            selected = source.code,
                            options = PanelixSourceLanguage.entries.map { it.code },
                            onSelect = { code -> source = PanelixSourceLanguage.entries.first { it.code == code } },
                            modifier = Modifier.weight(1f),
                        )
                        PanelixLanguageMenu(
                            label = stringResource(R.string.panelix_auto_to),
                            selected = target,
                            options = listOf("ru", "en", "uk"),
                            onSelect = { target = it },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                if (running) {
                    LinearProgressIndicator(
                        progress = { if (requested == 0) 0f else completed.toFloat() / requested },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Text(stringResource(R.string.panelix_chapter_progress, completed, requested))
                }
                if (result == PanelixAutoResult.MissingModels) {
                    Text(stringResource(R.string.panelix_auto_missing), color = MaterialTheme.colorScheme.error)
                }
                if (result == PanelixAutoResult.Failed) {
                    Text(stringResource(R.string.panelix_chapter_failed), color = MaterialTheme.colorScheme.error)
                }
                Text(stringResource(R.string.panelix_chapter_summary, summary.processed, summary.totalPages))
                Text(
                    stringResource(
                        R.string.panelix_chapter_summary_counts,
                        summary.translated,
                        summary.empty,
                        summary.unavailable,
                        summary.failed,
                    ),
                )
                summary.oversizedIndex?.let { index ->
                    Text(
                        stringResource(R.string.panelix_chapter_oversized, index + 1),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
                if (current != null) {
                    if (summary.complete) {
                        Text(stringResource(R.string.panelix_chapter_finished))
                    }
                    if (summary.nextIndex != null) {
                        Text(stringResource(R.string.panelix_chapter_next_notice))
                    }
                    key(current) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            current.pages.forEach { entry ->
                                val label = when (entry.status) {
                                    PanelixChapterStatus.TRANSLATED -> R.string.panelix_chapter_translated
                                    PanelixChapterStatus.EMPTY -> R.string.panelix_translate_empty
                                    PanelixChapterStatus.UNAVAILABLE -> R.string.panelix_chapter_unavailable
                                    PanelixChapterStatus.FAILED -> R.string.panelix_chapter_failed
                                    PanelixChapterStatus.LIMIT_REACHED -> R.string.panelix_chapter_limit
                                }
                                val pageLabel = stringResource(
                                    R.string.panelix_chapter_page_status,
                                    entry.index + 1,
                                    stringResource(label),
                                )
                                if (entry.text != null) {
                                    TextButton(
                                        onClick = { openedPage = if (openedPage == entry.index) null else entry.index },
                                    ) { Text(pageLabel) }
                                } else {
                                    Text(pageLabel)
                                }
                                if (openedPage == entry.index) {
                                    entry.text?.let { text -> SelectionContainer { Text(text) } }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = !running && summary.nextIndex != null,
                onClick = {
                    val from = summary.nextIndex ?: return@TextButton
                    val indices = panelixChapterRange(pages.size, from)
                    val requestedSource = source
                    val requestedTarget = target
                    completed = 0
                    requested = indices.size
                    running = true
                    result = null
                    openedPage = null
                    scope.launch {
                        try {
                            val output = panelixAutoTranslate(
                                source = requestedSource.code,
                                target = requestedTarget,
                                installed = { PanelixMlKitModelStore().downloaded() },
                                settleMillis = 0,
                            ) {
                                panelixTranslateChapterBatch(
                                    indices,
                                    onProgress = { done, _ -> completed = done },
                                ) { index ->
                                    val page = pages[index]
                                    val stream = page.stream.takeIf { page.status == Page.State.Ready }
                                        ?: return@panelixTranslateChapterBatch null
                                    translatePanelixPage(
                                        stream,
                                        requestedSource,
                                        requestedTarget,
                                        downloadModels = false,
                                    ).translated
                                }
                            }
                            if (output is PanelixAutoResult.Ready) {
                                summary = summary.advance(output.value)
                            }
                            result = output
                        } finally {
                            running = false
                        }
                    }
                },
            ) {
                Text(
                    stringResource(
                        if (summary.processed == 0) R.string.panelix_chapter_start else R.string.panelix_chapter_next,
                    ),
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.panelix_reader_cancel)) }
        },
    )
}
