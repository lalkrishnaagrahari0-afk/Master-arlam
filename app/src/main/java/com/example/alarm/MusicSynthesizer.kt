package com.example.alarm

import android.content.Context
import com.example.data.model.SoundPreset
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/**
 * Synthesizes original, royalty-free, pleasant melodic WAV loops locally on-device
 * so singing/musical alarms work 100% offline with zero external audio dependencies.
 */
object MusicSynthesizer {

    private const val SAMPLE_RATE = 22050

    suspend fun getOrCreateAudioFile(context: Context, preset: SoundPreset): File? =
        withContext(Dispatchers.IO) {
            if (preset == SoundPreset.CUSTOM) return@withContext null
            val dir = File(context.cacheDir, "alarm_audio").apply { mkdirs() }
            val file = File(dir, "${preset.key}_v1.wav")
            if (file.exists() && file.length() > 1024L) return@withContext file

            val samples = when (preset) {
                SoundPreset.SOFT_MORNING -> synthesizeSoftMorning()
                SoundPreset.MOTIVATIONAL -> synthesizeMotivational()
                SoundPreset.INSTRUMENTAL -> synthesizeInstrumental()
                SoundPreset.RELAXING_BEDTIME -> synthesizeBedtimeLullaby()
                SoundPreset.CUSTOM -> return@withContext null
            }
            writeWav(file, samples, SAMPLE_RATE)
            file
        }

    /**
     * Gentle Himalayan pentatonic morning sunrise melody (flute-like fundamental + soft pad).
     */
    private fun synthesizeSoftMorning(): ShortArray {
        val durationSec = 8.0
        val total = (SAMPLE_RATE * durationSec).toInt()
        val buf = DoubleArray(total)

        // Warm D major pentatonic sunrise motif
        val notes = doubleArrayOf(
            293.66, 369.99, 440.00, 587.33, 554.37, 440.00, 369.99, 440.00,
            293.66, 329.63, 440.00, 587.33, 659.25, 587.33, 440.00, 369.99
        )
        val noteDur = 0.5
        notes.forEachIndexed { idx, freq ->
            addFluteNote(buf, idx * noteDur, noteDur * 1.6, freq, 0.28)
        }
        // Soft drone chord underneath (D3 + A3)
        addPadChord(buf, 0.0, 4.0, doubleArrayOf(146.83, 220.00), 0.09)
        addPadChord(buf, 4.0, 4.0, doubleArrayOf(164.81, 220.00, 293.66), 0.09)
        return toPcm16(buf)
    }

    /**
     * Bright uplifting motivational study melody with crisp marimba rhythm.
     */
    private fun synthesizeMotivational(): ShortArray {
        val durationSec = 6.4
        val total = (SAMPLE_RATE * durationSec).toInt()
        val buf = DoubleArray(total)

        val pattern = doubleArrayOf(
            261.63, 329.63, 392.00, 523.25, 392.00, 523.25, 659.25, 523.25,
            293.66, 349.23, 440.00, 587.33, 440.00, 587.33, 659.25, 587.33,
            329.63, 392.00, 493.88, 659.25, 587.33, 523.25, 440.00, 392.00,
            261.63, 329.63, 392.00, 523.25, 659.25, 523.25, 392.00, 329.63
        )
        val step = 0.2
        pattern.forEachIndexed { idx, freq ->
            addMarimbaNote(buf, idx * step, 0.35, freq, 0.30)
        }
        addPadChord(buf, 0.0, 3.2, doubleArrayOf(130.81, 196.00), 0.08)
        addPadChord(buf, 3.2, 3.2, doubleArrayOf(146.83, 220.00), 0.08)
        return toPcm16(buf)
    }

    /**
     * Clear harmonic acoustic bell instrumental for routine notifications.
     */
    private fun synthesizeInstrumental(): ShortArray {
        val durationSec = 4.8
        val total = (SAMPLE_RATE * durationSec).toInt()
        val buf = DoubleArray(total)

        val bells = listOf(
            0.0 to 523.25,
            0.6 to 659.25,
            1.2 to 783.99,
            1.8 to 659.25,
            2.4 to 587.33,
            3.0 to 739.99,
            3.6 to 880.00,
            4.1 to 783.99
        )
        bells.forEach { (start, freq) ->
            addBellNote(buf, start, 1.1, freq, 0.26)
        }
        return toPcm16(buf)
    }

    /**
     * Slow dreamy bedtime lullaby with soft low-frequency warm chords.
     */
    private fun synthesizeBedtimeLullaby(): ShortArray {
        val durationSec = 9.0
        val total = (SAMPLE_RATE * durationSec).toInt()
        val buf = DoubleArray(total)

        addPadChord(buf, 0.0, 3.2, doubleArrayOf(130.81, 164.81, 196.00), 0.11)
        addPadChord(buf, 3.0, 3.2, doubleArrayOf(110.00, 164.81, 220.00), 0.11)
        addPadChord(buf, 6.0, 3.0, doubleArrayOf(146.83, 174.61, 220.00), 0.11)

        val lullaby = listOf(
            0.0 to 392.00,
            1.0 to 329.63,
            2.0 to 261.63,
            3.0 to 329.63,
            4.0 to 392.00,
            5.0 to 440.00,
            6.0 to 349.23,
            7.2 to 329.63,
            8.0 to 261.63
        )
        lullaby.forEach { (start, freq) ->
            addFluteNote(buf, start, 1.5, freq, 0.16)
        }
        return toPcm16(buf)
    }

