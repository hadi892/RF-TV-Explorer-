package com.example.model

data class WifiChannelData(
    val ssid: String,
    val frequencyMhz: Int,
    val channel: Int,
    val rssiDbm: Int,
    val band: String
)
