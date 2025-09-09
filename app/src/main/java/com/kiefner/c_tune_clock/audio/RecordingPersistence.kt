package com.kiefner.c_tune_clock.audio

import android.content.Context
import android.util.Log
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.time.Instant
import org.json.JSONArray
import org.json.JSONObject

/**
 * Minimal WAV writer (PCM16, mono) and JSON sidecar writer.
 * Writes to internal app files dir under `WatnuRecordings/`.
 */
object RecordingPersistence {
    private const val TAG = "RecordingPersistence"

    fun ensureDir(context: Context): File {
        val d = File(context.filesDir, "WatnuRecordings")
        if (!d.exists()) d.mkdirs()
        return d
    }

    /**
     * Write PCM16 samples to a WAV file and create a JSON sidecar with metadata.
     * Uses a temp file with `.tmp` suffix and renames atomically.
     */
    fun persistWavWithSidecar(
        context: Context,
        samples: ShortArray,
        sampleRate: Int,
        preRollSeconds: Int,
        detectedKnocks: List<KnockEvent>
    ): File? {
        val dir = ensureDir(context)
        val ts = Instant.now().toString().replace(':', '-')
        val base = "recording-${ts}"
        val tmpWav = File(dir, "$base.tmp")
        val finalWav = File(dir, "$base.wav")
        val sidecar = File(dir, "$base.json")

        try {
            writeWav(tmpWav, samples, sampleRate)
            // atomic move
            if (tmpWav.exists()) {
                tmpWav.renameTo(finalWav)
            }

            // Build sidecar JSON manually to avoid extra serialization dependencies
            val obj = JSONObject()
            obj.put("fileName", finalWav.name)
            obj.put("filePath", finalWav.absolutePath)
            obj.put("createdAt", Instant.now().toString())
            obj.put("durationSeconds", samples.size / sampleRate)
            obj.put("preRollSeconds", preRollSeconds)
            obj.put("sampleRate", sampleRate)
            obj.put("channels", 1)
            val knocksArray = JSONArray()
            for (k in detectedKnocks) {
                val ko = JSONObject()
                ko.put("timestamp", k.timestamp)
                ko.put("confidence", k.confidence)
                ko.put("type", k.type)
                knocksArray.put(ko)
            }
            obj.put("detectedKnocks", knocksArray)
            sidecar.writeText(obj.toString(2))
            Log.i(TAG, "Persisted ${finalWav.absolutePath} and sidecar ${sidecar.absolutePath}")
            return finalWav
        } catch (e: Exception) {
            Log.e(TAG, "Failed to persist recording: ${e.message}")
            try { if (tmpWav.exists()) tmpWav.delete() } catch (_: Throwable) {}
            return null
        }
    }

    private fun writeWav(file: File, samples: ShortArray, sampleRate: Int) {
        FileOutputStream(file).use { fos ->
            val byteRate = 16 * sampleRate / 8
            val dataSize = samples.size * 2
            val totalSize = 36 + dataSize

            // RIFF header
            fos.write("RIFF".toByteArray())
            fos.write(intToLittleEndian(totalSize))
            fos.write("WAVE".toByteArray())

            // fmt subchunk
            fos.write("fmt ".toByteArray())
            fos.write(intToLittleEndian(16)) // subchunk1Size
            fos.write(shortToLittleEndian(1)) // PCM = 1
            fos.write(shortToLittleEndian(1)) // channels = 1
            fos.write(intToLittleEndian(sampleRate))
            fos.write(intToLittleEndian(byteRate))
            fos.write(shortToLittleEndian(2)) // blockAlign (bytes per sample * channels)
            fos.write(shortToLittleEndian(16)) // bitsPerSample

            // data subchunk
            fos.write("data".toByteArray())
            fos.write(intToLittleEndian(dataSize))

            // write PCM samples as little-endian
            val bb = ByteBuffer.allocate(2)
            bb.order(ByteOrder.LITTLE_ENDIAN)
            for (s in samples) {
                bb.clear()
                bb.putShort(s)
                fos.write(bb.array())
            }
            fos.flush()
        }
    }

    private fun intToLittleEndian(v: Int): ByteArray {
        return byteArrayOf((v and 0xff).toByte(), ((v shr 8) and 0xff).toByte(), ((v shr 16) and 0xff).toByte(), ((v shr 24) and 0xff).toByte())
    }

    private fun shortToLittleEndian(v: Int): ByteArray {
        return byteArrayOf((v and 0xff).toByte(), ((v shr 8) and 0xff).toByte())
    }
}
