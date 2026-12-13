package com.signalspot.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.NetworkCheck
import androidx.compose.material.icons.rounded.SignalCellularAlt
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.signalspot.app.model.WifiStatus
import com.signalspot.app.ui.components.GlassCard
import com.signalspot.app.ui.components.GradientButton
import com.signalspot.app.ui.components.SignalQualityGauge
import com.signalspot.app.ui.theme.AccentCyan
import com.signalspot.app.ui.theme.AccentViolet
import com.signalspot.app.ui.theme.BgSurface
import com.signalspot.app.ui.theme.GlassBorder
import com.signalspot.app.ui.theme.StatusAmber
import com.signalspot.app.ui.theme.StatusGreen
import com.signalspot.app.ui.theme.StatusRed
import com.signalspot.app.ui.theme.TextPrimary
import com.signalspot.app.ui.theme.TextSecondary
import java.util.Locale

@Composable
fun HomeScreen(
    status: WifiStatus,
    latestSpeedMbps: Double?,
    onRequestPermissions: () -> Unit,
    onOpenAppSettings: () -> Unit,
    onOpenWifiSettings: () -> Unit,
    onOpenLocationSettings: () -> Unit,
    onSaveSpot: (String) -> Unit,
    onNeedWifiForSave: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showSaveDialog by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "SignalSpot",
                    color = TextPrimary,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = "Live Wi-Fi & network diagnostics",
                    color = TextSecondary,
                    fontSize = 13.sp
                )
            }

            val badgeColor = when {
                status.isConnected -> StatusGreen
                !status.isWifiEnabled -> StatusRed
                else -> StatusAmber
            }
            val badgeText = when {
                status.isConnected -> "Connected"
                !status.isWifiEnabled -> "Wi-Fi Off"
                else -> "Offline"
            }

            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(badgeColor.copy(alpha = 0.14f))
                    .border(1.dp, badgeColor.copy(alpha = 0.45f), RoundedCornerShape(999.dp))
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = if (status.isConnected) Icons.Rounded.Wifi else Icons.Rounded.WifiOff,
                    contentDescription = null,
                    tint = badgeColor,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = badgeText,
                    color = badgeColor,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        // Friendly Status / Permission Banners (never crash)
        if (!status.hasAllScanPermissions) {
            WarningBanner(
                message = "Location & Nearby Wi-Fi permissions are needed to display your Wi-Fi name and scan nearby routers.",
                primaryLabel = "Grant",
                onPrimaryClick = onRequestPermissions,
                secondaryLabel = "Settings",
                onSecondaryClick = onOpenAppSettings
            )
        } else if (!status.isWifiEnabled) {
            WarningBanner(
                message = "Wi-Fi is currently turned off. Enable Wi-Fi to measure signal strength and band.",
                primaryLabel = "Wi-Fi Settings",
                onPrimaryClick = onOpenWifiSettings
            )
        } else if (!status.isLocationServiceEnabled) {
            WarningBanner(
                message = "Device Location is off. Android hides the Wi-Fi network name until Location is turned on.",
                primaryLabel = "Location Settings",
                onPrimaryClick = onOpenLocationSettings
            )
        }

        // Hero Gauge Card
        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            borderBrush = Brush.linearGradient(
                listOf(AccentCyan.copy(alpha = 0.38f), AccentViolet.copy(alpha = 0.38f))
            )
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                SignalQualityGauge(
                    score = status.qualityScore,
                    rssiDbm = status.rssiDbm,
                    isConnected = status.isConnected,
                    isWifiEnabled = status.isWifiEnabled
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = status.ssid,
                    color = TextPrimary,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                if (status.isConnected && !status.wifiStandard.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = status.wifiStandard,
                        color = AccentCyan,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(AccentCyan.copy(alpha = 0.14f))
                            .padding(horizontal = 10.dp, vertical = 3.dp)
                    )
                }
            }
        }

        // 2x2 Wi-Fi Metrics Grid
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            MetricTile(
                label = "SIGNAL",
                value = if (status.isConnected && status.rssiDbm > -120) "${status.rssiDbm} dBm" else "—",
                accent = AccentCyan,
                modifier = Modifier.weight(1f)
            )
            MetricTile(
                label = "LINK SPEED",
                value = if (status.isConnected && status.linkSpeedMbps > 0) "${status.linkSpeedMbps} Mbps" else "—",
                accent = AccentViolet,
                modifier = Modifier.weight(1f)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            MetricTile(
                label = "BAND",
                value = if (status.isConnected) status.bandLabel else "—",
                accent = AccentViolet,
                modifier = Modifier.weight(1f)
            )
            MetricTile(
                label = "FREQUENCY",
                value = if (status.isConnected && status.frequencyMhz > 0) "${status.frequencyMhz} MHz" else "—",
                accent = AccentCyan,
                modifier = Modifier.weight(1f)
            )
        }

        // Mobile Carrier & Network Type Card
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = "CARRIER & ACTIVE NETWORK",
                color = TextSecondary,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 1.2.sp
            )
            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SignalCellularAlt,
                        contentDescription = null,
                        tint = AccentCyan,
                        modifier = Modifier.size(20.dp)
                    )
                    Column {
                        Text(text = "Mobile Carrier", color = TextSecondary, fontSize = 12.sp)
                        Text(
                            text = status.carrierName,
                            color = TextPrimary,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                Column(horizontalAlignment = Alignment.End) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.NetworkCheck,
                            contentDescription = null,
                            tint = AccentViolet,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(text = "Network Type", color = TextSecondary, fontSize = 12.sp)
                    }
                    Text(
                        text = status.networkTypeLabel,
                        color = TextPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        // Save this spot CTA
        GradientButton(
            text = "Save this spot",
            icon = Icons.Rounded.Bookmark,
            onClick = {
                if (status.isConnected) {
                    showSaveDialog = true
                } else {
                    onNeedWifiForSave()
                }
            },
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(4.dp))
    }

    if (showSaveDialog) {
        SaveSpotDialog(
            status = status,
            latestSpeedMbps = latestSpeedMbps,
            onDismiss = { showSaveDialog = false },
            onConfirm = { placeName ->
                showSaveDialog = false
                onSaveSpot(placeName)
            }
        )
    }
}

