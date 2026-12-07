package eu.kanade.presentation.reader.components

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class PanelixPageJumpTest {
    @Test
    fun `one based pages map to zero based indices`() {
        assertEquals(0, pageIndexFromInput("1", 50))
        assertEquals(49, pageIndexFromInput("50", 50))
        assertEquals(9, pageIndexFromInput(" 10 ", 50))
        assertEquals(0, pageIndexFromInput("1", 1))
    }

    @Test
    fun `invalid pages cannot navigate`() {
        listOf("", "abc", "0", "-1", "51", "1.5", "9999999999999").forEach {
            assertNull(pageIndexFromInput(it, 50))
        }
        assertNull(pageIndexFromInput("1", 0))
        assertNull(pageIndexFromInput("1", -1))
    }

    @Test
    fun `position percentage remains bounded`() {
        assertEquals(0, readerPagePercent(1, 0))
        assertEquals(0, readerPagePercent(-1, 50))
        assertEquals(50, readerPagePercent(25, 50))
        assertEquals(100, readerPagePercent(50, 50))
        assertEquals(100, readerPagePercent(99, 50))
        assertEquals(100, readerPagePercent(Int.MAX_VALUE, Int.MAX_VALUE))
    }
}
