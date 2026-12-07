package eu.kanade.presentation.reader

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.R
import eu.kanade.tachiyomi.source.model.Page
import eu.kanade.tachiyomi.ui.reader.model.ReaderPage

private fun languageLabel(code: String): Int = when (code) {
    "ja" -> R.string.panelix_lang_ja
    "ko" -> R.string.panelix_lang_ko
    "zh" -> R.string.panelix_lang_zh
    "ru" -> R.string.panelix_lang_ru
    "uk" -> R.string.panelix_lang_uk
    else -> R.string.panelix_lang_en
}

@Composable
internal fun PanelixLanguageMenu(
    label: String,
    selected: String,
    options: List<String>,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var expanded by remember { mutableStateOf(false) }
    Box(modifier = modifier) {
        TextButton(onClick = { expanded = true }) {
            Text(label + ": " + stringResource(languageLabel(selected)))
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            options.forEach { code ->
                DropdownMenuItem(
                    text = { Text(stringResource(languageLabel(code))) },
                    onClick = {
                        expanded = false
                        onSelect(code)
                    },
                )
            }
        }
    }
}

@Composable
internal fun PanelixAutoTranslationControls(
    enabled: Boolean,
    incognito: Boolean,
    source: PanelixSourceLanguage,
    target: String,
    onToggle: () -> Unit,
    onSource: (PanelixSourceLanguage) -> Unit,
    onTarget: (String) -> Unit,
) {
    Surface(modifier = Modifier.fillMaxWidth(), tonalElevation = 3.dp) {
        Column(modifier = Modifier.padding(horizontal = 12.dp)) {
            TextButton(enabled = !incognito, onClick = onToggle) {
                Text(
                    stringResource(
                        if (enabled && !incognito) R.string.panelix_auto_disable else R.string.panelix_auto_enable,
                    ),
                )
            }
            if (incognito) {
                Text(
                    stringResource(R.string.panelix_auto_private),
                    style = MaterialTheme.typography.bodySmall,
                )
            } else if (enabled) {
                Row {
                    PanelixLanguageMenu(
                        label = stringResource(R.string.panelix_auto_from),
                        selected = source.code,
                        options = PanelixSourceLanguage.entries.map { it.code },
                        onSelect = { code -> onSource(PanelixSourceLanguage.entries.first { it.code == code }) },
                        modifier = Modifier.weight(1f),
                    )
                    PanelixLanguageMenu(
                        label = stringResource(R.string.panelix_auto_to),
                        selected = target,
                        options = listOf("ru", "en", "uk"),
                        onSelect = onTarget,
                        modifier = Modifier.weight(1f),
                    )
                }
                Text(
                    stringResource(R.string.panelix_auto_notice),
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
    }
}

/** Non-modal, bounded text preview. Each page, stream and language change disposes the old producer. */
@Composable
internal fun PanelixAutoTranslationPanel(
    page: ReaderPage?,
    source: PanelixSourceLanguage,
    target: String,
    onStop: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val stream = if (page == null) {
        null
    } else {
        key(page) {
            val status by page.statusFlow.collectAsState()
            page.stream.takeIf { status == Page.State.Ready }
        }
    }
    val result by key(page, stream, source, target) {
        produceState<PanelixAutoResult<PanelixTranslation>>(
            initialValue = if (stream == null) PanelixAutoResult.Waiting else PanelixAutoResult.Working,
        ) {
            if (stream != null) {
                value = panelixAutoTranslate(source.code, target, { PanelixMlKitModelStore().downloaded() }) {
                    translatePanelixPage(stream, source, target, downloadModels = false)
                }
            }
        }
    }
    Surface(
        modifier = modifier.fillMaxWidth(),
        tonalElevation = 4.dp,
        shadowElevation = 4.dp,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = if (page == null) {
                        stringResource(R.string.panelix_auto_title)
                    } else {
                        stringResource(R.string.panelix_auto_page, page.number)
                    },
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.titleSmall,
                )
                TextButton(onClick = onStop) { Text(stringResource(R.string.panelix_auto_stop)) }
            }
            key(page, stream, source, target) {
                val text = when (val output = result) {
                    PanelixAutoResult.Waiting -> stringResource(R.string.panelix_auto_waiting)
                    PanelixAutoResult.Working -> stringResource(R.string.panelix_auto_working)
                    PanelixAutoResult.MissingModels -> stringResource(R.string.panelix_auto_missing)
                    PanelixAutoResult.Failed -> stringResource(R.string.panelix_auto_failed)
                    is PanelixAutoResult.Ready -> output.value.translated.ifBlank {
                        stringResource(R.string.panelix_translate_empty)
                    }
                }
                Text(
                    text = text,
                    modifier = Modifier
                        .heightIn(max = 112.dp)
                        .verticalScroll(rememberScrollState())
                        .padding(bottom = 8.dp),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
    }
}
