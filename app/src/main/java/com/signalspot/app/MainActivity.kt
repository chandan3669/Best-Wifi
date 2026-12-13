package com.signalspot.app

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.net.Uri
import android.net.wifi.WifiManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.signalspot.app.data.NetworkMonitor
import com.signalspot.app.data.SpotsRepository
import com.signalspot.app.model.AppTab
import com.signalspot.app.model.ScannedNetwork
import com.signalspot.app.model.SpeedTestState
import com.signalspot.app.ui.components.AmbientDarkBackground
import com.signalspot.app.ui.screens.HomeScreen
import com.signalspot.app.ui.screens.PermissionsScreen
import com.signalspot.app.ui.screens.ScanScreen
import com.signalspot.app.ui.screens.SpeedScreen
import com.signalspot.app.ui.theme.AccentCyan
import com.signalspot.app.ui.theme.BgDeep
import com.signalspot.app.ui.theme.BgSurface
import com.signalspot.app.ui.theme.GlassBorder
import com.signalspot.app.ui.theme.SignalSpotTheme
import com.signalspot.app.ui.theme.TextPrimary
import com.signalspot.app.ui.theme.TextSecondary
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        setContent {
            SignalSpotTheme {
                SignalSpotApp()
            }
        }
    }
}

@Composable
private fun SignalSpotApp() {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val spotsRepository = remember(context) { SpotsRepository(context) }

    var selectedTab by remember { mutableStateOf(AppTab.HOME) }
    var wifiStatus by remember { mutableStateOf(NetworkMonitor.readCurrentStatus(context)) }
    var scannedNetworks by remember { mutableStateOf<List<ScannedNetwork>>(emptyList()) }
    var isScanning by remember { mutableStateOf(false) }
    var scanHint by remember { mutableStateOf<String?>(null) }
    var speedState by remember { mutableStateOf(SpeedTestState()) }
    var speedJob by remember { mutableStateOf<Job?>(null) }
    var savedSpots by remember { mutableStateOf(spotsRepository.loadSpots()) }

    var showPermissionGate by remember {
        mutableStateOf(!NetworkMonitor.hasAllScanPermissions(context))
    }
    var deniedOnce by remember { mutableStateOf(false) }

    fun refreshNetworkData() {
        val updated = NetworkMonitor.readCurrentStatus(context)
        wifiStatus = updated
        scannedNetworks = NetworkMonitor.readScanResults(
            context = context,
            currentBssid = updated.bssid,
            currentSsid = updated.ssid
        )
    }

    fun triggerScan() {
        if (!NetworkMonitor.hasAllScanPermissions(context)) {
            scanHint = "Grant Location and Nearby Wi-Fi permissions to scan."
            return
        }
        val latest = NetworkMonitor.readCurrentStatus(context)
        wifiStatus = latest
        if (!latest.isWifiEnabled) {
            scannedNetworks = emptyList()
            scanHint = "Turn on Wi-Fi to scan nearby networks."
            return
        }
        isScanning = true
        val started = NetworkMonitor.triggerWifiScan(context)
        scannedNetworks = NetworkMonitor.readScanResults(
            context = context,
            currentBssid = latest.bssid,
            currentSsid = latest.ssid
        )
        scanHint = if (started) {
            "Scanning nearby networks..."
        } else {
            "Showing cached scan results (Android limits scan frequency)."
        }
        scope.launch {
            delay(1500L)
            isScanning = false
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { _ ->
        refreshNetworkData()
        if (NetworkMonitor.hasAllScanPermissions(context)) {
            showPermissionGate = false
            triggerScan()
        } else {
            deniedOnce = true
        }
    }

    // Refresh permissions & Wi-Fi state when returning to the app
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                refreshNetworkData()
                if (NetworkMonitor.hasAllScanPermissions(context)) {
                    showPermissionGate = false
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    // Listen to Wi-Fi scan completion & Wi-Fi toggle broadcasts (Android 14 safe)
    DisposableEffect(context) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                when (intent?.action) {
                    WifiManager.SCAN_RESULTS_AVAILABLE_ACTION -> {
                        isScanning = false
                        scanHint = null
                        refreshNetworkData()
                    }
                    WifiManager.WIFI_STATE_CHANGED_ACTION -> {
                        refreshNetworkData()
                    }
                }
            }
        }
        val filter = IntentFilter().apply {
            addAction(WifiManager.SCAN_RESULTS_AVAILABLE_ACTION)
            addAction(WifiManager.WIFI_STATE_CHANGED_ACTION)
        }
        ContextCompat.registerReceiver(
            context,
            receiver,
            filter,
            ContextCompat.RECEIVER_NOT_EXPORTED
        )
        onDispose {
            try {
                context.unregisterReceiver(receiver)
            } catch (_: Exception) {
            }
        }
    }

    // Listen to ConnectivityManager network changes
    DisposableEffect(context) {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        val mainHandler = Handler(Looper.getMainLooper())
        val callback = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            object : ConnectivityManager.NetworkCallback(FLAG_INCLUDE_LOCATION_INFO) {
                override fun onAvailable(network: Network) {
                    mainHandler.post { refreshNetworkData() }
                }

                override fun onLost(network: Network) {
                    mainHandler.post { refreshNetworkData() }
                }

                override fun onCapabilitiesChanged(
                    network: Network,
                    networkCapabilities: NetworkCapabilities
                ) {
                    mainHandler.post { refreshNetworkData() }
                }
            }
        } else {
            object : ConnectivityManager.NetworkCallback() {
                override fun onAvailable(network: Network) {
                    mainHandler.post { refreshNetworkData() }
                }

                override fun onLost(network: Network) {
                    mainHandler.post { refreshNetworkData() }
                }

                override fun onCapabilitiesChanged(
                    network: Network,
                    networkCapabilities: NetworkCapabilities
                ) {
                    mainHandler.post { refreshNetworkData() }
                }
            }
        }

        try {
            cm?.registerNetworkCallback(NetworkRequest.Builder().build(), callback)
        } catch (_: Exception) {
        }

        onDispose {
            try {
                cm?.unregisterNetworkCallback(callback)
            } catch (_: Exception) {
            }
        }
    }

    // Periodic refresh for live dBm & link speed updates
    LaunchedEffect(selectedTab) {
        refreshNetworkData()
        if (selectedTab == AppTab.SCAN && scannedNetworks.isEmpty() && NetworkMonitor.hasAllScanPermissions(context)) {
            triggerScan()
        }
        while (isActive) {
            delay(2500L)
            refreshNetworkData()
        }
    }

    AmbientDarkBackground {
        if (showPermissionGate) {
            PermissionsScreen(
                hasLocationPermission = wifiStatus.hasLocationPermission,
                hasNearbyWifiPermission = wifiStatus.hasNearbyWifiPermission,
                deniedOnce = deniedOnce,
                onRequestPermissions = {
                    permissionLauncher.launch(NetworkMonitor.requiredRuntimePermissions())
                },
                onOpenSettings = { openAppSettings(context) },
                onSkip = { showPermissionGate = false }
            )
        } else {
            Scaffold(
                containerColor = Color.Transparent,
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                bottomBar = {
                    Column(
                        modifier = Modifier.background(BgSurface.copy(alpha = 0.94f))
                    ) {
                        HorizontalDivider(thickness = 1.dp, color = GlassBorder)
                        NavigationBar(
                            containerColor = Color.Transparent,
                            tonalElevation = 0.dp
                        ) {
                            AppTab.entries.forEach { tab ->
                                val selected = tab == selectedTab
                                val icon = when (tab) {
                                    AppTab.HOME -> Icons.Rounded.Home
                                    AppTab.SCAN -> Icons.Rounded.Search
                                    AppTab.SPEED -> Icons.Rounded.Speed
                                }
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { selectedTab = tab },
                                    icon = {
                                        Icon(
                                            imageVector = icon,
                                            contentDescription = tab.label
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = tab.label,
                                            fontSize = 12.sp,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = AccentCyan,
                                        selectedTextColor = AccentCyan,
                                        indicatorColor = AccentCyan.copy(alpha = 0.14f),
                                        unselectedIconColor = TextSecondary,
                                        unselectedTextColor = TextSecondary
                                    )
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    when (selectedTab) {
                        AppTab.HOME -> HomeScreen(
                            status = wifiStatus,
                            latestSpeedMbps = speedState.downloadMbps,
                            onRequestPermissions = {
                                permissionLauncher.launch(NetworkMonitor.requiredRuntimePermissions())
                            },
                            onOpenAppSettings = { openAppSettings(context) },
                            onOpenWifiSettings = { openWifiSettings(context) },
                            onOpenLocationSettings = { openLocationSettings(context) },
                            onSaveSpot = { placeName ->
                                savedSpots = spotsRepository.saveSpot(
                                    placeName = placeName,
                                    ssid = wifiStatus.ssid,
                                    signalDbm = wifiStatus.rssiDbm,
                                    qualityScore = wifiStatus.qualityScore,
                                    speedMbps = speedState.downloadMbps
                                )
                                scope.launch {
                                    snackbarHostState.showSnackbar("Saved \"$placeName\" to Speed tab")
                                }
                            },
                            onNeedWifiForSave = {
                                scope.launch {
                                    snackbarHostState.showSnackbar("Connect to Wi-Fi first to save this spot")
                                }
                            }
                        )

                        AppTab.SCAN -> ScanScreen(
                            status = wifiStatus,
                            networks = scannedNetworks,
                            isScanning = isScanning,
                            scanHint = scanHint,
                            onRefresh = { triggerScan() },
                            onRequestPermissions = {
                                permissionLauncher.launch(NetworkMonitor.requiredRuntimePermissions())
                            },
                            onOpenWifiSettings = { openWifiSettings(context) },
                            onOpenLocationSettings = { openLocationSettings(context) }
                        )

                        AppTab.SPEED -> SpeedScreen(
                            speedState = speedState,
                            savedSpots = savedSpots,
                            onStartOrCancelTest = {
                                val currentJob = speedJob
                                if (currentJob != null && currentJob.isActive) {
                                    currentJob.cancel()
                                    speedJob = null
                                } else {
                                    speedJob = scope.launch {
                                        NetworkMonitor.runSpeedTest { updated ->
                                            speedState = updated
                                        }
                                    }
                                }
                            },
                            onDeleteSpot = { id ->
                                savedSpots = spotsRepository.deleteSpot(id)
                            },
                            onClearSpots = {
                                savedSpots = spotsRepository.clearSpots()
                            }
                        )
                    }
                }
            }
        }
    }
}

private fun openAppSettings(context: Context) {
    try {
        val intent = Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.fromParts("package", context.packageName, null)
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
    } catch (_: Exception) {
    }
}

private fun openWifiSettings(context: Context) {
    try {
        val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            Intent(Settings.Panel.ACTION_WIFI)
        } else {
            Intent(Settings.ACTION_WIFI_SETTINGS)
        }.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
    } catch (_: Exception) {
        try {
            context.startActivity(
                Intent(Settings.ACTION_WIFI_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        } catch (_: Exception) {
        }
    }
}

private fun openLocationSettings(context: Context) {
    try {
        context.startActivity(
            Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    } catch (_: Exception) {
    }
}
