package eu.kanade.presentation.reader

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test

class PanelixTranslationEngineTest {
    @Test
    fun `sample bounds large image dimensions`() {
        assertEquals(1, panelixImageSampleSize(800, 1200))
        assertEquals(2, panelixImageSampleSize(3000, 4096))
        assertEquals(8, panelixImageSampleSize(2000, 16000))
        assertEquals(1048576, panelixImageSampleSize(Int.MAX_VALUE, 1))
    }

    @Test
    fun `invalid dimensions fail before decoding`() {
        assertThrows(IllegalArgumentException::class.java) { panelixImageSampleSize(0, 100) }
        assertThrows(IllegalArgumentException::class.java) { panelixImageSampleSize(100, -1) }
    }
}
