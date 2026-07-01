package com.example.util

import android.annotation.SuppressLint
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.wifi.WifiManager
import android.util.Log
import com.example.model.WifiChannelData
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

class WifiEngine(private val context: Context) {
    private val tag = "WifiEngine"
    private val wifiManager = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager

    private val _wifiChannels = MutableStateFlow<List<WifiChannelData>>(emptyList())
    val wifiChannels: StateFlow<List<WifiChannelData>> = _wifiChannels

    private val _isScanning = MutableStateFlow(false)
    val isScanning: StateFlow<Boolean> = _isScanning

    private val _statusMessage = MutableStateFlow("Offline")
    val statusMessage: StateFlow<String> = _statusMessage

    private val scanReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == WifiManager.SCAN_RESULTS_AVAILABLE_ACTION) {
                updateScanResults()
            }
        }
    }

    fun startScan() {
        if (wifiManager == null) {
            _statusMessage.value = "Error: Wi-Fi driver unavailable"
            return
        }

        if (!wifiManager.isWifiEnabled) {
            _statusMessage.value = "Wi-Fi is Disabled (Enable to scan)"
            return
        }

        _isScanning.value = true
        _statusMessage.value = "Listening to Wi-Fi beacons..."

        try {
            context.registerReceiver(
                scanReceiver,
                IntentFilter(WifiManager.SCAN_RESULTS_AVAILABLE_ACTION)
            )

            // Try triggering an active channel probe
            val success = wifiManager.startScan()
            if (!success) {
                // Throttled by OS: read the cached cache immediately
                _statusMessage.value = "Coarse Scan (Active probe throttled by OS)"
                updateScanResults()
            }
        } catch (e: Exception) {
            Log.e(tag, "Failed to start active Wi-Fi scan: ${e.message}")
            _statusMessage.value = "Permission Blocked (Needs Location)"
            _isScanning.value = false
            updateScanResults() // Attempt reading cached records
        }
    }

    fun stopScan() {
        _isScanning.value = false
        try {
            context.unregisterReceiver(scanReceiver)
        } catch (e: Exception) {}
    }

    @SuppressLint("MissingPermission")
    private fun updateScanResults() {
        val manager = wifiManager ?: return
        try {
            val results = manager.scanResults
            if (results.isNullOrEmpty()) {
                if (_statusMessage.value.startsWith("Listening")) {
                    _statusMessage.value = "No active APs detected in range."
                }
                return
            }

            val mapped = results.map { result ->
                val freq = result.frequency
                val channel = frequencyToChannel(freq)
                val band = if (freq in 2400..2500) "2.4 GHz" else "5 GHz"
                WifiChannelData(
                    ssid = if (result.SSID.isNullOrEmpty()) "Hidden SSID" else result.SSID,
                    frequencyMhz = freq,
                    channel = channel,
                    rssiDbm = result.level,
                    band = band
                )
            }.sortedByDescending { it.rssiDbm }

            _wifiChannels.value = mapped
            _isScanning.value = false
            if (!_statusMessage.value.contains("throttled")) {
                _statusMessage.value = "Channel map updated: ${mapped.size} signals"
            }
        } catch (e: Exception) {
            Log.e(tag, "Error fetching scan records: ${e.message}")
            _statusMessage.value = "Access Denied (Needs location permission)"
            _isScanning.value = false
        }
    }

    private fun frequencyToChannel(freq: Int): Int {
        return when {
            freq == 2484 -> 14
            freq in 2407..2472 -> (freq - 2407) / 5 + 1
            freq in 5170..5825 -> (freq - 5170) / 5 + 34
            else -> 0
        }
    }
}
