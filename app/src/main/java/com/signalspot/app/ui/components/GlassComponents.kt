package com.signalspot.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.signalspot.app.model.qualityLabel
import com.signalspot.app.ui.theme.AccentCyan
import com.signalspot.app.ui.theme.AccentGradient
import com.signalspot.app.ui.theme.AccentViolet
import com.signalspot.app.ui.theme.BgDeep
import com.signalspot.app.ui.theme.CardGlass
import com.signalspot.app.ui.theme.GlassBorder
import com.signalspot.app.ui.theme.TextPrimary
import com.signalspot.app.ui.theme.TextSecondary
import com.signalspot.app.ui.theme.scoreColor

@Composable
fun AmbientDarkBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(BgDeep)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        AccentCyan.copy(alpha = 0.14f),
                        Color.Transparent
                    ),
                    center = Offset(size.width * 0.15f, size.height * 0.10f),
                    radius = size.width * 0.75f
                ),
                radius = size.width * 0.75f,
                center = Offset(size.width * 0.15f, size.height * 0.10f)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        AccentViolet.copy(alpha = 0.16f),
                        Color.Transparent
                    ),
                    center = Offset(size.width * 0.90f, size.height * 0.45f),
                    radius = size.width * 0.80f
                ),
                radius = size.width * 0.80f,
                center = Offset(size.width * 0.90f, size.height * 0.45f)
            )
        }
        content()
    }
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 22.dp,
    borderBrush: Brush = Brush.verticalGradient(
        listOf(Color.White.copy(alpha = 0.14f), GlassBorder)
    ),
    contentPadding: PaddingValues = PaddingValues(18.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    Column(
        modifier = modifier
            .clip(shape)
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        CardGlass.copy(alpha = 0.82f),
                        CardGlass.copy(alpha = 0.62f)
                    )
                )
            )
            .border(width = 1.dp, brush = borderBrush, shape = shape)
            .padding(contentPadding),
        content = content
    )
}

@Composable
fun GradientButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true
) {
    val shape = RoundedCornerShape(16.dp)
    Button(
        onClick = onClick,
        enabled = enabled,
        shape = shape,
        colors = ButtonDefaults.buttonColors(
            containerColor = Color.Transparent,
            disabledContainerColor = Color.Transparent,
            contentColor = BgDeep,
            disabledContentColor = TextSecondary
        ),
        contentPadding = PaddingValues(0.dp),
        modifier = modifier.height(52.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight()
                .clip(shape)
                .background(
                    brush = if (enabled) {
                        AccentGradient
                    } else {
                        Brush.horizontalGradient(
                            listOf(
                                Color.White.copy(alpha = 0.10f),
                                Color.White.copy(alpha = 0.10f)
                            )
                        )
                    }
                ),
            contentAlignment = Alignment.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier.padding(horizontal = 16.dp)
            ) {
                if (icon != null) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (enabled) BgDeep else TextSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Text(
                    text = text,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = if (enabled) BgDeep else TextSecondary
                )
            }
        }
    }
}

@Composable
fun SignalQualityGauge(
    score: Int,
    rssiDbm: Int,
    isConnected: Boolean,
    isWifiEnabled: Boolean,
    modifier: Modifier = Modifier
) {
    val targetFraction = if (isConnected) (score.coerceIn(0, 100) / 100f) else 0f
    val animatedFraction by animateFloatAsState(
        targetValue = targetFraction,
        animationSpec = tween(durationMillis = 850, easing = FastOutSlowInEasing),
        label = "gaugeFraction"
    )
    val animatedScore by animateIntAsState(
        targetValue = if (isConnected) score.coerceIn(0, 100) else 0,
        animationSpec = tween(durationMillis = 850, easing = FastOutSlowInEasing),
        label = "gaugeScore"
    )
    val targetColor = scoreColor(score, isConnected)
    val animatedColor by animateColorAsState(
        targetValue = targetColor,
        animationSpec = tween(durationMillis = 550),
        label = "gaugeColor"
    )

    val label = qualityLabel(score, isConnected, isWifiEnabled)

    Box(
        modifier = modifier.size(216.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(204.dp)) {
            val strokeWidth = 17.dp.toPx()
            val inset = strokeWidth / 2f + 8.dp.toPx()
            val arcSize = Size(size.width - inset * 2f, size.height - inset * 2f)
            val topLeft = Offset(inset, inset)
            val startAngle = 140f
            val fullSweep = 260f

            drawArc(
                color = Color.White.copy(alpha = 0.08f),
                startAngle = startAngle,
                sweepAngle = fullSweep,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
            )

            if (animatedFraction > 0.005f) {
                drawArc(
                    color = animatedColor.copy(alpha = 0.20f),
                    startAngle = startAngle,
                    sweepAngle = fullSweep * animatedFraction,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokeWidth + 10.dp.toPx(), cap = StrokeCap.Round)
                )

                drawArc(
                    color = animatedColor,
                    startAngle = startAngle,
                    sweepAngle = fullSweep * animatedFraction,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                )
            }
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "SIGNAL QUALITY",
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 1.4.sp,
                color = TextSecondary
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = if (isConnected) "$animatedScore" else "--",
                fontSize = 52.sp,
                fontWeight = FontWeight.ExtraBold,
                color = TextPrimary
            )
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(animatedColor.copy(alpha = 0.16f))
                    .border(
                        width = 1.dp,
                        color = animatedColor.copy(alpha = 0.45f),
                        shape = RoundedCornerShape(999.dp)
                    )
                    .padding(horizontal = 12.dp, vertical = 4.dp)
            ) {
                Text(
                    text = if (isConnected && rssiDbm > -120) {
                        "$label • $rssiDbm dBm"
                    } else {
                        label
                    },
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = animatedColor
                )
            }
        }
    }
}

@Composable
fun SignalBarsIndicator(
    bars: Int,
    activeColor: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(width = 26.dp, height = 20.dp)) {
        val barCount = 4
        val spacing = 3.dp.toPx()
        val barWidth = (size.width - spacing * (barCount - 1)) / barCount
        val heights = listOf(0.32f, 0.54f, 0.76f, 1.0f)

        for (i in 0 until barCount) {
            val barHeight = size.height * heights[i]
            val x = i * (barWidth + spacing)
            val y = size.height - barHeight
            val color = if (i < bars) activeColor else Color.White.copy(alpha = 0.15f)
            drawRoundRect(
                color = color,
                topLeft = Offset(x, y),
                size = Size(barWidth, barHeight),
                cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
            )
        }
    }
}

@Composable
fun AnimatedGradientProgressBar(
    progress: Float,
    isRunning: Boolean,
    modifier: Modifier = Modifier
) {
    val animatedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 160),
        label = "progressFill"
    )
    val infiniteTransition = rememberInfiniteTransition(label = "progressPulse")
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.70f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 700, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseAlpha"
    )

    val trackShape = RoundedCornerShape(999.dp)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(12.dp)
            .clip(trackShape)
            .background(Color.White.copy(alpha = 0.09f))
    ) {
        if (animatedProgress > 0f) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(animatedProgress)
                    .fillMaxHeight()
                    .clip(trackShape)
                    .background(
                        brush = Brush.horizontalGradient(
                            colors = listOf(
                                AccentCyan.copy(alpha = if (isRunning) pulseAlpha else 1f),
                                AccentViolet.copy(alpha = if (isRunning) pulseAlpha else 1f)
                            )
                        )
                    )
            )
        }
    }
}