    private fun addFluteNote(buf: DoubleArray, startSec: Double, durSec: Double, freq: Double, amp: Double) {
        val start = (startSec * SAMPLE_RATE).toInt()
        val len = (durSec * SAMPLE_RATE).toInt()
        for (i in 0 until len) {
            val idx = start + i
            if (idx >= buf.size) break
            val t = i.toDouble() / SAMPLE_RATE
            val progress = i.toDouble() / len
            val attack = (t / 0.08).coerceAtMost(1.0)
            val release = (1.0 - progress).coerceAtLeast(0.0)
            val vibrato = 1.0 + 0.003 * sin(2.0 * PI * 4.8 * t)
            val wave = sin(2.0 * PI * freq * vibrato * t) + 0.25 * sin(2.0 * PI * freq * 2.0 * t)
            buf[idx] += wave * amp * attack * release * exp(-1.1 * t)
        }
    }

    private fun addMarimbaNote(buf: DoubleArray, startSec: Double, durSec: Double, freq: Double, amp: Double) {
        val start = (startSec * SAMPLE_RATE).toInt()
        val len = (durSec * SAMPLE_RATE).toInt()
        for (i in 0 until len) {
            val idx = start + i
            if (idx >= buf.size) break
            val t = i.toDouble() / SAMPLE_RATE
            val env = (t / 0.008).coerceAtMost(1.0) * exp(-8.5 * t)
            val wave = sin(2.0 * PI * freq * t) + 0.35 * sin(2.0 * PI * freq * 3.0 * t) * exp(-14.0 * t)
            buf[idx] += wave * amp * env
        }
    }

    private fun addBellNote(buf: DoubleArray, startSec: Double, durSec: Double, freq: Double, amp: Double) {
        val start = (startSec * SAMPLE_RATE).toInt()
        val len = (durSec * SAMPLE_RATE).toInt()
        for (i in 0 until len) {
            val idx = start + i
            if (idx >= buf.size) break
            val t = i.toDouble() / SAMPLE_RATE
            val env = (t / 0.012).coerceAtMost(1.0) * exp(-3.2 * t)
            val wave = sin(2.0 * PI * freq * t) +
                0.4 * sin(2.0 * PI * freq * 2.0 * t) * exp(-5.0 * t) +
                0.15 * sin(2.0 * PI * freq * 3.01 * t) * exp(-8.0 * t)
            buf[idx] += wave * amp * env
        }
    }

    private fun addPadChord(buf: DoubleArray, startSec: Double, durSec: Double, freqs: DoubleArray, amp: Double) {
        val start = (startSec * SAMPLE_RATE).toInt()
        val len = (durSec * SAMPLE_RATE).toInt()
        val perFreq = amp / freqs.size.coerceAtLeast(1)
        for (i in 0 until len) {
            val idx = start + i
            if (idx >= buf.size) break
            val t = i.toDouble() / SAMPLE_RATE
            val fadeIn = (t / 0.6).coerceAtMost(1.0)
            val fadeOut = ((durSec - t) / 0.6).coerceIn(0.0, 1.0)
            val env = fadeIn * fadeOut
            var sum = 0.0
            for (f in freqs) {
                sum += sin(2.0 * PI * f * t)
            }
            buf[idx] += sum * perFreq * env
        }
    }

    private fun toPcm16(buf: DoubleArray): ShortArray {
        val out = ShortArray(buf.size)
        for (i in buf.indices) {
            val clamped = buf[i].coerceIn(-0.95, 0.95)
            out[i] = (clamped * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun writeWav(file: File, pcm: ShortArray, sampleRate: Int) {
        val dataSize = pcm.size * 2
        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
            put("RIFF".toByteArray(Charsets.US_ASCII))
            putInt(36 + dataSize)
            put("WAVE".toByteArray(Charsets.US_ASCII))
            put("fmt ".toByteArray(Charsets.US_ASCII))
            putInt(16)
            putShort(1) // PCM
            putShort(1) // Mono
            putInt(sampleRate)
            putInt(sampleRate * 2)
            putShort(2) // block align
            putShort(16) // bits per sample
            put("data".toByteArray(Charsets.US_ASCII))
            putInt(dataSize)
        }
        FileOutputStream(file).use { fos ->
            fos.write(header.array())
            val body = ByteBuffer.allocate(dataSize).order(ByteOrder.LITTLE_ENDIAN)
            for (sample in pcm) body.putShort(sample)
            fos.write(body.array())
        }
    }
}
