package eu.kanade.presentation.reader

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import kotlin.random.Random

class PanelixOverlayTest {
    @Test
    fun `complete boxes map to the visible tile`() {
        val tile = PanelixOcrTile(100, 300, 120, 280, 1)
        val region = PanelixOcrRegion(0.1, 0.1, 0.9, 0.3)
        assertEquals(PanelixOcrRegion(0.1, 0.0, 0.9, 1.0), panelixOverlayBounds(region, tile, 1000))
        assertNull(panelixOverlayBounds(PanelixOcrRegion(0.1, 0.09, 0.9, 0.2), tile, 1000))
        assertNull(panelixOverlayBounds(PanelixOcrRegion(0.1, 0.2, 0.9, 0.31), tile, 1000))
        assertNull(panelixOverlayBounds(PanelixOcrRegion(0.1, 0.4, 0.9, 0.5), tile, 1000))
        assertThrows(IllegalArgumentException::class.java) { panelixOverlayBounds(region, tile, 0) }
        assertThrows(IllegalArgumentException::class.java) { panelixOverlayBounds(region, tile, 299) }
        val random = Random(42)
        repeat(2000) {
            val height = random.nextInt(500, 100001)
            val width = random.nextInt(160, 4001)
            val t = panelixOcrTiles(width, height).random(random)
            val span = t.bottom - t.top
            val a = random.nextInt(0, span)
            val b = random.nextInt(a + 1, span + 1)
            val r = PanelixOcrRegion(0.2, (t.top + a).toDouble() / height, 0.8, (t.top + b).toDouble() / height)
            val actual = checkNotNull(panelixOverlayBounds(r, t, height))
            assertEquals(a.toDouble() / span, actual.top, 1e-10)
            assertEquals(b.toDouble() / span, actual.bottom, 1e-10)
            assertEquals(r.left, actual.left)
            assertEquals(r.right, actual.right)
        }
    }

    @Test
    fun `overlay controls remain within safe bounds`() {
        assertEquals(10f, PanelixOverlaySettings().fontSizeSp(20f))
        assertEquals(8f, PanelixOverlaySettings(0.75f).fontSizeSp(20f))
        assertEquals(15f, PanelixOverlaySettings(1.5f).fontSizeSp(20f))
        assertEquals(8f, PanelixOverlaySettings().fontSizeSp(1f))
        assertEquals(20f, PanelixOverlaySettings().fontSizeSp(Float.MAX_VALUE))
        assertEquals(0.6f, PanelixOverlaySettings(backgroundOpacity = 0.6f).backgroundOpacity)
        val invalid = listOf<() -> Unit>(
            { PanelixOverlaySettings(Float.NaN) },
            { PanelixOverlaySettings(Float.POSITIVE_INFINITY) },
            { PanelixOverlaySettings(0.5f) },
            { PanelixOverlaySettings(2f) },
            { PanelixOverlaySettings(backgroundOpacity = Float.NaN) },
            { PanelixOverlaySettings(backgroundOpacity = 0.59f) },
            { PanelixOverlaySettings(backgroundOpacity = 1.01f) },
            { PanelixOverlaySettings().fontSizeSp(0f) },
            { PanelixOverlaySettings().fontSizeSp(-1f) },
            { PanelixOverlaySettings().fontSizeSp(Float.NaN) },
            { PanelixOverlaySettings().fontSizeSp(Float.POSITIVE_INFINITY) },
        )
        invalid.forEach { action -> assertThrows(IllegalArgumentException::class.java) { action() } }
        val random = Random(723)
        repeat(2000) {
            val height = random.nextFloat() * 2000f + 0.001f
            val multiplier = 0.75f + random.nextFloat() * 0.75f
            val opacity = 0.6f + random.nextFloat() * 0.4f
            val settings = PanelixOverlaySettings(multiplier, opacity)
            val size = settings.fontSizeSp(height)
            assertTrue(size.isFinite() && size in 8f..20f)
            assertTrue(size >= PanelixOverlaySettings(0.75f).fontSizeSp(height))
            assertTrue(size <= PanelixOverlaySettings(1.5f).fontSizeSp(height))
            assertEquals(opacity, settings.backgroundOpacity)
        }
    }
}
