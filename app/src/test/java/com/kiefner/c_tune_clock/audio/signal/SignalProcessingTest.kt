package com.kiefner.c_tune_clock.audio.signal

import org.junit.Assert.*
import org.junit.Test

class SignalProcessingTest {
    @Test
    fun testFrameSignal_basic() {
        val input = ShortArray(16) { i -> (i + 1).toShort() }
        val frames = SignalProcessing.frameSignal(input, frameLength = 8, hopSize = 4)
        // Expect (16 - 8)/4 + 1 = 3 frames
        assertEquals(3, frames.size)
        assertEquals(8, frames[0].size)
        // first frame should contain 1..8
        for (i in 0 until 8) assertEquals((i + 1).toFloat(), frames[0][i], 1e-6f)
    }

    @Test
    fun testPreEmphasis_and_energy() {
        val frame = FloatArray(4) { i -> (i + 1).toFloat() }
        val pre = SignalProcessing.preEmphasis(frame, alpha = 0.5f)
        // pre[0] == 1
        assertEquals(1f, pre[0], 1e-6f)
        // energy of pre should be > 0
        val e = SignalProcessing.frameEnergy(pre)
        assertTrue(e > 0f)
    }

    @Test
    fun testKurtosis() {
        // Uniform values should have low kurtosis
        val frame = FloatArray(100) { 1f }
        val k = SignalProcessing.kurtosis(frame)
        assertTrue(k >= 0f)
    }

    @Test
    fun testBaselineTracker_and_detectionScore() {
        val tracker = SignalProcessing.BaselineTracker(alpha = 0.9f, initial = 1f)
        var bl = tracker.update(2f) // new baseline = 0.9*1 + 0.1*2 = 1.1
        assertEquals(1.1f, bl, 1e-6f)
        val spike = FloatArray(8) { if (it == 3) 100f else 0f }
        val base = tracker.baseline
        val score = SignalProcessing.detectionScore(spike, base)
        assertTrue(score > 1f)
    }
}
