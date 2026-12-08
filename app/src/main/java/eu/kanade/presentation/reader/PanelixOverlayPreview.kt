package eu.kanade.presentation.reader

import android.graphics.BitmapFactory
import android.graphics.BitmapRegionDecoder
import android.graphics.Rect
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import eu.kanade.tachiyomi.R
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.InputStream

private sealed interface OverlayPreviewState {
    data object Loading : OverlayPreviewState
    data object Failed : OverlayPreviewState
    data class Ready(
        val image: ImageBitmap,
        val tile: PanelixOcrTile,
        val imageHeight: Int,
        val tileCount: Int,
    ) : OverlayPreviewState
}

@Suppress("DEPRECATION")
private suspend fun loadOverlayTile(
    stream: () -> InputStream,
    index: Int,
): OverlayPreviewState.Ready = withContext(Dispatchers.IO) {
    stream().use { input ->
        val decoder = BitmapRegionDecoder.newInstance(input, false) ?: error("Unsupported image")
        try {
            val tiles = panelixOcrTiles(decoder.width, decoder.height)
            val tile = tiles[index]
            val options = BitmapFactory.Options().apply { inSampleSize = tile.sample }
            val image = decoder.decodeRegion(Rect(0, tile.top, decoder.width, tile.bottom), options)
                ?: error("Unsupported region")
            // Do not recycle an image that Compose may still draw.
            OverlayPreviewState.Ready(image.asImageBitmap(), tile, decoder.height, tiles.size)
        } finally {
            decoder.recycle()
        }
    }
}

/** A bounded visual preview, not an edit to the source file or to the native viewer. */
@Composable
internal fun PanelixOverlayPreview(stream: () -> InputStream, translation: PanelixTranslation) {
    var index by remember(stream, translation) { mutableStateOf(0) }
    var showTranslation by remember(stream, translation) { mutableStateOf(true) }
    var settings by remember(stream, translation) { mutableStateOf(PanelixOverlaySettings()) }
    val state by key(stream, translation, index) {
        produceState<OverlayPreviewState>(OverlayPreviewState.Loading) {
            value = try {
                loadOverlayTile(stream, index)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                OverlayPreviewState.Failed
            }
        }
    }
    when (val current = state) {
        OverlayPreviewState.Loading -> CircularProgressIndicator()
        OverlayPreviewState.Failed -> Text(stringResource(R.string.panelix_translate_error))
        is OverlayPreviewState.Ready -> Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            TextButton(onClick = { showTranslation = !showTranslation }) {
                Text(
                    stringResource(
                        if (showTranslation) {
                            R.string.panelix_overlay_show_original
                        } else {
                            R.string.panelix_overlay_show_translation
                        },
                    ),
                )
            }
            if (showTranslation) {
                Text(stringResource(R.string.panelix_overlay_font_size))
                Slider(
                    value = settings.fontMultiplier,
                    onValueChange = { settings = settings.copy(fontMultiplier = it) },
                    valueRange = 0.75f..1.5f,
                    steps = 2,
                )
                Text(stringResource(R.string.panelix_overlay_background_opacity))
                Slider(
                    value = settings.backgroundOpacity,
                    onValueChange = { settings = settings.copy(backgroundOpacity = it) },
                    valueRange = 0.6f..1f,
                    steps = 3,
                )
            }
            BoxWithConstraints(
                modifier = Modifier.fillMaxWidth()
                    .aspectRatio(current.image.width.toFloat() / current.image.height)
                    .clipToBounds(),
            ) {
                val imageWidth = maxWidth
                val imageHeight = maxHeight
                Image(
                    bitmap = current.image,
                    contentDescription = stringResource(R.string.panelix_overlay_preview),
                    modifier = Modifier.matchParentSize(),
                    contentScale = ContentScale.FillBounds,
                )
                if (showTranslation) {
                    translation.regions.forEach { region ->
                        val bounds = panelixOverlayBounds(region.bounds, current.tile, current.imageHeight)
                            ?: return@forEach
                        val width = imageWidth * (bounds.right - bounds.left).toFloat()
                        val height = imageHeight * (bounds.bottom - bounds.top).toFloat()
                        if (width < 8.dp || height < 8.dp) return@forEach
                        Box(
                            modifier = Modifier
                                .absoluteOffset(
                                    imageWidth * bounds.left.toFloat(),
                                    imageHeight * bounds.top.toFloat(),
                                )
                                .size(width, height)
                                .clipToBounds()
                                .background(Color.White.copy(alpha = settings.backgroundOpacity)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = region.translated,
                                color = Color.Black,
                                fontSize = settings.fontSizeSp(height.value).sp,
                                overflow = TextOverflow.Ellipsis,
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                    }
                }
            }
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(enabled = index > 0, onClick = { index-- }) {
                    Text(stringResource(R.string.panelix_overlay_previous))
                }
                Text(
                    stringResource(R.string.panelix_overlay_segment, index + 1, current.tileCount),
                    style = MaterialTheme.typography.bodySmall,
                )
                TextButton(enabled = index + 1 < current.tileCount, onClick = { index++ }) {
                    Text(stringResource(R.string.panelix_overlay_next))
                }
            }
        }
    }
}
