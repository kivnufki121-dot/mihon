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
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.google.mlkit.nl.translate.TranslateLanguage
import eu.kanade.tachiyomi.R
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import java.io.InputStream

@Composable
internal fun PanelixTranslationDialog(
    stream: () -> InputStream,
    incognito: Boolean,
    onDismiss: () -> Unit,
) {
    var source by remember { mutableStateOf(PanelixSourceLanguage.JAPANESE) }
    var target by remember { mutableStateOf(TranslateLanguage.RUSSIAN) }
    var result by remember { mutableStateOf<PanelixTranslation?>(null) }
    var loading by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    var showPreview by remember(result) { mutableStateOf(false) }
    var showModels by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val cache = remember(stream, incognito) {
        if (incognito) {
            null
        } else {
            PanelixTranslationCache<PanelixTranslation> { output ->
                1L + output.original.length + output.translated.length +
                    output.regions.sumOf { 64L + it.original.length + it.translated.length }
            }
        }
    }
    DisposableEffect(cache) {
        onDispose { cache?.clear() }
    }
    if (showModels) {
        PanelixModelDialog(onDismiss = { showModels = false })
        return
    }
    val sources = listOf(
        PanelixSourceLanguage.JAPANESE to R.string.panelix_lang_ja,
        PanelixSourceLanguage.KOREAN to R.string.panelix_lang_ko,
        PanelixSourceLanguage.CHINESE to R.string.panelix_lang_zh,
        PanelixSourceLanguage.ENGLISH to R.string.panelix_lang_en,
    )
    val targets = listOf(
        TranslateLanguage.RUSSIAN to R.string.panelix_lang_ru,
        TranslateLanguage.ENGLISH to R.string.panelix_lang_en,
        TranslateLanguage.UKRAINIAN to R.string.panelix_lang_uk,
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.panelix_translate)) },
        text = {
            Column(
                modifier = Modifier.heightIn(max = 440.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(stringResource(R.string.panelix_translate_notice))
                TextButton(enabled = !loading, onClick = { showModels = true }) {
                    Text(stringResource(R.string.panelix_models_title))
                }
                Text(stringResource(R.string.panelix_translate_source), style = MaterialTheme.typography.titleSmall)
                sources.forEach { (language, label) ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(selected = source == language, enabled = !loading, onClick = {
                            source = language
                            result = null
                            failed = false
                        })
                        Text(stringResource(label))
                    }
                }
                Text(stringResource(R.string.panelix_translate_target), style = MaterialTheme.typography.titleSmall)
                targets.forEach { (language, label) ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(selected = target == language, enabled = !loading, onClick = {
                            target = language
                            result = null
                            failed = false
                        })
                        Text(stringResource(label))
                    }
                }
                if (loading) {
                    CircularProgressIndicator()
                    Text(stringResource(R.string.panelix_translate_loading))
                }
                if (failed) {
                    Text(
                        stringResource(R.string.panelix_translate_error),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
                result?.let { output ->
                    if (output.original.isBlank()) {
                        Text(stringResource(R.string.panelix_translate_empty))
                    } else {
                        if (output.regions.isNotEmpty()) {
                            TextButton(onClick = { showPreview = !showPreview }) {
                                Text(
                                    stringResource(
                                        if (showPreview) {
                                            R.string.panelix_overlay_hide_preview
                                        } else {
                                            R.string.panelix_overlay_preview
                                        },
                                    ),
                                )
                            }
                            if (showPreview) {
                                PanelixOverlayPreview(stream, output)
                            }
                        }
                        Text(
                            stringResource(R.string.panelix_translate_result),
                            style = MaterialTheme.typography.titleSmall,
                        )
                        SelectionContainer { Text(output.translated, modifier = Modifier.fillMaxWidth()) }
                        Text(
                            stringResource(R.string.panelix_translate_original),
                            style = MaterialTheme.typography.titleSmall,
                        )
                        SelectionContainer { Text(output.original, modifier = Modifier.fillMaxWidth()) }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = !loading,
                onClick = {
                    val requestedSource = source
                    val requestedTarget = target
                    val cached = cache?.get(requestedSource.code, requestedTarget)
                    failed = false
                    if (cached != null) {
                        result = cached
                    } else {
                        loading = true
                        result = null
                        scope.launch {
                            try {
                                val output = translatePanelixPage(stream, requestedSource, requestedTarget)
                                if (output.original.isNotBlank()) {
                                    cache?.put(requestedSource.code, requestedTarget, output)
                                }
                                result = output
                            } catch (e: CancellationException) {
                                throw e
                            } catch (_: Exception) {
                                failed = true
                            } finally {
                                loading = false
                            }
                        }
                    }
                },
            ) { Text(stringResource(R.string.panelix_translate)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.panelix_reader_cancel)) }
        },
    )
}
