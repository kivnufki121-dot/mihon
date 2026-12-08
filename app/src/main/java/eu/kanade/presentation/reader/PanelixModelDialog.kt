package eu.kanade.presentation.reader

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import eu.kanade.tachiyomi.R
import kotlinx.coroutines.launch

@Composable
internal fun PanelixModelDialog(onDismiss: () -> Unit) {
    val controller = remember { PanelixModelController(PanelixMlKitModelStore()) }
    val state by controller.state.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val languages = listOf(
        "ja" to R.string.panelix_lang_ja,
        "ko" to R.string.panelix_lang_ko,
        "zh" to R.string.panelix_lang_zh,
        "en" to R.string.panelix_lang_en,
        "ru" to R.string.panelix_lang_ru,
        "uk" to R.string.panelix_lang_uk,
    )
    LaunchedEffect(controller) { controller.execute(PanelixModelAction.REFRESH) }
    AlertDialog(
        onDismissRequest = { if (!controller.state.value.busy) onDismiss() },
        title = { Text(stringResource(R.string.panelix_models_title)) },
        text = {
            Column(
                modifier = Modifier.heightIn(max = 440.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(stringResource(R.string.panelix_models_notice))
                if (state.busy) {
                    CircularProgressIndicator()
                    Text(stringResource(R.string.panelix_models_busy))
                }
                if (state.failed) {
                    Text(stringResource(R.string.panelix_models_failed), color = MaterialTheme.colorScheme.error)
                }
                languages.forEach { (code, label) ->
                    val builtIn = code == "en"
                    val installed = state.downloaded?.contains(code)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(stringResource(label))
                            Text(
                                stringResource(
                                    when {
                                        builtIn -> R.string.panelix_models_builtin
                                        installed == true -> R.string.panelix_models_installed
                                        installed == false -> R.string.panelix_models_missing
                                        else -> R.string.panelix_models_unknown
                                    },
                                ),
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                        if (!builtIn) {
                            TextButton(
                                enabled = !state.busy && installed != null,
                                onClick = {
                                    scope.launch {
                                        val action = if (installed == true) {
                                            PanelixModelAction.DELETE
                                        } else {
                                            PanelixModelAction.DOWNLOAD
                                        }
                                        controller.execute(action, code)
                                    }
                                },
                            ) {
                                Text(
                                    stringResource(
                                        if (installed == true) {
                                            R.string.panelix_models_delete
                                        } else {
                                            R.string.panelix_models_download
                                        },
                                    ),
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = !state.busy,
                onClick = { scope.launch { controller.execute(PanelixModelAction.REFRESH) } },
            ) { Text(stringResource(R.string.panelix_models_refresh)) }
        },
        dismissButton = {
            TextButton(enabled = !state.busy, onClick = { if (!controller.state.value.busy) onDismiss() }) {
                Text(stringResource(R.string.panelix_models_back))
            }
        },
    )
}
