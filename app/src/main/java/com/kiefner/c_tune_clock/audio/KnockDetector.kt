package com.kiefner.c_tune_clock.audio

import android.os.Handler
import android.os.Looper
import android.util.Log
import com.kiefner.c_tune_clock.audio.signal.SignalProcessing

/**
 * Simple periodic detector that reads the last N seconds from the trigger buffer and computes a score.
 * On score above threshold it invokes the provided callback with a KnockEvent.
 */
class KnockDetector(
    private val bufferManager: AudioBufferManager,
    private val checkIntervalMs: Long = 200,
    private val windowSeconds: Int = 1,
    private val threshold: Float = 10.0f
) {
    private val handler = Handler(Looper.getMainLooper())
    private var running = false
    private val TAG = "KnockDetector"
    var onKnock: ((KnockEvent) -> Unit)? = null

    private val task = object : Runnable {
        override fun run() {
            try {
                val samples = bufferManager.readTriggerLastSeconds(windowSeconds)
                if (samples.isNotEmpty()) {
                    // convert shorts to float array for processing
                    val frames = SignalProcessing.frameSignal(samples, frameLength = samples.size, hopSize = samples.size)
                    if (frames.isNotEmpty()) {
                        val frame = frames[0]
                        val baseline = 1f // simple static baseline for now; could be a running tracker
                        val score = SignalProcessing.detectionScore(frame, baseline)
                        Log.d(TAG, "detector score=$score")
                        if (score >= threshold) {
                            val event = KnockEvent(timestamp = java.time.Instant.now().toString(), confidence = score, type = "single")
                            onKnock?.invoke(event)
                        }
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "error in detector: ${e.message}")
            } finally {
                if (running) handler.postDelayed(this, checkIntervalMs)
            }
        }
    }

    fun start() {
        if (running) return
        running = true
        handler.post(task)
    }

    fun stop() {
        running = false
        handler.removeCallbacks(task)
    }
}
