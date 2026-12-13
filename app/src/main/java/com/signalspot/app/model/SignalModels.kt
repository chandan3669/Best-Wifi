package com.signalspot.app.model

import kotlin.math.roundToInt

enum class AppTab(val label: String) {
    HOME("Home"),
    SCAN("Scan"),
    SPEED("Speed")
}

data class WifiStatus(
    val isWifiEnabled: Boolean = false,
    val isConnected: Boolean = false,
    val ssid: String = "Not Connected",
    val bssid: String = "",
    val rssiDbm: Int = -127,
    val linkSpeedMbps: Int = -1,
    val frequencyMhz: Int = 0,
    val bandLabel: String = "—",
    val qualityScore: Int = 0,
    val wifiStandard: String? = null,
    val carrierName: String = "Unavailable",
    val networkTypeLabel: String = "Offline",
    val hasLocationPermission: Boolean = false,
    val hasNearbyWifiPermission: Boolean = false,
    val isLocationServiceEnabled: Boolean = true
) {
    val hasAllScanPermissions: Boolean
        get() = hasLocationPermission && hasNearbyWifiPermission
}

data class ScannedNetwork(
    val ssid: String,
    val bssid: String,
    val rssiDbm: Int,
    val frequencyMhz: Int,
    val bandLabel: String,
    val securityLabel: String,
    val signalBars: Int,
    val isCurrent: Boolean
)

data class SavedSpot(
    val id: String,
    val placeName: String,
    val ssid: String,
    val signalDbm: Int,
    val qualityScore: Int,
    val speedMbps: Double?,
    val timestampMillis: Long
)

data class SpeedTestState(
    val isRunning: Boolean = false,
    val progress: Float = 0f,
    val downloadMbps: Double? = null,
    val pingMs: Int? = null,
    val bytesDownloaded: Long = 0L,
    val totalBytes: Long = 10_000_000L,
    val phaseLabel: String = "Ready to test",
    val errorMessage: String? = null
)

fun rssiToQualityScore(rssiDbm: Int): Int {
    if (rssiDbm <= -120) return 0
    return (((rssiDbm + 95) / 55f) * 100f).roundToInt().coerceIn(0, 100)
}

fun rssiToSignalBars(rssiDbm: Int): Int = when {
    rssiDbm >= -55 -> 4
    rssiDbm >= -67 -> 3
    rssiDbm >= -78 -> 2
    rssiDbm > -120 -> 1
    else -> 0
}

fun qualityLabel(score: Int, isConnected: Boolean, isWifiEnabled: Boolean): String = when {
    !isWifiEnabled -> "Wi-Fi Off"
    !isConnected -> "Disconnected"
    score >= 75 -> "Excellent"
    score >= 55 -> "Good"
    score >= 35 -> "Fair"
    else -> "Weak"
}

fun frequencyToBand(freqMhz: Int): String = when (freqMhz) {
    in 2400..2500 -> "2.4 GHz"
    in 4900..5900 -> "5 GHz"
    in 5925..7125 -> "6 GHz"
    else -> "—"
}

fun securityFromCapabilities(capabilities: String): String = when {
    capabilities.contains("SAE", ignoreCase = true) -> "WPA3"
    capabilities.contains("WPA2", ignoreCase = true) -> "WPA2"
    capabilities.contains("WPA", ignoreCase = true) -> "WPA"
    capabilities.contains("WEP", ignoreCase = true) -> "WEP"
    else -> "Open"
}
