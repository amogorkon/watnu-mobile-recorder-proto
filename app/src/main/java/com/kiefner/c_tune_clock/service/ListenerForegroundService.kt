package com.kiefner.c_tune_clock.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.os.Build
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.os.IBinder
import android.util.Log
import androidx.core.app.NotificationCompat
import com.kiefner.c_tune_clock.audio.AudioBufferManager
import com.kiefner.c_tune_clock.audio.KnockDetector
import androidx.core.content.ContextCompat

class ListenerForegroundService : Service() {

    companion object {
        const val ACTION_START = "com.kiefner.c_tune_clock.action.START"
        const val ACTION_STOP = "com.kiefner.c_tune_clock.action.STOP"
        private const val CHANNEL_ID = "listener_service_channel"
        private const val NOTIF_ID = 1001
    }

    override fun onBind(intent: Intent?): IBinder? {
        return null
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val action = intent?.action
        when (action) {
            ACTION_START -> startAsForeground()
            ACTION_STOP -> stopSelf()
            else -> {
                // No-op
            }
        }
        return START_STICKY
    }

    private fun startAsForeground() {
        createChannelIfNeeded()
        val notif: Notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("Listening")
            .setContentText("Tap to manage recording")
            .setSmallIcon(android.R.drawable.ic_btn_speak_now)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()

        ContextCompat.startForegroundService(this, Intent())
        startForeground(NOTIF_ID, notif)
        // Start simple audio capture to validate microphone and permission flows.
        startAudioCaptureIfPossible()
    }

    // Audio capture fields
    private var audioRecord: AudioRecord? = null
    private var audioThread: Thread? = null
    private val TAG = "ListenerForegroundService"
    private var audioBufferManager: AudioBufferManager? = null
    private var knockDetector: KnockDetector? = null

    private fun startAudioCaptureIfPossible() {
        // Check permission (service context) - if not granted, skip starting audio.
        val hasPerm = checkSelfPermission(android.Manifest.permission.RECORD_AUDIO) == android.content.pm.PackageManager.PERMISSION_GRANTED
        if (!hasPerm) {
            Log.w(TAG, "RECORD_AUDIO permission not granted; skipping audio capture")
            return
        }

        // Configure AudioRecord for simple mono 16-bit PCM at 16kHz (reasonable for knocks)
        val sampleRate = 16000
        val channelConfig = AudioFormat.CHANNEL_IN_MONO
        val audioFormat = AudioFormat.ENCODING_PCM_16BIT
        val minBuf = AudioRecord.getMinBufferSize(sampleRate, channelConfig, audioFormat)
        if (minBuf == AudioRecord.ERROR || minBuf == AudioRecord.ERROR_BAD_VALUE) {
            Log.e(TAG, "Invalid min buffer size: $minBuf")
            return
        }

        try {
            audioRecord = AudioRecord(
                MediaRecorder.AudioSource.MIC,
                sampleRate,
                channelConfig,
                audioFormat,
                minBuf * 2
            )
            audioRecord?.startRecording()
            // create buffer manager lazily
            audioBufferManager = AudioBufferManager(sampleRate = sampleRate)

            audioThread = Thread {
                val buffer = ShortArray(minBuf / 2)
                while (audioRecord != null && audioRecord?.recordingState == AudioRecord.RECORDSTATE_RECORDING) {
                    val read = audioRecord?.read(buffer, 0, buffer.size) ?: 0
                    if (read > 0) {
                        if (read < buffer.size) {
                            val slice = buffer.copyOf(read)
                            audioBufferManager?.write(slice)
                        } else {
                            audioBufferManager?.write(buffer)
                        }
                    }
                    // Brief sleep to avoid tight loop if read returns 0
                    if (read <= 0) Thread.sleep(10)
                }
            }
            // start detector that reads trigger buffer
            knockDetector = KnockDetector(audioBufferManager!!)
            knockDetector?.onKnock = { event ->
                Log.i(TAG, "Knock detected: ${event.type} score=${event.confidence}")
                // If confidence high enough, finalize and persist the recent content buffer
                try {
                    val confThreshold = 12.0f
                    if (event.confidence >= confThreshold) {
                        val samples = audioBufferManager?.readContentLastSeconds(30) ?: ShortArray(0)
                        if (samples.isNotEmpty()) {
                            // persist on background thread
                            Thread {
                                val saved = com.kiefner.c_tune_clock.audio.RecordingPersistence.persistWavWithSidecar(
                                    this@ListenerForegroundService,
                                    samples,
                                    /* sampleRate = */ 16000,
                                    /* preRollSeconds = */ 120,
                                    /* detectedKnocks = */ listOf(event)
                                )
                                if (saved != null) Log.i(TAG, "Saved recording: ${saved.absolutePath}")
                            }.start()
                        }
                    }
                } catch (e: Exception) {
                    Log.e(TAG, "Error while persisting recording: ${e.message}")
                }
            }
            knockDetector?.start()
            audioThread?.start()
            Log.i(TAG, "Audio capture started")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to start AudioRecord: ${e.message}")
            audioRecord?.release()
            audioRecord = null
        }
    }

    private fun stopAudioCapture() {
        try {
            audioRecord?.stop()
        } catch (ignored: Exception) {
        }
        try {
            audioRecord?.release()
        } catch (ignored: Exception) {
        }
        audioRecord = null
        try {
            audioThread?.join(200)
        } catch (ignored: Exception) {
        }
        audioThread = null
        knockDetector?.stop()
        knockDetector = null
        Log.i(TAG, "Audio capture stopped")
    }

    private fun createChannelIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(NotificationManager::class.java)
            val ch = NotificationChannel(CHANNEL_ID, "Listener Service", NotificationManager.IMPORTANCE_LOW)
            nm.createNotificationChannel(ch)
        }
    }

    override fun onDestroy() {
        stopAudioCapture()
        super.onDestroy()
    }
}
