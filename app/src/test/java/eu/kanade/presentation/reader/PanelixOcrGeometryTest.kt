package eu.kanade.presentation.reader

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import kotlin.random.Random

class PanelixOcrGeometryTest {
    @Test
    fun `tiles cover the entire image without overlapping cores`() {
        val random = Random(42)
        repeat(2000) {
            val width = random.nextInt(160, 16001)
            val height = random.nextInt(1, 150001)
            val tiles = panelixOcrTiles(width, height)
            assertEquals(0, tiles.first().coreTop)
            assertEquals(height, tiles.last().coreBottom)
            tiles.forEach { tile ->
                assertTrue(tile.top in 0..tile.coreTop)
                assertTrue(tile.bottom in tile.coreBottom..height)
                assertTrue(tile.coreTop < tile.coreBottom)
                assertTrue(tile.bottom.toLong() - tile.top <= 2048L * tile.sample)
                assertTrue(width.toLong() <= 2048L * tile.sample)
                assertEquals(1, tiles.count { it.owns(tile.coreTop.toDouble()) })
            }
            tiles.zipWithNext().forEach { (first, second) ->
                assertEquals(first.coreBottom, second.coreTop)
                assertTrue(first.bottom > second.top)
            }
        }
    }

    @Test
    fun `invalid and excessively tall images are rejected`() {
        listOf(0 to 100, -1 to 100, 800 to 0, 100 to 1000, 800 to Int.MAX_VALUE).forEach { (w, h) ->
            assertThrows(IllegalArgumentException::class.java) { panelixOcrTiles(w, h) }
        }
    }

    @Test
    fun `boxes map to original page coordinates`() {
        val random = Random(52)
        repeat(2000) {
            val width = random.nextInt(160, 8193)
            val height = random.nextInt(1, 80001)
            val tile = panelixOcrTiles(width, height).random(random)
            val y = random.nextInt(tile.coreTop, tile.coreBottom)
            val result = checkNotNull(
                panelixOcrRegion(
                    tile,
                    width,
                    height,
                    width,
                    tile.bottom - tile.top,
                    0,
                    y - tile.top,
                    width,
                    y + 1 - tile.top,
                ),
            )
            assertEquals(0.0, result.left, 1e-10)
            assertEquals(1.0, result.right, 1e-10)
            assertEquals(y.toDouble() / height, result.top, 1e-10)
            assertEquals((y + 1).toDouble() / height, result.bottom, 1e-10)
        }
    }

    @Test
    fun `adjacent tiles own a shared region exactly once`() {
        val (first, second) = panelixOcrTiles(800, 5000)
        val y = first.coreBottom
        fun region(tile: PanelixOcrTile) = panelixOcrRegion(
            tile,
            800,
            5000,
            800,
            tile.bottom - tile.top,
            10,
            y - 10 - tile.top,
            90,
            y + 10 - tile.top,
        )
        assertNull(region(first))
        val result = checkNotNull(region(second))
        assertEquals((y - 10) / 5000.0, result.top, 1e-10)
        assertEquals((y + 10) / 5000.0, result.bottom, 1e-10)
    }
}