@Composable
private fun MetricTile(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    GlassCard(
        modifier = modifier,
        cornerRadius = 18.dp,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp)
    ) {
        Text(
            text = label,
            color = accent,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.sp
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = value,
            color = TextPrimary,
            fontSize = 19.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun WarningBanner(
    message: String,
    primaryLabel: String,
    onPrimaryClick: () -> Unit,
    secondaryLabel: String? = null,
    onSecondaryClick: (() -> Unit)? = null
) {
    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 18.dp,
        borderBrush = Brush.horizontalGradient(
            listOf(StatusAmber.copy(alpha = 0.65f), GlassBorder)
        ),
        contentPadding = PaddingValues(14.dp)
    ) {
        Row(
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Warning,
                contentDescription = null,
                tint = StatusAmber,
                modifier = Modifier.size(20.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = message,
                    color = TextPrimary,
                    fontSize = 13.sp,
                    lineHeight = 18.sp
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(
                        onClick = onPrimaryClick,
                        colors = ButtonDefaults.textButtonColors(contentColor = AccentCyan),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text(text = primaryLabel, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                    if (secondaryLabel != null && onSecondaryClick != null) {
                        TextButton(
                            onClick = onSecondaryClick,
                            colors = ButtonDefaults.textButtonColors(contentColor = TextSecondary),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Text(text = secondaryLabel, fontSize = 13.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SaveSpotDialog(
    status: WifiStatus,
    latestSpeedMbps: Double?,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var placeName by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = BgSurface,
        titleContentColor = TextPrimary,
        textContentColor = TextSecondary,
        title = {
            Text(
                text = "Save This Spot",
                fontWeight = FontWeight.Bold,
                fontSize = 19.sp
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = placeName,
                    onValueChange = { placeName = it },
                    singleLine = true,
                    label = { Text("Place name (e.g. Living Room)") },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = AccentCyan,
                        unfocusedBorderColor = Color.White.copy(alpha = 0.25f),
                        focusedLabelColor = AccentCyan,
                        unfocusedLabelColor = TextSecondary,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        cursorColor = AccentCyan
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                val speedSummary = latestSpeedMbps?.let {
                    String.format(Locale.US, "%.1f Mbps", it)
                } ?: "Not tested yet"

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.White.copy(alpha = 0.05f))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "Wi-Fi: ${status.ssid}",
                        color = TextPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Signal: ${status.rssiDbm} dBm (Score ${status.qualityScore}/100)",
                        color = TextSecondary,
                        fontSize = 12.sp
                    )
                    Text(
                        text = "Latest Speed: $speedSummary",
                        color = AccentCyan,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(placeName.ifBlank { "Saved Spot" }) },
                colors = ButtonDefaults.textButtonColors(contentColor = AccentCyan)
            ) {
                Text("Save", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                colors = ButtonDefaults.textButtonColors(contentColor = TextSecondary)
            ) {
                Text("Cancel")
            }
        }
    )
}
