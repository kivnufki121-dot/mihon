package eu.kanade.presentation.reader

import android.graphics.BitmapFactory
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
import kotlinx.coroutines.withContext
import java.io.InputStream

internal enum class PanelixSourceLanguage(val code: String) {
    ENGLISH(TranslateLanguage.ENGLISH),
    JAPANESE(TranslateLanguage.JAPANESE),
    KOREAN(TranslateLanguage.KOREAN),
    CHINESE(TranslateLanguage.CHINESE),
}

internal data class PanelixTranslation(val original: String, val translated: String)

internal fun panelixImageSampleSize(width: Int, height: Int): Int {
    require(width > 0 && height > 0)
    var sample = 1
    while (maxOf(width, height).toLong() > 2048L * sample) {
        sample *= 2
    }
    return sample
}

internal suspend fun translatePanelixPage(
    stream: () -> InputStream,
    source: PanelixSourceLanguage,
    target: String,
): PanelixTranslation = withContext(Dispatchers.IO) {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    stream().use { BitmapFactory.decodeStream(it, null, bounds) }
    val sample = panelixImageSampleSize(bounds.outWidth, bounds.outHeight)
    // Very tall webtoon pages need tiled OCR; avoid producing illegible results until supported.
    require(minOf(bounds.outWidth, bounds.outHeight) / sample >= 160)
    val options = BitmapFactory.Options().apply { inSampleSize = sample }
    val bitmap = stream().use { BitmapFactory.decodeStream(it, null, options) }
        ?: error("Unsupported image")
    try {
        val recognizer = when (source) {
            PanelixSourceLanguage.ENGLISH -> TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
            PanelixSourceLanguage.JAPANESE -> TextRecognition.getClient(JapaneseTextRecognizerOptions.Builder().build())
            PanelixSourceLanguage.KOREAN -> TextRecognition.getClient(KoreanTextRecognizerOptions.Builder().build())
            PanelixSourceLanguage.CHINESE -> TextRecognition.getClient(ChineseTextRecognizerOptions.Builder().build())
        }
        val original = try {
            Tasks.await(recognizer.process(InputImage.fromBitmap(bitmap, 0))).text.trim()
        } finally {
            recognizer.close()
        }
        if (original.isBlank() || source.code == target) {
            PanelixTranslation(original, original)
        } else {
            val translator = Translation.getClient(
                TranslatorOptions.Builder().setSourceLanguage(source.code).setTargetLanguage(target).build(),
            )
            try {
                Tasks.await(translator.downloadModelIfNeeded(DownloadConditions.Builder().requireWifi().build()))
                PanelixTranslation(original, Tasks.await(translator.translate(original)))
            } finally {
                translator.close()
            }
        }
    } finally {
        bitmap.recycle()
    }
}
