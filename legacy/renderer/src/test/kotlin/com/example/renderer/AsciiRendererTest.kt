package com.example.renderer

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

class AsciiRendererTest {

    private val renderer = AsciiRenderer(columns = 80, cellAspect = 1.6f, threshold = 0.25f)

    @Test
    fun `cycles text across opaque cells in reading order`() {
        val grid = arrayOf(
            floatArrayOf(1f, 1f, 0f, 1f),
            floatArrayOf(0f, 1f, 1f, 0f),
        )
        assertEquals("ab c\n de \n", renderer.render(grid, "abcde"))
    }

    @Test
    fun `repeats text when opaque cells outnumber its characters`() {
        val grid = arrayOf(floatArrayOf(1f, 1f, 1f, 1f, 1f))
        assertEquals("ababa\n", renderer.render(grid, "ab"))
    }

    @Test
    fun `cells below threshold render as spaces`() {
        val grid = arrayOf(floatArrayOf(0.24f, 0.25f, 0.26f))
        assertEquals(" xx\n", renderer.render(grid, "x"))
    }

    @Test
    fun `rejects empty text`() {
        assertThrows<IllegalArgumentException> {
            renderer.render(arrayOf(floatArrayOf(1f)), "")
        }
    }

    @Test
    fun `row count preserves aspect ratio with cell correction`() {
        // 1182x250 source at 80 columns and 1.6 cell aspect: 250/1182*80/1.6 = 10.57 -> 11
        assertEquals(11, renderer.rowsFor(1182, 250))
    }

    @Test
    fun `renders the bundled logo end to end`() {
        val art = renderer.renderLogo("gradle")
        val lines = art.trimEnd('\n').lines()
        assertEquals(11, lines.size)
        assertTrue(lines.all { it.length == 80 })
        assertTrue(art.any { it == 'g' })
    }
}
