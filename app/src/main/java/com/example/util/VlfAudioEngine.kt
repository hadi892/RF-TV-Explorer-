package com.example.util

import android.annotation.SuppressLint
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class VlfAudioEngine {
    private val tag = "VlfAudioEngine"

    private var audioRecord: AudioRecord? = null
    private var recordingJob: Job? = null
    private val scope = CoroutineScope(Dispatchers.IO)

    private val _spectrumFlow = MutableStateFlow(FloatArray(512) { -100f })
    val spectrumFlow: StateFlow<FloatArray> = _spectrumFlow

    private val _activeSampleRate = MutableStateFlow(48000)
    val activeSampleRate: StateFlow<Int> = _activeSampleRate

    private val _isRecording = MutableStateFlow(false)
    val isRecording: StateFlow<Boolean> = _isRecording

    private val fftSize = 1024 // Power of 2

    @SuppressLint("MissingPermission")
    fun startSdr(sampleRate: Int = 48000) {
        stopSdr()

        _activeSampleRate.value = sampleRate
        val minBufferSize = AudioRecord.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        )
        val bufferSize = if (minBufferSize > 0) {
            minBufferSize.coerceAtLeast(fftSize * 2)
        } else {
            fftSize * 2
        }

        try {
            audioRecord = AudioRecord(
                MediaRecorder.AudioSource.MIC,
                sampleRate,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
                bufferSize
            )

            if (audioRecord?.state != AudioRecord.STATE_INITIALIZED) {
                Log.e(tag, "AudioRecord could not be initialized")
                return
            }

            audioRecord?.startRecording()
            _isRecording.value = true

            recordingJob = scope.launch {
                val buffer = ShortArray(fftSize)
                while (_isRecording.value) {
                    val record = audioRecord
                    if (record == null || record.state != AudioRecord.STATE_INITIALIZED) break
                    
                    val read = record.read(buffer, 0, fftSize)
                    if (read > 0) {
                        val dbs = FFT.computeMagnitudeDb(buffer, fftSize)
                        _spectrumFlow.value = dbs
                    }
                    delay(30) // Throttle to roughly ~33 FPS for smooth spectrogram updates
                }
            }
        } catch (e: Exception) {
            Log.e(tag, "Error initializing SDR engine: ${e.message}")
            _isRecording.value = false
        }
    }

    fun stopSdr() {
        _isRecording.value = false
        recordingJob?.cancel()
        recordingJob = null
        try {
            audioRecord?.let {
                if (it.recordingState == AudioRecord.RECORDSTATE_RECORDING) {
                    it.stop()
                }
                it.release()
            }
        } catch (e: Exception) {
            Log.e(tag, "Error releasing AudioRecord", e)
        }
        audioRecord = null
    }
}
