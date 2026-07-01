package com.example.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.model.DiagnosticItem
import com.example.model.WifiChannelData
import com.example.util.CameraEmiEngine
import com.example.util.HardwareInspector
import com.example.util.VlfAudioEngine
import com.example.util.WifiEngine
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val context = application.applicationContext
    private val inspector = HardwareInspector(context)
    private val vlfEngine = VlfAudioEngine()
    private val cameraEngine = CameraEmiEngine(context)
    private val wifiEngine = WifiEngine(context)

    // Diagnostics States
    private val _diagnosticItems = MutableStateFlow<List<DiagnosticItem>>(emptyList())
    val diagnosticItems: StateFlow<List<DiagnosticItem>> = _diagnosticItems

    private val _isScanningDiagnostics = MutableStateFlow(false)
    val isScanningDiagnostics: StateFlow<Boolean> = _isScanningDiagnostics

    // VLF SDR States
    val vlfSpectrum: StateFlow<FloatArray> = vlfEngine.spectrumFlow
    val vlfSampleRate: StateFlow<Int> = vlfEngine.activeSampleRate
    val isVlfRunning: StateFlow<Boolean> = vlfEngine.isRecording

    // Camera EMI States
    val emiVariance: StateFlow<Float> = cameraEngine.emiVariance
    val emiMean: StateFlow<Float> = cameraEngine.emiMean
    val emiSpikes: StateFlow<Int> = cameraEngine.emiSpikes
    val isCameraSensing: StateFlow<Boolean> = cameraEngine.isSensing
    val cameraStatus: StateFlow<String> = cameraEngine.statusMessage

    // Wi-Fi RF States
    val wifiChannels: StateFlow<List<WifiChannelData>> = wifiEngine.wifiChannels
    val isWifiScanning: StateFlow<Boolean> = wifiEngine.isScanning
    val wifiStatus: StateFlow<String> = wifiEngine.statusMessage

    init {
        runDiagnostics()
    }

    fun runDiagnostics() {
        if (_isScanningDiagnostics.value) return
        _isScanningDiagnostics.value = true
        viewModelScope.launch {
            val results = inspector.runFullDiagnostic()
            _diagnosticItems.value = results
            _isScanningDiagnostics.value = false
        }
    }

    // VLF SDR Actions
    fun toggleVlf(sampleRate: Int = 48000) {
        if (isVlfRunning.value) {
            vlfEngine.stopSdr()
        } else {
            vlfEngine.startSdr(sampleRate)
        }
    }

    // Camera EMI Actions
    fun toggleCameraSensing() {
        if (isCameraSensing.value) {
            cameraEngine.stopSensing()
        } else {
            cameraEngine.startSensing()
        }
    }

    // Wi-Fi Scanner Actions
    fun triggerWifiScan() {
        wifiEngine.startScan()
    }

    fun toggleWifiScan() {
        if (isWifiScanning.value) {
            wifiEngine.stopScan()
        } else {
            wifiEngine.startScan()
        }
    }

    override fun onCleared() {
        super.onCleared()
        vlfEngine.stopSdr()
        cameraEngine.stopSensing()
        wifiEngine.stopScan()
    }
}
