package io.github.arcm111.dhikra.recitation

import kotlin.math.sqrt

/** Tells the voice from its pauses, a tenth of a second at a time: next to its loudest of the last seconds. */
class Loudness {
    private val last = FloatArray(50)
    private var count = 0

    /** Whether [samples] (left and right in turn, [size] in all) are quiet. */
    fun quiet(samples: ShortArray, size: Int): Boolean {
        var left = 0.0
        var right = 0.0
        for (i in 0 until size / 2) {
            val l = samples[2 * i] / 32768.0
            val r = samples[2 * i + 1] / 32768.0
            left += l * l
            right += r * r
        }
        return quiet(sqrt(maxOf(left, right) / maxOf(1, size / 2)).toFloat())
    }

    /** Whether a sound of this [level] is quiet. */
    fun quiet(level: Float): Boolean {
        val loudest = last.max()
        last[count++ % last.size] = level
        return level < SILENCE || level < loudest * QUIET
    }

    private companion object {
        const val SILENCE = 0.0005f
        const val QUIET = 0.2f
    }
}
