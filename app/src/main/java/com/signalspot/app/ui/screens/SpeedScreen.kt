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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.signalspot.app.model.SavedSpot
import com.signalspot.app.model.SpeedTestState
import com.signalspot.app.ui.components.AnimatedGradientProgressBar
import com.signalspot.app.ui.components.GlassCard
import com.signalspot.app.ui.components.GradientButton
import com.signalspot.app.ui.theme.AccentCyan
import com.signalspot.app.ui.theme.AccentDiagonalGradient
import com.signalspot.app.ui.theme.AccentViolet
import com.signalspot.app.ui.theme.BgDeep
import com.signalspot.app.ui.theme.GlassBorder
import com.signalspot.app.ui.theme.StatusRed
import com.signalspot.app.ui.theme.TextPrimary
import com.signalspot.app.ui.theme.TextSecondary
import com.signalspot.app.ui.theme.scoreColor
import java.text.DateFormat
import java.util.Date
import java.util.Locale

@Composable
fun SpeedScreen(
    speedState: SpeedTestState,
    savedSpots: List<SavedSpot>,
    onStartOrCancelTest: () -> Unit,
    onDeleteSpot: (String) -> Unit,
    onClearSpots: () -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        contentPadding = PaddingValues(bottom = 16.dp)
    ) {
        item {
            Column {
                Text(
                    text = "Speed Test",
                    color = TextPrimary,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = "Cloudflare 10 MB download & latency probe",
                    color = TextSecondary,
                    fontSize = 13.sp
                )
            }
        }

        // Main Speed Test Card
        item {
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                borderBrush = Brush.linearGradient(
                    listOf(AccentCyan.copy(alpha = 0.42f), AccentViolet.copy(alpha = 0.42f))
                )
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Download Speed readout
                    Column(
                        modifier = Modifier
                            .weight(1.4f)
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color.White.copy(alpha = 0.04f))
                            .border(1.dp, GlassBorder, RoundedCornerShape(16.dp))
                            .padding(14.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Speed,
                                contentDescription = null,
                                tint = AccentCyan,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "DOWNLOAD",
                                color = AccentCyan,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.sp
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        val mbpsText = speedState.downloadMbps?.let {
                            String.format(Locale.US, "%.1f", it)
                        } ?: "—"
                        Row(verticalAlignment = Alignment.Bottom) {
                            Text(
                                text = mbpsText,
                                color = TextPrimary,
                                style = TextStyle(
                                    fontSize = 34.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontFeatureSettings = "tnum"
                                )
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Mbps",
                                color = TextSecondary,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(bottom = 5.dp)
                            )
                        }
                    }

                    // Ping readout
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color.White.copy(alpha = 0.04f))
                            .border(1.dp, GlassBorder, RoundedCornerShape(16.dp))
                            .padding(14.dp)
                    ) {
                        Text(
                            text = "PING",
                            color = AccentViolet,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        val pingText = speedState.pingMs?.let { "$it" } ?: "—"
                        Row(verticalAlignment = Alignment.Bottom) {
                            Text(
                                text = pingText,
                                color = TextPrimary,
                                style = TextStyle(
                                    fontSize = 34.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontFeatureSettings = "tnum"
                                )
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "ms",
                                color = TextSecondary,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(bottom = 5.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                AnimatedGradientProgressBar(
                    progress = speedState.progress,
                    isRunning = speedState.isRunning
                )

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = speedState.phaseLabel,
                        color = TextSecondary,
                        fontSize = 12.sp
                    )
                    val downloadedMb = speedState.bytesDownloaded / 1_000_000.0
                    val totalMb = speedState.totalBytes / 1_000_000.0
                    Text(
                        text = String.format(Locale.US, "%.1f / %.1f MB", downloadedMb, totalMb),
                        color = TextSecondary,
                        style = TextStyle(
                            fontSize = 12.sp,
                            fontFeatureSettings = "tnum"
                        )
                    )
                }

                if (!speedState.errorMessage.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(StatusRed.copy(alpha = 0.14f))
                            .border(1.dp, StatusRed.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Warning,
                            contentDescription = null,
                            tint = StatusRed,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = speedState.errorMessage,
                            color = TextPrimary,
                            fontSize = 12.sp,
                            lineHeight = 17.sp
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                GradientButton(
                    text = if (speedState.isRunning) "Stop Test" else "Start Speed Test",
                    icon = if (speedState.isRunning) Icons.Rounded.Close else Icons.Rounded.PlayArrow,
                    onClick = onStartOrCancelTest,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // Bottom Section: Saved Spots Ranked Best First
        item {
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Saved Spots",
                        color = TextPrimary,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Ranked best first by speed & signal",
                        color = TextSecondary,
                        fontSize = 12.sp
                    )
                }

                if (savedSpots.isNotEmpty()) {
                    TextButton(
                        onClick = onClearSpots,
                        colors = ButtonDefaults.textButtonColors(contentColor = TextSecondary)
                    ) {
                        Text(text = "Clear all", fontSize = 12.sp)
                    }
                }
            }
        }

        if (savedSpots.isEmpty()) {
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(AccentCyan.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Bookmark,
                                contentDescription = null,
                                tint = AccentCyan,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "No saved spots yet",
                                color = TextPrimary,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "Run a test here, then tap \"Save this spot\" on Home to compare rooms or cafes.",
                                color = TextSecondary,
                                fontSize = 12.sp,
                                lineHeight = 17.sp
                            )
                        }
                    }
                }
            }
        } else {
            itemsIndexed(
                items = savedSpots,
                key = { _, spot -> spot.id }
            ) { index, spot ->
                SavedSpotCard(
                    rank = index + 1,
                    spot = spot,
                    onDelete = { onDeleteSpot(spot.id) }
                )
            }
        }
    }
}

@Composable
private fun SavedSpotCard(
    rank: Int,
    spot: SavedSpot,
    onDelete: () -> Unit
) {
    val qualityTint = scoreColor(spot.qualityScore, isConnected = true)
    val isTopSpot = rank == 1
    val dateLabel = DateFormat.getDateTimeInstance(
        DateFormat.SHORT,
        DateFormat.SHORT,
        Locale.getDefault()
    ).format(Date(spot.timestampMillis))

    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 18.dp,
        borderBrush = if (isTopSpot) {
            Brush.horizontalGradient(listOf(AccentCyan.copy(alpha = 0.75f), AccentViolet.copy(alpha = 0.75f)))
        } else {
            Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.14f), GlassBorder))
        },
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Rank Badge
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .then(
                        if (isTopSpot) {
                            Modifier.background(AccentDiagonalGradient)
                        } else {
                            Modifier
                                .background(Color.White.copy(alpha = 0.08f))
                                .border(1.dp, GlassBorder, RoundedCornerShape(12.dp))
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "#$rank",
                    color = if (isTopSpot) BgDeep else TextPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = spot.placeName,
                    color = TextPrimary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${spot.ssid} • $dateLabel",
                    color = TextSecondary,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${spot.signalDbm} dBm (${spot.qualityScore})",
                        color = qualityTint,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(qualityTint.copy(alpha = 0.14f))
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                    val speedText = spot.speedMbps?.let {
                        String.format(Locale.US, "%.1f Mbps", it)
                    } ?: "Not tested"
                    Text(
                        text = speedText,
                        color = if (spot.speedMbps != null) AccentCyan else TextSecondary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color.White.copy(alpha = 0.06f))
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            }

            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Rounded.Delete,
                    contentDescription = "Delete spot",
                    tint = TextSecondary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}
