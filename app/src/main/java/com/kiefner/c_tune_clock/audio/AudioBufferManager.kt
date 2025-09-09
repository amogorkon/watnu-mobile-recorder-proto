package com.kiefner.c_tune_clock.audio

/**
 * Manages two circular AudioBuffer instances: a short trigger buffer and a longer content buffer.
 */
class AudioBufferManager(
    val sampleRate: Int,
    val triggerSeconds: Int = 10,
    val contentSeconds: Int = 120
) {
    val triggerBuffer: AudioBuffer = AudioBuffer("trigger", sampleRate = sampleRate, capacitySeconds = triggerSeconds)
    val contentBuffer: AudioBuffer = AudioBuffer("content", sampleRate = sampleRate, capacitySeconds = contentSeconds)

    /** Write incoming PCM samples to both buffers. Thread-safe via AudioBuffer synchronization. */
    fun write(samples: ShortArray) {
        // Defensive copy to avoid callers reusing the array after write
        val copy = samples.copyOf()
        triggerBuffer.write(copy)
        contentBuffer.write(copy)
    }

    /**
     * Read the most recent [seconds] seconds from the trigger buffer.
     * Returns chronological samples (oldest first) for the requested window.
     */
    fun readTriggerLastSeconds(seconds: Int): ShortArray {
        val s = seconds.coerceIn(0, triggerBuffer.capacitySamples / sampleRate)
        val startSec = triggerBuffer.capacitySamples / sampleRate - s
        val endSec = triggerBuffer.capacitySamples / sampleRate
        return triggerBuffer.readRange(startSec, endSec)
    }

    /** Return a snapshot of the last [seconds] seconds from the content buffer. */
    fun readContentLastSeconds(seconds: Int): ShortArray {
        val s = seconds.coerceIn(0, contentBuffer.capacitySamples / sampleRate)
        val startSec = contentBuffer.capacitySamples / sampleRate - s
        val endSec = contentBuffer.capacitySamples / sampleRate
        return contentBuffer.readRange(startSec, endSec)
    }
}
