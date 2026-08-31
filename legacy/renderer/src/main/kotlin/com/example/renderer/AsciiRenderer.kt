package com.example.renderer

import com.example.image.LogoImage
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Renders the Gradle logo as ASCII art, painting opaque regions with the
 * characters of a user-supplied string cycled in reading order.
 *
 * @param columns output width in characters
 * @param cellAspect height/width ratio of a terminal cell used for aspect
 *   correction; tuned so the logo stays recognizable at 80 columns
 * @param threshold minimum average opacity for a cell to be painted
 */
class AsciiRenderer(
    private val columns: Int = 80,
    private val cellAspect: Float = 1.6f,
    private val threshold: Float = 0.25f,
) {

    /** Renders the bundled Gradle logo using the characters of [text]. */
    fun renderLogo(text: String): String {
        val logo = LogoImage.load()
        val rows = rowsFor(logo.width, logo.height)
        return render(logo.opacityGrid(columns, rows), text)
    }

    /** Number of output rows preserving the source aspect ratio at [columns] wide. */
    fun rowsFor(sourceWidth: Int, sourceHeight: Int): Int {
        require(sourceWidth > 0 && sourceHeight > 0) {
            "Source dimensions must be positive: ${sourceWidth}x$sourceHeight"
        }
        return max(1, (sourceHeight.toFloat() / sourceWidth * columns / cellAspect).roundToInt())
    }

    /**
     * Renders an opacity [grid] (values in 0..1, indexed `[row][column]`),
     * emitting the characters of [text] cycled across cells at or above the
     * opacity threshold and spaces elsewhere.
     */
    fun render(grid: Array<FloatArray>, text: String): String {
        require(text.isNotEmpty()) { "Text must not be empty" }
        var index = 0
        return buildString {
            for (row in grid) {
                for (opacity in row) {
                    if (opacity >= threshold) {
                        append(text[index % text.length])
                        index++
                    } else {
                        append(' ')
                    }
                }
                append('\n')
            }
        }
    }
}
