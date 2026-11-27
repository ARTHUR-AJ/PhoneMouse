package com.phonemouse.app

import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

/**
 * Estimates frame-to-frame motion the way an optical mouse sensor does, but tuned
 * for a phone camera:
 *  - each frame is shrunk to a [gridWidth] x [gridHeight] grayscale grid by AVERAGING
 *    pixels (not picking one), which removes sensor noise,
 *  - the grid is brightness-normalised so auto-exposure changes don't look like motion,
 *  - block matching (sum of absolute differences) finds the best whole-cell shift,
 *  - parabolic interpolation then refines it to a fraction of a cell (sub-pixel),
 *  - flat/featureless scenes and tiny noise-level results are reported as "no motion".
 *
 * Returned [Delta] values are in grid cells and can be fractional.
 */
class MotionTracker(
    private val gridWidth: Int = 64,
    private val gridHeight: Int = 48,
    private val searchRadius: Int = 6,
    private val minContrast: Float = 4f,   // below this the scene has no texture to track
    private val deadZone: Float = 0.12f    // ignore movement smaller than this (noise)
) {

    data class Delta(val dx: Float, val dy: Float)

    private var previousGrid: IntArray? = null

    fun reset() {
        previousGrid = null
    }

    fun onFrame(
        yPlane: ByteArray,
        srcWidth: Int,
        srcHeight: Int,
        rowStride: Int,
        pixelStride: Int
    ): Delta {
        val grid = downsample(yPlane, srcWidth, srcHeight, rowStride, pixelStride)
        val previous = previousGrid
        previousGrid = grid
        if (previous == null) return Delta(0f, 0f)
        if (contrast(grid) < minContrast) return Delta(0f, 0f)
        return bestShift(previous, grid)
    }

    /** Box-average the frame down to the grid, then subtract the mean brightness. */
    private fun downsample(
        yPlane: ByteArray,
        srcWidth: Int,
        srcHeight: Int,
        rowStride: Int,
        pixelStride: Int
    ): IntArray {
        val out = IntArray(gridWidth * gridHeight)
        val cellW = max(1, srcWidth / gridWidth)
        val cellH = max(1, srcHeight / gridHeight)
        val sampleStep = 2 // read every 2nd pixel in a cell: plenty for averaging, 4x faster

        var total = 0L
        for (gy in 0 until gridHeight) {
            val y0 = gy * cellH
            for (gx in 0 until gridWidth) {
                val x0 = gx * cellW
                var sum = 0
                var n = 0
                var y = y0
                while (y < min(srcHeight, y0 + cellH)) {
                    var x = x0
                    while (x < min(srcWidth, x0 + cellW)) {
                        val index = y * rowStride + x * pixelStride
                        if (index in yPlane.indices) {
                            sum += yPlane[index].toInt() and 0xFF
                            n++
                        }
                        x += sampleStep
                    }
                    y += sampleStep
                }
                val v = if (n > 0) sum / n else 0
                out[gy * gridWidth + gx] = v
                total += v
            }
        }
        val mean = (total / out.size).toInt()
        for (i in out.indices) out[i] -= mean
        return out
    }

    /** Standard deviation of the (mean-removed) grid: how much texture is visible. */
    private fun contrast(grid: IntArray): Float {
        var sq = 0L
        for (v in grid) sq += v.toLong() * v
        return sqrt(sq.toFloat() / grid.size)
    }

    private fun bestShift(previous: IntArray, current: IntArray): Delta {
        val size = 2 * searchRadius + 1
        val scores = FloatArray(size * size) { Float.MAX_VALUE }
        var bestScore = Float.MAX_VALUE
        var bestOx = 0
        var bestOy = 0

        for (oy in -searchRadius..searchRadius) {
            for (ox in -searchRadius..searchRadius) {
                val xStart = max(0, -ox)
                val xEnd = min(gridWidth, gridWidth - ox)
                val yStart = max(0, -oy)
                val yEnd = min(gridHeight, gridHeight - oy)
                if (xEnd <= xStart || yEnd <= yStart) continue

                var sad = 0
                var count = 0
                for (y in yStart until yEnd) {
                    val curRow = y * gridWidth
                    val prevRow = (y + oy) * gridWidth
                    for (x in xStart until xEnd) {
                        sad += abs(current[curRow + x] - previous[prevRow + x + ox])
                        count++
                    }
                }
                val score = sad.toFloat() / count
                scores[(oy + searchRadius) * size + (ox + searchRadius)] = score
                if (score < bestScore) {
                    bestScore = score
                    bestOx = ox
                    bestOy = oy
                }
            }
        }

        // Sub-pixel refinement: fit a parabola through the best score and its two
        // neighbours on each axis. Skipped on the search-window edge.
        var fx = 0f
        var fy = 0f
        val bx = bestOx + searchRadius
        val by = bestOy + searchRadius
        if (bx in 1 until size - 1) {
            fx = parabolicOffset(
                scores[by * size + bx - 1], scores[by * size + bx], scores[by * size + bx + 1]
            )
        }
        if (by in 1 until size - 1) {
            fy = parabolicOffset(
                scores[(by - 1) * size + bx], scores[by * size + bx], scores[(by + 1) * size + bx]
            )
        }

        val dx = bestOx + fx
        val dy = bestOy + fy
        return if (hypot(dx, dy) < deadZone) Delta(0f, 0f) else Delta(dx, dy)
    }

    private fun parabolicOffset(left: Float, center: Float, right: Float): Float {
        if (left == Float.MAX_VALUE || right == Float.MAX_VALUE) return 0f
        val denom = left - 2f * center + right
        if (denom <= 0f) return 0f
        return (0.5f * (left - right) / denom).coerceIn(-0.5f, 0.5f)
    }
}
