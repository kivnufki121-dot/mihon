package eu.kanade.presentation.reader.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.R

internal fun pageIndexFromInput(input: String, totalPages: Int): Int? =
    input.trim().toIntOrNull()?.takeIf { it in 1..totalPages }?.minus(1)

internal fun readerPagePercent(currentPage: Int, totalPages: Int): Int =
    if (totalPages <= 0) 0 else (currentPage.coerceIn(0, totalPages).toLong() * 100 / totalPages).toInt()

@Composable
internal fun PanelixPageJump(
    currentPage: Int,
    totalPages: Int,
    onPageIndexChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (currentPage !in 1..totalPages) return

    var showDialog by remember(totalPages) { mutableStateOf(false) }
    var input by remember(totalPages) { mutableStateOf("") }

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        LinearProgressIndicator(
            progress = { currentPage.toFloat() / totalPages },
            modifier = Modifier.fillMaxWidth(),
        )
        TextButton(
            onClick = {
                input = currentPage.toString()
                showDialog = true
            },
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = stringResource(
                    R.string.panelix_reader_position,
                    currentPage,
                    totalPages,
                    readerPagePercent(currentPage, totalPages),
                ),
                style = MaterialTheme.typography.labelLarge,
            )
        }
    }

    if (showDialog) {
        val pageIndex = pageIndexFromInput(input, totalPages)
        AlertDialog(
            onDismissRequest = { showDialog = false },
            title = { Text(stringResource(R.string.panelix_reader_jump)) },
            text = {
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it },
                    label = { Text(stringResource(R.string.panelix_reader_range, totalPages)) },
                    singleLine = true,
                    isError = pageIndex == null,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                )
            },
            confirmButton = {
                TextButton(
                    enabled = pageIndex != null,
                    onClick = {
                        if (pageIndex != null) {
                            showDialog = false
                            onPageIndexChange(pageIndex)
                        }
                    },
                ) {
                    Text(stringResource(R.string.panelix_reader_go))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDialog = false }) {
                    Text(stringResource(R.string.panelix_reader_cancel))
                }
            },
        )
    }
}
