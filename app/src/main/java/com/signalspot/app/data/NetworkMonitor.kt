package com.signalspot.app.data

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.LocationManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.wifi.ScanResult
import android.net.wifi.WifiInfo
import android.net.wifi.WifiManager
import android.os.Build
import android.telephony.TelephonyManager
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat
import com.signalspot.app.model.ScannedNetwork
import com.signalspot.app.model.SpeedTestState
import com.signalspot.app.model.WifiStatus
import com.signalspot.app.model.frequencyToBand
import com.signalspot.app.model.rssiToQualityScore
import com.signalspot.app.model.rssiToSignalBars
import com.signalspot.app.model.securityFromCapabilities
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.Socket
import java.net.URL
import kotlin.math.roundToInt

object NetworkMonitor {

    private const val SPEED_TEST_URL = "https://speed.cloudflare.com/__down?bytes=10000000"
    private const val SPEED_HOST = "speed.cloudflare.com"
    private const val EXPECTED_BYTES = 10_000_000L

    fun requiredRuntimePermissions(): Array<String> = buildList {
        add(Manifest.permission.ACCESS_FINE_LOCATION)
        add(Manifest.permission.ACCESS_COARSE_LOCATION)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            add(Manifest.permission.NEARBY_WIFI_DEVICES)
        }
    }.toTypedArray()

    fun hasLocationPermission(context: Context): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun hasNearbyWifiPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.NEARBY_WIFI_DEVICES
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun hasAllScanPermissions(context: Context): Boolean {
        return hasLocationPermission(context) && hasNearbyWifiPermission(context)
    }

    fun isLocationServiceEnabled(context: Context): Boolean {
        return try {
            val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
            lm != null && LocationManagerCompat.isLocationEnabled(lm)
        } catch (_: Exception) {
            false
        }
    }

    @SuppressLint("MissingPermission")
    fun readCurrentStatus(context: Context): WifiStatus {
        val appContext = context.applicationContext
        val hasLoc = hasLocationPermission(appContext)
        val hasNearby = hasNearbyWifiPermission(appContext)
        val locationOn = isLocationServiceEnabled(appContext)

        val wifiManager = appContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
        val cm = appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        val tm = appContext.getSystemService(Context.TELEPHONY_SERVICE) as? TelephonyManager

        val carrierName = readCarrierName(tm)
        val activeCaps = try {
            cm?.getNetworkCapabilities(cm.activeNetwork)
        } catch (_: Exception) {
            null
        }

        val isWifiEnabled = try {
            wifiManager?.isWifiEnabled == true
        } catch (_: Exception) {
            false
        }

        val wifiInfo = resolveWifiInfo(wifiManager, activeCaps)
        val isWifiTransport = activeCaps?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true

        val rawRssi = wifiInfo?.rssi ?: -127
        val validRssi = rawRssi > -120 && rawRssi < 0
        val hasNetworkId = wifiInfo != null && wifiInfo.networkId != -1
        val isConnected = isWifiEnabled && (isWifiTransport || (validRssi && hasNetworkId))

        val ssid = if (isConnected && wifiInfo != null) {
            formatSsid(wifiInfo.ssid, hasLoc, locationOn)
        } else if (!isWifiEnabled) {
            "Wi-Fi Turned Off"
        } else {
            "Not Connected"
        }

        val bssid = if (isConnected) {
            try {
                wifiInfo?.bssid ?: ""
            } catch (_: SecurityException) {
                ""
            }
        } else {
            ""
        }

        val rssiDbm = if (isConnected && validRssi) rawRssi else -127
        val linkSpeed = if (isConnected && wifiInfo != null && wifiInfo.linkSpeed > 0) {
            wifiInfo.linkSpeed
        } else {
            -1
        }
        val freqMhz = if (isConnected && wifiInfo != null && wifiInfo.frequency > 0) {
            wifiInfo.frequency
        } else {
            0
        }
        val bandLabel = if (freqMhz > 0) frequencyToBand(freqMhz) else "—"
        val score = if (isConnected && validRssi) rssiToQualityScore(rssiDbm) else 0
        val standard = if (isConnected) readWifiStandard(wifiInfo) else null
        val networkTypeLabel = readNetworkType(appContext, activeCaps, tm, bandLabel, standard)

        return WifiStatus(
            isWifiEnabled = isWifiEnabled,
            isConnected = isConnected,
            ssid = ssid,
            bssid = bssid,
            rssiDbm = rssiDbm,
            linkSpeedMbps = linkSpeed,
            frequencyMhz = freqMhz,
            bandLabel = bandLabel,
            qualityScore = score,
            wifiStandard = standard,
            carrierName = carrierName,
            networkTypeLabel = networkTypeLabel,
            hasLocationPermission = hasLoc,
            hasNearbyWifiPermission = hasNearby,
            isLocationServiceEnabled = locationOn
        )
    }

    @Suppress("DEPRECATION")
    private fun resolveWifiInfo(
        wifiManager: WifiManager?,
        activeCaps: NetworkCapabilities?
    ): WifiInfo? {
        val legacyInfo = try {
            wifiManager?.connectionInfo
        } catch (_: SecurityException) {
            null
        } catch (_: Exception) {
            null
        }
        val legacySsid = legacyInfo?.ssid?.trim()?.removeSurrounding("\"").orEmpty()
        if (legacyInfo != null &&
            legacyInfo.rssi > -120 &&
            legacySsid.isNotBlank() &&
            !legacySsid.equals("<unknown ssid>", ignoreCase = true)
        ) {
            return legacyInfo
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val fromCaps = activeCaps?.transportInfo as? WifiInfo
            if (fromCaps != null && fromCaps.rssi > -120) {
                return fromCaps
            }
        }
        return legacyInfo
    }

    private fun formatSsid(
        rawSsid: String?,
        hasLocPerm: Boolean,
        isLocationOn: Boolean
    ): String {
        val cleaned = rawSsid?.trim()?.removeSurrounding("\"") ?: ""
        return when {
            cleaned.equals("<unknown ssid>", ignoreCase = true) || cleaned.isBlank() -> when {
                !hasLocPerm -> "SSID Hidden (Grant Location)"
                !isLocationOn -> "SSID Hidden (Enable Location)"
                else -> "Hidden / Unknown Wi-Fi"
            }
            else -> cleaned
        }
    }

    private fun readWifiStandard(wifiInfo: WifiInfo?): String? {
        if (wifiInfo == null || Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return null
        return when (wifiInfo.wifiStandard) {
            ScanResult.WIFI_STANDARD_LEGACY -> "Wi-Fi 1/2/3"
            ScanResult.WIFI_STANDARD_11N -> "Wi-Fi 4"
            ScanResult.WIFI_STANDARD_11AC -> "Wi-Fi 5"
            ScanResult.WIFI_STANDARD_11AX -> "Wi-Fi 6"
            else -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                    wifiInfo.wifiStandard == ScanResult.WIFI_STANDARD_11BE
                ) {
                    "Wi-Fi 7"
                } else {
                    null
                }
            }
        }
    }

    private fun readCarrierName(tm: TelephonyManager?): String {
        if (tm == null) return "Unavailable"
        return try {
            val networkOp = tm.networkOperatorName?.trim().orEmpty()
            val simOp = tm.simOperatorName?.trim().orEmpty()
            when {
                networkOp.isNotEmpty() -> networkOp
                simOp.isNotEmpty() -> simOp
                else -> "No SIM / Offline"
            }
        } catch (_: SecurityException) {
            "Restricted"
        } catch (_: Exception) {
            "Unavailable"
        }
    }

    @SuppressLint("MissingPermission")
    private fun readNetworkType(
        context: Context,
        caps: NetworkCapabilities?,
        tm: TelephonyManager?,
        bandLabel: String,
        wifiStandard: String?
    ): String {
        if (caps == null) return "Offline"

        val hasVpn = caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN)
        val base = when {
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> {
                val extras = listOfNotNull(
                    wifiStandard,
                    bandLabel.takeIf { it != "—" }
                ).joinToString(" • ")
                if (extras.isNotEmpty()) "Wi-Fi ($extras)" else "Wi-Fi"
            }
            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> {
                val cellGen = readCellularGeneration(context, tm)
                if (cellGen != null) "Cellular ($cellGen)" else "Cellular"
            }
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "Ethernet"
            else -> "Connected"
        }
        return if (hasVpn) "$base + VPN" else base
    }

    @SuppressLint("MissingPermission")
    private fun readCellularGeneration(context: Context, tm: TelephonyManager?): String? {
        if (tm == null) return null
        return try {
            val hasPhoneState = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.READ_PHONE_STATE
            ) == PackageManager.PERMISSION_GRANTED

            if (!hasPhoneState && Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                return null
            }

            when (tm.dataNetworkType) {
                TelephonyManager.NETWORK_TYPE_NR -> "5G NR"
                TelephonyManager.NETWORK_TYPE_LTE -> "4G LTE"
                TelephonyManager.NETWORK_TYPE_HSPAP,
                TelephonyManager.NETWORK_TYPE_HSPA,
                TelephonyManager.NETWORK_TYPE_HSDPA,
                TelephonyManager.NETWORK_TYPE_HSUPA,
                TelephonyManager.NETWORK_TYPE_UMTS -> "3G"
                TelephonyManager.NETWORK_TYPE_EDGE,
                TelephonyManager.NETWORK_TYPE_GPRS -> "2G"
                else -> null
            }
        } catch (_: SecurityException) {
            null
        } catch (_: Exception) {
            null
        }
    }

    @SuppressLint("MissingPermission")
    @Suppress("DEPRECATION")
    fun readScanResults(
        context: Context,
        currentBssid: String?,
        currentSsid: String?
    ): List<ScannedNetwork> {
        val appContext = context.applicationContext
        if (!hasAllScanPermissions(appContext)) return emptyList()

        val wifiManager = appContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
            ?: return emptyList()

        if (!wifiManager.isWifiEnabled) return emptyList()

        val rawResults = try {
            wifiManager.scanResults.orEmpty()
        } catch (_: SecurityException) {
            emptyList()
        } catch (_: Exception) {
            emptyList()
        }

        return rawResults
            .map { result ->
                val rawSsid = result.SSID?.trim().orEmpty()
                val ssid = if (rawSsid.isBlank()) "Hidden Network" else rawSsid
                val bssid = result.BSSID.orEmpty()
                val isCurrent = when {
                    !currentBssid.isNullOrBlank() && bssid.equals(currentBssid, ignoreCase = true) -> true
                    !currentSsid.isNullOrBlank() && rawSsid.isNotBlank() &&
                        rawSsid == currentSsid -> true
                    else -> false
                }
                ScannedNetwork(
                    ssid = ssid,
                    bssid = bssid,
                    rssiDbm = result.level,
                    frequencyMhz = result.frequency,
                    bandLabel = frequencyToBand(result.frequency),
                    securityLabel = securityFromCapabilities(result.capabilities.orEmpty()),
                    signalBars = rssiToSignalBars(result.level),
                    isCurrent = isCurrent
                )
            }
            .sortedByDescending { it.rssiDbm }
            .distinctBy { "${it.bssid}_${it.frequencyMhz}_${it.ssid}" }
    }

    @SuppressLint("MissingPermission")
    @Suppress("DEPRECATION")
    fun triggerWifiScan(context: Context): Boolean {
        val appContext = context.applicationContext
        if (!hasAllScanPermissions(appContext)) return false
        val wifiManager = appContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
            ?: return false
        if (!wifiManager.isWifiEnabled) return false

        return try {
            wifiManager.startScan()
        } catch (_: SecurityException) {
            false
        } catch (_: Exception) {
            false
        }
    }

    suspend fun runSpeedTest(
        onUpdate: (SpeedTestState) -> Unit
    ) = withContext(Dispatchers.IO) {
        var current = SpeedTestState(
            isRunning = true,
            progress = 0.02f,
            phaseLabel = "Measuring ping...",
            totalBytes = EXPECTED_BYTES
        )
        withContext(Dispatchers.Main) { onUpdate(current) }

        try {
            val pingMs = measureTcpPingMs(SPEED_HOST, 443)
            currentCoroutineContext().ensureActive()

            current = current.copy(
                pingMs = pingMs,
                progress = 0.08f,
                phaseLabel = "Connecting to Cloudflare..."
            )
            withContext(Dispatchers.Main) { onUpdate(current) }

            val connection = (URL(SPEED_TEST_URL).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 10_000
                readTimeout = 20_000
                useCaches = false
                setRequestProperty("Cache-Control", "no-cache")
                setRequestProperty("User-Agent", "SignalSpot/1.0")
            }

            try {
                val statusCode = connection.responseCode
                if (statusCode !in 200..299) {
                    throw IllegalStateException("Server returned HTTP $statusCode")
                }

                val expected = connection.contentLengthLong.takeIf { it > 0L } ?: EXPECTED_BYTES
                val buffer = ByteArray(16 * 1024)
                var totalRead = 0L
                val startNanos = System.nanoTime()
                var lastUiUpdateNanos = startNanos

                current = current.copy(
                    totalBytes = expected,
                    phaseLabel = "Downloading test payload..."
                )
                withContext(Dispatchers.Main) { onUpdate(current) }

                connection.inputStream.use { input ->
                    while (true) {
                        currentCoroutineContext().ensureActive()
                        val read = input.read(buffer)
                        if (read == -1) break
                        totalRead += read

                        val nowNanos = System.nanoTime()
                        val elapsedSeconds = ((nowNanos - startNanos) / 1_000_000_000.0).coerceAtLeast(0.001)
                        val liveMbps = (totalRead * 8.0) / (elapsedSeconds * 1_000_000.0)
                        val progress = (0.08f + 0.92f * (totalRead.toFloat() / expected.toFloat()))
                            .coerceIn(0.08f, 1f)

                        if (nowNanos - lastUiUpdateNanos >= 80_000_000L) {
                            lastUiUpdateNanos = nowNanos
                            val snapshot = current.copy(
                                progress = progress,
                                downloadMbps = liveMbps,
                                bytesDownloaded = totalRead,
                                totalBytes = expected
                            )
                            current = snapshot
                            withContext(Dispatchers.Main) { onUpdate(snapshot) }
                        }
                    }
                }

                val totalSeconds = ((System.nanoTime() - startNanos) / 1_000_000_000.0).coerceAtLeast(0.001)
                val finalMbps = (totalRead * 8.0) / (totalSeconds * 1_000_000.0)
                val doneState = current.copy(
                    isRunning = false,
                    progress = 1f,
                    downloadMbps = finalMbps,
                    bytesDownloaded = totalRead,
                    totalBytes = expected,
                    phaseLabel = "Test complete",
                    errorMessage = null
                )
                withContext(Dispatchers.Main) { onUpdate(doneState) }
            } finally {
                connection.disconnect()
            }
        } catch (ce: CancellationException) {
            val cancelled = current.copy(
                isRunning = false,
                progress = 0f,
                phaseLabel = "Test cancelled",
                errorMessage = null
            )
            withContext(NonCancellable + Dispatchers.Main) { onUpdate(cancelled) }
            throw ce
        } catch (e: Exception) {
            val message = e.localizedMessage?.takeIf { it.isNotBlank() }
                ?: "Check your internet connection and try again."
            val failed = current.copy(
                isRunning = false,
                progress = 0f,
                phaseLabel = "Test failed",
                errorMessage = message
            )
            withContext(Dispatchers.Main) { onUpdate(failed) }
        }
    }

    private suspend fun measureTcpPingMs(host: String, port: Int): Int? {
        return try {
            val address = InetAddress.getByName(host)
            val samples = mutableListOf<Long>()
            repeat(3) {
                currentCoroutineContext().ensureActive()
                val start = System.nanoTime()
                Socket().use { socket ->
                    socket.connect(InetSocketAddress(address, port), 4_000)
                }
                val elapsedMs = ((System.nanoTime() - start) / 1_000_000.0).roundToInt().toLong()
                samples.add(elapsedMs.coerceAtLeast(1L))
            }
            samples.sorted()[samples.size / 2].toInt()
        } catch (ce: CancellationException) {
            throw ce
        } catch (_: Exception) {
            null
        }
    }
}
