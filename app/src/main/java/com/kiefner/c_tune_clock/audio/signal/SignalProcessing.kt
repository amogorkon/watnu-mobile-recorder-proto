package com.kiefner.c_tune_clock.audio.signal

/** Frame extraction, pre-emphasis, energy, kurtosis and baseline tracker utilities.
 * These are small, dependency-free helpers intended for unit testing and as a
 * basis for the KnockDetector pipeline described in the specs.
 */
object SignalProcessing {
    fun frameSignal(input: ShortArray, frameLength: Int, hopSize: Int): Array<FloatArray> {
        if (frameLength <= 0 || hopSize <= 0) return arrayOf()
        if (input.size < frameLength) return arrayOf()
        val frames = ArrayList<FloatArray>()
        var offset = 0
        while (offset + frameLength <= input.size) {
            val frame = FloatArray(frameLength)
            var i = 0
            while (i < frameLength) {
                frame[i] = input[offset + i].toFloat()
                i++
            }
            frames.add(frame)
            offset += hopSize
        }
        return frames.toTypedArray()
    }

    fun preEmphasis(frame: FloatArray, alpha: Float = 0.97f): FloatArray {
        val out = FloatArray(frame.size)
        if (frame.isEmpty()) return out
        out[0] = frame[0]
        for (i in 1 until frame.size) {
            out[i] = frame[i] - alpha * frame[i - 1]
        }
        return out
    }

    fun frameEnergy(frame: FloatArray): Float {
        if (frame.isEmpty()) return 0f
        var s = 0.0
        for (v in frame) {
            val f = v.toDouble()
            s += f * f
        }
        return (s / frame.size).toFloat()
    }

    fun kurtosis(frame: FloatArray): Float {
        val n = frame.size
        if (n < 2) return 0f
        var sum = 0.0
        for (v in frame) sum += v
        val mean = sum / n
        var m2 = 0.0
        var m4 = 0.0
        for (v in frame) {
            val d = v - mean
            val d2 = d * d
            m2 += d2
            m4 += d2 * d2
        }
        m2 /= n
        m4 /= n
        if (m2 <= 1e-12) return 0f
        val kurt = m4 / (m2 * m2)
        return kurt.toFloat()
    }

    class BaselineTracker(private val alpha: Float = 0.99f, initial: Float = 1e-6f) {
        var baseline: Float = initial
            private set

        fun update(value: Float): Float {
            baseline = alpha * baseline + (1 - alpha) * value
            return baseline
        }
    }

    fun detectionScore(frame: FloatArray, baseline: Float, weightEnergy: Float = 0.7f, weightKurtosis: Float = 0.3f): Float {
        val eps = 1e-9f
        val energy = frameEnergy(frame)
        val energyNorm = energy / (baseline + eps)
        val k = kurtosis(frame)
        return weightEnergy * energyNorm + weightKurtosis * k
    }
}
