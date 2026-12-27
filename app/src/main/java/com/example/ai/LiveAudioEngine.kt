package com.example.ai

import android.annotation.SuppressLint
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.AudioTrack
import android.media.MediaRecorder
import android.media.audiofx.AcousticEchoCanceler
import android.media.audiofx.NoiseSuppressor
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.sqrt

private const val TAG = "LiveAudioEngine"

/**
 * Full-duplex PCM audio streaming engine for Gemini Live API:
 * - Captures 16 kHz mono 16-bit PCM from the microphone with hardware AEC + NS when available.
 * - Plays back 24 kHz mono 16-bit PCM streamed directly from Gemini Live in real time.
 * - Exposes smoothed real-time RMS audio levels for both mic and Koda playback to drive the UI waveform.
 */
class LiveAudioEngine {

    companion object {
        const val CAPTURE_SAMPLE_RATE = 16_000
        const val PLAYBACK_SAMPLE_RATE = 24_000
        private const val CHUNK_MS = 100
        private const val CAPTURE_CHUNK_BYTES = (CAPTURE_SAMPLE_RATE * 2 * CHUNK_MS) / 1000 // 3200 bytes
    }

    private var audioRecord: AudioRecord? = null
    private var echoCanceler: AcousticEchoCanceler? = null
    private var noiseSuppressor: NoiseSuppressor? = null
    private var captureJob: Job? = null

    private var audioTrack: AudioTrack? = null
    private val playbackLock = Any()

    private val micMuted = AtomicBoolean(false)
    private val playbackMuted = AtomicBoolean(false)

    private val _micLevel = MutableStateFlow(0f)
    val micLevel: StateFlow<Float> = _micLevel.asStateFlow()

    private val _outputLevel = MutableStateFlow(0f)
    val outputLevel: StateFlow<Float> = _outputLevel.asStateFlow()

    fun setMicMuted(muted: Boolean) {
        micMuted.set(muted)
        if (muted) _micLevel.value = 0f
    }

    fun setPlaybackMuted(muted: Boolean) {
        playbackMuted.set(muted)
        if (muted) {
            flushPlayback()
            _outputLevel.value = 0f
        }
    }

    fun startPlayback(sampleRate: Int = PLAYBACK_SAMPLE_RATE) {
        synchronized(playbackLock) {
            if (audioTrack != null) return
            val minBuf = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(sampleRate / 5 * 2)

            val track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(minBuf * 2)
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()

            track.play()
            audioTrack = track
            Log.d(TAG, "AudioTrack started at ${sampleRate}Hz (buffer=${minBuf * 2}B)")
        }
    }

    fun writePlaybackPcm(pcmBytes: ByteArray) {
        if (pcmBytes.isEmpty() || playbackMuted.get()) return
        val rms = computeNormalizedRms(pcmBytes, pcmBytes.size)
        _outputLevel.value = _outputLevel.value * 0.35f + rms * 0.65f

        synchronized(playbackLock) {
            val track = audioTrack ?: run {
                startPlayback()
                audioTrack
            } ?: return
            if (track.playState != AudioTrack.PLAYSTATE_PLAYING) {
                runCatching { track.play() }
            }
            track.write(pcmBytes, 0, pcmBytes.size, AudioTrack.WRITE_BLOCKING)
        }
    }

    fun decayOutputLevel() {
        _outputLevel.value = (_outputLevel.value * 0.5f).let { if (it < 0.02f) 0f else it }
    }

    fun flushPlayback() {
        synchronized(playbackLock) {
            val track = audioTrack ?: return
            runCatching {
                if (track.playState == AudioTrack.PLAYSTATE_PLAYING) {
                    track.pause()
                }
                track.flush()
                track.play()
            }
            _outputLevel.value = 0f
        }
    }

