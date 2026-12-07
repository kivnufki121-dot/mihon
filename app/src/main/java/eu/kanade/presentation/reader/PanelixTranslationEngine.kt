package eu.kanade.presentation.reader

import android.graphics.BitmapFactory
import android.graphics.BitmapRegionDecoder
import android.graphics.Rect
import com.google.android.gms.tasks.Tasks
import com.google.mlkit.common.model.DownloadConditions
import com.google.mlkit.nl.translate.TranslateLanguage
import com.google.mlkit.nl.translate.Translation
import com.google.mlkit.nl.translate.TranslatorOptions
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.chinese.ChineseTextRecognizerOptions
import com.google.mlkit.vision.text.japanese.JapaneseTextRecognizerOptions
import com.google.mlkit.vision.text.korean.KoreanTextRecognizerOptions
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.InputStream

internal enum class PanelixSourceLanguage(val code: String) {
    ENGLISH(TranslateLanguage.ENGLISH),
    JAPANESE(TranslateLanguage.JAPANESE),
    KOREAN(TranslateLanguage.KOREAN),
    CHINESE(TranslateLanguage.CHINESE),
}

internal data class PanelixTranslatedRegion(
    val bounds: PanelixOcrRegion,
    val original: String,
    val translated: String,
)

internal data class PanelixTranslation(
    val original: String,
    val translated: String,
    val regions: List<PanelixTranslatedRegion> = emptyList(),
)

internal fun panelixImageSampleSize(width: Int, height: Int): Int {
    require(width > 0 && height > 0)
    var sample = 1
    while (maxOf(width, height).toLong() > 2048L * sample) {
        sample *= 2
    }
    return sample
}

private val panelixTranslationMutex = Mutex()

internal suspend fun translatePanelixPage(
    stream: () -> InputStream,
    source: PanelixSourceLanguage,
    target: String,
    downloadModels: Boolean = true,
): PanelixTranslation = panelixTranslationMutex.withLock {
    currentCoroutineContext().ensureActive()
    translatePanelixPageInternal(stream, source, target, downloadModels)
}

@Suppress("DEPRECATION")
private suspend fun translatePanelixPageInternal(
    stream: () -> InputStream,
    source: PanelixSourceLanguage,
    target: String,
    downloadModels: Boolean,
): PanelixTranslation = withContext(Dispatchers.IO) {
    val recognized = mutableListOf<PanelixTranslatedRegion>()
    var recognizedCharacters = 0
    val recognizer = when (source) {
        PanelixSourceLanguage.ENGLISH -> TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
        PanelixSourceLanguage.JAPANESE -> TextRecognition.getClient(JapaneseTextRecognizerOptions.Builder().build())
        PanelixSourceLanguage.KOREAN -> TextRecognition.getClient(KoreanTextRecognizerOptions.Builder().build())
        PanelixSourceLanguage.CHINESE -> TextRecognition.getClient(ChineseTextRecognizerOptions.Builder().build())
    }
    try {
        stream().use { input ->
            val decoder = BitmapRegionDecoder.newInstance(input, false) ?: error("Unsupported image")
            try {
                val width = decoder.width
                val height = decoder.height
                val tiles = panelixOcrTiles(width, height)
                for (tile in tiles) {
                    currentCoroutineContext().ensureActive()
                    val options = BitmapFactory.Options().apply { inSampleSize = tile.sample }
                    val bitmap = decoder.decodeRegion(Rect(0, tile.top, width, tile.bottom), options)
                        ?: error("Could not decode image region")
                    try {
                        val output = Tasks.await(recognizer.process(InputImage.fromBitmap(bitmap, 0)))
                        currentCoroutineContext().ensureActive()
                        for (block in output.textBlocks) {
                            currentCoroutineContext().ensureActive()
                            val text = block.text.trim()
                            val rect = block.boundingBox ?: continue
                            if (text.isEmpty()) continue
                            val bounds = panelixOcrRegion(
                                tile,
                                width,
                                height,
                                bitmap.width,
                                bitmap.height,
                                rect.left,
                                rect.top,
                                rect.right,
                                rect.bottom,
                            ) ?: continue
                            require(recognized.size < 512) { "Too many text regions" }
                            val separatorLength = if (recognized.isEmpty()) 0 else 2
                            require(text.length <= 40_000 - recognizedCharacters - separatorLength) {
                                "Too much recognized text"
                            }
                            recognizedCharacters += text.length + separatorLength
                            recognized.add(PanelixTranslatedRegion(bounds, text, text))
                        }
                    } finally {
                        bitmap.recycle()
                    }
                }
            } finally {
                decoder.recycle()
            }
        }
    } finally {
        recognizer.close()
    }
    currentCoroutineContext().ensureActive()
    val original = recognized.joinToString("\n\n") { it.original }
    if (recognized.isEmpty() || source.code == target) {
        PanelixTranslation(original, original, recognized.toList())
    } else {
        val translator = Translation.getClient(
            TranslatorOptions.Builder().setSourceLanguage(source.code).setTargetLanguage(target).build(),
        )
        try {
            if (downloadModels) {
                Tasks.await(translator.downloadModelIfNeeded(DownloadConditions.Builder().requireWifi().build()))
            }
            val translated = recognized.map { region ->
                currentCoroutineContext().ensureActive()
                region.copy(translated = Tasks.await(translator.translate(region.original)))
            }
            currentCoroutineContext().ensureActive()
            PanelixTranslation(original, translated.joinToString("\n\n") { it.translated }, translated)
        } finally {
            translator.close()
        }
    }
}
