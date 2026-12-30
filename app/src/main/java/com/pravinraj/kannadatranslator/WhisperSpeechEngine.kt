package com.pravinraj.kannadatranslator

import android.content.Context
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import dev.ffmpegkit.whisper.Whisper
import dev.ffmpegkit.whisper.WhisperConfig
import dev.ffmpegkit.whisper.WhisperModel
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.util.concurrent.atomic.AtomicBoolean
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Offline utterance recognizer for Tamil and Kannada.
 * Audio is captured locally as PCM16/16kHz/mono, transcribed with Whisper,
 * and the temporary WAV is deleted in every completion path.
 */
class WhisperSpeechEngine(
    context: Context,
    private val onState: (String) -> Unit,
    private val onText: (TalkLanguage, String) -> Unit,
    private val onError: (String) -> Unit
) {
    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val modelFile = File(appContext.filesDir, "whisper/ggml-base.bin")
    private var model: WhisperModel? = null
    private var captureJob: Job? = null
    private var recorder: AudioRecord? = null
    private val running = AtomicBoolean(false)
    private val sampleRate = 16_000

    suspend fun prepare(onProgress: (Int) -> Unit = {}) {
        if (!modelFile.exists() || modelFile.length() < 100_000_000L) {
            withContext(Dispatchers.IO) {
                modelFile.parentFile?.mkdirs()
                val partial = File(modelFile.parentFile, "ggml-base.bin.part")
                val connection = (URL(MODEL_URL).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 20_000
                    readTimeout = 60_000
                    instanceFollowRedirects = true
                }
                try {
                    connection.connect()
                    if (connection.responseCode !in 200..299) {
                        throw IllegalStateException("Whisper model download failed: HTTP ${connection.responseCode}")
                    }
                    val total = connection.contentLengthLong
                    connection.inputStream.use { input ->
                        FileOutputStream(partial).use { output ->
                            val buffer = ByteArray(64 * 1024)
                            var downloaded = 0L
                            while (true) {
                                val count = input.read(buffer)
                                if (count < 0) break
                                output.write(buffer, 0, count)
                                downloaded += count
                                if (total > 0) onProgress(((downloaded * 100) / total).toInt().coerceIn(0, 100))
                            }
                        }
                    }
                    // Hugging Face may report a different transfer length for Xet/CDN
                    // responses. Validate the complete model by its official SHA-256,
                    // not by a hard-coded Content-Length value.
                    if (partial.length() < MIN_MODEL_SIZE_BYTES) {
                        throw IllegalStateException("Whisper model download is incomplete. Please retry.")
                    }
                    val digest = MessageDigest.getInstance("SHA-256")
                    partial.inputStream().use { input ->
                        val buffer = ByteArray(64 * 1024)
                        while (true) {
                            val count = input.read(buffer)
                            if (count < 0) break
                            digest.update(buffer, 0, count)
                        }
                    }
                    val actualSha256 = digest.digest().joinToString("") { "%02x".format(it) }
                    if (!actualSha256.equals(MODEL_SHA256, ignoreCase = true)) {
                        throw IllegalStateException("Whisper model verification failed. Please retry.")
                    }
                    if (!partial.renameTo(modelFile)) throw IllegalStateException("Could not save Whisper model.")
                } finally {
                    connection.disconnect()
                    partial.delete()
                }
            }
        }
        if (model == null) model = Whisper.loadModel(appContext, modelFile.absolutePath)
    }

    fun start() {
        if (!running.compareAndSet(false, true)) return
        captureJob = scope.launch {
            try {
                if (model == null) prepare()
                captureLoop()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                running.set(false)
                onError(error.localizedMessage ?: "Offline speech recognition failed.")
            }
        }
    }

    private suspend fun captureLoop() {
        val minBuffer = AudioRecord.getMinBufferSize(
            sampleRate, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT
        )
        if (minBuffer <= 0) throw IllegalStateException("This device does not support 16 kHz microphone capture.")
        val audio = AudioRecord(
            MediaRecorder.AudioSource.VOICE_RECOGNITION,
            sampleRate,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT,
            maxOf(minBuffer, sampleRate * 2)
        )
        if (audio.state != AudioRecord.STATE_INITIALIZED) {
            audio.release()
            throw IllegalStateException("Could not initialize the microphone.")
        }
        recorder = audio
        val frame = ShortArray(1_600) // 100 ms
        val utterance = ArrayList<Short>(sampleRate * 12)
        val preRoll = ArrayDeque<Short>(sampleRate / 2)
        var speechStarted = false
        var silentFrames = 0
        var speechFrames = 0
        var noiseRms = 90.0
        onState("Listening")
        audio.startRecording()
        try {
            while (running.get()) {
                val count = audio.read(frame, 0, frame.size)
                if (count == AudioRecord.ERROR_INVALID_OPERATION || count == AudioRecord.ERROR_BAD_VALUE) {
                    throw IllegalStateException("Microphone read failed ($count). Check microphone permission and try again.")
                }
                if (count <= 0) continue
                var energy = 0.0
                for (i in 0 until count) energy += frame[i].toDouble() * frame[i].toDouble()
                val rms = kotlin.math.sqrt(energy / count)
                // Adapt to quiet microphones and background noise instead of relying
                // on one fixed RMS threshold for every phone and environment.
                val threshold = maxOf(220.0, noiseRms * 2.4)
                val voice = rms > threshold
                if (!speechStarted) {
                    if (voice) {
                        speechStarted = true
                        speechFrames = 1
                        silentFrames = 0
                        while (preRoll.isNotEmpty()) utterance.add(preRoll.removeFirst())
                    } else {
                        noiseRms = (noiseRms * 0.92) + (rms * 0.08)
                        for (i in 0 until count) {
                            preRoll.addLast(frame[i])
                            if (preRoll.size > sampleRate / 2) preRoll.removeFirst()
                        }
                    }
                } else if (voice) {
                    speechFrames++
                    silentFrames = 0
                } else {
                    silentFrames++
                }
                if (speechStarted) for (i in 0 until count) utterance.add(frame[i])
                val maxSamples = sampleRate * 14
                if (speechStarted && ((silentFrames >= 7 && speechFrames >= 2) || utterance.size >= maxSamples)) {
                    val samples = utterance.toShortArray()
                    utterance.clear()
                    preRoll.clear()
                    speechStarted = false
                    silentFrames = 0
                    speechFrames = 0
                    if (samples.size >= sampleRate / 2) transcribe(samples)
                    if (running.get()) onState("Listening")
                }
            }
        } finally {
            try { audio.stop() } catch (_: Exception) {}
            audio.release()
            recorder = null
        }
    }

    private suspend fun transcribe(samples: ShortArray) {
        onState("Transcribing offline")
        val wav = File(appContext.cacheDir, "utterance-${System.nanoTime()}.wav")
        try {
            withContext(Dispatchers.IO) {
                FileOutputStream(wav).use { out ->
                    val dataBytes = samples.size * 2
                    out.write("RIFF".toByteArray(Charsets.US_ASCII))
                    writeInt(out, 36 + dataBytes)
                    out.write("WAVEfmt ".toByteArray(Charsets.US_ASCII))
                    writeInt(out, 16)
                    writeShort(out, 1)
                    writeShort(out, 1)
                    writeInt(out, sampleRate)
                    writeInt(out, sampleRate * 2)
                    writeShort(out, 2)
                    writeShort(out, 16)
                    out.write("data".toByteArray(Charsets.US_ASCII))
                    writeInt(out, dataBytes)
                    samples.forEach { writeShort(out, it.toInt()) }
                }
            }
            val result = Whisper.transcribe(
                model ?: throw IllegalStateException("Whisper model is not loaded."),
                wav.absolutePath,
                WhisperConfig(language = "auto", threads = 4)
            )
            val transcript = result.text.trim()
            val language = detectScript(transcript)
            if (transcript.isNotBlank() && language != null) {
                onText(language, transcript)
            } else if (transcript.isNotBlank()) {
                onError("Speech was detected, but the language was unclear. Please speak one full sentence.")
            } else {
                onState("No speech recognised — keep speaking")
            }
        } finally {
            wav.delete()
        }
    }

    fun stop() {
        running.set(false)
        try { recorder?.stop() } catch (_: Exception) {}
        captureJob?.cancel()
        captureJob = null
    }

    fun release() {
        stop()
        scope.cancel()
        model?.let { Whisper.releaseModel(it) }
        model = null
    }

    private fun detectScript(text: String): TalkLanguage? {
        var tamil = 0
        var kannada = 0
        var otherLetters = 0
        text.codePoints().forEach { cp ->
            if (Character.isLetter(cp)) {
                when (cp) {
                    in 0x0B80..0x0BFF -> tamil++
                    in 0x0C80..0x0CFF -> kannada++
                    else -> otherLetters++
                }
            }
        }
        // Do not label Arabic/Latin/other-script hallucinations as Tamil or Kannada.
        // Mixed-script and uncertain output is rejected instead of polluting history.
        if (otherLetters > 0 || (tamil > 0 && kannada > 0)) return null
        return when {
            tamil >= 2 -> TalkLanguage.TAMIL
            kannada >= 2 -> TalkLanguage.KANNADA
            else -> null
        }
    }

    private fun writeInt(out: FileOutputStream, value: Int) {
        out.write(value and 0xff); out.write((value shr 8) and 0xff)
        out.write((value shr 16) and 0xff); out.write((value shr 24) and 0xff)
    }

    private fun writeShort(out: FileOutputStream, value: Int) {
        out.write(value and 0xff); out.write((value shr 8) and 0xff)
    }

    companion object {
        // Canonical multilingual base model from the upstream whisper.cpp model repository.
        private const val MODEL_URL = "https://huggingface.co/ggerganov/whisper.cpp/resolve/main/ggml-base.bin"
        private const val MIN_MODEL_SIZE_BYTES = 100_000_000L
        private const val MODEL_SHA256 = "60ed5bc3dd14eea856493d334349b405782ddcaf0028d4b5df4088345fba2efe"
    }
}