    @SuppressLint("MissingPermission")
    fun startCapture(
        scope: CoroutineScope,
        onPcmChunk: suspend (ByteArray) -> Unit
    ): Boolean {
        stopCapture()
        val minBuf = AudioRecord.getMinBufferSize(
            CAPTURE_SAMPLE_RATE,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        )
        if (minBuf <= 0) {
            Log.e(TAG, "Invalid AudioRecord minBufferSize: $minBuf")
            return false
        }

        val bufferSize = (minBuf * 2).coerceAtLeast(CAPTURE_CHUNK_BYTES * 2)
        val record = try {
            AudioRecord(
                MediaRecorder.AudioSource.VOICE_COMMUNICATION,
                CAPTURE_SAMPLE_RATE,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
                bufferSize
            )
        } catch (e: Exception) {
            Log.e(TAG, "Failed to construct AudioRecord", e)
            return false
        }

        if (record.state != AudioRecord.STATE_INITIALIZED) {
            Log.e(TAG, "AudioRecord failed to initialize")
            record.release()
            return false
        }

        // Attach hardware echo cancellation & noise suppression so Koda's playback doesn't echo back.
        val sessionId = record.audioSessionId
        if (AcousticEchoCanceler.isAvailable()) {
            echoCanceler = runCatching {
                AcousticEchoCanceler.create(sessionId)?.apply { enabled = true }
            }.getOrNull()
        }
        if (NoiseSuppressor.isAvailable()) {
            noiseSuppressor = runCatching {
                NoiseSuppressor.create(sessionId)?.apply { enabled = true }
            }.getOrNull()
        }

        audioRecord = record
        return try {
            record.startRecording()
            captureJob = scope.launch(Dispatchers.IO) {
                val readBuffer = ByteArray(CAPTURE_CHUNK_BYTES)
                while (currentCoroutineContext().isActive) {
                    val bytesRead = record.read(readBuffer, 0, readBuffer.size)
                    if (bytesRead <= 0) continue

                    if (micMuted.get()) {
                        _micLevel.value = 0f
                        continue
                    }

                    val rms = computeNormalizedRms(readBuffer, bytesRead)
                    _micLevel.value = _micLevel.value * 0.4f + rms * 0.6f

                    val chunk = readBuffer.copyOf(bytesRead)
                    try {
                        onPcmChunk(chunk)
                    } catch (e: Exception) {
                        Log.w(TAG, "Failed to dispatch PCM chunk: ${e.message}")
                    }
                }
            }
            Log.d(TAG, "AudioRecord streaming started at ${CAPTURE_SAMPLE_RATE}Hz")
            true
        } catch (e: Exception) {
            Log.e(TAG, "Failed to start AudioRecord recording", e)
            stopCapture()
            false
        }
    }

    fun stopCapture() {
        captureJob?.cancel()
        captureJob = null
        echoCanceler?.release()
        echoCanceler = null
        noiseSuppressor?.release()
        noiseSuppressor = null
        audioRecord?.let { rec ->
            runCatching {
                if (rec.recordingState == AudioRecord.RECORDSTATE_RECORDING) {
                    rec.stop()
                }
            }
            runCatching { rec.release() }
        }
        audioRecord = null
        _micLevel.value = 0f
    }

    fun stopPlayback() {
        synchronized(playbackLock) {
            audioTrack?.let { track ->
                runCatching {
                    if (track.playState == AudioTrack.PLAYSTATE_PLAYING) {
                        track.stop()
                    }
                }
                runCatching { track.release() }
            }
            audioTrack = null
            _outputLevel.value = 0f
        }
    }

    fun stopAll() {
        stopCapture()
        stopPlayback()
    }

    private fun computeNormalizedRms(pcm: ByteArray, length: Int): Float {
        if (length < 2) return 0f
        var sumSq = 0.0
        val sampleCount = length / 2
        var i = 0
        while (i + 1 < length) {
            val lo = pcm[i].toInt() and 0xFF
            val hi = pcm[i + 1].toInt()
            val sample = (hi shl 8) or lo
            val normalized = sample / 32768.0
            sumSq += normalized * normalized
            i += 2
        }
        val rms = sqrt(sumSq / sampleCount.coerceAtLeast(1))
        return (rms * 3.8).toFloat().coerceIn(0f, 1f)
    }
}
