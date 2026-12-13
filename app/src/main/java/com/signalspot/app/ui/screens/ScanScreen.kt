package com.signalspot.app.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexedIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.signalspot.app.model.ScannedNetwork
import com.signalspot.app.model.WifiStatus
import com.signalspot.app.ui.components.GlassCard
import com.signalspot.app.ui.components.GradientButton
import com.signalspot.app.ui.components.SignalBarsIndicator
import com.signalspot.app.ui.theme.AccentCyan
import com.signalspot.app.ui.theme.AccentGradient
import com.signalspot.app.ui.theme.AccentViolet
import com.signalspot.app.ui.theme.BgDeep
import com.signalspot.app.ui.theme.GlassBorder
import com.signalspot.app.ui.theme.StatusAmber
import com.signalspot.app.ui.theme.StatusGreen
import com.signalspot.app.ui.theme.StatusRed
import com.signalspot.app.ui.theme.TextPrimary
import com.signalspot.app.ui.theme.TextSecondary

@Composable
fun ScanScreen(
    status: WifiStatus,
    networks: List<ScannedNetwork>,
    isScanning: Boolean,
    scanHint: String?,
    onRefresh: () -> Unit,
    onRequestPermissions: () -> Unit,
    onOpenWifiSettings: () -> Unit,
    onOpenLocationSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "scanSpin")
    val spinAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900, easing = LinearEasing)
        ),
        label = "refreshRotate"
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 18.dp, vertical = 14.dp)
    ) {
        // Header + Refresh Button
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Nearby Wi-Fi",
                    color = TextPrimary,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = "${networks.size} networks • sorted strongest first",
                    color = TextSecondary,
                    fontSize = 13.sp
                )
            }

            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .background(AccentGradient)
                    .clickable(onClick = onRefresh)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = "Refresh scan",
                    tint = BgDeep,
                    modifier = Modifier
                        .size(18.dp)
                        .rotate(if (isScanning) spinAngle else 0f)
                )
                Text(
                    text = if (isScanning) "Scanning" else "Refresh",
                    color = BgDeep,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        if (!scanHint.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = scanHint,
                color = AccentCyan,
                fontSize = 12.sp
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        when {
            !status.hasAllScanPermissions -> {
                EmptyScanCard(
                    title = "Permissions Required",
                    subtitle = "Grant Location and Nearby Wi-Fi permissions to discover surrounding routers.",
                    buttonText = "Grant Permissions",
                    onButtonClick = onRequestPermissions
                )
            }

            !status.isWifiEnabled -> {
                EmptyScanCard(
                    title = "Wi-Fi Is Turned Off",
                    subtitle = "Enable Wi-Fi on your phone to scan nearby access points.",
                    buttonText = "Open Wi-Fi Settings",
                    onButtonClick = onOpenWifiSettings
                )
            }

            !status.isLocationServiceEnabled -> {
                EmptyScanCard(
                    title = "Enable Device Location",
                    subtitle = "Android requires system Location services to be turned on before returning nearby Wi-Fi scan results.",
                    buttonText = "Open Location Settings",
                    onButtonClick = onOpenLocationSettings
                )
            }

            networks.isEmpty() -> {
                EmptyScanCard(
                    title = "No Networks Found",
                    subtitle = "Tap Refresh to run a Wi-Fi scan. Note: Android limits apps to 4 foreground scans every 2 minutes.",
                    buttonText = "Scan Again",
                    onButtonClick = onRefresh
                )
            }

            else -> {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 12.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    itemsIndexed(
                        items = networks,
                        key = { index, net -> "${net.bssid}_${net.frequencyMhz}_$index" }
                    ) { _, network ->
                        ScannedNetworkCard(network = network)
                    }
                }
            }
        }
    }
}

@Composable
private fun ScannedNetworkCard(network: ScannedNetwork) {
    val barColor = when {
        network.rssiDbm >= -60 -> StatusGreen
        network.rssiDbm >= -75 -> StatusAmber
        else -> StatusRed
    }

    val borderBrush = if (network.isCurrent) {
        Brush.horizontalGradient(listOf(AccentCyan.copy(alpha = 0.8f), AccentViolet.copy(alpha = 0.8f)))
    } else {
        Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.14f), GlassBorder))
    }

    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 18.dp,
        borderBrush = borderBrush,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            SignalBarsIndicator(
                bars = network.signalBars,
                activeColor = barColor
            )

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = network.ssid,
                        color = TextPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (network.isCurrent) {
                        Text(
                            text = "Connected",
                            color = AccentCyan,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(AccentCyan.copy(alpha = 0.15f))
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    InfoChip(text = network.bandLabel, color = AccentViolet)
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color.White.copy(alpha = 0.06f))
                            .padding(horizontal = 7.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (network.securityLabel != "Open") {
                            Icon(
                                imageVector = Icons.Rounded.Lock,
                                contentDescription = null,
                                tint = TextSecondary,
                                modifier = Modifier.size(11.dp)
                            )
                        }
                        Text(
                            text = network.securityLabel,
                            color = TextSecondary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "${network.rssiDbm} dBm",
                    color = barColor,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "${network.frequencyMhz} MHz",
                    color = TextSecondary,
                    fontSize = 11.sp
                )
            }
        }
    }
}

@Composable
private fun InfoChip(text: String, color: Color) {
    Text(
        text = text,
        color = color,
        fontSize = 11.sp,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(color.copy(alpha = 0.16f))
            .padding(horizontal = 7.dp, vertical = 2.dp)
    )
}

@Composable
private fun EmptyScanCard(
    title: String,
    subtitle: String,
    buttonText: String,
    onButtonClick: () -> Unit
) {
    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(AccentCyan.copy(alpha = 0.12f))
                    .border(1.dp, AccentCyan.copy(alpha = 0.3f), RoundedCornerShape(16.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.WifiOff,
                    contentDescription = null,
                    tint = AccentCyan,
                    modifier = Modifier.size(28.dp)
                )
            }
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = title,
                color = TextPrimary,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = subtitle,
                color = TextSecondary,
                fontSize = 13.sp,
                lineHeight = 19.sp
            )
            Spacer(modifier = Modifier.height(18.dp))
            GradientButton(
                text = buttonText,
                icon = Icons.Rounded.Wifi,
                onClick = onButtonClick,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
