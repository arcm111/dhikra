package io.github.arcm111.dhikra.recitation

import kotlin.math.abs

/** A part of a sound: its [samples], the first of them the [from]th of the whole. */
class SoundPart(val samples: FloatArray, val from: Long) {
    val to: Long get() = from + samples.size
}

/** The last seconds of a stereo sound, taken as one channel to recognise. Thread-safe. */
class StereoWindow(private val capacity: Int) {
    private val left = FloatArray(capacity)
    private val right = FloatArray(capacity)
    private var written = 0L

    /** Adds [samples] (left and right in turn, [count] in all). */
    @Synchronized
    fun add(samples: ShortArray, count: Int) {
        for (i in 0 until count / 2) {
            val at = (written % capacity).toInt()
            left[at] = samples[2 * i] / 32768f
            right[at] = samples[2 * i + 1] / 32768f
            written++
        }
    }

    /** The loudest of the last [length] samples (0: not a sound). */
    @Synchronized
    fun peak(length: Int): Float {
        var peak = 0f
        forLast(length) { at -> peak = maxOf(peak, abs(left[at]), abs(right[at])) }
        return peak
    }

    /**
     * The last [length] samples (or as many as there are), both channels mixed — or the louder one
     * alone, when they cancel each other out: some recitations are recorded so, and mixed they are
     * next to silent.
     */
    @Synchronized
    fun last(length: Int): SoundPart {
        val out = FloatArray(minOf(length.toLong(), written, capacity.toLong()).toInt())
        var n = 0
        var mixed = 0.0; var l = 0.0; var r = 0.0
        forLast(out.size) { at ->
            val m = (left[at] + right[at]) / 2
            out[n++] = m
            mixed += m * m; l += left[at] * left[at]; r += right[at] * right[at]
        }
        if (mixed < CANCELLED * maxOf(l, r)) {
            val louder = if (l >= r) left else right
            n = 0
            forLast(out.size) { at -> out[n++] = louder[at] }
        }
        return SoundPart(out, written - out.size)
    }

    /** The samples heard so far. */
    @get:Synchronized
    val heard: Long get() = written

    private inline fun forLast(length: Int, action: (Int) -> Unit) {
        val count = minOf(length.toLong(), written, capacity.toLong())
        for (i in written - count until written) action((i % capacity).toInt())
    }

    private companion object { const val CANCELLED = 0.25 }
}
